package com.kept.civic.data

import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.ContributionReview
import com.kept.civic.model.NewsEvidence
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.Reputation
import com.kept.civic.model.ReputationScores
import com.kept.civic.model.ReviewOutcome
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord

/** Where an item on an author page leads. */
sealed interface AuthorLink {
    data class Story(val promiseId: String) : AuthorLink
    data class Report(val postId: String) : AuthorLink
    data class Thread(val threadId: String) : AuthorLink
}

data class AuthorActivity(val at: String, val label: String, val title: String, val link: AuthorLink?)

data class AuthorCorrection(
    val at: String,
    val text: String,
    /** What it corrected, e.g. a report's headline. */
    val about: String,
    /** "Issued by the author", "Added by a Kept moderator", "Substantiated correction". */
    val kind: String,
    val link: AuthorLink?,
)

data class AcceptedSource(val at: String, val title: String, val outcome: ReviewOutcome, val reason: String)

/**
 * A contributor's public page. It's built only from what they published on Kept, and shows
 * their public name: never an email address, a party or a political perspective.
 */
data class AuthorProfile(
    val uid: String,
    val name: String,
    /** Their first public contribution, or "" when there is none. */
    val since: String,
    /** Published news, updates, opinion and fact checks, newest first. */
    val reports: List<NewsPost>,
    /** Published Newsroom investigations, newest first. */
    val investigations: List<NewsPost>,
    /** Research they added to stories (documents, missing evidence, corrections, connections). */
    val storyResearch: List<CommunityInvestigation>,
    val acceptedSources: List<AcceptedSource>,
    val corrections: List<AuthorCorrection>,
    val activity: List<AuthorActivity>,
    val scores: ReputationScores,
) {
    val publishedCount: Int get() = reports.size + investigations.size
}

/** Everything public, in one place, to build author pages from. */
data class AuthorSources(
    val promises: List<CivicPromise> = emptyList(),
    val verifications: List<SourceVerification> = emptyList(),
    val actors: List<StoryActor> = emptyList(),
    val events: List<StoryEvent> = emptyList(),
    val records: List<StoryRecord> = emptyList(),
    val investigations: List<CommunityInvestigation> = emptyList(),
    val politicianRecords: List<PoliticianRecord> = emptyList(),
    val posts: List<NewsPost> = emptyList(),
    val evidence: List<NewsEvidence> = emptyList(),
    val threads: List<CommunityThread> = emptyList(),
    val replies: List<CommunityReply> = emptyList(),
    val reviews: List<ContributionReview> = emptyList(),
    /** Titles of reviewed contributions, by review id. */
    val reviewTitles: Map<String, String> = emptyMap(),
)

object AuthorProfiles {
    const val PRIVACY_NOTE = "Author pages show public names only. Kept never shows an email address, a party or a political perspective."

    /** Every (account, public name, when) pair in [s], for names and the co-author picker. */
    private fun signatures(s: AuthorSources): List<Triple<String, String, String>> = buildList {
        s.promises.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.verifications.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.actors.filter { !it.isSeedFallback || it.ownerId == SEED_OWNER }.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.events.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.records.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.investigations.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.politicianRecords.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.posts.filter { it.isPublished }.forEach { p ->
            p.byline.forEach { add(Triple(it.uid, it.name, p.publishedAt.ifBlank { p.createdAt })) }
        }
        s.evidence.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.threads.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
        s.replies.forEach { add(Triple(it.ownerId, it.authorName, it.createdAt)) }
    }.filter { it.first.isNotBlank() && it.second.isNotBlank() }

    /** The name someone most recently published under. */
    fun nameOf(uid: String, s: AuthorSources): String? =
        signatures(s).filter { it.first == uid }.maxByOrNull { it.third }?.second

    /** People who have published on Kept, for inviting co-authors. Seed content is left out. */
    fun directory(s: AuthorSources, exclude: Set<String> = emptySet()): List<NewsPerson> =
        signatures(s)
            .filter { it.first != SEED_OWNER && it.first !in exclude }
            .groupBy { it.first }
            .map { (uid, list) -> NewsPerson(uid, list.maxBy { it.third }.second) }
            .sortedBy { it.name.lowercase() }

    fun build(uid: String, s: AuthorSources, fallbackName: String = "Civic Contributor"): AuthorProfile {
        val promiseTitles = s.promises.associate { it.id to it.title }
        val postsById = s.posts.associateBy { it.id }
        val threadsById = s.threads.associateBy { it.id }
        fun storyTitle(id: String) = promiseTitles[id].orEmpty()

        val published = s.posts.filter { it.isPublished && it.removal == null && it.isAuthor(uid) }
            .sortedByDescending { it.publishedAt }
        val (investigations, reports) = published.partition { it.kind == NewsKind.INVESTIGATION }
        val research = s.investigations.filter { it.ownerId == uid && it.removal == null }.sortedByDescending { it.updatedAt }

        val reviews = s.reviews.filter { it.contributorId == uid }
        val accepted = reviews.filter { it.outcome.accepted }
            .sortedByDescending { it.updatedAt }
            .map { AcceptedSource(it.updatedAt, s.reviewTitles[it.id] ?: it.itemCollection.label, it.outcome, it.reason) }

        val corrections = buildList {
            published.forEach { post ->
                post.corrections.forEach { c ->
                    add(
                        AuthorCorrection(
                            at = c.at,
                            text = c.text,
                            about = post.headline,
                            kind = if (post.isAuthor(c.by)) "Issued by the author" else "Added by a Kept moderator",
                            link = AuthorLink.Report(post.id),
                        ),
                    )
                }
            }
            reviews.filter { it.outcome == ReviewOutcome.CORRECTION }.forEach { r ->
                add(
                    AuthorCorrection(
                        at = r.updatedAt,
                        text = r.reason,
                        about = s.reviewTitles[r.id] ?: storyTitle(r.promiseId),
                        kind = "Substantiated correction",
                        link = if (r.promiseId in promiseTitles) AuthorLink.Story(r.promiseId) else if (r.promiseId in postsById) AuthorLink.Report(r.promiseId) else null,
                    ),
                )
            }
        }.sortedByDescending { it.at }

        val activity = buildList {
            s.promises.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Posted a promise", it.title, AuthorLink.Story(it.id)))
            }
            s.verifications.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Checked the status: ${it.verdict.label}", storyTitle(it.promiseId), AuthorLink.Story(it.promiseId)))
            }
            s.actors.filter { it.ownerId == uid && it.removal == null && !it.isSeedFallback }.forEach {
                add(AuthorActivity(it.createdAt, "Added a person or group", it.name, AuthorLink.Story(it.promiseId)))
            }
            s.events.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Added a timeline step", it.title, AuthorLink.Story(it.promiseId)))
            }
            s.records.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Added a ${it.recordType.label.lowercase()} record", it.title, AuthorLink.Story(it.promiseId)))
            }
            research.forEach {
                add(AuthorActivity(it.createdAt, "Added research: ${it.contributionType.label.lowercase()}", it.title, AuthorLink.Story(it.promiseId)))
            }
            s.politicianRecords.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Added to ${it.actorName}'s record", it.title, it.promiseId.takeIf { id -> id in promiseTitles }?.let(AuthorLink::Story)))
            }
            published.forEach {
                add(AuthorActivity(it.publishedAt, "Published ${it.kind.label.lowercase()}", it.headline, AuthorLink.Report(it.id)))
            }
            s.evidence.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Added ${it.type.label.lowercase()} to a report", postsById[it.postId]?.headline.orEmpty(), AuthorLink.Report(it.postId)))
            }
            s.threads.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Started a ${it.kind.label.lowercase()}", it.title, AuthorLink.Thread(it.id)))
            }
            s.replies.filter { it.ownerId == uid && it.removal == null }.forEach {
                add(AuthorActivity(it.createdAt, "Replied in a discussion", threadsById[it.threadId]?.title.orEmpty(), AuthorLink.Thread(it.threadId)))
            }
        }.sortedByDescending { it.at }

        val since = signatures(s).filter { it.first == uid }.minOfOrNull { it.third }.orEmpty()
        return AuthorProfile(
            uid = uid,
            name = nameOf(uid, s) ?: fallbackName,
            since = since,
            reports = reports,
            investigations = investigations,
            storyResearch = research,
            acceptedSources = accepted,
            corrections = corrections,
            activity = activity,
            scores = Reputation.compute(reviews),
        )
    }

    const val SEED_OWNER = "system_seed"
}
