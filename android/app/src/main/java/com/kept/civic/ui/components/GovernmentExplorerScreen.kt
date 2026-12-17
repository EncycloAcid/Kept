package com.kept.civic.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.GeoDirectory
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GeoDiscoveryResult
import com.kept.civic.model.GeoPoliticianHit
import com.kept.civic.model.GeoProjectHit
import com.kept.civic.model.GeoRegionNode
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.formatCompactUsd
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlin.math.hypot

private enum class GeoResultTab(val label: String) {
    PEOPLE("People"),
    PROMISES("Promises"),
    PROJECTS("Projects"),
    STORIES("Stories"),
}

/** Explore by place: pick a spot on the map or drill down, then see who and what is tracked there. */
@Composable
fun GovernmentExplorerScreen(
    selection: GeoSelection,
    discovery: GeoDiscoveryResult,
    effectiveStatusFor: (CivicPromise) -> PromiseStatus,
    promiseCountFor: (GeoSelection) -> Int,
    onSelectionChange: (GeoSelection) -> Unit,
    onBack: () -> Unit,
    onOpenPoliticianProfile: (actorName: String) -> Unit,
    onOpenPromiseStory: (promiseId: String) -> Unit,
) {
    var tab by remember { mutableStateOf(GeoResultTab.PROMISES) }
    var query by remember { mutableStateOf("") }
    val activeRegions = remember(selection) { GeoDirectory.activeRegionsFor(selection) }
    val searchHits = remember(query) { GeoDirectory.searchRegions(query) }

    fun selectRegion(node: GeoRegionNode, district: String? = null) {
        query = ""
        onSelectionChange(GeoSelection(node.country, node.state, node.county, node.city, district))
    }

    FullScreenPage(onBack = onBack) {
        Column(Modifier.fillMaxSize()) {
            PageTopBar(onBack = onBack, title = "Explore", modifier = Modifier.statusBarsPadding())
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item(key = "search") {
                    Column(
                        modifier = Modifier.padding(horizontal = KeptSpace.screen),
                        verticalArrangement = Arrangement.spacedBy(KeptSpace.s),
                    ) {
                        KeptTextField(
                            value = query,
                            onValueChange = { if (it.length <= 60) query = it },
                            label = "Search a city, state or district",
                            leadingIcon = Icons.Outlined.Search,
                        )
                        if (query.isNotBlank()) {
                            if (searchHits.isEmpty()) {
                                EmptyNote("No match. Try Boston, Austin, California or Paris.")
                            }
                            searchHits.forEach { node ->
                                val district = node.districts.firstOrNull { it.lowercase().contains(query.trim().lowercase()) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectRegion(node, district) }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
                                ) {
                                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (district != null) "${node.city} · $district" else "${node.city}, ${node.state}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KeptColors.InkPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "map") {
                    GeoMap(
                        regions = GeoDirectory.regions,
                        activeRegionIds = activeRegions.map { it.id }.toSet(),
                        selection = selection,
                        onSelectRegion = { selectRegion(it) },
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.l),
                    )
                }
                item(key = "place") {
                    PlacePicker(
                        selection = selection,
                        promiseCountFor = promiseCountFor,
                        onSelectionChange = onSelectionChange,
                        summary = activeRegions.singleOrNull()?.governmentSummary,
                        modifier = Modifier.padding(horizontal = KeptSpace.screen),
                    )
                }
                item(key = "tabs") {
                    PillTabs(
                        labels = GeoResultTab.entries.map { t ->
                            val n = when (t) {
                                GeoResultTab.PEOPLE -> discovery.politicians.size
                                GeoResultTab.PROMISES -> discovery.promises.size
                                GeoResultTab.PROJECTS -> discovery.projects.size
                                GeoResultTab.STORIES -> discovery.stories.size
                            }
                            "${t.label} $n"
                        },
                        selectedIndex = tab.ordinal,
                        onSelect = { tab = GeoResultTab.entries[it] },
                        modifier = Modifier.padding(top = KeptSpace.xl, bottom = KeptSpace.s),
                    )
                }
                item(key = "results-${tab.name}") {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = KeptSpace.screen)
                            .padding(top = KeptSpace.s, bottom = KeptSpace.xxl)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(KeptSpace.s),
                    ) {
                        when (tab) {
                            GeoResultTab.PEOPLE ->
                                if (discovery.politicians.isEmpty()) EmptyNote("No one tracked here yet.")
                                else discovery.politicians.forEach { PersonResult(it) { onOpenPoliticianProfile(it.actorName) } }

                            GeoResultTab.PROMISES ->
                                if (discovery.promises.isEmpty()) EmptyNote("No promises tracked here yet.")
                                else discovery.promises.forEach { p ->
                                    PromiseResult(p, effectiveStatusFor(p), p.officialName) { onOpenPromiseStory(p.id) }
                                }

                            GeoResultTab.PROJECTS ->
                                if (discovery.projects.isEmpty()) EmptyNote("No budgets or projects tracked here yet.")
                                else discovery.projects.forEach { ProjectResult(it) { onOpenPromiseStory(it.promise.id) } }

                            GeoResultTab.STORIES ->
                                if (discovery.stories.isEmpty()) EmptyNote("No stories here yet.")
                                else discovery.stories.forEach { s ->
                                    PromiseResult(
                                        s.promise,
                                        s.effectiveStatus,
                                        "${s.actorCount} involved · ${s.eventCount} steps",
                                    ) { onOpenPromiseStory(s.promise.id) }
                                }
                        }
                    }
                }
            }
        }
    }
}

/** Breadcrumb of the chosen place, plus the options for the next level down. */
@Composable
private fun PlacePicker(
    selection: GeoSelection,
    promiseCountFor: (GeoSelection) -> Int,
    onSelectionChange: (GeoSelection) -> Unit,
    summary: String?,
    modifier: Modifier = Modifier,
) {
    val crumbs = listOfNotNull(
        selection.country?.let { it to GeoSelection(country = it) },
        selection.state?.let { it to GeoSelection(selection.country, it) },
        selection.county?.let { it to GeoSelection(selection.country, selection.state, it) },
        selection.city?.let { it to GeoSelection(selection.country, selection.state, selection.county, it) },
        selection.district?.let { it to selection },
    )
    val (nextLabel, options, pick) = when {
        selection.country == null -> Triple("Country", GeoDirectory.countries()) { v: String -> GeoSelection(country = v) }
        selection.state == null -> Triple("State or region", GeoDirectory.statesFor(selection.country)) { v: String -> autoFill(selection.copy(state = v)) }
        selection.county == null -> Triple("County", GeoDirectory.countiesFor(selection.country, selection.state)) { v: String -> autoFill(selection.copy(county = v)) }
        selection.city == null -> Triple("City", GeoDirectory.citiesFor(selection.country, selection.state, selection.county)) { v: String -> selection.copy(city = v) }
        selection.district == null -> Triple("District", GeoDirectory.districtsFor(selection)) { v: String -> selection.copy(district = v) }
        else -> Triple(null, emptyList()) { _: String -> selection }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Everywhere",
                style = MaterialTheme.typography.titleMedium,
                color = if (crumbs.isEmpty()) KeptColors.InkPrimary else KeptColors.InkMuted,
                modifier = Modifier.clickable { onSelectionChange(GeoSelection()) },
            )
            crumbs.forEachIndexed { idx, (label, target) ->
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (idx == crumbs.lastIndex) KeptColors.InkPrimary else KeptColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable { onSelectionChange(target) },
                )
            }
        }
        if (summary != null) MetaText(summary, maxLines = 3)
        if (nextLabel != null && options.isNotEmpty()) {
            FieldLabel(nextLabel)
            ChoiceChips(
                options = options,
                selected = null,
                label = { opt ->
                    val count = if (selection.country == null) promiseCountFor(GeoSelection(country = opt)) else null
                    if (count != null && count > 0) "$opt  $count" else opt
                },
                onSelect = { onSelectionChange(pick(it)) },
            )
        }
    }
}

/** Skips a level when it only has one choice. */
private fun autoFill(sel: GeoSelection): GeoSelection {
    var next = sel
    if (next.county == null) {
        GeoDirectory.countiesFor(next.country, next.state).singleOrNull()?.let { next = next.copy(county = it) }
    }
    if (next.county != null && next.city == null) {
        GeoDirectory.citiesFor(next.country, next.state, next.county).singleOrNull()?.let { next = next.copy(city = it) }
    }
    return next
}

@Composable
private fun GeoMap(
    regions: List<GeoRegionNode>,
    activeRegionIds: Set<String>,
    selection: GeoSelection,
    onSelectRegion: (GeoRegionNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val land = KeptColors.SurfaceElevated
    val coast = KeptColors.HairlineStrong
    val accent = KeptColors.Accent
    val idle = KeptColors.InkMuted
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(KeptColors.Surface)
            .pointerInput(regions) {
                detectTapGestures { tap ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val nearest = regions.minByOrNull { hypot(tap.x - it.mapX * w, tap.y - it.mapY * h) }
                    if (nearest != null && hypot(tap.x - nearest.mapX * w, tap.y - nearest.mapY * h) <= 80f) {
                        onSelectRegion(nearest)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val na = Path().apply {
                moveTo(w * 0.08f, h * 0.22f); lineTo(w * 0.24f, h * 0.18f); lineTo(w * 0.56f, h * 0.21f)
                lineTo(w * 0.69f, h * 0.30f); lineTo(w * 0.63f, h * 0.48f); lineTo(w * 0.55f, h * 0.66f)
                lineTo(w * 0.42f, h * 0.72f); lineTo(w * 0.34f, h * 0.84f); lineTo(w * 0.25f, h * 0.68f)
                lineTo(w * 0.13f, h * 0.57f); lineTo(w * 0.09f, h * 0.39f); close()
            }
            val eu = Path().apply {
                moveTo(w * 0.77f, h * 0.24f); lineTo(w * 0.91f, h * 0.21f); lineTo(w * 0.94f, h * 0.42f)
                lineTo(w * 0.87f, h * 0.58f); lineTo(w * 0.78f, h * 0.52f); lineTo(w * 0.75f, h * 0.36f); close()
            }
            listOf(na, eu).forEach {
                drawPath(it, color = land)
                drawPath(it, color = coast, style = Stroke(width = 1.2f))
            }
            regions.firstOrNull { it.id == "us-federal" }?.let { dc ->
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                regions.filter { it.country == "United States" && it.id != dc.id }.forEach { city ->
                    val on = city.id in activeRegionIds && !selection.isEmpty
                    drawLine(
                        color = if (on) accent.copy(alpha = 0.5f) else Color(0x14FFFFFF),
                        start = Offset(dc.mapX * w, dc.mapY * h),
                        end = Offset(city.mapX * w, city.mapY * h),
                        strokeWidth = if (on) 2f else 1f,
                        pathEffect = dash,
                    )
                }
            }
            regions.forEach { node ->
                val c = Offset(node.mapX * w, node.mapY * h)
                val on = !selection.isEmpty && node.id in activeRegionIds
                if (on) drawCircle(accent.copy(alpha = 0.22f), radius = 22f, center = c)
                drawCircle(if (on) accent else idle, radius = if (on) 8f else 6f, center = c)
                drawCircle(KeptColors.Surface, radius = 2.5f, center = c)
            }
        }
    }
}

@Composable
private fun ResultRow(onClick: () -> Unit, leading: @Composable () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        leading()
        Box(Modifier.weight(1f)) { content() }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PersonResult(hit: GeoPoliticianHit, onClick: () -> Unit) {
    ResultRow(onClick = onClick, leading = { Avatar(hit.actorName, size = 48.dp) }) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(hit.actorName, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            MetaText(
                listOf(hit.officeLabel, if (hit.promiseCount == 1) "1 promise" else "${hit.promiseCount} promises")
                    .filter { it.isNotBlank() }.joinToString(" · "),
            )
        }
    }
}

@Composable
private fun PromiseResult(promise: CivicPromise, status: PromiseStatus, meta: String, onClick: () -> Unit) {
    ResultRow(
        onClick = onClick,
        leading = {
            PromiseImage(promise, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusDot(status, size = 7.dp)
                Text(status.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = KeptColors.InkSecondary)
                MetaText("· ${promise.location}")
            }
            Text(promise.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            MetaText(meta)
        }
    }
}

@Composable
private fun ProjectResult(hit: GeoProjectHit, onClick: () -> Unit) {
    val rec = hit.record
    ResultRow(
        onClick = onClick,
        leading = {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KeptColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (rec.allocatedUsd > 0) formatCompactUsd(rec.allocatedUsd) else "$",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.Accent,
                )
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(rec.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            MetaText(
                listOfNotNull(
                    rec.spentUsd.takeIf { it > 0 }?.let { "${formatCompactUsd(it)} spent" },
                    rec.progressPercent.takeIf { it > 0 }?.let { "$it% done" },
                    hit.promise.location,
                ).joinToString(" · "),
            )
        }
    }
}
