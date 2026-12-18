package com.kept.civic.data

import com.kept.civic.model.OfficeTerm
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import java.util.Locale

/**
 * Neutral, factual starting profiles and records for the officials and governing bodies in the
 * built-in stories. No scores or ratings. Each entry links to the page it comes from; offices
 * and facts were checked against those pages in December 2026.
 */
object SeedPoliticianCatalog {

    val bios: List<PoliticianBio> = listOf(
        PoliticianBio(
            actorName = "Mayor Michelle Wu",
            party = "Democratic",
            jurisdiction = "Boston, Massachusetts",
            currentOffice = "Mayor of Boston",
            biography = "Michelle Wu became Mayor of Boston in November 2021 after serving on the City Council since 2014, including two years as its president. She won a second term in November 2025, unopposed on the ballot.",
            positions = listOf(
                "Supports fare-free bus routes paid for by the city",
                "Supports cutting emissions from large buildings",
                "Supports zoning changes for more housing near transit",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Boston", "Nov 2021 – Present", isCurrent = true),
                OfficeTerm("President, Boston City Council", "Jan 2016 – Jan 2018", isCurrent = false),
                OfficeTerm("Boston City Councilor At-Large", "Jan 2014 – Nov 2021", isCurrent = false),
            ),
            sourceUrl = "https://www.boston.gov/departments/mayors-office/michelle-wu",
            sourceTitle = "Michelle Wu",
            sourceDomain = "boston.gov",
        ),
        PoliticianBio(
            actorName = "Governor Kathy Hochul",
            party = "Democratic",
            jurisdiction = "State of New York",
            currentOffice = "Governor of New York",
            biography = "Kathy Hochul became the 57th Governor of New York in August 2021, won a full term in 2022, and won a second full term in November 2026. She was previously Lieutenant Governor, a U.S. Representative and Erie County Clerk.",
            positions = listOf(
                "Restarted Manhattan congestion pricing at a \$9 toll to fund the MTA",
                "Supports more housing supply and transit investment",
            ),
            offices = listOf(
                OfficeTerm("Governor of New York", "Aug 2021 – Present", isCurrent = true),
                OfficeTerm("Lieutenant Governor of New York", "Jan 2015 – Aug 2021", isCurrent = false),
                OfficeTerm("U.S. Representative (NY-26)", "Jun 2011 – Jan 2013", isCurrent = false),
                OfficeTerm("Erie County Clerk", "Apr 2007 – May 2011", isCurrent = false),
            ),
            sourceUrl = "https://www.governor.ny.gov/about-governor-hochul",
            sourceTitle = "About Governor Hochul",
            sourceDomain = "governor.ny.gov",
        ),
        PoliticianBio(
            actorName = "Mayor Anne Hidalgo",
            party = "Socialist Party (PS)",
            jurisdiction = "Paris, France",
            currentOffice = "Former Mayor of Paris",
            biography = "Anne Hidalgo was Mayor of Paris from 2014 to 2026, after 13 years as First Deputy Mayor. She did not seek a third term. Fellow Socialist Emmanuel Grégoire succeeded her in March 2026.",
            positions = listOf(
                "Backed the plan to make the Seine safe for public swimming",
                "Expanded cycling lanes and cut car traffic in central Paris",
                "Supported more social housing",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Paris", "Apr 2014 – Mar 2026", isCurrent = false),
                OfficeTerm("First Deputy Mayor of Paris", "Mar 2001 – Apr 2014", isCurrent = false),
            ),
            sourceUrl = "https://www.pbs.org/newshour/world/emmanuel-gregoire-becomes-new-mayor-of-paris-succeeding-fellow-socialist-anne-hidalgo",
            sourceTitle = "Emmanuel Grégoire becomes new mayor of Paris, succeeding fellow Socialist Anne Hidalgo",
            sourceDomain = "pbs.org",
        ),
        PoliticianBio(
            actorName = "Mayor Brandon Johnson",
            party = "Democratic",
            jurisdiction = "Chicago, Illinois",
            currentOffice = "Mayor of Chicago",
            biography = "Brandon Johnson became the 57th Mayor of Chicago in May 2023. He was a Cook County Commissioner for the 1st District, and before that a public school teacher and union organizer.",
            positions = listOf(
                "Supports reopening city mental health clinics and non-police crisis teams",
                "Supports new city revenue for housing and youth jobs",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Chicago", "May 2023 – Present", isCurrent = true),
                OfficeTerm("Cook County Commissioner (1st District)", "Dec 2018 – May 2023", isCurrent = false),
            ),
            sourceUrl = "https://www.chicago.gov/city/en/depts/mayor.html",
            sourceTitle = "Office of the Mayor",
            sourceDomain = "chicago.gov",
        ),
        PoliticianBio(
            actorName = "White House & EPA",
            party = "Federal Executive",
            jurisdiction = "United States (Federal)",
            currentOffice = "Executive Branch & Environmental Protection Agency",
            biography = "The U.S. Environmental Protection Agency sets national drinking water standards under the Safe Drinking Water Act and passes federal water infrastructure money to states.",
            positions = listOf(
                "Requires water systems to replace lead service lines within 10 years",
                "Defending that deadline in federal court against a utility industry lawsuit",
            ),
            offices = listOf(
                OfficeTerm("U.S. Environmental Protection Agency", "Established Dec 1970 – Present", isCurrent = true),
            ),
            sourceUrl = "https://www.epa.gov/aboutepa",
            sourceTitle = "About EPA",
            sourceDomain = "epa.gov",
        ),
        PoliticianBio(
            actorName = "City of Austin",
            party = "Nonpartisan Municipal",
            jurisdiction = "Austin, Texas",
            currentOffice = "Municipal Government (Council–Manager)",
            biography = "Austin has a council–manager government with ten district council members and a mayor elected citywide. The Austin Housing department carries out housing policy, funded in part by voter-approved bonds.",
            positions = listOf(
                "Adopted the 10-year Strategic Housing Blueprint: 60,000 income-restricted homes",
                "Voters approved \$600 million in housing bonds in 2018 and 2022",
            ),
            offices = listOf(
                OfficeTerm("Austin City Council & City Manager", "Charter Government", isCurrent = true),
            ),
            sourceUrl = "https://www.austintexas.gov/housing/projects/austin-strategic-housing-blueprint",
            sourceTitle = "Austin Strategic Housing Blueprint",
            sourceDomain = "austintexas.gov",
        ),
        PoliticianBio(
            actorName = "City of Seattle",
            party = "Nonpartisan Municipal",
            jurisdiction = "Seattle, Washington",
            currentOffice = "Municipal Government",
            biography = "Seattle's mayor, currently Katie Wilson, the nine-member City Council and the Seattle Department of Transportation run the city's street safety work and Vision Zero reporting.",
            positions = listOf(
                "Adopted Vision Zero in 2015: no traffic deaths or serious injuries by 2030",
                "Lowered default speed limits; most arterials are now 25 mph",
            ),
            offices = listOf(
                OfficeTerm("City of Seattle & SDOT", "Municipal Government", isCurrent = true),
            ),
            sourceUrl = "https://www.seattle.gov/transportation/projects-and-programs/safety-first/vision-zero",
            sourceTitle = "Vision Zero",
            sourceDomain = "seattle.gov",
        ),
        PoliticianBio(
            actorName = "State of California",
            party = "State Government",
            jurisdiction = "California",
            currentOffice = "California Legislature & Governor's Office",
            biography = "California created CalRx under the California Affordable Drug Manufacturing Act of 2020 (SB 852) to make and sell low-cost generic drugs under a state label.",
            positions = listOf(
                "Passed SB 852 (2020) to create state-label generic drugs",
                "Launched CalRx insulin pens at \$55 for five in January 2026",
            ),
            offices = listOf(
                OfficeTerm("CalRx (Dept. of Health Care Access and Information)", "2020 – Present", isCurrent = true),
            ),
            sourceUrl = "https://calrx.ca.gov/",
            sourceTitle = "CalRx: Making prescription drugs more affordable for Californians",
            sourceDomain = "calrx.ca.gov",
        ),
    )

    val records: List<PoliticianRecord> = listOf(
        // Mayor Michelle Wu
        rec(
            id = "seed-pol-wu-1",
            promiseId = BOS,
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Proposed \$8 million to make three bus routes free",
            metaLabel = "Appropriation order · Approved Dec 2021",
            summary = "Asked the City Council to use federal relief money to pay the MBTA back for lost fares on Routes 23, 28 and 29. Council approved it 12–1.",
            sourceUrl = "https://www.boston.gov/departments/transportation/free-route-23-28-and-29-bus-program",
            sourceTitle = "Free Route 23, 28, and 29 Bus Program",
            sourceDomain = "boston.gov",
        ),
        rec(
            id = "seed-pol-wu-2",
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.OFFICE_HISTORY,
            title = "Re-elected to a second term",
            metaLabel = "Boston election · Nov 2025",
            summary = "Won with more than 90% of the vote after her main challenger, Josh Kraft, left the race.",
            sourceUrl = "https://www.wbur.org/news/2025/11/04/michelle-wu-boston-2025-mayoral-race",
            sourceTitle = "An unopposed Boston Mayor Wu celebrates re-election victory",
            sourceDomain = "wbur.org",
        ),
        rec(
            id = "seed-pol-wu-3",
            promiseId = BOS,
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.PUBLIC_STATEMENT,
            title = "\"Fare free bus routes have been proven to make public transportation more convenient, accessible, and affordable\"",
            metaLabel = "Statement · Feb 2024",
            summary = "Announcing a two-year extension paid with about \$8.4 million in federal relief money.",
            sourceUrl = "https://www.wgbh.org/news/local/2024-02-06/three-bus-routes-to-stay-fare-free-in-boston-until-2026",
            sourceTitle = "Three bus routes to stay fare-free in Boston until 2026",
            sourceDomain = "wgbh.org",
        ),

        // Governor Kathy Hochul
        rec(
            id = "seed-pol-hochul-1",
            promiseId = NYC,
            actorName = "Governor Kathy Hochul",
            type = PoliticianRecordType.PUBLIC_STATEMENT,
            title = "\"\$15 was too much\": congestion toll restarted at \$9",
            metaLabel = "Announcement · Nov 2024",
            summary = "Said the lower toll still secures \$15 billion for the MTA while drivers pay \$6 less.",
            sourceUrl = "https://www.cbsnews.com/newyork/news/nyc-congestion-pricing-governor-hochul/",
            sourceTitle = "NYC congestion pricing will start in January at \$9, Gov. Kathy Hochul says",
            sourceDomain = "cbsnews.com",
        ),
        rec(
            id = "seed-pol-hochul-2",
            actorName = "Governor Kathy Hochul",
            type = PoliticianRecordType.OFFICE_HISTORY,
            title = "Re-elected governor",
            metaLabel = "New York election · Nov 2026",
            summary = "Won a second full term, defeating Republican Bruce Blakeman.",
            sourceUrl = "https://www.wamc.org/news/2026-11-03/election-2026-new-york-kathy-hochul-wins-reelection-governor",
            sourceTitle = "New York Gov. Hochul wins reelection to second term",
            sourceDomain = "wamc.org",
        ),

        // Mayor Anne Hidalgo
        rec(
            id = "seed-pol-hidalgo-1",
            promiseId = PAR,
            actorName = "Mayor Anne Hidalgo",
            type = PoliticianRecordType.POSITION,
            title = "Seine swimming plan",
            metaLabel = "City of Paris · 2015–2025",
            summary = "The city, the French State and regional authorities put more than €1.4 billion into making the Seine swimmable. Three public sites opened in July 2025.",
            sourceUrl = "https://www.paris.fr/en/pages/bathing-in-the-seine-will-be-possible-in-2025-27102",
            sourceTitle = "Bathing in the Seine will be possible in 2025",
            sourceDomain = "paris.fr",
        ),
        rec(
            id = "seed-pol-hidalgo-2",
            actorName = "Mayor Anne Hidalgo",
            type = PoliticianRecordType.OFFICE_HISTORY,
            title = "Left office after two terms",
            metaLabel = "Paris election · Mar 2026",
            summary = "Did not run again. Emmanuel Grégoire, her former first deputy, won the March 2026 election.",
            sourceUrl = "https://www.pbs.org/newshour/world/emmanuel-gregoire-becomes-new-mayor-of-paris-succeeding-fellow-socialist-anne-hidalgo",
            sourceTitle = "Emmanuel Grégoire becomes new mayor of Paris, succeeding fellow Socialist Anne Hidalgo",
            sourceDomain = "pbs.org",
        ),

        // Mayor Brandon Johnson
        rec(
            id = "seed-pol-johnson-1",
            promiseId = CHI,
            actorName = "Mayor Brandon Johnson",
            type = PoliticianRecordType.PUBLIC_STATEMENT,
            title = "\"Our city went from 19 mental health centers to a mere five\"",
            metaLabel = "Roseland announcement · May 2024",
            summary = "Said the city had leaned on police and fire to answer mental health crises, and that \"that trend ends today.\"",
            sourceUrl = "https://www.wbez.org/health-wellness/2024/05/30/chicago-mayor-brandon-johnson-unveils-plans-to-reopen-mental-health-clinic-in-roseland",
            sourceTitle = "Chicago Mayor Brandon Johnson unveils plans to reopen mental health clinic in Roseland",
            sourceDomain = "wbez.org",
        ),
        rec(
            id = "seed-pol-johnson-2",
            promiseId = CHI,
            actorName = "Mayor Brandon Johnson",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "2027 budget: another clinic and \$5 million for CARE",
            metaLabel = "Budget proposal · Oct 2026",
            summary = "Proposes city money to reopen one more mental health clinic and make CARE crisis teams permanent.",
            sourceUrl = "https://chicago.suntimes.com/health/2026/10/20/mayor-johnson-budget-seeks-to-reopen-city-mental-health-clinic-next-year",
            sourceTitle = "Mayor Johnson budget seeks to reopen city mental health clinic next year",
            sourceDomain = "suntimes.com",
        ),

        // EPA
        rec(
            id = "seed-pol-epa-1",
            promiseId = EPA,
            actorName = "White House & EPA",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Lead and Copper Rule Improvements (final rule)",
            metaLabel = "Federal rule · Oct 2024",
            summary = "Requires water systems to find and replace lead pipes within 10 years and to test drinking water more rigorously.",
            sourceUrl = "https://www.epa.gov/ground-water-and-drinking-water/lead-and-copper-rule-improvements",
            sourceTitle = "Lead and Copper Rule Improvements",
            sourceDomain = "epa.gov",
        ),
        rec(
            id = "seed-pol-epa-2",
            promiseId = EPA,
            actorName = "White House & EPA",
            type = PoliticianRecordType.POSITION,
            title = "Defending the 10-year deadline in court",
            metaLabel = "Court brief · 2026",
            summary = "EPA argues 98–99% of water systems can meet the deadline, against a lawsuit from the American Water Works Association.",
            sourceUrl = "https://www.policyinnovation.org/insights/epa-is-right-to-defend-the-lead-and-copper-rule-improvements",
            sourceTitle = "EPA Is Right To Defend the Lead and Copper Rule Improvements",
            sourceDomain = "policyinnovation.org",
        ),

        // State of California
        rec(
            id = "seed-pol-ca-1",
            promiseId = CA,
            actorName = "State of California",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "California Affordable Drug Manufacturing Act (SB 852)",
            metaLabel = "State law · 2020",
            summary = "Lets the state develop, produce and distribute generic drugs under its own CalRx label and sell them at low cost.",
            sourceUrl = "https://calrx.ca.gov/",
            sourceTitle = "CalRx: Making prescription drugs more affordable for Californians",
            sourceDomain = "calrx.ca.gov",
        ),

        // Boston City Council
        rec(
            id = "seed-pol-bos-council-1",
            promiseId = BOS,
            actorName = "Boston City Council",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Approved \$8 million for fare-free buses",
            metaLabel = "Council vote 12–1 · Dec 2021",
            summary = "Approved federal relief money for two years of free fares on Routes 23, 28 and 29. Councilor Frank Baker voted no over the long-term cost.",
            sourceUrl = "https://www.wbur.org/news/2021/12/01/boston-fare-free-bus-lines-approved",
            sourceTitle = "Boston City Council green lights Wu's plan for 3 free bus routes",
            sourceDomain = "wbur.org",
        ),
        rec(
            id = "seed-pol-bos-council-2",
            promiseId = BOS,
            actorName = "Boston City Council",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Resolution backing continued fare-free funding",
            metaLabel = "Council resolution · Councilors Pepen & Culpepper",
            summary = "Supported keeping Routes 23, 28 and 29 free, noting federal relief money only covered the program through June 2026.",
            sourceUrl = "https://www.boston.gov/news/funding-mbta-fare-free-bus-program",
            sourceTitle = "Funding for MBTA Fare-Free Bus Program",
            sourceDomain = "boston.gov",
        ),
    )

    fun bioFor(actorName: String): PoliticianBio? {
        val key = actorName.trim().lowercase(Locale.US)
        return bios.firstOrNull { it.actorName.trim().lowercase(Locale.US) == key }
    }

    private const val BOS = "seed-boston-fare-free-bus"
    private const val NYC = "seed-nyc-congestion-pricing"
    private const val PAR = "seed-paris-seine-swimming"
    private const val CHI = "seed-chicago-mental-health-clinics"
    private const val EPA = "seed-us-lead-pipes"
    private const val CA = "seed-ca-insulin-cap"

    private fun rec(
        id: String,
        promiseId: String = "",
        actorName: String,
        type: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) = PoliticianRecord(
        id = id,
        actorName = actorName,
        actorKey = actorName.trim().lowercase(Locale.US),
        ownerId = "system_seed",
        authorName = "Kept Civic Desk",
        entryType = type,
        title = title,
        metaLabel = metaLabel,
        summary = summary,
        sourceUrl = sourceUrl,
        sourceTitle = sourceTitle,
        sourceDomain = sourceDomain,
        isPublic = true,
        createdAt = "2026-02-01T12:00:00.000Z",
        isSeedFallback = true,
        promiseId = promiseId,
    )
}
