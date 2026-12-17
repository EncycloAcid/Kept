package com.kept.civic.data

import com.kept.civic.model.OfficeTerm
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import java.util.Locale

/**
 * Neutral, factual, source-backed baseline profiles and legislative/voting records
 * for officials and governing bodies featured in Kept. No overall scores or ratings.
 */
object SeedPoliticianCatalog {

    val bios: List<PoliticianBio> = listOf(
        PoliticianBio(
            actorName = "Mayor Michelle Wu",
            party = "Democratic",
            jurisdiction = "Boston, Massachusetts",
            currentOffice = "Mayor of Boston",
            biography = "Michelle Wu is the 55th Mayor of Boston, taking office in November 2021 after serving four terms as an at-large member of the Boston City Council. Her municipal agenda has focused on public transit access, municipal climate resilience, and housing permitting reforms.",
            positions = listOf(
                "Supports fare-free public bus corridors funded through municipal–MBTA agreements",
                "Advocates municipal decarbonization standards for large commercial buildings",
                "Supports zoning modernization and transit-oriented housing production",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Boston", "Nov 2021 – Present", isCurrent = true),
                OfficeTerm("President, Boston City Council", "Jan 2016 – Jan 2018", isCurrent = false),
                OfficeTerm("Boston City Councilor At-Large", "Jan 2014 – Nov 2021", isCurrent = false),
            ),
            sourceUrl = "https://www.boston.gov/departments/mayors-office/michelle-wu",
            sourceTitle = "City of Boston — Mayor Michelle Wu Official Biography",
            sourceDomain = "boston.gov",
        ),
        PoliticianBio(
            actorName = "Governor Kathy Hochul",
            party = "Democratic",
            jurisdiction = "State of New York",
            currentOffice = "Governor of New York",
            biography = "Kathy Hochul became the 57th Governor of New York in August 2021 and won a full term in 2022. She previously served as Lieutenant Governor of New York, U.S. Representative for New York's 26th Congressional District, and Erie County Clerk.",
            positions = listOf(
                "Implemented revised $9 Manhattan congestion pricing to fund MTA capital projects",
                "Supports state semiconductor manufacturing incentives and infrastructure investment",
                "Focuses on housing supply incentives and regional transit modernization",
            ),
            offices = listOf(
                OfficeTerm("Governor of New York", "Aug 2021 – Present", isCurrent = true),
                OfficeTerm("Lieutenant Governor of New York", "Jan 2015 – Aug 2021", isCurrent = false),
                OfficeTerm("U.S. Representative (NY-26)", "Jun 2011 – Jan 2013", isCurrent = false),
                OfficeTerm("Erie County Clerk", "Apr 2007 – May 2011", isCurrent = false),
            ),
            sourceUrl = "https://www.governor.ny.gov/about-governor-hochul",
            sourceTitle = "New York State — Official Governor Biography",
            sourceDomain = "governor.ny.gov",
        ),
        PoliticianBio(
            actorName = "Mayor Anne Hidalgo",
            party = "Socialist Party (PS)",
            jurisdiction = "Paris, France",
            currentOffice = "Mayor of Paris",
            biography = "Anne Hidalgo has served as Mayor of Paris since 2014 following thirteen years as First Deputy Mayor. Her administration spearheaded pedestrianization of the Seine riverbanks, cycling network expansion, and the Seine river water-quality clean-up program.",
            positions = listOf(
                "Prioritizes urban climate adaptation, urban cooling, and Seine river remediation",
                "Supports expanding protected cycling corridors and reducing through-traffic in central Paris",
                "Advocates expanding municipal social housing stock",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Paris", "Apr 2014 – Present", isCurrent = true),
                OfficeTerm("First Deputy Mayor of Paris", "Mar 2001 – Apr 2014", isCurrent = false),
                OfficeTerm("Regional Councilor of Île-de-France", "2004 – 2014", isCurrent = false),
            ),
            sourceUrl = "https://www.paris.fr/pages/anne-hidalgo-2353",
            sourceTitle = "Ville de Paris — Official Biography",
            sourceDomain = "paris.fr",
        ),
        PoliticianBio(
            actorName = "Mayor Brandon Johnson",
            party = "Democratic",
            jurisdiction = "Chicago, Illinois",
            currentOffice = "Mayor of Chicago",
            biography = "Brandon Johnson took office as the 57th Mayor of Chicago in May 2023. Previously he served as a Cook County Commissioner representing the 1st District and worked as a public school teacher and union organizer.",
            positions = listOf(
                "Supports reopening municipal behavioral health clinics and scaling non-police crisis response",
                "Advocates progressive municipal revenue proposals for affordable housing and youth employment",
                "Supports elected school board transition and public school funding",
            ),
            offices = listOf(
                OfficeTerm("Mayor of Chicago", "May 2023 – Present", isCurrent = true),
                OfficeTerm("Cook County Commissioner (1st District)", "Dec 2018 – May 2023", isCurrent = false),
            ),
            sourceUrl = "https://www.chicago.gov/city/en/depts/mayor.html",
            sourceTitle = "City of Chicago — Office of the Mayor",
            sourceDomain = "chicago.gov",
        ),
        PoliticianBio(
            actorName = "White House & EPA",
            party = "Federal Executive",
            jurisdiction = "United States (Federal)",
            currentOffice = "Executive Branch & Environmental Protection Agency",
            biography = "Federal executive administration and the U.S. Environmental Protection Agency responsible for setting national Safe Drinking Water Act standards and administering federal infrastructure grants to states.",
            positions = listOf(
                "Mandates nationwide inventory and 10-year replacement of lead drinking water service lines",
                "Distributes Bipartisan Infrastructure Law water grants through State Revolving Funds",
            ),
            offices = listOf(
                OfficeTerm("U.S. Environmental Protection Agency", "Established Dec 1970 – Present", isCurrent = true),
            ),
            sourceUrl = "https://www.epa.gov/aboutepa",
            sourceTitle = "U.S. EPA — Mission & Regulatory Authority",
            sourceDomain = "epa.gov",
        ),
        PoliticianBio(
            actorName = "City of Austin",
            party = "Nonpartisan Municipal",
            jurisdiction = "Austin, Texas",
            currentOffice = "Municipal Government (Council–Manager)",
            biography = "The City of Austin operates under a council–manager charter with ten geographic council districts and an at-large mayor. Housing policy is executed through the Austin Housing Department and voter-approved capital bonds.",
            positions = listOf(
                "Adopted the 10-year Strategic Housing Blueprint targeting 60,000 affordable homes",
                "Enacted HOME land-development reforms expanding allowed residential housing types",
            ),
            offices = listOf(
                OfficeTerm("Austin City Council & City Manager", "Charter Government", isCurrent = true),
            ),
            sourceUrl = "https://www.austintexas.gov/department/austin-strategic-housing-blueprint",
            sourceTitle = "City of Austin — Housing & Governance Portal",
            sourceDomain = "austintexas.gov",
        ),
        PoliticianBio(
            actorName = "City of Seattle",
            party = "Nonpartisan Municipal",
            jurisdiction = "Seattle, Washington",
            currentOffice = "Municipal Government",
            biography = "Seattle's Mayor, nine-member City Council, and Seattle Department of Transportation (SDOT) oversee street safety redesigns, transit levies, and Vision Zero annual collision reporting.",
            positions = listOf(
                "Adopted Vision Zero street safety policy in 2015 targeting zero traffic deaths by 2030",
                "Invests voter-approved transportation levy funds in protected intersections and arterials",
            ),
            offices = listOf(
                OfficeTerm("City of Seattle & SDOT", "Municipal Government", isCurrent = true),
            ),
            sourceUrl = "https://www.seattle.gov/transportation/projects-and-programs/safety-first/vision-zero",
            sourceTitle = "City of Seattle — Vision Zero Program",
            sourceDomain = "seattle.gov",
        ),
        PoliticianBio(
            actorName = "State of California",
            party = "State Government",
            jurisdiction = "California",
            currentOffice = "California Legislature & Governor's Office",
            biography = "California's state government established CalRx under Senate Bill 852 to contract for state-branded generic and biosimilar medicines aimed at lowering out-of-pocket drug costs.",
            positions = listOf(
                "Enacted SB 852 authorizing state-labeled generic drug manufacturing partnerships",
                "Appropriated $100M for CalRx biosimilar insulin development and production",
            ),
            offices = listOf(
                OfficeTerm("California Health & Human Services / CalRx", "2020 – Present", isCurrent = true),
            ),
            sourceUrl = "https://calrx.ca.gov/insulin/",
            sourceTitle = "CalRx — State Generic Drug Initiative",
            sourceDomain = "calrx.ca.gov",
        ),
    )

    val records: List<PoliticianRecord> = listOf(
        // Mayor Michelle Wu
        rec(
            id = "seed-pol-wu-1",
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "FY2023–FY2026 Fare-Free Bus Reimbursement Appropriations",
            metaLabel = "Proposed & Signed · Municipal Budget",
            summary = "Proposed and signed consecutive municipal budget appropriations reimbursing MBTA to maintain fare-free service on Routes 23, 28, and 29.",
            sourceUrl = "https://www.boston.gov/departments/transportation/fare-free-bus-program",
            sourceTitle = "City of Boston — Fare-Free Bus Budget Records",
            sourceDomain = "boston.gov",
        ),
        rec(
            id = "seed-pol-wu-2",
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "BERDO 2.0 Building Emissions Reduction & Disclosure Ordinance",
            metaLabel = "Co-sponsored & Voted Yes · Boston City Council (2021)",
            summary = "Backed updated municipal ordinance requiring large Boston buildings to reach net-zero emissions by 2050.",
            sourceUrl = "https://www.boston.gov/departments/environment/berdo",
            sourceTitle = "City of Boston — BERDO Ordinance Summary",
            sourceDomain = "boston.gov",
        ),
        rec(
            id = "seed-pol-wu-3",
            actorName = "Mayor Michelle Wu",
            type = PoliticianRecordType.PUBLIC_STATEMENT,
            title = "Fare-Free Transit Corridor Evaluation Briefing",
            metaLabel = "Official Statement · City of Boston",
            summary = "Cited faster boarding times, ridership gains, and direct savings for Roxbury, Dorchester, and Mattapan residents as the basis for extending the program.",
            sourceUrl = "https://www.boston.gov/departments/transportation/fare-free-bus-program",
            sourceTitle = "Boston.gov — Official Program Briefing",
            sourceDomain = "boston.gov",
        ),

        // Governor Kathy Hochul
        rec(
            id = "seed-pol-hochul-1",
            actorName = "Governor Kathy Hochul",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Manhattan Congestion Relief Zone Revised $9 Toll Authorization",
            metaLabel = "Executive Approval · Nov 2024",
            summary = "Approved the revised $9 passenger toll structure after an earlier June 2024 pause on the original $15 schedule, clearing launch for January 2025.",
            sourceUrl = "https://congestionreliefzone.mta.info/",
            sourceTitle = "MTA — Congestion Relief Zone Launch Record",
            sourceDomain = "congestionreliefzone.mta.info",
        ),
        rec(
            id = "seed-pol-hochul-2",
            actorName = "Governor Kathy Hochul",
            type = PoliticianRecordType.PUBLIC_STATEMENT,
            title = "Statement on Pausing and Re-Launching Central Business District Tolling",
            metaLabel = "Executive Press Office · 2024",
            summary = "Stated the revised $9 toll balances commuter affordability with legally mandated funding for MTA subway signaling and accessibility projects.",
            sourceUrl = "https://congestionreliefzone.mta.info/",
            sourceTitle = "MTA & NY State — Program Overview",
            sourceDomain = "congestionreliefzone.mta.info",
        ),

        // Mayor Anne Hidalgo
        rec(
            id = "seed-pol-hidalgo-1",
            actorName = "Mayor Anne Hidalgo",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Paris Seine Swimming Plan & Austerlitz Basin Capital Program",
            metaLabel = "Adopted & Executed · Council of Paris",
            summary = "Championed joint municipal and regional stormwater storage investments enabling three supervised public swimming sites along the Seine.",
            sourceUrl = "https://www.paris.fr/en/pages/swimming-in-the-seine-is-open-to-the-public-31628",
            sourceTitle = "Paris.fr — Seine Public Swimming Record",
            sourceDomain = "paris.fr",
        ),

        // Mayor Brandon Johnson
        rec(
            id = "seed-pol-johnson-1",
            actorName = "Mayor Brandon Johnson",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "FY2024 & FY2025 Chicago Behavioral Health & CARE Expansion Budget",
            metaLabel = "Proposed & Signed · Chicago City Council",
            summary = "Included funding for municipal behavioral health staffing and expansion of non-police CARE mental health crisis response teams.",
            sourceUrl = "https://www.chicago.gov/city/en/depts/cdph/provdrs/behavioral_health.html",
            sourceTitle = "City of Chicago — Behavioral Health Expansion",
            sourceDomain = "chicago.gov",
        ),

        // White House & EPA
        rec(
            id = "seed-pol-epa-1",
            actorName = "White House & EPA",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Lead and Copper Rule Improvements (Final Rule, 40 CFR Part 141)",
            metaLabel = "Final Rule Issued · Oct 2024",
            summary = "Promulgated binding federal drinking water rule requiring water systems to replace lead service lines within 10 years and lowering the action level to 10 ppb.",
            sourceUrl = "https://www.epa.gov/ground-water-and-drinking-water/lead-and-copper-rule-improvements",
            sourceTitle = "U.S. EPA — Final LCRI Rule",
            sourceDomain = "epa.gov",
        ),

        // State of California
        rec(
            id = "seed-pol-ca-1",
            actorName = "State of California",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "Senate Bill 852 (California Affordable Drug Manufacturing Act)",
            metaLabel = "Enacted into Law · Sep 2020",
            summary = "Authorized California Health and Human Services to partner with generic manufacturers to produce state-labeled low-cost medications including insulin.",
            sourceUrl = "https://calrx.ca.gov/insulin/",
            sourceTitle = "CalRx — SB 852 Legislative Authority",
            sourceDomain = "calrx.ca.gov",
        ),

        // Boston City Council
        rec(
            id = "seed-pol-bos-council-1",
            actorName = "Boston City Council",
            type = PoliticianRecordType.VOTE_RECORD,
            title = "ARPA Fare-Free Bus Reimbursement Appropriations",
            metaLabel = "Voted Yes · Municipal Council",
            summary = "Approved municipal appropriations authorizing multi-year MBTA fare reimbursements for Routes 23, 28, and 29.",
            sourceUrl = "https://www.boston.gov/departments/transportation/fare-free-bus-program",
            sourceTitle = "City of Boston — Council Appropriations",
            sourceDomain = "boston.gov",
        ),
    )

    fun bioFor(actorName: String): PoliticianBio? {
        val key = actorName.trim().lowercase(Locale.US)
        return bios.firstOrNull { it.actorName.trim().lowercase(Locale.US) == key }
    }

    private fun rec(
        id: String,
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
    )
}
