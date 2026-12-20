package com.kept.civic.model

/**
 * Kept Newsroom: structured reporting with sources, reviewed by a moderator before anyone else
 * can see it. Kept Community: discussions, questions, observations and public submissions.
 *
 * Every byline shows the author's public name only. Email addresses are never stored with posts.
 * No post, profile or application stores a political party or perspective.
 */

enum class NewsKind(val value: String, val label: String, val plural: String, val hint: String) {
    NEWS("news", "News", "News", "Report on a recent political development."),
    INVESTIGATION("investigation", "Investigation", "Investigations", "Research a politician, a promise or a government decision."),
    UPDATE("update", "Update", "Updates", "Add new information to a story already on Kept."),
    OPINION("opinion", "Opinion", "Opinion", "Your own political view. It's always labeled as opinion."),
    FACT_CHECK("fact_check", "Fact check", "Fact checks", "Examine one specific political claim."),
    ;

    companion object {
        fun fromValue(v: String?): NewsKind = entries.firstOrNull { it.value == v } ?: NEWS
    }
}

enum class NewsSection(val value: String, val label: String) {
    POLITICS("politics", "Politics"),
    GOVERNMENT("government", "Government"),
    LOCAL("local", "Local news"),
    ;

    companion object {
        fun fromValue(v: String?): NewsSection = entries.firstOrNull { it.value == v } ?: POLITICS
    }
}

enum class NewsStatus(val value: String, val label: String) {
    DRAFT("draft", "Draft"),
    IN_REVIEW("in_review", "In review"),
    RETURNED("returned", "Changes requested"),
    PUBLISHED("published", "Published"),
    DECLINED("declined", "Not published"),
    ;

    /** The author can still change the text and sources before it goes to review. */
    val editable: Boolean get() = this == DRAFT || this == RETURNED

    companion object {
        fun fromValue(v: String?): NewsStatus = entries.firstOrNull { it.value == v } ?: DRAFT
    }
}

/** A fact check's finding. Plain words, never a status color: these are not promise outcomes. */
enum class FactCheckRating(val value: String, val label: String, val meaning: String) {
    ACCURATE("accurate", "Accurate", "The claim matches the evidence."),
    MISSING_CONTEXT("missing_context", "Missing context", "Partly right, but it leaves out facts that change the picture."),
    MISLEADING("misleading", "Misleading", "It uses real facts in a way that gives a false impression."),
    FALSE("false", "False", "The evidence contradicts the claim."),
    UNPROVEN("unproven", "Unproven", "There isn't enough evidence either way yet."),
    ;

    companion object {
        fun fromValue(v: String?): FactCheckRating? = entries.firstOrNull { it.value == v }
    }
}

enum class NewsSourceKind(val value: String, val label: String) {
    LINK("link", "Link"),
    DOCUMENT("document", "Document"),
    VIDEO("video", "Video"),
    ;

    companion object {
        fun fromValue(v: String?): NewsSourceKind = entries.firstOrNull { it.value == v } ?: LINK
    }
}

/** Supporting material attached to a report: a web page, an uploaded PDF, or a video link. */
data class NewsSource(
    val kind: NewsSourceKind,
    val url: String,
    val title: String,
    val domain: String,
)

/** What happened to a report, in its public editorial history. */
enum class NewsAction(val value: String, val label: String, val byModerator: Boolean) {
    SUBMITTED("submitted", "Submitted for review", false),
    WITHDRAWN("withdrawn", "Withdrawn from review", false),
    RETURNED("returned", "Returned for changes", true),
    PUBLISHED("published", "Published", true),
    DECLINED("declined", "Not published", true),
    REVISED("revised", "Revised", false),
    CORRECTED("corrected", "Correction added", false),
    ;

    companion object {
        fun fromValue(v: String?): NewsAction? = entries.firstOrNull { it.value == v }
    }
}

data class NewsHistoryEntry(
    val at: String,
    /** The account that did it. Moderators are shown as "a Kept moderator", never by name. */
    val by: String,
    val action: NewsAction,
    val note: String,
)

/** A public correction. Once added it can't be edited or taken out. */
data class NewsCorrection(
    val at: String,
    val by: String,
    val byName: String,
    val text: String,
)

/** The text and sources a revision replaced. */
data class NewsVersion(
    val headline: String,
    val body: String,
    val claim: String,
    val claimBy: String,
    val rating: String,
    val sources: List<NewsSource>,
    val savedAt: String,
)

/** A co-author or an invited co-author: account and public name. */
data class NewsPerson(val uid: String, val name: String)

data class NewsPost(
    val id: String,
    val ownerId: String,
    val authorName: String,
    val coAuthors: List<NewsPerson> = emptyList(),
    val invites: List<NewsPerson> = emptyList(),
    val kind: NewsKind,
    val section: NewsSection,
    val headline: String,
    val body: String,
    /** Fact checks only: the claim, who made it, and the finding. */
    val claim: String = "",
    val claimBy: String = "",
    val rating: FactCheckRating? = null,
    val sources: List<NewsSource>,
    val relatedPromiseIds: List<String> = emptyList(),
    val relatedPostIds: List<String> = emptyList(),
    /** The community discussion this investigation grew out of, or "". */
    val fromThreadId: String = "",
    /** A developing story: highlighted for [Newsroom.BREAKING_HOURS] after it's published. */
    val breaking: Boolean = false,
    val status: NewsStatus,
    val createdAt: String,
    val updatedAt: String,
    val publishedAt: String = "",
    val reviewNote: String = "",
    val reviewedAt: String = "",
    val revisionCount: Int = 1,
    val previousVersions: List<NewsVersion> = emptyList(),
    val corrections: List<NewsCorrection> = emptyList(),
    val history: List<NewsHistoryEntry> = emptyList(),
    val removal: Removal? = null,
    val isSeed: Boolean = false,
) {
    val isPublished: Boolean get() = status == NewsStatus.PUBLISHED
    val byline: List<NewsPerson> get() = listOf(NewsPerson(ownerId, authorName)) + coAuthors
    fun isAuthor(uid: String?): Boolean = uid != null && (uid == ownerId || coAuthors.any { it.uid == uid })
    fun isInvited(uid: String?): Boolean = uid != null && invites.any { it.uid == uid }
}

/** What someone adds to a published report from outside the byline. */
enum class NewsEvidenceType(val value: String, val label: String, val hint: String) {
    SUPPORTING("supporting", "Supporting evidence", "Backs up something the report says"),
    CORRECTION("correction", "Correction", "Shows something in the report is wrong"),
    MISSING_CONTEXT("missing_context", "Missing context", "Adds facts the report leaves out"),
    ;

    companion object {
        fun fromValue(v: String?): NewsEvidenceType = entries.firstOrNull { it.value == v } ?: SUPPORTING
    }
}

data class NewsEvidence(
    val id: String,
    val postId: String,
    val ownerId: String,
    val authorName: String,
    val type: NewsEvidenceType,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val note: String,
    val createdAt: String,
    val removal: Removal? = null,
)

enum class CommunityKind(val value: String, val label: String, val hint: String) {
    DISCUSSION("discussion", "Discussion", "Talk through a promise, a decision or a story."),
    QUESTION("question", "Question", "Ask something the record doesn't answer yet."),
    OBSERVATION("observation", "Observation", "Share something you saw happen."),
    SUBMISSION("submission", "Submission", "Share a record, a document or a lead for others to check."),
    ;

    companion object {
        fun fromValue(v: String?): CommunityKind = entries.firstOrNull { it.value == v } ?: DISCUSSION
    }
}

data class CommunityThread(
    val id: String,
    val ownerId: String,
    val authorName: String,
    val kind: CommunityKind,
    val title: String,
    val body: String,
    /** The Kept story it's about, or "". */
    val promiseId: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val createdAt: String,
    val removal: Removal? = null,
)

data class CommunityReply(
    val id: String,
    val threadId: String,
    val ownerId: String,
    val authorName: String,
    val body: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val createdAt: String,
    val removal: Removal? = null,
)

/** A report as it's being written in the editor. */
data class NewsDraft(
    val kind: NewsKind = NewsKind.NEWS,
    val section: NewsSection = NewsSection.POLITICS,
    val headline: String = "",
    val body: String = "",
    val claim: String = "",
    val claimBy: String = "",
    val rating: FactCheckRating? = null,
    val sources: List<NewsSource> = emptyList(),
    val relatedPromiseIds: List<String> = emptyList(),
    val relatedPostIds: List<String> = emptyList(),
    val fromThreadId: String = "",
    val breaking: Boolean = false,
    val invites: List<NewsPerson> = emptyList(),
) {
    companion object {
        fun of(post: NewsPost) = NewsDraft(
            kind = post.kind,
            section = post.section,
            headline = post.headline,
            body = post.body,
            claim = post.claim,
            claimBy = post.claimBy,
            rating = post.rating,
            sources = post.sources,
            relatedPromiseIds = post.relatedPromiseIds,
            relatedPostIds = post.relatedPostIds,
            fromThreadId = post.fromThreadId,
            breaking = post.breaking,
            invites = post.invites,
        )
    }
}
