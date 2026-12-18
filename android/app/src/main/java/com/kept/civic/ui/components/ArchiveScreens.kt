package com.kept.civic.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kept.civic.data.ArchiveEntry
import com.kept.civic.data.ArchiveKind
import com.kept.civic.data.KeptArchive
import com.kept.civic.data.PromiseArchiveRecord
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import com.kept.civic.ui.theme.dotColor
import kotlin.math.ceil

// One hue for the year chart: blue, so it never reads as a promise status (green is "Kept").
// Checked on the card surface (#15171B): 3:1 or better. Other years go grey when one is picked.
private val ArchiveBlue = Color(0xFF519CED)
private val ArchiveGrey = Color(0xFF4A505A)

/**
 * The Kept Archive: everything ever documented on Kept, removed items included, searchable by
 * words, kind and year.
 */
@Composable
fun ArchiveScreen(
    entries: List<ArchiveEntry>,
    onBack: () -> Unit,
    onOpenRecord: (promiseId: String) -> Unit,
    onOpenSource: (String) -> Unit,
    initialQuery: String = "",
    initialYear: Int? = null,
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var kindIndex by rememberSaveable { mutableStateOf(0) }
    var year by rememberSaveable { mutableStateOf(initialYear) }
    val kinds = ArchiveKind.entries
    val kind = kinds.getOrNull(kindIndex - 1)

    val matching = remember(entries, query) { KeptArchive.search(entries, query) }
    val kindCounts = remember(matching, year) {
        KeptArchive.kindCounts(if (year == null) matching else matching.filter { it.year == year })
    }
    val forChart = remember(matching, kind) { if (kind == null) matching else matching.filter { it.kind == kind } }
    val years = remember(forChart) { KeptArchive.yearCounts(forChart) }
    val results = remember(forChart, year) { if (year == null) forChart else forChart.filter { it.year == year } }
    val groups = remember(results) { results.groupBy { it.year } }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenPage(onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = navBottom + KeptSpace.xxl),
        ) {
            item(key = "top") {
                PageTopBar(onBack = onBack)
                Column(
                    modifier = Modifier.padding(horizontal = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.s),
                ) {
                    Text("Kept Archive", style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                    Text(
                        "Every promise, statement, status change and correction, kept and searchable. " +
                            "Nothing here is deleted: removed items stay, marked as removed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeptColors.InkSecondary,
                    )
                    Spacer(Modifier.height(KeptSpace.xs))
                    KeptTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = "Search the archive",
                        placeholder = "A name, place, year or topic",
                        leadingIcon = Icons.Rounded.Search,
                    )
                }
            }
            item(key = "filters") {
                Spacer(Modifier.height(KeptSpace.m))
                PillTabs(
                    labels = listOf("All ${kindCounts.values.sum()}") +
                        kinds.map { k -> "${k.label} ${kindCounts[k] ?: 0}" },
                    selectedIndex = kindIndex,
                    onSelect = { kindIndex = it },
                )
            }
            if (years.isNotEmpty()) {
                item(key = "chart") {
                    ArchiveYearChart(
                        counts = years,
                        selectedYear = year,
                        onSelect = { year = it },
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m),
                    )
                }
            }
            if (results.isEmpty()) {
                item(key = "empty") {
                    EmptyNote(
                        if (query.isBlank()) "Nothing here yet." else "Nothing in the archive matches \u201c${query.trim()}\u201d.",
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.l),
                    )
                }
            }
            groups.forEach { (groupYear, list) ->
                item(key = "year-$groupYear") {
                    YearHeader(groupYear, list.size)
                }
                items(list, key = { it.id }) { entry ->
                    ArchiveEntryRow(
                        entry = entry,
                        onClick = {
                            when {
                                entry.promiseId.isNotBlank() && entry.promiseTitle.isNotBlank() -> onOpenRecord(entry.promiseId)
                                entry.sourceUrl.isNotBlank() -> onOpenSource(entry.sourceUrl)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun YearHeader(year: Int?, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KeptColors.Canvas)
            .padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.l, bottom = KeptSpace.xs),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.s),
    ) {
        Text(year?.toString() ?: "Undated", style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary)
        MetaText(if (count == 1) "1 entry" else "$count entries", modifier = Modifier.padding(bottom = 3.dp))
    }
}

/** One archived item: what it is and when, what it says, and the promise it belongs to. */
@Composable
private fun ArchiveEntryRow(entry: ArchiveEntry, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
            KindDot(entry)
            MetaText("${entry.label} · ${entry.dateLabel}", modifier = Modifier.weight(1f), maxLines = 1)
            if (entry.isRemoved) RemovedTag()
        }
        Text(
            entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (entry.isRemoved) KeptColors.InkSecondary else KeptColors.InkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (entry.detail.isNotBlank() && entry.detail != entry.title) {
            Text(
                entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = KeptColors.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val context = listOfNotNull(
            entry.promiseTitle.takeIf { it.isNotBlank() && entry.kind != ArchiveKind.PROMISE },
            entry.person.takeIf { it.isNotBlank() && entry.kind == ArchiveKind.PROMISE }?.let { p ->
                listOf(p, entry.place).filter { it.isNotBlank() }.joinToString(" · ")
            },
            entry.person.takeIf { it.isNotBlank() && entry.promiseTitle.isBlank() },
        ).firstOrNull()
        if (context != null) MetaText(context, maxLines = 1)
    }
}

@Composable
private fun KindDot(entry: ArchiveEntry) {
    val color = when {
        entry.status != null -> entry.status.dotColor()
        entry.kind == ArchiveKind.CORRECTION -> KeptColors.ProgressDot
        else -> KeptColors.InkMuted
    }
    Box(Modifier.size(8.dp).clip(CircleShape).background(if (entry.isRemoved) KeptColors.InkMuted else color))
}

@Composable
private fun RemovedTag() {
    Text(
        "Removed",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = KeptColors.InkSecondary,
        modifier = Modifier
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * How many entries each year holds, as columns of fragments: one block per entry while the
 * counts are small, one solid column once they're too many to count by eye. Tap a year to
 * filter; tap it again to clear. One hue; the picked year stays blue and the others go grey.
 */
@Composable
fun ArchiveYearChart(
    counts: List<Pair<Int, Int>>,
    selectedYear: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byYear = counts.toMap()
    val first = counts.first().first
    val last = counts.last().first
    val years = (first..last).toList()
    val max = counts.maxOf { it.second }.coerceAtLeast(1)
    val total = counts.sumOf { it.second }
    val plotHeight = 88.dp

    KeptCard(modifier = modifier, padding = KeptSpace.l, spacing = KeptSpace.m) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val picked = selectedYear?.let { byYear[it] ?: 0 }
                Text(
                    if (selectedYear != null) "$selectedYear" else if (first == last) "$first" else "$first–$last",
                    style = MaterialTheme.typography.titleMedium,
                    color = KeptColors.InkPrimary,
                )
                MetaText(
                    when {
                        selectedYear != null -> "${entriesLabel(picked ?: 0)} · tap again to see every year"
                        else -> "${entriesLabel(total)} by year · tap a year"
                    },
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Room at both ends so the first and last year labels aren't cut off.
            val edge = 14.dp
            val slot: Dp = maxOf(22.dp, (maxWidth - edge * 2) / years.size)
            val scroll = rememberScrollState()
            // Start at the newest years.
            LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            val labelled = remember(years, selectedYear, slot) { labelledYears(years, selectedYear, slot) }
            Column(Modifier.horizontalScroll(scroll).padding(horizontal = edge)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    years.forEach { y ->
                        val n = byYear[y] ?: 0
                        val emphasised = selectedYear == null || selectedYear == y
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(slot)
                                .clickable { onSelect(if (selectedYear == y) null else y) }
                                .semantics { contentDescription = "$y: ${entriesLabel(n)}" },
                        ) {
                            YearColumn(
                                count = n,
                                max = max,
                                color = if (emphasised) ArchiveBlue else ArchiveGrey,
                                width = minOf(slot - 6.dp, 16.dp),
                                height = plotHeight,
                            )
                            Box(Modifier.fillMaxWidth().height(1.dp).background(KeptColors.HairlineStrong))
                            Box(Modifier.height(20.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                if (y in labelled) {
                                    Text(
                                        y.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (y == selectedYear) KeptColors.InkPrimary else KeptColors.InkMuted,
                                        fontWeight = if (y == selectedYear) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(unbounded = true),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A year's column: stacked blocks (one per entry, 2dp apart) or, past 14, one solid column. */
@Composable
private fun YearColumn(count: Int, max: Int, color: Color, width: Dp, height: Dp) {
    Canvas(Modifier.width(width).height(height)) {
        if (count <= 0) return@Canvas
        val gap = 2.dp.toPx()
        val radius = 4.dp.toPx()
        val full = size.height
        if (max <= 14) {
            val block = (full - gap * (max - 1)) / max
            for (i in 0 until count) {
                val bottom = full - i * (block + gap)
                val top = bottom - block
                val isTop = i == count - 1
                drawPath(
                    Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = 0f, top = top, right = size.width, bottom = bottom,
                                topLeftCornerRadius = CornerRadius(if (isTop) radius else 1.5f),
                                topRightCornerRadius = CornerRadius(if (isTop) radius else 1.5f),
                                bottomLeftCornerRadius = CornerRadius(1.5f),
                                bottomRightCornerRadius = CornerRadius(1.5f),
                            ),
                        )
                    },
                    color,
                )
            }
        } else {
            val h = (full * count / max).coerceAtLeast(2.dp.toPx())
            drawPath(
                Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f, top = full - h, right = size.width, bottom = full,
                            topLeftCornerRadius = CornerRadius(radius),
                            topRightCornerRadius = CornerRadius(radius),
                        ),
                    )
                },
                color,
            )
        }
    }
}

/** Which year labels to show so none overlap: the picked year, the ends, then round years. */
private fun labelledYears(years: List<Int>, selected: Int?, slot: Dp): Set<Int> {
    val minGap = ceil(40f / slot.value).toInt().coerceAtLeast(1)
    val priority = listOfNotNull(selected, years.last(), years.first()) +
        years.filter { it % 5 == 0 }.reversed() +
        years.reversed()
    val index = years.withIndex().associate { it.value to it.index }
    val chosen = mutableListOf<Int>()
    priority.distinct().forEach { y ->
        val i = index[y] ?: return@forEach
        if (chosen.none { kotlin.math.abs(index.getValue(it) - i) < minGap }) chosen += y
    }
    return chosen.toSet()
}

private fun entriesLabel(n: Int) = if (n == 1) "1 entry" else "$n entries"

// ---------------------------------------------------------------------------------------------
// One promise, then and now
// ---------------------------------------------------------------------------------------------

/**
 * A promise's archive record: what was promised and said at the time, every development since
 * (removed ones included and marked), and where it stands today.
 */
@Composable
fun ArchiveRecordScreen(
    record: PromiseArchiveRecord,
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenStory: (() -> Unit)?,
) {
    val promise = record.promise
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    FullScreenPage(onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = navBottom + KeptSpace.xxl),
            verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
        ) {
            item(key = "top") {
                PageTopBar(onBack = onBack, title = "Archive record")
                Column(
                    modifier = Modifier.padding(horizontal = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MetaText(
                        listOf(promise.person, promise.place).filter { it.isNotBlank() }.joinToString(" · "),
                        maxLines = 2,
                    )
                    Text(promise.title, style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                    if (promise.isRemoved) RemovalNote(promise)
                }
            }

            item(key = "then") {
                Column(Modifier.padding(horizontal = KeptSpace.screen), verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                    SectionHeader(
                        record.originalStatements.firstOrNull()?.let { "Then \u00b7 ${it.dateLabel}" } ?: "Then",
                    )
                    KeptCard(spacing = KeptSpace.m) {
                        if (record.originalStatements.isEmpty()) {
                            MetaText(
                                "As posted to Kept, ${formatShortDate(promise.addedAt)}. " +
                                    "No original statement is documented yet.",
                                maxLines = 3,
                            )
                            Text(promise.detail, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
                            if (promise.sourceUrl.isNotBlank()) {
                                SourceLink(promise.sourceDomain, promise.sourceTitle, onClick = { onOpenSource(promise.sourceUrl) })
                            }
                        } else {
                            record.originalStatements.forEachIndexed { i, s ->
                                if (i > 0) Hairline()
                                QuoteBlock(s, onOpenSource)
                            }
                        }
                        promise.status?.let { st ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                                MetaText("Status when posted", modifier = Modifier.weight(1f))
                                StatusBadge(st)
                            }
                        }
                    }
                }
            }

            item(key = "since") {
                Column(Modifier.padding(horizontal = KeptSpace.screen), verticalArrangement = Arrangement.spacedBy(KeptSpace.xs)) {
                    SectionHeader("Everything documented")
                    MetaText(
                        when (val n = record.developments.size) {
                            0 -> "Nothing documented yet."
                            1 -> "1 documented development, oldest first."
                            else -> "$n documented developments, oldest first."
                        },
                    )
                }
            }
            items(record.developments, key = { it.id }) { entry ->
                ArchiveTimelineRow(
                    entry = entry,
                    isLast = entry == record.developments.last(),
                    onOpenSource = onOpenSource,
                    modifier = Modifier.padding(horizontal = KeptSpace.screen),
                )
            }

            item(key = "now") {
                Column(Modifier.padding(horizontal = KeptSpace.screen), verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                    SectionHeader("Today")
                    KeptCard(spacing = KeptSpace.m) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                            Column(Modifier.weight(1f)) {
                                Text("Status now", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                                MetaText(
                                    if (record.sourceCount == 1) "Backed by 1 source" else "Backed by ${record.sourceCount} sources",
                                )
                            }
                            StatusBadge(record.statusNow)
                        }
                        record.latestEvidence?.let { e ->
                            Hairline()
                            MetaText("Latest evidence \u00b7 ${e.label} \u00b7 ${e.dateLabel}", maxLines = 1)
                            Text(e.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                            if (e.detail.isNotBlank() && e.detail != e.title) {
                                Text(e.detail, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                            SourceLink(e.sourceDomain, e.sourceTitle, onClick = { onOpenSource(e.sourceUrl) })
                        }
                    }
                    if (onOpenStory != null) {
                        NavRow(
                            icon = Icons.Outlined.AutoStories,
                            title = "Open the full story",
                            subtitle = "People, money, evidence and discussion",
                            onClick = onOpenStory,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteBlock(entry: ArchiveEntry, onOpenSource: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MetaText("${entry.label} \u00b7 ${entry.dateLabel}", maxLines = 1)
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
            Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(KeptColors.HairlineStrong))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                if (entry.detail.isNotBlank() && entry.detail != entry.title) {
                    Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary)
                }
            }
        }
        if (entry.isRemoved) RemovalNote(entry)
        if (entry.sourceUrl.isNotBlank()) {
            SourceLink(entry.sourceDomain, entry.sourceTitle, onClick = { onOpenSource(entry.sourceUrl) })
        }
    }
}

/** One development on the record's rail, with removal and earlier versions when there are any. */
@Composable
private fun ArchiveTimelineRow(
    entry: ArchiveEntry,
    isLast: Boolean,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showVersions by remember(entry.id) { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(12.dp).fillMaxHeight(),
        ) {
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            entry.isRemoved -> KeptColors.InkMuted
                            entry.status != null -> entry.status.dotColor()
                            entry.kind == ArchiveKind.CORRECTION -> KeptColors.ProgressDot
                            else -> KeptColors.InkSecondary
                        },
                    ),
            )
            if (!isLast) {
                Box(Modifier.padding(top = 4.dp).width(2.dp).weight(1f).background(KeptColors.HairlineStrong))
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else KeptSpace.l),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                MetaText("${entry.label} \u00b7 ${entry.dateLabel}", modifier = Modifier.weight(1f))
                if (entry.isRemoved) RemovedTag()
            }
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (entry.isRemoved) KeptColors.InkSecondary else KeptColors.InkPrimary,
            )
            if (entry.detail.isNotBlank() && entry.detail != entry.title) {
                Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 6, overflow = TextOverflow.Ellipsis)
            }
            if (entry.isRemoved) RemovalNote(entry)
            if (entry.previousVersions.isNotEmpty()) {
                TextAction(
                    text = if (showVersions) "Hide earlier versions" else
                        if (entry.previousVersions.size == 1) "1 earlier version" else "${entry.previousVersions.size} earlier versions",
                    onClick = { showVersions = !showVersions },
                    icon = Icons.Outlined.History,
                )
                if (showVersions) {
                    entry.previousVersions.asReversed().forEachIndexed { i, v ->
                        val number = entry.previousVersions.size - i
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KeptColors.SurfaceElevated)
                                .padding(KeptSpace.m),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            MetaText("Version $number \u00b7 until ${formatShortDate(v.savedAt).ifBlank { "later revision" }}")
                            Text(v.title, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary)
                            Text(v.body, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary)
                            if (v.sourceUrl.isNotBlank()) SourceLink(v.sourceDomain, v.sourceTitle, onClick = { onOpenSource(v.sourceUrl) })
                        }
                    }
                }
            }
            if (entry.sourceUrl.isNotBlank()) {
                SourceLink(entry.sourceDomain, entry.sourceTitle, onClick = { onOpenSource(entry.sourceUrl) })
            }
            MetaText("Added by ${entry.addedBy.ifBlank { "Kept" }} \u00b7 ${formatShortDate(entry.addedAt)}", maxLines = 1)
        }
    }
}

/** When and by whom something was removed, and why. */
@Composable
private fun RemovalNote(entry: ArchiveEntry) {
    val removal = entry.removal ?: return
    val who = if (entry.removedByModerator) "a moderator" else "the person who added it"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KeptColors.SurfaceElevated)
            .padding(horizontal = KeptSpace.m, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "Removed ${formatShortDate(removal.at)} by $who",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = KeptColors.InkPrimary,
        )
        Text(
            if (removal.reason.isNotBlank()) "Reason: ${removal.reason}" else "No reason given.",
            style = MaterialTheme.typography.bodySmall,
            color = KeptColors.InkSecondary,
        )
    }
}
