package com.kept.civic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArticleReaderTest {

    @Test
    fun readsNewsArticleStructuredData() {
        val html = """
            <html><head>
            <title>Ignore me | Example News</title>
            <script type="application/ld+json">
            {"@context":"https://schema.org","@graph":[
              {"@type":"WebSite","name":"Example News"},
              {"@type":"NewsArticle","headline":"City expands fare-free buses",
               "description":"Two more routes join the program.",
               "datePublished":"2022-03-01T09:30:00-05:00",
               "image":[{"@type":"ImageObject","url":"https://cdn.example.com/bus.jpg"}],
               "publisher":{"@type":"Organization","name":"Example News"}}
            ]}
            </script>
            </head><body></body></html>
        """.trimIndent()
        val info = ArticleReader.parse(html, "https://news.example.com/a/1")
        assertEquals("City expands fare-free buses", info.title)
        assertEquals("Two more routes join the program.", info.description)
        assertEquals("Example News", info.siteName)
        assertEquals(LocalDate.of(2022, 3, 1), info.published)
        assertEquals("Mar 1, 2022", info.publishedLabel)
        assertEquals("https://cdn.example.com/bus.jpg", info.imageUrl)
    }

    @Test
    fun fallsBackToOpenGraphAndCleansTitle() {
        val html = """
            <html><head>
            <title>Fare-free buses | Boston.gov</title>
            <meta property="og:site_name" content="Boston.gov">
            <meta property="og:title" content="Fare-free buses | Boston.gov">
            <meta name="description" content="  Routes 23, 28 and 29
               are free to ride. ">
            <meta property="article:published_time" content="2024-02-27">
            <meta property="og:image" content="/sites/default/files/bus.png">
            </head></html>
        """.trimIndent()
        val info = ArticleReader.parse(html, "https://www.boston.gov/departments/transportation/fare-free-buses")
        assertEquals("Fare-free buses", info.title)
        assertEquals("Routes 23, 28 and 29 are free to ride.", info.description)
        assertEquals("Boston.gov", info.siteName)
        assertEquals(LocalDate.of(2024, 2, 27), info.published)
        assertEquals("https://www.boston.gov/sites/default/files/bus.png", info.imageUrl)
    }

    @Test
    fun plainPageUsesTitleAndHost() {
        val info = ArticleReader.parse("<html><head><title>Vision Zero</title></head></html>", "https://www.seattle.gov/x")
        assertEquals("Vision Zero", info.title)
        assertEquals("seattle.gov", info.siteName)
        assertNull(info.published)
        assertEquals("", info.imageUrl)
    }

    @Test
    fun ignoresInsecureImagesAndBrokenData() {
        val html = """
            <html><head>
            <script type="application/ld+json">{ not json </script>
            <meta property="og:title" content="A headline that is long enough">
            <meta property="og:image" content="http://insecure.example.com/a.jpg">
            <meta property="article:published_time" content="sometime">
            </head></html>
        """.trimIndent()
        val info = ArticleReader.parse(html, "https://example.org/story")
        assertEquals("A headline that is long enough", info.title)
        assertEquals("", info.imageUrl)
        assertNull(info.published)
    }

    @Test
    fun keepsTitlesWhoseEndingIsNotTheSiteName() {
        assertEquals(
            "Mayor signs budget - and vetoes two items in the council's version",
            ArticleReader.stripSiteSuffix("Mayor signs budget - and vetoes two items in the council's version", "Example"),
        )
        assertTrue(ArticleReader.stripSiteSuffix("Seine swimming opens — Paris", "paris.fr").startsWith("Seine swimming opens"))
    }

    @Test
    fun usesFirstParagraphWhenDescriptionOnlyNamesTheSite() {
        val html = """
            <html><head>
            <meta property="og:site_name" content="State of California">
            <meta property="og:title" content="Governor announces ${'$'}11 insulin pens">
            <meta property="og:description" content="State of California">
            </head><body>
            <nav><p>Skip to the main content of this website and find the services you need today.</p></nav>
            <article>
              <p>Share</p>
              <p>We use cookies to improve this site. Accept cookies to continue reading the full article here.</p>
              <p>The governor announced that state-label insulin pens will be sold for no more than ${'$'}55 for five, starting January 1.</p>
            </article>
            </body></html>
        """.trimIndent()
        val info = ArticleReader.parse(html, "https://www.gov.ca.gov/2025/10/16/insulin/")
        assertEquals(
            "The governor announced that state-label insulin pens will be sold for no more than ${'$'}55 for five, starting January 1.",
            info.description,
        )
    }

    @Test
    fun shortensAtSentenceOrWord() {
        val text = "First sentence is here. Second sentence keeps going for a while longer than the limit allows."
        assertEquals("First sentence is here.", ArticleReader.shorten(text, 40))
        assertEquals("abc def…", ArticleReader.shorten("abc def ghi", 9))
        assertEquals("short", ArticleReader.shorten("short", 40))
    }
}
