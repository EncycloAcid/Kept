package com.kept.civic.data

import com.kept.civic.model.BackdropKey
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCatalogTest {

    private data class Source(val where: String, val url: String, val title: String, val domain: String)

    private fun allSources(): List<Source> =
        SeedStoryCatalog.actors.map { Source(it.id, it.sourceUrl, it.sourceTitle, it.sourceDomain) } +
            SeedStoryCatalog.events.map { Source(it.id, it.sourceUrl, it.sourceTitle, it.sourceDomain) } +
            SeedStoryCatalog.records.map { Source(it.id, it.sourceUrl, it.sourceTitle, it.sourceDomain) } +
            SeedStoryCatalog.investigations.map { Source(it.id, it.sourceUrl, it.sourceTitle, it.sourceDomain) } +
            SeedPoliticianCatalog.bios.map { Source(it.actorName, it.sourceUrl, it.sourceTitle, it.sourceDomain) } +
            SeedPoliticianCatalog.records.map { Source(it.id, it.sourceUrl, it.sourceTitle, it.sourceDomain) }

    @Test
    fun `every source is an https link whose domain matches`() {
        for (s in allSources()) {
            val uri = URI(s.url)
            assertEquals("${s.where} must use https", "https", uri.scheme)
            val host = uri.host.orEmpty()
            assertTrue(
                "${s.where}: domain ${s.domain} does not match $host",
                host == s.domain || host.endsWith("." + s.domain),
            )
            assertTrue("${s.where} needs a source title", s.title.isNotBlank())
        }
    }

    @Test
    fun `ids are unique`() {
        val ids = SeedStoryCatalog.actors.map { it.id } +
            SeedStoryCatalog.events.map { it.id } +
            SeedStoryCatalog.records.map { it.id } +
            SeedStoryCatalog.investigations.map { it.id } +
            SeedPoliticianCatalog.records.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `every built-in promise has a promisor and a timeline`() {
        val promiseIds = SeedStoryCatalog.actors.map { it.promiseId }.toSet()
        assertEquals(8, promiseIds.size)
        for (id in promiseIds) {
            assertTrue("$id has no promisor", SeedStoryCatalog.actors.any { it.promiseId == id && it.roleType.name == "PROMISOR" })
            assertTrue("$id has no timeline", SeedStoryCatalog.events.any { it.promiseId == id })
        }
    }

    @Test
    fun `built-in promises get their checked source, others are left alone`() {
        val stale = promise("seed-boston-fare-free-bus", "https://www.boston.gov/departments/transportation/fare-free-bus-program")
        val fixed = SeedStoryCatalog.withCheckedSource(stale)
        assertEquals("https://www.boston.gov/departments/transportation/free-route-23-28-and-29-bus-program", fixed.sourceUrl)
        assertEquals("boston.gov", fixed.sourceDomain)

        val userPost = promise("abc123", "https://example.org/story")
        assertEquals(userPost, SeedStoryCatalog.withCheckedSource(userPost))
    }

    private fun promise(id: String, url: String) = CivicPromise(
        id = id,
        ownerId = "o",
        authorName = "a",
        officialName = "n",
        officialRole = OfficialRole.MAYOR,
        location = "l",
        category = PolicyCategory.TRANSIT,
        title = "t",
        details = "d",
        targetDate = "",
        status = PromiseStatus.PENDING,
        sourceUrl = url,
        sourceTitle = "old",
        sourceDomain = "old",
        backdropKey = BackdropKey.entries.first(),
        endorseCount = 0,
        isPublic = true,
        createdAt = "",
        updatedAt = "",
    )
}
