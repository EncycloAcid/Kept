package com.kept.civic.data

import com.kept.civic.model.AccuracyFinding
import com.kept.civic.model.ContributionReview
import com.kept.civic.model.Reputation
import com.kept.civic.model.ResearchDepth
import com.kept.civic.model.ReviewOutcome
import com.kept.civic.model.ReviewedCollection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReputationTest {

    @Test
    fun pointsFollowTheTable() {
        assertEquals(10, ReviewOutcome.ACCEPTED_SOURCE.points)
        assertEquals(15, ReviewOutcome.SUPPORTING_EVIDENCE.points)
        assertEquals(25, ReviewOutcome.COMPLETION_EVIDENCE.points)
        assertEquals(15, ReviewOutcome.CORRECTION.points)
        assertEquals(10, ReviewOutcome.MISSING_CONTEXT.points)
        assertEquals(0, ReviewOutcome.DUPLICATE.points)
        assertEquals(0, ReviewOutcome.NOT_ACCEPTED.points)

        val scores = Reputation.compute(
            listOf(
                review(ReviewOutcome.ACCEPTED_SOURCE),
                review(ReviewOutcome.COMPLETION_EVIDENCE),
                review(ReviewOutcome.DUPLICATE),
                review(ReviewOutcome.NOT_ACCEPTED, accuracy = AccuracyFinding.INACCURATE),
            ),
        )
        assertEquals(35, scores.points)
        assertEquals(2, scores.accepted)
        assertEquals(4, scores.reviewed)
    }

    @Test
    fun nothingReviewedMeansNothingScored() {
        val scores = Reputation.compute(emptyList())
        assertEquals(0, scores.points)
        assertEquals(0, scores.research)
        assertTrue(scores.isBuilding)
    }

    @Test
    fun careful30OutranksThin500() {
        val careful = (0 until 30).map { i ->
            review(ReviewOutcome.SUPPORTING_EVIDENCE, depth = ResearchDepth.THOROUGH, month = 1 + i % 6)
        }
        val bulk = (0 until 500).map { i ->
            review(
                if (i % 2 == 0) ReviewOutcome.ACCEPTED_SOURCE else ReviewOutcome.NOT_ACCEPTED,
                depth = ResearchDepth.THIN,
                accuracy = if (i % 2 == 0) AccuracyFinding.MINOR_ISSUES else AccuracyFinding.INACCURATE,
                month = 1,
            )
        }
        val a = Reputation.compute(careful)
        val b = Reputation.compute(bulk)
        assertTrue("research ${a.research} vs ${b.research}", a.research > b.research)
        assertTrue("accuracy ${a.accuracy} vs ${b.accuracy}", a.accuracy > b.accuracy)
        assertTrue("consistency ${a.consistency} vs ${b.consistency}", a.consistency > b.consistency)
        // Bulk still earns more raw points; reputation is what measures quality.
        assertTrue(b.points > a.points)
    }

    @Test
    fun integrityDropsSharplyWithConcerns() {
        val clean = (1..10).map { review(ReviewOutcome.ACCEPTED_SOURCE) }
        val oneConcern = clean.mapIndexed { i, r -> if (i == 0) r.copy(integrityConcern = true) else r }
        val c = Reputation.compute(clean).integrity
        val d = Reputation.compute(oneConcern).integrity
        assertEquals(71, c) // 10 / (10 + 4)
        assertEquals(50, d) // 71% x (1 - 3 x 10%)
    }

    @Test
    fun duplicatesDontCountAgainstAccuracy() {
        val base = (1..6).map { review(ReviewOutcome.ACCEPTED_SOURCE) }
        val withDuplicates = base + (1..6).map { review(ReviewOutcome.DUPLICATE, accuracy = AccuracyFinding.INACCURATE) }
        assertEquals(Reputation.compute(base).accuracy, Reputation.compute(withDuplicates).accuracy)
    }

    @Test
    fun scoresNeedFiveReviewsBeforeTheyCount() {
        assertTrue(Reputation.compute((1..4).map { review(ReviewOutcome.ACCEPTED_SOURCE) }).isBuilding)
        assertFalse(Reputation.compute((1..5).map { review(ReviewOutcome.ACCEPTED_SOURCE) }).isBuilding)
    }

    private var n = 0

    private fun review(
        outcome: ReviewOutcome,
        accuracy: AccuracyFinding = AccuracyFinding.ACCURATE,
        depth: ResearchDepth = ResearchDepth.ADEQUATE,
        month: Int = 1,
    ): ContributionReview {
        n += 1
        val date = "2026-%02d-10T12:00:00.000Z".format(month)
        return ContributionReview(
            id = "verifications_v$n", itemCollection = ReviewedCollection.VERIFICATIONS, itemId = "v$n",
            promiseId = "p1", contributorId = "bob", moderatorId = "mod1", outcome = outcome,
            accuracy = accuracy, depth = depth, integrityConcern = false, reason = "Checked against the source.",
            contributedAt = date, revision = 1, history = emptyList(), createdAt = date, updatedAt = date,
        )
    }
}
