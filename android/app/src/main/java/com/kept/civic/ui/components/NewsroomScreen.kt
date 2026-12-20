package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.data.Newsroom
import com.kept.civic.model.CommunityKind
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsStatus
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

// ---------------------------------------------------------------------------------------------
// Labels shared by the Newsroom screens
// ---------------------------------------------------------------------------------------------

/**
 * What kind of report it is. Neutral grey for reporting; opinion is inverted so it can never be
 * mistaken for news. Status colors are kept for promise outcomes only.
 */
@Composable
fun NewsKindLabel(kind: NewsKind, modifier: Modifier = Modifier) {
    val opinion = kind == NewsKind.OPINION
    Text(
        text = kind.label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = if (opinion) KeptColors.Canvas else KeptColors.InkSecondary,
        modifier = modifier
            .clip(CircleShape)
            .background(if (opinion) KeptColors.InkPrimary else KeptColors.SurfaceElevated)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** A developing story: a white dot and the word, no alarm colors. */
@Composable
fun DevelopingLabel() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(KeptColors.InkPrimary))
        Text(
            "DEVELOPING",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = KeptColors.InkPrimary,
        )
    }
}

/** Where a report is in the editorial process, for the people working on it. */
@Composable
fun NewsStatusLabel(status: NewsStatus) {
    Text(
        text = status.label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (status == NewsStatus.RETURNED) KeptColors.InkPrimary else KeptColors.InkSecondary,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (status == NewsStatus.RETURNED) KeptColors.HairlineStrong else KeptColors.SurfaceElevated)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

fun bylineText(post: NewsPost): String {
    val names = post.byline.map { it.name }
    return when (names.size) {
        1 -> names[0]
        2 -> "${names[0]} and ${names[1]}"
        else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
    }
}

private fun sourcesText(n: Int) = if (n == 1) "1 source" else "$n sources"

/** A report in a list: labels, headline, a short excerpt and the byline. */
@Composable
fun NewsCard(post: NewsPost, onClick: () -> Unit, modifier: Modifier = Modifier, showStatus: Boolean = false) {
    KeptCard(modifier = modifier, onClick = onClick, spacing = KeptSpace.s) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NewsKindLabel(post.kind)
            if (Newsroom.isBreakingNow(post)) DevelopingLabel()
            Spacer(Modifier.weight(1f))
            if (showStatus && !post.isPublished) NewsStatusLabel(post.status) else MetaText(post.section.label, maxLines = 1)
        }
        Text(
            text = post.headline.ifBlank { "Untitled draft" },
            style = MaterialTheme.typography.titleMedium,
            color = KeptColors.InkPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        val rating = post.rating
        if (post.kind == NewsKind.FACT_CHECK && rating != null) {
            Text(
                text = "Finding: ${rating.label}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkPrimary,
            )
        }
        if (post.body.isNotBlank()) {
            Text(
                text = Newsroom.excerpt(post.body, 160),
                style = MaterialTheme.typography.bodySmall,
                color = KeptColors.InkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val date = if (post.isPublished) formatShortDate(post.publishedAt) else "Updated ${formatShortDate(post.updatedAt)}"
        val corrected = if (post.corrections.isNotEmpty()) " · Corrected" else ""
        MetaText("${bylineText(post)} · $date · ${sourcesText(post.sources.size)}$corrected", maxLines = 1)
    }
}

/** What a discussion has gathered, for its card and page. */
data class ThreadStats(val replies: Int, val sources: Int, val investigationId: String?)

@Composable
fun ThreadCard(thread: CommunityThread, stats: ThreadStats, onClick: () -> Unit, modifier: Modifier = Modifier) {
    KeptCard(modifier = modifier, onClick = onClick, spacing = KeptSpace.s) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                thread.kind.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = KeptColors.InkSecondary,
            )
            Spacer(Modifier.weight(1f))
            when {
                stats.investigationId != null -> MetaText("Became an investigation", maxLines = 1)
                stats.sources >= Newsroom.THREAD_SOURCES_FOR_INVESTIGATION -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LucideSparklesIcon(tint = KeptColors.InkPrimary, modifier = Modifier.size(13.dp))
                    Text("Ready to investigate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = KeptColors.InkPrimary)
                }
            }
        }
        Text(thread.title, style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            Newsroom.excerpt(thread.body, 140),
            style = MaterialTheme.typography.bodySmall,
            color = KeptColors.InkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val replies = if (stats.replies == 1) "1 reply" else "${stats.replies} replies"
        MetaText("${thread.authorName} · ${formatShortDate(thread.createdAt)} · $replies · ${sourcesText(stats.sources)}", maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------
// The Newsroom page: Newsroom, Community and the person's own desk
// ---------------------------------------------------------------------------------------------

@Composable
fun NewsroomScreen(
    tab: Int,
    onTab: (Int) -> Unit,
    feed: List<NewsPost>,
    threads: List<CommunityThread>,
    statsFor: (CommunityThread) -> ThreadStats,
    desk: List<NewsPost>,
    currentUserId: String?,
    isModerator: Boolean,
    reviewCount: Int,
    deskNeedsAttention: Boolean,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenThread: (String) -> Unit,
    onWrite: () -> Unit,
    onStartThread: () -> Unit,
    onSignIn: () -> Unit,
    onRespondInvite: (NewsPost, Boolean) -> Unit,
    onOpenReviewQueue: () -> Unit,
) {
    var kindFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var threadFilter by rememberSaveable { mutableStateOf<String?>(null) }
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
                    Text(
                        when (tab) {
                            0 -> "Kept Newsroom"
                            1 -> "Kept Community"
                            else -> "Your desk"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = KeptColors.InkPrimary,
                    )
                    MetaText(
                        when (tab) {
                            0 -> "Reporting with sources. A moderator checks every report before it's published."
                            1 -> "Discussions, questions and observations. A discussion with enough sources can become an investigation."
                            else -> "Your drafts, reports in review and invitations to co-write."
                        },
                        maxLines = 3,
                    )
                }
            }
            item {
                PillTabs(
                    labels = listOf("Newsroom", "Community", if (deskNeedsAttention) "Yours •" else "Yours"),
                    selectedIndex = tab,
                    onSelect = onTab,
                    modifier = Modifier.padding(top = KeptSpace.l, bottom = KeptSpace.s),
                )
            }
            when (tab) {
                0 -> {
                    item {
                        val options = listOf<NewsKind?>(null) + NewsKind.entries
                        ChoiceChips(
                            options = options,
                            selected = NewsKind.entries.firstOrNull { it.value == kindFilter },
                            label = { it?.plural ?: "All" },
                            onSelect = { kindFilter = it?.value },
                            modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s),
                        )
                    }
                    val shown = feed.filter { kindFilter == null || it.kind.value == kindFilter }
                    if (shown.isEmpty()) {
                        item {
                            EmptyNote(
                                "Nothing published here yet. Write the first one.",
                                modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m),
                            )
                        }
                    }
                    items(shown, key = { "post:${it.id}" }) { post ->
                        NewsCard(post, onClick = { onOpenPost(post.id) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                    }
                    item {
                        Box(Modifier.padding(KeptSpace.screen)) {
                            PrimaryButton("Write a story", onClick = onWrite, icon = KeptIcon.PENCIL, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                1 -> {
                    item {
                        val options = listOf<CommunityKind?>(null) + CommunityKind.entries
                        ChoiceChips(
                            options = options,
                            selected = CommunityKind.entries.firstOrNull { it.value == threadFilter },
                            label = { it?.label ?: "All" },
                            onSelect = { threadFilter = it?.value },
                            modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s),
                        )
                    }
                    val shown = threads.filter { threadFilter == null || it.kind.value == threadFilter }
                    if (shown.isEmpty()) {
                        item {
                            EmptyNote(
                                "No discussions yet. Ask a question or share what you've seen.",
                                modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.m),
                            )
                        }
                    }
                    items(shown, key = { "thread:${it.id}" }) { thread ->
                        ThreadCard(
                            thread,
                            statsFor(thread),
                            onClick = { onOpenThread(thread.id) },
                            modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp),
                        )
                    }
                    item {
                        Box(Modifier.padding(KeptSpace.screen)) {
                            PrimaryButton("Start a discussion", onClick = onStartThread, icon = KeptIcon.MESSAGES, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                else -> {
                    if (currentUserId == null) {
                        item {
                            Column(
                                Modifier.padding(KeptSpace.screen),
                                verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
                            ) {
                                EmptyNote("Sign in to write stories, keep drafts and co-write with others.")
                                PrimaryButton("Sign in", onClick = onSignIn, icon = KeptIcon.USER, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    } else {
                        if (isModerator) {
                            item {
                                KeptCard(
                                    onClick = onOpenReviewQueue,
                                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
                                        KeptAnimatedIcon(KeptIcon.LIST_CHECKS, KeptColors.InkPrimary, Modifier.size(22.dp), playOnAppear = true)
                                        Column(Modifier.weight(1f)) {
                                            Text("Reports to review", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                                            MetaText(if (reviewCount == 0) "Nothing waiting" else "$reviewCount waiting for a decision")
                                        }
                                        KeptAnimatedIcon(KeptIcon.ARROW_RIGHT, KeptColors.InkMuted, Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        val invites = desk.filter { it.isInvited(currentUserId) }
                        if (invites.isNotEmpty()) {
                            item { SectionHeader("Invitations", modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s)) }
                            items(invites, key = { "invite:${it.id}" }) { post ->
                                KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                                    MetaText("${post.authorName} invited you to co-write")
                                    Text(
                                        post.headline.ifBlank { "Untitled draft" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KeptColors.InkPrimary,
                                        modifier = Modifier.clickable { onOpenPost(post.id) },
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                                        PrimaryButton("Accept", onClick = { onRespondInvite(post, true) }, modifier = Modifier.weight(1f))
                                        SecondaryButton("Decline", onClick = { onRespondInvite(post, false) }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        val mine = desk.filter { it.isAuthor(currentUserId) }
                        item { SectionHeader("Your reports", modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s)) }
                        if (mine.isEmpty()) {
                            item {
                                EmptyNote(
                                    "Nothing yet. Drafts stay private until a moderator publishes them.",
                                    modifier = Modifier.padding(horizontal = KeptSpace.screen),
                                )
                            }
                        }
                        items(mine, key = { "mine:${it.id}" }) { post ->
                            NewsCard(post, onClick = { onOpenPost(post.id) }, showStatus = true, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                        }
                        item {
                            Box(Modifier.padding(KeptSpace.screen)) {
                                PrimaryButton("Write a story", onClick = onWrite, icon = KeptIcon.PENCIL, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
            item {
                MetaText(
                    Newsroom.PHILOSOPHY,
                    maxLines = 4,
                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s),
                )
            }
            item { Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xxl)) }
        }
        PageTopBar(
            onBack = onBack,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        ) {
            CircleIconButton(
                icon = if (tab == 1) KeptIcon.MESSAGES else KeptIcon.PENCIL,
                contentDescription = if (tab == 1) "Start a discussion" else "Write a story",
                onClick = if (tab == 1) onStartThread else onWrite,
                container = KeptColors.Surface,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The "+" chooser
// ---------------------------------------------------------------------------------------------

@Composable
fun CreateChooserSheet(
    onTrackPromise: () -> Unit,
    onWriteStory: () -> Unit,
    onStartDiscussion: () -> Unit,
    onDismiss: () -> Unit,
) {
    KeptSheet(onDismiss = onDismiss, title = "Add to Kept") {
        Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
            ChooserRow(KeptIcon.FLAG, "Track a promise", "A public promise by an official, with its source.") {
                onDismiss()
                onTrackPromise()
            }
            ChooserRow(KeptIcon.NEWSPAPER, "Write a story", "News, an investigation, an update, opinion or a fact check, with sources.") {
                onDismiss()
                onWriteStory()
            }
            ChooserRow(KeptIcon.MESSAGES, "Start a discussion", "A question, an observation or a lead for the community.") {
                onDismiss()
                onStartDiscussion()
            }
        }
        MetaText(Newsroom.PHILOSOPHY, maxLines = 4)
    }
}

@Composable
private fun ChooserRow(icon: KeptIcon, title: String, detail: String, onClick: () -> Unit) {
    var tick by remember { mutableStateOf(0) }
    KeptCard(
        onClick = {
            tick += 1
            onClick()
        },
        padding = KeptSpace.l,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(KeptColors.SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                KeptAnimatedIcon(icon, KeptColors.InkPrimary, Modifier.size(20.dp), trigger = tick, playOnAppear = true)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                MetaText(detail)
            }
        }
    }
}

/** Shown when a report or discussion is gone, or this person can no longer see it. */
@Composable
fun UnavailablePage(text: String, onBack: () -> Unit) {
    FullScreenPage(onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
            verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
        ) {
            Text("Not available", style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
            MetaText(text, maxLines = 4)
        }
        PageTopBar(onBack = onBack, modifier = Modifier.statusBarsPadding())
    }
}
