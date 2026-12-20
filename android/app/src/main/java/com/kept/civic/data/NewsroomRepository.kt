package com.kept.civic.data

import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.kept.civic.BuildConfig
import com.kept.civic.model.CommunityKind
import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.FactCheckRating
import com.kept.civic.model.NewsAction
import com.kept.civic.model.NewsCorrection
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsEvidence
import com.kept.civic.model.NewsEvidenceType
import com.kept.civic.model.NewsHistoryEntry
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSection
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.NewsStatus
import com.kept.civic.model.NewsVersion
import com.kept.civic.model.publicAuthorName
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Kept Newsroom reports, the evidence others add to them, and Kept Community discussions.
 *
 * The Firestore rules hold the editorial process: reports start as private drafts, only a
 * moderator (never an author) can publish one, published text is revised with the old text
 * kept, and corrections and the editorial history can't be changed or taken out.
 */
class NewsroomRepository {
    private val db = Firebase.firestore(Firebase.app, BuildConfig.FIRESTORE_DATABASE_ID)
    private val storage by lazy { FirebaseStorage.getInstance() }

    private fun now(): String = Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()

    // ---------------------------------------------------------------------------------------
    // Reports
    // ---------------------------------------------------------------------------------------

    fun observePublicPosts(onUpdate: (List<NewsPost>) -> Unit, onError: (String) -> Unit): ListenerRegistration =
        db.collection(POSTS).whereEqualTo("isPublic", true).addSnapshotListener { snap, err ->
            if (err != null) {
                onError(err.message ?: "Unable to load the Newsroom.")
                return@addSnapshotListener
            }
            onUpdate(snap?.documents.orEmpty().mapNotNull { it.toNewsPost() })
        }

    /**
     * The signed-in person's own reports, the ones they co-write, and the ones they're invited
     * to, drafts included. Three queries, because the rules let each person list only these.
     */
    fun observeMyPosts(uid: String, onUpdate: (List<NewsPost>) -> Unit): List<ListenerRegistration> {
        val parts = arrayOfNulls<List<NewsPost>>(3)
        fun emit() = onUpdate(parts.filterNotNull().flatten().distinctBy { it.id })
        val queries = listOf(
            db.collection(POSTS).whereEqualTo("ownerId", uid),
            db.collection(POSTS).whereArrayContains("coAuthorIds", uid),
            db.collection(POSTS).whereArrayContains("inviteIds", uid),
        )
        return queries.mapIndexed { i, q ->
            q.addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                parts[i] = snap?.documents.orEmpty().mapNotNull { it.toNewsPost() }
                emit()
            }
        }
    }

    /** Reports waiting for a moderator. Only moderators can list these. */
    fun observeReviewQueue(onUpdate: (List<NewsPost>) -> Unit): ListenerRegistration =
        db.collection(POSTS).whereEqualTo("status", NewsStatus.IN_REVIEW.value).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            onUpdate(snap?.documents.orEmpty().mapNotNull { it.toNewsPost() })
        }

    /** Starts a private draft and returns its ID. */
    suspend fun createDraft(user: FirebaseUser, draft: NewsDraft): String {
        val ref = db.collection(POSTS).document()
        val at = now()
        val payload = hashMapOf<String, Any>(
            "ownerId" to user.uid,
            "authorName" to publicAuthorName(user.displayName),
            "coAuthorIds" to emptyList<String>(),
            "coAuthorNames" to emptyMap<String, String>(),
            "inviteIds" to draft.invites.map { it.uid },
            "inviteNames" to draft.invites.associate { it.uid to it.name },
            "status" to NewsStatus.DRAFT.value,
            "isPublic" to false,
            "createdAt" to at,
            "publishedAt" to "",
            "reviewedBy" to "",
            "reviewNote" to "",
            "reviewedAt" to "",
            "revisionCount" to 1,
            "previousVersions" to emptyList<Any>(),
            "corrections" to emptyList<Any>(),
            "history" to emptyList<Any>(),
        )
        payload.putAll(contentOf(draft, at, ref.id))
        ref.set(payload).await()
        return ref.id
    }

    suspend fun saveDraft(post: NewsPost, draft: NewsDraft) {
        db.collection(POSTS).document(post.id).update(contentOf(draft, now(), post.id)).await()
    }

    /** The owner invites people or takes invitations back. Co-authors who accepted stay. */
    suspend fun setInvites(post: NewsPost, invites: List<NewsPerson>) {
        db.collection(POSTS).document(post.id).update(
            mapOf(
                "inviteIds" to invites.map { it.uid },
                "inviteNames" to invites.associate { it.uid to it.name },
                "coAuthorIds" to post.coAuthors.map { it.uid },
                "coAuthorNames" to post.coAuthors.associate { it.uid to it.name },
                "updatedAt" to now(),
            ),
        ).await()
    }

    /** The owner takes a co-author off a report before it's published. */
    suspend fun removeCoAuthor(post: NewsPost, uid: String) {
        val team = post.coAuthors.filter { it.uid != uid }
        db.collection(POSTS).document(post.id).update(
            mapOf(
                "coAuthorIds" to team.map { it.uid },
                "coAuthorNames" to team.associate { it.uid to it.name },
                "inviteIds" to post.invites.map { it.uid },
                "inviteNames" to post.invites.associate { it.uid to it.name },
                "updatedAt" to now(),
            ),
        ).await()
    }

    /** An invited person joins the byline, under their own public name. */
    suspend fun acceptInvite(post: NewsPost, user: FirebaseUser) {
        val invites = post.invites.filter { it.uid != user.uid }
        val team = post.coAuthors + NewsPerson(user.uid, publicAuthorName(user.displayName))
        writeTeam(post.id, team, invites)
    }

    suspend fun declineInvite(post: NewsPost, uid: String) {
        writeTeam(post.id, post.coAuthors, post.invites.filter { it.uid != uid })
    }

    /** A co-author leaves a report that isn't published yet. */
    suspend fun leave(post: NewsPost, uid: String) {
        writeTeam(post.id, post.coAuthors.filter { it.uid != uid }, post.invites)
    }

    private suspend fun writeTeam(postId: String, team: List<NewsPerson>, invites: List<NewsPerson>) {
        db.collection(POSTS).document(postId).update(
            mapOf(
                "coAuthorIds" to team.map { it.uid },
                "coAuthorNames" to team.associate { it.uid to it.name },
                "inviteIds" to invites.map { it.uid },
                "inviteNames" to invites.associate { it.uid to it.name },
            ),
        ).await()
    }

    /** Saves the latest text and sends the report to a moderator. */
    suspend fun submit(post: NewsPost, uid: String, draft: NewsDraft) {
        val at = now()
        val update = HashMap<String, Any>(contentOf(draft, at, post.id))
        update["status"] = NewsStatus.IN_REVIEW.value
        update["history"] = historyWith(post, at, uid, NewsAction.SUBMITTED, "")
        db.collection(POSTS).document(post.id).update(update).await()
    }

    suspend fun withdraw(post: NewsPost, uid: String) {
        val at = now()
        db.collection(POSTS).document(post.id).update(
            mapOf(
                "status" to NewsStatus.DRAFT.value,
                "history" to historyWith(post, at, uid, NewsAction.WITHDRAWN, ""),
                "updatedAt" to at,
            ),
        ).await()
    }

    /** A moderator publishes, returns or declines a report in review, with a written reason. */
    suspend fun decide(post: NewsPost, moderatorUid: String, status: NewsStatus, note: String) {
        val action = when (status) {
            NewsStatus.PUBLISHED -> NewsAction.PUBLISHED
            NewsStatus.RETURNED -> NewsAction.RETURNED
            NewsStatus.DECLINED -> NewsAction.DECLINED
            else -> error("A moderator can only publish, return or decline a report.")
        }
        val at = now()
        val reason = note.trim().take(500)
        db.collection(POSTS).document(post.id).update(
            mapOf(
                "status" to status.value,
                "isPublic" to (status == NewsStatus.PUBLISHED),
                "publishedAt" to if (status == NewsStatus.PUBLISHED) at else "",
                "reviewedBy" to moderatorUid,
                "reviewNote" to reason,
                "reviewedAt" to at,
                "history" to historyWith(post, at, moderatorUid, action, reason),
            ),
        ).await()
    }

    /**
     * Revises a published report. The text and sources it replaces are kept exactly, as an
     * earlier version anyone can read, and [note] says what changed.
     */
    suspend fun revise(post: NewsPost, uid: String, draft: NewsDraft, note: String) {
        val at = now()
        val content = contentOf(draft, at, post.id)
        val previous = hashMapOf<String, Any>(
            "headline" to post.headline,
            "body" to post.body,
            "claim" to post.claim,
            "claimBy" to post.claimBy,
            "rating" to (post.rating?.value ?: ""),
            "sourceKinds" to post.sources.map { it.kind.value },
            "sourceUrls" to post.sources.map { it.url },
            "sourceTitles" to post.sources.map { it.title },
            "savedAt" to post.updatedAt,
        )
        val update = hashMapOf<String, Any>(
            "headline" to content.getValue("headline"),
            "body" to content.getValue("body"),
            "claim" to content.getValue("claim"),
            "claimBy" to content.getValue("claimBy"),
            "rating" to content.getValue("rating"),
            "sourceKinds" to content.getValue("sourceKinds"),
            "sourceUrls" to content.getValue("sourceUrls"),
            "sourceTitles" to content.getValue("sourceTitles"),
            "relatedPromiseIds" to content.getValue("relatedPromiseIds"),
            "relatedPostIds" to content.getValue("relatedPostIds"),
            "breaking" to content.getValue("breaking"),
            "updatedAt" to at,
            "revisionCount" to post.revisionCount + 1,
            "previousVersions" to post.rawVersions() + previous,
            "history" to historyWith(post, at, uid, NewsAction.REVISED, note.trim().take(500)),
        )
        db.collection(POSTS).document(post.id).update(update).await()
    }

    /** Adds a public correction. It can't be edited or taken out afterwards. */
    suspend fun addCorrection(post: NewsPost, uid: String, byName: String, text: String) {
        val at = now()
        val clean = text.trim().take(500)
        val corrections = post.corrections.map { it.toMap() } +
            mapOf("at" to at, "by" to uid, "byName" to byName.take(80), "text" to clean)
        db.collection(POSTS).document(post.id).update(
            mapOf(
                "corrections" to corrections,
                "history" to historyWith(post, at, uid, NewsAction.CORRECTED, clean),
            ),
        ).await()
    }

    /** Throws away a draft that was never published. */
    suspend fun deleteDraft(postId: String) {
        db.collection(POSTS).document(postId).delete().await()
    }

    /** Uploads a PDF to attach to a report and returns its public link. */
    suspend fun uploadDocument(user: FirebaseUser, pdf: ByteArray): String {
        val name = java.util.UUID.randomUUID().toString().replace("-", "") + ".pdf"
        val ref = storage.reference.child("newsroom_docs/${user.uid}/$name")
        val metadata = StorageMetadata.Builder().setContentType("application/pdf").build()
        ref.putBytes(pdf, metadata).await()
        return ref.downloadUrl.await().toString()
    }

    private fun contentOf(d: NewsDraft, at: String, postId: String): Map<String, Any> {
        val factCheck = d.kind == NewsKind.FACT_CHECK
        val sources = d.sources.take(Newsroom.MAX_SOURCES)
        return mapOf(
            "kind" to d.kind.value,
            "section" to d.section.value,
            "headline" to d.headline.trim().take(Newsroom.HEADLINE_MAX),
            "body" to d.body.trim().take(Newsroom.BODY_MAX),
            "claim" to if (factCheck) d.claim.trim().take(Newsroom.CLAIM_MAX) else "",
            "claimBy" to if (factCheck) d.claimBy.trim().take(Newsroom.CLAIM_BY_MAX) else "",
            "rating" to if (factCheck) d.rating?.value.orEmpty() else "",
            "sourceKinds" to sources.map { it.kind.value },
            "sourceUrls" to sources.map { it.url.trim() },
            "sourceTitles" to sources.map { Newsroom.storedTitle(it) },
            "relatedPromiseIds" to d.relatedPromiseIds.distinct().take(Newsroom.MAX_RELATED),
            "relatedPostIds" to d.relatedPostIds.filter { it != postId }.distinct().take(Newsroom.MAX_RELATED),
            "fromThreadId" to d.fromThreadId,
            "breaking" to (d.kind == NewsKind.NEWS && d.breaking),
            "updatedAt" to at,
        )
    }

    private fun historyWith(post: NewsPost, at: String, uid: String, action: NewsAction, note: String): List<Map<String, String>> =
        post.history.map { it.toMap() } + mapOf("at" to at, "by" to uid, "action" to action.value, "note" to note)

    // ---------------------------------------------------------------------------------------
    // Evidence on published reports
    // ---------------------------------------------------------------------------------------

    fun observePublicEvidence(onUpdate: (List<NewsEvidence>) -> Unit): ListenerRegistration =
        db.collection(EVIDENCE).whereEqualTo("isPublic", true).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            onUpdate(
                snap?.documents.orEmpty().map { doc ->
                    NewsEvidence(
                        id = doc.id,
                        postId = doc.getString("postId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        type = NewsEvidenceType.fromValue(doc.getString("contributionType")),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        note = doc.getString("note").orEmpty(),
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                },
            )
        }

    suspend fun addEvidence(
        user: FirebaseUser,
        postId: String,
        type: NewsEvidenceType,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) {
        db.collection(EVIDENCE).add(
            hashMapOf(
                "postId" to postId,
                "ownerId" to user.uid,
                "authorName" to publicAuthorName(user.displayName),
                "contributionType" to type.value,
                "sourceUrl" to sourceUrl,
                "sourceTitle" to sourceTitle,
                "sourceDomain" to sourceDomain,
                "note" to note.trim(),
                "isPublic" to true,
                "createdAt" to now(),
            ),
        ).await()
    }

    // ---------------------------------------------------------------------------------------
    // Kept Community
    // ---------------------------------------------------------------------------------------

    fun observePublicThreads(onUpdate: (List<CommunityThread>) -> Unit): ListenerRegistration =
        db.collection(THREADS).whereEqualTo("isPublic", true).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            onUpdate(
                snap?.documents.orEmpty().map { doc ->
                    CommunityThread(
                        id = doc.id,
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        kind = CommunityKind.fromValue(doc.getString("kind")),
                        title = doc.getString("title").orEmpty(),
                        body = doc.getString("body").orEmpty(),
                        promiseId = doc.getString("promiseId").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                },
            )
        }

    fun observePublicReplies(onUpdate: (List<CommunityReply>) -> Unit): ListenerRegistration =
        db.collection(REPLIES).whereEqualTo("isPublic", true).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            onUpdate(
                snap?.documents.orEmpty().map { doc ->
                    CommunityReply(
                        id = doc.id,
                        threadId = doc.getString("threadId").orEmpty(),
                        ownerId = doc.getString("ownerId").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Civic Contributor",
                        body = doc.getString("body").orEmpty(),
                        sourceUrl = doc.getString("sourceUrl").orEmpty(),
                        sourceTitle = doc.getString("sourceTitle").orEmpty(),
                        sourceDomain = doc.getString("sourceDomain").orEmpty(),
                        createdAt = doc.getString("createdAt").orEmpty(),
                        removal = doc.removal(),
                    )
                },
            )
        }

    /** Starts a discussion and returns its ID. The source is optional: pass "" for all three. */
    suspend fun createThread(
        user: FirebaseUser,
        kind: CommunityKind,
        title: String,
        body: String,
        promiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): String {
        val ref = db.collection(THREADS).add(
            hashMapOf(
                "ownerId" to user.uid,
                "authorName" to publicAuthorName(user.displayName),
                "kind" to kind.value,
                "title" to title.trim(),
                "body" to body.trim(),
                "promiseId" to promiseId,
                "sourceUrl" to sourceUrl,
                "sourceTitle" to sourceTitle,
                "sourceDomain" to sourceDomain,
                "isPublic" to true,
                "createdAt" to now(),
            ),
        ).await()
        return ref.id
    }

    suspend fun createReply(
        user: FirebaseUser,
        threadId: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) {
        db.collection(REPLIES).add(
            hashMapOf(
                "threadId" to threadId,
                "ownerId" to user.uid,
                "authorName" to publicAuthorName(user.displayName),
                "body" to body.trim(),
                "sourceUrl" to sourceUrl,
                "sourceTitle" to sourceTitle,
                "sourceDomain" to sourceDomain,
                "isPublic" to true,
                "createdAt" to now(),
            ),
        ).await()
    }

    private companion object {
        const val POSTS = "newsroom_posts"
        const val EVIDENCE = "newsroom_evidence"
        const val THREADS = "community_threads"
        const val REPLIES = "community_replies"
    }
}

private fun NewsHistoryEntry.toMap(): Map<String, String> =
    mapOf("at" to at, "by" to by, "action" to action.value, "note" to note)

private fun NewsCorrection.toMap(): Map<String, String> =
    mapOf("at" to at, "by" to by, "byName" to byName, "text" to text)

/** Earlier versions exactly as stored, so a revision appends to them without changing any. */
private fun NewsPost.rawVersions(): List<Map<String, Any>> = previousVersions.map { v ->
    mapOf(
        "headline" to v.headline,
        "body" to v.body,
        "claim" to v.claim,
        "claimBy" to v.claimBy,
        "rating" to v.rating,
        "sourceKinds" to v.sources.map { it.kind.value },
        "sourceUrls" to v.sources.map { it.url },
        "sourceTitles" to v.sources.map { it.title },
        "savedAt" to v.savedAt,
    )
}

private fun strings(raw: Any?): List<String> = (raw as? List<*>).orEmpty().map { it as? String ?: "" }

/** Sources are stored as three lists of the same length (kind, link, title); the domain comes from the link. */
internal fun newsSources(kinds: Any?, urls: Any?, titles: Any?): List<NewsSource> {
    val k = strings(kinds)
    val u = strings(urls)
    val t = strings(titles)
    return u.indices.map { i ->
        val url = u[i]
        NewsSource(
            kind = NewsSourceKind.fromValue(k.getOrNull(i)),
            url = url,
            title = t.getOrNull(i).orEmpty(),
            domain = OutletDirectory.hostOf(url),
        )
    }
}

private fun people(ids: Any?, names: Any?): List<NewsPerson> {
    val map = names as? Map<*, *> ?: emptyMap<Any, Any>()
    return strings(ids).filter { it.isNotBlank() }.map { uid -> NewsPerson(uid, map[uid] as? String ?: "Civic Contributor") }
}

private fun DocumentSnapshot.toNewsPost(): NewsPost? {
    val ownerId = getString("ownerId") ?: return null
    val versions = (get("previousVersions") as? List<*>).orEmpty().mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        fun str(key: String) = m[key] as? String ?: ""
        NewsVersion(
            headline = str("headline"),
            body = str("body"),
            claim = str("claim"),
            claimBy = str("claimBy"),
            rating = str("rating"),
            sources = newsSources(m["sourceKinds"], m["sourceUrls"], m["sourceTitles"]),
            savedAt = str("savedAt"),
        )
    }
    val corrections = (get("corrections") as? List<*>).orEmpty().mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        NewsCorrection(
            at = m["at"] as? String ?: "",
            by = m["by"] as? String ?: "",
            byName = m["byName"] as? String ?: "",
            text = m["text"] as? String ?: "",
        )
    }
    val history = (get("history") as? List<*>).orEmpty().mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        val action = NewsAction.fromValue(m["action"] as? String) ?: return@mapNotNull null
        NewsHistoryEntry(
            at = m["at"] as? String ?: "",
            by = m["by"] as? String ?: "",
            action = action,
            note = m["note"] as? String ?: "",
        )
    }
    return NewsPost(
        id = id,
        ownerId = ownerId,
        authorName = getString("authorName") ?: "Civic Contributor",
        coAuthors = people(get("coAuthorIds"), get("coAuthorNames")),
        invites = people(get("inviteIds"), get("inviteNames")),
        kind = NewsKind.fromValue(getString("kind")),
        section = NewsSection.fromValue(getString("section")),
        headline = getString("headline").orEmpty(),
        body = getString("body").orEmpty(),
        claim = getString("claim").orEmpty(),
        claimBy = getString("claimBy").orEmpty(),
        rating = FactCheckRating.fromValue(getString("rating")),
        sources = newsSources(get("sourceKinds"), get("sourceUrls"), get("sourceTitles")),
        relatedPromiseIds = strings(get("relatedPromiseIds")).filter { it.isNotBlank() },
        relatedPostIds = strings(get("relatedPostIds")).filter { it.isNotBlank() },
        fromThreadId = getString("fromThreadId").orEmpty(),
        breaking = getBoolean("breaking") ?: false,
        status = NewsStatus.fromValue(getString("status")),
        createdAt = getString("createdAt").orEmpty(),
        updatedAt = getString("updatedAt").orEmpty(),
        publishedAt = getString("publishedAt").orEmpty(),
        reviewNote = getString("reviewNote").orEmpty(),
        reviewedAt = getString("reviewedAt").orEmpty(),
        revisionCount = (getLong("revisionCount") ?: 1L).toInt(),
        previousVersions = versions,
        corrections = corrections,
        history = history,
        removal = removal(),
    )
}
