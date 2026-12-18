package com.kept.civic.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URI
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What a web page says about itself: the details Kept can fill in from a pasted link. */
data class ArticleInfo(
    val url: String,
    val title: String,
    val description: String,
    val siteName: String,
    val published: LocalDate?,
    val imageUrl: String,
) {
    /** "Mar 1, 2022", the way dates are written in stories. */
    val publishedLabel: String
        get() = published?.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)).orEmpty()

    val isEmpty: Boolean get() = title.isBlank() && description.isBlank()
}

/**
 * Reads a news article or official page and pulls out its headline, summary, publish date, site name and
 * main photo. It uses only what the page publishes about itself (structured data, Open Graph and standard
 * meta tags), so it works on most news sites and government pages without any outside service.
 */
object ArticleReader {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0 Mobile Safari/537.36 Kept/1.0"
    private const val MAX_BYTES = 3 * 1024 * 1024
    private const val TIMEOUT_MS = 12_000

    private val ARTICLE_TYPES = setOf(
        "newsarticle", "article", "reportagenewsarticle", "analysisnewsarticle", "blogposting",
        "report", "pressrelease", "webpage", "governmentservice", "videoobject", "event",
    )

    suspend fun read(url: String): Result<ArticleInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val response = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en-US,en;q=0.8")
                .timeout(TIMEOUT_MS)
                .maxBodySize(MAX_BYTES)
                .followRedirects(true)
                .execute()
            val type = response.contentType().orEmpty()
            require(type.isEmpty() || type.contains("html")) { "That link isn't a web page." }
            val info = parse(response.parse(), response.url().toString())
            require(!info.isEmpty) { "That page doesn't say what it's about." }
            info
        }
    }

    /** Pulls the details out of a downloaded page. [url] is where the page ended up after redirects. */
    fun parse(html: String, url: String): ArticleInfo = parse(Jsoup.parse(html, url), url)

    private fun parse(doc: Document, url: String): ArticleInfo {
        val ld = linkedData(doc)
        fun meta(vararg keys: String): String {
            for (key in keys) {
                val v = doc.selectFirst("meta[property=$key], meta[name=$key], meta[itemprop=$key]")?.attr("content")
                if (!v.isNullOrBlank()) return clean(v)
            }
            return ""
        }

        val siteName = firstNonBlank(
            meta("og:site_name", "application-name"),
            ld?.optJSONObject("publisher")?.optString("name").orEmpty().let(::clean),
            hostOf(url),
        )
        val rawTitle = firstNonBlank(
            ld?.optString("headline").orEmpty().let(::clean),
            meta("og:title", "twitter:title"),
            ld?.optString("name").orEmpty().let(::clean),
            clean(doc.title()),
            clean(doc.selectFirst("h1")?.text().orEmpty()),
        )
        val title = stripSiteSuffix(rawTitle, siteName)
        val metaDescription = firstNonBlank(
            meta("og:description", "twitter:description", "description"),
            ld?.optString("description").orEmpty().let(::clean),
        )
        // Some pages only describe the site ("State of California") or repeat the headline.
        // Then the article's first real paragraph says more.
        val description = if (isUsefulSummary(metaDescription, title, siteName)) {
            metaDescription
        } else {
            firstNonBlank(leadParagraph(doc), metaDescription)
        }
        val published = parseDate(
            firstNonBlank(
                ld?.optString("datePublished").orEmpty(),
                meta("article:published_time", "og:published_time", "datePublished", "date", "dc.date", "DC.date.issued", "publish-date", "parsely-pub-date", "sailthru.date"),
                doc.selectFirst("time[datetime]")?.attr("datetime").orEmpty(),
                ld?.optString("dateModified").orEmpty(),
                meta("article:modified_time", "og:updated_time", "dateModified"),
            ),
        )
        val image = firstNonBlank(
            meta("og:image:secure_url", "og:image", "twitter:image", "twitter:image:src"),
            ldImage(ld),
        ).let { absolute(it, url) }.takeIf { it.startsWith("https://") }.orEmpty()

        return ArticleInfo(
            url = url,
            title = title.take(160),
            description = shorten(description, 600),
            siteName = siteName.take(80),
            published = published,
            imageUrl = image,
        )
    }

    private fun isUsefulSummary(text: String, title: String, siteName: String): Boolean =
        text.length >= 60 && !text.equals(title, ignoreCase = true) && !text.equals(siteName, ignoreCase = true)

    private val skipAncestors = setOf("nav", "header", "footer", "aside", "form", "figcaption", "figure", "button")
    private val skipWords = Regex("(?i)cookie|subscribe|newsletter|javascript|sign up|log in|all rights reserved|advertis")

    /** The first paragraph of the article body that reads like a sentence, if any. */
    internal fun leadParagraph(doc: Document): String {
        val container = doc.selectFirst("article") ?: doc.selectFirst("main") ?: doc.body() ?: return ""
        for (p in container.select("p")) {
            if (p.parents().any { it.tagName() in skipAncestors }) continue
            val text = clean(p.text())
            if (text.length < 80 || !text.contains(' ') || skipWords.containsMatchIn(text)) continue
            return text
        }
        return ""
    }

    /** Cuts [text] to [max] characters, at the end of a sentence when there is one, else at a word. */
    internal fun shorten(text: String, max: Int): String {
        if (text.length <= max) return text
        val cut = text.take(max)
        val sentenceEnd = cut.lastIndexOf(". ")
        if (sentenceEnd >= max / 2) return cut.take(sentenceEnd + 1)
        val space = cut.lastIndexOf(' ')
        return (if (space > 0) cut.take(space) else cut).trimEnd(',', ';', ':') + "…"
    }

    /** The page's main JSON-LD item (an article, report or page), if it has one. */
    private fun linkedData(doc: Document): JSONObject? {
        val nodes = mutableListOf<JSONObject>()
        fun collect(any: Any?) {
            when (any) {
                is JSONArray -> for (i in 0 until any.length()) collect(any.opt(i))
                is JSONObject -> {
                    nodes += any
                    collect(any.opt("@graph"))
                }
            }
        }
        doc.select("script[type=application/ld+json]").forEach { script ->
            runCatching {
                val text = script.data().trim()
                collect(if (text.startsWith("[")) JSONArray(text) else JSONObject(text))
            }
        }
        fun typesOf(o: JSONObject): List<String> = when (val t = o.opt("@type")) {
            is JSONArray -> (0 until t.length()).map { t.optString(it).lowercase(Locale.US) }
            is String -> listOf(t.lowercase(Locale.US))
            else -> emptyList()
        }
        return nodes.firstOrNull { node -> typesOf(node).any { it in ARTICLE_TYPES && it != "webpage" } }
            ?: nodes.firstOrNull { node -> "webpage" in typesOf(node) }
    }

    private fun ldImage(ld: JSONObject?): String {
        val image = ld?.opt("image") ?: return ""
        return when (image) {
            is String -> image
            is JSONObject -> image.optString("url")
            is JSONArray -> when (val first = image.opt(0)) {
                is String -> first
                is JSONObject -> first.optString("url")
                else -> ""
            }
            else -> ""
        }
    }

    private val DATE_PREFIX = Regex("""^\s*(\d{4})-(\d{2})-(\d{2})""")

    private fun parseDate(raw: String): LocalDate? {
        val m = DATE_PREFIX.find(raw) ?: return null
        val (y, mo, d) = m.destructured
        return runCatching { LocalDate.of(y.toInt(), mo.toInt(), d.toInt()) }.getOrNull()
            ?.takeIf { it.year in 1990..(LocalDate.now().year + 1) }
    }

    /** "Fare-free buses | Boston.gov" -> "Fare-free buses". */
    internal fun stripSiteSuffix(title: String, siteName: String): String {
        val separators = listOf(" | ", " - ", " — ", " – ", " :: ")
        for (sep in separators) {
            val idx = title.lastIndexOf(sep)
            if (idx <= 0) continue
            val head = title.substring(0, idx).trim()
            val tail = title.substring(idx + sep.length).trim()
            val tailIsSite = tail.equals(siteName, ignoreCase = true) ||
                siteName.contains(tail, ignoreCase = true) ||
                tail.contains(siteName.removePrefix("www."), ignoreCase = true)
            if (head.length >= 10 && (tailIsSite || tail.length <= 24)) return head
        }
        return title
    }

    private fun clean(s: String): String = s.replace(Regex("\\s+"), " ").trim()

    private fun firstNonBlank(vararg values: String): String = values.firstOrNull { it.isNotBlank() }.orEmpty()

    private fun hostOf(url: String): String =
        runCatching { URI(url).host.orEmpty().removePrefix("www.") }.getOrDefault("")

    private fun absolute(src: String, base: String): String {
        if (src.isBlank()) return ""
        return runCatching { URI(base).resolve(src.trim()).toString() }.getOrDefault(src)
    }
}
