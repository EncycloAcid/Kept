package com.kept.civic.data

import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import java.util.Locale

/** What one line on a person's timeline is. */
enum class HubEntryKind(val label: String, val group: HubGroup) {
    PROMISE("Promise made", HubGroup.PROMISES),
    DEVELOPMENT("Development", HubGroup.PROMISES),
    STATUS_CHECK("Status check", HubGroup.PROMISES),
    RESPONSE("Response", HubGroup.WORDS),
    STATEMENT("Statement", HubGroup.WORDS),
    VIDEO("Video", HubGroup.WORDS),
    VOTE("Vote or law", HubGroup.RECORD),
    OFFICE("Office", HubGroup.RECORD),
    POSITION("Position", HubGroup.RECORD),
}

enum class HubGroup(val label: String) {
    PROMISES("Promises"),
    WORDS("Their words"),
    RECORD("Record"),
}

/** One dated, sourced thing on a person's timeline, linked to a promise when it's about one. */
data class HubEntry(
    val id: String,
    val kind: HubEntryKind,
    /** yyyymm, with mm = 0 when only the year is known; 0 when undated. */
    val sortKey: Int,
    val title: String,
    val detail: String,
    val promiseId: String?,
    val promiseTitle: String?,
    /** For status checks, the verdict; for promises, their current status. */
    val status: PromiseStatus?,
    val sourceUrl: String,
    val sourceDomain: String,
    /** Set for entries people added to the profile, so their author can remove them. */
    val record: PoliticianRecord? = null,
    /** Who said it, for statements that came from a story rather than the profile. */
    val speaker: String = "",
    /** What to call this line; a development says which step it was ("Funding evidence"). */
    val kindLabel: String = kind.label,
) {
    val year: Int get() = sortKey / 100
    val dateLabel: String get() = ProfileHub.label(sortKey)
}

/** Everything the profile page needs to connect a person to their promises, words, record and sources. */
data class ProfileHubData(
    /** Promises they made, by current status, in display order. */
    val statusCounts: Map<PromiseStatus, Int>,
    /** Newest first; undated entries last. */
    val timeline: List<HubEntry>,
    /** Every source behind their promises and their profile, once each. */
    val sources: List<StorySource>,
) {
    val promiseCount: Int get() = statusCounts.values.sum()
    val responses: List<HubEntry> get() = timeline.filter { it.kind == HubEntryKind.RESPONSE }
    val statements: List<HubEntry> get() = timeline.filter { it.kind == HubEntryKind.STATEMENT || it.kind == HubEntryKind.VIDEO }

    companion object {
        val EMPTY = ProfileHubData(PromiseStatus.entries.associateWith { 0 }, emptyList(), emptyList())
    }
}

object ProfileHub {

    /** Display order for status counts: what's done first, then what's open. */
    val STATUS_ORDER = listOf(PromiseStatus.KEPT, PromiseStatus.IN_PROGRESS, PromiseStatus.BROKEN, PromiseStatus.PENDING)

    const val NO_SCORE = "Each status is the latest sourced check on that promise. Kept counts promises; it doesn't score people."

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val MONTH_LABELS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val ISO = Regex("""^((?:19|20)\d{2})-(\d{2})-\d{2}""")
    private val MONTH_YEAR = Regex(
        """\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\.?\s+(?:\d{1,2},?\s+)?((?:19|20)\d{2})\b""",
        RegexOption.IGNORE_CASE,
    )
    private val YEAR = Regex("""\b((?:19|20)\d{2})\b""")

    /**
     * Reads the first date in free text: "2026-02-01T…", "Dec 2021", "March 3, 2024" or just "2017".
     * Returns yyyymm (mm = 0 for a bare year), or null when there's no date.
     */
    fun dateKey(text: String): Int? {
        val t = text.trim()
        ISO.find(t)?.let { m ->
            val month = m.groupValues[2].toInt()
            if (month in 1..12) return m.groupValues[1].toInt() * 100 + month
        }
        MONTH_YEAR.find(t)?.let { m ->
            val month = MONTHS.indexOf(m.groupValues[1].lowercase(Locale.US).take(3)) + 1
            return m.groupValues[2].toInt() * 100 + month
        }
        YEAR.find(t)?.let { return it.groupValues[1].toInt() * 100 }
        return null
    }

    fun label(sortKey: Int): String {
        if (sortKey <= 0) return "Undated"
        val year = sortKey / 100
        val month = sortKey % 100
        return if (month in 1..12) "${MONTH_LABELS[month - 1]} $year" else year.toString()
    }

    private val HONORIFICS = setOf(
        "mayor", "governor", "gov", "senator", "sen", "representative", "rep", "president", "councilor",
        "councilmember", "council", "member", "secretary", "director", "commissioner", "judge", "attorney", "general",
        "former", "vice", "dr", "mr", "ms", "mrs",
    )
    private val ORG_WORDS = setOf(
        "city", "state", "county", "town", "department", "agency", "office", "government", "council", "board",
        "commission", "house", "administration", "authority", "ministry", "epa",
    )

    private fun words(text: String) =
        text.lowercase(Locale.US).split(Regex("""[^a-z0-9]+""")).filter { it.isNotBlank() }

    /** True for names like "City of Austin" or "White House & EPA", which speak through their officials. */
    fun isOrganization(name: String): Boolean = "&" in name || words(name).any { it in ORG_WORDS }

    /**
     * Whether a statement in a story was made by [actorName]. The speaker is the part of the
     * record's subtitle before " · ". People must be named; an organization that made the
     * promise also speaks through its officials (a city's housing director, say).
     */
    fun spokeFor(actorName: String, subtitle: String, madeThePromise: Boolean): Boolean {
        val speaker = subtitle.substringBefore(" · ").trim()
        val nameWords = words(actorName).filter { it !in HONORIFICS }
        val speakerWords = words(speaker).toSet()
        if (isOrganization(actorName)) {
            return madeThePromise || (nameWords.isNotEmpty() && nameWords.all { it in speakerWords })
        }
        val last = nameWords.lastOrNull() ?: return false
        return last in speakerWords
    }

    fun statusCounts(involvements: List<ActorInvolvement>): Map<PromiseStatus, Int> {
        val made = involvements
            .filter { it.actor.roleType == ActorRoleType.PROMISOR }
            .distinctBy { it.promise.id }
        return STATUS_ORDER.associateWith { s -> made.count { it.effectiveStatus == s } }
    }

    private fun normalizedTitle(t: String) = t.lowercase(Locale.US).filter { it.isLetterOrDigit() }.take(60)

    fun build(
        actorName: String,
        bio: PoliticianBio?,
        involvements: List<ActorInvolvement>,
        eventsFor: (String) -> List<StoryEvent>,
        verificationsFor: (String) -> List<SourceVerification>,
        recordsFor: (String) -> List<StoryRecord>,
        profileRecords: List<PoliticianRecord>,
        promisesById: Map<String, CivicPromise>,
        storySourcesFor: (CivicPromise) -> List<StorySource>,
    ): ProfileHubData {
        val byPromise = involvements.groupBy { it.promise.id }
        val entries = mutableListOf<HubEntry>()
        val seenTitles = HashSet<String>()

        // Their own profile entries come first so a story's copy of the same quote is skipped.
        profileRecords.forEach { r ->
            val promise = promisesById[r.promiseId]
            val kind = when (r.entryType) {
                PoliticianRecordType.VOTE_RECORD -> HubEntryKind.VOTE
                PoliticianRecordType.PUBLIC_STATEMENT -> HubEntryKind.STATEMENT
                PoliticianRecordType.RESPONSE -> HubEntryKind.RESPONSE
                PoliticianRecordType.OFFICE_HISTORY -> HubEntryKind.OFFICE
                PoliticianRecordType.POSITION -> HubEntryKind.POSITION
            }
            seenTitles += normalizedTitle(r.title)
            entries += HubEntry(
                id = "record:${r.id}",
                kind = kind,
                sortKey = dateKey(r.metaLabel) ?: (if (r.isSeedFallback) null else dateKey(r.createdAt)) ?: 0,
                title = r.title,
                detail = r.summary,
                promiseId = promise?.id,
                promiseTitle = promise?.title,
                status = null,
                sourceUrl = r.sourceUrl,
                sourceDomain = r.sourceDomain,
                record = r,
            )
        }

        byPromise.forEach { (promiseId, invs) ->
            val promise = invs.first().promise
            val madeIt = invs.any { it.actor.roleType == ActorRoleType.PROMISOR }
            val status = invs.first().effectiveStatus
            val events = eventsFor(promiseId)
            events.forEach { e ->
                val isPromise = madeIt && e.stage == TimelineStage.ANNOUNCED
                entries += HubEntry(
                    id = "event:${e.id}",
                    kind = if (isPromise) HubEntryKind.PROMISE else HubEntryKind.DEVELOPMENT,
                    sortKey = dateKey(e.eventDate) ?: dateKey(e.createdAt) ?: 0,
                    title = if (isPromise) promise.title else e.title,
                    detail = if (isPromise) e.title else e.description,
                    promiseId = promiseId,
                    promiseTitle = promise.title,
                    status = if (isPromise) status else null,
                    sourceUrl = e.sourceUrl,
                    sourceDomain = e.sourceDomain,
                    kindLabel = if (isPromise) HubEntryKind.PROMISE.label else e.stage.label,
                )
            }
            if (madeIt && events.none { it.stage == TimelineStage.ANNOUNCED }) {
                // No dated announcement yet: show when it was logged, and say so.
                entries += HubEntry(
                    id = "promise:$promiseId",
                    kind = HubEntryKind.PROMISE,
                    sortKey = dateKey(promise.createdAt) ?: 0,
                    title = promise.title,
                    detail = "Added to Kept",
                    promiseId = promiseId,
                    promiseTitle = promise.title,
                    status = status,
                    sourceUrl = promise.sourceUrl,
                    sourceDomain = promise.sourceDomain,
                )
            }
            verificationsFor(promiseId).forEach { v ->
                entries += HubEntry(
                    id = "check:${v.id}",
                    kind = HubEntryKind.STATUS_CHECK,
                    sortKey = dateKey(v.createdAt) ?: 0,
                    title = "Checked: ${v.verdict.label}",
                    detail = v.note.ifBlank { v.sourceTitle },
                    promiseId = promiseId,
                    promiseTitle = promise.title,
                    status = v.verdict,
                    sourceUrl = v.sourceUrl,
                    sourceDomain = v.sourceDomain,
                )
            }
            recordsFor(promiseId)
                .filter { it.recordType == StoryRecordType.STATEMENT || it.recordType == StoryRecordType.VIDEO }
                .filter { spokeFor(actorName, it.subtitle, madeIt) }
                .forEach { r ->
                    if (!seenTitles.add(normalizedTitle(r.title))) return@forEach
                    entries += HubEntry(
                        id = "story:${r.id}",
                        kind = if (r.recordType == StoryRecordType.VIDEO) HubEntryKind.VIDEO else HubEntryKind.STATEMENT,
                        sortKey = dateKey(r.subtitle) ?: dateKey(r.createdAt) ?: 0,
                        title = r.title,
                        detail = r.summary,
                        promiseId = promiseId,
                        promiseTitle = promise.title,
                        status = null,
                        sourceUrl = r.sourceUrl,
                        sourceDomain = r.sourceDomain,
                        speaker = r.subtitle.substringBefore(" · ").trim(),
                    )
                }
        }

        bio?.offices?.forEachIndexed { i, office ->
            entries += HubEntry(
                id = "office:$i",
                kind = HubEntryKind.OFFICE,
                sortKey = dateKey(office.period) ?: 0,
                title = office.title,
                detail = office.period,
                promiseId = null,
                promiseTitle = null,
                status = null,
                sourceUrl = bio.sourceUrl,
                sourceDomain = bio.sourceDomain,
            )
        }

        // Newest first; within a month, promises and checks before words and record. Undated last.
        val timeline = entries.sortedWith(
            compareBy<HubEntry> { if (it.sortKey == 0) 1 else 0 }
                .thenByDescending { it.sortKey }
                .thenBy { it.kind.ordinal },
        )

        val sources = buildList {
            byPromise.values
                .filter { invs -> invs.any { it.actor.roleType == ActorRoleType.PROMISOR } }
                .forEach { invs -> addAll(storySourcesFor(invs.first().promise)) }
            profileRecords.forEach { r -> addSource(r.sourceUrl, r.sourceTitle, "Profile") }
            if (bio != null) addSource(bio.sourceUrl, bio.sourceTitle, "Biography")
        }.distinctBy { it.key }

        return ProfileHubData(statusCounts(involvements), timeline, sources)
    }

    private fun MutableList<StorySource>.addSource(url: String, title: String, use: String) {
        if (url.isBlank()) return
        val outlet = OutletDirectory.identify(url)
        add(
            StorySource(
                url = url,
                key = SourceKeys.key(url),
                title = title.ifBlank { outlet.name },
                domain = OutletDirectory.hostOf(url),
                usedFor = use,
                outlet = outlet,
            ),
        )
    }
}
