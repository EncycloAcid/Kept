package com.kept.civic.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.Newsroom
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.FactCheckRating
import com.kept.civic.model.NewsDraft
import com.kept.civic.model.NewsKind
import com.kept.civic.model.NewsPerson
import com.kept.civic.model.NewsPost
import com.kept.civic.model.NewsSection
import com.kept.civic.model.NewsSource
import com.kept.civic.model.NewsSourceKind
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

/**
 * Writing a report: the kind, the story, its sources, related coverage and co-authors, then the
 * checklist. A new or returned report is saved as a draft or sent to review; a published one is
 * revised, and its earlier version stays readable.
 */
@Composable
fun NewsEditorScreen(
    existing: NewsPost?,
    initial: NewsDraft,
    currentUserId: String?,
    promises: List<CivicPromise>,
    reports: List<NewsPost>,
    coAuthorChoices: List<NewsPerson>,
    uploading: Boolean,
    onBack: () -> Unit,
    onUploadDocument: suspend (Uri) -> NewsSource?,
    onSaveDraft: suspend (NewsDraft) -> String?,
    onSubmit: suspend (NewsDraft) -> String?,
    onRevise: suspend (NewsDraft, String) -> Boolean,
    onRemoveCoAuthor: (String) -> Unit,
    onDone: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val revising = existing?.isPublished == true
    val isOwner = existing == null || existing.ownerId == currentUserId
    var draft by remember { mutableStateOf(initial) }
    var reviseNote by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf<NewsSourceKind?>(null) }
    var picker by remember { mutableStateOf<EditorPicker?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }

    val dirty = draft != initial || reviseNote.isNotBlank()
    val leave = { if (dirty) confirmLeave = true else onBack() }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                onUploadDocument(uri)?.let { source ->
                    if (draft.sources.size < Newsroom.MAX_SOURCES) draft = draft.copy(sources = draft.sources + source)
                }
            }
        }
    }

    FullScreenPage(onBack = leave) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
            verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        revising -> "Revise report"
                        existing == null -> "Create a story"
                        else -> "Edit draft"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = KeptColors.InkPrimary,
                )
                MetaText(
                    if (revising) {
                        "Readers see the new text right away. The version it replaces stays in the editorial history."
                    } else {
                        "Drafts are private to you and your co-authors until a moderator publishes them."
                    },
                    maxLines = 3,
                )
            }

            // Kind and section
            EditorGroup("What are you publishing?") {
                if (revising) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NewsKindLabel(draft.kind)
                        MetaText("${draft.section.label} · kind and category stay the same in a revision", maxLines = 2)
                    }
                } else {
                    ChoiceChips(
                        NewsKind.entries,
                        draft.kind,
                        label = { it.label },
                        onSelect = { k -> draft = draft.copy(kind = k, breaking = draft.breaking && k == NewsKind.NEWS) },
                    )
                    MetaText(draft.kind.hint)
                }
            }
            if (!revising) {
                EditorGroup("Story category") {
                    ChoiceChips(NewsSection.entries, draft.section, label = { it.label }, onSelect = { draft = draft.copy(section = it) })
                }
            }
            if (draft.kind == NewsKind.OPINION) EditorNote(Newsroom.OPINION_LABEL)

            // Headline and fact check
            EditorGroup("Story headline") {
                KeptTextField(
                    value = draft.headline,
                    onValueChange = { if (it.length <= Newsroom.HEADLINE_MAX) draft = draft.copy(headline = it.replace('\n', ' ')) },
                    label = "Headline",
                    singleLine = false,
                    maxLines = 3,
                )
                Counter(draft.headline.trim().length, Newsroom.HEADLINE_MIN, Newsroom.HEADLINE_MAX)
            }
            if (draft.kind == NewsKind.FACT_CHECK) {
                EditorGroup("The claim") {
                    KeptTextField(
                        value = draft.claim,
                        onValueChange = { if (it.length <= Newsroom.CLAIM_MAX) draft = draft.copy(claim = it) },
                        label = "What was said, word for word",
                        singleLine = false,
                        minLines = 2,
                    )
                    KeptTextField(
                        value = draft.claimBy,
                        onValueChange = { if (it.length <= Newsroom.CLAIM_BY_MAX) draft = draft.copy(claimBy = it) },
                        label = "Who said it, and where",
                    )
                    FieldLabel("Your finding")
                    ChoiceChips(FactCheckRating.entries, draft.rating, label = { it.label }, onSelect = { draft = draft.copy(rating = it) })
                    draft.rating?.let { MetaText(it.meaning) }
                }
            }

            // The story
            EditorGroup("Story content") {
                KeptTextField(
                    value = draft.body,
                    onValueChange = { if (it.length <= Newsroom.BODY_MAX) draft = draft.copy(body = it) },
                    label = "Your report",
                    placeholder = "Write your report, explain what happened, who is involved, and why it matters...",
                    singleLine = false,
                    minLines = 8,
                    maxLines = 24,
                )
                Counter(draft.body.trim().length, Newsroom.bodyMin(draft.kind), Newsroom.BODY_MAX)
                MetaText("Leave a blank line between paragraphs. Put links in Sources, not in the text.", maxLines = 2)
            }
            if (draft.kind == NewsKind.NEWS) {
                ToggleRow(
                    title = "Developing story",
                    text = "Shown first in the Newsroom for ${Newsroom.BREAKING_HOURS} hours after it's published.",
                    checked = draft.breaking,
                    onChange = { draft = draft.copy(breaking = it) },
                )
            }

            // Sources
            EditorGroup("Attach sources") {
                MetaText(
                    "Sources required. Every report needs at least one: an article, a public record, a document or a video. Up to ${Newsroom.MAX_SOURCES}.",
                    maxLines = 3,
                )
                if (draft.sources.isNotEmpty()) {
                    KeptCard(padding = 0.dp, spacing = 0.dp) {
                        draft.sources.forEachIndexed { i, s ->
                            if (i > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
                            Row(
                                modifier = Modifier.padding(start = KeptSpace.l, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    MetaText("${s.kind.label} · ${Newsroom.displayDomain(s)}", maxLines = 1)
                                    Text(
                                        Newsroom.storedTitle(s),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KeptColors.InkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                DeleteIconButton(contentDescription = "Remove source") {
                                    draft = draft.copy(sources = draft.sources.filterIndexed { j, _ -> j != i })
                                }
                            }
                        }
                    }
                }
                val full = draft.sources.size >= Newsroom.MAX_SOURCES
                val form = adding
                if (form != null) {
                    AddSourceForm(
                        kind = form,
                        existing = draft.sources,
                        onAdd = { source ->
                            draft = draft.copy(sources = draft.sources + source)
                            adding = null
                        },
                        onClose = { adding = null },
                    )
                } else if (!full) {
                    Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                        SecondaryButton("Add source URL", onClick = { adding = NewsSourceKind.LINK }, icon = KeptIcon.LINK, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                            SecondaryButton(
                                if (uploading) "Uploading…" else "Upload document",
                                onClick = { documentPicker.launch(arrayOf("application/pdf")) },
                                icon = KeptIcon.FILE_TEXT,
                                enabled = !uploading,
                                modifier = Modifier.weight(1f),
                            )
                            SecondaryButton("Attach video", onClick = { adding = NewsSourceKind.VIDEO }, icon = KeptIcon.CIRCLE_PLAY, modifier = Modifier.weight(1f))
                        }
                        MetaText("Documents: PDF, under 10 MB. ${Newsroom.PUBLIC_UPLOAD_NOTE}", maxLines = 3)
                    }
                }
            }

            // Related coverage
            EditorGroup(if (draft.kind == NewsKind.UPDATE) "The story this updates" else "Related stories") {
                MetaText(
                    if (draft.kind == NewsKind.UPDATE) {
                        "Pick the Kept story or report your update adds to."
                    } else {
                        "Link the Kept stories and reports this connects to. Optional, up to ${Newsroom.MAX_RELATED} of each."
                    },
                    maxLines = 2,
                )
                draft.relatedPromiseIds.forEach { id ->
                    val p = promises.firstOrNull { it.id == id }
                    RelatedRow("Kept story", p?.title ?: "A Kept story") {
                        draft = draft.copy(relatedPromiseIds = draft.relatedPromiseIds - id)
                    }
                }
                draft.relatedPostIds.forEach { id ->
                    val r = reports.firstOrNull { it.id == id }
                    RelatedRow("Report", r?.headline ?: "A Newsroom report") {
                        draft = draft.copy(relatedPostIds = draft.relatedPostIds - id)
                    }
                }
                TextAction("Link a story or report", onClick = { picker = EditorPicker.Related }, icon = KeptIcon.PLUS)
            }

            // Co-authors
            if (!revising && isOwner) {
                val team = existing?.coAuthors.orEmpty()
                EditorGroup("Co-authors") {
                    MetaText(
                        "Invite up to ${Newsroom.MAX_TEAM} people to write with you. They join the byline when they accept.",
                        maxLines = 2,
                    )
                    team.forEach { person ->
                        PersonRow(person, "Co-author") { onRemoveCoAuthor(person.uid) }
                    }
                    draft.invites.forEach { person ->
                        PersonRow(person, "Invited") { draft = draft.copy(invites = draft.invites - person) }
                    }
                    if (team.size + draft.invites.size < Newsroom.MAX_TEAM) {
                        TextAction("Invite a co-author", onClick = { picker = EditorPicker.People }, icon = KeptIcon.USERS)
                    }
                }
            }

            // Checklist
            EditorGroup(
                when {
                    revising -> "Checklist"
                    Newsroom.canSubmit(draft) -> "Ready for review"
                    else -> "Before review"
                },
            ) {
                ReadinessList(draft)
            }

            if (revising) {
                EditorGroup("What changed") {
                    KeptTextField(
                        value = reviseNote,
                        onValueChange = { if (it.length <= 200) reviseNote = it },
                        label = "A short note for the editorial history",
                        singleLine = false,
                        minLines = 2,
                    )
                }
                val revisionsLeft = Newsroom.MAX_REVISIONS - existing!!.revisionCount + 1
                PrimaryButton(
                    if (busy == "revise") "Publishing…" else "Publish revision",
                    onClick = {
                        busy = "revise"
                        scope.launch {
                            val ok = onRevise(draft, reviseNote.trim())
                            busy = null
                            if (ok) onDone(existing.id)
                        }
                    },
                    enabled = busy == null && Newsroom.canSubmit(draft) && reviseNote.trim().length >= 5 && draft != initial && revisionsLeft > 0,
                    loading = busy == "revise",
                    modifier = Modifier.fillMaxWidth(),
                )
                MetaText(
                    if (revisionsLeft > 0) "$revisionsLeft revisions left. After that, add corrections instead." else "No revisions left. Add a correction instead.",
                    maxLines = 2,
                )
            } else {
                PrimaryButton(
                    if (busy == "submit") "Sending…" else "Submit for review",
                    onClick = {
                        busy = "submit"
                        scope.launch {
                            val id = onSubmit(draft)
                            busy = null
                            if (id != null) onDone(id)
                        }
                    },
                    enabled = busy == null && Newsroom.canSubmit(draft),
                    loading = busy == "submit",
                    icon = KeptIcon.CHECK,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    if (busy == "save") "Saving…" else "Save draft",
                    onClick = {
                        busy = "save"
                        scope.launch {
                            val id = onSaveDraft(draft)
                            busy = null
                            if (id != null) onDone(id)
                        }
                    },
                    enabled = busy == null && (draft.headline.isNotBlank() || draft.body.isNotBlank() || draft.sources.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth(),
                )
                MetaText(Newsroom.REVIEW_PROMISE, maxLines = 3)
            }
            Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xxl))
        }
        PageTopBar(
            onBack = leave,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }

    when (picker) {
        null -> Unit
        EditorPicker.Related -> RelatedPicker(
            promises = promises,
            reports = reports.filter { it.id != existing?.id },
            selectedPromises = draft.relatedPromiseIds,
            selectedPosts = draft.relatedPostIds,
            onTogglePromise = { id ->
                draft = draft.copy(
                    relatedPromiseIds = if (id in draft.relatedPromiseIds) {
                        draft.relatedPromiseIds - id
                    } else if (draft.relatedPromiseIds.size < Newsroom.MAX_RELATED) {
                        draft.relatedPromiseIds + id
                    } else {
                        draft.relatedPromiseIds
                    },
                )
            },
            onTogglePost = { id ->
                draft = draft.copy(
                    relatedPostIds = if (id in draft.relatedPostIds) {
                        draft.relatedPostIds - id
                    } else if (draft.relatedPostIds.size < Newsroom.MAX_RELATED) {
                        draft.relatedPostIds + id
                    } else {
                        draft.relatedPostIds
                    },
                )
            },
            onDismiss = { picker = null },
        )
        EditorPicker.People -> PeoplePicker(
            people = coAuthorChoices.filter { p -> draft.invites.none { it.uid == p.uid } && existing?.coAuthors.orEmpty().none { it.uid == p.uid } },
            onPick = { person ->
                draft = draft.copy(invites = draft.invites + person)
                picker = null
            },
            onDismiss = { picker = null },
        )
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave without saving?",
            text = if (revising) "Your changes to this report will be lost." else "Save a draft first if you want to come back to it.",
            confirmLabel = "Leave",
            onConfirm = {
                confirmLeave = false
                onBack()
            },
            onDismiss = { confirmLeave = false },
        )
    }
}

private enum class EditorPicker { Related, People }

@Composable
private fun EditorGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
        content()
    }
}

@Composable
private fun EditorNote(text: String) {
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

@Composable
private fun Counter(length: Int, min: Int, max: Int) {
    val text = when {
        length < min -> "$length / at least $min characters"
        else -> "$length / $max"
    }
    MetaText(text, maxLines = 1)
}

@Composable
private fun ToggleRow(title: String, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
            MetaText(text, maxLines = 2)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KeptColors.Canvas,
                checkedTrackColor = KeptColors.InkPrimary,
                uncheckedThumbColor = KeptColors.InkSecondary,
                uncheckedTrackColor = KeptColors.SurfaceElevated,
                uncheckedBorderColor = KeptColors.HairlineStrong,
            ),
        )
    }
}

@Composable
private fun RelatedRow(label: String, title: String, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            MetaText(label, maxLines = 1)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        DeleteIconButton(contentDescription = "Unlink", onClick = onRemove)
    }
}

@Composable
private fun PersonRow(person: NewsPerson, label: String, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
        Avatar(person.name, size = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(person.name, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary)
            MetaText(label, maxLines = 1)
        }
        DeleteIconButton(contentDescription = "Remove ${person.name}", onClick = onRemove)
    }
}

/** Adds a web page or a video link as a source. Titles fill in from the page when they can. */
@Composable
private fun AddSourceForm(
    kind: NewsSourceKind,
    existing: List<NewsSource>,
    onAdd: (NewsSource) -> Unit,
    onClose: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    val check = remember(url) { if (url.isBlank()) null else validateSourceUrl(url) }
    val valid = check as? UrlValidation.Valid
    val duplicate = valid != null && existing.any { SourceKeys.key(it.url) == SourceKeys.key(valid.url) }
    InlineForm(title = if (kind == NewsSourceKind.VIDEO) "Attach video evidence" else "Add a source", onClose = onClose) {
        SourceFields(
            url = url,
            onUrlChange = { url = it },
            title = title,
            onTitleChange = { title = it },
            urlLabel = if (kind == NewsSourceKind.VIDEO) "Video link" else "Source link",
            titleLabel = if (kind == NewsSourceKind.VIDEO) "What the video shows" else "Source title",
        )
        if (duplicate) FormError("This source is already attached.")
        PrimaryButton(
            "Attach",
            onClick = {
                val v = valid ?: return@PrimaryButton
                val detected = Newsroom.kindFor(v.url)
                onAdd(
                    NewsSource(
                        kind = if (kind == NewsSourceKind.VIDEO) NewsSourceKind.VIDEO else detected,
                        url = v.url,
                        title = title.trim().ifBlank { v.domain },
                        domain = v.domain,
                    ),
                )
            },
            enabled = valid != null && !duplicate,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RelatedPicker(
    promises: List<CivicPromise>,
    reports: List<NewsPost>,
    selectedPromises: List<String>,
    selectedPosts: List<String>,
    onTogglePromise: (String) -> Unit,
    onTogglePost: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    val q = query.trim().lowercase()
    KeptSheet(onDismiss = onDismiss, title = "Link related coverage") {
        PillTabs(listOf("Kept stories", "Reports"), tab, onSelect = { tab = it }, contentPadding = 0.dp)
        KeptTextField(value = query, onValueChange = { query = it }, label = "Search", leadingIcon = KeptIcon.SEARCH)
        if (tab == 0) {
            val shown = promises.filter { q.isEmpty() || q in it.title.lowercase() || q in it.officialName.lowercase() || q in it.location.lowercase() }.take(30)
            if (shown.isEmpty()) EmptyNote("No stories match.")
            shown.forEach { p ->
                PickRow(
                    over = p.officialName,
                    title = p.title,
                    selected = p.id in selectedPromises,
                    enabled = p.id in selectedPromises || selectedPromises.size < Newsroom.MAX_RELATED,
                    onClick = { onTogglePromise(p.id) },
                )
            }
        } else {
            val shown = reports.filter { q.isEmpty() || q in it.headline.lowercase() || q in it.authorName.lowercase() }.take(30)
            if (shown.isEmpty()) EmptyNote("No published reports match.")
            shown.forEach { r ->
                PickRow(
                    over = "${r.kind.label} · ${r.authorName}",
                    title = r.headline,
                    selected = r.id in selectedPosts,
                    enabled = r.id in selectedPosts || selectedPosts.size < Newsroom.MAX_RELATED,
                    onClick = { onTogglePost(r.id) },
                )
            }
        }
        PrimaryButton("Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PickRow(over: String, title: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) KeptColors.SurfaceElevated else KeptColors.Surface)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = KeptSpace.m, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MetaText(over, maxLines = 1)
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) KeptColors.InkPrimary else KeptColors.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) LucideCheckIcon(tint = KeptColors.InkPrimary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PeoplePicker(people: List<NewsPerson>, onPick: (NewsPerson) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    KeptSheet(onDismiss = onDismiss, title = "Invite a co-author") {
        MetaText("People who have published or contributed on Kept. Only their public name is shown.", maxLines = 2)
        KeptTextField(value = query, onValueChange = { query = it }, label = "Search by name", leadingIcon = KeptIcon.SEARCH)
        val shown = people.filter { q.isEmpty() || q in it.name.lowercase() }.take(30)
        if (shown.isEmpty()) EmptyNote(if (people.isEmpty()) "No other contributors yet." else "No one matches.")
        shown.forEach { person ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPick(person) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
            ) {
                Avatar(person.name, size = 32.dp)
                Text(person.name, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary, modifier = Modifier.weight(1f))
                MetaText("Invite", maxLines = 1)
            }
        }
    }
}
