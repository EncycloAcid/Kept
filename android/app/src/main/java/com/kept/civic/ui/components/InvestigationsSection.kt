package com.kept.civic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

/** Community tab of a story: sourced documents, gaps, corrections, connections and challenges. */
@Composable
fun CommunityInvestigationsSection(
    currentPromiseId: String,
    investigations: List<CommunityInvestigation>,
    allPromises: List<CivicPromise>,
    currentUserId: String?,
    onOpenRelatedStory: (promiseId: String) -> Unit,
    onAddInvestigation: suspend (
        contributionType: InvestigationType,
        title: String,
        body: String,
        relatedPromiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
    onReviseInvestigation: suspend (
        existing: CommunityInvestigation,
        title: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        changeNote: String,
    ) -> Boolean,
    onDeleteInvestigation: (String) -> Unit,
    onOpenSource: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val openSource: (String) -> Unit = onOpenSource ?: { context.openUrl(it) }
    var showAddForm by remember(currentPromiseId) { mutableStateOf(false) }
    var filter by remember(currentPromiseId) { mutableStateOf<InvestigationType?>(null) }
    val otherPromises = remember(allPromises, currentPromiseId) { allPromises.filter { it.id != currentPromiseId } }
    val promisesById = remember(allPromises) { allPromises.associateBy { it.id } }
    val shown = remember(investigations, filter) {
        if (filter == null) investigations else investigations.filter { it.contributionType == filter }
    }
    val presentTypes = remember(investigations) { InvestigationType.entries.filter { t -> investigations.any { it.contributionType == t } } }

    SectionHeader("From the community", actionLabel = "Contribute", onAction = { showAddForm = !showAddForm })
    if (presentTypes.size > 1) {
        ChoiceChips(
            options = listOf<InvestigationType?>(null) + presentTypes,
            selected = filter,
            label = { it?.label ?: "All" },
            onSelect = { filter = it },
        )
    }
    AnimatedVisibility(showAddForm) {
        AddInvestigationForm(
            otherPromises = otherPromises,
            isSignedIn = currentUserId != null,
            onClose = { showAddForm = false },
            onSubmit = { type, title, body, relatedId, url, srcTitle, domain ->
                onAddInvestigation(type, title, body, relatedId, url, srcTitle, domain).also { if (it) showAddForm = false }
            },
        )
    }
    if (shown.isEmpty()) {
        EmptyNote("Nothing yet. Add a document, flag missing evidence, suggest a correction or challenge a claim.")
    }
    shown.forEach { inv ->
        InvestigationCard(
            investigation = inv,
            linkedPromise = inv.relatedPromiseId.takeIf { it.isNotEmpty() }?.let { promisesById[it] },
            canEdit = !inv.isSeedFallback && currentUserId != null && currentUserId == inv.ownerId,
            onOpenSource = { openSource(inv.sourceUrl) },
            onOpenRelatedStory = { onOpenRelatedStory(inv.relatedPromiseId) },
            onRevise = { title, body, url, srcTitle, domain, note ->
                onReviseInvestigation(inv, title, body, url, srcTitle, domain, note)
            },
            onDelete = { onDeleteInvestigation(inv.id) },
        )
    }
}

@Composable
private fun InvestigationCard(
    investigation: CommunityInvestigation,
    linkedPromise: CivicPromise?,
    canEdit: Boolean,
    onOpenSource: () -> Unit,
    onOpenRelatedStory: () -> Unit,
    onRevise: suspend (String, String, String, String, String, String) -> Boolean,
    onDelete: () -> Unit,
) {
    var showHistory by remember(investigation.id) { mutableStateOf(false) }
    var revising by remember(investigation.id) { mutableStateOf(false) }

    KeptCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(investigation.contributionType.icon(), contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(16.dp))
            MetaText(investigation.contributionType.label, modifier = Modifier.weight(1f))
            if (canEdit) {
                CircleIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "Revise",
                    onClick = { revising = !revising },
                    size = 32.dp,
                    iconSize = 16.dp,
                    container = KeptColors.Surface,
                    tint = if (revising) KeptColors.Accent else KeptColors.InkMuted,
                )
                DeleteIconButton("Remove", onDelete)
            }
        }
        Text(investigation.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        Text(investigation.body, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 6, overflow = TextOverflow.Ellipsis)
        if (linkedPromise != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KeptColors.SurfaceElevated)
                    .clickable(onClick = onOpenRelatedStory)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PromiseImage(linkedPromise, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                Text(
                    linkedPromise.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = KeptColors.InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(18.dp))
            }
        }
        SourceLink(domain = investigation.sourceDomain, title = investigation.sourceTitle, onClick = onOpenSource)
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaText("${investigation.authorName} · ${formatShortDate(investigation.updatedAt)}", modifier = Modifier.weight(1f))
            if (investigation.revisionCount > 1 || investigation.revisionNotes.isNotEmpty()) {
                TextAction(
                    text = if (showHistory) "Hide history" else "History · v${investigation.revisionCount}",
                    onClick = { showHistory = !showHistory },
                    color = KeptColors.InkSecondary,
                )
            }
        }
        AnimatedVisibility(showHistory) {
            val notes = investigation.revisionNotes.ifEmpty {
                listOf("Rev 1 (${formatShortDate(investigation.createdAt)}): Initial submission")
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                notes.forEachIndexed { idx, note ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (idx == notes.lastIndex) KeptColors.Accent else KeptColors.InkMuted),
                        )
                        Text(note, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary)
                    }
                }
            }
        }
        AnimatedVisibility(revising) {
            ReviseInvestigationForm(
                existing = investigation,
                onClose = { revising = false },
                onSubmit = { title, body, url, srcTitle, domain, note ->
                    onRevise(title, body, url, srcTitle, domain, note).also { if (it) revising = false }
                },
            )
        }
    }
}

@Composable
private fun AddInvestigationForm(
    otherPromises: List<CivicPromise>,
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (InvestigationType, String, String, String, String, String, String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(InvestigationType.SOURCE_DOCUMENT) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var relatedPromiseId by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Contribute", onClose = onClose) {
        ChoiceChips(
            options = InvestigationType.entries,
            selected = type,
            label = { it.label },
            onSelect = { type = it; if (it != InvestigationType.STORY_CONNECTION) relatedPromiseId = "" },
        )
        MetaText(type.promptHint, maxLines = 2)
        if (type == InvestigationType.STORY_CONNECTION && otherPromises.isNotEmpty()) {
            FieldLabel("Connected story")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                otherPromises.take(8).forEach { candidate ->
                    val picked = relatedPromiseId == candidate.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (picked) KeptColors.InkPrimary else KeptColors.SurfaceElevated)
                            .clickable { relatedPromiseId = candidate.id }
                            .padding(12.dp),
                    ) {
                        Text(
                            candidate.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (picked) KeptColors.Canvas else KeptColors.InkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        KeptTextField(value = title, onValueChange = { if (it.length <= 140) title = it }, label = "Headline")
        KeptTextField(
            value = body,
            onValueChange = { if (it.length <= 500) body = it },
            label = "Details",
            singleLine = false,
            minLines = 2,
        )
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it }, onArticle = { a ->
            if (title.isBlank()) title = a.title.fit(140)
            if (body.isBlank()) body = a.description.fit(500)
        })
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting, action = "Submit"),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanTitle = title.trim()
                val cleanBody = body.trim()
                val cleanSrcTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    type == InvestigationType.STORY_CONNECTION && relatedPromiseId.isEmpty() -> "Choose a related story to connect."
                    cleanTitle.length < 5 -> "Enter a headline (5–140 characters)."
                    cleanBody.length < 10 -> "Add details (10–500 characters)."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSrcTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onSubmit(
                            type, cleanTitle, cleanBody,
                            if (type == InvestigationType.STORY_CONNECTION) relatedPromiseId else "",
                            validated.url, cleanSrcTitle, validated.domain,
                        )
                        submitting = false
                        if (ok) {
                            title = ""; body = ""; relatedPromiseId = ""; sourceUrl = ""; sourceTitle = ""
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun ReviseInvestigationForm(
    existing: CommunityInvestigation,
    onClose: () -> Unit,
    onSubmit: suspend (String, String, String, String, String, String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var title by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.title) }
    var body by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.body) }
    var sourceUrl by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.sourceUrl) }
    var sourceTitle by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.sourceTitle) }
    var changeNote by remember(existing.id, existing.revisionCount) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Revise", onClose = onClose) {
        KeptTextField(value = title, onValueChange = { if (it.length <= 140) title = it }, label = "Headline")
        KeptTextField(
            value = body,
            onValueChange = { if (it.length <= 500) body = it },
            label = "Details",
            singleLine = false,
            minLines = 2,
        )
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it })
        KeptTextField(
            value = changeNote,
            onValueChange = { if (it.length <= 180) changeNote = it },
            label = "What changed (shown in history)",
        )
        FormError(error)
        PrimaryButton(
            text = if (submitting) "Saving…" else "Save revision",
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanTitle = title.trim()
                val cleanBody = body.trim()
                val cleanSrcTitle = sourceTitle.trim()
                val cleanNote = changeNote.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanTitle.length < 5 -> "Headline must be at least 5 characters."
                    cleanBody.length < 10 -> "Details must be at least 10 characters."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSrcTitle.length < 3 -> "Source title must be at least 3 characters."
                    cleanNote.length < 5 -> "Say what changed (5–180 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        onSubmit(cleanTitle, cleanBody, validated.url, cleanSrcTitle, validated.domain, cleanNote)
                        submitting = false
                    }
                }
            },
        )
    }
}

private fun InvestigationType.icon(): ImageVector = when (this) {
    InvestigationType.SOURCE_DOCUMENT -> Icons.Outlined.Description
    InvestigationType.MISSING_EVIDENCE -> Icons.Outlined.Search
    InvestigationType.CORRECTION -> Icons.AutoMirrored.Outlined.FactCheck
    InvestigationType.STORY_CONNECTION -> Icons.Outlined.Hub
    InvestigationType.CLAIM_CHALLENGE -> Icons.Outlined.Flag
}
