package com.kept.civic.data

import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.InvestigationVersion
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.Removal
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import java.util.Locale

/** Items people removed: out of the feed and stories, but kept here. */
data class RemovedItems(
    val promises: List<CivicPromise> = emptyList(),
    val verifications: List<SourceVerification> = emptyList(),
    val actors: List<StoryActor> = emptyList(),
    val events: List<StoryEvent> = emptyList(),
    val records: List<StoryRecord> = emptyList(),
    val investigations: List<CommunityInvestigation> = emptyList(),
    val politicianRecords: List<PoliticianRecord> = emptyList(),
) {
    val count: Int
        get() = promises.size + verifications.size + actors.size + events.size + records.size +
            investigations.size + politicianRecords.size
}

enum class ArchiveKind(val label: String) {
    PROMISE("Promises"),
    STATEMENT("Statements"),
    DEVELOPMENT("Developments"),
    STATUS_CHANGE("Status changes"),
    RECORD("Records"),
    CORRECTION("Corrections"),
}

/** One preserved item: a promise, or something documented about one. */
data class ArchiveEntry(
    /** "collection:id", unique across the archive. */
    val id: String,
    val kind: ArchiveKind,
    /** What exactly it is: "Vote", "Original statement", "Funding record", "Correction"… */
    val label: String,
    /** When it happened (yyyymm, month 00 when only the year is known); null when no date is documented. */
    val sortKey: Int?,
    /** No date of its own is documented, so [sortKey] is when it was added to Kept. */
    val datedByAdded: Boolean = false,
    val title: String,
    val detail: String,
    val promiseId: String = "",
    val promiseTitle: String = "",
    /** The official, person or organization it's about. */
    val person: String = "",
    val place: String = "",
    val sourceUrl: String = "",
    val sourceTitle: String = "",
    val sourceDomain: String = "",
    /** For promises: the status it was posted with. For status changes: the status it set. */
    val status: PromiseStatus? = null,
    /** For status changes: the status before it. */
    val previousStatus: PromiseStatus? = null,
    /** Public name of whoever added it to Kept. */
    val addedBy: String = "",
    /** When it was added to Kept (ISO). */
    val addedAt: String = "",
    val removal: Removal? = null,
    /** A moderator, not the author, removed it. Its content isn't shown; only the reason is. */
    val removedByModerator: Boolean = false,
    /** Earlier versions of a revised investigation, oldest first. */
    val previousVersions: List<InvestigationVersion> = emptyList(),
    val revisionNotes: List<String> = emptyList(),
) {
    val year: Int? get() = sortKey?.div(100)
    val dateLabel: String
        get() {
            val date = sortKey?.let(ProfileHub::label) ?: return "Undated"
            return when {
                !datedByAdded -> date
                kind == ArchiveKind.PROMISE -> "Posted $date"
                else -> "Added $date"
            }
        }
    val isRemoved: Boolean get() = removal != null

    /** The collection it's stored in: "promises", "story_events"… */
    val collection: String get() = id.substringBefore(':')
}

/** A promise's record from the day it was made to today: the "then and now" view. */
data class PromiseArchiveRecord(
    val promiseId: String,
    val promise: ArchiveEntry,
    /** What was said when the promise was made, if a statement is documented. */
    val originalStatements: List<ArchiveEntry>,
    /** Everything documented since, oldest first, removed items included and marked. */
    val developments: List<ArchiveEntry>,
    val statusNow: PromiseStatus,
    /** The newest sourced item still standing: what the evidence says today. */
    val latestEvidence: ArchiveEntry?,
    val sourceCount: Int,
)

object KeptArchive {

    /**
     * Turns everything ever published, removed items included, into archive entries. Pass every
     * list whole: live and removed promises, seeded and community items. Implicit "made the
     * promise" actors that the app makes up for display are not records and are left out.
     */
    fun build(
        promises: List<CivicPromise>,
        verifications: List<SourceVerification>,
        actors: List<StoryActor>,
        events: List<StoryEvent>,
        records: List<StoryRecord>,
        investigations: List<CommunityInvestigation>,
        politicianRecords: List<PoliticianRecord>,
    ): List<ArchiveEntry> {
        val promisesById = promises.associateBy { it.id }
        val announced = events
            .filter { it.stage == TimelineStage.ANNOUNCED && it.removal == null }
            .groupBy { it.promiseId }

        fun titleOf(promiseId: String) = promisesById[promiseId]?.title.orEmpty()
        fun personOf(promiseId: String) = promisesById[promiseId]?.officialName.orEmpty()
        fun placeOf(promiseId: String) = promisesById[promiseId]?.location.orEmpty()
        fun dated(vararg texts: String): Int? = texts.firstNotNullOfOrNull { t -> t.takeIf { it.isNotBlank() }?.let(ProfileHub::dateKey) }
        // Its own documented date if it has one; otherwise when it was added to Kept, flagged as such.
        fun happened(own: String, added: String): Pair<Int?, Boolean> =
            dated(own)?.let { it to false } ?: (dated(added) to true)

        val out = mutableListOf<ArchiveEntry>()

        promises.forEach { p ->
            val madeOn = announced[p.id].orEmpty().mapNotNull { dated(it.eventDate) }.minOrNull()
            out += ArchiveEntry(
                id = "promises:${p.id}",
                kind = ArchiveKind.PROMISE,
                label = "Promise",
                sortKey = madeOn ?: dated(p.createdAt),
                datedByAdded = madeOn == null,
                title = p.title,
                detail = p.details,
                promiseId = p.id,
                promiseTitle = p.title,
                person = p.officialName,
                place = p.location,
                sourceUrl = p.sourceUrl,
                sourceTitle = p.sourceTitle,
                sourceDomain = p.sourceDomain,
                status = p.status,
                addedBy = p.authorName,
                addedAt = p.createdAt,
                removal = p.removal,
                removedByModerator = p.removal.byModerator(p.ownerId),
            )
        }

        // Status changes: each live check moves the status on from the one before it.
        verifications.groupBy { it.promiseId }.forEach { (promiseId, list) ->
            var current = promisesById[promiseId]?.status
            list.sortedBy { it.createdAt }.forEach { v ->
                val before = if (v.removal == null) current else null
                if (v.removal == null) current = v.verdict
                val changed = before != null && before != v.verdict
                out += ArchiveEntry(
                    id = "verifications:${v.id}",
                    kind = ArchiveKind.STATUS_CHANGE,
                    label = if (changed) "Status change" else "Status check",
                    sortKey = dated(v.createdAt),
                    title = if (changed) "${before!!.label} → ${v.verdict.label}" else "Checked: ${v.verdict.label}",
                    detail = v.note,
                    promiseId = promiseId,
                    promiseTitle = titleOf(promiseId),
                    person = personOf(promiseId),
                    place = placeOf(promiseId),
                    sourceUrl = v.sourceUrl,
                    sourceTitle = v.sourceTitle,
                    sourceDomain = v.sourceDomain,
                    status = v.verdict,
                    previousStatus = before,
                    addedBy = v.authorName,
                    addedAt = v.createdAt,
                    removal = v.removal,
                    removedByModerator = v.removal.byModerator(v.ownerId),
                )
            }
        }

        events.forEach { e ->
            val original = e.stage == TimelineStage.ANNOUNCED
            val (key, byAdded) = happened(e.eventDate, e.createdAt)
            out += ArchiveEntry(
                id = "story_events:${e.id}",
                kind = if (original) ArchiveKind.STATEMENT else ArchiveKind.DEVELOPMENT,
                label = if (original) "Original statement" else e.stage.label,
                sortKey = key,
                datedByAdded = byAdded,
                title = e.title,
                detail = e.description,
                promiseId = e.promiseId,
                promiseTitle = titleOf(e.promiseId),
                person = personOf(e.promiseId),
                place = placeOf(e.promiseId),
                sourceUrl = e.sourceUrl,
                sourceTitle = e.sourceTitle,
                sourceDomain = e.sourceDomain,
                addedBy = e.authorName,
                addedAt = e.createdAt,
                removal = e.removal,
                removedByModerator = e.removal.byModerator(e.ownerId),
            )
        }

        records.forEach { r ->
            val spoken = r.recordType == StoryRecordType.STATEMENT || r.recordType == StoryRecordType.VIDEO
            val speaker = r.subtitle.substringBefore(" · ").trim()
            val (key, byAdded) = happened(r.subtitle, r.createdAt)
            out += ArchiveEntry(
                id = "story_records:${r.id}",
                kind = if (spoken) ArchiveKind.STATEMENT else ArchiveKind.RECORD,
                label = r.recordType.label,
                sortKey = key,
                datedByAdded = byAdded,
                title = r.title,
                detail = r.summary,
                promiseId = r.promiseId,
                promiseTitle = titleOf(r.promiseId),
                person = if (spoken && speaker.isNotBlank()) speaker else personOf(r.promiseId),
                place = placeOf(r.promiseId),
                sourceUrl = r.sourceUrl,
                sourceTitle = r.sourceTitle,
                sourceDomain = r.sourceDomain,
                addedBy = r.authorName,
                addedAt = r.createdAt,
                removal = r.removal,
                removedByModerator = r.removal.byModerator(r.ownerId),
            )
        }

        actors.filterNot { it.id.startsWith(IMPLICIT_ACTOR_PREFIX) }.forEach { a ->
            out += ArchiveEntry(
                id = "story_actors:${a.id}",
                kind = ArchiveKind.RECORD,
                label = "Involved: ${a.roleType.label}",
                sortKey = dated(a.createdAt),
                datedByAdded = true,
                title = a.name,
                detail = a.roleSummary,
                promiseId = a.promiseId,
                promiseTitle = titleOf(a.promiseId),
                person = a.name,
                place = placeOf(a.promiseId),
                sourceUrl = a.sourceUrl,
                sourceTitle = a.sourceTitle,
                sourceDomain = a.sourceDomain,
                addedBy = a.authorName,
                addedAt = a.createdAt,
                removal = a.removal,
                removedByModerator = a.removal.byModerator(a.ownerId),
            )
        }

        investigations.forEach { i ->
            val correction = i.contributionType == InvestigationType.CORRECTION ||
                i.contributionType == InvestigationType.CLAIM_CHALLENGE
            out += ArchiveEntry(
                id = "investigations:${i.id}",
                kind = if (correction) ArchiveKind.CORRECTION else ArchiveKind.RECORD,
                label = i.contributionType.label,
                sortKey = dated(i.createdAt),
                // A write-up about older material: its date is when it was added to Kept.
                datedByAdded = true,
                title = i.title,
                detail = i.body,
                promiseId = i.promiseId,
                promiseTitle = titleOf(i.promiseId),
                person = personOf(i.promiseId),
                place = placeOf(i.promiseId),
                sourceUrl = i.sourceUrl,
                sourceTitle = i.sourceTitle,
                sourceDomain = i.sourceDomain,
                addedBy = i.authorName,
                addedAt = i.createdAt,
                removal = i.removal,
                removedByModerator = i.removal.byModerator(i.ownerId),
                previousVersions = i.previousVersions,
                revisionNotes = i.revisionNotes,
            )
        }

        politicianRecords.forEach { r ->
            val spoken = r.entryType == PoliticianRecordType.PUBLIC_STATEMENT || r.entryType == PoliticianRecordType.RESPONSE
            val (key, byAdded) = happened(r.metaLabel, r.createdAt)
            out += ArchiveEntry(
                id = "politician_records:${r.id}",
                kind = if (spoken) ArchiveKind.STATEMENT else ArchiveKind.RECORD,
                label = r.entryType.label,
                sortKey = key,
                datedByAdded = byAdded,
                title = r.title,
                detail = r.summary,
                promiseId = r.promiseId,
                promiseTitle = titleOf(r.promiseId),
                person = r.actorName,
                place = placeOf(r.promiseId),
                sourceUrl = r.sourceUrl,
                sourceTitle = r.sourceTitle,
                sourceDomain = r.sourceDomain,
                addedBy = r.authorName,
                addedAt = r.createdAt,
                removal = r.removal,
                removedByModerator = r.removal.byModerator(r.ownerId),
            )
        }

        return dedupe(out).map(::redactIfModerated).sortedWith(NEWEST_FIRST)
    }

    /**
     * The same quote or record can be added twice: once to a story and once to a profile. Keep one
     * (the one still standing, else the first), so the archive doesn't say it twice.
     */
    private fun dedupe(entries: List<ArchiveEntry>): List<ArchiveEntry> {
        val seen = HashMap<String, Int>()
        val out = ArrayList<ArchiveEntry>(entries.size)
        entries.forEach { e ->
            if (e.kind == ArchiveKind.PROMISE || e.kind == ArchiveKind.STATUS_CHANGE) {
                out += e
                return@forEach
            }
            val key = listOf(e.kind.name, e.promiseId.ifBlank { e.person.lowercase(Locale.US) }, normalized(e.title)).joinToString("|")
            val at = seen[key]
            when {
                at == null -> { seen[key] = out.size; out += e }
                out[at].isRemoved && !e.isRemoved -> out[at] = e
            }
        }
        return out
    }

    private fun normalized(text: String) =
        text.lowercase(Locale.US).replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

    /** Newest documented date first; undated last; ties by when they were added, newest first. */
    val NEWEST_FIRST: Comparator<ArchiveEntry> =
        compareByDescending<ArchiveEntry> { it.sortKey ?: Int.MIN_VALUE }.thenByDescending { it.addedAt }

    private val OLDEST_FIRST: Comparator<ArchiveEntry> =
        compareBy<ArchiveEntry> { it.sortKey ?: Int.MAX_VALUE }.thenBy { it.addedAt }

    /**
     * Entries matching every word of [query] (in any field, the year included), of the given
     * [kinds] (empty = all) and [year] (null = any), newest first.
     */
    fun search(
        entries: List<ArchiveEntry>,
        query: String,
        kinds: Set<ArchiveKind> = emptySet(),
        year: Int? = null,
    ): List<ArchiveEntry> {
        val tokens = tokens(query)
        return entries.filter { e ->
            (kinds.isEmpty() || e.kind in kinds) &&
                (year == null || e.year == year) &&
                (tokens.isEmpty() || haystack(e).let { h -> tokens.all { it in h } })
        }
    }

    /** How many entries each year holds, oldest year first. Undated entries aren't counted. */
    fun yearCounts(entries: List<ArchiveEntry>): List<Pair<Int, Int>> =
        entries.mapNotNull { it.year }.groupingBy { it }.eachCount().toList().sortedBy { it.first }

    fun kindCounts(entries: List<ArchiveEntry>): Map<ArchiveKind, Int> =
        entries.groupingBy { it.kind }.eachCount()

    /** The promise's record from the start: what was promised, everything since, and where it stands today. */
    fun recordFor(promiseId: String, entries: List<ArchiveEntry>): PromiseArchiveRecord? {
        val mine = entries.filter { it.promiseId == promiseId }
        val promise = mine.firstOrNull { it.kind == ArchiveKind.PROMISE } ?: return null
        val originals = mine.filter { it.label == "Original statement" }.sortedWith(OLDEST_FIRST)
        // Who's involved is context, not something that happened: it stays searchable but isn't a development.
        val developments = mine
            .filter { it.kind != ArchiveKind.PROMISE && it !in originals && it.collection != "story_actors" }
            .sortedWith(OLDEST_FIRST)
        val statusNow = mine
            .filter { it.kind == ArchiveKind.STATUS_CHANGE && !it.isRemoved }
            .maxByOrNull { it.addedAt }
            ?.status
            ?: promise.status
            ?: PromiseStatus.PENDING
        val standing = mine.filter { !it.isRemoved && it.sourceUrl.isNotBlank() && it.kind != ArchiveKind.PROMISE }
        // The newest status check or documented development; a status check wins a tie.
        val latest = standing
            .filter { it.kind == ArchiveKind.STATUS_CHANGE || it.kind == ArchiveKind.DEVELOPMENT }
            .maxWithOrNull(
                compareBy<ArchiveEntry> { it.sortKey ?: Int.MIN_VALUE }
                    .thenBy { it.kind == ArchiveKind.STATUS_CHANGE }
                    .thenBy { it.addedAt },
            )
            ?: standing.maxWithOrNull(OLDEST_FIRST)
        val sources = mine
            .filter { !it.isRemoved && it.sourceUrl.isNotBlank() }
            .map { it.sourceUrl.trim().lowercase(Locale.US).removeSuffix("/") }
            .toSet()
        return PromiseArchiveRecord(
            promiseId = promiseId,
            promise = promise,
            originalStatements = originals,
            developments = developments,
            statusNow = statusNow,
            latestEvidence = latest,
            sourceCount = sources.size,
        )
    }

    /** The words of a search, lowercased: "Wu 2021" → ["wu", "2021"]. */
    fun tokens(query: String): List<String> =
        query.lowercase(Locale.US).split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotBlank() }

    private fun haystack(e: ArchiveEntry): String = listOf(
        e.title, e.detail, e.label, e.kind.label, e.promiseTitle, e.person, e.place,
        e.sourceTitle, e.sourceDomain, e.status?.label.orEmpty(), e.previousStatus?.label.orEmpty(),
        e.year?.toString().orEmpty(), e.dateLabel, e.addedBy,
        e.previousVersions.joinToString(" ") { "${it.title} ${it.body}" },
    ).joinToString(" ").lowercase(Locale.US)

    /** A moderator's removal hides what was said: only that it was removed, when, and why stay public here. */
    private fun redactIfModerated(e: ArchiveEntry): ArchiveEntry = if (!e.removedByModerator) e else e.copy(
        title = "Removed by a moderator",
        detail = e.removal?.reason.orEmpty(),
        person = if (e.kind == ArchiveKind.PROMISE) "" else e.person,
        sourceUrl = "",
        sourceTitle = "",
        sourceDomain = "",
        previousVersions = emptyList(),
        revisionNotes = emptyList(),
    )

    private fun Removal?.byModerator(ownerId: String): Boolean = this != null && by.isNotBlank() && by != ownerId

    private const val IMPLICIT_ACTOR_PREFIX = "implicit-promisor-"
}
