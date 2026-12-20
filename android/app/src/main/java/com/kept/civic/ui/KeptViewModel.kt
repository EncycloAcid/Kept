package com.kept.civic.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.kept.civic.data.SignInKeyRepair
import com.google.firebase.firestore.ListenerRegistration
import com.kept.civic.data.CoverageAnalysis
import com.kept.civic.data.GeoDirectory
import com.kept.civic.data.ArchiveEntry
import com.kept.civic.data.ArchivedCollection
import com.kept.civic.data.AuthorProfile
import com.kept.civic.data.AuthorProfiles
import com.kept.civic.data.AuthorSources
import com.kept.civic.data.Newsroom
import com.kept.civic.data.NewsroomRepository
import com.kept.civic.data.SeedNewsroom
import com.kept.civic.data.KeptArchive
import com.kept.civic.data.KeptRepository
import com.kept.civic.data.PhotoPrep
import com.kept.civic.data.ProfileHub
import com.kept.civic.data.ProfileHubData
import com.kept.civic.data.PromiseEndorsement
import com.kept.civic.data.RemovedItems
import com.kept.civic.data.SeedPoliticianCatalog
import com.kept.civic.data.SeedStoryCatalog
import com.kept.civic.model.AccuracyFinding
import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.CommunityKind
import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.ContributionReview
import com.kept.civic.model.DiscoveryHighlight
import com.kept.civic.model.GeoDiscoveryResult
import com.kept.civic.model.GeoPoliticianHit
import com.kept.civic.model.GeoProjectHit
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.GeoStoryHit
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsEvidence
import com.kept.civic.model.NewsEvidenceType
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsStatus
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PhotoChoice
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.RelatedStoryLink
import com.kept.civic.model.Reputation
import com.kept.civic.model.ReputationScores
import com.kept.civic.model.ResearchDepth
import com.kept.civic.model.ReviewItem
import com.kept.civic.model.ReviewOutcome
import com.kept.civic.model.ReviewedCollection
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateImageUrl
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
    val firestorePoliticianRecords: List<PoliticianRecord> = emptyList(),
    val firestoreInvestigations: List<CommunityInvestigation> = emptyList(),
    val roleFilter: RoleFilter = RoleFilter.ALL,
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val endorsingPromiseId: String? = null,
    val jumpTargetPromiseId: String? = null,
    val discoveryHighlight: DiscoveryHighlight? = null,
    val shuffleVersion: Int = 0,
    val snackbarMessage: String? = null,
    val uploadingPhoto: Boolean = false,
    /** Ratings for the sources of the story that's open ([sourceRatingsPromiseId]). */
    val sourceRatings: List<SourceRating> = emptyList(),
    val sourceRatingsPromiseId: String? = null,
    /** Moderator decisions; the only source of Kept Points and reputation. */
    val reviews: List<ContributionReview> = emptyList(),
    val isModerator: Boolean = false,
    /** Items people removed. They're out of the feed and stories, but the Kept Archive keeps them. */
    val removed: RemovedItems = RemovedItems(),
    /** Published Newsroom reports, removed ones included (they stay readable, marked as removed). */
    val newsPosts: List<NewsPost> = emptyList(),
    /** The signed-in person's own reports, the ones they co-write and the ones they're invited to. */
    val myNewsPosts: List<NewsPost> = emptyList(),
    /** Reports waiting for a moderator (moderators only). */
    val reviewNewsPosts: List<NewsPost> = emptyList(),
    val newsEvidence: List<NewsEvidence> = emptyList(),
    val communityThreads: List<CommunityThread> = emptyList(),
    val communityReplies: List<CommunityReply> = emptyList(),
    /** Ratings for the sources of the report that's open ([postRatingsId]). */
    val postRatings: List<SourceRating> = emptyList(),
    val postRatingsId: String? = null,
    val uploadingDocument: Boolean = false,
) {
    /** Every report this person can see, built-in ones included. The newest copy of each wins. */
    val allNewsPosts: List<NewsPost>
        get() = (SeedNewsroom.posts + newsPosts + myNewsPosts + reviewNewsPosts)
            .groupBy { it.id }
            .map { (_, copies) -> copies.maxWith(compareBy<NewsPost>({ it.history.size }, { it.corrections.size }, { it.updatedAt })) }

    fun postById(id: String): NewsPost? = allNewsPosts.firstOrNull { it.id == id }

    /** The Newsroom: published reports, developing stories first, then newest first. */
    val newsroomFeed: List<NewsPost>
        get() = Newsroom.ordered(allNewsPosts)

    /** Reports the signed-in person writes, co-writes or is invited to, most recently changed first. */
    val myDesk: List<NewsPost>
        get() {
            val uid = user?.uid ?: return emptyList()
            return allNewsPosts.filter { !it.isSeed && (it.isAuthor(uid) || it.isInvited(uid)) }
                .sortedByDescending { it.updatedAt }
        }

    /** Something on the desk needs the person: an invitation, or a report returned for changes. */
    val deskNeedsAttention: Boolean
        get() {
            val uid = user?.uid ?: return false
            return myDesk.any { it.isInvited(uid) || (it.status == NewsStatus.RETURNED && it.isAuthor(uid)) }
        }

    /** Reports in review that this moderator may decide: never their own. */
    val newsReviewQueue: List<NewsPost>
        get() {
            val uid = user?.uid
            return reviewNewsPosts.filter { it.status == NewsStatus.IN_REVIEW && !it.isAuthor(uid) }.sortedBy { it.updatedAt }
        }

    fun evidenceFor(postId: String): List<NewsEvidence> =
        newsEvidence.filter { it.postId == postId }.sortedByDescending { it.createdAt }

    /** Community discussions still standing, newest first. */
    val liveThreads: List<CommunityThread>
        get() = communityThreads.filter { it.removal == null }.sortedByDescending { it.createdAt }

    fun threadById(id: String): CommunityThread? = communityThreads.firstOrNull { it.id == id }

    fun repliesFor(threadId: String): List<CommunityReply> =
        communityReplies.filter { it.threadId == threadId }.sortedBy { it.createdAt }

    /** The published investigation a discussion grew into, if there is one. */
    fun investigationFromThread(threadId: String): NewsPost? =
        newsroomFeed.firstOrNull { it.fromThreadId == threadId }

    /** Published reports linked to a Kept story. */
    fun reportsForPromise(promiseId: String): List<NewsPost> =
        newsroomFeed.filter { promiseId in it.relatedPromiseIds }

    fun authorSources(): AuthorSources {
        val allPosts = allNewsPosts
        val titles = buildMap {
            reviewItems.forEach { put(it.reviewId, it.title.ifBlank { it.promiseTitle }) }
        }
        return AuthorSources(
            promises = allPromises,
            verifications = verificationsByPromise.values.flatten(),
            actors = allActors,
            events = SeedStoryCatalog.events + firestoreEvents,
            records = SeedStoryCatalog.records + firestoreRecords,
            investigations = SeedStoryCatalog.investigations + firestoreInvestigations,
            politicianRecords = SeedPoliticianCatalog.records + firestorePoliticianRecords,
            posts = allPosts,
            evidence = newsEvidence,
            threads = communityThreads,
            replies = communityReplies,
            reviews = reviews,
            reviewTitles = titles,
        )
    }

    fun authorProfileFor(uid: String, fallbackName: String = "Civic Contributor"): AuthorProfile =
        AuthorProfiles.build(uid, authorSources(), fallbackName)

    /** People to invite as co-authors: everyone who has published on Kept, minus the team. */
    fun coAuthorDirectory(exclude: Set<String>): List<NewsPerson> =
        AuthorProfiles.directory(authorSources(), exclude)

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

    fun investigationsForPromise(promiseId: String): List<CommunityInvestigation> {
        val seeded = SeedStoryCatalog.investigations.filter { it.promiseId == promiseId }
        val live = firestoreInvestigations.filter { it.promiseId == promiseId }
        return (live + seeded).sortedByDescending { it.updatedAt }
    }

    /** Every live contribution people have added, in one shape a moderator can review. */
    val reviewItems: List<ReviewItem>
        get() {
            val titles = allPromises.associate { it.id to it.title }
            fun item(
                collection: ReviewedCollection, id: String, promiseId: String, ownerId: String, author: String,
                kind: String, title: String, detail: String, url: String, domain: String, createdAt: String,
                suggested: ReviewOutcome,
            ) = titles[promiseId]?.let { promiseTitle ->
                ReviewItem(collection, id, promiseId, promiseTitle, ownerId, author, kind, title, detail, url, domain, createdAt, suggested)
            }
            return buildList {
                verificationsByPromise.values.flatten().forEach { v ->
                    item(
                        ReviewedCollection.VERIFICATIONS, v.id, v.promiseId, v.ownerId, v.authorName,
                        "Status check: ${v.verdict.label}", v.sourceTitle, v.note, v.sourceUrl, v.sourceDomain, v.createdAt,
                        if (v.verdict == PromiseStatus.KEPT) ReviewOutcome.COMPLETION_EVIDENCE else ReviewOutcome.SUPPORTING_EVIDENCE,
                    )?.let(::add)
                }
                firestoreActors.forEach { a ->
                    item(
                        ReviewedCollection.STORY_ACTORS, a.id, a.promiseId, a.ownerId, a.authorName,
                        "Person or group: ${a.roleType.label}", a.name, a.roleSummary, a.sourceUrl, a.sourceDomain, a.createdAt,
                        ReviewOutcome.ACCEPTED_SOURCE,
                    )?.let(::add)
                }
                firestoreEvents.forEach { e ->
                    item(
                        ReviewedCollection.STORY_EVENTS, e.id, e.promiseId, e.ownerId, e.authorName,
                        "Timeline: ${e.stage.label}", e.title, e.description, e.sourceUrl, e.sourceDomain, e.createdAt,
                        ReviewOutcome.ACCEPTED_SOURCE,
                    )?.let(::add)
                }
                firestoreRecords.forEach { r ->
                    item(
                        ReviewedCollection.STORY_RECORDS, r.id, r.promiseId, r.ownerId, r.authorName,
                        r.recordType.label, r.title, r.summary, r.sourceUrl, r.sourceDomain, r.createdAt,
                        if (r.recordType == StoryRecordType.FUNDING || r.recordType == StoryRecordType.LAW_POLICY) {
                            ReviewOutcome.SUPPORTING_EVIDENCE
                        } else {
                            ReviewOutcome.ACCEPTED_SOURCE
                        },
                    )?.let(::add)
                }
                firestoreInvestigations.forEach { i ->
                    item(
                        ReviewedCollection.INVESTIGATIONS, i.id, i.promiseId, i.ownerId, i.authorName,
                        i.contributionType.label, i.title, i.body, i.sourceUrl, i.sourceDomain, i.createdAt,
                        when (i.contributionType) {
                            InvestigationType.CORRECTION, InvestigationType.CLAIM_CHALLENGE -> ReviewOutcome.CORRECTION
                            InvestigationType.MISSING_EVIDENCE, InvestigationType.STORY_CONNECTION -> ReviewOutcome.MISSING_CONTEXT
                            InvestigationType.SOURCE_DOCUMENT -> ReviewOutcome.SUPPORTING_EVIDENCE
                        },
                    )?.let(::add)
                }
                // Evidence people added to published reports. Its "story" is the report.
                val headlines = newsPosts.associate { it.id to it.headline }
                newsEvidence.filter { it.removal == null }.forEach { e ->
                    val headline = headlines[e.postId] ?: return@forEach
                    add(
                        ReviewItem(
                            ReviewedCollection.NEWSROOM_EVIDENCE, e.id, e.postId, headline, e.ownerId, e.authorName,
                            "Evidence on a report: ${e.type.label}", e.sourceTitle, e.note, e.sourceUrl, e.sourceDomain, e.createdAt,
                            when (e.type) {
                                NewsEvidenceType.SUPPORTING -> ReviewOutcome.SUPPORTING_EVIDENCE
                                NewsEvidenceType.CORRECTION -> ReviewOutcome.CORRECTION
                                NewsEvidenceType.MISSING_CONTEXT -> ReviewOutcome.MISSING_CONTEXT
                            },
                        ),
                    )
                }
            }
        }

    val reviewsById: Map<String, ContributionReview>
        get() = reviews.associateBy { it.id }

    /** Contributions still waiting for a decision, oldest first. A moderator never reviews their own. */
    val reviewQueue: List<ReviewItem>
        get() {
            val decided = reviewsById
            val me = user?.uid
            return reviewItems.filter { it.reviewId !in decided && it.ownerId != me }.sortedBy { it.createdAt }
        }

    fun reviewsFor(uid: String): List<ContributionReview> =
        reviews.filter { it.contributorId == uid }.sortedByDescending { it.updatedAt }

    fun reputationFor(uid: String): ReputationScores = Reputation.compute(reviewsFor(uid))

    fun effectiveStatusFor(promise: CivicPromise): PromiseStatus {
        return verificationsByPromise[promise.id]?.firstOrNull()?.verdict ?: promise.status
    }

    fun bioForActor(actorName: String): PoliticianBio? = SeedPoliticianCatalog.bioFor(actorName)

    fun politicianRecordsForActor(actorName: String): List<PoliticianRecord> {
        val key = actorName.trim().lowercase(Locale.US)
        val seeded = SeedPoliticianCatalog.records.filter { it.actorKey == key }
        val live = firestorePoliticianRecords.filter { it.actorKey == key }
        return (live + seeded).sortedByDescending { it.createdAt }
    }

    /** Everything the profile page connects for one person or organization. */
    fun profileHubFor(actorName: String): ProfileHubData = ProfileHub.build(
        actorName = actorName,
        bio = bioForActor(actorName),
        involvements = involvementsForActorName(actorName),
        eventsFor = ::eventsForPromise,
        verificationsFor = { verificationsByPromise[it].orEmpty() },
        recordsFor = ::recordsForPromise,
        profileRecords = politicianRecordsForActor(actorName),
        promisesById = allPromises.associateBy { it.id },
        storySourcesFor = { p ->
            CoverageAnalysis.storySources(
                p, verificationsByPromise[p.id].orEmpty(), actorsForPromise(p.id),
                eventsForPromise(p.id), recordsForPromise(p.id), investigationsForPromise(p.id),
            )
        },
    )

    /**
     * Everything ever published on Kept as Kept Archive entries: live and removed items, seeded
     * and community ones. Built on demand; remember it against the state.
     */
    fun archiveEntries(): List<ArchiveEntry> {
        val promises = allPromises + removed.promises
        val ids = promises.map { it.id }.toSet()
        return KeptArchive.build(
            promises = promises,
            verifications = verificationsByPromise.values.flatten() + removed.verifications,
            actors = SeedStoryCatalog.actors.filter { it.promiseId in ids } + firestoreActors + removed.actors,
            events = SeedStoryCatalog.events.filter { it.promiseId in ids } + firestoreEvents + removed.events,
            records = SeedStoryCatalog.records.filter { it.promiseId in ids } + firestoreRecords + removed.records,
            investigations = SeedStoryCatalog.investigations.filter { it.promiseId in ids } +
                firestoreInvestigations + removed.investigations,
            politicianRecords = SeedPoliticianCatalog.records + firestorePoliticianRecords + removed.politicianRecords,
        )
    }

    /** Statements, responses and votes people linked to this promise from a profile, newest first. */
    fun politicianRecordsForPromise(promiseId: String): List<PoliticianRecord> =
        (firestorePoliticianRecords + SeedPoliticianCatalog.records)
            .filter { it.promiseId == promiseId }
            .sortedByDescending { ProfileHub.dateKey(it.metaLabel) ?: ProfileHub.dateKey(it.createdAt) ?: 0 }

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

    fun relationshipEdgesForActor(actorName: String): List<RelationshipEdge> {
        val normalizedCenter = actorName.trim().lowercase(Locale.US)
        val involvements = involvementsForActorName(actorName)
        if (involvements.isEmpty()) return emptyList()

        val edges = mutableListOf<RelationshipEdge>()
        val seenKeys = mutableSetOf<String>()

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

    fun relatedStoriesFor(promise: CivicPromise): List<RelatedStoryLink> {
        val currentActorNames = actorsForPromise(promise.id)
            .map { it.name.trim().lowercase(Locale.US) }
            .toSet()
        val allInvestigations = firestoreInvestigations + SeedStoryCatalog.investigations
        val communityLinked = allInvestigations.filter {
            it.contributionType == InvestigationType.STORY_CONNECTION &&
                it.relatedPromiseId.isNotEmpty()
        }

        return allPromises
            .filter { it.id != promise.id }
            .mapNotNull { candidate ->
                val directLink = communityLinked.firstOrNull { inv ->
                    (inv.promiseId == promise.id && inv.relatedPromiseId == candidate.id) ||
                        (inv.promiseId == candidate.id && inv.relatedPromiseId == promise.id)
                }
                val candidateActors = actorsForPromise(candidate.id)
                val sharedActor = candidateActors.firstOrNull {
                    it.name.trim().lowercase(Locale.US) in currentActorNames
                }
                val reason = when {
                    directLink != null -> "Community link: ${directLink.title}"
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

    fun discoveryHighlightFor(promise: CivicPromise): DiscoveryHighlight {
        val status = effectiveStatusFor(promise)
        val earliestEvent = eventsForPromise(promise.id).firstOrNull()
        val (badge, subtitle) = when {
            promise.officialRole == OfficialRole.PRESIDENT ->
                "Federal commitment" to "National policy pledge · ${promise.location}"
            status == PromiseStatus.BROKEN ->
                "Missed target" to "Tracked since ${earliestEvent?.eventDate ?: promise.createdAt.take(4)} · ${promise.location}"
            promise.id.contains("congestion") ->
                "Changed direction" to "Paused, revised & launched · ${promise.location}"
            (promise.category == PolicyCategory.INFRASTRUCTURE || promise.category == PolicyCategory.HOUSING) &&
                status == PromiseStatus.IN_PROGRESS ->
                "Unresolved infrastructure" to "Long-term commitment · Target ${promise.targetDate}"
            earliestEvent != null && earliestEvent.eventDate.any { it.isDigit() } &&
                (earliestEvent.eventDate.contains("2015") || earliestEvent.eventDate.contains("2017")) ->
                "Decade-long pledge" to "Started ${earliestEvent.eventDate} · ${promise.location}"
            else ->
                "Local spotlight" to "${promise.officialName} · ${promise.location}"
        }
        return DiscoveryHighlight(promiseId = promise.id, badge = badge, subtitle = subtitle)
    }

    /** Promises made in each place, keyed by region id. Each promise is counted once. */
    fun geoPinCounts(): Map<String, Int> =
        allPromises.mapNotNull { GeoDirectory.homeRegionFor(it)?.id }.groupingBy { it }.eachCount()

    fun geoPromiseCountFor(selection: GeoSelection): Int {
        return allPromises.count { GeoDirectory.jurisdictionMatchLevel(it, selection) != null }
    }

    fun discoverForGeo(selection: GeoSelection): GeoDiscoveryResult {
        val levelRank = mapOf("Local" to 0, "State" to 1, "Agency" to 2, "Federal" to 3)
        val matchedPairs = allPromises
            .mapNotNull { p ->
                val level = GeoDirectory.jurisdictionMatchLevel(p, selection) ?: return@mapNotNull null
                p to level
            }
            .sortedWith(
                compareBy<Pair<CivicPromise, String>> { levelRank[it.second] ?: 9 }
                    .thenByDescending { it.first.endorseCount },
            )

        val matchedPromises = matchedPairs.map { it.first }
        val levelByPromiseId = matchedPairs.associate { it.first.id to it.second }

        // Discover politicians & governing bodies connected to the matched promises
        val actorBuckets = linkedMapOf<String, MutableList<Pair<StoryActor, String>>>()
        for ((promise, level) in matchedPairs) {
            val actors = actorsForPromise(promise.id)
                .filter { it.roleType != ActorRoleType.AFFECTED_PARTY }
            for (actor in actors) {
                val key = actor.name.trim().lowercase(Locale.US)
                actorBuckets.getOrPut(key) { mutableListOf() }.add(actor to level)
            }
        }

        val politicians = actorBuckets.values.map { entries ->
            val primary = entries.minByOrNull { it.first.roleType.ordinal }?.first ?: entries.first().first
            val bestLevel = entries.minByOrNull { levelRank[it.second] ?: 9 }?.second ?: "Local"
            val bio = bioForActor(primary.name)
            GeoPoliticianHit(
                actorName = primary.name,
                officeLabel = bio?.currentOffice ?: primary.roleType.label,
                jurisdictionLevel = bestLevel,
                roleSummary = primary.roleSummary,
                promiseCount = entries.map { it.first.promiseId }.distinct().size,
                bio = bio,
            )
        }.sortedWith(
            compareBy<GeoPoliticianHit> { if (it.bio != null) 0 else 1 }
                .thenBy { levelRank[it.jurisdictionLevel] ?: 9 }
                .thenByDescending { it.promiseCount },
        )

        // Discover government projects (public spending, bonds, infrastructure grants)
        val projects = matchedPairs.flatMap { (promise, level) ->
            recordsForPromise(promise.id)
                .filter { it.recordType == StoryRecordType.FUNDING }
                .map { rec ->
                    GeoProjectHit(
                        record = rec,
                        promise = promise,
                        effectiveStatus = effectiveStatusFor(promise),
                        jurisdictionLevel = level,
                    )
                }
        }

        // Discover full connected stories (with actor, timeline, and investigation stats)
        val stories = matchedPairs.map { (promise, level) ->
            val evts = eventsForPromise(promise.id)
            val latest = evts.lastOrNull()?.let { "${it.eventDate}: ${it.title}" }
            GeoStoryHit(
                promise = promise,
                effectiveStatus = effectiveStatusFor(promise),
                actorCount = actorsForPromise(promise.id).size,
                eventCount = evts.size,
                investigationCount = investigationsForPromise(promise.id).size,
                latestMilestone = latest,
                jurisdictionLevel = levelByPromiseId[promise.id] ?: level,
            )
        }

        return GeoDiscoveryResult(
            selection = selection,
            politicians = politicians,
            promises = matchedPromises,
            projects = projects,
            stories = stories,
        )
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
    private val newsRepo: NewsroomRepository = NewsroomRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(KeptUiState(user = repo.auth.currentUser))
    val uiState: StateFlow<KeptUiState> = _uiState.asStateFlow()

    private var promisesListener: ListenerRegistration? = null
    private var verificationsListener: ListenerRegistration? = null
    private var endorsementsListener: ListenerRegistration? = null
    private var actorsListener: ListenerRegistration? = null
    private var eventsListener: ListenerRegistration? = null
    private var recordsListener: ListenerRegistration? = null
    private var politicianRecordsListener: ListenerRegistration? = null
    private var investigationsListener: ListenerRegistration? = null
    private var sourceRatingsListener: ListenerRegistration? = null
    private var reviewsListener: ListenerRegistration? = null
    private var moderatorListener: ListenerRegistration? = null
    private var moderatorUid: String? = null
    private var newsListeners: List<ListenerRegistration> = emptyList()
    private var myNewsListeners: List<ListenerRegistration> = emptyList()
    private var myNewsUid: String? = null
    private var newsReviewListener: ListenerRegistration? = null
    private var postRatingsListener: ListenerRegistration? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val nextUser = firebaseAuth.currentUser
        watchModerator(nextUser?.uid)
        watchMyNews(nextUser?.uid)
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
            onUpdate = { everything ->
                val (removedPromises, incoming) = everything.partition { it.removal != null }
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
                        removed = current.removed.copy(promises = removedPromises),
                    )
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(loading = false, snackbarMessage = msg) }
            },
        )

        verificationsListener = repo.observePublicVerifications(
            onUpdate = { everything ->
                val (removedList, list) = everything.partition { it.removal != null }
                val grouped = list.groupBy { it.promiseId }
                _uiState.update {
                    it.copy(verificationsByPromise = grouped, removed = it.removed.copy(verifications = removedList))
                }
            },
            onError = { /* non-fatal */ },
        )

        endorsementsListener = repo.observePublicEndorsements { list ->
            _uiState.update { it.copy(endorsements = list) }
        }

        actorsListener = repo.observePublicStoryActors { everything ->
            val (removedList, list) = everything.partition { it.removal != null }
            _uiState.update { it.copy(firestoreActors = list, removed = it.removed.copy(actors = removedList)) }
        }

        eventsListener = repo.observePublicStoryEvents { everything ->
            val (removedList, list) = everything.partition { it.removal != null }
            _uiState.update { it.copy(firestoreEvents = list, removed = it.removed.copy(events = removedList)) }
        }

        recordsListener = repo.observePublicStoryRecords { everything ->
            val (removedList, list) = everything.partition { it.removal != null }
            _uiState.update { it.copy(firestoreRecords = list, removed = it.removed.copy(records = removedList)) }
        }

        politicianRecordsListener = repo.observePublicPoliticianRecords { everything ->
            val (removedList, list) = everything.partition { it.removal != null }
            _uiState.update { it.copy(firestorePoliticianRecords = list, removed = it.removed.copy(politicianRecords = removedList)) }
        }

        investigationsListener = repo.observePublicInvestigations { everything ->
            val (removedList, list) = everything.partition { it.removal != null }
            _uiState.update { it.copy(firestoreInvestigations = list, removed = it.removed.copy(investigations = removedList)) }
        }

        reviewsListener = repo.observePublicReviews { list ->
            _uiState.update { it.copy(reviews = list) }
        }

        newsListeners = listOf(
            newsRepo.observePublicPosts(
                onUpdate = { list -> _uiState.update { it.copy(newsPosts = list) } },
                onError = { /* non-fatal: the Newsroom shows its built-in reports */ },
            ),
            newsRepo.observePublicEvidence { list -> _uiState.update { it.copy(newsEvidence = list) } },
            newsRepo.observePublicThreads { list -> _uiState.update { it.copy(communityThreads = list) } },
            newsRepo.observePublicReplies { list -> _uiState.update { it.copy(communityReplies = list) } },
        )
    }

    /** Listens to the signed-in person's own reports, drafts included. */
    private fun watchMyNews(uid: String?) {
        if (uid == myNewsUid) return
        myNewsListeners.forEach { it.remove() }
        myNewsListeners = emptyList()
        myNewsUid = uid
        _uiState.update { it.copy(myNewsPosts = emptyList()) }
        if (uid == null) return
        myNewsListeners = newsRepo.observeMyPosts(uid) { list ->
            _uiState.update { if (it.user?.uid == uid) it.copy(myNewsPosts = list) else it }
        }
    }

    /** Moderators also see the reports waiting for review. */
    private fun watchNewsReview(isModerator: Boolean) {
        newsReviewListener?.remove()
        newsReviewListener = null
        if (!isModerator) {
            _uiState.update { it.copy(reviewNewsPosts = emptyList()) }
            return
        }
        newsReviewListener = newsRepo.observeReviewQueue { list ->
            _uiState.update { it.copy(reviewNewsPosts = list) }
        }
    }

    private fun watchModerator(uid: String?) {
        if (uid == moderatorUid) return
        moderatorListener?.remove()
        moderatorListener = null
        moderatorUid = uid
        _uiState.update { it.copy(isModerator = false) }
        watchNewsReview(false)
        if (uid == null) return
        moderatorListener = repo.observeModerator(uid) { isMod ->
            val changed = _uiState.value.isModerator != isMod
            _uiState.update { if (it.user?.uid == uid) it.copy(isModerator = isMod) else it }
            if (changed) watchNewsReview(isMod)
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
        politicianRecordsListener?.remove()
        investigationsListener?.remove()
        sourceRatingsListener?.remove()
        reviewsListener?.remove()
        moderatorListener?.remove()
        newsListeners.forEach { it.remove() }
        myNewsListeners.forEach { it.remove() }
        newsReviewListener?.remove()
        postRatingsListener?.remove()
        super.onCleared()
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun setRoleFilter(filter: RoleFilter) {
        _uiState.update {
            it.copy(
                roleFilter = filter,
                discoveryHighlight = null,
                shuffleVersion = it.shuffleVersion + 1,
            )
        }
    }

    fun setStatusFilter(filter: StatusFilter) {
        _uiState.update {
            it.copy(
                statusFilter = filter,
                discoveryHighlight = null,
                shuffleVersion = it.shuffleVersion + 1,
            )
        }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                roleFilter = RoleFilter.ALL,
                statusFilter = StatusFilter.ALL,
                discoveryHighlight = null,
                shuffleVersion = it.shuffleVersion + 1,
            )
        }
    }

    fun dismissDiscoveryBanner() {
        _uiState.update { it.copy(discoveryHighlight = null) }
    }

    /** Throws the user into a random unexpected political story (never repeating the active one). */
    fun randomizeDiscovery(currentPromiseId: String?) {
        _uiState.update { current ->
            val pool = current.allPromises
            if (pool.isEmpty()) return@update current
            val candidates = pool.filter { it.id != currentPromiseId }.ifEmpty { pool }
            val picked = candidates.random()
            val rest = pool.filter { it.id != picked.id }.map { it.id }.shuffled()
            val highlight = current.discoveryHighlightFor(picked)
            current.copy(
                roleFilter = RoleFilter.ALL,
                statusFilter = StatusFilter.ALL,
                feedOrderIds = listOf(picked.id) + rest,
                discoveryHighlight = highlight,
                shuffleVersion = current.shuffleVersion + 1,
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
                discoveryHighlight = null,
                jumpTargetPromiseId = promiseId,
                shuffleVersion = current.shuffleVersion + 1,
            )
        }
    }

    fun clearJumpTarget() {
        _uiState.update { it.copy(jumpTargetPromiseId = null) }
    }

    fun shuffleFeed() {
        randomizeDiscovery(currentPromiseId = null)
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
            if (SignInKeyRepair.isKeyError(err)) {
                // A stale sign-in key on this phone. Firebase keeps the broken one loaded until
                // Kept restarts, so clear it now and ask for a restart.
                SignInKeyRepair.clear(activity.applicationContext, repo.auth.app.name)
                showMessage("Sign-in couldn't start: an old saved key on this phone was blocking it. Kept has cleared it. Close Kept fully, open it again and sign in.")
            } else {
                showMessage(err.localizedMessage ?: "Google Sign-In cancelled.")
            }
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

    /** Starts listening to the source ratings of one story; call when a story opens. */
    fun watchSourceRatings(promiseId: String) {
        if (_uiState.value.sourceRatingsPromiseId == promiseId && sourceRatingsListener != null) return
        sourceRatingsListener?.remove()
        _uiState.update { it.copy(sourceRatings = emptyList(), sourceRatingsPromiseId = promiseId) }
        sourceRatingsListener = repo.observeSourceRatings(promiseId) { list ->
            _uiState.update { current ->
                if (current.sourceRatingsPromiseId == promiseId) current.copy(sourceRatings = list) else current
            }
        }
    }

    /** Stops listening, unless another story has started listening since. */
    fun stopWatchingSourceRatings(promiseId: String) {
        if (_uiState.value.sourceRatingsPromiseId != promiseId) return
        sourceRatingsListener?.remove()
        sourceRatingsListener = null
        _uiState.update { it.copy(sourceRatings = emptyList(), sourceRatingsPromiseId = null) }
    }

    private fun myRating(promiseId: String, sourceUrl: String, uid: String): SourceRating? {
        val docId = SourceKeys.ratingDocId(promiseId, sourceUrl, uid)
        val state = _uiState.value
        return (state.sourceRatings + state.postRatings).firstOrNull { it.id == docId }
    }

    /** Sets one answer on the user's rating of a source; picking the same answer again clears it. */
    fun rateSource(activity: Activity, promiseId: String, sourceUrl: String, dimension: RatingDimension, choice: String) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            val existing = myRating(promiseId, sourceUrl, activeUser.uid)
            val current = existing?.valueFor(dimension).orEmpty()
            val next = if (current == choice) "" else choice
            fun pick(d: RatingDimension) = if (d == dimension) next else existing?.valueFor(d).orEmpty()
            try {
                repo.saveSourceRating(
                    user = activeUser,
                    promiseId = promiseId,
                    sourceUrl = sourceUrl,
                    relevance = pick(RatingDimension.RELEVANCE),
                    context = pick(RatingDimension.CONTEXT),
                    accuracy = pick(RatingDimension.ACCURACY),
                    basedOnUrl = existing?.basedOnUrl.orEmpty(),
                    existing = existing,
                )
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not save your rating.")
            }
        }
    }

    /** Records (or clears, with a blank link) the original report the user says a source is based on. */
    suspend fun setSourceOrigin(activity: Activity, promiseId: String, sourceUrl: String, basedOnUrl: String): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        val existing = myRating(promiseId, sourceUrl, activeUser.uid)
        return try {
            repo.saveSourceRating(
                user = activeUser,
                promiseId = promiseId,
                sourceUrl = sourceUrl,
                relevance = existing?.relevance.orEmpty(),
                context = existing?.context.orEmpty(),
                accuracy = existing?.accuracy.orEmpty(),
                basedOnUrl = basedOnUrl,
                existing = existing,
            )
            showMessage(if (basedOnUrl.isBlank()) "Original report removed" else "Original report saved")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save the original report.")
            false
        }
    }

    /** A moderator's decision on a contribution. Returns true once saved. */
    suspend fun submitReview(
        activity: Activity,
        item: ReviewItem,
        outcome: ReviewOutcome,
        accuracy: AccuracyFinding,
        depth: ResearchDepth,
        integrityConcern: Boolean,
        reason: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        if (!_uiState.value.isModerator) {
            showMessage("Only moderators can review contributions.")
            return false
        }
        if (item.ownerId == activeUser.uid) {
            showMessage("You can't review your own contribution.")
            return false
        }
        return try {
            repo.submitReview(
                moderator = activeUser,
                item = item,
                outcome = outcome,
                accuracy = accuracy,
                depth = depth,
                integrityConcern = integrityConcern,
                reason = reason,
                existing = _uiState.value.reviewsById[item.reviewId],
            )
            showMessage(if (outcome.points > 0) "Accepted · +${outcome.points} Kept Points" else "Decision saved")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save the decision.")
            false
        }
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
        photo: PhotoChoice? = null,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        val imageUrl = resolvePhoto(activity, activeUser, photo) ?: return false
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
                imageUrl = imageUrl,
            )
            _uiState.update { current ->
                current.copy(
                    roleFilter = RoleFilter.ALL,
                    statusFilter = StatusFilter.ALL,
                    feedOrderIds = listOf(newId) + current.feedOrderIds.filter { it != newId },
                    discoveryHighlight = null,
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
        proposedUsd: Long,
        allocatedUsd: Long,
        spentUsd: Long,
        progressPercent: Int,
        recipients: String,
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
                proposedUsd = proposedUsd,
                allocatedUsd = allocatedUsd,
                spentUsd = spentUsd,
                progressPercent = progressPercent,
                recipients = recipients,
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

    suspend fun addInvestigation(
        activity: Activity,
        promiseId: String,
        contributionType: InvestigationType,
        title: String,
        body: String,
        relatedPromiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createInvestigation(
                user = activeUser,
                promiseId = promiseId,
                contributionType = contributionType,
                title = title,
                body = body,
                relatedPromiseId = relatedPromiseId,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
            )
            showMessage("Published ${contributionType.label.lowercase()} with source")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not publish contribution.")
            false
        }
    }

    suspend fun reviseInvestigation(
        activity: Activity,
        existing: CommunityInvestigation,
        title: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        changeNote: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        if (activeUser.uid != existing.ownerId) {
            showMessage("Only the original contributor can revise this entry.")
            return false
        }
        if (existing.revisionNotes.size >= 20 || existing.revisionCount >= 50) {
            showMessage("Maximum revision history reached for this entry.")
            return false
        }
        return try {
            repo.reviseInvestigation(
                existing = existing,
                title = title,
                body = body,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
                changeNote = changeNote,
            )
            showMessage("Saved revision #${existing.revisionCount + 1}")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save revision.")
            false
        }
    }

    suspend fun addPoliticianRecord(
        activity: Activity,
        actorName: String,
        entryType: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        promiseId: String = "",
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            repo.createPoliticianRecord(
                user = activeUser,
                actorName = actorName,
                entryType = entryType,
                title = title,
                metaLabel = metaLabel,
                summary = summary,
                sourceUrl = sourceUrl,
                sourceTitle = sourceTitle,
                sourceDomain = sourceDomain,
                promiseId = promiseId,
            )
            showMessage("Added sourced ${entryType.label.lowercase()} for $actorName")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save profile record.")
            false
        }
    }

    /**
     * Turns the user's photo choice into the URL stored on the post: uploads a phone photo, checks
     * a pasted link. Returns "" for no photo, or null (after telling the user why) if it failed.
     */
    private suspend fun resolvePhoto(activity: Activity, user: FirebaseUser, photo: PhotoChoice?): String? {
        return when (photo) {
            null -> ""
            is PhotoChoice.Link -> when (val check = validateImageUrl(photo.url)) {
                is UrlValidation.Valid -> check.url
                is UrlValidation.Invalid -> {
                    showMessage(check.error)
                    null
                }
            }
            is PhotoChoice.Device -> try {
                _uiState.update { it.copy(uploadingPhoto = true) }
                val jpeg = PhotoPrep.toJpeg(activity.contentResolver, photo.uri)
                repo.uploadPromisePhoto(user, jpeg)
            } catch (err: Exception) {
                showMessage(photoUploadError(err))
                null
            } finally {
                _uiState.update { it.copy(uploadingPhoto = false) }
            }
        }
    }

    private fun photoUploadError(err: Exception): String {
        val raw = err.localizedMessage.orEmpty()
        return when {
            err is IllegalArgumentException && raw.isNotBlank() -> raw
            raw.contains("bucket", ignoreCase = true) || raw.contains("not found", ignoreCase = true) ->
                "Photo uploads aren't switched on for this app yet. Paste an image link instead."
            raw.contains("permission", ignoreCase = true) || raw.contains("unauthorized", ignoreCase = true) ->
                "Photo upload was refused. Paste an image link instead."
            else -> "Couldn't upload the photo. Check your connection or paste an image link."
        }
    }

    /** Sets, replaces or (with null) removes the photo on a post the user owns. */
    fun setPromisePhoto(activity: Activity, promise: CivicPromise, photo: PhotoChoice?) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            if (activeUser.uid != promise.ownerId) {
                showMessage("Only the person who posted this can change its photo.")
                return@launch
            }
            val imageUrl = resolvePhoto(activity, activeUser, photo) ?: return@launch
            try {
                repo.setPromisePhoto(promise.id, imageUrl, previousUrl = promise.imageUrl)
                showMessage(if (imageUrl.isBlank()) "Photo removed" else "Photo updated")
            } catch (err: Exception) {
                repo.deleteUploadedPhoto(if (imageUrl != promise.imageUrl) imageUrl else "")
                showMessage(err.localizedMessage ?: "Could not update the photo.")
            }
        }
    }

    /**
     * Takes an item out of the feed. Nothing is deleted: it stays in the Kept Archive, marked as
     * removed. Moderators removing someone else's item must give a reason (the rules check it).
     */
    fun removeItem(collection: ArchivedCollection, itemId: String, reason: String = "") {
        viewModelScope.launch {
            val uid = _uiState.value.user?.uid
            if (uid == null) {
                showMessage("Sign in to remove something you added.")
                return@launch
            }
            try {
                repo.removeItem(collection, itemId, uid, reason)
                showMessage(
                    if (collection == ArchivedCollection.PROMISES) {
                        "Post removed. The Kept Archive keeps it, marked as removed."
                    } else {
                        "Removed. The Kept Archive keeps it, marked as removed."
                    },
                )
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not remove it.")
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Kept Newsroom and Community
    // ---------------------------------------------------------------------------------------

    /** Starts listening to the source ratings of one report; call when a report opens. */
    fun watchPostRatings(postId: String) {
        if (_uiState.value.postRatingsId == postId && postRatingsListener != null) return
        postRatingsListener?.remove()
        _uiState.update { it.copy(postRatings = emptyList(), postRatingsId = postId) }
        postRatingsListener = repo.observeSourceRatings(postId) { list ->
            _uiState.update { current -> if (current.postRatingsId == postId) current.copy(postRatings = list) else current }
        }
    }

    fun stopWatchingPostRatings(postId: String) {
        if (_uiState.value.postRatingsId != postId) return
        postRatingsListener?.remove()
        postRatingsListener = null
        _uiState.update { it.copy(postRatings = emptyList(), postRatingsId = null) }
    }

    /** Saves a draft, starting it if [existing] is null. Returns the report's ID, or null if it failed. */
    suspend fun saveNewsDraft(activity: Activity, existing: NewsPost?, draft: NewsDraft): String? {
        val activeUser = ensureSignedIn(activity) ?: return null
        return try {
            val id = if (existing == null) {
                newsRepo.createDraft(activeUser, draft)
            } else {
                newsRepo.saveDraft(existing, draft)
                if (existing.ownerId == activeUser.uid && existing.invites != draft.invites) {
                    newsRepo.setInvites(existing, draft.invites)
                }
                existing.id
            }
            showMessage("Draft saved. Only you${if (draft.invites.isNotEmpty() || existing?.coAuthors?.isNotEmpty() == true) " and your co-authors" else ""} can see it.")
            id
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save the draft.")
            null
        }
    }

    /** Saves the latest text and sends the report to a moderator. Returns its ID once sent. */
    suspend fun submitNews(activity: Activity, existing: NewsPost?, draft: NewsDraft): String? {
        if (!Newsroom.canSubmit(draft)) {
            showMessage("Finish the checklist before sending it for review.")
            return null
        }
        val activeUser = ensureSignedIn(activity) ?: return null
        return try {
            val post = existing ?: run {
                val id = newsRepo.createDraft(activeUser, draft)
                NewsPost(
                    id = id, ownerId = activeUser.uid, authorName = publicAuthorName(activeUser.displayName),
                    invites = draft.invites, kind = draft.kind, section = draft.section, headline = draft.headline,
                    body = draft.body, sources = draft.sources, status = NewsStatus.DRAFT, createdAt = "", updatedAt = "",
                )
            }
            if (existing != null && existing.ownerId == activeUser.uid && existing.invites != draft.invites) {
                newsRepo.setInvites(existing, draft.invites)
            }
            newsRepo.submit(post, activeUser.uid, draft)
            showMessage("Sent for review. A moderator checks it before anyone else can see it.")
            post.id
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not send it for review.")
            null
        }
    }

    fun withdrawNews(activity: Activity, post: NewsPost) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            try {
                newsRepo.withdraw(post, activeUser.uid)
                showMessage("Back in your drafts.")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not withdraw it.")
            }
        }
    }

    /** A moderator's decision on a report in review. Returns true once saved. */
    suspend fun decideNews(activity: Activity, post: NewsPost, status: NewsStatus, note: String): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        if (!_uiState.value.isModerator) {
            showMessage("Only moderators can publish reports.")
            return false
        }
        if (post.isAuthor(activeUser.uid)) {
            showMessage("Another moderator has to review a report you wrote.")
            return false
        }
        return try {
            newsRepo.decide(post, activeUser.uid, status, note)
            showMessage(
                when (status) {
                    NewsStatus.PUBLISHED -> "Published to the Kept Newsroom."
                    NewsStatus.RETURNED -> "Returned to the authors with your notes."
                    else -> "Marked as not published, with your reason."
                },
            )
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save the decision.")
            false
        }
    }

    suspend fun reviseNews(activity: Activity, post: NewsPost, draft: NewsDraft, note: String): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        if (post.revisionCount > Newsroom.MAX_REVISIONS) {
            showMessage("This report has reached its limit of ${Newsroom.MAX_REVISIONS} revisions. Add a correction instead.")
            return false
        }
        if (!Newsroom.canSubmit(draft)) {
            showMessage("A published report still needs everything on the checklist.")
            return false
        }
        return try {
            newsRepo.revise(post, activeUser.uid, draft, note)
            showMessage("Revised. The earlier version stays readable in the editorial history.")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not save the revision.")
            false
        }
    }

    suspend fun correctNews(activity: Activity, post: NewsPost, text: String): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        if (post.corrections.size >= Newsroom.MAX_CORRECTIONS) {
            showMessage("This report has reached its limit of corrections.")
            return false
        }
        val byName = if (post.isAuthor(activeUser.uid)) publicAuthorName(activeUser.displayName) else "Kept moderator"
        return try {
            newsRepo.addCorrection(post, activeUser.uid, byName, text)
            showMessage("Correction published. It stays on the report for good.")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not add the correction.")
            false
        }
    }

    fun deleteNewsDraft(post: NewsPost, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                newsRepo.deleteDraft(post.id)
                showMessage("Draft deleted.")
                onDone()
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not delete the draft.")
            }
        }
    }

    fun respondToInvite(activity: Activity, post: NewsPost, accept: Boolean) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            try {
                if (accept) newsRepo.acceptInvite(post, activeUser) else newsRepo.declineInvite(post, activeUser.uid)
                showMessage(if (accept) "You're a co-author now." else "Invitation declined.")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not answer the invitation.")
            }
        }
    }

    /** A co-author leaves, or the owner takes a co-author off, before the report is published. */
    fun removeFromByline(activity: Activity, post: NewsPost, uid: String) {
        viewModelScope.launch {
            val activeUser = ensureSignedIn(activity) ?: return@launch
            try {
                if (uid == activeUser.uid) newsRepo.leave(post, uid) else newsRepo.removeCoAuthor(post, uid)
                showMessage(if (uid == activeUser.uid) "You've left this report." else "Co-author removed.")
            } catch (err: Exception) {
                showMessage(err.localizedMessage ?: "Could not change the byline.")
            }
        }
    }

    /** Uploads a PDF picked on the phone and returns it as a source, or null if it failed. */
    suspend fun uploadNewsDocument(activity: Activity, uri: android.net.Uri): com.kept.civic.model.NewsSource? {
        val activeUser = ensureSignedIn(activity) ?: return null
        val resolver = activity.contentResolver
        val type = resolver.getType(uri).orEmpty()
        if (type != "application/pdf") {
            showMessage("Attach a PDF document.")
            return null
        }
        _uiState.update { it.copy(uploadingDocument = true) }
        return try {
            val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                resolver.openInputStream(uri)?.use { input -> input.readBytes() }
            }
            when {
                bytes == null || bytes.isEmpty() -> {
                    showMessage("Couldn't read that file.")
                    null
                }
                bytes.size >= 10 * 1024 * 1024 -> {
                    showMessage("Documents must be under 10 MB.")
                    null
                }
                else -> {
                    val url = newsRepo.uploadDocument(activeUser, bytes)
                    val name = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                        ?.substringBeforeLast('.')
                        ?.replace('_', ' ')
                        ?.trim()
                        .orEmpty()
                    com.kept.civic.model.NewsSource(
                        kind = com.kept.civic.model.NewsSourceKind.DOCUMENT,
                        url = url,
                        title = name.ifBlank { "Attached document" }.take(140),
                        domain = com.kept.civic.data.OutletDirectory.hostOf(url),
                    )
                }
            }
        } catch (err: Exception) {
            val raw = err.localizedMessage.orEmpty()
            showMessage(
                when {
                    raw.contains("permission", ignoreCase = true) || raw.contains("unauthorized", ignoreCase = true) ->
                        "Document upload was refused. Add a link to the document instead."
                    else -> "Couldn't upload the document. Check your connection, or add a link to it instead."
                },
            )
            null
        } finally {
            _uiState.update { it.copy(uploadingDocument = false) }
        }
    }

    suspend fun addNewsEvidence(
        activity: Activity,
        postId: String,
        type: NewsEvidenceType,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            newsRepo.addEvidence(activeUser, postId, type, sourceUrl, sourceTitle, sourceDomain, note)
            showMessage("Added. A moderator will review it, and it counts toward your Kept Points if accepted.")
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not add your evidence.")
            false
        }
    }

    /** Starts a Community discussion. Returns its ID, or null if it failed. */
    suspend fun startThread(
        activity: Activity,
        kind: CommunityKind,
        title: String,
        body: String,
        promiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): String? {
        val activeUser = ensureSignedIn(activity) ?: return null
        return try {
            val id = newsRepo.createThread(activeUser, kind, title, body, promiseId, sourceUrl, sourceTitle, sourceDomain)
            showMessage("Posted to Kept Community.")
            id
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not post it.")
            null
        }
    }

    suspend fun replyToThread(
        activity: Activity,
        threadId: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ): Boolean {
        val activeUser = ensureSignedIn(activity) ?: return false
        return try {
            newsRepo.createReply(activeUser, threadId, body, sourceUrl, sourceTitle, sourceDomain)
            true
        } catch (err: Exception) {
            showMessage(err.localizedMessage ?: "Could not post your reply.")
            false
        }
    }
}
