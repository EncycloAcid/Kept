package com.kept.civic.data

import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GeoRegionNode
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.OfficialRole
import java.util.Locale

/**
 * Interactive 5-tier civic geography directory (Country -> State -> County -> City -> Political District)
 * mapping jurisdictions to promises, politicians, government projects, and stories in Kept.
 */
object GeoDirectory {

    val regions: List<GeoRegionNode> = listOf(
        GeoRegionNode(
            id = "us-federal",
            country = "United States",
            state = "Federal (Nationwide)",
            county = "Nationwide Jurisdiction",
            city = "Washington, D.C.",
            districts = listOf(
                "All U.S. Congressional Districts (435)",
                "U.S. Senate (100 Seats)",
                "DC At-Large Delegate District",
            ),
            matchKeywords = listOf("united states", "u.s.", "federal", "nationwide", "washington, d.c."),
            lat = 38.8977,
            lng = -77.0365,
            shortLabel = "U.S. Federal",
            governmentSummary = "Federal Executive Branch, U.S. Congress, and Cabinet agencies overseeing nationwide policy & grants.",
        ),
        GeoRegionNode(
            id = "us-ma-boston",
            country = "United States",
            state = "Massachusetts",
            county = "Suffolk County",
            city = "Boston",
            districts = listOf(
                "MA-07 (Congressional · Boston/Roxbury/Dorchester)",
                "MA-08 (Congressional · South Boston/Dorchester)",
                "Boston City Council District 4 (Dorchester & Mattapan)",
                "Boston City Council District 7 (Roxbury)",
                "Boston City Council At-Large",
            ),
            matchKeywords = listOf("boston", "massachusetts", "suffolk", "mbta", "roxbury", "dorchester", "mattapan"),
            lat = 42.3601,
            lng = -71.0589,
            shortLabel = "Boston",
            governmentSummary = "Mayor-Council municipal government coordinating with Suffolk County, Massachusetts, and MBTA.",
        ),
        GeoRegionNode(
            id = "us-ny-nyc",
            country = "United States",
            state = "New York",
            county = "New York County (Manhattan)",
            city = "New York City",
            districts = listOf(
                "NY-10 (Lower Manhattan & Brooklyn)",
                "NY-12 (Midtown & Upper Manhattan)",
                "NYC Council District 1 (Lower Manhattan)",
                "NYC Council District 3 (Midtown & West Side)",
                "NY State Senate District 27",
            ),
            matchKeywords = listOf("new york", "nyc", "manhattan", "mta", "hochul"),
            lat = 40.7128,
            lng = -74.006,
            shortLabel = "NYC",
            governmentSummary = "New York State executive & legislature, NYC Mayor/Council, and MTA regional transit governance.",
        ),
        GeoRegionNode(
            id = "us-tx-austin",
            country = "United States",
            state = "Texas",
            county = "Travis County",
            city = "Austin",
            districts = listOf(
                "TX-35 (Central & East Austin)",
                "TX-37 (Austin Core)",
                "Austin City Council District 1 (East Austin)",
                "Austin City Council District 9 (Central Austin)",
                "Travis County Commissioners Precinct 1",
            ),
            matchKeywords = listOf("austin", "texas", "travis"),
            lat = 30.2672,
            lng = -97.7431,
            shortLabel = "Austin",
            governmentSummary = "Council-Manager municipal charter with 10 geographic council districts, Travis County, and Texas state oversight.",
        ),
        GeoRegionNode(
            id = "us-il-chicago",
            country = "United States",
            state = "Illinois",
            county = "Cook County",
            city = "Chicago",
            districts = listOf(
                "IL-04 (Congressional)",
                "IL-07 (Downtown & West Side)",
                "Cook County Board District 1",
                "Chicago Ward 27",
                "Chicago Ward 42 (Downtown)",
            ),
            matchKeywords = listOf("chicago", "illinois", "cook county"),
            lat = 41.8781,
            lng = -87.6298,
            shortLabel = "Chicago",
            governmentSummary = "Mayor and 50-ward Chicago City Council operating alongside Cook County Board and State of Illinois.",
        ),
        GeoRegionNode(
            id = "us-wa-seattle",
            country = "United States",
            state = "Washington",
            county = "King County",
            city = "Seattle",
            districts = listOf(
                "WA-07 (Seattle Congressional)",
                "Seattle City Council District 2 (South Seattle)",
                "Seattle City Council District 3 (Central)",
                "Seattle City Council District 7 (Downtown)",
                "King County Council District 4",
            ),
            matchKeywords = listOf("seattle", "washington", "king county", "sdot"),
            lat = 47.6062,
            lng = -122.3321,
            shortLabel = "Seattle",
            governmentSummary = "Mayor and 9-member Seattle City Council collaborating with King County and Washington State agencies.",
        ),
        GeoRegionNode(
            id = "us-ca-sacramento",
            country = "United States",
            state = "California",
            county = "Sacramento County",
            city = "Sacramento",
            districts = listOf(
                "CA-07 (Sacramento Congressional)",
                "CA State Senate District 8",
                "CA State Assembly District 6",
                "Sacramento City Council District 4",
            ),
            matchKeywords = listOf("california", "sacramento", "calrx"),
            lat = 38.5816,
            lng = -121.4944,
            shortLabel = "California",
            governmentSummary = "California Governor, State Legislature (40 Senate / 80 Assembly districts), and state health/infrastructure agencies.",
        ),
        GeoRegionNode(
            id = "us-oh-cleveland",
            country = "United States",
            state = "Ohio",
            county = "Cuyahoga County",
            city = "Cleveland",
            districts = listOf(
                "OH-11 (Cleveland Congressional)",
                "Cleveland City Council Ward 3 (Downtown)",
                "Cuyahoga County Council District 7",
            ),
            matchKeywords = listOf("cleveland", "ohio", "cuyahoga"),
            lat = 41.4993,
            lng = -81.6944,
            shortLabel = "Cleveland",
            governmentSummary = "Mayor-Council city government working with Cuyahoga County Council and the Ohio General Assembly.",
        ),
        GeoRegionNode(
            id = "fr-idf-paris",
            country = "France",
            state = "Île-de-France",
            county = "Paris Department (75)",
            city = "Paris",
            districts = listOf(
                "Paris Centre (1st–4th Arrondissements)",
                "5th Arrondissement (Latin Quarter)",
                "12th Arrondissement (Bercy & Austerlitz)",
                "15th Arrondissement (Grenelle)",
            ),
            matchKeywords = listOf("paris", "france", "seine", "île-de-france", "ile-de-france"),
            lat = 48.8566,
            lng = 2.3522,
            shortLabel = "Paris",
            governmentSummary = "Council of Paris (commune and department 75), Mayor of Paris, and Île-de-France Regional Council.",
        ),
    )

    fun countries(): List<String> = regions.map { it.country }.distinct()

    fun statesFor(country: String?): List<String> {
        if (country == null) return emptyList()
        return regions.filter { it.country == country }.map { it.state }.distinct()
    }

    fun countiesFor(country: String?, state: String?): List<String> {
        if (country == null || state == null) return emptyList()
        return regions.filter { it.country == country && it.state == state }.map { it.county }.distinct()
    }

    fun citiesFor(country: String?, state: String?, county: String?): List<String> {
        if (country == null || state == null || county == null) return emptyList()
        return regions.filter {
            it.country == country && it.state == state && it.county == county
        }.map { it.city }.distinct()
    }

    fun districtsFor(selection: GeoSelection): List<String> {
        if (selection.city == null) return emptyList()
        return regions
            .filter { matchesRegion(it, selection) }
            .flatMap { it.districts }
            .distinct()
    }

    fun activeRegionsFor(selection: GeoSelection): List<GeoRegionNode> {
        if (selection.isEmpty) return regions
        return regions.filter { matchesRegion(it, selection) }
    }

    fun matchesRegion(node: GeoRegionNode, selection: GeoSelection): Boolean {
        if (selection.country != null && node.country != selection.country) return false
        if (selection.state != null && node.state != selection.state) return false
        if (selection.county != null && node.county != selection.county) return false
        if (selection.city != null && node.city != selection.city) return false
        if (selection.district != null && selection.district !in node.districts) return false
        return true
    }

    /**
     * Resolves whether a promise is connected to the current geographic selection.
     * Returns the governing scope badge ("Local", "State", "Federal") or null if unrelated.
     */
    fun jurisdictionMatchLevel(promise: CivicPromise, selection: GeoSelection): String? {
        if (selection.isEmpty) {
            return defaultScopeBadge(promise)
        }

        val loc = promise.location.lowercase(Locale.US)
        val combined = "${promise.location} ${promise.officialName} ${promise.title}".lowercase(Locale.US)
        val matchingNodes = activeRegionsFor(selection)

        // Direct match against any selected region's city, county, state, or keywords
        val directHit = matchingNodes.any { node ->
            node.matchKeywords.any { kw -> kw in loc || kw in combined } ||
                node.city.lowercase(Locale.US) in loc ||
                node.state.lowercase(Locale.US) in loc ||
                node.county.lowercase(Locale.US) in loc
        }
        if (directHit) {
            return defaultScopeBadge(promise)
        }

        // Layered government: Federal U.S. promises also govern every U.S. state, county, city, and district
        if (selection.country == "United States" && isFederalUsPromise(promise)) {
            return "Federal"
        }

        // Layered government: Statewide California/New York/etc. promises also govern cities in that state
        if (selection.state != null && selection.state != "Federal (Nationwide)") {
            val stateLower = selection.state.lowercase(Locale.US)
            if (stateLower in loc &&
                (promise.officialRole == OfficialRole.GOVERNOR || promise.officialRole == OfficialRole.LEGISLATURE || promise.officialRole == OfficialRole.AGENCY)
            ) {
                return "State"
            }
        }

        return null
    }

    /** Quick search helper that resolves a user's query string to the best-matching GeoRegionNode. */
    fun searchRegions(query: String): List<GeoRegionNode> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        return regions.filter { node ->
            node.country.lowercase(Locale.US).contains(q) ||
                node.state.lowercase(Locale.US).contains(q) ||
                node.county.lowercase(Locale.US).contains(q) ||
                node.city.lowercase(Locale.US).contains(q) ||
                node.shortLabel.lowercase(Locale.US).contains(q) ||
                node.districts.any { it.lowercase(Locale.US).contains(q) } ||
                node.matchKeywords.any { it.contains(q) }
        }
    }

    /**
     * The one place a promise belongs to on the map: the city it names, else Washington for nationwide
     * U.S. promises, else the state it names. Each promise gets one pin, so the numbers on the map add up.
     */
    fun homeRegionFor(promise: CivicPromise): GeoRegionNode? {
        val loc = promise.location.lowercase(Locale.US)
        regions.firstOrNull { loc.contains(it.city.lowercase(Locale.US)) }?.let { return it }
        if (isFederalUsPromise(promise)) return regions.firstOrNull { it.id == "us-federal" }
        regions.firstOrNull { it.state != "Federal (Nationwide)" && loc.contains(it.state.lowercase(Locale.US)) }?.let { return it }
        return regions.firstOrNull { node -> node.matchKeywords.any { it in loc } }
    }

    private fun isFederalUsPromise(promise: CivicPromise): Boolean {
        val loc = promise.location.lowercase(Locale.US)
        return loc == "united states" ||
            loc.contains("federal") ||
            loc.contains("nationwide") ||
            promise.officialRole == OfficialRole.PRESIDENT
    }

    private fun defaultScopeBadge(promise: CivicPromise): String = when (promise.officialRole) {
        OfficialRole.PRESIDENT -> "Federal"
        OfficialRole.GOVERNOR -> "State"
        OfficialRole.MAYOR, OfficialRole.CITY -> "Local"
        OfficialRole.LEGISLATURE -> if (isFederalUsPromise(promise)) "Federal" else "State"
        OfficialRole.AGENCY -> if (isFederalUsPromise(promise)) "Federal" else "Agency"
    }
}
