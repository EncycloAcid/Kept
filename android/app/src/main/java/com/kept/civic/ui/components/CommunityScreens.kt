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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.Newsroom
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityKind
import com.kept.civic.model.CommunityReply
import com.kept.civic.model.CommunityThread
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

/**
 * One Community discussion with its replies. When people gather enough sources, anyone signed in
 * can turn it into a Newsroom investigation, which starts with those sources attached.
 */
@Composable
fun CommunityThreadScreen(
    thread: CommunityThread,
    replies: List<CommunityReply>,
    story: CivicPromise?,
    investigation: NewsPost?,
    currentUserId: String?,
    isModerator: Boolean,
    onBack: () -> Unit,
    onOpenAuthor: (NewsPerson) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onStartInvestigation: () -> Unit,
    onSignIn: () -> Unit,
    onReply: suspend (body: String, url: String, title: String, domain: String) -> Boolean,
    onRemoveThread: (String) -> Unit,
    onRemoveReply: (replyId: String, reason: String) -> Unit,
) {
    val sources = remember(thread, replies) { Newsroom.threadSources(thread, replies) }
    val removedByModerator = thread.removal != null && thread.removal.by != thread.ownerId
    var removing by remember { mutableStateOf<RemoveTarget?>(null) }

    FullScreenPage(onBack = onBack) {
        LazyColumn(Modifier.fillMaxSize().imePadding()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
                ) {
                    MetaText("${thread.kind.label} · Kept Community", maxLines = 1)
                    Text(thread.title, style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                    PersonLine(NewsPerson(thread.ownerId, thread.authorName), formatShortDate(thread.createdAt), onOpenAuthor)
                    if (thread.removal != null) {
                        RemovedNote(thread.removal.at, removedByModerator, thread.removal.reason)
                    }
                    if (!removedByModerator) {
                        Newsroom.paragraphs(thread.body).forEach {
                            Text(it, style = MaterialTheme.typography.bodyLarge, color = KeptColors.InkPrimary)
                        }
                    }
                    if (thread.sourceUrl.isNotBlank() && !removedByModerator) {
                        SourceLink(thread.sourceDomain, thread.sourceTitle, onClick = { onOpenUrl(thread.sourceUrl) })
                    }
                    if (story != null) {
                        KeptCard(onClick = { onOpenStory(story.id) }) {
                            MetaText("About a Kept story · ${story.officialName}", maxLines = 1)
                            Text(story.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (thread.removal == null && (thread.ownerId == currentUserId || isModerator)) {
                        TextAction(
                            "Remove discussion",
                            onClick = { removing = RemoveTarget.Thread },
                            icon = KeptIcon.ARCHIVE,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }
            }

            // From discussion to investigation
            item {
                InvestigationMeter(
                    sources = sources.size,
                    investigation = investigation,
                    canStart = thread.removal == null && currentUserId != null,
                    signedIn = currentUserId != null,
                    onStart = onStartInvestigation,
                    onOpen = { investigation?.let { onOpenPost(it.id) } },
                    onSignIn = onSignIn,
                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.xl),
                )
            }

            item {
                SectionHeader(
                    if (replies.isEmpty()) "Replies" else "Replies (${replies.count { it.removal == null }})",
                    modifier = Modifier.padding(horizontal = KeptSpace.screen),
                )
            }
            if (replies.isEmpty()) {
                item { EmptyNote("No replies yet. Add what you know, with a source if you have one.", modifier = Modifier.padding(horizontal = KeptSpace.screen)) }
            }
            items(replies, key = { it.id }) { reply ->
                ReplyItem(
                    reply = reply,
                    canRemove = reply.removal == null && (reply.ownerId == currentUserId || isModerator),
                    onOpenAuthor = onOpenAuthor,
                    onOpenUrl = onOpenUrl,
                    onRemove = { removing = RemoveTarget.Reply(reply) },
                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp),
                )
            }

            item {
                Box(Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.l)) {
                    when {
                        thread.removal != null -> EmptyNote("This discussion was removed, so it's closed to replies.")
                        currentUserId == null -> SecondaryButton("Sign in to reply", onClick = onSignIn, icon = KeptIcon.USER, modifier = Modifier.fillMaxWidth())
                        else -> ReplyComposer(onReply)
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xxl)) }
        }
        PageTopBar(
            onBack = onBack,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }

    removing?.let { target ->
        val own = when (target) {
            RemoveTarget.Thread -> thread.ownerId == currentUserId
            is RemoveTarget.Reply -> target.reply.ownerId == currentUserId
        }
        TextEntrySheet(
            title = if (target == RemoveTarget.Thread) "Remove this discussion" else "Remove this reply",
            intro = REMOVE_EXPLAINER + if (!own) " Moderators must give a reason." else "",
            label = if (own) "Reason (optional)" else "Reason",
            minLength = if (own) 0 else 10,
            maxLength = 200,
            action = "Remove",
            onSubmit = { reason ->
                when (target) {
                    RemoveTarget.Thread -> onRemoveThread(reason)
                    is RemoveTarget.Reply -> onRemoveReply(target.reply.id, reason)
                }
                removing = null
                true
            },
            onDismiss = { removing = null },
        )
    }
}

private sealed interface RemoveTarget {
    data object Thread : RemoveTarget
    data class Reply(val reply: CommunityReply) : RemoveTarget
}

/** A source title the rules accept: one line, 3 to 140 characters, the domain if none was given. */
private fun storedTitleFor(url: UrlValidation.Valid, title: String): String =
    Newsroom.storedTitle(NewsSource(NewsSourceKind.LINK, url.url, title, url.domain))

@Composable
private fun PersonLine(person: NewsPerson, meta: String, onOpenAuthor: (NewsPerson) -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onOpenAuthor(person) }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(person.name, size = 28.dp)
        Text(person.name, style = MaterialTheme.typography.labelLarge, color = KeptColors.InkPrimary)
        MetaText(meta, maxLines = 1)
    }
}

@Composable
private fun RemovedNote(at: String, byModerator: Boolean, reason: String) {
    Text(
        buildString {
            append("Removed ${formatShortDate(at)}")
            append(if (byModerator) " by a Kept moderator." else " by its author.")
            if (reason.isNotBlank()) append(" Reason: $reason")
        },
        style = MaterialTheme.typography.bodySmall,
        color = KeptColors.InkSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KeptColors.SurfaceElevated)
            .padding(horizontal = KeptSpace.m, vertical = 10.dp),
    )
}

/** How close a discussion is to becoming an investigation: sources gathered out of what it needs. */
@Composable
private fun InvestigationMeter(
    sources: Int,
    investigation: NewsPost?,
    canStart: Boolean,
    signedIn: Boolean,
    onStart: () -> Unit,
    onOpen: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val need = Newsroom.THREAD_SOURCES_FOR_INVESTIGATION
    KeptCard(modifier = modifier) {
        if (investigation != null) {
            MetaText("This discussion became an investigation")
            Text(investigation.headline, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            MetaText("${bylineText(investigation)} · ${formatShortDate(investigation.publishedAt)}", maxLines = 1)
            SecondaryButton("Read the investigation", onClick = onOpen, icon = KeptIcon.NEWSPAPER, modifier = Modifier.fillMaxWidth())
            return@KeptCard
        }
        Text("From discussion to investigation", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(need) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (i < sources) KeptColors.InkPrimary else KeptColors.SurfaceElevated),
                )
            }
        }
        val ready = sources >= need
        MetaText(
            if (ready) {
                "$sources sources gathered. Turn this into a Newsroom investigation that starts with them attached."
            } else {
                "${minOf(sources, need)} of $need sources. When replies link $need different sources, anyone can turn this into an investigation."
            },
            maxLines = 3,
        )
        if (ready) {
            when {
                canStart -> PrimaryButton("Turn into an investigation", onClick = onStart, icon = KeptIcon.SEARCH, modifier = Modifier.fillMaxWidth())
                !signedIn -> SecondaryButton("Sign in to start the investigation", onClick = onSignIn, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ReplyItem(
    reply: CommunityReply,
    canRemove: Boolean,
    onOpenAuthor: (NewsPerson) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val removedByModerator = reply.removal != null && reply.removal.by != reply.ownerId
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                PersonLine(NewsPerson(reply.ownerId, reply.authorName), formatShortDate(reply.createdAt), onOpenAuthor)
            }
            if (canRemove) DeleteIconButton(contentDescription = "Remove reply", onClick = onRemove)
        }
        if (reply.removal != null) {
            RemovedNote(reply.removal.at, removedByModerator, reply.removal.reason)
        }
        if (!removedByModerator) {
            Text(
                reply.body,
                style = MaterialTheme.typography.bodyMedium,
                color = if (reply.removal == null) KeptColors.InkPrimary else KeptColors.InkMuted,
                modifier = Modifier.padding(start = 36.dp),
            )
            if (reply.sourceUrl.isNotBlank()) {
                Box(Modifier.padding(start = 36.dp)) {
                    SourceLink(reply.sourceDomain, reply.sourceTitle, onClick = { onOpenUrl(reply.sourceUrl) })
                }
            }
        }
        Hairline(Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun ReplyComposer(onReply: suspend (String, String, String, String) -> Boolean) {
    val scope = rememberCoroutineScope()
    var body by remember { mutableStateOf("") }
    var withSource by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val check = remember(url) { if (url.isBlank()) null else validateSourceUrl(url) }
    val valid = check as? UrlValidation.Valid
    val sourceOk = !withSource || valid != null
    Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
        KeptTextField(
            value = body,
            onValueChange = { if (it.length <= 1500) body = it },
            label = "Your reply",
            singleLine = false,
            minLines = 2,
        )
        if (withSource) {
            SourceFields(url = url, onUrlChange = { url = it }, title = title, onTitleChange = { title = it })
        } else {
            TextAction("Add a source", onClick = { withSource = true }, icon = KeptIcon.LINK)
        }
        PrimaryButton(
            if (busy) "Posting…" else "Reply",
            onClick = {
                busy = true
                scope.launch {
                    val v = valid.takeIf { withSource }
                    val ok = onReply(
                        body.trim(),
                        v?.url.orEmpty(),
                        v?.let { storedTitleFor(it, title) }.orEmpty(),
                        v?.domain.orEmpty(),
                    )
                    busy = false
                    if (ok) {
                        body = ""
                        url = ""
                        title = ""
                        withSource = false
                    }
                }
            },
            enabled = !busy && body.trim().length >= 2 && sourceOk,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
        MetaText("Replies with sources count toward turning a discussion into an investigation.", maxLines = 2)
    }
}

/** Start a Community discussion: what kind, a title, what you want to say, and optionally a story and a source. */
@Composable
fun NewThreadSheet(
    promises: List<CivicPromise>,
    initialPromiseId: String,
    onPost: suspend (CommunityKind, String, String, String, String, String, String) -> String?,
    onPosted: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf(CommunityKind.DISCUSSION) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var promiseId by remember { mutableStateOf(initialPromiseId) }
    var pickingStory by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val check = remember(url) { if (url.isBlank()) null else validateSourceUrl(url) }
    val valid = check as? UrlValidation.Valid
    val story = promises.firstOrNull { it.id == promiseId }

    KeptSheet(onDismiss = onDismiss, title = "Start a discussion") {
        ChoiceChips(CommunityKind.entries, kind, label = { it.label }, onSelect = { kind = it })
        MetaText(kind.hint)
        KeptTextField(
            value = title,
            onValueChange = { if (it.length <= 140) title = it.replace('\n', ' ') },
            label = "Title",
            singleLine = false,
            maxLines = 3,
        )
        KeptTextField(
            value = body,
            onValueChange = { if (it.length <= 2000) body = it },
            label = if (kind == CommunityKind.QUESTION) "Your question, in detail" else "What you want to say",
            singleLine = false,
            minLines = 4,
        )
        FieldLabel("Kept story (optional)")
        if (story != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(story.title, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                DeleteIconButton(contentDescription = "Unlink story") { promiseId = "" }
            }
        } else if (pickingStory) {
            KeptTextField(value = query, onValueChange = { query = it }, label = "Search stories", leadingIcon = KeptIcon.SEARCH)
            val q = query.trim().lowercase()
            promises.filter { q.isNotEmpty() && (q in it.title.lowercase() || q in it.officialName.lowercase()) }.take(6).forEach { p ->
                Text(
                    p.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KeptColors.InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            promiseId = p.id
                            pickingStory = false
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                )
            }
        } else {
            TextAction("Link a Kept story", onClick = { pickingStory = true }, icon = KeptIcon.PLUS)
        }
        FieldLabel("Source (optional)")
        SourceFields(url = url, onUrlChange = { url = it }, title = sourceTitle, onTitleChange = { sourceTitle = it })
        val bodyOk = body.trim().length >= 10
        val titleOk = title.trim().length in 10..140
        val sourceOk = url.isBlank() || valid != null
        PrimaryButton(
            if (busy) "Posting…" else "Post to Community",
            onClick = {
                busy = true
                scope.launch {
                    val v = valid.takeIf { url.isNotBlank() }
                    val id = onPost(
                        kind,
                        title.trim(),
                        body.trim(),
                        promiseId,
                        v?.url.orEmpty(),
                        v?.let { storedTitleFor(it, sourceTitle) }.orEmpty(),
                        v?.domain.orEmpty(),
                    )
                    busy = false
                    if (id != null) onPosted(id)
                }
            },
            enabled = !busy && titleOk && bodyOk && sourceOk,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
        MetaText(
            if (!titleOk) "Titles are 10 to 140 characters." else "Discussions are public. Your public name is shown, never your email.",
            maxLines = 2,
        )
    }
}
