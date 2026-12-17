package com.kept.civic.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.firestore.ListenerRegistration
import com.kept.civic.data.KeptRepository
import com.kept.civic.data.PromiseEndorsement
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.publicAuthorName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class KeptUiState(
    val user: FirebaseUser? = null,
    val loading: Boolean = true,
    val allPromises: List<CivicPromise> = emptyList(),
    val feedOrderIds: List<String> = emptyList(),
    val verificationsByPromise: Map<String, List<SourceVerification>> = emptyMap(),
    val endorsements: List<PromiseEndorsement> = emptyList(),
    val roleFilter: RoleFilter = RoleFilter.ALL,
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val endorsingPromiseId: String? = null,
    val shuffleVersion: Int = 0,
    val snackbarMessage: String? = null,
) {
    val endorsedIds: Set<String>
        get() {
            val uid = user?.uid ?: return emptySet()
            return endorsements.filter { it.ownerId == uid }.map { it.promiseId }.toSet()
        }

    val liveEndorsementsCountByPromise: Map<String, Int>
        get() = endorsements.groupingBy { it.promiseId }.eachCount()

    val visibleFeed: List<CivicPromise>
        get() {
            val byId = allPromises.associateBy { it.id }
            val ordered = buildList {
                feedOrderIds.forEach { id -> byId[id]?.let { add(it) } }
                allPromises.forEach { item ->
                    if (item.id !in feedOrderIds) add(item)
                }
            }
            val savedSet = endorsedIds
            return ordered.filter { item ->
                val matchesRole = when (roleFilter) {
                    RoleFilter.ALL -> true
                    RoleFilter.SAVED ->
                        item.id in savedSet || (user != null && item.ownerId == user.uid)
                    else -> item.officialRole.value == roleFilter.key
                }
                if (!matchesRole) return@filter false

                if (statusFilter != StatusFilter.ALL) {
                    val latest = verificationsByPromise[item.id]?.firstOrNull()
                    val effective = latest?.verdict ?: item.status
                    if (effective.value != statusFilter.key) return@filter false
                }
                true
            }
        }
}

class KeptViewModel(
    private val repo: KeptRepository = KeptRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(KeptUiState(user = repo.auth.currentUser))
    val uiState: StateFlow<KeptUiState> = _uiState.asStateFlow()

    private var promisesListener: ListenerRegistration? = null
    private var verificationsListener: ListenerRegistration? = null
    private var endorsementsListener: ListenerRegistration? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val nextUser = firebaseAuth.currentUser
        _uiState.update { current ->
            current.copy(
                user = nextUser,
                roleFilter = if (nextUser == null && current.roleFilter == RoleFilter.SAVED) {
                    RoleFilter.ALL
                } else {
                    current.roleFilter
                },
            )
        }
    }

    init {
        repo.auth.addAuthStateListener(authListener)

        promisesListener = repo.observePublicPromises(
            onUpdate = { incoming ->
                _uiState.update { current ->
                    val incomingIds = incoming.map { it.id }.toSet()
                    val nextOrder = if (current.feedOrderIds.isEmpty()) {
                        incoming.map { it.id }.shuffled()
                    } else {
                        val existing = current.feedOrderIds.filter { it in incomingIds }
                        val existingSet = existing.toSet()
                        val added = incoming.filter { it.id !in existingSet }.map { it.id }
                        added + existing
                    }
                    current.copy(
                        loading = false,
                        allPromises = incoming,
                        feedOrderIds = nextOrder,
                    )
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(loading = false, snackbarMessage = msg) }
            },
        )

        verificationsListener = repo.observePublicVerifications(
            onUpdate = { list ->
                val grouped = list.groupBy { it.promiseId }
                _uiState.update { it.copy(verificationsByPromise = grouped) }
            },
            onError = { /* non-fatal */ },
        )

        endorsementsListener = repo.observePublicEndorsements { list ->
            _uiState.update { it.copy(endorsements = list) }
        }
    }

    override fun onCleared() {
        repo.auth.removeAuthStateListener(authListener)
        promisesListener?.remove()
        verificationsListener?.remove()
        endorsementsListener?.remove()
        super.onCleared()
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun setRoleFilter(filter: RoleFilter) {
        _uiState.update { it.copy(roleFilter = filter, shuffleVersion = it.shuffleVersion + 1) }
    }

    fun setStatusFilter(filter: StatusFilter) {
        _uiState.update { it.copy(statusFilter = filter, shuffleVersion = it.shuffleVersion + 1) }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                roleFilter = RoleFilter.ALL,
                statusFilter = StatusFilter.ALL,
                shuffleVersion = it.shuffleVersion + 1,
            )
        }
    }

    fun shuffleFeed() {
        _uiState.update { current ->
            val ids = if (current.feedOrderIds.isNotEmpty()) {
                current.feedOrderIds.shuffled()
            } else {
                current.allPromises.map { it.id }.shuffled()
            }
            current.copy(
                feedOrderIds = ids,
                shuffleVersion = current.shuffleVersion + 1,
                snackbarMessage = "Feed shuffled randomly",
            )
        }
    }

    suspend fun ensureSignedIn(activity: Activity): FirebaseUser? {
        repo.auth.currentUser?.let { return it }
        return try {
            val pending = repo.auth.pendingAuthResult
            val result = if (pending != null) {
                pending.await()
            } else {
                val provider = OAuthProvider.newBuilder("google.com")
                    .addCustomParameter("prompt", "select_account")
                    .build()
                repo.auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            val signedIn = result.user
            if (signedIn != null) {
                showMessage("Signed in as ${publicAuthorName(signedIn.displayName)}")
            }
            signedIn
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Google Sign-In cancelled.")
            null
        }
    }

    fun signInManually(activity: Activity) {
        viewModelScope.launch {
            ensureSignedIn(activity)
        }
    }

    fun signOut() {
        repo.auth.signOut()
        showMessage("Signed out")
    }

    fun toggleEndorse(activity: Activity, promiseId: String) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            val currentlyEndorsed = _uiState.value.endorsements.any {
                it.promiseId == promiseId && it.ownerId == activeUser.uid
            }
            _uiState.update { it.copy(endorsingPromiseId = promiseId) }
            try {
                val nowEndorsed = repo.toggleEndorsement(activeUser, promiseId, currentlyEndorsed)
                showMessage(if (nowEndorsed) "Saved & endorsed" else "Removed from saved")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not update endorsement.")
            } finally {
                _uiState.update { it.copy(endorsingPromiseId = null) }
            }
        }
    }

    suspend fun createPromise(
        activity: Activity,
        officialName: String,
        officialRole: OfficialRole,
        location: String,
        category: PolicyCategory,
        title: String,
        details: String,
        targetDate: String,
        status: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        backdropKey: BackdropKey,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            val newId = repo.createPromise(
                user = activeUser,
                officialName = officialName,
                officialRole = officialRole,
                location = location,
                category = category,
                title = title,
                details = details,
                targetDate = targetDate,
                status = status,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
                backdropKey = backdropKey,
            )
            _uiState.update { current ->
                current.copy(
                    roleFilter = RoleFilter.ALL,
                    statusFilter = StatusFilter.ALL,
                    feedOrderIds = listOf(newId) + current.feedOrderIds.filter { it != newId },
                    shuffleVersion = current.shuffleVersion + 1,
                    snackbarMessage = "Promise published to Kept",
                )
            }
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not publish promise.")
            false
        }
    }

    suspend fun submitVerification(
        activity: Activity,
        promiseId: String,
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createVerification(
                user = activeUser,
                promiseId = promiseId,
                verdict = verdict,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
                note = note,
            )
            showMessage("Confirmed as ${verdict.label} with source")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save source confirmation.")
            false
        }
    }

    fun deletePromise(promiseId: String) {
        viewModelScope.launch {
            try {
                repo.deletePromise(promiseId)
                showMessage("Promise removed")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not delete promise.")
            }
        }
    }

    fun deleteVerification(verificationId: String) {
        viewModelScope.launch {
            try {
                repo.deleteVerification(verificationId)
                showMessage("Verification removed")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not delete verification.")
            }
        }
    }
}
