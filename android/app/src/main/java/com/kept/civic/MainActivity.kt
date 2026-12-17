package com.kept.civic

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.publicAuthorName
import com.kept.civic.ui.KeptViewModel
import com.kept.civic.ui.components.ActorProfileSheet
import com.kept.civic.ui.components.GovernmentExplorerSheet
import com.kept.civic.ui.components.PostPromiseBottomSheet
import com.kept.civic.ui.components.PromiseReelSlide
import com.kept.civic.ui.components.StoryDetailsSheet
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0A0B0E")),
        )
        setContent {
            KeptTheme {
                KeptAndroidApp(activity = this)
            }
        }
    }
}

@Composable
private fun KeptAndroidApp(
    activity: Activity,
    vm: KeptViewModel = viewModel(),
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showStatusBar by remember { mutableStateOf(false) }
    var storyPromiseId by remember { mutableStateOf<String?>(null) }
    var storyVerifyMode by remember { mutableStateOf(false) }
    var profileActorName by remember { mutableStateOf<String?>(null) }
    var geoExplorerOpen by remember { mutableStateOf(false) }
    var geoSelection by remember { mutableStateOf(GeoSelection()) }
    var postSheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    val feed = state.visibleFeed
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { feed.size.coerceAtLeast(1) })

    LaunchedEffect(state.shuffleVersion) {
        if (feed.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    LaunchedEffect(state.jumpTargetPromiseId) {
        val targetId = state.jumpTargetPromiseId ?: return@LaunchedEffect
        storyPromiseId = targetId
        storyVerifyMode = false
        vm.clearJumpTarget()
    }

    val activePromise = feed.getOrNull(pagerState.currentPage)
    val storyPromise = storyPromiseId?.let { id -> state.allPromises.firstOrNull { it.id == id } }

    Scaffold(
        containerColor = KeptColors.Canvas,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 84.dp),
            )
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Vertical TikTok-Style Feed
            when {
                state.loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = KeptColors.Accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Loading promises…",
                            style = MaterialTheme.typography.titleMedium,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }

                feed.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (state.roleFilter == RoleFilter.SAVED) {
                                "No saved promises yet"
                            } else {
                                "No matching promises"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = KeptColors.InkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.roleFilter == RoleFilter.SAVED) {
                                "Bookmark any promise in the feed to follow its progress here."
                            } else {
                                "Try clearing your filters or log a new promise with a primary source."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = KeptColors.InkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { vm.resetFilters() },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, KeptColors.HairlineStrong),
                            ) {
                                Text("Reset filters", color = KeptColors.InkPrimary)
                            }
                            Button(
                                onClick = { postSheetOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KeptColors.Accent,
                                    contentColor = KeptColors.AccentInk,
                                ),
                            ) {
                                Text("New Promise", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                else -> {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { idx -> feed[idx].id },
                    ) { page ->
                        val item = feed[page]
                        val vers = state.verificationsByPromise[item.id].orEmpty()
                        val actors = state.actorsForPromise(item.id)
                        val liveExtraEndorsements = state.liveEndorsementsCountByPromise[item.id] ?: 0
                        PromiseReelSlide(
                            promise = item,
                            verifications = vers,
                            actorCount = actors.size,
                            displayEndorseCount = item.endorseCount + liveExtraEndorsements,
                            index = page,
                            total = feed.size,
                            isEndorsed = item.id in state.endorsedIds,
                            isOwner = state.user != null && state.user?.uid == item.ownerId,
                            isEndorsing = state.endorsingPromiseId == item.id,
                            topInsetPadding = PaddingValues(top = if (showStatusBar) 144.dp else 108.dp),
                            bottomInsetPadding = PaddingValues(bottom = 86.dp),
                            onEndorse = { vm.toggleEndorse(activity, item.id) },
                            onOpenStoryDetails = { verifyMode ->
                                storyPromiseId = item.id
                                storyVerifyMode = verifyMode
                            },
                            onOpenOfficialProfile = {
                                profileActorName = item.officialName
                            },
                            onShare = {
                                val latestSource = vers.firstOrNull()?.sourceUrl ?: item.sourceUrl
                                val text = "${item.officialName} (${item.location}) promised: \"${item.title}\" — Source: $latestSource"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Kept Civic Promise")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Promise"))
                            },
                            onShuffle = { vm.randomizeDiscovery(item.id) },
                            onDelete = { vm.deletePromise(item.id) },
                        )
                    }
                }
            }

            // Clean Minimal Floating Header
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xCC0A0B0E),
                            0.72f to Color(0x550A0B0E),
                            1f to Color.Transparent,
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kept_seal),
                            contentDescription = "Kept",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = "Kept",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.7).sp,
                            color = KeptColors.InkPrimary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Dedicated Randomize Discovery Pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = KeptColors.AccentSoft,
                            border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(36.dp)
                                .clickable { vm.randomizeDiscovery(activePromise?.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Randomize story",
                                    tint = KeptColors.Accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Randomize",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KeptColors.InkPrimary,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showStatusBar = !showStatusBar },
                            shape = CircleShape,
                            color = if (showStatusBar || state.statusFilter != StatusFilter.ALL) {
                                KeptColors.GlassMedium
                            } else {
                                Color(0x7A12141A)
                            },
                            border = BorderStroke(1.dp, KeptColors.Hairline),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Filter by status",
                                    tint = KeptColors.InkPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                                if (state.statusFilter != StatusFilter.ALL) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(KeptColors.Accent),
                                    )
                                }
                            }
                        }

                        val signedInUser = state.user
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0x7A12141A),
                            border = BorderStroke(1.dp, KeptColors.Hairline),
                            modifier = Modifier
                                .height(36.dp)
                                .clickable {
                                    if (signedInUser != null) {
                                        vm.signOut()
                                    } else {
                                        vm.signInManually(activity)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (signedInUser != null) {
                                        Icons.AutoMirrored.Rounded.Logout
                                    } else {
                                        Icons.AutoMirrored.Rounded.Login
                                    },
                                    contentDescription = null,
                                    tint = KeptColors.InkPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (signedInUser != null) {
                                        publicAuthorName(signedInUser.displayName).substringBefore(" ")
                                    } else {
                                        "Sign in"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KeptColors.InkPrimary,
                                )
                            }
                        }
                    }
                }

                // Underline Office Tab Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    RoleFilter.entries.forEach { tab ->
                        val active = state.roleFilter == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable {
                                if (tab == RoleFilter.SAVED && state.user == null) {
                                    vm.signInManually(activity)
                                } else {
                                    vm.setRoleFilter(tab)
                                }
                            },
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) KeptColors.InkPrimary else KeptColors.InkSecondary,
                            )
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (active) KeptColors.InkPrimary else Color.Transparent),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showStatusBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        StatusFilter.entries.forEach { tab ->
                            val active = state.statusFilter == tab
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) KeptColors.InkPrimary else Color(0xA612141A),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color.Transparent else KeptColors.Hairline,
                                ),
                                modifier = Modifier.clickable { vm.setStatusFilter(tab) },
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) KeptColors.Canvas else KeptColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Animated Unexpected Discovery Context Banner
                val highlight = state.discoveryHighlight
                AnimatedVisibility(
                    visible = highlight != null && activePromise?.id == highlight.promiseId,
                ) {
                    highlight?.let { disc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xDD111820),
                            border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = KeptColors.Accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Discovered · ${disc.badge}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeptColors.Accent,
                                    )
                                    Text(
                                        text = disc.subtitle,
                                        fontSize = 12.sp,
                                        color = KeptColors.InkPrimary,
                                        maxLines = 1,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = KeptColors.GlassLight,
                                    modifier = Modifier.clickable {
                                        vm.randomizeDiscovery(activePromise?.id)
                                    },
                                ) {
                                    Text(
                                        text = "Roll",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeptColors.InkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss discovery banner",
                                    tint = KeptColors.InkMuted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { vm.dismissDiscoveryBanner() },
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Modern Bottom Navigation Bar (Feed, Gov Map, +, Story, Saved)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                color = Color(0xF20A0B0E),
                border = BorderStroke(0.5.dp, KeptColors.Hairline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModernDockItem(
                        icon = if (state.roleFilter != RoleFilter.SAVED && !geoExplorerOpen) {
                            Icons.Rounded.Explore
                        } else {
                            Icons.Outlined.Explore
                        },
                        label = "Feed",
                        active = state.roleFilter != RoleFilter.SAVED && !geoExplorerOpen,
                        onClick = { vm.setRoleFilter(RoleFilter.ALL) },
                    )
                    ModernDockItem(
                        icon = if (geoExplorerOpen) Icons.Rounded.Public else Icons.Outlined.Public,
                        label = "Gov Map",
                        active = geoExplorerOpen || !geoSelection.isEmpty,
                        onClick = { geoExplorerOpen = true },
                    )
                    Surface(
                        modifier = Modifier
                            .width(48.dp)
                            .height(38.dp)
                            .clickable { postSheetOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        color = KeptColors.Accent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New promise",
                                tint = KeptColors.AccentInk,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    ModernDockItem(
                        icon = Icons.Outlined.Groups,
                        label = "Story",
                        active = false,
                        enabled = activePromise != null,
                        onClick = {
                            activePromise?.let {
                                storyPromiseId = it.id
                                storyVerifyMode = false
                            }
                        },
                    )
                    ModernDockItem(
                        icon = if (state.roleFilter == RoleFilter.SAVED) {
                            Icons.Rounded.Bookmark
                        } else {
                            Icons.Outlined.BookmarkBorder
                        },
                        label = "Saved",
                        active = state.roleFilter == RoleFilter.SAVED,
                        onClick = {
                            if (state.user == null) {
                                vm.signInManually(activity)
                            } else {
                                vm.setRoleFilter(RoleFilter.SAVED)
                            }
                        },
                    )
                }
            }
        }
    }

    // Behind the Promise (Interactive Political Investigation) Sheet
    if (storyPromise != null) {
        StoryDetailsSheet(
            promise = storyPromise,
            effectiveStatus = state.effectiveStatusFor(storyPromise),
            actors = state.actorsForPromise(storyPromise.id),
            events = state.eventsForPromise(storyPromise.id),
            records = state.recordsForPromise(storyPromise.id),
            investigations = state.investigationsForPromise(storyPromise.id),
            verifications = state.verificationsByPromise[storyPromise.id].orEmpty(),
            relatedStories = state.relatedStoriesFor(storyPromise),
            allPromises = state.allPromises,
            initialShowVerifyForm = storyVerifyMode,
            currentUserId = state.user?.uid,
            onDismiss = { storyPromiseId = null },
            onOpenActorProfile = { actorName ->
                profileActorName = actorName
            },
            onOpenRelatedStory = { targetPromiseId ->
                vm.jumpToPromise(targetPromiseId)
            },
            onSubmitVerification = { verdict, url, title, domain, note ->
                vm.submitVerification(
                    activity = activity,
                    promiseId = storyPromise.id,
                    verdict = verdict,
                    sourceUrl = url,
                    sourceTitle = title,
                    sourceDomain = domain,
                    note = note,
                )
            },
            onAddActor = { name, role, summary, url, title, domain ->
                vm.addStoryActor(
                    activity = activity,
                    promiseId = storyPromise.id,
                    name = name,
                    roleType = role,
                    roleSummary = summary,
                    sourceUrl = url,
                    sourceTitle = title,
                    sourceDomain = domain,
                )
            },
            onAddEvent = { date, stage, title, desc, url, srcTitle, domain ->
                vm.addStoryEvent(
                    activity = activity,
                    promiseId = storyPromise.id,
                    eventDate = date,
                    stage = stage,
                    title = title,
                    description = desc,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                )
            },
            onAddRecord = { type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain ->
                vm.addStoryRecord(
                    activity = activity,
                    promiseId = storyPromise.id,
                    recordType = type,
                    title = title,
                    subtitle = sub,
                    summary = summary,
                    proposedUsd = proposed,
                    allocatedUsd = alloc,
                    spentUsd = spent,
                    progressPercent = progressPct,
                    recipients = recipients,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                )
            },
            onAddInvestigation = { type, title, body, relatedId, url, srcTitle, domain ->
                vm.addInvestigation(
                    activity = activity,
                    promiseId = storyPromise.id,
                    contributionType = type,
                    title = title,
                    body = body,
                    relatedPromiseId = relatedId,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                )
            },
            onReviseInvestigation = { existing, title, body, url, srcTitle, domain, changeNote ->
                vm.reviseInvestigation(
                    activity = activity,
                    existing = existing,
                    title = title,
                    body = body,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                    changeNote = changeNote,
                )
            },
            onDeleteVerification = { verId -> vm.deleteVerification(verId) },
            onDeleteActor = { actorId -> vm.deleteStoryActor(actorId) },
            onDeleteEvent = { eventId -> vm.deleteStoryEvent(eventId) },
            onDeleteRecord = { recId -> vm.deleteStoryRecord(recId) },
            onDeleteInvestigation = { invId -> vm.deleteInvestigation(invId) },
        )
    }

    // Factual Politician / Organization Profile & Relationship Map Sheet
    profileActorName?.let { actorName ->
        ActorProfileSheet(
            actorName = actorName,
            bio = state.bioForActor(actorName),
            involvements = state.involvementsForActorName(actorName),
            relationshipEdges = state.relationshipEdgesForActor(actorName),
            politicianRecords = state.politicianRecordsForActor(actorName),
            storyStatements = state.storyStatementsForActor(actorName),
            currentUserId = state.user?.uid,
            onDismiss = { profileActorName = null },
            onExploreActor = { nextActorName ->
                profileActorName = nextActorName
            },
            onSelectStory = { targetPromiseId ->
                profileActorName = null
                vm.jumpToPromise(targetPromiseId)
            },
            onAddPoliticianRecord = { entryType, title, meta, summary, url, srcTitle, domain ->
                vm.addPoliticianRecord(
                    activity = activity,
                    actorName = actorName,
                    entryType = entryType,
                    title = title,
                    metaLabel = meta,
                    summary = summary,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                )
            },
            onDeletePoliticianRecord = { recId -> vm.deletePoliticianRecord(recId) },
        )
    }

    // Interactive Geographic Explorer ("Explore Your Government") Sheet
    if (geoExplorerOpen) {
        val discovery = remember(geoSelection, state.allPromises, state.firestoreActors, state.firestoreEvents, state.firestoreRecords, state.firestoreInvestigations, state.verificationsByPromise) {
            state.discoverForGeo(geoSelection)
        }
        GovernmentExplorerSheet(
            selection = geoSelection,
            discovery = discovery,
            effectiveStatusFor = { p -> state.effectiveStatusFor(p) },
            promiseCountFor = { sel -> state.geoPromiseCountFor(sel) },
            onSelectionChange = { next -> geoSelection = next },
            onDismiss = { geoExplorerOpen = false },
            onOpenPoliticianProfile = { actorName ->
                geoExplorerOpen = false
                profileActorName = actorName
            },
            onOpenPromiseStory = { targetPromiseId ->
                geoExplorerOpen = false
                vm.jumpToPromise(targetPromiseId)
            },
        )
    }

    // Log New Promise Sheet
    if (postSheetOpen) {
        PostPromiseBottomSheet(
            isSignedIn = state.user != null,
            onDismiss = { postSheetOpen = false },
            onCreatePromise = { official, role, loc, cat, title, details, target, status, url, srcTitle, domain, backdrop ->
                vm.createPromise(
                    activity = activity,
                    officialName = official,
                    officialRole = role,
                    location = loc,
                    category = cat,
                    title = title,
                    details = details,
                    targetDate = target,
                    status = status,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                    backdropKey = backdrop,
                )
            },
        )
    }
}

@Composable
private fun ModernDockItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> KeptColors.InkMuted.copy(alpha = 0.4f)
        active -> KeptColors.InkPrimary
        else -> KeptColors.InkMuted
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = tint,
        )
    }
}
