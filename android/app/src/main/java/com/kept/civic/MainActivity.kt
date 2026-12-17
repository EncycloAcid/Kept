package com.kept.civic

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.publicAuthorName
import com.kept.civic.ui.KeptViewModel
import com.kept.civic.ui.components.PostPromiseBottomSheet
import com.kept.civic.ui.components.PromiseReelSlide
import com.kept.civic.ui.components.SourcesBottomSheet
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#090A0C")),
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
    var drawerPromiseId by remember { mutableStateOf<String?>(null) }
    var drawerVerifyMode by remember { mutableStateOf(false) }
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

    val activePromise = feed.getOrNull(pagerState.currentPage)
    val drawerPromise = drawerPromiseId?.let { id -> state.allPromises.firstOrNull { it.id == id } }

    Scaffold(
        containerColor = KeptColors.StudioBg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 76.dp),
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
                        CircularProgressIndicator(color = KeptColors.WarmGold)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Loading civic promises…",
                            style = MaterialTheme.typography.titleMedium,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }

                feed.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "NO MATCHING PROMISES",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = KeptColors.WarmGold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.roleFilter == RoleFilter.SAVED) {
                                "You haven’t saved any promises yet."
                            } else {
                                "No promises match this filter yet."
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = KeptColors.InkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (state.roleFilter == RoleFilter.SAVED) {
                                "Tap the bookmark icon on any promise to track it here."
                            } else {
                                "Clear filters or log the first sourced promise in this category."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = KeptColors.InkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { vm.resetFilters() },
                                border = BorderStroke(1.dp, KeptColors.BorderStrong),
                            ) {
                                Text("Reset filters", color = KeptColors.InkPrimary)
                            }
                            Button(
                                onClick = { postSheetOpen = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KeptColors.WarmGold,
                                    contentColor = KeptColors.WarmGoldInk,
                                ),
                            ) {
                                Text("Log a Promise", fontWeight = FontWeight.Bold)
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
                        val liveExtraEndorsements = state.liveEndorsementsCountByPromise[item.id] ?: 0
                        PromiseReelSlide(
                            promise = item,
                            verifications = vers,
                            displayEndorseCount = item.endorseCount + liveExtraEndorsements,
                            index = page,
                            total = feed.size,
                            isEndorsed = item.id in state.endorsedIds,
                            isOwner = state.user != null && state.user?.uid == item.ownerId,
                            isEndorsing = state.endorsingPromiseId == item.id,
                            topInsetPadding = PaddingValues(top = if (showStatusBar) 146.dp else 108.dp),
                            bottomInsetPadding = PaddingValues(bottom = 86.dp),
                            onEndorse = { vm.toggleEndorse(activity, item.id) },
                            onOpenSources = { verifyMode ->
                                drawerPromiseId = item.id
                                drawerVerifyMode = verifyMode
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
                            onShuffle = { vm.shuffleFeed() },
                            onDelete = { vm.deletePromise(item.id) },
                        )
                    }
                }
            }

            // Floating Top Bar with Civic Seal Logo + Office Filter Tabs
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xDC090A0C),
                            0.78f to Color(0x73090A0C),
                            1f to Color.Transparent,
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_kept_seal),
                            contentDescription = "Kept Civic Seal",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Text(
                            text = "Kept",
                            fontFamily = FontFamily.Serif,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            color = KeptColors.InkPrimary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        TopIconPill(
                            icon = Icons.Outlined.Tune,
                            contentDescription = "Filter by status",
                            showDot = state.statusFilter != StatusFilter.ALL,
                            onClick = { showStatusBar = !showStatusBar },
                        )
                        TopIconPill(
                            icon = Icons.Outlined.Shuffle,
                            contentDescription = "Shuffle feed",
                            onClick = { vm.shuffleFeed() },
                        )

                        val signedInUser = state.user
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xB8111316),
                            border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                            modifier = Modifier
                                .height(34.dp)
                                .clickable {
                                    if (signedInUser != null) {
                                        vm.signOut()
                                    } else {
                                        vm.signInManually(activity)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (signedInUser != null) {
                                        Icons.AutoMirrored.Outlined.Logout
                                    } else {
                                        Icons.AutoMirrored.Outlined.Login
                                    },
                                    contentDescription = null,
                                    tint = KeptColors.InkPrimary,
                                    modifier = Modifier.size(14.dp),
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

                // Role Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RoleFilter.entries.forEach { tab ->
                        val active = state.roleFilter == tab
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) KeptColors.InkPrimary else Color(0x8F111316),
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
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) KeptColors.StudioBg else KeptColors.InkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                if (showStatusBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusFilter.entries.forEach { tab ->
                            val active = state.statusFilter == tab
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) KeptColors.InkPrimary else Color(0xB8111316),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color.Transparent else KeptColors.BorderSubtle,
                                ),
                                modifier = Modifier.clickable { vm.setStatusFilter(tab) },
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) KeptColors.StudioBg else KeptColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Native Navigation Dock
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                color = Color(0xEB0A0B0D),
                border = BorderStroke(0.5.dp, KeptColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DockButton(
                        icon = Icons.Outlined.Shuffle,
                        label = "Feed",
                        active = state.roleFilter != RoleFilter.SAVED,
                        onClick = { vm.setRoleFilter(RoleFilter.ALL) },
                    )
                    DockButton(
                        icon = Icons.Rounded.Verified,
                        label = "Verify",
                        active = false,
                        enabled = activePromise != null,
                        onClick = {
                            activePromise?.let {
                                drawerPromiseId = it.id
                                drawerVerifyMode = true
                            }
                        },
                    )
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KeptColors.WarmGold)
                            .clickable { postSheetOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Log a new promise",
                            tint = KeptColors.WarmGoldInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    DockButton(
                        icon = Icons.Outlined.BookmarkBorder,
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

    // Bottom Sheets
    if (drawerPromise != null) {
        SourcesBottomSheet(
            promise = drawerPromise,
            verifications = state.verificationsByPromise[drawerPromise.id].orEmpty(),
            initialShowForm = drawerVerifyMode,
            currentUserId = state.user?.uid,
            onDismiss = { drawerPromiseId = null },
            onSubmitVerification = { verdict, url, title, domain, note ->
                vm.submitVerification(
                    activity = activity,
                    promiseId = drawerPromise.id,
                    verdict = verdict,
                    sourceUrl = url,
                    sourceTitle = title,
                    sourceDomain = domain,
                    note = note,
                )
            },
            onDeleteVerification = { verId -> vm.deleteVerification(verId) },
        )
    }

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
private fun TopIconPill(
    icon: ImageVector,
    contentDescription: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xB8111316))
            .border(1.dp, KeptColors.BorderSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = KeptColors.InkPrimary,
            modifier = Modifier.size(16.dp),
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(KeptColors.WarmGold),
            )
        }
    }
}

@Composable
private fun DockButton(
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
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
    }
}
