package com.kept.civic.data

import com.kept.civic.model.AccuracyChoice
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.SourceVerification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageAnalysisTest {

    @Test
    fun outletLabelsFollowTheDocumentedOrder() {
        // Official web addresses come first.
        assertEquals(Perspective.OFFICIAL, OutletDirectory.identify("https://www.epa.gov/x").perspective)
        assertEquals(Perspective.OFFICIAL, OutletDirectory.identify("https://www.nyc.gov/page").perspective)
        assertEquals(Perspective.OFFICIAL, OutletDirectory.identify("https://www.gov.uk/guidance").perspective)
        // Published ratings, including subdomains of a rated outlet.
        assertEquals(Perspective.LEFT, OutletDirectory.identify("https://chicago.suntimes.com/a").perspective)
        assertEquals(Perspective.CENTER, OutletDirectory.identify("https://www.reuters.com/world/").perspective)
        assertEquals(Perspective.RIGHT, OutletDirectory.identify("https://www.foxnews.com/politics").perspective)
        // Nonprofit newsrooms without a rating are Independent.
        val wttw = OutletDirectory.identify("https://news.wttw.com/2023/05/13/x")
        assertEquals(Perspective.INDEPENDENT, wttw.perspective)
        assertEquals("WTTW News", wttw.name)
        // A network's rating doesn't carry over to stations it owns or to look-alike names.
        assertEquals(Perspective.NOT_RATED, OutletDirectory.identify("https://abc7ny.com/post/1").perspective)
        assertEquals(Perspective.NOT_RATED, OutletDirectory.identify("https://notfoxnews.com/").perspective)
        // Unknown sites are never guessed.
        val unknown = OutletDirectory.identify("https://example-news.net/story")
        assertEquals(Perspective.NOT_RATED, unknown.perspective)
        assertEquals(SourceType.UNKNOWN, unknown.type)
    }

    @Test
    fun everySeedSourceIsInTheOutletList() {
        val urls = SeedStoryCatalog.events.map { it.sourceUrl } +
            SeedStoryCatalog.records.map { it.sourceUrl } +
            SeedStoryCatalog.actors.map { it.sourceUrl } +
            SeedStoryCatalog.investigations.map { it.sourceUrl }
        val unlisted = urls.filter { OutletDirectory.identify(it).type == SourceType.UNKNOWN }
        assertTrue("Not in the outlet list: $unlisted", unlisted.isEmpty())
    }

    @Test
    fun linksThatDifferOnlyByTrackingShareAKey() {
        val a = SourceKeys.key("https://www.wbur.org/news/2024/02/x/?utm_source=tw&id=4#top")
        val b = SourceKeys.key("http://wbur.org/news/2024/02/x?id=4")
        assertEquals(a, b)
        assertNotEquals(a, SourceKeys.key("https://wbur.org/news/2024/02/y"))
        assertTrue(a.matches(Regex("^[a-f0-9]{20}$")))
    }

    @Test
    fun onePersonCountsOncePerSourceAndPerspectiveNeverAffectsRatings() {
        val url = "https://www.foxnews.com/politics/story"
        val ratings = listOf(
            rating("u1", url, accuracy = "inaccurate", updatedAt = "2026-01-01T00:00:00.000Z"),
            // The same person again, saved under another key: only the newer one counts.
            rating("u1", "$url?utm_source=x", accuracy = "accurate", updatedAt = "2026-02-01T00:00:00.000Z", key = "0000000000000000000a"),
            rating("u2", url, accuracy = "accurate"),
            rating("u3", url, accuracy = "partly"),
        )
        val latest = CoverageAnalysis.latestRatings(ratings)
        val a = CoverageAnalysis.assess(latest.getValue(SourceKeys.key(url)))
        assertEquals(3, a.raters)
        val accuracy = a.result(RatingDimension.ACCURACY)
        assertEquals(AccuracyChoice.ACCURATE, accuracy.leading)
        assertEquals(67, accuracy.percent(AccuracyChoice.ACCURATE))

        // The same ratings on an outlet with a different perspective give the same result.
        val other = "https://www.cbsnews.com/news/story"
        val moved = ratings.map { it.copy(sourceUrl = it.sourceUrl.replace(url, other)) }
        val b = CoverageAnalysis.assess(CoverageAnalysis.latestRatings(moved).getValue(SourceKeys.key(other)))
        assertEquals(a.dimensions, b.dimensions)
    }

    @Test
    fun perspectiveCountsAndBlindspots() {
        val promise = promise("https://www.boston.gov/news/free-buses")
        val verifications = listOf(
            verification("https://www.wbur.org/news/a"),
            verification("https://www.cbsnews.com/boston/news/b/"),
            verification("https://www.cbsnews.com/boston/news/b/?utm_medium=social"), // duplicate link
        )
        val investigations = listOf(
            investigation(InvestigationType.CLAIM_CHALLENGE, "Ridership figure doesn't match the audit"),
            investigation(InvestigationType.MISSING_EVIDENCE, "Final cost report"),
        )
        val sources = CoverageAnalysis.storySources(promise, verifications, emptyList(), emptyList(), emptyList(), investigations)
        assertEquals(3, sources.size)
        val counts = CoverageAnalysis.perspectiveCounts(sources)
        assertEquals(1, counts[Perspective.OFFICIAL])
        assertEquals(1, counts[Perspective.LEFT])
        assertEquals(1, counts[Perspective.INDEPENDENT])
        assertEquals(0, counts[Perspective.RIGHT])

        val blind = CoverageAnalysis.blindspots(sources, emptyMap(), emptyList(), emptyList(), verifications, investigations)
        assertEquals(listOf(Perspective.CENTER, Perspective.RIGHT), blind.missing)
        assertTrue(blind.disputed.any { it.contains("Ridership figure") })
        assertTrue(blind.missingInfo.any { it.contains("Final cost report") })
        assertTrue(blind.missingInfo.any { it.contains("budget or spending") })
        assertFalse(blind.missingInfo.any { it.contains("status check") })
    }

    @Test
    fun sharedOriginNeedsTwoSourcesTracingBackToOneReport() {
        val original = "https://www.boston.gov/news/free-buses"
        val promise = promise(original)
        val verifications = listOf(verification("https://www.wbur.org/news/a"), verification("https://www.boston.com/news/b"))
        val sources = CoverageAnalysis.storySources(promise, verifications, emptyList(), emptyList(), emptyList(), emptyList())
        val ratings = listOf(
            rating("u1", "https://www.wbur.org/news/a", basedOn = original),
            rating("u2", "https://www.boston.com/news/b", basedOn = "$original/"),
        )
        val assessments = CoverageAnalysis.assessAll(sources, ratings)
        val shared = CoverageAnalysis.sharedOrigins(sources, assessments)
        assertEquals(1, shared.size)
        assertEquals(3, shared.first().sources.size) // the original plus two sources based on it
        assertTrue(CoverageAnalysis.observations(sources, assessments).any { it.contains("same original report") })
    }

    @Test
    fun observationsDescribeCountsWithoutJudgingOutlets() {
        val promise = promise("https://www.epa.gov/rule")
        val sources = CoverageAnalysis.storySources(promise, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        val notes = CoverageAnalysis.observations(sources, emptyMap())
        assertEquals("1 source from 1 outlet.", notes[0])
        assertTrue(notes[1].startsWith("Every source so far is an official record"))
    }

    private fun rating(
        uid: String,
        url: String,
        accuracy: String = "",
        basedOn: String = "",
        updatedAt: String = "2026-01-01T00:00:00.000Z",
        key: String = SourceKeys.key(url),
    ) = SourceRating(
        id = "p1_${key}_$uid", promiseId = "p1", sourceKey = key, sourceUrl = url, ownerId = uid,
        relevance = "", context = "", accuracy = accuracy, basedOnUrl = basedOn,
        createdAt = updatedAt, updatedAt = updatedAt,
    )

    private fun promise(url: String) = CivicPromise(
        id = "p1", ownerId = "o", authorName = "A", officialName = "Mayor", officialRole = OfficialRole.MAYOR,
        location = "Boston", category = PolicyCategory.TRANSIT, title = "Free buses", details = "d",
        targetDate = "2026", status = PromiseStatus.IN_PROGRESS, sourceUrl = url, sourceTitle = "Main",
        sourceDomain = OutletDirectory.hostOf(url), backdropKey = BackdropKey.TRANSIT, endorseCount = 0,
        isPublic = true, createdAt = "2026-01-01T00:00:00.000Z", updatedAt = "2026-01-01T00:00:00.000Z",
    )

    private fun verification(url: String) = SourceVerification(
        id = url, promiseId = "p1", ownerId = "o", authorName = "A", verdict = PromiseStatus.IN_PROGRESS,
        sourceUrl = url, sourceTitle = "Check", sourceDomain = OutletDirectory.hostOf(url), note = "note",
        isPublic = true, createdAt = "2026-01-01T00:00:00.000Z",
    )

    private fun investigation(type: InvestigationType, title: String) = CommunityInvestigation(
        id = title, promiseId = "p1", ownerId = "o", authorName = "A", contributionType = type, title = title,
        body = "b", relatedPromiseId = "", sourceUrl = "https://www.boston.gov/news/free-buses", sourceTitle = "t",
        sourceDomain = "boston.gov", revisionCount = 1, revisionNotes = listOf("Rev 1"), isPublic = true,
        createdAt = "2026-01-01T00:00:00.000Z", updatedAt = "2026-01-01T00:00:00.000Z",
    )
}
