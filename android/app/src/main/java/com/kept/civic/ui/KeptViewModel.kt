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
import com.kept.civic.data.SeedStoryCatalog
import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RelatedStoryLink
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.publicAuthorName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class KeptUiState(
    val user: FirebaseUser? = null,
    val loading: Boolean = true,
    val allPromises: List<CivicPromise> = emptyList(),
    val feedOrderIds: List<String> = emptyList(),
    val verificationsByPromise: Map<String, List<SourceVerification>> = emptyMap(),
    val endorsements: List<PromiseEndorsement> = emptyList(),
    val firestoreActors: List<StoryActor> = emptyList(),
    val firestoreEvents: List<StoryEvent> = emptyList(),
    val firestoreRecords: List<StoryRecord> = emptyList(),
    val roleFilter: RoleFilter = RoleFilter.ALL,
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val endorsingPromiseId: String? = null,
    val jumpTargetPromiseId: String? = null,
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

    val allActors: List<StoryActor>
        get() {
            val activeIds = allPromises.map { it.id }.toSet()
            val seeded = SeedStoryCatalog.actors.filter { it.promiseId in activeIds }
            val combined = seeded + firestoreActors
            val promisesWithPromisor = combined
                .filter { it.roleType == ActorRoleType.PROMISOR }
                .map { it.promiseId }
                .toSet()
            val implicitPromisors = allPromises
                .filter { it.id !in promisesWithPromisor }
                .map { p ->
                    StoryActor(
                        id = "implicit-promisor-${p.id}",
                        promiseId = p.id,
                        ownerId = p.ownerId,
                        authorName = p.authorName,
                        name = p.officialName,
                        roleType = ActorRoleType.PROMISOR,
                        roleSummary = "Made the original promise (${p.location}).",
                        sourceUrl = p.sourceUrl,
                        sourceTitle = p.sourceTitle,
                        sourceDomain = p.sourceDomain,
                        isPublic = true,
                        createdAt = p.createdAt,
                        isSeedFallback = true,
                    )
                }
            return combined + implicitPromisors
        }

    fun actorsForPromise(promiseId: String): List<StoryActor> {
        return allActors
            .filter { it.promiseId == promiseId }
            .sortedBy { it.roleType.ordinal }
    }

    fun eventsForPromise(promiseId: String): List<StoryEvent> {
        val seeded = SeedStoryCatalog.events.filter { it.promiseId == promiseId }
        val live = firestoreEvents.filter { it.promiseId == promiseId }
        return (seeded + live).sortedBy { it.createdAt }
    }

    fun recordsForPromise(promiseId: String): List<StoryRecord> {
        val seeded = SeedStoryCatalog.records.filter { it.promiseId == promiseId }
        val live = firestoreRecords.filter { it.promiseId == promiseId }
        return (seeded + live).sortedByDescending { it.createdAt }
    }

    fun effectiveStatusFor(promise: CivicPromise): PromiseStatus {
        return verificationsByPromise[promise.id]?.firstOrNull()?.verdict ?: promise.status
    }

    fun involvementsForActorName(actorName: String): List<ActorInvolvement> {
        val target = actorName.trim().lowercase(Locale.US)
        val promisesById = allPromises.associateBy { it.id }
        return allActors
            .filter { it.name.trim().lowercase(Locale.US) == target }
            .mapNotNull { actor ->
                val promise = promisesById[actor.promiseId] ?: return@mapNotNull null
                ActorInvolvement(
                    actor = actor,
                    promise = promise,
                    effectiveStatus = effectiveStatusFor(promise),
                )
            }
            .distinctBy { "${it.promise.id}:${it.actor.roleType.value}" }
    }

    /**
     * Builds the documented Political Relationship Map around a chosen person or organization,
     * connecting them to co-involved officials, councils, departments, organizations, and
     * promises/projects with cited sources.
     */
    fun relationshipEdgesForActor(actorName: String): List<RelationshipEdge> {
        val normalizedCenter = actorName.trim().lowercase(Locale.US)
        val involvements = involvementsForActorName(actorName)
        if (involvements.isEmpty()) return emptyList()

        val edges = mutableListOf<RelationshipEdge>()
        val seenKeys = mutableSetOf<String>()

        // 1. Connect to every Promise / Project this actor is involved in
        for (inv in involvements) {
            val promiseKey = "promise:${inv.promise.id}"
            if (seenKeys.add(promiseKey)) {
                edges += RelationshipEdge(
                    id = promiseKey,
                    targetName = inv.promise.title,
                    targetKind = GraphNodeKind.PROMISE,
                    relationshipLabel = inv.actor.roleType.label,
                    documentedSummary = inv.actor.roleSummary,
                    sourceUrl = inv.actor.sourceUrl,
                    sourceDomain = inv.actor.sourceDomain,
                    linkedPromiseId = inv.promise.id,
                    linkedStatus = inv.effectiveStatus,
                    actorRole = inv.actor.roleType,
                )
            }

            // 2. Connect to every co-involved Person / Council / Department / Organization on the same story
            val coActors = actorsForPromise(inv.promise.id)
                .filter { it.name.trim().lowercase(Locale.US) != normalizedCenter }
            for (co in coActors) {
                val coKey = "actor:${co.name.trim().lowercase(Locale.US)}"
                if (seenKeys.add(coKey)) {
                    val kind = when (co.roleType) {
                        ActorRoleType.PROMISOR -> GraphNodeKind.POLITICIAN
                        ActorRoleType.DECISION_MAKER -> GraphNodeKind.COUNCIL
                        ActorRoleType.IMPLEMENTER -> GraphNodeKind.DEPARTMENT
                        ActorRoleType.FUNDER,
                        ActorRoleType.AFFECTED_PARTY,
                        ActorRoleType.OVERSIGHT,
                        -> GraphNodeKind.ORGANIZATION
                    }
                    edges += RelationshipEdge(
                        id = coKey,
                        targetName = co.name,
                        targetKind = kind,
                        relationshipLabel = co.roleType.label,
                        documentedSummary = "Co-involved on \"${inv.promise.title}\": ${co.roleSummary}",
                        sourceUrl = co.sourceUrl,
                        sourceDomain = co.sourceDomain,
                        linkedPromiseId = inv.promise.id,
                        linkedStatus = inv.effectiveStatus,
                        actorRole = co.roleType,
                    )
                }
            }
        }
        return edges
    }

    /** Finds related stories connected via shared actors, same policy category, or same location. */
    fun relatedStoriesFor(promise: CivicPromise): List<RelatedStoryLink> {
        val currentActorNames = actorsForPromise(promise.id)
            .map { it.name.trim().lowercase(Locale.US) }
            .toSet()

        return allPromises
            .filter { it.id != promise.id }
            .mapNotNull { candidate ->
                val candidateActors = actorsForPromise(candidate.id)
                val sharedActor = candidateActors.firstOrNull {
                    it.name.trim().lowercase(Locale.US) in currentActorNames
                }
                val reason = when {
                    sharedActor != null -> "Shared stakeholder: ${sharedActor.name}"
                    candidate.location.equals(promise.location, ignoreCase = true) ->
                        "Same location: ${candidate.location}"
                    candidate.category == promise.category ->
                        "Same policy area: ${candidate.category.label}"
                    else -> null
                } ?: return@mapNotNull null

                RelatedStoryLink(
                    promise = candidate,
                    effectiveStatus = effectiveStatusFor(candidate),
                    connectionReason = reason,
                )
            }
            .take(5)
    }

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
                    val effective = effectiveStatusFor(item)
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
    private var actorsListener: ListenerRegistration? = null
    private var eventsListener: ListenerRegistration? = null
    private var recordsListener: ListenerRegistration? = null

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

        actorsListener = repo.observePublicStoryActors { list ->
            _uiState.update { it.copy(firestoreActors = list) }
        }

        eventsListener = repo.observePublicStoryEvents { list ->
            _uiState.update { it.copy(firestoreEvents = list) }
        }

        recordsListener = repo.observePublicStoryRecords { list ->
            _uiState.update { it.copy(firestoreRecords = list) }
        }
    }

    override fun onCleared() {
        repo.auth.removeAuthStateListener(authListener)
        promisesListener?.remove()
        verificationsListener?.remove()
        endorsementsListener?.remove()
        actorsListener?.remove()
        eventsListener?.remove()
        recordsListener?.remove()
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

    fun jumpToPromise(promiseId: String) {
        _uiState.update { current ->
            val updatedOrder = listOf(promiseId) + current.feedOrderIds.filter { it != promiseId }
            current.copy(
                roleFilter = RoleFilter.ALL,
                statusFilter = StatusFilter.ALL,
                feedOrderIds = updatedOrder,
                jumpTargetPromiseId = promiseId,
                shuffleVersion = current.shuffleVersion + 1,
            )
        }
    }

    fun clearJumpTarget() {
        _uiState.update { it.copy(jumpTargetPromiseId = null) }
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

    suspend fun addStoryActor(
        activity: Activity,
        promiseId: String,
        name: String,
        roleType: ActorRoleType,
        roleSummary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createStoryActor(
                user = activeUser,
                promiseId = promiseId,
                name = name,
                roleType = roleType,
                roleSummary = roleSummary,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
            showMessage("Added $name (${roleType.label}) to story")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not add person or organization.")
            false
        }
    }

    suspend fun addStoryEvent(
        activity: Activity,
        promiseId: String,
        eventDate: String,
        stage: TimelineStage,
        title: String,
        description: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createStoryEvent(
                user = activeUser,
                promiseId = promiseId,
                eventDate = eventDate,
                stage = stage,
                title = title,
                description = description,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
            showMessage("Added milestone to story timeline")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not add timeline event.")
            false
        }
    }

    suspend fun addStoryRecord(
        activity: Activity,
        promiseId: String,
        recordType: StoryRecordType,
        title: String,
        subtitle: String,
        summary: String,
        allocatedUsd: Long,
        spentUsd: Long,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createStoryRecord(
                user = activeUser,
                promiseId = promiseId,
                recordType = recordType,
                title = title,
                subtitle = subtitle,
                summary = summary,
                allocatedUsd = allocatedUsd,
                spentUsd = spentUsd,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
            showMessage("Added ${recordType.label.lowercase()} record to story")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not add story record.")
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

    fun deleteStoryActor(actorId: String) {
        viewModelScope.launch {
            try {
                repo.deleteStoryActor(actorId)
                showMessage("Removed stakeholder from story")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not remove stakeholder.")
            }
        }
    }

    fun deleteStoryEvent(eventId: String) {
        viewModelScope.launch {
            try {
                repo.deleteStoryEvent(eventId)
                showMessage("Removed timeline event")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not remove timeline event.")
            }
        }
    }

    fun deleteStoryRecord(recordId: String) {
        viewModelScope.launch {
            try {
                repo.deleteStoryRecord(recordId)
                showMessage("Removed record from story")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not remove record.")
            }
        }
    }
}
