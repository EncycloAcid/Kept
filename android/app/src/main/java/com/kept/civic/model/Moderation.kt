package com.kept.civic.model

import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * A moderator's decision on one contribution, and the Kept Points it awards. These are the only
 * points in Kept: votes and ratings never add or remove any.
 */
enum class ReviewOutcome(
    val value: String,
    val label: String,
    val points: Int,
    val accepted: Boolean,
    val hint: String,
) {
    ACCEPTED_SOURCE("accepted_source", "Accepted source", 10, true, "A reliable source that belongs in the story"),
    SUPPORTING_EVIDENCE("supporting_evidence", "Useful supporting evidence", 15, true, "Backs up a claim, a step or an amount"),
    COMPLETION_EVIDENCE("completion_evidence", "Verified completion evidence", 25, true, "Shows the promise was delivered (status checks only)"),
    CORRECTION("correction", "Substantiated correction", 15, true, "Fixes a factual error, with a source"),
    MISSING_CONTEXT("missing_context", "Missing context", 10, true, "Adds context the story was missing"),
    DUPLICATE("duplicate", "Duplicate source", 0, false, "Already in the story"),
    NOT_ACCEPTED("not_accepted", "Not accepted", 0, false, "Doesn't support the story, or isn't reliable"),
    ;

    companion object {
        fun fromValue(v: String?): ReviewOutcome? = entries.firstOrNull { it.value == v }
    }
}

enum class AccuracyFinding(val value: String, val label: String, val score: Double) {
    ACCURATE("accurate", "Accurate", 1.0),
    MINOR_ISSUES("minor_issues", "Minor issues", 0.5),
    INACCURATE("inaccurate", "Inaccurate", 0.0),
    ;

    companion object {
        fun fromValue(v: String?): AccuracyFinding = entries.firstOrNull { it.value == v } ?: MINOR_ISSUES
    }
}

enum class ResearchDepth(val value: String, val label: String, val score: Double) {
    THOROUGH("thorough", "Thorough", 1.0),
    ADEQUATE("adequate", "Adequate", 0.6),
    THIN("thin", "Thin", 0.25),
    ;

    companion object {
        fun fromValue(v: String?): ResearchDepth = entries.firstOrNull { it.value == v } ?: ADEQUATE
    }
}

/** The kinds of contribution a moderator can review, by Firestore collection. */
enum class ReviewedCollection(val value: String, val label: String) {
    VERIFICATIONS("verifications", "Status check"),
    STORY_ACTORS("story_actors", "Person or group"),
    STORY_EVENTS("story_events", "Timeline step"),
    STORY_RECORDS("story_records", "Record"),
    INVESTIGATIONS("investigations", "Community research"),
    NEWSROOM_EVIDENCE("newsroom_evidence", "Evidence on a report"),
    ;

    companion object {
        fun fromValue(v: String?): ReviewedCollection? = entries.firstOrNull { it.value == v }
    }
}

/** Stored at reviews/{itemCollection}_{itemId}: one decision per contribution, revisable with history. */
data class ContributionReview(
    val id: String,
    val itemCollection: ReviewedCollection,
    val itemId: String,
    val promiseId: String,
    val contributorId: String,
    val moderatorId: String,
    val outcome: ReviewOutcome,
    val accuracy: AccuracyFinding,
    val depth: ResearchDepth,
    val integrityConcern: Boolean,
    val reason: String,
    /** When the contribution itself was made, copied from it. */
    val contributedAt: String,
    val revision: Int,
    val history: List<String>,
    val createdAt: String,
    val updatedAt: String,
) {
    /** Points come from the outcome table; the rules make the stored number match it. */
    val points: Int get() = outcome.points
}

/** Any contribution a moderator can review, in one shape for the queue. */
data class ReviewItem(
    val collection: ReviewedCollection,
    val id: String,
    val promiseId: String,
    val promiseTitle: String,
    val ownerId: String,
    val authorName: String,
    val kindLabel: String,
    val title: String,
    val detail: String,
    val sourceUrl: String,
    val sourceDomain: String,
    val createdAt: String,
    val suggested: ReviewOutcome,
) {
    val reviewId: String get() = "${collection.value}_$id"
}

/**
 * Four separate scores from 0 to 100, built only from moderator decisions. Each is an average
 * of quality, scaled by how much evidence there is, and that scale levels off quickly: someone
 * with 30 carefully researched contributions outranks someone with 500 thin ones.
 */
data class ReputationScores(
    val research: Int,
    val accuracy: Int,
    val integrity: Int,
    val consistency: Int,
    val points: Int,
    val reviewed: Int,
    val accepted: Int,
    val activeMonths: Int,
) {
    val isBuilding: Boolean get() = reviewed < Reputation.BUILDING_UNTIL

    companion object {
        val EMPTY = ReputationScores(0, 0, 0, 0, 0, 0, 0, 0)
    }
}

object Reputation {
    /** Below this many reviewed contributions, scores are shown as still building. */
    const val BUILDING_UNTIL = 5

    const val RESEARCH_MEANS = "How deep their accepted work goes, as judged by moderators."
    const val ACCURACY_MEANS = "How often their contributions check out."
    const val INTEGRITY_MEANS = "Whether they represent sources honestly. Drops sharply with any misconduct."
    const val CONSISTENCY_MEANS = "How steady their accepted work is, month after month."

    /** Grows toward 1 as [n] grows; [k] is how many items it takes to reach one half. */
    fun confidence(n: Int, k: Double): Double = if (n <= 0) 0.0 else n / (n + k)

    fun compute(reviews: List<ContributionReview>): ReputationScores {
        if (reviews.isEmpty()) return ReputationScores.EMPTY
        val accepted = reviews.filter { it.outcome.accepted }
        // Duplicates say nothing about accuracy or honesty, so they only count toward volume.
        val judged = reviews.filter { it.outcome != ReviewOutcome.DUPLICATE }

        val research = if (accepted.isEmpty()) 0.0 else
            confidence(accepted.size, 4.0) * accepted.map { it.depth.score }.average()

        val accuracy = if (judged.isEmpty()) 0.0 else
            confidence(judged.size, 4.0) * judged.map { it.accuracy.score }.average()

        val concernRate = if (judged.isEmpty()) 0.0 else judged.count { it.integrityConcern }.toDouble() / judged.size
        val integrity = if (judged.isEmpty()) 0.0 else
            confidence(judged.size, 4.0) * (1.0 - 3.0 * concernRate).coerceAtLeast(0.0)

        val byMonth = judged.groupBy { monthOf(it.contributedAt.ifBlank { it.createdAt }) }
        val monthlyRates = byMonth.values.map { list -> list.count { it.outcome.accepted }.toDouble() / list.size }
        val consistency = if (monthlyRates.isEmpty()) 0.0 else
            confidence(monthlyRates.size, 2.0) * monthlyRates.average()

        return ReputationScores(
            research = (research * 100).roundToInt(),
            accuracy = (accuracy * 100).roundToInt(),
            integrity = (integrity * 100).roundToInt(),
            consistency = (consistency * 100).roundToInt(),
            points = reviews.sumOf { it.points },
            reviewed = reviews.size,
            accepted = accepted.size,
            activeMonths = byMonth.size,
        )
    }

    private fun monthOf(iso: String): String = runCatching {
        val t = Instant.parse(iso).atZone(ZoneOffset.UTC)
        "%04d-%02d".format(t.year, t.monthValue)
    }.getOrDefault(iso.take(7))
}
