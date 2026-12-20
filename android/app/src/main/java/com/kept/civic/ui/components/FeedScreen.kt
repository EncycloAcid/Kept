package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PromiseStatus
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

private val BottomBarHeight = 64.dp

/** The home screen: a full-screen vertical feed with a slim top bar and a three-item bottom bar. */
@Composable
fun FeedScreen(
    feed: List<CivicPromise>,
    loading: Boolean,
    pagerState: PagerState,
    statusFor: (CivicPromise) -> PromiseStatus,
    saveCountFor: (CivicPromise) -> Int,
    isSaved: (CivicPromise) -> Boolean,
    savingId: String?,
    highlightFor: (CivicPromise) -> String?,
    filterLabel: String?,
    userName: String?,
    savedView: Boolean,
    onOpenStory: (CivicPromise) -> Unit,
    onOpenOfficial: (CivicPromise) -> Unit,
    onSave: (CivicPromise) -> Unit,
    onShare: (CivicPromise) -> Unit,
    onMore: (CivicPromise) -> Unit,
    onOpenFilter: () -> Unit,
    onClearFilter: () -> Unit,
    onOpenAccount: () -> Unit,
    onNewPromise: () -> Unit,
    onExplore: () -> Unit,
    onFeedHome: () -> Unit,
    onArchive: () -> Unit = {},
    onNewsroom: () -> Unit = {},
    newsDot: Boolean = false,
    /** The bar's "+" button. Without it, "+" posts a promise. */
    onCreate: (() -> Unit)? = null,
    snackbarHost: @Composable () -> Unit = {},
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val slidePadding = PaddingValues(bottom = navBottom + BottomBarHeight)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeptColors.Canvas),
    ) {
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LucideSearchIcon(
                    tint = KeptColors.InkSecondary,
                    loop = true,
                    modifier = Modifier.size(34.dp),
                )
            }

            feed.isEmpty() -> EmptyFeed(
                savedView = savedView,
                filtered = filterLabel != null,
                onClearFilter = onClearFilter,
                onNewPromise = onNewPromise,
            )

            else -> VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { idx -> feed[idx].id },
            ) { page ->
                val item = feed[page]
                PromiseReelSlide(
                    promise = item,
                    effectiveStatus = statusFor(item),
                    saveCount = saveCountFor(item),
                    isSaved = isSaved(item),
                    isSaving = savingId == item.id,
                    contentPadding = slidePadding,
                    highlightLabel = highlightFor(item),
                    onOpenStory = { onOpenStory(item) },
                    onOpenOfficial = { onOpenOfficial(item) },
                    onSave = { onSave(item) },
                    onShare = { onShare(item) },
                    onMore = { onMore(item) },
                )
            }
        }

        FeedTopBar(
            filterLabel = filterLabel,
            userName = userName,
            onOpenFilter = onOpenFilter,
            onClearFilter = onClearFilter,
            onOpenAccount = onOpenAccount,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + BottomBarHeight + KeptSpace.s),
        ) {
            snackbarHost()
        }

        FeedBottomBar(
            onFeedHome = onFeedHome,
            onNewPromise = onCreate ?: onNewPromise,
            onExplore = onExplore,
            onNewsroom = onNewsroom,
            newsDot = newsDot,
            onArchive = onArchive,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun FeedTopBar(
    filterLabel: String?,
    userName: String?,
    onOpenFilter: () -> Unit,
    onClearFilter: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = KeptSpace.screen, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KeptWordmark()
        if (filterLabel != null) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(KeptColors.GlassDark)
                    .clickable(onClick = onClearFilter)
                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(filterLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = KeptColors.InkPrimary)
                Icon(Icons.Rounded.Close, contentDescription = "Clear filter", tint = KeptColors.InkSecondary, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(
            icon = KeptIcon.SLIDERS,
            contentDescription = "Filter",
            onClick = onOpenFilter,
            showDot = filterLabel != null,
        )
        if (userName != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(KeptColors.GlassDark)
                    .clickable(onClick = onOpenAccount)
                    .semantics { contentDescription = "Your account" },
                contentAlignment = Alignment.Center,
            ) {
                Avatar(name = userName, size = 30.dp, container = KeptColors.SurfaceElevated)
            }
        } else {
            CircleIconButton(icon = KeptIcon.USER, contentDescription = "Sign in", onClick = onOpenAccount)
        }
    }
}

@Composable
private fun FeedBottomBar(
    onFeedHome: () -> Unit,
    onNewPromise: () -> Unit,
    onExplore: () -> Unit,
    onNewsroom: () -> Unit,
    newsDot: Boolean,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var globeTick by remember { mutableStateOf(0) }
    var newsTick by remember { mutableStateOf(0) }
    var archiveTick by remember { mutableStateOf(0) }
    var plusTick by remember { mutableStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 1f to Color(0xE60B0C0F)))
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BottomBarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomItem(icon = KeptIcon.HOUSE, label = "Feed", active = true, onClick = onFeedHome, modifier = Modifier.weight(1f))
            BottomCustomItem(
                label = "Explore",
                active = false,
                onClick = {
                    globeTick += 1
                    onExplore()
                },
                modifier = Modifier.weight(1f),
            ) { tint ->
                LucideGlobeIcon(
                    tint = tint,
                    trigger = globeTick,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KeptColors.InkPrimary)
                        .clickable {
                            plusTick += 1
                            onNewPromise()
                        }
                        .semantics { contentDescription = "Add to Kept" },
                    contentAlignment = Alignment.Center,
                ) {
                    LucidePlusIcon(tint = KeptColors.Canvas, trigger = plusTick, modifier = Modifier.size(24.dp))
                }
            }
            BottomCustomItem(
                label = "News",
                active = false,
                onClick = {
                    newsTick += 1
                    onNewsroom()
                },
                modifier = Modifier.weight(1f),
            ) { tint ->
                Box {
                    LucideNewspaperIcon(tint = tint, trigger = newsTick, modifier = Modifier.size(24.dp))
                    if (newsDot) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KeptColors.Accent),
                        )
                    }
                }
            }
            BottomCustomItem(
                label = "Archive",
                active = false,
                onClick = {
                    archiveTick += 1
                    onArchive()
                },
                modifier = Modifier.weight(1f),
            ) { tint ->
                LucideArchiveIcon(
                    tint = tint,
                    trigger = archiveTick,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** A bottom-bar tab whose icon plays when tapped. */
@Composable
private fun BottomItem(
    icon: KeptIcon,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tick by remember { mutableStateOf(0) }
    BottomCustomItem(
        label = label,
        active = active,
        onClick = {
            tick += 1
            onClick()
        },
        modifier = modifier,
    ) { tint ->
        KeptAnimatedIcon(icon, tint, Modifier.size(24.dp), trigger = tick)
    }
}

@Composable
private fun BottomCustomItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Color) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val tint = if (active) KeptColors.InkPrimary else KeptColors.InkSecondary
        iconContent(tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun EmptyFeed(savedView: Boolean, filtered: Boolean, onClearFilter: () -> Unit, onNewPromise: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = when {
                savedView -> "Nothing saved yet"
                filtered -> "No matches"
                else -> "No promises yet"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = KeptColors.InkPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                savedView -> "Tap the bookmark on any promise to keep it here."
                filtered -> "Try a different filter."
                else -> "Be the first to post one, with a source."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = KeptColors.InkSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(KeptSpace.xl))
        if (filtered) {
            SecondaryButton(text = "Clear filter", onClick = onClearFilter)
        } else {
            PrimaryButton(text = "Post a promise", onClick = onNewPromise, icon = KeptIcon.PLUS)
        }
    }
}
