package com.kept.civic.data

import java.net.URI
import java.util.Locale

/**
 * Where an outlet sits, as Kept labels it. This describes the outlet, never one article,
 * and it never changes community ratings.
 */
enum class Perspective(val label: String, val countLabel: String) {
    LEFT("Left", "Left"),
    CENTER("Center", "Center"),
    RIGHT("Right", "Right"),
    OFFICIAL("Official record", "Official records"),
    INDEPENDENT("Independent", "Independent"),
    NOT_RATED("Not rated", "Not rated"),
    ;

    companion object {
        /** The five groups Kept Perspective counts; "not rated" is reported on its own. */
        val counted = listOf(LEFT, CENTER, RIGHT, OFFICIAL, INDEPENDENT)

        /** The left–right scale, which only comes from a published outside rating. */
        val scale = listOf(LEFT, CENTER, RIGHT)
    }
}

enum class SourceType(val label: String) {
    GOVERNMENT("Government or public agency"),
    WIRE("Wire service"),
    NATIONAL_NEWS("National news"),
    LOCAL_NEWS("Local news"),
    PUBLIC_MEDIA("Public radio or TV"),
    NONPROFIT_NEWS("Nonprofit newsroom"),
    BUSINESS_NEWS("Business or legal news"),
    RESEARCH("Research or advocacy group"),
    UNKNOWN("Not in Kept's outlet list yet"),
}

data class OutletIdentity(
    val domain: String,
    val name: String,
    val perspective: Perspective,
    val type: SourceType,
    /** Plain-language reason for the perspective label, shown on every source. */
    val basis: String,
)

/**
 * A fixed, documented list of outlets. How a label is chosen, in this order:
 *
 * 1. Official record: a government or public-agency web address (.gov, .mil, gov.xx, gouv.xx)
 *    or a public body listed below.
 * 2. Left, Center or Right: only when AllSides publishes a rating for the outlet's online news.
 *    "Lean Left" counts as Left and "Lean Right" as Right. Ratings were checked in December 2026
 *    and are listed outlet by outlet below. A rating for a network covers that network's own
 *    news site only, not stations it owns.
 * 3. Independent: a nonprofit or member-supported newsroom (public radio and TV, nonprofit
 *    news) that has no published rating in this list. This is based on who owns the outlet.
 * 4. Not rated: everything else. Kept doesn't guess.
 *
 * Community votes never change these labels, and these labels never change community ratings.
 */
object OutletDirectory {

    const val METHOD_SUMMARY =
        "Official records are government and public-agency sites. Left, Center and Right come only " +
            "from AllSides' published ratings of an outlet's online news (Lean Left counts as Left, " +
            "Lean Right as Right; checked Dec 2026). Independent means a nonprofit or member-supported " +
            "newsroom with no published rating here. Anything else is Not rated. Community votes never " +
            "change these labels."

    const val NOT_A_SCORE =
        "Perspective describes the outlet, not this article, and it never affects ratings. " +
            "Outlets on the left, center and right can all publish accurate reporting."

    private const val ALLSIDES = "AllSides rates its online news"

    private fun rated(domain: String, name: String, rating: String, perspective: Perspective, type: SourceType) =
        OutletIdentity(domain, name, perspective, type, "$ALLSIDES $rating (checked Dec 2026).")

    private fun official(domain: String, name: String) =
        OutletIdentity(domain, name, Perspective.OFFICIAL, SourceType.GOVERNMENT, "Government or public-agency website.")

    private fun independent(domain: String, name: String, type: SourceType, owner: String) =
        OutletIdentity(
            domain, name, Perspective.INDEPENDENT, type,
            "$owner. No published left–right rating in Kept's list, so it isn't placed on that scale.",
        )

    private fun unrated(domain: String, name: String, type: SourceType) =
        OutletIdentity(
            domain, name, Perspective.NOT_RATED, type,
            "No published left–right rating in Kept's list, so Kept doesn't label it.",
        )

    val outlets: List<OutletIdentity> = listOf(
        // Left (AllSides Left or Lean Left)
        rated("apnews.com", "Associated Press", "Lean Left", Perspective.LEFT, SourceType.WIRE),
        rated("nytimes.com", "The New York Times", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("washingtonpost.com", "The Washington Post", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("cnn.com", "CNN", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("politico.com", "Politico", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("cbsnews.com", "CBS News", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("abcnews.go.com", "ABC News", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("nbcnews.com", "NBC News", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("npr.org", "NPR", "Lean Left", Perspective.LEFT, SourceType.PUBLIC_MEDIA),
        rated("pbs.org", "PBS NewsHour", "Lean Left", Perspective.LEFT, SourceType.PUBLIC_MEDIA),
        rated("axios.com", "Axios", "Lean Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),
        rated("suntimes.com", "Chicago Sun-Times", "Lean Left", Perspective.LEFT, SourceType.LOCAL_NEWS),
        rated("bostonglobe.com", "The Boston Globe", "Left", Perspective.LEFT, SourceType.LOCAL_NEWS),
        rated("theguardian.com", "The Guardian", "Left", Perspective.LEFT, SourceType.NATIONAL_NEWS),

        // Center
        rated("reuters.com", "Reuters", "Center", Perspective.CENTER, SourceType.WIRE),
        rated("wsj.com", "The Wall Street Journal", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("bbc.com", "BBC News", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("bbc.co.uk", "BBC News", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("bloomberg.com", "Bloomberg", "Center", Perspective.CENTER, SourceType.BUSINESS_NEWS),
        rated("thehill.com", "The Hill", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("newsweek.com", "Newsweek", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("forbes.com", "Forbes", "Center", Perspective.CENTER, SourceType.BUSINESS_NEWS),
        rated("csmonitor.com", "The Christian Science Monitor", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),
        rated("newsnationnow.com", "NewsNation", "Center", Perspective.CENTER, SourceType.NATIONAL_NEWS),

        // Right (AllSides Right or Lean Right)
        rated("foxnews.com", "Fox News", "Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("nypost.com", "New York Post", "Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("dailywire.com", "The Daily Wire", "Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("breitbart.com", "Breitbart News", "Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("dailycaller.com", "The Daily Caller", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("washingtonexaminer.com", "Washington Examiner", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("washingtontimes.com", "The Washington Times", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("newsmax.com", "Newsmax", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("nationalreview.com", "National Review", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),
        rated("theamericanconservative.com", "The American Conservative", "Lean Right", Perspective.RIGHT, SourceType.NATIONAL_NEWS),

        // Official records
        official("epa.gov", "U.S. Environmental Protection Agency"),
        official("federalregister.gov", "Federal Register"),
        official("boston.gov", "City of Boston"),
        official("austintexas.gov", "City of Austin"),
        official("seattle.gov", "City of Seattle"),
        official("chicago.gov", "City of Chicago"),
        official("calrx.ca.gov", "CalRx, State of California"),
        official("gov.ca.gov", "Office of the Governor of California"),
        official("governor.ny.gov", "Office of the Governor of New York"),
        official("paris.fr", "City of Paris"),
        official("mta.info", "Metropolitan Transportation Authority"),
        official("mbta.com", "MBTA"),

        // Independent (nonprofit or member-supported newsrooms)
        independent("wbur.org", "WBUR", SourceType.PUBLIC_MEDIA, "Nonprofit public radio station in Boston"),
        independent("wgbh.org", "GBH News", SourceType.PUBLIC_MEDIA, "Nonprofit public media station in Boston"),
        independent("kuow.org", "KUOW", SourceType.PUBLIC_MEDIA, "Nonprofit public radio station in Seattle"),
        independent("wbez.org", "WBEZ", SourceType.PUBLIC_MEDIA, "Nonprofit public radio station in Chicago"),
        independent("wttw.com", "WTTW News", SourceType.PUBLIC_MEDIA, "Nonprofit public TV station in Chicago"),
        independent("wamc.org", "WAMC", SourceType.PUBLIC_MEDIA, "Nonprofit public radio station in Albany, NY"),
        independent("kffhealthnews.org", "KFF Health News", SourceType.NONPROFIT_NEWS, "Nonprofit health newsroom"),

        // Known outlets without a published rating here
        unrated("boston.com", "Boston.com", SourceType.LOCAL_NEWS),
        unrated("abc7ny.com", "ABC7 New York", SourceType.LOCAL_NEWS),
        unrated("communityimpact.com", "Community Impact", SourceType.LOCAL_NEWS),
        unrated("thetriibe.com", "The TRiiBE", SourceType.LOCAL_NEWS),
        unrated("fortune.com", "Fortune", SourceType.BUSINESS_NEWS),
        unrated("bloomberglaw.com", "Bloomberg Law", SourceType.BUSINESS_NEWS),
        unrated("policyinnovation.org", "Environmental Policy Innovation Center", SourceType.RESEARCH),
    )

    private val byDomain: Map<String, OutletIdentity> = outlets.associateBy { it.domain }

    private val officialSuffix = Regex("(^|\\.)(gov|mil)$|(^|\\.)(gov|gouv|gob|govt)\\.[a-z]{2}$|(^|\\.)europa\\.eu$")

    /** The outlet behind a link or a bare domain. Never fails: unknown sites are "not rated". */
    fun identify(urlOrDomain: String): OutletIdentity {
        val host = hostOf(urlOrDomain)
        if (host.isEmpty()) return unrated("", "Unknown site", SourceType.UNKNOWN)
        // Longest listed domain that the host is, or is a subdomain of.
        var candidate = host
        while (true) {
            byDomain[candidate]?.let { return it }
            val dot = candidate.indexOf('.')
            if (dot < 0 || candidate.indexOf('.', dot + 1) < 0) break
            candidate = candidate.substring(dot + 1)
        }
        if (officialSuffix.containsMatchIn(host)) return official(host, host)
        return OutletIdentity(
            host, host, Perspective.NOT_RATED, SourceType.UNKNOWN,
            "This outlet isn't in Kept's list yet, so Kept doesn't label it.",
        )
    }

    internal fun hostOf(urlOrDomain: String): String {
        val raw = urlOrDomain.trim()
        if (raw.isEmpty()) return ""
        val host = if (raw.contains("://")) {
            runCatching { URI(raw).host }.getOrNull().orEmpty()
        } else {
            raw.substringBefore('/')
        }
        return host.lowercase(Locale.US).removePrefix("www.").trimEnd('.')
    }
}
