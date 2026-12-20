package com.kept.civic.data

import com.kept.civic.data.SeedStoryCatalog.Src
import com.kept.civic.model.NewsAction
import com.kept.civic.model.NewsHistoryEntry
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSection
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.NewsStatus

/**
 * Built-in Newsroom reports from the Kept Civic Desk. Every fact in them comes from the checked
 * sources already used in the built-in Boston story, and each one is attached.
 */
object SeedNewsroom {
    private const val BOSTON = "seed-boston-fare-free-bus"
    const val BOSTON_NEWS = "seed-news-bos-2026"
    const val BOSTON_INVESTIGATION = "seed-inv-bos-four-years"

    private const val DESK = "Kept Civic Desk"
    private const val MODERATOR = "system_moderator"

    private fun link(url: String, title: String, domain: String) = NewsSource(NewsSourceKind.LINK, url, title, domain)

    private val junExtension = link(Src.BOS_JUN_2026, "Free MBTA bus routes extended through end of year, Wu announces", "boston.com")
    private val febExtension = link(Src.BOS_FEB_2026, "Boston's fare-free bus program extended through June", "wbur.org")
    private val councilVote = link(Src.BOS_COUNCIL_VOTE, "Boston City Council green lights Wu's plan for 3 free bus routes", "wbur.org")

    private fun history(submitted: String, published: String, note: String) = listOf(
        NewsHistoryEntry(submitted, AuthorProfiles.SEED_OWNER, NewsAction.SUBMITTED, ""),
        NewsHistoryEntry(published, MODERATOR, NewsAction.PUBLISHED, note),
    )

    val posts: List<NewsPost> = listOf(
        NewsPost(
            id = BOSTON_NEWS,
            ownerId = AuthorProfiles.SEED_OWNER,
            authorName = DESK,
            kind = NewsKind.NEWS,
            section = NewsSection.LOCAL,
            headline = "Boston keeps three bus routes free through 2026, with no plan yet for 2027",
            body = """
                Boston will keep bus Routes 23, 28 and 29 free through December 31, 2026. Mayor Michelle Wu announced the extension with the MBTA in June. Riders took nearly 23,000 free trips on the three routes each weekday in 2026.

                In February, the city had used the last of its federal COVID relief money to keep the routes free through June. Long-term funding was still unresolved then, and plans for 2027 have not been set.

                The routes have been free since March 2022, after the City Council voted 12–1 in December 2021 to spend ${'$'}8 million in federal relief money on them.
            """.trimIndent(),
            sources = listOf(junExtension, febExtension, councilVote),
            relatedPromiseIds = listOf(BOSTON),
            status = NewsStatus.PUBLISHED,
            createdAt = "2026-06-10T12:00:00.000Z",
            updatedAt = "2026-06-10T12:00:00.000Z",
            publishedAt = "2026-06-10T14:00:00.000Z",
            history = history("2026-06-10T12:00:00.000Z", "2026-06-10T14:00:00.000Z", "Checked each figure against the linked sources."),
            isSeed = true,
        ),
        NewsPost(
            id = BOSTON_INVESTIGATION,
            ownerId = AuthorProfiles.SEED_OWNER,
            authorName = DESK,
            kind = NewsKind.INVESTIGATION,
            section = NewsSection.GOVERNMENT,
            headline = "Four years of free buses in Boston: what was spent and what riders got",
            body = """
                Boston's fare-free buses began as a pilot. In August 2021, under Acting Mayor Kim Janey, fares came off Route 28, which then became the busiest route in the MBTA bus system.

                The money. In December 2021 the City Council voted 12–1 to spend ${'$'}8 million in federal COVID relief money to keep Routes 23, 28 and 29 free for two years. In February 2024, Mayor Michelle Wu committed ${'$'}350,000 a month in federal relief, about ${'$'}8.4 million over two more years. In February 2026 the city used the last of that relief money to extend the program through June.

                The riders. The city's March 2023 mid-program report found that ridership on the three routes grew faster than on the rest of the bus system, travel times held steady, and 26% of riders saved more than ${'$'}20 a month. By February 2024 the city had counted 12 million free trips. In 2026, riders took nearly 23,000 free trips each weekday.

                What's missing. No final evaluation of the program has been found, and how free fares would be paid for after 2026 has not been set. If you find either, share it in Kept Community.
            """.trimIndent(),
            sources = listOf(
                link(Src.BOS_PROGRAM, "Free Route 23, 28, and 29 Bus Program", "boston.gov"),
                NewsSource(NewsSourceKind.DOCUMENT, Src.BOS_REPORT, "Fare Free Mid Program Report (PDF)", "boston.gov"),
                councilVote,
                link(Src.BOS_2024, "Three bus routes to stay fare-free in Boston until 2026", "wgbh.org"),
                febExtension,
                junExtension,
            ),
            relatedPromiseIds = listOf(BOSTON),
            relatedPostIds = listOf(BOSTON_NEWS),
            status = NewsStatus.PUBLISHED,
            createdAt = "2026-12-18T12:00:00.000Z",
            updatedAt = "2026-12-18T12:00:00.000Z",
            publishedAt = "2026-12-18T15:00:00.000Z",
            history = history("2026-12-18T12:00:00.000Z", "2026-12-18T15:00:00.000Z", "Every figure matches its source; the gaps are stated as gaps."),
            isSeed = true,
        ),
    )
}
