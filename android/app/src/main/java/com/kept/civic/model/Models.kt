package com.kept.civic.model

import androidx.annotation.DrawableRes
import com.kept.civic.R
import java.net.URI
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class OfficialRole(val value: String, val label: String, val pluralLabel: String) {
    MAYOR("mayor", "Mayor", "Mayors"),
    CITY("city", "City", "Cities"),
    PRESIDENT("president", "President", "Presidents"),
    GOVERNOR("governor", "Governor", "Governors"),
    LEGISLATURE("legislature", "Legislature", "Legislature"),
    AGENCY("agency", "Agency", "Agencies");

    companion object {
        fun fromValue(v: String?): OfficialRole =
            entries.firstOrNull { it.value == v } ?: CITY
    }
}

enum class PolicyCategory(val value: String, val label: String) {
    TRANSIT("transit", "Transit"),
    HOUSING("housing", "Housing"),
    CLIMATE("climate", "Climate"),
    ECONOMY("economy", "Economy"),
    EDUCATION("education", "Education"),
    INFRASTRUCTURE("infrastructure", "Infrastructure"),
    HEALTHCARE("healthcare", "Healthcare"),
    SAFETY("safety", "Safety");

    companion object {
        fun fromValue(v: String?): PolicyCategory =
            entries.firstOrNull { it.value == v } ?: INFRASTRUCTURE
    }
}

enum class PromiseStatus(
    val value: String,
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    KEPT("kept", "Kept", "KEPT", "Goal completed and confirmed by source"),
    IN_PROGRESS("in_progress", "In Progress", "IN PROGRESS", "Active work or partial delivery"),
    BROKEN("broken", "Broken", "BROKEN", "Missed target, abandoned, or reversed"),
    PENDING("pending", "Pending", "PENDING", "Announced promise awaiting outcome");

    companion object {
        fun fromValue(v: String?): PromiseStatus =
            entries.firstOrNull { it.value == v } ?: PENDING
    }
}

enum class ActorRoleType(
    val value: String,
    val label: String,
    val description: String,
) {
    PROMISOR("promisor", "Promisor", "Made the original promise"),
    DECISION_MAKER("decision_maker", "Decision-maker", "Approved or rejected key actions"),
    IMPLEMENTER("implementer", "Implementer", "Responsible for carrying it out"),
    FUNDER("funder", "Funder", "Provided or authorized funding"),
    AFFECTED_PARTY("affected_party", "Affected party", "Community or group impacted"),
    OVERSIGHT("oversight", "Oversight", "Auditor, investigator, or watchdog");

    companion object {
        fun fromValue(v: String?): ActorRoleType =
            entries.firstOrNull { it.value == v } ?: IMPLEMENTER
    }
}

enum class TimelineStage(val value: String, val label: String) {
    ANNOUNCED("announced", "Original promise"),
    FUNDING("funding", "Funding evidence"),
    VOTE("vote", "Legislative action"),
    IMPLEMENTATION("implementation", "Progress evidence"),
    OVERSIGHT("oversight", "Oversight review"),
    OUTCOME("outcome", "Completion evidence");

    companion object {
        fun fromValue(v: String?): TimelineStage =
            entries.firstOrNull { it.value == v } ?: IMPLEMENTATION
    }
}

enum class StoryRecordType(val value: String, val label: String) {
    STATEMENT("statement", "Statement"),
    VIDEO("video", "Video"),
    LAW_POLICY("law_policy", "Law / Policy"),
    FUNDING("funding", "Funding");

    companion object {
        fun fromValue(v: String?): StoryRecordType =
            entries.firstOrNull { it.value == v } ?: STATEMENT
    }
}

enum class BackdropKey(val value: String, val label: String, @DrawableRes val drawableRes: Int) {
    CITY_HALL("city-hall", "City Hall", R.drawable.backdrop_city_hall),
    CAPITOL("capitol", "Capitol", R.drawable.backdrop_capitol),
    TRANSIT("transit", "Transit", R.drawable.backdrop_transit),
    NEIGHBORHOOD("neighborhood", "Neighborhood", R.drawable.backdrop_neighborhood);

    companion object {
        fun fromValue(v: String?): BackdropKey =
            entries.firstOrNull { it.value == v } ?: CITY_HALL
    }
}

enum class RoleFilter(val key: String, val label: String) {
    ALL("all", "For You"),
    MAYOR("mayor", "Mayors"),
    CITY("city", "Cities"),
    PRESIDENT("president", "Presidents"),
    GOVERNOR("governor", "Governors"),
    LEGISLATURE("legislature", "Legislature"),
    SAVED("saved", "Saved"),
}

enum class StatusFilter(val key: String, val label: String) {
    ALL("all", "All"),
    KEPT("kept", "Kept"),
    IN_PROGRESS("in_progress", "In Progress"),
    BROKEN("broken", "Broken"),
    PENDING("pending", "Pending"),
}

/**
 * How an item left the feed. Nothing is deleted from the app: a removed item stays in the
 * Kept Archive, marked as removed, with who removed it (the author or a moderator) and why.
 */
data class Removal(
    val at: String,
    val by: String,
    val reason: String,
)

/** A version of an investigation that a later revision replaced. */
data class InvestigationVersion(
    val title: String,
    val body: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val savedAt: String,
)

data class CivicPromise(
    val id: String,
    val ownerId: String,
    val authorName: String,
    val officialName: String,
    val officialRole: OfficialRole,
    val location: String,
    val category: PolicyCategory,
    val title: String,
    val details: String,
    val targetDate: String,
    val status: PromiseStatus,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val backdropKey: BackdropKey,
    val endorseCount: Int,
    val isPublic: Boolean,
    val createdAt: String,
    val updatedAt: String,
    /** Photo shown with the post: a Firebase Storage download URL or a pasted https link. Empty = use [backdropKey]. */
    val imageUrl: String = "",
    val removal: Removal? = null,
)

data class SourceVerification(
    val id: String,
    val promiseId: String,
    val ownerId: String,
    val authorName: String,
    val verdict: PromiseStatus,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val note: String,
    val isPublic: Boolean,
    val createdAt: String,
    val removal: Removal? = null,
)

data class StoryActor(
    val id: String,
    val promiseId: String,
    val ownerId: String,
    val authorName: String,
    val name: String,
    val roleType: ActorRoleType,
    val roleSummary: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val isPublic: Boolean,
    val createdAt: String,
    val isSeedFallback: Boolean = false,
    val removal: Removal? = null,
)

data class StoryEvent(
    val id: String,
    val promiseId: String,
    val ownerId: String,
    val authorName: String,
    val eventDate: String,
    val stage: TimelineStage,
    val title: String,
    val description: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val isPublic: Boolean,
    val createdAt: String,
    val isSeedFallback: Boolean = false,
    val removal: Removal? = null,
)

data class StoryRecord(
    val id: String,
    val promiseId: String,
    val ownerId: String,
    val authorName: String,
    val recordType: StoryRecordType,
    val title: String,
    val subtitle: String,
    val summary: String,
    val proposedUsd: Long = 0L,
    val allocatedUsd: Long = 0L,
    val spentUsd: Long = 0L,
    val progressPercent: Int = 0,
    val recipients: String = "",
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val isPublic: Boolean,
    val createdAt: String,
    val isSeedFallback: Boolean = false,
    val removal: Removal? = null,
)

enum class InvestigationType(val value: String, val label: String, val promptHint: String) {
    SOURCE_DOCUMENT("source_document", "Source document", "Link an official report, audit, or budget PDF"),
    MISSING_EVIDENCE("missing_evidence", "Missing evidence", "Identify a specific record or data gap needed"),
    CORRECTION("correction", "Correction", "Propose a factual correction with a source"),
    STORY_CONNECTION("story_connection", "Connect story", "Explain how this connects to another Kept story"),
    CLAIM_CHALLENGE("claim_challenge", "Challenge claim", "Dispute an unsupported claim with evidence");

    companion object {
        fun fromValue(v: String?): InvestigationType =
            entries.firstOrNull { it.value == v } ?: SOURCE_DOCUMENT
    }
}

data class CommunityInvestigation(
    val id: String,
    val promiseId: String,
    val ownerId: String,
    val authorName: String,
    val contributionType: InvestigationType,
    val title: String,
    val body: String,
    val relatedPromiseId: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val revisionCount: Int,
    val revisionNotes: List<String>,
    val isPublic: Boolean,
    val createdAt: String,
    val updatedAt: String,
    val isSeedFallback: Boolean = false,
    val removal: Removal? = null,
    /** Earlier versions, oldest first: each revision keeps the text it replaced. */
    val previousVersions: List<InvestigationVersion> = emptyList(),
)

data class ActorInvolvement(
    val actor: StoryActor,
    val promise: CivicPromise,
    val effectiveStatus: PromiseStatus,
)

enum class GraphNodeKind(val label: String) {
    POLITICIAN("Politician / Official"),
    COUNCIL("Council / Decision-maker"),
    DEPARTMENT("Dept. / Implementer"),
    ORGANIZATION("Organization / Funder"),
    PROMISE("Promise / Project"),
}

data class RelationshipEdge(
    val id: String,
    val targetName: String,
    val targetKind: GraphNodeKind,
    val relationshipLabel: String,
    val documentedSummary: String,
    val sourceUrl: String,
    val sourceDomain: String,
    val linkedPromiseId: String?,
    val linkedStatus: PromiseStatus? = null,
    val actorRole: ActorRoleType? = null,
)

data class RelatedStoryLink(
    val promise: CivicPromise,
    val effectiveStatus: PromiseStatus,
    val connectionReason: String,
)

enum class PoliticianRecordType(val value: String, val label: String) {
    VOTE_RECORD("vote_record", "Voting & legislative record"),
    PUBLIC_STATEMENT("public_statement", "Public statement"),
    /** Their answer to a question, a challenge or criticism, or a status check. */
    RESPONSE("response", "Response"),
    OFFICE_HISTORY("office_history", "Office held"),
    POSITION("position", "Policy position");

    companion object {
        fun fromValue(v: String?): PoliticianRecordType =
            entries.firstOrNull { it.value == v } ?: VOTE_RECORD
    }
}

data class OfficeTerm(
    val title: String,
    val period: String,
    val isCurrent: Boolean,
)

data class PoliticianBio(
    val actorName: String,
    val party: String,
    val jurisdiction: String,
    val currentOffice: String,
    val biography: String,
    val positions: List<String>,
    val offices: List<OfficeTerm>,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
)

data class PoliticianRecord(
    val id: String,
    val actorName: String,
    val actorKey: String,
    val ownerId: String,
    val authorName: String,
    val entryType: PoliticianRecordType,
    val title: String,
    val metaLabel: String,
    val summary: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceDomain: String,
    val isPublic: Boolean,
    val createdAt: String,
    val isSeedFallback: Boolean = false,
    /** The promise this entry is about, if any ('' = none). Set once when it's added. */
    val promiseId: String = "",
    val removal: Removal? = null,
)

data class DiscoveryHighlight(
    val promiseId: String,
    val badge: String,
    val subtitle: String,
)

data class GeoSelection(
    val country: String? = null,
    val state: String? = null,
    val county: String? = null,
    val city: String? = null,
    val district: String? = null,
) {
    val isEmpty: Boolean
        get() = country == null && state == null && county == null && city == null && district == null

    val breadcrumb: String
        get() = listOfNotNull(country, state, county, city, district)
            .joinToString(" › ")
            .ifEmpty { "All tracked governments" }
}

data class GeoRegionNode(
    val id: String,
    val country: String,
    val state: String,
    val county: String,
    val city: String,
    val districts: List<String>,
    val matchKeywords: List<String>,
    /** Where the place's pin sits on the map. */
    val lat: Double,
    val lng: Double,
    val shortLabel: String,
    val governmentSummary: String,
)

data class GeoPoliticianHit(
    val actorName: String,
    val officeLabel: String,
    val jurisdictionLevel: String,
    val roleSummary: String,
    val promiseCount: Int,
    val bio: PoliticianBio?,
)

data class GeoProjectHit(
    val record: StoryRecord,
    val promise: CivicPromise,
    val effectiveStatus: PromiseStatus,
    val jurisdictionLevel: String,
)

data class GeoStoryHit(
    val promise: CivicPromise,
    val effectiveStatus: PromiseStatus,
    val actorCount: Int,
    val eventCount: Int,
    val investigationCount: Int,
    val latestMilestone: String?,
    val jurisdictionLevel: String,
)

data class GeoDiscoveryResult(
    val selection: GeoSelection,
    val politicians: List<GeoPoliticianHit>,
    val promises: List<CivicPromise>,
    val projects: List<GeoProjectHit>,
    val stories: List<GeoStoryHit>,
)

sealed interface UrlValidation {
    data class Valid(val url: String, val domain: String) : UrlValidation
    data class Invalid(val error: String) : UrlValidation
}

private val URL_RULE_REGEX = Regex("^https?://[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(:[0-9]{1,5})?([/?#][^\\s]*)?$")
private val DOMAIN_RULE_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

fun validateSourceUrl(raw: String): UrlValidation {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
        return UrlValidation.Invalid("A verifiable source URL is required.")
    }
    if (trimmed.length < 10 || trimmed.length > 500) {
        return UrlValidation.Invalid("Source URL must be between 10 and 500 characters.")
    }
    if (trimmed.any { it.isWhitespace() }) {
        return UrlValidation.Invalid("Source URL cannot contain spaces.")
    }
    if (!URL_RULE_REGEX.matches(trimmed)) {
        return UrlValidation.Invalid("Source URL must start with https:// or http:// and include a valid domain.")
    }
    return try {
        val uri = URI(trimmed)
        val rawHost = (uri.host ?: "").lowercase(Locale.US)
        val domain = rawHost.removePrefix("www.")
        if (domain.length < 4 || domain.length > 100 || !DOMAIN_RULE_REGEX.matches(domain)) {
            UrlValidation.Invalid("Enter a complete public web address (e.g., https://boston.gov/...).")
        } else {
            UrlValidation.Valid(url = trimmed, domain = domain)
        }
    } catch (_: Exception) {
        UrlValidation.Invalid("Enter a valid source URL starting with https://.")
    }
}

/** A photo the user chose for a post: one picked on the phone (uploaded on save) or a pasted web link. */
sealed interface PhotoChoice {
    data class Device(val uri: android.net.Uri) : PhotoChoice
    data class Link(val url: String) : PhotoChoice
}

/** Image links must be https so they load under the app's no-cleartext policy. */
fun validateImageUrl(raw: String): UrlValidation {
    val checked = validateSourceUrl(raw)
    if (checked is UrlValidation.Valid && !checked.url.startsWith("https://")) {
        return UrlValidation.Invalid("Use an https:// image link.")
    }
    return checked
}

/** Built-in background used when a post has no photo, picked from what the promise is about. */
fun defaultBackdropFor(role: OfficialRole, category: PolicyCategory): BackdropKey = when {
    category == PolicyCategory.TRANSIT -> BackdropKey.TRANSIT
    category == PolicyCategory.HOUSING -> BackdropKey.NEIGHBORHOOD
    role == OfficialRole.PRESIDENT || role == OfficialRole.GOVERNOR || role == OfficialRole.LEGISLATURE -> BackdropKey.CAPITOL
    else -> BackdropKey.CITY_HALL
}

private val SHORT_DATE_FORMAT =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US).withZone(ZoneId.systemDefault())

fun formatShortDate(iso: String): String {
    return try {
        SHORT_DATE_FORMAT.format(Instant.parse(iso))
    } catch (_: Exception) {
        iso.take(10)
    }
}

fun formatCompactUsd(amount: Long): String {
    return when {
        amount >= 1_000_000_000L -> String.format(Locale.US, "$%.1fB", amount / 1_000_000_000.0)
        amount >= 1_000_000L -> String.format(Locale.US, "$%.1fM", amount / 1_000_000.0)
        amount >= 1_000L -> String.format(Locale.US, "$%.0fK", amount / 1_000.0)
        else -> NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)
    }
}

fun publicAuthorName(displayName: String?): String {
    val clean = displayName?.trim().orEmpty()
    return if (clean.isEmpty()) "Civic Contributor" else clean.take(80)
}
