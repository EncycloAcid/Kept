package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.model.AccuracyFinding
import com.kept.civic.model.ContributionReview
import com.kept.civic.model.Reputation
import com.kept.civic.model.ReputationScores
import com.kept.civic.model.ResearchDepth
import com.kept.civic.model.NewsPost
import com.kept.civic.model.ReviewItem
import com.kept.civic.model.ReviewOutcome
import com.kept.civic.model.ReviewedCollection
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

const val POINTS_RULE =
    "Only moderators award points, and every decision comes with a written reason. " +
        "Votes and source ratings never add or remove points."

@Composable
private fun ScoreRow(title: String, means: String, value: Int, building: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary, modifier = Modifier.weight(1f))
            Text(
                if (building) "Building" else "$value",
                style = MaterialTheme.typography.labelLarge,
                color = if (building) KeptColors.InkMuted else KeptColors.InkPrimary,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(KeptColors.SurfaceElevated),
        ) {
            if (value > 0) {
                Box(
                    Modifier
                        .fillMaxWidth(value / 100f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (building) KeptColors.InkMuted else KeptColors.InkPrimary),
                )
            }
        }
        MetaText(means, maxLines = 2)
    }
}

/** The four reputation scores, kept separate so one can't hide another. */
@Composable
fun ReputationCard(scores: ReputationScores) {
    KeptCard(spacing = KeptSpace.l) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Reputation", style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
            MetaText(
                when {
                    scores.reviewed == 0 -> "Builds from moderator decisions on what you add."
                    scores.isBuilding -> "Still building: ${scores.reviewed} of ${Reputation.BUILDING_UNTIL} reviewed contributions so far."
                    else -> "From ${scores.reviewed} reviewed contributions over ${scores.activeMonths} " +
                        if (scores.activeMonths == 1) "month." else "months."
                },
                maxLines = 2,
            )
        }
        ScoreRow("Research", Reputation.RESEARCH_MEANS, scores.research, scores.isBuilding)
        ScoreRow("Accuracy", Reputation.ACCURACY_MEANS, scores.accuracy, scores.isBuilding)
        ScoreRow("Integrity", Reputation.INTEGRITY_MEANS, scores.integrity, scores.isBuilding)
        ScoreRow("Consistency", Reputation.CONSISTENCY_MEANS, scores.consistency, scores.isBuilding)
        MetaText("Quality counts more than volume: careful work on 30 contributions outranks thin work on 500.", maxLines = 3)
    }
}

@Composable
fun PointsTableCard() {
    KeptCard(spacing = 0.dp, padding = 0.dp) {
        Text(
            "How points work",
            style = MaterialTheme.typography.titleSmall,
            color = KeptColors.InkPrimary,
            modifier = Modifier.padding(start = KeptSpace.l, end = KeptSpace.l, top = KeptSpace.l, bottom = KeptSpace.s),
        )
        ReviewOutcome.entries.filter { it != ReviewOutcome.NOT_ACCEPTED }.forEachIndexed { i, outcome ->
            if (i > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
            Row(
                modifier = Modifier.padding(horizontal = KeptSpace.l, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(outcome.label, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
                    MetaText(outcome.hint, maxLines = 2)
                }
                Text(
                    if (outcome.points > 0) "+${outcome.points}" else "0",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (outcome.points > 0) KeptColors.InkPrimary else KeptColors.InkMuted,
                    modifier = Modifier.padding(start = KeptSpace.m),
                )
            }
        }
        Row(
            modifier = Modifier.padding(KeptSpace.l),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LucideInfoIcon(tint = KeptColors.InkMuted, playOnAppear = true, modifier = Modifier.padding(top = 1.dp).size(16.dp))
            MetaText(POINTS_RULE, maxLines = 4)
        }
    }
}

@Composable
private fun DecisionRow(review: ContributionReview, title: String?) {
    Column(
        modifier = Modifier.padding(horizontal = KeptSpace.l, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                review.outcome.label,
                style = MaterialTheme.typography.labelLarge,
                color = KeptColors.InkPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (review.points > 0) "+${review.points}" else "0",
                style = MaterialTheme.typography.labelLarge,
                color = if (review.points > 0) KeptColors.InkPrimary else KeptColors.InkMuted,
            )
        }
        if (!title.isNullOrBlank()) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        MetaText("“${review.reason}”", maxLines = 4)
        MetaText(
            "${review.itemCollection.label} · ${formatShortDate(review.updatedAt)}" +
                if (review.revision > 1) " · revised" else "",
        )
    }
}

/** A person's Kept Points, reputation and every decision behind them. */
@Composable
fun KeptPointsScreen(
    name: String,
    scores: ReputationScores,
    decisions: List<ContributionReview>,
    titleFor: (ContributionReview) -> String?,
    onBack: () -> Unit,
) {
    FullScreenPage(onBack = onBack) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen, bottom = KeptSpace.xxl)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetaText(name)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${scores.points}", style = MaterialTheme.typography.displaySmall, color = KeptColors.InkPrimary)
                            Text(
                                "Kept Points",
                                style = MaterialTheme.typography.titleMedium,
                                color = KeptColors.InkSecondary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        MetaText(
                            "${scores.accepted} accepted of ${scores.reviewed} reviewed " +
                                if (scores.reviewed == 1) "contribution" else "contributions",
                        )
                    }
                    ReputationCard(scores)
                    PointsTableCard()
                    SectionHeader("Decisions")
                    if (decisions.isEmpty()) {
                        EmptyNote("No decisions yet. Add sources, evidence and corrections to stories; moderators review them.")
                    } else {
                        KeptCard(padding = 0.dp, spacing = 0.dp) {
                            decisions.forEachIndexed { i, review ->
                                if (i > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
                                DecisionRow(review, titleFor(review))
                            }
                        }
                    }
                }
            }
        }
        PageTopBar(
            onBack = onBack,
            title = "Kept Points",
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }
}

@Composable
private fun QueueCard(item: ReviewItem, decision: ContributionReview?, onReview: () -> Unit, onOpenSource: () -> Unit) {
    KeptCard {
        MetaText("${item.kindLabel} · ${item.promiseTitle}", maxLines = 2)
        Text(item.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        if (item.detail.isNotBlank()) {
            Text(item.detail, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        SourceLink(domain = item.sourceDomain, title = "by ${item.authorName} · ${formatShortDate(item.createdAt)}", onClick = onOpenSource)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (decision != null) {
                MetaText(
                    "${decision.outcome.label}${if (decision.points > 0) " · +${decision.points}" else ""}",
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            TextAction(if (decision == null) "Review" else "Revise", onClick = onReview)
        }
    }
}

/** Moderators only: contributions waiting for a decision, and decisions already made. */
@Composable
fun ReviewQueueScreen(
    pending: List<ReviewItem>,
    decided: List<Pair<ReviewItem, ContributionReview>>,
    onReview: (ReviewItem) -> Unit,
    onOpenSource: (String) -> Unit,
    onBack: () -> Unit,
    reports: List<NewsPost> = emptyList(),
    onOpenReport: (String) -> Unit = {},
    initialTab: Int = 0,
) {
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    FullScreenPage(onBack = onBack) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Review queue", style = MaterialTheme.typography.headlineMedium, color = KeptColors.InkPrimary)
                    MetaText("Decide what counts. Points follow the outcome, and your reason is public.", maxLines = 2)
                }
            }
            item {
                PillTabs(
                    labels = listOf("To review ${pending.size}", "Reports ${reports.size}", "Decided ${decided.size}"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(top = KeptSpace.l, bottom = KeptSpace.s),
                )
            }
            if (tab == 1) {
                item {
                    MetaText(
                        "Newsroom reports waiting for a decision. You can't review one you wrote or co-wrote.",
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s),
                    )
                }
                if (reports.isEmpty()) {
                    item { EmptyNote("No reports waiting.", modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m)) }
                }
                items(reports, key = { "news:${it.id}" }) { post ->
                    NewsCard(post, onClick = { onOpenReport(post.id) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                }
            }
            val rows: List<Pair<ReviewItem, ContributionReview?>> = when (tab) {
                0 -> pending.map { it to null }
                1 -> emptyList()
                else -> decided
            }
            if (rows.isEmpty() && tab != 1) {
                item {
                    EmptyNote(
                        if (tab == 0) "Nothing waiting. New contributions show up here." else "No decisions yet.",
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m),
                    )
                }
            }
            items(rows, key = { it.first.reviewId }) { (item, decision) ->
                Box(Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                    QueueCard(item, decision, onReview = { onReview(item) }, onOpenSource = { onOpenSource(item.sourceUrl) })
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xxl)) }
        }
        PageTopBar(
            onBack = onBack,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }
}

/** A moderator's decision form: outcome (and points), accuracy, research depth, integrity, reason. */
@Composable
fun ReviewSheet(
    item: ReviewItem,
    existing: ContributionReview?,
    onSubmit: suspend (ReviewOutcome, AccuracyFinding, ResearchDepth, Boolean, String) -> Boolean,
    onDismiss: () -> Unit,
    /** Removes the item from view for everyone, with the reason above. Null hides the option. */
    onRemove: ((reason: String) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var confirmRemove by remember(item.reviewId) { mutableStateOf(false) }
    val outcomes = ReviewOutcome.entries.filter {
        it != ReviewOutcome.COMPLETION_EVIDENCE || item.collection == ReviewedCollection.VERIFICATIONS
    }
    var outcome by remember(item.reviewId) { mutableStateOf(existing?.outcome ?: item.suggested) }
    var accuracy by remember(item.reviewId) { mutableStateOf(existing?.accuracy) }
    var depth by remember(item.reviewId) { mutableStateOf(existing?.depth) }
    var concern by remember(item.reviewId) { mutableStateOf(existing?.integrityConcern ?: false) }
    var reason by remember(item.reviewId) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    KeptSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MetaText("${item.kindLabel} · by ${item.authorName}")
            Text(item.title, style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (existing != null) {
            MetaText("Current decision: ${existing.outcome.label}. Revising keeps it in the public history.", maxLines = 3)
        }

        FieldLabel("Outcome")
        ChoiceChips(
            options = outcomes,
            selected = outcome,
            label = { if (it.points > 0) "${it.label} +${it.points}" else it.label },
            onSelect = { outcome = it; error = null },
        )
        MetaText(outcome.hint, maxLines = 2)

        FieldLabel("Accuracy")
        ChoiceChips(options = AccuracyFinding.entries, selected = accuracy, label = { it.label }, onSelect = { accuracy = it; error = null })

        FieldLabel("Research depth")
        ChoiceChips(options = ResearchDepth.entries, selected = depth, label = { it.label }, onSelect = { depth = it; error = null })

        FieldLabel("Integrity")
        ChoiceChips(
            options = listOf(false, true),
            selected = concern,
            label = { if (it) "Integrity concern" else "No concern" },
            onSelect = { concern = it },
        )
        MetaText("Flag work that misrepresents a source, or spam. It lowers their integrity score sharply.", maxLines = 3)

        KeptTextField(
            value = reason,
            onValueChange = { reason = it.take(500); error = null },
            label = "Reason (public)",
            placeholder = "What you checked and why",
            singleLine = false,
            minLines = 2,
        )
        FormError(error)
        PrimaryButton(
            text = if (saving) "Saving…" else if (outcome.points > 0) "Accept · +${outcome.points} points" else "Save decision",
            loading = saving,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val a = accuracy
                val d = depth
                error = when {
                    a == null -> "Choose an accuracy finding."
                    d == null -> "Choose a research depth."
                    outcome.accepted && a == AccuracyFinding.INACCURATE -> "Inaccurate work can't be accepted."
                    reason.trim().length < 10 -> "Write a reason of at least 10 characters."
                    else -> null
                }
                if (error == null && a != null && d != null) {
                    scope.launch {
                        saving = true
                        val ok = onSubmit(outcome, a, d, concern, reason.trim())
                        saving = false
                        if (ok) onDismiss()
                    }
                }
            },
        )
        MetaText(POINTS_RULE, maxLines = 3)
        if (onRemove != null) {
            Hairline()
            TextAction(
                text = "Remove from view",
                icon = KeptIcon.TRASH,
                color = KeptColors.ErrorRed,
                onClick = {
                    error = if (reason.trim().length < 10) "To remove it, write a reason of at least 10 characters." else null
                    if (error == null) confirmRemove = true
                },
            )
            MetaText("For spam, abuse or posts that break the rules. Your reason is public.", maxLines = 3)
        }
    }
    if (confirmRemove && onRemove != null) {
        ConfirmDialog(
            title = "Remove this for everyone?",
            text = "It leaves the story. The Kept Archive keeps a marker with the date and your reason, " +
                "but not what it said. This can't be undone.",
            confirmLabel = "Remove",
            onConfirm = {
                confirmRemove = false
                onRemove(reason.trim())
                onDismiss()
            },
            onDismiss = { confirmRemove = false },
        )
    }
}
