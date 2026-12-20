package com.kept.civic.data

import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.InvestigationVersion
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.Removal
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeptArchiveTest {

    @Test
    fun keepsEverythingDatedByWhenItHappened() {
        val entries = build()
        val promise = entries.single { it.id == "promises:$P1" }
        // Dated by the original announcement, not by when it was posted to Kept.
        assertEquals(201206, promise.sortKey)
        assertEquals(ArchiveKind.PROMISE, promise.kind)

        val original = entries.single { it.id == "story_events:announce" }
        assertEquals(ArchiveKind.STATEMENT, original.kind)
        assertEquals("Original statement", original.label)

        val vote = entries.single { it.id == "story_events:vote" }
        assertEquals(ArchiveKind.DEVELOPMENT, vote.kind)
        assertEquals("Legislative action", vote.label)
        assertEquals(201511, vote.sortKey)

        // Newest first, undated last.
        assertEquals("verifications:v2", entries.first().id)
        assertNull(entries.last().sortKey)

        // Without a documented date of its own, an item is dated by when it was added, and says so.
        val actor = entries.single { it.id == "story_actors:a1" }
        assertTrue(actor.datedByAdded)
        assertEquals("Added May 2025", actor.dateLabel)
        assertFalse(vote.datedByAdded)

        // Implicit "made the promise" actors are display helpers, not records.
        assertTrue(entries.none { it.id.contains("implicit-promisor") })
        assertTrue(entries.any { it.id == "story_actors:a1" })
    }

    @Test
    fun statusChangesShowWhatChangedAndSkipRemovedChecks() {
        val entries = build()
        val first = entries.single { it.id == "verifications:v1" }
        assertEquals(PromiseStatus.PENDING, first.previousStatus)
        assertEquals("Pending → In Progress", first.title)
        assertEquals("Status change", first.label)

        // v-removed was taken back, so it moved nothing; v2 follows on from v1.
        val removed = entries.single { it.id == "verifications:v-removed" }
        assertTrue(removed.isRemoved)
        assertNull(removed.previousStatus)
        val second = entries.single { it.id == "verifications:v2" }
        assertEquals(PromiseStatus.IN_PROGRESS, second.previousStatus)
        assertEquals("In Progress → Kept", second.title)
    }

    @Test
    fun correctionsKeepEveryVersion() {
        val correction = build().single { it.id == "investigations:fix" }
        assertEquals(ArchiveKind.CORRECTION, correction.kind)
        assertEquals(1, correction.previousVersions.size)
        assertEquals("Four routes", correction.previousVersions.single().title)
        // A write-up has no date of its own: it says when it was added, not when it happened.
        assertTrue(correction.dateLabel.startsWith("Added "))
    }

    @Test
    fun moderatorRemovalsShowOnlyTheReason() {
        val entries = build()
        val own = entries.single { it.id == "story_records:quote" }
        assertTrue(own.isRemoved)
        assertFalse(own.removedByModerator)
        assertEquals("\"We'll make buses free\"", own.title)

        val moderated = entries.single { it.id == "politician_records:abuse" }
        assertTrue(moderated.removedByModerator)
        assertEquals("Removed by a moderator", moderated.title)
        assertEquals("Personal attack, not a statement.", moderated.detail)
        assertEquals("", moderated.sourceUrl)
        // What it said can't be found by searching either.
        assertTrue(KeptArchive.search(entries, "insult").isEmpty())
    }

    @Test
    fun searchMatchesEveryWordAcrossFieldsAndYears() {
        val entries = build()
        assertEquals(
            listOf("story_events:vote"),
            KeptArchive.search(entries, "council 2015").map { it.id },
        )
        // Person, place and source domain all count.
        assertTrue(KeptArchive.search(entries, "wu boston").isNotEmpty())
        assertTrue(KeptArchive.search(entries, "wbur.org").isNotEmpty())
        // Every word must match.
        assertTrue(KeptArchive.search(entries, "council paris").isEmpty())
        // Filters by kind and year.
        val statusIn2026 = KeptArchive.search(entries, "", setOf(ArchiveKind.STATUS_CHANGE), 2026)
        assertEquals(setOf("verifications:v2", "verifications:v-removed"), statusIn2026.map { it.id }.toSet())
        // Earlier versions are searchable too.
        assertEquals(listOf("investigations:fix"), KeptArchive.search(entries, "four routes").map { it.id })
    }

    @Test
    fun countsByYearOldestFirst() {
        val counts = KeptArchive.yearCounts(build())
        assertEquals(2012, counts.first().first)
        assertEquals(2026, counts.last().first)
        assertEquals(counts.sortedBy { it.first }, counts)
        assertEquals(2, counts.toMap()[2012]) // the promise and its announcement
    }

    @Test
    fun recordShowsThenEverythingSinceAndNow() {
        val record = KeptArchive.recordFor(P1, build())
        assertNotNull(record)
        record!!
        assertEquals(listOf("story_events:announce"), record.originalStatements.map { it.id })
        // Oldest first, removed items included.
        val ids = record.developments.map { it.id }
        assertEquals("story_events:vote", ids.first())
        assertTrue("verifications:v-removed" in ids)
        // Who's involved is searchable, but it's not a development.
        assertFalse("story_actors:a1" in ids)
        assertTrue(record.developments.zipWithNext().all { (a, b) -> (a.sortKey ?: Int.MAX_VALUE) <= (b.sortKey ?: Int.MAX_VALUE) })
        // Today: the latest check still standing.
        assertEquals(PromiseStatus.KEPT, record.statusNow)
        assertEquals("verifications:v2", record.latestEvidence?.id)
        assertTrue(record.sourceCount >= 3)

        assertNull(KeptArchive.recordFor("missing", build()))

        // A development newer than the last status check is the latest evidence.
        val withNews = build() + ArchiveEntry(
            id = "story_events:news", kind = ArchiveKind.DEVELOPMENT, label = "Progress evidence", sortKey = 202612,
            title = "Routes stay free", detail = "", promiseId = P1, sourceUrl = "https://www.boston.gov/news",
        )
        assertEquals("story_events:news", KeptArchive.recordFor(P1, withNews)?.latestEvidence?.id)
    }

    @Test
    fun theSameQuoteOnAStoryAndAProfileIsKeptOnce() {
        val quote = StoryRecord(
            id = "q-story", promiseId = P1, ownerId = "erin", authorName = "Erin", recordType = StoryRecordType.STATEMENT,
            title = "\"Free buses work.\"", subtitle = "Mayor Michelle Wu · Feb 2024", summary = "At a rally.",
            sourceUrl = "https://www.wbur.org/q", sourceTitle = "WBUR", sourceDomain = "wbur.org",
            isPublic = true, createdAt = "2026-02-01T00:00:00Z", removal = Removal("2026-02-02T00:00:00Z", "erin", ""),
        )
        val sameOnProfile = PoliticianRecord(
            id = "q-profile", actorName = "Mayor Michelle Wu", actorKey = "mayor michelle wu", ownerId = "dan", authorName = "Dan",
            entryType = PoliticianRecordType.PUBLIC_STATEMENT, title = "Free buses work", metaLabel = "Feb 2024",
            summary = "Same quote, added from her profile.", sourceUrl = "https://www.wbur.org/q", sourceTitle = "WBUR",
            sourceDomain = "wbur.org", isPublic = true, createdAt = "2026-02-03T00:00:00Z", promiseId = P1,
        )
        val entries = KeptArchive.build(
            listOf(promise(P1, "Free buses")), emptyList(), emptyList(), emptyList(), listOf(quote), emptyList(), listOf(sameOnProfile),
        )
        // One copy, and the one still standing wins over the removed one.
        assertEquals(listOf("politician_records:q-profile"), entries.filter { it.kind == ArchiveKind.STATEMENT }.map { it.id })
    }

    @Test
    fun removedPromiseStaysInTheArchive() {
        val removedPromise = promise(P2, "Clean the river", removal = Removal("2026-12-01T00:00:00Z", "owner", "Posted twice"))
        val entries = KeptArchive.build(
            listOf(promise(P1, "Free buses"), removedPromise),
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
        )
        val e = entries.single { it.id == "promises:$P2" }
        assertTrue(e.isRemoved)
        assertFalse(e.removedByModerator)
        assertEquals("Clean the river", e.title)
        assertEquals("Posted twice", KeptArchive.recordFor(P2, entries)?.promise?.removal?.reason)
    }

    private fun build(): List<ArchiveEntry> = KeptArchive.build(
        promises = listOf(promise(P1, "Make bus routes fare-free")),
        verifications = listOf(
            verification("v1", PromiseStatus.IN_PROGRESS, "2025-03-01T00:00:00Z"),
            verification(
                "v-removed", PromiseStatus.BROKEN, "2026-01-01T00:00:00Z",
                removal = Removal("2026-01-02T00:00:00Z", "carol", "Wrong story"),
            ),
            verification("v2", PromiseStatus.KEPT, "2026-11-01T00:00:00Z"),
        ),
        actors = listOf(
            StoryActor(
                "a1", P1, "dan", "Dan", "MBTA", ActorRoleType.IMPLEMENTER, "Runs the buses.",
                "https://www.mbta.com/x", "MBTA", "mbta.com", true, "2025-05-01T00:00:00Z",
            ),
            StoryActor(
                "implicit-promisor-$P1", P1, "owner", "Owner", "Mayor Michelle Wu", ActorRoleType.PROMISOR, "Made it.",
                "https://www.boston.gov/x", "Boston", "boston.gov", true, "2024-01-01T00:00:00Z",
            ),
        ),
        events = listOf(
            event("announce", TimelineStage.ANNOUNCED, "June 2012", "Wu promises free buses"),
            event("vote", TimelineStage.VOTE, "Nov 2015", "City Council funds the pilot"),
        ),
        records = listOf(
            StoryRecord(
                id = "quote", promiseId = P1, ownerId = "erin", authorName = "Erin", recordType = StoryRecordType.STATEMENT,
                title = "\"We'll make buses free\"", subtitle = "Mayor Michelle Wu · Feb 2024", summary = "At a rally.",
                sourceUrl = "https://www.wbur.org/news/x", sourceTitle = "WBUR", sourceDomain = "wbur.org",
                isPublic = true, createdAt = "2026-02-01T00:00:00Z",
                removal = Removal("2026-02-02T00:00:00Z", "erin", ""),
            ),
        ),
        investigations = listOf(
            CommunityInvestigation(
                id = "fix", promiseId = P1, ownerId = "bob", authorName = "Bob", contributionType = InvestigationType.CORRECTION,
                title = "Three routes, not four", body = "Routes 23, 28 and 29.", relatedPromiseId = "",
                sourceUrl = "https://www.boston.gov/r", sourceTitle = "Program", sourceDomain = "boston.gov",
                revisionCount = 2, revisionNotes = listOf("Rev 1", "Rev 2"), isPublic = true,
                createdAt = "2026-03-01T00:00:00Z", updatedAt = "2026-03-02T00:00:00Z",
                previousVersions = listOf(
                    InvestigationVersion("Four routes", "Four routes are free.", "https://www.boston.gov/r", "Program", "boston.gov", "2026-03-01T00:00:00Z"),
                ),
            ),
        ),
        politicianRecords = listOf(
            PoliticianRecord(
                id = "abuse", actorName = "Mayor Michelle Wu", actorKey = "mayor michelle wu", ownerId = "troll", authorName = "Troll",
                entryType = PoliticianRecordType.PUBLIC_STATEMENT, title = "An insult", metaLabel = "Today",
                summary = "An insult about her.", sourceUrl = "https://example.com/x", sourceTitle = "X", sourceDomain = "example.com",
                isPublic = true, createdAt = "2026-04-01T00:00:00Z",
                removal = Removal("2026-04-02T00:00:00Z", "mod1", "Personal attack, not a statement."),
            ),
            PoliticianRecord(
                id = "undated", actorName = "Mayor Michelle Wu", actorKey = "mayor michelle wu", ownerId = "erin", authorName = "Erin",
                entryType = PoliticianRecordType.POSITION, title = "Supports transit", metaLabel = "Position",
                summary = "Long-time transit supporter.", sourceUrl = "https://www.boston.gov/p", sourceTitle = "Bio", sourceDomain = "boston.gov",
                isPublic = true, createdAt = "",
            ),
        ),
    )

    private fun promise(id: String, title: String, removal: Removal? = null) = CivicPromise(
        id = id, ownerId = "owner", authorName = "Owner", officialName = "Mayor Michelle Wu", officialRole = OfficialRole.MAYOR,
        location = "Boston, MA", category = PolicyCategory.TRANSIT, title = title, details = "Details for $title.",
        targetDate = "2026", status = PromiseStatus.PENDING, sourceUrl = "https://www.boston.gov/$id", sourceTitle = "City",
        sourceDomain = "boston.gov", backdropKey = BackdropKey.CITY_HALL, endorseCount = 0, isPublic = true,
        createdAt = "2026-01-15T00:00:00Z", updatedAt = "2026-01-15T00:00:00Z", removal = removal,
    )

    private fun verification(id: String, verdict: PromiseStatus, createdAt: String, removal: Removal? = null) = SourceVerification(
        id = id, promiseId = P1, ownerId = "carol", authorName = "Carol", verdict = verdict,
        sourceUrl = "https://www.wbur.org/$id", sourceTitle = "WBUR $id", sourceDomain = "wbur.org",
        note = "Checked against the city's report.", isPublic = true, createdAt = createdAt, removal = removal,
    )

    private fun event(id: String, stage: TimelineStage, date: String, title: String) = StoryEvent(
        id = id, promiseId = P1, ownerId = "dan", authorName = "Dan", eventDate = date, stage = stage, title = title,
        description = "What happened: $title.", sourceUrl = "https://www.boston.gov/$id", sourceTitle = "Boston $id",
        sourceDomain = "boston.gov", isPublic = true, createdAt = "2025-06-01T00:00:00Z",
    )

    private companion object {
        const val P1 = "p1"
        const val P2 = "p2"
    }
}
