package com.kept.civic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.sp
import com.kept.civic.data.GeoDirectory
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GeoDiscoveryResult
import com.kept.civic.model.GeoPoliticianHit
import com.kept.civic.model.GeoProjectHit
import com.kept.civic.model.GeoRegionNode
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.GeoStoryHit
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.formatCompactUsd
import com.kept.civic.ui.theme.KeptColors
import kotlin.math.hypot

private enum class GeoResultTab(val label: String) {
    POLITICIANS("Politicians"),
    PROMISES("Promises"),
    PROJECTS("Gov Projects"),
    STORIES("Stories"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GovernmentExplorerSheet(
    selection: GeoSelection,
    discovery: GeoDiscoveryResult,
    effectiveStatusFor: (CivicPromise) -> PromiseStatus,
    promiseCountFor: (GeoSelection) -> Int,
    onSelectionChange: (GeoSelection) -> Unit,
    onDismiss: () -> Unit,
    onOpenPoliticianProfile: (actorName: String) -> Unit,
    onOpenPromiseStory: (promiseId: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(GeoResultTab.POLITICIANS) }
    var searchQuery by remember { mutableStateOf("") }

    val countries = remember { GeoDirectory.countries() }
    val states = remember(selection.country) { GeoDirectory.statesFor(selection.country) }
    val counties = remember(selection.country, selection.state) {
        GeoDirectory.countiesFor(selection.country, selection.state)
    }
    val cities = remember(selection.country, selection.state, selection.county) {
        GeoDirectory.citiesFor(selection.country, selection.state, selection.county)
    }
    val districts = remember(selection) { GeoDirectory.districtsFor(selection) }
    val activeRegions = remember(selection) { GeoDirectory.activeRegionsFor(selection) }
    val searchHits = remember(searchQuery) { GeoDirectory.searchRegions(searchQuery) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = KeptColors.Surface,
        contentColor = KeptColors.InkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Interactive Civic Geography",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.Accent,
                    )
                    Text(
                        text = "Explore your government",
                        style = MaterialTheme.typography.headlineSmall,
                        color = KeptColors.InkPrimary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!selection.isEmpty) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = KeptColors.InputFill,
                            border = BorderStroke(1.dp, KeptColors.Hairline),
                            modifier = Modifier.clickable {
                                searchQuery = ""
                                onSelectionChange(GeoSelection())
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Reset location",
                                    tint = KeptColors.InkSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Reset",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KeptColors.InkSecondary,
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = KeptColors.InkSecondary,
                        )
                    }
                }
            }

            // Interactive Pin Map + Active Jurisdiction Summary
            InteractiveGeoMapCard(
                regions = GeoDirectory.regions,
                activeRegionIds = activeRegions.map { it.id }.toSet(),
                selection = selection,
                onSelectRegion = { node ->
                    searchQuery = ""
                    onSelectionChange(
                        GeoSelection(
                            country = node.country,
                            state = node.state,
                            county = node.county,
                            city = node.city,
                            district = null,
                        ),
                    )
                },
            )

            // Quick Search Jump Box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 60) searchQuery = it },
                placeholder = { Text("Jump to a city, state, county, or district (e.g., Boston, MA-07)…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = KeptColors.InkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = KeptColors.InkMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedVisibility(visible = searchQuery.isNotBlank()) {
                if (searchHits.isEmpty()) {
                    Text(
                        text = "No matching jurisdiction found. Try United States, Boston, New York, Austin, Chicago, Seattle, California, Cleveland, or Paris.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        searchHits.forEach { node ->
                            val matchingDistrict = node.districts.firstOrNull {
                                it.lowercase().contains(searchQuery.trim().lowercase())
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = KeptColors.AccentSoft,
                                border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable {
                                    onSelectionChange(
                                        GeoSelection(
                                            country = node.country,
                                            state = node.state,
                                            county = node.county,
                                            city = node.city,
                                            district = matchingDistrict,
                                        ),
                                    )
                                    searchQuery = ""
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = KeptColors.Accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (matchingDistrict != null) {
                                            "${node.city} · $matchingDistrict"
                                        } else {
                                            "${node.city}, ${node.state} (${node.county})"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KeptColors.InkPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5-Tier Interactive Geographic Selector: Country -> State -> County -> City -> Political District
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = KeptColors.SurfaceElevated,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Tier 1: Country
                    GeoTierSelectorRow(
                        stepNumber = 1,
                        tierTitle = "Country",
                        selectedValue = selection.country,
                        options = countries,
                        optionBadge = { c -> promiseCountFor(GeoSelection(country = c)).toString() },
                        onSelect = { picked ->
                            if (selection.country == picked) {
                                onSelectionChange(GeoSelection())
                            } else {
                                onSelectionChange(GeoSelection(country = picked))
                            }
                        },
                    )

                    // Tier 2: State / Region
                    GeoTierSelectorRow(
                        stepNumber = 2,
                        tierTitle = "State / Region",
                        selectedValue = selection.state,
                        options = states,
                        lockedHint = "Select a country above to choose a state or region",
                        optionBadge = { s ->
                            promiseCountFor(GeoSelection(country = selection.country, state = s)).toString()
                        },
                        onSelect = { picked ->
                            if (selection.state == picked) {
                                onSelectionChange(GeoSelection(country = selection.country))
                            } else {
                                val nextCounties = GeoDirectory.countiesFor(selection.country, picked)
                                val autoCounty = if (nextCounties.size == 1) nextCounties.first() else null
                                val nextCities = if (autoCounty != null) {
                                    GeoDirectory.citiesFor(selection.country, picked, autoCounty)
                                } else {
                                    emptyList()
                                }
                                val autoCity = if (nextCities.size == 1) nextCities.first() else null
                                onSelectionChange(
                                    GeoSelection(
                                        country = selection.country,
                                        state = picked,
                                        county = autoCounty,
                                        city = autoCity,
                                        district = null,
                                    ),
                                )
                            }
                        },
                    )

                    // Tier 3: County / Department
                    GeoTierSelectorRow(
                        stepNumber = 3,
                        tierTitle = "County",
                        selectedValue = selection.county,
                        options = counties,
                        lockedHint = "Select a state to choose a county",
                        onSelect = { picked ->
                            if (selection.county == picked) {
                                onSelectionChange(selection.copy(county = null, city = null, district = null))
                            } else {
                                val nextCities = GeoDirectory.citiesFor(selection.country, selection.state, picked)
                                val autoCity = if (nextCities.size == 1) nextCities.first() else null
                                onSelectionChange(
                                    selection.copy(
                                        county = picked,
                                        city = autoCity,
                                        district = null,
                                    ),
                                )
                            }
                        },
                    )

                    // Tier 4: City
                    GeoTierSelectorRow(
                        stepNumber = 4,
                        tierTitle = "City",
                        selectedValue = selection.city,
                        options = cities,
                        lockedHint = "Select a county to choose a city",
                        onSelect = { picked ->
                            if (selection.city == picked) {
                                onSelectionChange(selection.copy(city = null, district = null))
                            } else {
                                onSelectionChange(selection.copy(city = picked, district = null))
                            }
                        },
                    )

                    // Tier 5: Political District
                    GeoTierSelectorRow(
                        stepNumber = 5,
                        tierTitle = "Political district",
                        selectedValue = selection.district,
                        options = districts,
                        lockedHint = "Select a city to explore Congressional, council, and legislative districts",
                        onSelect = { picked ->
                            if (selection.district == picked) {
                                onSelectionChange(selection.copy(district = null))
                            } else {
                                onSelectionChange(selection.copy(district = picked))
                            }
                        },
                    )
                }
            }

            // Governance Context Note for Selected City / Region
            if (activeRegions.size == 1) {
                val region = activeRegions.first()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x1410B981),
                    border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = KeptColors.Accent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(17.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = selection.district ?: "${region.city} · ${region.county}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkPrimary,
                            )
                            Text(
                                text = region.governmentSummary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = KeptColors.InkSecondary,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = KeptColors.Hairline)

            // Discovery Results Section Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Connected to this location",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )
                Text(
                    text = "${discovery.politicians.size} politicians & bodies · ${discovery.promises.size} promises · ${discovery.projects.size} projects · ${discovery.stories.size} stories",
                    fontSize = 12.sp,
                    color = KeptColors.InkMuted,
                )
            }

            // 4 Discovery Result Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GeoResultTab.entries.forEach { tab ->
                    val count = when (tab) {
                        GeoResultTab.POLITICIANS -> discovery.politicians.size
                        GeoResultTab.PROMISES -> discovery.promises.size
                        GeoResultTab.PROJECTS -> discovery.projects.size
                        GeoResultTab.STORIES -> discovery.stories.size
                    }
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) KeptColors.InkPrimary else KeptColors.InputFill,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { activeTab = tab },
                    ) {
                        Text(
                            text = "${tab.label} ($count)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // TAB 1: POLITICIANS & GOVERNING BODIES
            if (activeTab == GeoResultTab.POLITICIANS) {
                if (discovery.politicians.isEmpty()) {
                    GeoEmptyResultsCard(
                        title = "No tracked politicians in this exact view yet",
                        subtitle = "Widen your selection or log a promise for this area using the + button.",
                    )
                } else {
                    discovery.politicians.forEach { hit ->
                        GeoPoliticianCard(
                            hit = hit,
                            onClick = { onOpenPoliticianProfile(hit.actorName) },
                        )
                    }
                }
            }

            // TAB 2: PROMISES
            if (activeTab == GeoResultTab.PROMISES) {
                if (discovery.promises.isEmpty()) {
                    GeoEmptyResultsCard(
                        title = "No tracked promises here yet",
                        subtitle = "Try selecting another city or state, or log a sourced local promise with +.",
                    )
                } else {
                    discovery.promises.forEach { promise ->
                        val level = GeoDirectory.jurisdictionMatchLevel(promise, selection) ?: "Local"
                        GeoPromiseCard(
                            promise = promise,
                            effectiveStatus = effectiveStatusFor(promise),
                            jurisdictionLevel = level,
                            onClick = { onOpenPromiseStory(promise.id) },
                        )
                    }
                }
            }

            // TAB 3: GOVERNMENT PROJECTS (PUBLIC BUDGETS & INFRASTRUCTURE)
            if (activeTab == GeoResultTab.PROJECTS) {
                if (discovery.projects.isEmpty()) {
                    GeoEmptyResultsCard(
                        title = "No tracked capital projects or budgets here yet",
                        subtitle = "Open any promise's Follow the Money tab to add a sourced government budget or contract.",
                    )
                } else {
                    discovery.projects.forEach { project ->
                        GeoProjectCard(
                            project = project,
                            onClick = { onOpenPromiseStory(project.promise.id) },
                        )
                    }
                }
            }

            // TAB 4: STORIES (INVESTIGATIONS & TIMELINES)
            if (activeTab == GeoResultTab.STORIES) {
                if (discovery.stories.isEmpty()) {
                    GeoEmptyResultsCard(
                        title = "No investigative stories for this location yet",
                        subtitle = "Select a broader state/country or start a new civic story with +.",
                    )
                } else {
                    discovery.stories.forEach { story ->
                        GeoStoryCard(
                            story = story,
                            onClick = { onOpenPromiseStory(story.promise.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveGeoMapCard(
    regions: List<GeoRegionNode>,
    activeRegionIds: Set<String>,
    selection: GeoSelection,
    onSelectRegion: (GeoRegionNode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0C1018),
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(regions) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nearest = regions.minByOrNull { node ->
                                hypot(tapOffset.x - node.mapX * w, tapOffset.y - node.mapY * h)
                            }
                            if (nearest != null) {
                                val dist = hypot(
                                    tapOffset.x - nearest.mapX * w,
                                    tapOffset.y - nearest.mapY * h,
                                )
                                if (dist <= 78f) {
                                    onSelectRegion(nearest)
                                }
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle coordinate graticule grid
                    val gridColor = Color(0x14FFFFFF)
                    for (i in 1..5) {
                        val x = w * (i / 6f)
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    for (j in 1..3) {
                        val y = h * (j / 4f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Stylized North America outline silhouette
                    val naPath = Path().apply {
                        moveTo(w * 0.08f, h * 0.22f)
                        lineTo(w * 0.24f, h * 0.18f)
                        lineTo(w * 0.56f, h * 0.21f)
                        lineTo(w * 0.69f, h * 0.30f)
                        lineTo(w * 0.63f, h * 0.48f)
                        lineTo(w * 0.55f, h * 0.66f)
                        lineTo(w * 0.42f, h * 0.72f)
                        lineTo(w * 0.34f, h * 0.84f)
                        lineTo(w * 0.25f, h * 0.68f)
                        lineTo(w * 0.13f, h * 0.57f)
                        lineTo(w * 0.09f, h * 0.39f)
                        close()
                    }
                    drawPath(naPath, color = Color(0xFF151C28))
                    drawPath(naPath, color = Color(0x28FFFFFF), style = Stroke(width = 1.4f))

                    // Stylized Western Europe outline silhouette
                    val euPath = Path().apply {
                        moveTo(w * 0.77f, h * 0.24f)
                        lineTo(w * 0.91f, h * 0.21f)
                        lineTo(w * 0.94f, h * 0.42f)
                        lineTo(w * 0.87f, h * 0.58f)
                        lineTo(w * 0.78f, h * 0.52f)
                        lineTo(w * 0.75f, h * 0.36f)
                        close()
                    }
                    drawPath(euPath, color = Color(0xFF151C28))
                    drawPath(euPath, color = Color(0x28FFFFFF), style = Stroke(width = 1.4f))

                    // Subtle dashed federal governance arcs connecting D.C. to U.S. cities
                    val dc = regions.firstOrNull { it.id == "us-federal" }
                    if (dc != null) {
                        val dcPos = Offset(dc.mapX * w, dc.mapY * h)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        regions.filter { it.country == "United States" && it.id != dc.id }.forEach { city ->
                            val isActive = city.id in activeRegionIds && !selection.isEmpty
                            drawLine(
                                color = if (isActive) Color(0x6610B981) else Color(0x1EFFFFFF),
                                start = dcPos,
                                end = Offset(city.mapX * w, city.mapY * h),
                                strokeWidth = if (isActive) 2f else 1f,
                                pathEffect = dash,
                            )
                        }
                    }

                    // Location Pins
                    regions.forEach { node ->
                        val center = Offset(node.mapX * w, node.mapY * h)
                        val highlighted = node.id in activeRegionIds
                        val isExactFocus = !selection.isEmpty && highlighted
                        val pinColor = when {
                            isExactFocus -> Color(0xFF10B981)
                            highlighted -> Color(0xFF38BDF8)
                            else -> Color(0xFF475569)
                        }
                        if (isExactFocus) {
                            drawCircle(
                                color = pinColor.copy(alpha = 0.22f),
                                radius = 22f,
                                center = center,
                            )
                            drawCircle(
                                color = pinColor.copy(alpha = 0.45f),
                                radius = 13f,
                                center = center,
                            )
                        } else if (highlighted) {
                            drawCircle(
                                color = pinColor.copy(alpha = 0.16f),
                                radius = 15f,
                                center = center,
                            )
                        }
                        drawCircle(
                            color = pinColor,
                            radius = if (isExactFocus) 8f else 6f,
                            center = center,
                        )
                        drawCircle(
                            color = Color(0xFF0A0B0E),
                            radius = 2.5f,
                            center = center,
                        )
                    }
                }

                // Top-left interactive hint badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xB80A0B0E),
                    border = BorderStroke(1.dp, KeptColors.Hairline),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = KeptColors.Accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Tap any pin or drill down below",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }

                // Quick tappable city labels along bottom of map
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    regions.forEach { node ->
                        val active = !selection.isEmpty && node.id in activeRegionIds
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) KeptColors.Accent else Color(0xCC121620),
                            border = BorderStroke(
                                1.dp,
                                if (active) Color.Transparent else KeptColors.Hairline,
                            ),
                            modifier = Modifier.clickable { onSelectRegion(node) },
                        ) {
                            Text(
                                text = node.shortLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) KeptColors.AccentInk else KeptColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Active Geographic Breadcrumb Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KeptColors.SurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = KeptColors.Accent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = selection.breadcrumb,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeoTierSelectorRow(
    stepNumber: Int,
    tierTitle: String,
    selectedValue: String?,
    options: List<String>,
    lockedHint: String? = null,
    optionBadge: ((String) -> String)? = null,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (selectedValue != null) KeptColors.Accent else KeptColors.Canvas,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedValue != null) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = KeptColors.AccentInk,
                            modifier = Modifier.size(14.dp),
                        )
                    } else {
                        Text(
                            text = stepNumber.toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkMuted,
                        )
                    }
                }
                Text(
                    text = tierTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (options.isNotEmpty()) KeptColors.InkPrimary else KeptColors.InkMuted,
                )
            }

            if (selectedValue != null) {
                Text(
                    text = selectedValue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.Accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (options.isEmpty()) {
            if (lockedHint != null) {
                Text(
                    text = lockedHint,
                    fontSize = 11.sp,
                    color = KeptColors.InkMuted,
                    modifier = Modifier.padding(start = 27.dp),
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 27.dp),
            ) {
                options.forEach { option ->
                    val selected = selectedValue == option
                    val badge = optionBadge?.invoke(option)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) KeptColors.Accent else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { onSelect(option) },
                    ) {
                        Text(
                            text = if (badge != null) "$option · $badge" else option,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) KeptColors.AccentInk else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoPoliticianCard(
    hit: GeoPoliticianHit,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scopeColor(hit.jurisdictionLevel).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = scopeColor(hit.jurisdictionLevel),
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = hit.actorName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeptColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    ScopeLevelBadge(level = hit.jurisdictionLevel)
                }
                Text(
                    text = buildString {
                        append(hit.officeLabel)
                        hit.bio?.party?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.Accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = hit.roleSummary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = KeptColors.InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${hit.promiseCount} connected ${if (hit.promiseCount == 1) "promise" else "promises"} · Tap for factual profile & map",
                    fontSize = 10.sp,
                    color = KeptColors.InkMuted,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open politician profile",
                tint = KeptColors.InkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GeoPromiseCard(
    promise: CivicPromise,
    effectiveStatus: PromiseStatus,
    jurisdictionLevel: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    StoryStatusPill(status = effectiveStatus)
                    ScopeLevelBadge(level = jurisdictionLevel)
                    Text(
                        text = promise.category.label,
                        fontSize = 11.sp,
                        color = KeptColors.InkMuted,
                    )
                }
                Text(
                    text = promise.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${promise.officialName} · ${promise.location} · Target ${promise.targetDate}",
                    fontSize = 11.sp,
                    color = KeptColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open promise",
                tint = KeptColors.InkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun GeoProjectCard(
    project: GeoProjectHit,
    onClick: () -> Unit,
) {
    val rec = project.record
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = rec.subtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ScopeLevelBadge(level = project.jurisdictionLevel)
            }

            Text(
                text = rec.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (rec.proposedUsd > 0L) {
                    Text(
                        text = "Proposed ${formatCompactUsd(rec.proposedUsd)}",
                        fontSize = 11.sp,
                        color = KeptColors.InkMuted,
                    )
                }
                Text(
                    text = "Approved ${formatCompactUsd(rec.allocatedUsd)}",
                    fontSize = 11.sp,
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Spent ${formatCompactUsd(rec.spentUsd)}",
                    fontSize = 11.sp,
                    color = KeptColors.Accent,
                    fontWeight = FontWeight.Bold,
                )
            }

            LinearProgressIndicator(
                progress = { (rec.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (rec.progressPercent >= 100) KeptColors.Accent else Color(0xFFFBBF24),
                trackColor = KeptColors.Canvas,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${rec.progressPercent}% progress · ${project.promise.location}",
                    fontSize = 11.sp,
                    color = KeptColors.InkSecondary,
                )
                Text(
                    text = "Open budget ›",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.Accent,
                )
            }
        }
    }
}

@Composable
private fun GeoStoryCard(
    story: GeoStoryHit,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    StoryStatusPill(status = story.effectiveStatus)
                    ScopeLevelBadge(level = story.jurisdictionLevel)
                }
                Text(
                    text = story.promise.location,
                    fontSize = 11.sp,
                    color = KeptColors.InkMuted,
                )
            }

            Text(
                text = story.promise.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            story.latestMilestone?.let { latest ->
                Text(
                    text = "Latest milestone · $latest",
                    fontSize = 12.sp,
                    color = KeptColors.InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${story.actorCount} involved · ${story.eventCount} events · ${story.investigationCount} investigations",
                    fontSize = 11.sp,
                    color = KeptColors.InkMuted,
                )
                Text(
                    text = "Open story ›",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.Accent,
                )
            }
        }
    }
}

@Composable
private fun ScopeLevelBadge(level: String) {
    val color = scopeColor(level)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
    ) {
        Text(
            text = level,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun GeoEmptyResultsCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = KeptColors.InkSecondary,
            )
        }
    }
}

private fun scopeColor(level: String): Color = when (level) {
    "Local" -> Color(0xFF34D399)
    "State" -> Color(0xFF38BDF8)
    "Federal" -> Color(0xFF60A5FA)
    else -> Color(0xFFFBBF24)
}
