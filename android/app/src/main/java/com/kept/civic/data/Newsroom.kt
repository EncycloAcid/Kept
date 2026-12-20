package com.kept.civic.data

import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.SourceKeys
import java.time.Duration
import java.time.Instant

/** Rules for writing, checking and showing Kept Newsroom reports and Community discussions. */
object Newsroom {
    const val PHILOSOPHY =
        "Anyone can question. Anyone can investigate. But publishing under the Kept name requires demonstrated responsibility."

    const val HEADLINE_MIN = 10
    const val HEADLINE_MAX = 160
    const val BODY_MIN = 150
    const val INVESTIGATION_BODY_MIN = 300
    const val BODY_MAX = 10_000
    const val CLAIM_MIN = 10
    const val CLAIM_MAX = 300
    const val CLAIM_BY_MAX = 100
    const val MAX_SOURCES = 10
    const val MAX_RELATED = 5
    const val MAX_TEAM = 4
    /** Earlier versions a report keeps; the rules hold it to this many revisions. */
    const val MAX_REVISIONS = 15
    const val MAX_CORRECTIONS = 30
    /** How long a developing story stays highlighted after it's published. */
    const val BREAKING_HOURS = 48L
    /** Distinct sources a discussion needs before it can become an investigation. */
    const val THREAD_SOURCES_FOR_INVESTIGATION = 3

    const val REVIEW_PROMISE =
        "A moderator checks every report for spam and basic policy, and reviews its sources, before anyone else can see it."

    const val OPINION_LABEL =
        "Opinion: the author's own view. It isn't Kept reporting, and it's always labeled so you can tell."

    const val PUBLIC_UPLOAD_NOTE =
        "Uploaded documents are public. Don't upload anything with personal information in it."

    data class Check(val label: String, val met: Boolean)

    /** A problem the automatic check found. Blocking ones must be fixed before review. */
    data class Issue(val text: String, val blocking: Boolean)

    /**
     * A source title as stored: one line, 3 to 140 characters. The rules check every title at
     * once, joined by line breaks, so a title can't have one of its own.
     */
    fun storedTitle(source: NewsSource): String {
        val flat = source.title.replace(Regex("\\s+"), " ").trim().take(140)
        return if (flat.length >= 3) flat else source.domain.ifBlank { source.url.take(140) }
    }

    /** Where a source is from, for display: uploaded PDFs say so instead of naming the storage host. */
    fun displayDomain(source: NewsSource): String =
        if (OutletDirectory.hostOf(source.url) == UPLOAD_HOST) "Uploaded document" else source.domain

    private const val UPLOAD_HOST = "firebasestorage.googleapis.com"

    fun bodyMin(kind: NewsKind): Int = if (kind == NewsKind.INVESTIGATION) INVESTIGATION_BODY_MIN else BODY_MIN

    /** What a report needs before it can go to review, as a checklist. */
    fun readiness(d: NewsDraft): List<Check> = buildList {
        val headline = d.headline.trim()
        add(Check("A headline ($HEADLINE_MIN–$HEADLINE_MAX characters)", headline.length in HEADLINE_MIN..HEADLINE_MAX))
        val min = bodyMin(d.kind)
        add(Check("The story, at least $min characters", d.body.trim().length in min..BODY_MAX))
        add(Check("At least one source", d.sources.isNotEmpty()))
        if (d.kind == NewsKind.FACT_CHECK) {
            add(Check("The claim you're checking", d.claim.trim().length in CLAIM_MIN..CLAIM_MAX))
            add(Check("Your finding", d.rating != null))
        }
        if (d.kind == NewsKind.UPDATE) {
            add(Check("The Kept story it updates", d.relatedPromiseIds.isNotEmpty() || d.relatedPostIds.isNotEmpty()))
        }
    }

    private val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val phone = Regex("(?<![\\d$])(\\+?1[\\s.-]?)?\\(?\\d{3}\\)?[\\s.-]\\d{3}[\\s.-]\\d{4}(?!\\d)")
    private val webLink = Regex("(https?://|www\\.)\\S+", RegexOption.IGNORE_CASE)
    private val repeatedPunctuation = Regex("[!?]{3,}")
    private val repeatedChar = Regex("(\\S)\\1{5,}")
    private val spamPhrases = listOf(
        "buy now", "click here", "limited time offer", "promo code", "free giveaway", "work from home",
        "earn money fast", "100% guaranteed", "act now",
    )

    /**
     * Kept's automatic check for spam and basic policy, run before review. A moderator still
     * reads every report; this only catches the obvious things early.
     */
    fun precheck(d: NewsDraft): List<Issue> = buildList {
        val headline = d.headline.trim()
        val text = listOf(headline, d.body, d.claim, d.claimBy).joinToString("\n")
        val letters = headline.filter { it.isLetter() }
        if (letters.length >= 12 && letters.count { it.isUpperCase() } >= letters.length * 0.7) {
            add(Issue("Write the headline in sentence case, not all capitals.", blocking = true))
        }
        if (email.containsMatchIn(text) || phone.containsMatchIn(text)) {
            add(Issue("Take out personal contact details, such as an email address or a phone number.", blocking = true))
        }
        if (webLink.findAll(d.body).count() > 3) {
            add(Issue("Put links in Sources instead of the story text.", blocking = true))
        }
        val lower = text.lowercase()
        if (spamPhrases.any { it in lower }) {
            add(Issue("This reads like an advertisement. Kept doesn't publish promotions.", blocking = true))
        }
        if (repeatedPunctuation.containsMatchIn(text) || repeatedChar.containsMatchIn(text)) {
            add(Issue("Drop repeated punctuation or characters.", blocking = false))
        }
        if (d.body.length > 1200 && "\n" !in d.body.trim()) {
            add(Issue("Break long text into paragraphs so it's easier to read.", blocking = false))
        }
        if (d.sources.size > 1 && d.sources.map { SourceKeys.key(it.url) }.distinct().size < d.sources.size) {
            add(Issue("The same source is attached twice.", blocking = false))
        }
    }

    fun canSubmit(d: NewsDraft): Boolean = readiness(d).all { it.met } && precheck(d).none { it.blocking }

    fun isBreakingNow(post: NewsPost, now: Instant = Instant.now()): Boolean {
        if (!post.breaking || !post.isPublished) return false
        val at = runCatching { Instant.parse(post.publishedAt) }.getOrNull() ?: return false
        return Duration.between(at, now).toHours() in 0 until BREAKING_HOURS
    }

    /** Published reports for the Newsroom: developing stories first, then newest first. */
    fun ordered(posts: List<NewsPost>, now: Instant = Instant.now()): List<NewsPost> =
        posts.filter { it.isPublished && it.removal == null }
            .sortedWith(
                compareByDescending<NewsPost> { isBreakingNow(it, now) }
                    .thenByDescending { it.publishedAt.ifBlank { it.createdAt } },
            )

    /** Paragraphs of a report, split on blank lines. */
    fun paragraphs(body: String): List<String> =
        body.trim().split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }

    fun excerpt(body: String, max: Int = 180): String {
        val flat = body.replace(Regex("\\s+"), " ").trim()
        if (flat.length <= max) return flat
        val cut = flat.take(max - 1)
        val space = cut.lastIndexOf(' ')
        return (if (space > max / 2) cut.substring(0, space) else cut).trimEnd(',', ';', ':', '.') + "…"
    }

    /** Every distinct source linked in a discussion: the opening post's, then each reply's. */
    fun threadSources(thread: CommunityThread, replies: List<CommunityReply>): List<NewsSource> {
        val raw = buildList {
            if (thread.sourceUrl.isNotBlank()) add(NewsSource(kindFor(thread.sourceUrl), thread.sourceUrl, thread.sourceTitle, thread.sourceDomain))
            replies.filter { it.removal == null && it.sourceUrl.isNotBlank() }
                .sortedBy { it.createdAt }
                .forEach { add(NewsSource(kindFor(it.sourceUrl), it.sourceUrl, it.sourceTitle, it.sourceDomain)) }
        }
        return raw.distinctBy { SourceKeys.key(it.url) }
    }

    fun canStartInvestigation(sources: List<NewsSource>): Boolean = sources.size >= THREAD_SOURCES_FOR_INVESTIGATION

    /** An investigation draft that starts from a discussion, with its sources already attached. */
    fun draftFromThread(thread: CommunityThread, replies: List<CommunityReply>): NewsDraft {
        val sources = threadSources(thread, replies).take(MAX_SOURCES)
        val people = (listOf(thread.authorName) + replies.filter { it.removal == null }.map { it.authorName }).distinct().size
        val intro = "This investigation started from a community discussion, “${thread.title.trim()}”, " +
            "where ${if (people == 1) "1 person" else "$people people"} gathered ${sources.size} sources."
        return NewsDraft(
            kind = NewsKind.INVESTIGATION,
            headline = thread.title.trim().take(HEADLINE_MAX),
            body = "$intro\n\n${thread.body.trim()}\n\n",
            sources = sources,
            relatedPromiseIds = listOfNotNull(thread.promiseId.takeIf { it.isNotBlank() }),
            fromThreadId = thread.id,
        )
    }

    private val videoHosts = listOf("youtube.com", "youtu.be", "vimeo.com", "c-span.org", "rumble.com")

    /** Video sites get the video label; uploaded files and PDFs get the document label. */
    fun kindFor(url: String): NewsSourceKind {
        val host = OutletDirectory.hostOf(url)
        return when {
            videoHosts.any { host == it || host.endsWith(".$it") } -> NewsSourceKind.VIDEO
            url.substringBefore('?').lowercase().endsWith(".pdf") || host == UPLOAD_HOST -> NewsSourceKind.DOCUMENT
            else -> NewsSourceKind.LINK
        }
    }
}
