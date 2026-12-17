package com.kept.civic.data

import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.kept.civic.BuildConfig
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.publicAuthorName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

data class EndorseResult(val endorsed: Boolean, val endorseCount: Int)

class KeptRepository {
    val auth = Firebase.auth
    private val db = Firebase.firestore(Firebase.app, BuildConfig.FIRESTORE_DATABASE_ID)

    fun observePublicPromises(
        onUpdate: (List<CivicPromise>) -> Unit,
        onError: (String) -> Unit,
    ): ListenerRegistration {
        return db.collection("promises")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.message ?: "Unable to load promises.")
                    return@addSnapshotListener
                }
                val docs = snap?.documents.orEmpty().map { doc ->
                    CivicPromise(
                        id = doc.id,
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        officialName = doc.getString("officialName").orEmpty(),
                        officialRole = OfficialRole.fromValue(doc.getString("officialRole")),
                        location = doc.getString("location").orEmpty(),
                        category = PolicyCategory.fromValue(doc.getString("category")),
                        title = doc.getString("title").orEmpty(),
                        details = doc.getString("details").orEmpty(),
                        targetDate = doc.getString("targetDate").orEmpty(),
                        status = PromiseStatus.fromValue(doc.getString("status")),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        backdropKey = BackdropKey.fromValue(doc.getString("backdropKey")),
                        endorseCount = (doc.getLong("endorseCount") ?: 0L).toInt(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        updatedAt = doc.getString("updatedAt").orEmpty(),
                    )
                }
                onUpdate(docs)
            }
    }

    fun observePublicVerifications(
        onUpdate: (List<SourceVerification>) -> Unit,
        onError: (String) -> Unit,
    ): ListenerRegistration {
        return db.collection("verifications")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.message ?: "Unable to load source verifications.")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().map { doc ->
                    SourceVerification(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        verdict = PromiseStatus.fromValue(doc.getString("verdict")),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        note = doc.getString("note").orEmpty(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                    )
                }.sortedByDescending { it.createdAt }
                onUpdate(list)
            }
    }

    fun observeUserEndorsements(
        userId: String,
        onUpdate: (Set<String>) -> Unit,
    ): ListenerRegistration {
        return db.collection("endorsements")
            .whereEqualTo("ownerId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val ids = snap?.documents.orEmpty()
                    .mapNotNull { it.getString("promiseId") }
                    .toSet()
                onUpdate(ids)
            }
    }

    suspend fun createPromise(
        user: FirebaseUser,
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
    ): String {
        val now = Instant.now().toString()
        val payload = hashMapOf(
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "officialName" to officialName,
            "officialRole" to officialRole.value,
            "location" to location,
            "category" to category.value,
            "title" to title,
            "details" to details,
            "targetDate" to targetDate,
            "status" to status.value,
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "backdropKey" to backdropKey.value,
            "endorseCount" to 0,
            "isPublic" to true,
            "createdAt" to now,
            "updatedAt" to now,
        )
        val ref = db.collection("promises").add(payload).await()
        return ref.id
    }

    suspend fun createVerification(
        user: FirebaseUser,
        promiseId: String,
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) {
        val payload = hashMapOf(
            "promiseId" to promiseId,
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "verdict" to verdict.value,
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "note" to note,
            "isPublic" to true,
            "createdAt" to Instant.now().toString(),
        )
        db.collection("verifications").add(payload).await()
    }

    suspend fun deletePromise(promiseId: String) {
        db.collection("promises").document(promiseId).delete().await()
    }

    suspend fun deleteVerification(verificationId: String) {
        db.collection("verifications").document(verificationId).delete().await()
    }

    suspend fun toggleEndorsement(user: FirebaseUser, promiseId: String): EndorseResult {
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Unable to obtain authentication token.")
        val encodedId = URLEncoder.encode(promiseId, "UTF-8")
        val endpoint = "${BuildConfig.KEPT_API_BASE_URL}/api/promises/$encodedId/endorse"

        return withContext(Dispatchers.IO) {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json")
            }
            try {
                conn.outputStream.use { it.write("{}".toByteArray()) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val msg = runCatching { JSONObject(body).optString("error") }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { "Unable to update endorsement (HTTP $code)." }
                    throw IllegalStateException(msg)
                }
                val json = JSONObject(body)
                EndorseResult(
                    endorsed = json.optBoolean("endorsed", false),
                    endorseCount = json.optInt("endorseCount", 0),
                )
            } finally {
                conn.disconnect()
            }
        }
    }
}
