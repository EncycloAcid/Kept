package com.kept.civic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.Blindspots
import com.kept.civic.data.CoverageAnalysis
import com.kept.civic.data.DimensionResult
import com.kept.civic.data.OutletDirectory
import com.kept.civic.data.Perspective
import com.kept.civic.data.SourceAssessment
import com.kept.civic.data.StorySource
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.SourceRating
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

/** Colors for outlet perspective only. Ratings use neutral shades, so no color reads as "good" or "bad". */
fun Perspective.color(): Color = when (this) {
    Perspective.LEFT -> Color(0xFF4F8EF7)
    Perspective.CENTER -> Color(0xFFD9DCE3)
    Perspective.RIGHT -> Color(0xFFEF5B5B)
    Perspective.OFFICIAL -> Color(0xFFB39DFF)
    Perspective.INDEPENDENT -> Color(0xFF4FD1C5)
    Perspective.NOT_RATED -> Color(0xFF5A606B)
}

@Composable
fun PerspectiveTag(perspective: Perspective, count: Int? = null, muted: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (muted) KeptColors.InkMuted else perspective.color()),
        )
        Text(
            text = if (count != null) "${perspective.countLabel} $count" else perspective.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (muted) KeptColors.InkMuted else KeptColors.InkPrimary,
        )
    }
}

@Composable
private fun PerspectiveBar(counts: Map<Perspective, Int>) {
    val shown = Perspective.entries.filter { (counts[it] ?: 0) > 0 }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        shown.forEach { p ->
            Box(
                Modifier
                    .weight((counts[p] ?: 0).toFloat())
                    .fillMaxHeight()
                    .background(p.color()),
            )
        }
    }
}

/** "Kept Perspective": how many of a story's sources come from each kind of outlet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeptPerspectiveCard(counts: Map<Perspective, Int>, onOpen: (() -> Unit)? = null) {
    KeptCard(onClick = onOpen, spacing = KeptSpace.m) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Kept Perspective", style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
                MetaText("Explore how different sources report the same promise.", maxLines = 2)
            }
            if (onOpen != null) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "See sources", tint = KeptColors.InkMuted)
            }
        }
        PerspectiveBar(counts)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Perspective.counted.forEach { p -> PerspectiveTag(p, counts[p] ?: 0, muted = (counts[p] ?: 0) == 0) }
            val notRated = counts[Perspective.NOT_RATED] ?: 0
            if (notRated > 0) PerspectiveTag(Perspective.NOT_RATED, notRated)
        }
    }
}

@Composable
private fun Bullet(text: String, color: Color = KeptColors.InkSecondary) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(KeptColors.InkMuted),
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
fun CoverageObservationsCard(notes: List<String>) {
    KeptCard {
        Text("Coverage observations", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        notes.forEach { Bullet(it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlindspotsCard(blindspots: Blindspots) {
    KeptCard(spacing = KeptSpace.m) {
        Text("Blindspots", style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)

        BlindspotGroup("Covering this story") {
            if (blindspots.covering.isEmpty()) {
                MetaText("No rated or official sources yet.")
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    blindspots.covering.forEach { (p, n) -> PerspectiveTag(p, n) }
                }
            }
        }
        if (blindspots.missing.isNotEmpty()) {
            BlindspotGroup("Little or no coverage") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    blindspots.missing.forEach { PerspectiveTag(it, muted = true) }
                }
            }
        }
        if (blindspots.disputed.isNotEmpty()) {
            BlindspotGroup("Disputed") { blindspots.disputed.forEach { Bullet(it) } }
        }
        if (blindspots.sharedOrigins.isNotEmpty()) {
            BlindspotGroup("Same original report") {
                blindspots.sharedOrigins.forEach { origin ->
                    Bullet("${origin.sources.size} sources trace back to ${origin.originLabel}")
                }
            }
        }
        if (blindspots.missingInfo.isNotEmpty()) {
            BlindspotGroup("Missing") { blindspots.missingInfo.forEach { Bullet(it) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(16.dp).padding(top = 1.dp))
            MetaText(CoverageAnalysis.NOT_SUPPRESSION, maxLines = 4)
        }
    }
}

@Composable
private fun BlindspotGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = KeptColors.InkMuted)
        content()
    }
}

private fun SourceAssessment.summary(): String {
    if (raters == 0) return "No ratings yet"
    val accuracy = result(RatingDimension.ACCURACY)
    val lead = accuracy.leading
    val who = if (raters == 1) "1 rating" else "$raters ratings"
    return if (lead == null) who else "$who · ${accuracy.percent(lead)}% ${lead.label.lowercase()}"
}

@Composable
fun SourceRow(source: StorySource, assessment: SourceAssessment, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = KeptSpace.l, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(source.outlet.perspective.color()))
                Text(
                    text = source.outlet.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                MetaText(source.outlet.perspective.label)
            }
            Text(
                text = source.title,
                style = MaterialTheme.typography.bodySmall,
                color = KeptColors.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            MetaText("${source.usedFor} · ${assessment.summary()}")
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted)
    }
}

/**
 * The Sources tab: Kept Perspective, coverage notes, Blindspots and every source in the story.
 * Each source opens [onOpenSource] (the source sheet) for its identity and community ratings.
 */
@Composable
fun SourcesTabContent(
    sources: List<StorySource>,
    assessments: Map<String, SourceAssessment>,
    observations: List<String>,
    blindspots: Blindspots,
    onOpenSource: (StorySource) -> Unit,
) {
    val counts = remember(sources) { CoverageAnalysis.perspectiveCounts(sources) }
    var filter by remember(sources) { mutableStateOf<Perspective?>(null) }

    KeptPerspectiveCard(counts)
    CoverageObservationsCard(observations)
    BlindspotsCard(blindspots)

    Spacer(Modifier.height(KeptSpace.s))
    SectionHeader("All sources")
    val present = Perspective.entries.filter { (counts[it] ?: 0) > 0 }
    if (present.size > 1) {
        ChoiceChips(
            options = listOf<Perspective?>(null) + present,
            selected = filter,
            label = { it?.label ?: "All ${sources.size}" },
            onSelect = { filter = it },
            leading = { p ->
                if (p != null) Box(Modifier.size(8.dp).clip(CircleShape).background(p.color()))
            },
        )
    }
    val shown = sources.filter { filter == null || it.outlet.perspective == filter }
    KeptCard(padding = 0.dp, spacing = 0.dp) {
        shown.forEachIndexed { idx, source ->
            if (idx > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
            SourceRow(source, assessments[source.key] ?: SourceAssessment.EMPTY) { onOpenSource(source) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(16.dp).padding(top = 1.dp))
        MetaText("How labels work: ${OutletDirectory.METHOD_SUMMARY}", maxLines = 8)
    }
}

/** Neutral stacked bar: brightest for the first answer, dimmer for the others. */
@Composable
private fun AssessmentBar(result: DimensionResult) {
    val shades = listOf(KeptColors.InkPrimary, KeptColors.InkSecondary.copy(alpha = 0.7f), KeptColors.InkMuted.copy(alpha = 0.6f))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        result.counts.forEachIndexed { i, (_, n) ->
            if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(shades[i.coerceAtMost(2)]))
        }
    }
}

@Composable
private fun Panel(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, KeptColors.HairlineStrong),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(KeptSpace.l), verticalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                if (subtitle != null) MetaText(subtitle, maxLines = 3)
            }
            content()
        }
    }
}

@Composable
private fun IdentityRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkMuted, modifier = Modifier.width(96.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

/**
 * One source, two separate panels: what the outlet is (identity) and what people think of this
 * source (community assessment). The identity never feeds the assessment.
 */
@Composable
fun SourceSheet(
    source: StorySource,
    assessment: SourceAssessment,
    mine: SourceRating?,
    isSignedIn: Boolean,
    onRate: (RatingDimension, String) -> Unit,
    onSaveOrigin: suspend (String) -> Boolean,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    KeptSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MetaText("${source.outlet.name} · ${source.usedFor}")
            Text(source.title, style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        PrimaryButton(
            text = "Open article",
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = { onOpenUrl(source.url) },
            modifier = Modifier.fillMaxWidth(),
        )

        Panel("Source identity", "About the outlet, not this article") {
            IdentityRow("Perspective") { PerspectiveTag(source.outlet.perspective) }
            IdentityRow("Type") {
                Text(source.outlet.type.label, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkPrimary)
            }
            IdentityRow("Website") {
                Text(source.domain, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MetaText(source.outlet.basis, maxLines = 4)
            MetaText(OutletDirectory.NOT_A_SCORE, maxLines = 4)
        }

        Panel(
            "Community assessment",
            when (assessment.raters) {
                0 -> "No ratings yet."
                1 -> "1 person rated this source."
                else -> "${assessment.raters} people rated this source."
            },
        ) {
            RatingDimension.entries.forEach { d ->
                val result = assessment.result(d)
                val lead = result.leading
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.title, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary)
                            MetaText(d.question)
                        }
                        if (lead != null) {
                            Text(
                                "${result.percent(lead)}% ${lead.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = KeptColors.InkSecondary,
                            )
                        }
                    }
                    if (result.total > 0) {
                        AssessmentBar(result)
                        MetaText(result.counts.joinToString(" · ") { (c, _) -> "${result.percent(c)}% ${c.label}" }, maxLines = 2)
                    }
                    ChoiceChips(
                        options = d.choices,
                        selected = mine?.valueFor(d)?.let { d.choiceFor(it) },
                        label = { it.label },
                        onSelect = { onRate(d, it.value) },
                    )
                }
            }
            MetaText(
                if (isSignedIn) {
                    "One rating per person, and you can change it any time. Tap an answer again to clear it."
                } else {
                    "Sign in to rate. One rating per person."
                },
                maxLines = 3,
            )
        }

        OriginPanel(assessment = assessment, mine = mine, onSave = onSaveOrigin, onOpenUrl = onOpenUrl)
    }
}

@Composable
private fun OriginPanel(
    assessment: SourceAssessment,
    mine: SourceRating?,
    onSave: suspend (String) -> Boolean,
    onOpenUrl: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var url by remember(mine?.basedOnUrl) { mutableStateOf(mine?.basedOnUrl.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    val check = if (url.isBlank()) null else validateSourceUrl(url)

    Panel("Based on another report?", "Note when a source repeats someone else's reporting, so Blindspots can show shared origins.") {
        val top = assessment.basedOn.firstOrNull()
        if (top != null) {
            val outlet = OutletDirectory.identify(top.first)
            MetaText(if (top.second == 1) "1 person says it's based on:" else "${top.second} people say it's based on:")
            SourceLink(domain = outlet.name, title = OutletDirectory.hostOf(top.first), onClick = { onOpenUrl(top.first) })
        }
        if (!editing) {
            TextAction(
                text = if (mine?.basedOnUrl.isNullOrBlank()) "Add the original report" else "Change your answer",
                onClick = { editing = true },
            )
        } else {
            KeptTextField(
                value = url,
                onValueChange = { url = it },
                label = "Link to the original report",
                keyboardType = KeyboardType.Uri,
            )
            UrlHint(check)
            Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                PrimaryButton(
                    text = if (url.isBlank()) "Remove" else "Save",
                    loading = saving,
                    enabled = check is UrlValidation.Valid || (url.isBlank() && !mine?.basedOnUrl.isNullOrBlank()),
                    onClick = {
                        val value = (check as? UrlValidation.Valid)?.url ?: ""
                        scope.launch {
                            saving = true
                            if (onSave(value)) editing = false
                            saving = false
                        }
                    },
                )
                SecondaryButton(text = "Cancel", onClick = { editing = false; url = mine?.basedOnUrl.orEmpty() })
            }
        }
    }
}
