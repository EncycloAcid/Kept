package com.kept.civic.data

import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileHubTest {

    @Test
    fun readsDatesFromFreeText() {
        assertEquals(202602, ProfileHub.dateKey("2026-02-01T12:00:00.000Z"))
        assertEquals(202112, ProfileHub.dateKey("Appropriation order · Approved Dec 2021"))
        assertEquals(202403, ProfileHub.dateKey("March 3, 2024"))
        assertEquals(202109, ProfileHub.dateKey("Sept 2021"))
        assertEquals(201700, ProfileHub.dateKey("Adopted by City Council · 2017"))
        assertEquals(201500, ProfileHub.dateKey("City of Paris · 2015–2025"))
        assertEquals(202112, ProfileHub.dateKey("Council vote 12–1 · Dec 2021"))
        assertNull(ProfileHub.dateKey("Roll call #42"))
        assertEquals("Dec 2021", ProfileHub.label(202112))
        assertEquals("2017", ProfileHub.label(201700))
        assertEquals("Undated", ProfileHub.label(0))
    }

    @Test
    fun statementsAreAttributedToWhoeverSaidThem() {
        assertTrue(ProfileHub.spokeFor("Mayor Michelle Wu", "Mayor Michelle Wu · Feb 2024", madeThePromise = true))
        assertFalse(ProfileHub.spokeFor("Mayor Michelle Wu", "Boston City Council · Dec 2021", madeThePromise = true))
        assertTrue(ProfileHub.spokeFor("Boston City Council", "Boston City Council · Dec 2021", madeThePromise = false))
        // An organization that made the promise speaks through its officials.
        assertTrue(ProfileHub.spokeFor("City of Austin", "Housing Director Deletta Dean · 2026", madeThePromise = true))
        assertFalse(ProfileHub.spokeFor("City of Austin", "Housing Director Deletta Dean · 2026", madeThePromise = false))
    }

    @Test
    fun buildsOneTimelineNewestFirstWithLinks() {
        val hub = build()
        val ids = hub.timeline.map { it.id }
        // Newest first: status check (Nov 2026), response (Mar 2026), quote (Feb 2024), vote (Dec 2021), promise (Aug 2021).
        assertEquals(listOf("check:v1", "record:r-response", "record:r-quote", "record:r-vote", "event:e1"), ids.take(5))
        // Undated entries go last.
        assertEquals("record:r-undated", ids.last())

        val promise = hub.timeline.first { it.id == "event:e1" }
        assertEquals(HubEntryKind.PROMISE, promise.kind)
        assertEquals(PromiseStatus.IN_PROGRESS, promise.status)

        val response = hub.responses.single()
        assertEquals(P1, response.promiseId)
        assertEquals("Free buses", response.promiseTitle)

        // A link to a promise that no longer exists is dropped, not shown broken.
        val orphan = hub.timeline.first { it.id == "record:r-undated" }
        assertNull(orphan.promiseId)
    }

    @Test
    fun skipsAStoryCopyOfAQuoteAlreadyOnTheProfile() {
        val hub = build()
        // The story's statement repeats the profile's quote, and the council's statement isn't hers.
        assertEquals(listOf("record:r-quote"), hub.statements.map { it.id })
    }

    @Test
    fun countsPromisesByStatusWithoutScoring() {
        val hub = build()
        assertEquals(1, hub.promiseCount)
        assertEquals(1, hub.statusCounts[PromiseStatus.IN_PROGRESS])
        assertEquals(0, hub.statusCounts[PromiseStatus.KEPT])
        // Every source behind the promise and the profile records, each once.
        assertEquals(hub.sources.map { it.key }.distinct().size, hub.sources.size)
    }

    private companion object {
        const val P1 = "p1"
        const val NAME = "Mayor Michelle Wu"
    }

    private val promise = CivicPromise(
        id = P1, ownerId = "u", authorName = "A", officialName = NAME, officialRole = OfficialRole.MAYOR,
        location = "Boston, MA", category = PolicyCategory.TRANSIT, title = "Free buses", details = "",
        targetDate = "", status = PromiseStatus.PENDING, sourceUrl = "https://www.boston.gov/free-bus",
        sourceTitle = "Program", sourceDomain = "boston.gov", backdropKey = BackdropKey.TRANSIT, endorseCount = 0,
        isPublic = true, createdAt = "2026-01-01T00:00:00.000Z", updatedAt = "2026-01-01T00:00:00.000Z",
    )

    private fun record(id: String, type: PoliticianRecordType, title: String, meta: String, promiseId: String = "", url: String = "https://www.wbur.org/$id") =
        PoliticianRecord(
            id = id, actorName = NAME, actorKey = NAME.lowercase(), ownerId = "u", authorName = "A", entryType = type,
            title = title, metaLabel = meta, summary = "Summary text here.", sourceUrl = url, sourceTitle = "Report",
            sourceDomain = "wbur.org", isPublic = true, createdAt = "2026-12-01T00:00:00.000Z", isSeedFallback = true,
            promiseId = promiseId,
        )

    private fun build(): ProfileHubData {
        val actor = StoryActor(
            id = "a1", promiseId = P1, ownerId = "u", authorName = "A", name = NAME, roleType = ActorRoleType.PROMISOR,
            roleSummary = "Made it", sourceUrl = promise.sourceUrl, sourceTitle = "", sourceDomain = "boston.gov",
            isPublic = true, createdAt = "2026-01-01T00:00:00.000Z",
        )
        val involvement = ActorInvolvement(actor, promise, PromiseStatus.IN_PROGRESS)
        val events = listOf(
            StoryEvent(
                id = "e1", promiseId = P1, ownerId = "u", authorName = "A", eventDate = "Aug 2021", stage = TimelineStage.ANNOUNCED,
                title = "Campaign pledge", description = "Promised free buses.", sourceUrl = "https://www.wbur.org/pledge",
                sourceTitle = "Pledge", sourceDomain = "wbur.org", isPublic = true, createdAt = "2021-08-01T00:00:00.000Z",
            ),
        )
        val checks = listOf(
            SourceVerification(
                id = "v1", promiseId = P1, ownerId = "u", authorName = "A", verdict = PromiseStatus.IN_PROGRESS,
                sourceUrl = "https://www.boston.gov/update", sourceTitle = "Update", sourceDomain = "boston.gov",
                note = "Extended again.", isPublic = true, createdAt = "2026-11-02T00:00:00.000Z",
            ),
        )
        val storyRecords = listOf(
            StoryRecord(
                id = "s1", promiseId = P1, ownerId = "u", authorName = "A", recordType = StoryRecordType.STATEMENT,
                title = "\"Free buses work\"", subtitle = "Mayor Michelle Wu · Feb 2024", summary = "Said it.",
                sourceUrl = "https://www.wgbh.org/a", sourceTitle = "WGBH", sourceDomain = "wgbh.org", isPublic = true,
                createdAt = "2024-02-01T00:00:00.000Z",
            ),
            StoryRecord(
                id = "s2", promiseId = P1, ownerId = "u", authorName = "A", recordType = StoryRecordType.STATEMENT,
                title = "\"We approve\"", subtitle = "Boston City Council · Dec 2021", summary = "Voted.",
                sourceUrl = "https://www.wbur.org/b", sourceTitle = "WBUR", sourceDomain = "wbur.org", isPublic = true,
                createdAt = "2021-12-01T00:00:00.000Z",
            ),
        )
        val profile = listOf(
            record("r-quote", PoliticianRecordType.PUBLIC_STATEMENT, "\"Free buses work\"", "Statement · Feb 2024", P1, url = "https://www.wgbh.org/a"),
            record("r-response", PoliticianRecordType.RESPONSE, "Answered on funding", "Press conference · Mar 2026", P1),
            record("r-vote", PoliticianRecordType.VOTE_RECORD, "Proposed the money", "Approved Dec 2021", P1),
            record("r-undated", PoliticianRecordType.POSITION, "Supports transit", "Long-held view", "deleted-promise"),
        )
        return ProfileHub.build(
            actorName = NAME,
            bio = null,
            involvements = listOf(involvement),
            eventsFor = { events },
            verificationsFor = { checks },
            recordsFor = { storyRecords },
            profileRecords = profile,
            promisesById = mapOf(P1 to promise),
            storySourcesFor = { p -> CoverageAnalysis.storySources(p, checks, listOf(actor), events, storyRecords, emptyList()) },
        )
    }
}
