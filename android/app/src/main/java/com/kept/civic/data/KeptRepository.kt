package com.kept.civic.data

import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.kept.civic.BuildConfig
import com.kept.civic.model.AccuracyFinding
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.ContributionReview
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.InvestigationVersion
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.Removal
import com.kept.civic.model.ResearchDepth
import com.kept.civic.model.ReviewItem
import com.kept.civic.model.ReviewOutcome
import com.kept.civic.model.ReviewedCollection
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.publicAuthorName
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

data class PromiseEndorsement(
    val id: String,
    val promiseId: String,
    val ownerId: String,
)

class KeptRepository {
    val auth = Firebase.auth
    private val db = Firebase.firestore(Firebase.app, BuildConfig.FIRESTORE_DATABASE_ID)

    // Lazy so the app still starts if Cloud Storage isn't set up yet; only photo uploads need it.
    private val storage by lazy { FirebaseStorage.getInstance() }

    private fun nowIsoMillis(): String = Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()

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
                        removal = doc.removal(),
                        updatedAt = doc.getString("updatedAt").orEmpty(),
                        imageUrl = doc.getString("imageUrl").orEmpty(),
                    ).let(SeedStoryCatalog::withCheckedSource)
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
                        removal = doc.removal(),
                    )
                }.sortedByDescending { it.createdAt }
                onUpdate(list)
            }
    }

    fun observePublicEndorsements(
        onUpdate: (List<PromiseEndorsement>) -> Unit,
    ): ListenerRegistration {
        return db.collection("endorsements")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().mapNotNull { doc ->
                    val promiseId = doc.getString("promiseId") ?: return@mapNotNull null
                    val ownerId = doc.getString("ownerId") ?: return@mapNotNull null
                    PromiseEndorsement(id = doc.id, promiseId = promiseId, ownerId = ownerId)
                }
                onUpdate(list)
            }
    }

    fun observePublicStoryActors(
        onUpdate: (List<StoryActor>) -> Unit,
    ): ListenerRegistration {
        return db.collection("story_actors")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    StoryActor(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        name = doc.getString("name").orEmpty(),
                        roleType = ActorRoleType.fromValue(doc.getString("roleType")),
                        roleSummary = doc.getString("roleSummary").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                }
                onUpdate(list)
            }
    }

    fun observePublicStoryEvents(
        onUpdate: (List<StoryEvent>) -> Unit,
    ): ListenerRegistration {
        return db.collection("story_events")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    StoryEvent(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        eventDate = doc.getString("eventDate").orEmpty(),
                        stage = TimelineStage.fromValue(doc.getString("stage")),
                        title = doc.getString("title").orEmpty(),
                        description = doc.getString("description").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                }
                onUpdate(list)
            }
    }

    fun observePublicStoryRecords(
        onUpdate: (List<StoryRecord>) -> Unit,
    ): ListenerRegistration {
        return db.collection("story_records")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    StoryRecord(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        recordType = StoryRecordType.fromValue(doc.getString("recordType")),
                        title = doc.getString("title").orEmpty(),
                        subtitle = doc.getString("subtitle").orEmpty(),
                        summary = doc.getString("summary").orEmpty(),
                        proposedUsd = doc.getLong("proposedUsd") ?: 0L,
                        allocatedUsd = doc.getLong("allocatedUsd") ?: 0L,
                        spentUsd = doc.getLong("spentUsd") ?: 0L,
                        progressPercent = (doc.getLong("progressPercent") ?: 0L).toInt().coerceIn(0, 100),
                        recipients = doc.getString("recipients").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                }
                onUpdate(list)
            }
    }

    fun observePublicInvestigations(
        onUpdate: (List<CommunityInvestigation>) -> Unit,
    ): ListenerRegistration {
        return db.collection("investigations")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    val rawNotes = (doc.get("revisionNotes") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    CommunityInvestigation(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        contributionType = InvestigationType.fromValue(doc.getString("contributionType")),
                        title = doc.getString("title").orEmpty(),
                        body = doc.getString("body").orEmpty(),
                        relatedPromiseId = doc.getString("relatedPromiseId").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        revisionCount = (doc.getLong("revisionCount") ?: 1L).toInt().coerceAtLeast(1),
                        revisionNotes = rawNotes,
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        updatedAt = doc.getString("updatedAt") ?: doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                        previousVersions = doc.previousVersions(),
                    )
                }
                onUpdate(list)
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
        imageUrl: String = "",
    ): String {
        val now = nowIsoMillis()
        val author = publicAuthorName(user.displayName)
        val payload = hashMapOf<String, Any>(
            "ownerId" to user.uid,
            "authorName" to author,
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
        if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl
        val ref = db.collection("promises").add(payload).await()

        runCatching {
            createStoryActor(
                user = user,
                promiseId = ref.id,
                name = officialName,
                roleType = ActorRoleType.PROMISOR,
                roleSummary = "Made the original public promise ($location).",
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
            createStoryEvent(
                user = user,
                promiseId = ref.id,
                eventDate = now.take(10),
                stage = TimelineStage.ANNOUNCED,
                title = "Original promise announced",
                description = title.take(380),
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
        }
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
            "createdAt" to nowIsoMillis(),
        )
        db.collection("verifications").add(payload).await()
    }

    suspend fun createStoryActor(
        user: FirebaseUser,
        promiseId: String,
        name: String,
        roleType: ActorRoleType,
        roleSummary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) {
        val payload = hashMapOf(
            "promiseId" to promiseId,
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "name" to name,
            "roleType" to roleType.value,
            "roleSummary" to roleSummary,
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "isPublic" to true,
            "createdAt" to nowIsoMillis(),
        )
        db.collection("story_actors").add(payload).await()
    }

    suspend fun createStoryEvent(
        user: FirebaseUser,
        promiseId: String,
        eventDate: String,
        stage: TimelineStage,
        title: String,
        description: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) {
        val payload = hashMapOf(
            "promiseId" to promiseId,
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "eventDate" to eventDate,
            "stage" to stage.value,
            "title" to title,
            "description" to description,
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "isPublic" to true,
            "createdAt" to nowIsoMillis(),
        )
        db.collection("story_events").add(payload).await()
    }

    suspend fun createStoryRecord(
        user: FirebaseUser,
        promiseId: String,
        recordType: StoryRecordType,
        title: String,
        subtitle: String,
        summary: String,
        proposedUsd: Long,
        allocatedUsd: Long,
        spentUsd: Long,
        progressPercent: Int,
        recipients: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) {
        val payload = hashMapOf(
            "promiseId" to promiseId,
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "recordType" to recordType.value,
            "title" to title,
            "subtitle" to subtitle,
            "summary" to summary,
            "proposedUsd" to proposedUsd.coerceAtLeast(0L),
            "allocatedUsd" to allocatedUsd.coerceAtLeast(0L),
            "spentUsd" to spentUsd.coerceAtLeast(0L),
            "progressPercent" to progressPercent.coerceIn(0, 100),
            "recipients" to recipients.trim().take(240),
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "isPublic" to true,
            "createdAt" to nowIsoMillis(),
        )
        db.collection("story_records").add(payload).await()
    }

    suspend fun createInvestigation(
        user: FirebaseUser,
        promiseId: String,
        contributionType: InvestigationType,
        title: String,
        body: String,
        relatedPromiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) {
        val now = nowIsoMillis()
        val initialNote = "Rev 1 (${formatShortDate(now)}): Initial submission"
        val payload = hashMapOf(
            "promiseId" to promiseId,
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "contributionType" to contributionType.value,
            "title" to title,
            "body" to body,
            "relatedPromiseId" to relatedPromiseId.trim(),
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "revisionCount" to 1,
            "revisionNotes" to listOf(initialNote),
            "isPublic" to true,
            "createdAt" to now,
            "updatedAt" to now,
        )
        db.collection("investigations").add(payload).await()
    }

    /**
     * Saves a new version. The text it replaces is kept in previousVersions (the rules require an exact
     * copy), so every version of an investigation stays in the Kept Archive.
     */
    suspend fun reviseInvestigation(
        existing: CommunityInvestigation,
        title: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        changeNote: String,
    ) {
        val now = nowIsoMillis()
        val ref = db.collection("investigations").document(existing.id)
        // Read the stored copy so the kept version matches it exactly.
        val stored = ref.get(Source.SERVER).await()
        val nextRev = (stored.getLong("revisionCount") ?: existing.revisionCount.toLong()).toInt() + 1
        val notes = (stored.get("revisionNotes") as? List<*>)?.mapNotNull { it as? String } ?: existing.revisionNotes
        val cleanNote = changeNote.trim().take(180)
        val entry = "Rev $nextRev (${formatShortDate(now)}): $cleanNote"
        val kept = (stored.get("previousVersions") as? List<*>).orEmpty() + mapOf(
            "title" to stored.getString("title").orEmpty(),
            "body" to stored.getString("body").orEmpty(),
            "sourceUrl" to stored.getString("sourceUrl").orEmpty(),
            "sourceTitle" to stored.getString("sourceTitle").orEmpty(),
            "sourceDomain" to stored.getString("sourceDomain").orEmpty(),
            "savedAt" to stored.getString("updatedAt").orEmpty(),
        )
        ref.update(
            mapOf(
                "title" to title,
                "body" to body,
                "sourceUrl" to sourceUrl,
                "sourceTitle" to sourceTitle,
                "sourceDomain" to sourceDomain,
                "revisionCount" to nextRev,
                "revisionNotes" to notes + entry,
                "previousVersions" to kept,
                "updatedAt" to now,
            ),
        ).await()
    }

    /**
     * Takes an item out of the feed without deleting it: it stays in the Kept Archive, marked as
     * removed. [reason] is optional for your own items; a moderator removing someone else's item
     * must give one (10+ characters).
     */
    suspend fun removeItem(collection: ArchivedCollection, itemId: String, uid: String, reason: String) {
        db.collection(collection.path).document(itemId).update(
            mapOf(
                "removedAt" to nowIsoMillis(),
                "removedBy" to uid,
                "removalReason" to reason.trim().take(200),
            ),
        ).await()
    }

    /** Uploads a prepared JPEG for [user] and returns its public download URL. */
    suspend fun uploadPromisePhoto(user: FirebaseUser, jpeg: ByteArray): String {
        val name = java.util.UUID.randomUUID().toString().replace("-", "") + ".jpg"
        val ref = storage.reference.child("promise_photos/${user.uid}/$name")
        val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
        ref.putBytes(jpeg, metadata).await()
        return ref.downloadUrl.await().toString()
    }

    /** Sets or clears (blank [imageUrl]) the photo on a promise the user owns. */
    suspend fun setPromisePhoto(promiseId: String, imageUrl: String, previousUrl: String) {
        val value: Any = if (imageUrl.isBlank()) FieldValue.delete() else imageUrl
        db.collection("promises").document(promiseId)
            .update(mapOf("imageUrl" to value, "updatedAt" to nowIsoMillis()))
            .await()
        if (previousUrl != imageUrl) deleteUploadedPhoto(previousUrl)
    }

    /** Best effort: removes a photo this app uploaded. Pasted web links are left alone. */
    suspend fun deleteUploadedPhoto(url: String) {
        if (!url.startsWith(STORAGE_URL_PREFIX)) return
        runCatching { storage.getReferenceFromUrl(url).delete().await() }
    }

    fun observePublicPoliticianRecords(
        onUpdate: (List<PoliticianRecord>) -> Unit,
    ): ListenerRegistration {
        return db.collection("politician_records")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    val actorName = doc.getString("actorName").orEmpty()
                    PoliticianRecord(
                        id = doc.id,
                        actorName = actorName,
                        actorKey = doc.getString("actorKey") ?: actorName.trim().lowercase(Locale.US),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        entryType = PoliticianRecordType.fromValue(doc.getString("entryType")),
                        title = doc.getString("title").orEmpty(),
                        metaLabel = doc.getString("metaLabel").orEmpty(),
                        summary = doc.getString("summary").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        isPublic = doc.getBoolean("isPublic") ?: true,
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                        promiseId = doc.getString("promiseId").orEmpty(),
                    )
                }
                onUpdate(list)
            }
    }

    suspend fun createPoliticianRecord(
        user: FirebaseUser,
        actorName: String,
        entryType: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        promiseId: String = "",
    ) {
        val cleanName = actorName.trim()
        val payload = hashMapOf<String, Any>(
            "actorName" to cleanName,
            "actorKey" to cleanName.lowercase(Locale.US),
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "entryType" to entryType.value,
            "title" to title,
            "metaLabel" to metaLabel,
            "summary" to summary,
            "sourceUrl" to sourceUrl,
            "sourceTitle" to sourceTitle,
            "sourceDomain" to sourceDomain,
            "isPublic" to true,
            "createdAt" to nowIsoMillis(),
        )
        if (promiseId.isNotBlank()) payload["promiseId"] = promiseId
        db.collection("politician_records").add(payload).await()
    }

    /**
     * Whether [uid] is a moderator: a document at moderators/{uid}, which can only be created in
     * the Firebase console. The rules let people read only their own entry.
     */
    fun observeModerator(uid: String, onUpdate: (Boolean) -> Unit): ListenerRegistration {
        return db.collection("moderators").document(uid)
            .addSnapshotListener { snap, err ->
                onUpdate(err == null && snap?.exists() == true)
            }
    }

    fun observePublicReviews(onUpdate: (List<ContributionReview>) -> Unit): ListenerRegistration {
        return db.collection("reviews")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().mapNotNull { doc ->
                    val collection = ReviewedCollection.fromValue(doc.getString("itemCollection")) ?: return@mapNotNull null
                    val outcome = ReviewOutcome.fromValue(doc.getString("outcome")) ?: return@mapNotNull null
                    ContributionReview(
                        id = doc.id,
                        itemCollection = collection,
                        itemId = doc.getString("itemId").orEmpty(),
                        promiseId = doc.getString("promiseId").orEmpty(),
                        contributorId = doc.getString("contributorId").orEmpty(),
                        moderatorId = doc.getString("moderatorId").orEmpty(),
                        outcome = outcome,
                        accuracy = AccuracyFinding.fromValue(doc.getString("accuracy")),
                        depth = ResearchDepth.fromValue(doc.getString("depth")),
                        integrityConcern = doc.getBoolean("integrityConcern") ?: false,
                        reason = doc.getString("reason").orEmpty(),
                        contributedAt = doc.getString("contributedAt").orEmpty(),
                        revision = (doc.getLong("revision") ?: 1L).toInt(),
                        history = (doc.get("history") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                        createdAt = doc.getString("createdAt").orEmpty(),
                        updatedAt = doc.getString("updatedAt").orEmpty(),
                    )
                }
                onUpdate(list)
            }
    }

    /**
     * Records a moderator's decision on a contribution, or revises an earlier one. A revision
     * keeps the earlier decision in the review's public history. Points follow the outcome.
     */
    suspend fun submitReview(
        moderator: FirebaseUser,
        item: ReviewItem,
        outcome: ReviewOutcome,
        accuracy: AccuracyFinding,
        depth: ResearchDepth,
        integrityConcern: Boolean,
        reason: String,
        existing: ContributionReview?,
    ) {
        val now = nowIsoMillis()
        val ref = db.collection("reviews").document(item.reviewId)
        val history = existing?.let {
            val entry = "Rev ${it.revision} (${formatShortDate(it.updatedAt)}): ${it.outcome.label}, " +
                "${it.accuracy.label.lowercase()}, ${it.depth.label.lowercase()}. ${it.reason}"
            it.history + entry.take(300)
        }.orEmpty()
        val payload = hashMapOf<String, Any>(
            "itemCollection" to item.collection.value,
            "itemId" to item.id,
            "promiseId" to item.promiseId,
            "contributorId" to item.ownerId,
            "moderatorId" to moderator.uid,
            "outcome" to outcome.value,
            "points" to outcome.points,
            "accuracy" to accuracy.value,
            "depth" to depth.value,
            "integrityConcern" to integrityConcern,
            "reason" to reason.trim(),
            "contributedAt" to (existing?.contributedAt ?: item.createdAt),
            "revision" to (existing?.revision?.plus(1) ?: 1),
            "history" to history,
            "isPublic" to true,
            "createdAt" to (existing?.createdAt ?: now),
            "updatedAt" to now,
        )
        ref.set(payload).await()
    }

    /** Live ratings for every source in one story. */
    fun observeSourceRatings(
        promiseId: String,
        onUpdate: (List<SourceRating>) -> Unit,
    ): ListenerRegistration {
        return db.collection("source_ratings")
            .whereEqualTo("promiseId", promiseId)
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents.orEmpty().map { doc ->
                    SourceRating(
                        id = doc.id,
                        promiseId = doc.getString("promiseId").orEmpty(),
                        sourceKey = doc.getString("sourceKey").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        relevance = doc.getString("relevance").orEmpty(),
                        context = doc.getString("context").orEmpty(),
                        accuracy = doc.getString("accuracy").orEmpty(),
                        basedOnUrl = doc.getString("basedOnUrl").orEmpty(),
                        createdAt = doc.getString("createdAt").orEmpty(),
                        updatedAt = doc.getString("updatedAt").orEmpty(),
                    )
                }
                onUpdate(list)
            }
    }

    /**
     * Saves the user's one rating of a source (creating or replacing it), or removes it when
     * every answer is cleared. [existing] is the user's current rating document, if any.
     */
    suspend fun saveSourceRating(
        user: FirebaseUser,
        promiseId: String,
        sourceUrl: String,
        relevance: String,
        context: String,
        accuracy: String,
        basedOnUrl: String,
        existing: SourceRating?,
    ) {
        // Keep the link exactly as first saved: the rules lock it once the rating exists.
        val url = existing?.sourceUrl ?: sourceUrl
        val docId = existing?.id ?: SourceKeys.ratingDocId(promiseId, url, user.uid)
        val ref = db.collection("source_ratings").document(docId)
        if (relevance.isEmpty() && context.isEmpty() && accuracy.isEmpty() && basedOnUrl.isEmpty()) {
            if (existing != null) ref.delete().await()
            return
        }
        val now = nowIsoMillis()
        val payload = hashMapOf<String, Any>(
            "promiseId" to promiseId,
            "sourceKey" to (existing?.sourceKey ?: SourceKeys.key(url)),
            "sourceUrl" to url,
            "ownerId" to user.uid,
            "relevance" to relevance,
            "context" to context,
            "accuracy" to accuracy,
            "basedOnUrl" to basedOnUrl,
            "isPublic" to true,
            "createdAt" to (existing?.createdAt ?: now),
            "updatedAt" to now,
        )
        ref.set(payload).await()
    }

    suspend fun toggleEndorsement(
        user: FirebaseUser,
        promiseId: String,
        currentlyEndorsed: Boolean,
    ): Boolean {
        val docId = "${promiseId}_${user.uid}"
        val ref = db.collection("endorsements").document(docId)
        return if (currentlyEndorsed) {
            ref.delete().await()
            false
        } else {
            val payload = hashMapOf(
                "promiseId" to promiseId,
                "ownerId" to user.uid,
                "isPublic" to true,
                "createdAt" to nowIsoMillis(),
            )
            ref.set(payload).await()
            true
        }
    }
}

private const val STORAGE_URL_PREFIX = "https://firebasestorage.googleapis.com/"

/** The collections the Kept Archive keeps: items in them are removed, never deleted, from the app. */
enum class ArchivedCollection(val path: String) {
    PROMISES("promises"),
    VERIFICATIONS("verifications"),
    STORY_ACTORS("story_actors"),
    STORY_EVENTS("story_events"),
    STORY_RECORDS("story_records"),
    INVESTIGATIONS("investigations"),
    POLITICIAN_RECORDS("politician_records"),
    NEWSROOM_POSTS("newsroom_posts"),
    NEWSROOM_EVIDENCE("newsroom_evidence"),
    COMMUNITY_THREADS("community_threads"),
    COMMUNITY_REPLIES("community_replies"),
}

internal fun DocumentSnapshot.removal(): Removal? {
    val at = getString("removedAt").orEmpty()
    if (at.isBlank()) return null
    return Removal(at = at, by = getString("removedBy").orEmpty(), reason = getString("removalReason").orEmpty())
}

private fun DocumentSnapshot.previousVersions(): List<InvestigationVersion> =
    (get("previousVersions") as? List<*>).orEmpty().mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        fun str(key: String) = m[key] as? String ?: ""
        InvestigationVersion(
            title = str("title"),
            body = str("body"),
            sourceUrl = str("sourceUrl"),
            sourceTitle = str("sourceTitle"),
            sourceDomain = str("sourceDomain"),
            savedAt = str("savedAt"),
        )
    }
