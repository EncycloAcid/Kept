package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.CoverageAnalysis
import com.kept.civic.data.Newsroom
import com.kept.civic.data.OutletDirectory
import com.kept.civic.data.SourceAssessment
import com.kept.civic.data.StorySource
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.NewsAction
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsEvidence
import com.kept.civic.model.NewsEvidenceType
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsStatus
import com.kept.civic.model.NewsVersion
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

/** A report's page: the story, its sources, corrections, evidence from others and its editorial history. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsPostScreen(
    post: NewsPost,
    evidence: List<NewsEvidence>,
    relatedPromises: List<Pair<CivicPromise, PromiseStatus>>,
    relatedPosts: List<NewsPost>,
    fromThread: CommunityThread?,
    ratings: List<SourceRating>,
    currentUserId: String?,
    isModerator: Boolean,
    onBack: () -> Unit,
    onOpenAuthor: (NewsPerson) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onEdit: () -> Unit,
    onRevise: () -> Unit,
    onSubmit: suspend () -> Boolean,
    onWithdraw: () -> Unit,
    onDeleteDraft: () -> Unit,
    onRespondInvite: (Boolean) -> Unit,
    onLeave: () -> Unit,
    onDecide: suspend (NewsStatus, String) -> Boolean,
    onCorrect: suspend (String) -> Boolean,
    onAddEvidence: suspend (NewsEvidenceType, String, String, String, String) -> Boolean,
    onRemove: (String) -> Unit,
    onRemoveEvidence: (String, String) -> Unit,
    onRateSource: (String, RatingDimension, String) -> Unit,
    onSaveSourceOrigin: suspend (String, String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val isAuthor = post.isAuthor(currentUserId)
    val isOwner = currentUserId != null && currentUserId == post.ownerId
    val isInvited = post.isInvited(currentUserId)
    val removedByModerator = post.removal != null && post.removal.by != post.ownerId
    val draftView = NewsDraft.of(post)

    var sheet by remember { mutableStateOf<PostSheet?>(null) }
    var openSource by remember { mutableStateOf<StorySource?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }

    val sources = remember(post.sources) {
        post.sources.map { s ->
            StorySource(
                url = s.url,
                key = SourceKeys.key(s.url),
                title = s.title,
                domain = Newsroom.displayDomain(s),
                usedFor = s.kind.label,
                outlet = OutletDirectory.identify(s.url),
            )
        }
    }
    val assessments = remember(sources, ratings) { CoverageAnalysis.assessAll(sources, ratings) }

    FullScreenPage(onBack = onBack) {
        LazyColumn(Modifier.fillMaxSize()) {
            // Labels and headline
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen, bottom = KeptSpace.l),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NewsKindLabel(post.kind)
                        if (Newsroom.isBreakingNow(post)) DevelopingLabel()
                        Spacer(Modifier.weight(1f))
                        MetaText(post.section.label, maxLines = 1)
                    }
                    if (post.kind == NewsKind.OPINION) Notice(Newsroom.OPINION_LABEL)
                    Text(
                        post.headline.ifBlank { "Untitled draft" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = KeptColors.InkPrimary,
                    )
                    Byline(post, onOpenAuthor)
                    StatusBanner(post, isAuthor || isModerator)
                    if (post.removal != null) {
                        Notice(
                            buildString {
                                append("Removed from the Newsroom on ${formatShortDate(post.removal.at)}")
                                append(if (removedByModerator) " by a Kept moderator." else " by its author.")
                                if (post.removal.reason.isNotBlank()) append(" Reason: ${post.removal.reason}")
                                append(" Kept keeps it, marked as removed.")
                            },
                        )
                    }
                    if (post.corrections.isNotEmpty()) {
                        MetaText(
                            if (post.corrections.size == 1) "This report has been corrected. See the correction below." else "This report has ${post.corrections.size} corrections. See them below.",
                            maxLines = 2,
                        )
                    }
                }
            }

            // Invitation
            if (isInvited) {
                item {
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s)) {
                        Text("${post.authorName} invited you to co-write this report", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                        MetaText("Co-authors can edit the draft and send it for review. Your public name goes on the byline.", maxLines = 3)
                        Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                            PrimaryButton("Accept", onClick = { onRespondInvite(true) }, modifier = Modifier.weight(1f))
                            SecondaryButton("Decline", onClick = { onRespondInvite(false) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Fact check
            val rating = post.rating
            if (post.kind == NewsKind.FACT_CHECK && post.claim.isNotBlank()) {
                item {
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.s)) {
                        FieldLabel("The claim")
                        Text("“${post.claim}”", style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic, color = KeptColors.InkPrimary)
                        if (post.claimBy.isNotBlank()) MetaText("— ${post.claimBy}", maxLines = 3)
                        if (rating != null) {
                            Hairline(Modifier.padding(vertical = 4.dp))
                            FieldLabel("Finding")
                            Text(rating.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KeptColors.InkPrimary)
                            MetaText(rating.meaning, maxLines = 3)
                        }
                    }
                }
            }

            // The story
            if (!removedByModerator) {
                items(Newsroom.paragraphs(post.body)) { paragraph ->
                    Text(
                        paragraph,
                        style = MaterialTheme.typography.bodyLarge,
                        color = KeptColors.InkPrimary,
                        modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp),
                    )
                }
            }

            // Corrections
            if (post.corrections.isNotEmpty()) {
                item { SectionHeader("Corrections", modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl)) }
                items(post.corrections) { c ->
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                        MetaText("${formatShortDate(c.at)} · ${if (post.isAuthor(c.by)) "From ${c.byName}" else "From a Kept moderator"}")
                        Text(c.text, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
                    }
                }
            }

            // Sources
            item {
                SectionHeader(
                    "Sources (${post.sources.size})",
                    modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl, bottom = KeptSpace.s),
                )
            }
            item {
                if (sources.isEmpty()) {
                    EmptyNote("No sources yet. A report needs at least one before it can go to review.", modifier = Modifier.padding(horizontal = KeptSpace.screen))
                } else {
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen), padding = 0.dp, spacing = 0.dp) {
                        sources.forEachIndexed { i, source ->
                            if (i > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
                            SourceRow(source, assessments[source.key] ?: SourceAssessment.EMPTY) {
                                if (post.isPublished && !post.isSeed) openSource = source else onOpenUrl(source.url)
                            }
                        }
                    }
                }
            }

            // Related coverage
            if (relatedPromises.isNotEmpty() || relatedPosts.isNotEmpty() || fromThread != null) {
                item { SectionHeader("Related coverage", modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl, bottom = KeptSpace.s)) }
                if (fromThread != null) {
                    item {
                        KeptCard(onClick = { onOpenThread(fromThread.id) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                            MetaText("Started as a Community discussion")
                            Text(fromThread.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                        }
                    }
                }
                items(relatedPromises, key = { "rp:${it.first.id}" }) { (promise, status) ->
                    KeptCard(onClick = { onOpenStory(promise.id) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetaText("Kept story · ${promise.officialName}", maxLines = 1, modifier = Modifier.weight(1f))
                            StatusBadge(status)
                        }
                        Text(promise.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                items(relatedPosts, key = { "rn:${it.id}" }) { other ->
                    NewsCard(other, onClick = { onOpenPost(other.id) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                }
            }

            // Evidence from the community (built-in example reports aren't stored, so they take none)
            if (post.isPublished && post.removal == null && !post.isSeed) {
                item {
                    SectionHeader(
                        "Evidence from the community",
                        actionLabel = "Add",
                        onAction = { sheet = PostSheet.Evidence },
                        modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl, bottom = KeptSpace.s),
                    )
                }
                val live = evidence.filter { it.removal == null }
                if (live.isEmpty()) {
                    item {
                        EmptyNote(
                            "Know something this report missed, or found a mistake? Add evidence with a source. A moderator reviews it.",
                            modifier = Modifier.padding(horizontal = KeptSpace.screen),
                        )
                    }
                }
                items(live, key = { "ev:${it.id}" }) { e ->
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(e.type.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = KeptColors.InkPrimary, modifier = Modifier.weight(1f))
                            if (e.ownerId == currentUserId || isModerator) {
                                DeleteIconButton(contentDescription = "Remove evidence") { sheet = PostSheet.RemoveEvidence(e) }
                            }
                        }
                        Text(e.note, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
                        SourceLink(e.sourceDomain, e.sourceTitle, onClick = { onOpenUrl(e.sourceUrl) })
                        MetaText("${e.authorName} · ${formatShortDate(e.createdAt)}", maxLines = 1)
                    }
                }
            }

            // What the people working on it can do
            val authorActions = isAuthor && post.removal == null && (post.status != NewsStatus.DECLINED || isOwner)
            val moderatorActions = isModerator && !isAuthor &&
                (post.status == NewsStatus.IN_REVIEW || (post.isPublished && post.removal == null && !post.isSeed))
            if (authorActions || moderatorActions) item {
                Column(
                    modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.s),
                ) {
                    if (isAuthor && post.removal == null) {
                        when (post.status) {
                            NewsStatus.DRAFT, NewsStatus.RETURNED -> {
                                val ready = Newsroom.canSubmit(draftView)
                                PrimaryButton(
                                    if (submitting) "Sending…" else "Submit for review",
                                    onClick = {
                                        submitting = true
                                        scope.launch {
                                            onSubmit()
                                            submitting = false
                                        }
                                    },
                                    enabled = ready,
                                    loading = submitting,
                                    icon = KeptIcon.CHECK,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (!ready) MetaText("Open the editor to finish the checklist before review.", maxLines = 2)
                                SecondaryButton("Edit", onClick = onEdit, icon = KeptIcon.PENCIL, modifier = Modifier.fillMaxWidth())
                                if (isOwner) {
                                    TextAction("Delete draft", onClick = { confirmDelete = true }, icon = KeptIcon.TRASH, color = KeptColors.ErrorRed)
                                } else {
                                    TextAction("Leave this report", onClick = onLeave, icon = KeptIcon.LOG_OUT, color = KeptColors.InkSecondary)
                                }
                            }
                            NewsStatus.IN_REVIEW -> {
                                SecondaryButton("Withdraw from review", onClick = onWithdraw, icon = KeptIcon.REPLY, modifier = Modifier.fillMaxWidth())
                                MetaText("Withdrawing puts it back in your drafts so you can keep working on it.", maxLines = 2)
                            }
                            NewsStatus.PUBLISHED -> {
                                SecondaryButton("Revise", onClick = onRevise, icon = KeptIcon.PENCIL, modifier = Modifier.fillMaxWidth())
                                SecondaryButton("Add a correction", onClick = { sheet = PostSheet.Correction }, icon = KeptIcon.FLAG, modifier = Modifier.fillMaxWidth())
                                MetaText("Revisions keep the earlier text readable. Corrections stay on the report for good.", maxLines = 2)
                                if (isOwner) {
                                    TextAction("Remove from the Newsroom", onClick = { sheet = PostSheet.Remove }, icon = KeptIcon.ARCHIVE, color = KeptColors.InkSecondary)
                                }
                            }
                            NewsStatus.DECLINED -> {
                                if (isOwner) TextAction("Delete", onClick = { confirmDelete = true }, icon = KeptIcon.TRASH, color = KeptColors.ErrorRed)
                            }
                        }
                    }
                    if (isModerator && !isAuthor) {
                        if (post.status == NewsStatus.IN_REVIEW) {
                            ModeratorPanel(draftView) { sheet = PostSheet.Decision(it) }
                        }
                        if (post.isPublished && post.removal == null && !post.isSeed) {
                            SecondaryButton("Add a correction as moderator", onClick = { sheet = PostSheet.Correction }, icon = KeptIcon.FLAG, modifier = Modifier.fillMaxWidth())
                            TextAction("Remove with a reason", onClick = { sheet = PostSheet.Remove }, icon = KeptIcon.ARCHIVE, color = KeptColors.ErrorRed)
                        }
                    }
                }
            }

            // Editorial history
            if (post.history.isNotEmpty() || post.previousVersions.isNotEmpty()) {
                item { SectionHeader("Editorial history", modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.xl, bottom = KeptSpace.s)) }
                item {
                    KeptCard(modifier = Modifier.padding(horizontal = KeptSpace.screen)) {
                        post.history.asReversed().forEachIndexed { i, h ->
                            if (i > 0) Hairline(Modifier.padding(vertical = 2.dp))
                            val who = when {
                                h.action.byModerator -> "a Kept moderator"
                                h.action == NewsAction.CORRECTED && !post.isAuthor(h.by) -> "a Kept moderator"
                                else -> post.byline.firstOrNull { it.uid == h.by }?.name ?: "an author"
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(h.action.label, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary)
                                MetaText("${formatShortDate(h.at)} · by $who", maxLines = 1)
                                if (h.note.isNotBlank()) Text(h.note, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary)
                            }
                        }
                    }
                }
                if (post.previousVersions.isNotEmpty()) {
                    item {
                        FieldLabel(
                            "Earlier versions",
                            modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.l, bottom = 4.dp),
                        )
                    }
                    items(post.previousVersions.asReversed()) { v ->
                        KeptCard(
                            onClick = { sheet = PostSheet.Version(v) },
                            modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 4.dp),
                        ) {
                            MetaText("Saved ${formatShortDate(v.savedAt)}")
                            Text(v.headline, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item {
                MetaText(
                    Newsroom.REVIEW_PROMISE,
                    maxLines = 4,
                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.xl),
                )
            }
            item { Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xl)) }
        }
        PageTopBar(
            onBack = onBack,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }

    when (val s = sheet) {
        null -> Unit
        PostSheet.Evidence -> EvidenceSheet(
            onSubmit = { type, url, title, domain, note -> onAddEvidence(type, url, title, domain, note).also { if (it) sheet = null } },
            onDismiss = { sheet = null },
        )
        PostSheet.Correction -> TextEntrySheet(
            title = if (isAuthor) "Add a correction" else "Correction from a moderator",
            intro = "Say plainly what was wrong and what's right. Corrections appear on the report and can't be edited or removed.",
            label = "Correction",
            minLength = 10,
            maxLength = 500,
            action = "Publish correction",
            onSubmit = { text -> onCorrect(text).also { if (it) sheet = null } },
            onDismiss = { sheet = null },
        )
        is PostSheet.Decision -> TextEntrySheet(
            title = when (s.status) {
                NewsStatus.PUBLISHED -> "Publish this report"
                NewsStatus.RETURNED -> "Return for changes"
                else -> "Don't publish"
            },
            intro = when (s.status) {
                NewsStatus.PUBLISHED -> "Say what you checked. Your note goes in the public editorial history."
                NewsStatus.RETURNED -> "Tell the authors what to fix. They'll see your note and can resubmit."
                else -> "Give the reason. It's recorded with the report, and the authors can see it."
            },
            label = "Your reason",
            minLength = 10,
            maxLength = 500,
            action = when (s.status) {
                NewsStatus.PUBLISHED -> "Publish"
                NewsStatus.RETURNED -> "Return"
                else -> "Don't publish"
            },
            onSubmit = { note -> onDecide(s.status, note).also { if (it) sheet = null } },
            onDismiss = { sheet = null },
        )
        PostSheet.Remove -> TextEntrySheet(
            title = "Remove from the Newsroom",
            intro = REMOVE_EXPLAINER + if (isModerator && !isOwner) " Moderators must give a reason." else "",
            label = if (isModerator && !isOwner) "Reason" else "Reason (optional)",
            minLength = if (isModerator && !isOwner) 10 else 0,
            maxLength = 200,
            action = "Remove",
            onSubmit = { reason ->
                onRemove(reason)
                sheet = null
                true
            },
            onDismiss = { sheet = null },
        )
        is PostSheet.RemoveEvidence -> TextEntrySheet(
            title = "Remove this evidence",
            intro = REMOVE_EXPLAINER,
            label = if (s.evidence.ownerId == currentUserId) "Reason (optional)" else "Reason",
            minLength = if (s.evidence.ownerId == currentUserId) 0 else 10,
            maxLength = 200,
            action = "Remove",
            onSubmit = { reason ->
                onRemoveEvidence(s.evidence.id, reason)
                sheet = null
                true
            },
            onDismiss = { sheet = null },
        )
        is PostSheet.Version -> KeptSheet(onDismiss = { sheet = null }, title = "Earlier version") {
            MetaText("Saved ${formatShortDate(s.version.savedAt)} · replaced by a revision")
            Text(s.version.headline, style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary)
            if (s.version.claim.isNotBlank()) MetaText("Claim: “${s.version.claim}”", maxLines = 4)
            Newsroom.paragraphs(s.version.body).forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
            }
            FieldLabel("Sources then")
            s.version.sources.forEach { src -> SourceLink(src.domain, src.title, onClick = { onOpenUrl(src.url) }) }
        }
    }

    openSource?.let { source ->
        val mine = ratings.firstOrNull { it.id == SourceKeys.ratingDocId(post.id, source.url, currentUserId.orEmpty()) }
        SourceSheet(
            source = source,
            assessment = assessments[source.key] ?: SourceAssessment.EMPTY,
            mine = mine,
            isSignedIn = currentUserId != null,
            onRate = { dimension, value -> onRateSource(source.url, dimension, value) },
            onSaveOrigin = { basedOn -> onSaveSourceOrigin(source.url, basedOn) },
            onOpenUrl = onOpenUrl,
            onDismiss = { openSource = null },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this draft?",
            text = "It was never published, so it's deleted for good. Co-authors lose it too.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                onDeleteDraft()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

private sealed interface PostSheet {
    data object Evidence : PostSheet
    data object Correction : PostSheet
    data object Remove : PostSheet
    data class RemoveEvidence(val evidence: NewsEvidence) : PostSheet
    data class Decision(val status: NewsStatus) : PostSheet
    data class Version(val version: NewsVersion) : PostSheet
}

@Composable
private fun Notice(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = KeptColors.InkPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KeptColors.SurfaceElevated)
            .padding(horizontal = KeptSpace.m, vertical = 10.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Byline(post: NewsPost, onOpenAuthor: (NewsPerson) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            post.byline.forEach { person ->
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenAuthor(person) }
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Avatar(person.name, size = 28.dp)
                    Text(person.name, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary)
                }
            }
        }
        val parts = buildList {
            if (post.isPublished) add("Published ${formatShortDate(post.publishedAt)}")
            if (post.revisionCount > 1) add("Revised ${formatShortDate(post.updatedAt)}")
            if (!post.isPublished) add("Updated ${formatShortDate(post.updatedAt)}")
            add(if (post.sources.size == 1) "1 source" else "${post.sources.size} sources")
        }
        MetaText(parts.joinToString(" · "), maxLines = 2)
    }
}

/** Where an unpublished report stands, with the moderator's note when there is one. */
@Composable
private fun StatusBanner(post: NewsPost, canSee: Boolean) {
    if (post.isPublished || !canSee) return
    val text = when (post.status) {
        NewsStatus.DRAFT -> "Only the authors can see it until a moderator publishes it."
        NewsStatus.IN_REVIEW -> "A moderator is checking it for spam and basic policy and reviewing its sources."
        NewsStatus.RETURNED -> "From the moderator: ${post.reviewNote}"
        NewsStatus.DECLINED -> "From the moderator: ${post.reviewNote}"
        NewsStatus.PUBLISHED -> return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NewsStatusLabel(post.status)
        Notice(text)
    }
}

/** For moderators: Kept's automatic check and the checklist, then the decision. */
@Composable
private fun ModeratorPanel(draft: NewsDraft, onDecide: (NewsStatus) -> Unit) {
    KeptCard {
        Text("Your review", style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
        MetaText("Check it for spam and basic policy, and open each source. Your note is public.", maxLines = 3)
        ReadinessList(draft)
        Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
            PrimaryButton("Publish", onClick = { onDecide(NewsStatus.PUBLISHED) }, modifier = Modifier.weight(1f))
            SecondaryButton("Return", onClick = { onDecide(NewsStatus.RETURNED) }, modifier = Modifier.weight(1f))
        }
        TextAction("Don't publish", onClick = { onDecide(NewsStatus.DECLINED) }, icon = null, color = KeptColors.ErrorRed)
    }
}

/** The checklist and Kept's automatic check for a report. */
@Composable
fun ReadinessList(draft: NewsDraft) {
    val checks = Newsroom.readiness(draft)
    val issues = Newsroom.precheck(draft)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        checks.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (c.met) KeptColors.InkPrimary else KeptColors.SurfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    if (c.met) LucideCheckIcon(tint = KeptColors.Canvas, modifier = Modifier.size(12.dp))
                }
                Text(c.label, style = MaterialTheme.typography.bodySmall, color = if (c.met) KeptColors.InkPrimary else KeptColors.InkSecondary)
            }
        }
        issues.forEach { issue ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeptAnimatedIcon(KeptIcon.INFO, if (issue.blocking) KeptColors.ErrorRed else KeptColors.InkSecondary, Modifier.size(18.dp))
                Text(issue.text, style = MaterialTheme.typography.bodySmall, color = if (issue.blocking) KeptColors.ErrorRed else KeptColors.InkSecondary)
            }
        }
    }
}

/** A sheet with one text field: corrections, moderator notes, removal reasons. */
@Composable
fun TextEntrySheet(
    title: String,
    intro: String,
    label: String,
    minLength: Int,
    maxLength: Int,
    action: String,
    onSubmit: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    KeptSheet(onDismiss = onDismiss, title = title) {
        MetaText(intro, maxLines = 5)
        KeptTextField(
            value = text,
            onValueChange = { if (it.length <= maxLength) text = it },
            label = label,
            singleLine = false,
            minLines = 3,
        )
        if (minLength > 0) MetaText("At least $minLength characters · ${text.trim().length}/$maxLength", maxLines = 1)
        PrimaryButton(
            if (busy) "Saving…" else action,
            onClick = {
                busy = true
                scope.launch {
                    onSubmit(text.trim())
                    busy = false
                }
            },
            enabled = text.trim().length >= minLength,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Add evidence to a published report: what kind, a source, and a short note. */
@Composable
private fun EvidenceSheet(
    onSubmit: suspend (NewsEvidenceType, String, String, String, String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(NewsEvidenceType.SUPPORTING) }
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val check = remember(url) { if (url.isBlank()) null else validateSourceUrl(url) }
    KeptSheet(onDismiss = onDismiss, title = "Add evidence") {
        ChoiceChips(NewsEvidenceType.entries, type, label = { it.label }, onSelect = { type = it })
        MetaText(type.hint)
        SourceFields(url = url, onUrlChange = { url = it }, title = title, onTitleChange = { title = it })
        KeptTextField(
            value = note,
            onValueChange = { if (it.length <= 500) note = it },
            label = "What it shows",
            singleLine = false,
            minLines = 3,
        )
        val valid = check as? UrlValidation.Valid
        PrimaryButton(
            if (busy) "Adding…" else "Add evidence",
            onClick = {
                val v = valid ?: return@PrimaryButton
                busy = true
                scope.launch {
                    onSubmit(type, v.url, title.trim().ifBlank { v.domain }.take(140), v.domain, note.trim())
                    busy = false
                }
            },
            enabled = valid != null && note.trim().length >= 10,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
        MetaText("A moderator reviews evidence. Accepted evidence earns Kept Points.", maxLines = 2)
    }
}
