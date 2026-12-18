package com.kept.civic.data

import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.RatingChoice
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import kotlin.math.roundToInt

/** One link used somewhere in a story, listed once however many times it's used. */
data class StorySource(
    val url: String,
    val key: String,
    val title: String,
    val domain: String,
    /** Where it's used first, e.g. "Original promise" or "Timeline". */
    val usedFor: String,
    val outlet: OutletIdentity,
)

data class DimensionResult(
    val dimension: RatingDimension,
    /** Every choice in order, with how many people picked it. */
    val counts: List<Pair<RatingChoice, Int>>,
) {
    val total: Int = counts.sumOf { it.second }

    fun percent(choice: RatingChoice): Int =
        if (total == 0) 0 else (counts.first { it.first == choice }.second * 100.0 / total).roundToInt()

    /** The most common answer; ties go to the more cautious one. Null with no answers. */
    val leading: RatingChoice?
        get() = counts.filter { it.second > 0 }
            .maxWithOrNull(compareBy<Pair<RatingChoice, Int>> { it.second }.thenBy { it.first.tier })
            ?.first
}

data class SourceAssessment(
    /** People who rated at least one question or named an original report. */
    val raters: Int,
    val dimensions: List<DimensionResult>,
    /** Original reports people named, most named first, as (link, count). */
    val basedOn: List<Pair<String, Int>>,
) {
    fun result(dimension: RatingDimension): DimensionResult = dimensions.first { it.dimension == dimension }

    companion object {
        val EMPTY = SourceAssessment(
            raters = 0,
            dimensions = RatingDimension.entries.map { d -> DimensionResult(d, d.choices.map { it to 0 }) },
            basedOn = emptyList(),
        )
    }
}

data class SharedOrigin(
    val originUrl: String,
    val originLabel: String,
    /** Story sources that trace back to this report, including the report itself if it's in the story. */
    val sources: List<StorySource>,
)

data class Blindspots(
    val covering: List<Pair<Perspective, Int>>,
    val missing: List<Perspective>,
    val disputed: List<String>,
    val sharedOrigins: List<SharedOrigin>,
    val missingInfo: List<String>,
)

/**
 * Kept Perspective and Blindspots, worked out from the sources people added and their ratings.
 * All of it is plain counting and fixed rules: nothing here is a judgment about any outlet.
 */
object CoverageAnalysis {

    /** Minimum raters before the community's answer is reported as a finding. */
    const val MIN_RATERS = 3

    const val NOT_SUPPRESSION =
        "Low or missing coverage doesn't mean a story was suppressed. It can simply mean nobody " +
            "has added those sources yet, or that some outlets haven't covered it."

    fun storySources(
        promise: CivicPromise,
        verifications: List<SourceVerification>,
        actors: List<StoryActor>,
        events: List<StoryEvent>,
        records: List<StoryRecord>,
        investigations: List<CommunityInvestigation>,
    ): List<StorySource> {
        val raw = buildList {
            add(Triple(promise.sourceUrl, promise.sourceTitle, "Original promise"))
            verifications.forEach { add(Triple(it.sourceUrl, it.sourceTitle, "Status check")) }
            events.forEach { add(Triple(it.sourceUrl, it.sourceTitle, "Timeline")) }
            records.forEach { add(Triple(it.sourceUrl, it.sourceTitle, recordUse(it.recordType))) }
            actors.forEach { add(Triple(it.sourceUrl, it.sourceTitle, "People")) }
            investigations.forEach { add(Triple(it.sourceUrl, it.sourceTitle, "Community")) }
        }
        val seen = HashSet<String>()
        return raw.mapNotNull { (url, title, use) ->
            if (url.isBlank()) return@mapNotNull null
            val key = SourceKeys.key(url)
            if (!seen.add(key)) return@mapNotNull null
            val outlet = OutletDirectory.identify(url)
            StorySource(
                url = url,
                key = key,
                title = title.ifBlank { outlet.name },
                domain = OutletDirectory.hostOf(url),
                usedFor = use,
                outlet = outlet,
            )
        }
    }

    private fun recordUse(type: StoryRecordType): String = when (type) {
        StoryRecordType.STATEMENT -> "Statement"
        StoryRecordType.VIDEO -> "Video"
        StoryRecordType.LAW_POLICY -> "Law or policy"
        StoryRecordType.FUNDING -> "Money"
    }

    /**
     * Each person's latest rating per source, keyed by source key. Ratings are grouped by the
     * link they name, not the key they were saved under, so one person counts once per source.
     */
    fun latestRatings(ratings: List<SourceRating>): Map<String, List<SourceRating>> =
        ratings
            .filter { !it.isEmpty }
            .groupBy { SourceKeys.key(it.sourceUrl) }
            .mapValues { (_, list) ->
                list.groupBy { it.ownerId }.values.map { mine -> mine.maxBy { it.updatedAt } }
            }

    fun assess(ratingsForSource: List<SourceRating>): SourceAssessment {
        if (ratingsForSource.isEmpty()) return SourceAssessment.EMPTY
        val dims = RatingDimension.entries.map { d ->
            DimensionResult(d, d.choices.map { c -> c to ratingsForSource.count { it.valueFor(d) == c.value } })
        }
        val basedOn = ratingsForSource
            .filter { it.basedOnUrl.isNotBlank() }
            .groupBy { SourceKeys.key(it.basedOnUrl) }
            .map { (_, list) -> list.first().basedOnUrl to list.size }
            .sortedByDescending { it.second }
        return SourceAssessment(raters = ratingsForSource.size, dimensions = dims, basedOn = basedOn)
    }

    fun assessAll(sources: List<StorySource>, ratings: List<SourceRating>): Map<String, SourceAssessment> {
        val latest = latestRatings(ratings)
        return sources.associate { it.key to assess(latest[it.key].orEmpty()) }
    }

    /** How many story sources come from each perspective, in display order. */
    fun perspectiveCounts(sources: List<StorySource>): Map<Perspective, Int> =
        Perspective.entries.associateWith { p -> sources.count { it.outlet.perspective == p } }

    fun observations(
        sources: List<StorySource>,
        assessments: Map<String, SourceAssessment>,
    ): List<String> {
        if (sources.isEmpty()) return listOf("No sources yet.")
        val counts = perspectiveCounts(sources)
        val total = sources.size
        val outlets = sources.map { it.outlet.domain.ifBlank { it.domain } }.distinct().size
        val official = counts.getValue(Perspective.OFFICIAL)
        val scaleTotal = Perspective.scale.sumOf { counts.getValue(it) }
        val notRated = counts.getValue(Perspective.NOT_RATED)
        val notes = mutableListOf<String>()

        notes += "${plural(total, "source")} from ${plural(outlets, "outlet")}."
        when {
            official == total ->
                notes += "Every source so far is an official record. No news coverage has been added yet."
            official * 2 >= total ->
                notes += "Official records make up $official of $total sources, so much of this story comes from the government's own account."
        }
        if (official < total) {
            when {
                scaleTotal == 0 ->
                    notes += "None of the news sources comes from an outlet with a published left–right rating."
                scaleTotal >= 3 -> {
                    val top = Perspective.scale.maxBy { counts.getValue(it) }
                    val n = counts.getValue(top)
                    if (n * 10 >= scaleTotal * 6) {
                        notes += "Most rated coverage comes from ${top.label}-rated outlets ($n of $scaleTotal)."
                    } else {
                        notes += "Rated coverage is spread across the left, center and right."
                    }
                }
                else ->
                    notes += "Only ${plural(scaleTotal, "source")} ${if (scaleTotal == 1) "comes" else "come"} from an outlet with a left–right rating, too few to compare."
            }
        }
        if (notRated * 2 > total) {
            notes += "$notRated of $total sources come from outlets Kept hasn't rated."
        }

        val rated = sources.mapNotNull { s -> assessments[s.key]?.takeIf { it.raters >= MIN_RATERS } }
        val accuracyConcerns = rated.count { (it.result(RatingDimension.ACCURACY).leading?.tier ?: 0) > 0 }
        val contextConcerns = rated.count { (it.result(RatingDimension.CONTEXT).leading?.tier ?: 0) > 0 }
        if (accuracyConcerns > 0) notes += "Raters question the accuracy of ${plural(accuracyConcerns, "source")}."
        if (contextConcerns > 0) notes += "Raters say ${plural(contextConcerns, "source")} ${if (contextConcerns == 1) "needs" else "need"} more context."
        sharedOrigins(sources, assessments).firstOrNull()?.let {
            notes += "${it.sources.size} sources trace back to the same original report."
        }
        return notes
    }

    fun blindspots(
        sources: List<StorySource>,
        assessments: Map<String, SourceAssessment>,
        records: List<StoryRecord>,
        events: List<StoryEvent>,
        verifications: List<SourceVerification>,
        investigations: List<CommunityInvestigation>,
    ): Blindspots {
        val counts = perspectiveCounts(sources)
        val covering = Perspective.counted.filter { counts.getValue(it) > 0 }.map { it to counts.getValue(it) }
        val missing = Perspective.counted.filter { counts.getValue(it) == 0 }

        val disputed = buildList {
            investigations
                .filter { it.contributionType == InvestigationType.CLAIM_CHALLENGE || it.contributionType == InvestigationType.CORRECTION }
                .forEach { add("${it.contributionType.label}: ${it.title}") }
            sources.forEach { s ->
                val a = assessments[s.key] ?: return@forEach
                if (a.raters < MIN_RATERS) return@forEach
                val accuracy = a.result(RatingDimension.ACCURACY)
                val lead = accuracy.leading ?: return@forEach
                if (lead.tier > 0) add("Raters question accuracy: ${s.title} (${accuracy.percent(lead)}% ${lead.label.lowercase()})")
            }
        }

        val missingInfo = buildList {
            if (counts.getValue(Perspective.OFFICIAL) == 0) add("No official record, such as a law, budget or government statement")
            if (records.none { it.recordType == StoryRecordType.STATEMENT || it.recordType == StoryRecordType.VIDEO }) add("No original statement or video")
            if (records.none { it.recordType == StoryRecordType.FUNDING }) add("No budget or spending record")
            if (events.isEmpty()) add("No timeline of what happened")
            if (verifications.isEmpty()) add("No status check backed by a source")
            investigations
                .filter { it.contributionType == InvestigationType.MISSING_EVIDENCE }
                .forEach { add("Flagged as missing: ${it.title}") }
        }

        return Blindspots(
            covering = covering,
            missing = missing,
            disputed = disputed,
            sharedOrigins = sharedOrigins(sources, assessments),
            missingInfo = missingInfo,
        )
    }

    /**
     * Sources that people say are based on the same original report. A group is reported once
     * two or more story sources trace back to one report (counting the report if it's in the story).
     */
    fun sharedOrigins(
        sources: List<StorySource>,
        assessments: Map<String, SourceAssessment>,
    ): List<SharedOrigin> {
        val byKey = sources.associateBy { it.key }
        val groups = LinkedHashMap<String, Pair<String, MutableList<StorySource>>>()
        sources.forEach { s ->
            val origin = assessments[s.key]?.basedOn?.firstOrNull()?.first ?: return@forEach
            val originKey = SourceKeys.key(origin)
            if (originKey == s.key) return@forEach
            groups.getOrPut(originKey) { origin to mutableListOf() }.second += s
        }
        return groups.mapNotNull { (originKey, pair) ->
            val (originUrl, derived) = pair
            val originInStory = byKey[originKey]
            val members = listOfNotNull(originInStory) + derived
            if (members.size < 2) return@mapNotNull null
            SharedOrigin(
                originUrl = originUrl,
                originLabel = originInStory?.title ?: OutletDirectory.identify(originUrl).name,
                sources = members,
            )
        }.sortedByDescending { it.sources.size }
    }

    private fun plural(n: Int, word: String): String = if (n == 1) "1 $word" else "$n ${word}s"
}
