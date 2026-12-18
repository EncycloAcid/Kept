package com.kept.civic.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import kotlinx.coroutines.launch

private enum class GeoResultTab(val label: String) {
    PEOPLE("People"),
    PROMISES("Promises"),
    PROJECTS("Projects"),
    STORIES("Stories"),
}

private const val FEDERAL = "Federal (Nationwide)"

/**
 * Explore by place: a full-screen map with a pin for every tracked place. Tap a pin, search, or pick from
 * the panel at the bottom; drag the panel up to see who and what is tracked there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GovernmentExplorerScreen(
    selection: GeoSelection,
    discovery: GeoDiscoveryResult,
    effectiveStatusFor: (CivicPromise) -> PromiseStatus,
    promiseCountFor: (GeoSelection) -> Int,
    placeCounts: Map<String, Int>,
    onSelectionChange: (GeoSelection) -> Unit,
    onBack: () -> Unit,
    onOpenPoliticianProfile: (actorName: String) -> Unit,
    onOpenPromiseStory: (promiseId: String) -> Unit,
    startExpanded: Boolean = false,
) {
    var tab by remember { mutableStateOf(GeoResultTab.PROMISES) }
    var query by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = androidx.compose.material3.rememberStandardBottomSheetState(
            initialValue = if (startExpanded) SheetValue.Expanded else SheetValue.PartiallyExpanded,
        ),
    )
    val activeRegions = remember(selection) { GeoDirectory.activeRegionsFor(selection) }
    val searchHits = remember(query) { GeoDirectory.searchRegions(query) }

    fun select(next: GeoSelection) {
        query = ""
        focus.clearFocus()
        onSelectionChange(next)
    }
    fun selectRegion(node: GeoRegionNode, district: String? = null) =
        select(GeoSelection(node.country, node.state, node.county, node.city, district))

    val pins = GeoDirectory.regions.map { node ->
        val state = when {
            selection.city != null && GeoDirectory.matchesRegion(node, selection) -> PinState.SELECTED
            selection.isEmpty || node in activeRegions -> PinState.ACTIVE
            else -> PinState.DIM
        }
        MapPin(
            id = node.id,
            label = node.shortLabel,
            lat = node.lat,
            lng = node.lng,
            count = placeCounts[node.id] ?: 0,
            state = state,
        )
    }
    val camera = remember(selection) { cameraFor(selection, activeRegions) }

    FullScreenPage(onBack = onBack) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val searchBarSpace = topInset + 64.dp
            val peek = 248.dp + bottomInset
            val sheetMaxHeight = maxHeight - searchBarSpace - 8.dp
            val expanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded

            if (LocalOnBackPressedDispatcherOwner.current != null) {
                // Back closes the search, then lowers the panel, then leaves the page.
                BackHandler(enabled = query.isNotEmpty() || expanded) {
                    if (query.isNotEmpty()) {
                        query = ""
                        focus.clearFocus()
                    } else {
                        scope.launch { scaffoldState.bottomSheetState.partialExpand() }
                    }
                }
            }

            BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetPeekHeight = peek,
                sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                sheetContainerColor = KeptColors.Surface,
                sheetContentColor = KeptColors.InkPrimary,
                sheetTonalElevation = 0.dp,
                sheetShadowElevation = 12.dp,
                sheetDragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 6.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(KeptColors.HairlineStrong),
                    )
                },
                containerColor = KeptColors.Canvas,
                sheetContent = {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = sheetMaxHeight),
                        contentPadding = PaddingValues(bottom = KeptSpace.xxl + bottomInset),
                    ) {
                        item(key = "place") {
                            PlaceHeader(
                                selection = selection,
                                activeRegions = activeRegions,
                                promiseTotal = discovery.promises.size,
                                promiseCountFor = promiseCountFor,
                                onSelectionChange = ::select,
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
                                onSelect = {
                                    tab = GeoResultTab.entries[it]
                                    scope.launch { scaffoldState.bottomSheetState.expand() }
                                },
                                modifier = Modifier.padding(top = KeptSpace.l, bottom = KeptSpace.s),
                            )
                        }
                        item(key = "results-${tab.name}") {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = KeptSpace.screen)
                                    .padding(top = KeptSpace.s),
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
                                        else discovery.stories.forEach { st ->
                                            PromiseResult(
                                                st.promise,
                                                st.effectiveStatus,
                                                "${st.actorCount} involved · ${st.eventCount} steps",
                                            ) { onOpenPromiseStory(st.promise.id) }
                                        }
                                }
                            }
                        }
                    }
                },
            ) {
                KeptMap(
                    pins = pins,
                    camera = camera,
                    onPinTap = { id -> GeoDirectory.regions.firstOrNull { it.id == id }?.let { selectRegion(it) } },
                    modifier = Modifier.fillMaxSize(),
                    topInset = searchBarSpace,
                    bottomInset = peek,
                )
            }

            // Floating back button and search bar over the map.
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        size = 48.dp,
                        container = KeptColors.SurfaceElevated,
                    )
                    MapSearchBar(
                        query = query,
                        onQueryChange = { if (it.length <= 60) query = it },
                        onSearch = { searchHits.firstOrNull()?.let { selectRegion(it) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (query.isNotBlank()) {
                    SearchResults(query = query, hits = searchHits, onPick = { node, district -> selectRegion(node, district) })
                }
            }
        }
    }
}

/** Where the map looks for each level of place. */
private fun cameraFor(selection: GeoSelection, active: List<GeoRegionNode>): MapCamera {
    val focus = active.firstOrNull()
    fun points(nodes: List<GeoRegionNode>) = nodes.map { it.lat to it.lng }
    return when {
        focus == null -> MapCamera.Fit(points(GeoDirectory.regions))
        selection.district != null -> MapCamera.Center(focus.lat, focus.lng, 12.0)
        selection.city != null -> MapCamera.Center(focus.lat, focus.lng, 11.0)
        selection.county != null -> MapCamera.Center(focus.lat, focus.lng, 8.5)
        selection.state == FEDERAL -> MapCamera.Fit(points(GeoDirectory.regions.filter { it.country == selection.country }))
        selection.state != null -> MapCamera.Fit(points(active), maxZoom = 6.0)
        selection.country != null -> MapCamera.Fit(points(active), maxZoom = 5.0)
        else -> MapCamera.Fit(points(GeoDirectory.regions))
    }
}

@Composable
private fun MapSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated)
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LucideSearchIcon(
            tint = KeptColors.InkSecondary,
            loop = query.isNotBlank(),
            playOnAppear = true,
            modifier = Modifier.size(20.dp),
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = "Search a city, state or district",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KeptColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = KeptColors.InkPrimary),
                cursorBrush = SolidColor(KeptColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Clear search",
                tint = KeptColors.InkSecondary,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") }
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun SearchResults(query: String, hits: List<GeoRegionNode>, onPick: (GeoRegionNode, String?) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KeptColors.SurfaceElevated)
            .padding(vertical = 6.dp),
    ) {
        if (hits.isEmpty()) {
            Text(
                text = "No match. Try Boston, Austin, California or Paris.",
                style = MaterialTheme.typography.bodyMedium,
                color = KeptColors.InkSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        hits.take(6).forEach { node ->
            val district = node.districts.firstOrNull { it.lowercase().contains(query.trim().lowercase()) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(node, district) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
            ) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(district ?: node.city, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    MetaText(if (district != null) "${node.city}, ${node.state}" else "${node.state} · ${node.country}")
                }
            }
        }
    }
}

/** The chosen place, the way back up, and the places one level down. */
@Composable
private fun PlaceHeader(
    selection: GeoSelection,
    activeRegions: List<GeoRegionNode>,
    promiseTotal: Int,
    promiseCountFor: (GeoSelection) -> Int,
    onSelectionChange: (GeoSelection) -> Unit,
) {
    val parents = buildList {
        if (!selection.isEmpty) add("Everywhere" to GeoSelection())
        if (selection.state != null) add(selection.country!! to GeoSelection(country = selection.country))
        if (selection.county != null && selection.state != FEDERAL) add(selection.state!! to GeoSelection(selection.country, selection.state))
        if (selection.city != null && selection.county != null) {
            // Counties with a single city are skipped on the way down, so go back to the state instead.
            if (GeoDirectory.citiesFor(selection.country, selection.state, selection.county).size > 1) {
                add(selection.county to GeoSelection(selection.country, selection.state, selection.county))
            }
        }
        if (selection.district != null) add(selection.city!! to selection.copy(district = null))
    }
    val title = selection.district ?: selection.city ?: selection.county ?: selection.state ?: selection.country ?: "Everywhere"
    val subtitle = when {
        selection.city != null -> activeRegions.singleOrNull()?.governmentSummary
        else -> listOf(
            if (activeRegions.size == 1) "1 place" else "${activeRegions.size} places",
            if (promiseTotal == 1) "1 promise" else "$promiseTotal promises",
        ).joinToString(" · ")
    }
    val (nextLabel, options, pick) = when {
        selection.country == null -> Triple("Countries", GeoDirectory.countries()) { v: String -> GeoSelection(country = v) }
        selection.state == null -> Triple("States and regions", GeoDirectory.statesFor(selection.country)) { v: String -> autoFill(selection.copy(state = v)) }
        selection.county == null -> Triple("Counties", GeoDirectory.countiesFor(selection.country, selection.state)) { v: String -> autoFill(selection.copy(county = v)) }
        selection.city == null -> Triple("Cities", GeoDirectory.citiesFor(selection.country, selection.state, selection.county)) { v: String -> selection.copy(city = v) }
        selection.district == null -> Triple("Districts", GeoDirectory.districtsFor(selection)) { v: String -> selection.copy(district = v) }
        else -> Triple(null, emptyList()) { _: String -> selection }
    }

    Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.m), modifier = Modifier.padding(top = KeptSpace.s)) {
        Column(
            modifier = Modifier.padding(horizontal = KeptSpace.screen),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (parents.isNotEmpty()) {
                // Full names, never cut off: the trail scrolls sideways and starts at its nearest step.
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState(), reverseScrolling = true),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    parents.forEachIndexed { i, (label, target) ->
                        if (i > 0) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = KeptColors.InkSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectionChange(target) }
                                .padding(vertical = 2.dp, horizontal = 2.dp),
                        )
                    }
                }
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) MetaText(subtitle, maxLines = 2)
        }
        if (nextLabel != null && options.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = KeptSpace.screen),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(options) { opt ->
                    val count = promiseCountFor(pick(opt))
                    PlaceChip(label = opt, count = count, onClick = { onSelectionChange(pick(opt)) })
                }
            }
        }
    }
}

@Composable
private fun PlaceChip(label: String, count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = if (count > 0) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = KeptColors.InkPrimary, maxLines = 1)
        if (count > 0) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(KeptColors.InkPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Text(count.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = KeptColors.Canvas)
            }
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
