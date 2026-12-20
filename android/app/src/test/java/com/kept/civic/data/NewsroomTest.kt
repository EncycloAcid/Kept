package com.kept.civic.data

import com.kept.civic.model.CommunityKind
import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.FactCheckRating
import com.kept.civic.model.NewsCorrection
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSection
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.NewsStatus
import com.kept.civic.model.Removal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NewsroomTest {

    private val body = "The city council voted 7 to 2 on Tuesday to fund two more fare-free bus routes for another year. " +
        "Supporters said ridership rose on the routes that were already free, while opponents asked how the city would pay for it after the federal money runs out."

    private val source = NewsSource(NewsSourceKind.LINK, "https://www.boston.gov/news/fare-free-buses", "Fare-free bus routes extended", "boston.gov")

    private fun draft(kind: NewsKind = NewsKind.NEWS) = NewsDraft(
        kind = kind,
        headline = "Council extends fare-free bus routes",
        body = body,
        sources = listOf(source),
    )

    private fun post(
        id: String,
        publishedAt: String,
        breaking: Boolean = false,
        status: NewsStatus = NewsStatus.PUBLISHED,
        removal: Removal? = null,
    ) = NewsPost(
        id = id,
        ownerId = "u1",
        authorName = "Ana Ruiz",
        kind = NewsKind.NEWS,
        section = NewsSection.LOCAL,
        headline = "Headline $id",
        body = body,
        sources = listOf(source),
        breaking = breaking,
        status = status,
        createdAt = publishedAt,
        updatedAt = publishedAt,
        publishedAt = publishedAt,
        removal = removal,
    )

    @Test
    fun completeNewsReportIsReady() {
        assertTrue(Newsroom.readiness(draft()).all { it.met })
        assertTrue(Newsroom.precheck(draft()).isEmpty())
        assertTrue(Newsroom.canSubmit(draft()))
    }

    @Test
    fun reportWithoutSourcesCannotGoToReview() {
        val d = draft().copy(sources = emptyList())
        assertFalse(Newsroom.canSubmit(d))
        assertFalse(Newsroom.readiness(d).first { it.label == "At least one source" }.met)
    }

    @Test
    fun investigationsNeedLongerText() {
        assertTrue(body.length in Newsroom.BODY_MIN until Newsroom.INVESTIGATION_BODY_MIN)
        assertTrue(Newsroom.canSubmit(draft(NewsKind.NEWS)))
        assertFalse(Newsroom.canSubmit(draft(NewsKind.INVESTIGATION)))
    }

    @Test
    fun factCheckNeedsClaimAndFinding() {
        val d = draft(NewsKind.FACT_CHECK)
        assertFalse(Newsroom.canSubmit(d))
        val withClaim = d.copy(claim = "Ridership doubled on the free routes.", claimBy = "Mayor's office")
        assertFalse(Newsroom.canSubmit(withClaim))
        assertTrue(Newsroom.canSubmit(withClaim.copy(rating = FactCheckRating.MISSING_CONTEXT)))
    }

    @Test
    fun updateNeedsTheStoryItUpdates() {
        val d = draft(NewsKind.UPDATE)
        assertFalse(Newsroom.canSubmit(d))
        assertTrue(Newsroom.canSubmit(d.copy(relatedPromiseIds = listOf("p1"))))
        assertTrue(Newsroom.canSubmit(d.copy(relatedPostIds = listOf("r1"))))
    }

    @Test
    fun precheckBlocksShoutingContactDetailsAndAds() {
        assertTrue(Newsroom.precheck(draft().copy(headline = "COUNCIL EXTENDS FREE BUSES TODAY")).any { it.blocking })
        assertTrue(Newsroom.precheck(draft().copy(body = "$body Email me at someone@example.com.")).any { it.blocking })
        assertTrue(Newsroom.precheck(draft().copy(body = "$body Call 617-555-0100 for details.")).any { it.blocking })
        assertTrue(Newsroom.precheck(draft().copy(body = "$body Click here for a free giveaway.")).any { it.blocking })
        // Dollar amounts and years aren't phone numbers.
        assertTrue(Newsroom.precheck(draft().copy(body = "$body The routes cost $8,000,000 in 2024 and 2025.")).none { it.blocking })
    }

    @Test
    fun duplicateSourceIsAWarningNotABlock() {
        val issues = Newsroom.precheck(draft().copy(sources = listOf(source, source.copy(url = "https://boston.gov/news/fare-free-buses/"))))
        assertTrue(issues.isNotEmpty())
        assertTrue(issues.none { it.blocking })
    }

    @Test
    fun storedTitleIsOneLineWithinLimits() {
        assertEquals("Two lines here", Newsroom.storedTitle(source.copy(title = "Two\nlines   here")))
        assertEquals("boston.gov", Newsroom.storedTitle(source.copy(title = " a ")))
        assertEquals(140, Newsroom.storedTitle(source.copy(title = "x".repeat(300))).length)
    }

    @Test
    fun developingStoriesComeFirstForTwoDays() {
        val now = Instant.parse("2026-12-20T12:00:00Z")
        val oldBreaking = post("a", "2026-12-15T12:00:00.000Z", breaking = true)
        val freshBreaking = post("b", "2026-12-19T12:00:00.000Z", breaking = true)
        val newest = post("c", "2026-12-20T09:00:00.000Z")
        val draft = post("d", "2026-12-20T10:00:00.000Z", status = NewsStatus.DRAFT)
        val removed = post("e", "2026-12-20T11:00:00.000Z", removal = Removal("2026-12-20T11:30:00.000Z", "u1", ""))
        assertTrue(Newsroom.isBreakingNow(freshBreaking, now))
        assertFalse(Newsroom.isBreakingNow(oldBreaking, now))
        assertEquals(listOf("b", "c", "a"), Newsroom.ordered(listOf(oldBreaking, freshBreaking, newest, draft, removed), now).map { it.id })
    }

    @Test
    fun paragraphsSplitOnBlankLines() {
        assertEquals(listOf("One.", "Two\nstill two.", "Three."), Newsroom.paragraphs("One.\n\n Two\nstill two.\n \n\nThree.\n"))
    }

    @Test
    fun excerptCutsAtAWord() {
        val e = Newsroom.excerpt(body, 60)
        assertTrue(e.endsWith("…"))
        assertTrue(e.length <= 60)
        assertFalse(e.removeSuffix("…").endsWith(" "))
    }

    private fun thread() = CommunityThread(
        id = "t1", ownerId = "u1", authorName = "Ana Ruiz", kind = CommunityKind.QUESTION,
        title = "Where did the bus money go?", body = "The budget shows a line for it, but no contract.",
        promiseId = "p1", sourceUrl = "https://www.boston.gov/budget", sourceTitle = "City budget", sourceDomain = "boston.gov",
        createdAt = "2026-12-01T10:00:00.000Z",
    )

    private fun reply(id: String, owner: String, url: String, removed: Boolean = false) = CommunityReply(
        id = id, threadId = "t1", ownerId = owner, authorName = "Person $owner", body = "Found this.",
        sourceUrl = url, sourceTitle = if (url.isBlank()) "" else "A record", sourceDomain = if (url.isBlank()) "" else OutletDirectory.hostOf(url),
        createdAt = "2026-12-0${id.last()}T10:00:00.000Z",
        removal = if (removed) Removal("2026-12-09T00:00:00.000Z", owner, "") else null,
    )

    @Test
    fun discussionBecomesAnInvestigationOnceItHasThreeSources() {
        val replies = listOf(
            reply("r2", "u2", "https://www.wbur.org/news/buses"),
            reply("r3", "u3", "https://www.boston.gov/budget/"), // same as the opening source
            reply("r4", "u3", "https://www.youtube.com/watch?v=abc", removed = true),
            reply("r5", "u4", ""),
        )
        val sources = Newsroom.threadSources(thread(), replies)
        assertEquals(2, sources.size)
        assertFalse(Newsroom.canStartInvestigation(sources))

        val more = replies + reply("r6", "u5", "https://www.youtube.com/watch?v=def")
        val enough = Newsroom.threadSources(thread(), more)
        assertTrue(Newsroom.canStartInvestigation(enough))
        assertEquals(NewsSourceKind.VIDEO, enough.last().kind)

        val d = Newsroom.draftFromThread(thread(), more)
        assertEquals(NewsKind.INVESTIGATION, d.kind)
        assertEquals("t1", d.fromThreadId)
        assertEquals(listOf("p1"), d.relatedPromiseIds)
        assertEquals(3, d.sources.size)
        assertTrue(d.body.contains("Where did the bus money go?"))
    }

    @Test
    fun sourceKindsFromLinks() {
        assertEquals(NewsSourceKind.VIDEO, Newsroom.kindFor("https://youtu.be/abc"))
        assertEquals(NewsSourceKind.DOCUMENT, Newsroom.kindFor("https://example.gov/report.PDF?x=1"))
        assertEquals(NewsSourceKind.LINK, Newsroom.kindFor("https://www.wbur.org/news"))
    }

    @Test
    fun builtInReportsAreComplete() {
        SeedNewsroom.posts.forEach { p ->
            val d = NewsDraft.of(p)
            assertTrue(p.id, Newsroom.canSubmit(d))
            assertTrue(p.id, p.isPublished && p.isSeed)
        }
    }

    @Test
    fun authorPageShowsPublishedWorkOnly() {
        val published = post("a", "2026-12-10T12:00:00.000Z").copy(
            coAuthors = listOf(NewsPerson("u2", "Ben Ode")),
            corrections = listOf(NewsCorrection("2026-12-11T12:00:00.000Z", "u1", "Ana Ruiz", "The vote was 7 to 2, not 8 to 1.")),
        )
        val investigation = post("b", "2026-12-12T12:00:00.000Z").copy(kind = NewsKind.INVESTIGATION)
        val draft = post("c", "2026-12-13T12:00:00.000Z", status = NewsStatus.DRAFT)
        val sources = AuthorSources(posts = listOf(published, investigation, draft), threads = listOf(thread()))

        val ana = AuthorProfiles.build("u1", sources)
        assertEquals("Ana Ruiz", ana.name)
        assertEquals(listOf("a"), ana.reports.map { it.id })
        assertEquals(listOf("b"), ana.investigations.map { it.id })
        assertEquals(1, ana.corrections.size)
        assertEquals("Issued by the author", ana.corrections.single().kind)
        assertTrue(ana.activity.any { it.link == AuthorLink.Thread("t1") })
        assertEquals("2026-12-01T10:00:00.000Z", ana.since)

        val ben = AuthorProfiles.build("u2", sources)
        assertEquals("Ben Ode", ben.name)
        assertEquals(listOf("a"), ben.reports.map { it.id })

        assertEquals(listOf("Ana Ruiz", "Ben Ode"), AuthorProfiles.directory(sources).map { it.name })
        assertEquals(listOf("Ben Ode"), AuthorProfiles.directory(sources, exclude = setOf("u1")).map { it.name })
    }
}
