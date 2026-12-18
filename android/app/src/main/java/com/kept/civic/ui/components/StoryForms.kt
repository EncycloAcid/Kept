package com.kept.civic.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kept.civic.data.ArticleInfo
import com.kept.civic.data.ArticleReader
import com.kept.civic.ui.theme.KeptColors
import kotlinx.coroutines.delay
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import kotlinx.coroutines.launch

private sealed interface ReadState {
    data object Idle : ReadState
    data object Reading : ReadState
    data class Filled(val site: String) : ReadState
    data object Failed : ReadState
}

/** Cuts filled-in text to a field's limit, at a word where possible. */
internal fun String.fit(max: Int): String {
    if (length <= max) return this
    val cut = take(max - 1)
    val space = cut.lastIndexOf(' ')
    return (if (space > max / 2) cut.substring(0, space) else cut).trimEnd(' ', ',', ';', ':', '-') + "…"
}

/**
 * URL + title pair that every contribution needs. When a link is pasted, Kept reads the page and fills in
 * the source title, then hands the rest ([onArticle]) to the form so it can fill its own empty fields.
 * Nothing the person already typed is replaced.
 */
@Composable
fun SourceFields(
    url: String,
    onUrlChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    urlLabel: String = "Source link",
    titleLabel: String = "Source title",
    onArticle: ((ArticleInfo) -> Unit)? = null,
) {
    val check = remember(url) { if (url.isBlank()) null else validateSourceUrl(url) }
    val validUrl = (check as? UrlValidation.Valid)?.url
    val preview = LocalInspectionMode.current
    var readState by remember { mutableStateOf<ReadState>(ReadState.Idle) }
    val currentTitle by rememberUpdatedState(title)
    val setTitle by rememberUpdatedState(onTitleChange)
    val handOff by rememberUpdatedState(onArticle)

    LaunchedEffect(validUrl) {
        if (validUrl == null || preview) {
            readState = ReadState.Idle
            return@LaunchedEffect
        }
        delay(600) // wait for the person to finish pasting or typing
        readState = ReadState.Reading
        ArticleReader.read(validUrl)
            .onSuccess { info ->
                if (currentTitle.isBlank() && info.title.isNotBlank()) setTitle(info.title.fit(140))
                handOff?.invoke(info)
                readState = ReadState.Filled(info.siteName)
            }
            .onFailure { readState = ReadState.Failed }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KeptTextField(
            value = url,
            onValueChange = onUrlChange,
            label = urlLabel,
            placeholder = "https://",
            leadingIcon = Icons.Outlined.Link,
            keyboardType = KeyboardType.Uri,
        )
        if (check is UrlValidation.Invalid) UrlHint(check) else ReadStatus(readState)
    }
    KeptTextField(
        value = title,
        onValueChange = { if (it.length <= 140) onTitleChange(it) },
        label = titleLabel,
    )
}

@Composable
private fun ReadStatus(state: ReadState) {
    val (text, color) = when (state) {
        ReadState.Idle -> return
        ReadState.Reading -> "Reading the page…" to KeptColors.InkSecondary
        is ReadState.Filled -> "Filled in from ${state.site}. Check it before saving." to KeptColors.Accent
        ReadState.Failed -> "Couldn't read this page. Add the details yourself." to KeptColors.InkMuted
    }
    Row(
        modifier = Modifier.padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (state) {
            ReadState.Reading -> CircularProgressIndicator(Modifier.size(12.dp), color = color, strokeWidth = 1.5.dp)
            is ReadState.Filled -> Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            else -> Icon(Icons.Outlined.Info, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun AddActorForm(
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (
        name: String,
        roleType: ActorRoleType,
        roleSummary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var roleType by remember { mutableStateOf(ActorRoleType.DECISION_MAKER) }
    var summary by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Add someone involved", onClose = onClose) {
        KeptTextField(
            value = name,
            onValueChange = { if (it.length <= 100) name = it },
            label = "Person or organization",
        )
        FieldLabel("Their role")
        ChoiceChips(
            options = ActorRoleType.entries,
            selected = roleType,
            label = { it.label },
            onSelect = { roleType = it },
        )
        KeptTextField(
            value = summary,
            onValueChange = { if (it.length <= 240) summary = it },
            label = "What they did",
            singleLine = false,
            minLines = 2,
        )
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it })
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanName = name.trim()
                val cleanSummary = summary.trim()
                val cleanTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanName.length < 2 -> "Enter a name (2–100 characters)."
                    cleanSummary.length < 5 -> "Describe their role (5–240 characters)."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onSubmit(cleanName, roleType, cleanSummary, validated.url, cleanTitle, validated.domain)
                        submitting = false
                        if (ok) {
                            name = ""; summary = ""; sourceUrl = ""; sourceTitle = ""
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun AddEventForm(
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (
        eventDate: String,
        stage: TimelineStage,
        title: String,
        description: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var eventDate by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(TimelineStage.IMPLEMENTATION) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Add a timeline step", onClose = onClose) {
        KeptTextField(
            value = eventDate,
            onValueChange = { if (it.length <= 32) eventDate = it },
            label = "When",
            placeholder = "e.g. Mar 2026",
        )
        FieldLabel("Type of step")
        ChoiceChips(
            options = TimelineStage.entries,
            selected = stage,
            label = { it.label },
            onSelect = { stage = it },
        )
        KeptTextField(
            value = title,
            onValueChange = { if (it.length <= 140) title = it },
            label = "Headline",
        )
        KeptTextField(
            value = description,
            onValueChange = { if (it.length <= 400) description = it },
            label = "What happened",
            singleLine = false,
            minLines = 2,
        )
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it }, onArticle = { a ->
            if (eventDate.isBlank()) eventDate = a.publishedLabel
            if (title.isBlank()) title = a.title.fit(140)
            if (description.isBlank()) description = a.description.fit(400)
        })
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanDate = eventDate.trim()
                val cleanTitle = title.trim()
                val cleanDesc = description.trim()
                val cleanSrcTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanDate.length < 4 -> "Enter a date or period (e.g. Mar 2026)."
                    cleanTitle.length < 5 -> "Enter a headline (5–140 characters)."
                    cleanDesc.length < 10 -> "Say what happened (10–400 characters)."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSrcTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onSubmit(cleanDate, stage, cleanTitle, cleanDesc, validated.url, cleanSrcTitle, validated.domain)
                        submitting = false
                        if (ok) {
                            eventDate = ""; title = ""; description = ""; sourceUrl = ""; sourceTitle = ""
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun AddRecordForm(
    allowedTypes: List<StoryRecordType>,
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (
        recordType: StoryRecordType,
        title: String,
        subtitle: String,
        summary: String,
        proposedUsd: Long,
        allocatedUsd: Long,
        spentUsd: Long,
        progressPercent: Int,
        recipients: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var recordType by remember(allowedTypes) { mutableStateOf(allowedTypes.first()) }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var proposedInput by remember { mutableStateOf("") }
    var allocatedInput by remember { mutableStateOf("") }
    var spentInput by remember { mutableStateOf("") }
    var progressInput by remember { mutableStateOf("") }
    var recipientsInput by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val formTitle = when (recordType) {
        StoryRecordType.FUNDING -> "Add funding"
        StoryRecordType.LAW_POLICY -> "Add a law or policy"
        StoryRecordType.VIDEO, StoryRecordType.STATEMENT -> "Add a statement or video"
    }

    InlineForm(title = formTitle, onClose = onClose) {
        if (allowedTypes.size > 1) {
            ChoiceChips(
                options = allowedTypes,
                selected = recordType,
                label = { it.label },
                onSelect = { recordType = it },
            )
        }
        KeptTextField(
            value = title,
            onValueChange = { if (it.length <= 140) title = it },
            label = "Title",
            placeholder = when (recordType) {
                StoryRecordType.FUNDING -> "e.g. FY2026 transit bond"
                StoryRecordType.LAW_POLICY -> "e.g. City Ordinance 2025-14"
                StoryRecordType.VIDEO -> "e.g. Press conference clip"
                StoryRecordType.STATEMENT -> "e.g. Campaign pledge"
            },
        )
        KeptTextField(
            value = subtitle,
            onValueChange = { if (it.length <= 120) subtitle = it },
            label = "Short tag",
            placeholder = when (recordType) {
                StoryRecordType.FUNDING -> "e.g. Municipal bond · FY25–27"
                StoryRecordType.LAW_POLICY -> "e.g. Enacted · City Council"
                else -> "e.g. Official briefing · Mar 2026"
            },
        )
        if (recordType == StoryRecordType.FUNDING) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeptTextField(
                    value = proposedInput,
                    onValueChange = { proposedInput = it.filter(Char::isDigit).take(13) },
                    label = "Proposed $",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                KeptTextField(
                    value = allocatedInput,
                    onValueChange = { allocatedInput = it.filter(Char::isDigit).take(13) },
                    label = "Approved $",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeptTextField(
                    value = spentInput,
                    onValueChange = { spentInput = it.filter(Char::isDigit).take(13) },
                    label = "Spent $",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                KeptTextField(
                    value = progressInput,
                    onValueChange = { progressInput = it.filter(Char::isDigit).take(3) },
                    label = "Progress %",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            KeptTextField(
                value = recipientsInput,
                onValueChange = { if (it.length <= 240) recipientsInput = it },
                label = "Who got the money (comma-separated)",
            )
        }
        KeptTextField(
            value = summary,
            onValueChange = { if (it.length <= 400) summary = it },
            label = "Summary",
            singleLine = false,
            minLines = 2,
        )
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it }, onArticle = { a ->
            if (title.isBlank()) title = a.title.fit(140)
            if (subtitle.isBlank()) subtitle = listOf(a.siteName, a.publishedLabel).filter { it.isNotBlank() }.joinToString(" · ").fit(120)
            if (summary.isBlank()) summary = a.description.fit(400)
        })
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanTitle = title.trim()
                val cleanSub = subtitle.trim()
                val cleanSum = summary.trim()
                val cleanSrcTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanTitle.length < 5 -> "Enter a title (5–140 characters)."
                    cleanSub.length < 2 -> "Enter a short tag (2–120 characters)."
                    cleanSum.length < 10 -> "Add a summary (10–400 characters)."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSrcTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onSubmit(
                            recordType,
                            cleanTitle,
                            cleanSub,
                            cleanSum,
                            proposedInput.toLongOrNull() ?: 0L,
                            allocatedInput.toLongOrNull() ?: 0L,
                            spentInput.toLongOrNull() ?: 0L,
                            (progressInput.toIntOrNull() ?: 0).coerceIn(0, 100),
                            recipientsInput.trim().take(240),
                            validated.url,
                            cleanSrcTitle,
                            validated.domain,
                        )
                        submitting = false
                        if (ok) {
                            title = ""; subtitle = ""; summary = ""
                            proposedInput = ""; allocatedInput = ""; spentInput = ""; progressInput = ""
                            recipientsInput = ""; sourceUrl = ""; sourceTitle = ""
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun VerifyForm(
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    // No default verdict: the person has to say what their source shows.
    var verdict by remember { mutableStateOf<PromiseStatus?>(null) }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Check the status", onClose = onClose) {
        FieldLabel("What does your source show?")
        ChoiceChips(
            options = PromiseStatus.entries,
            selected = verdict,
            label = { it.label },
            onSelect = { verdict = it },
            leading = { StatusDot(it, size = 8.dp) },
        )
        SourceFields(
            url = sourceUrl,
            onUrlChange = { sourceUrl = it },
            title = sourceTitle,
            onTitleChange = { sourceTitle = it },
            titleLabel = "Source title or outlet",
            onArticle = { a -> if (note.isBlank()) note = a.description.fit(500) },
        )
        KeptTextField(
            value = note,
            onValueChange = { if (it.length <= 500) note = it },
            label = "What it says",
            singleLine = false,
            minLines = 2,
        )
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting, action = "Submit"),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val chosen = verdict
                val cleanTitle = sourceTitle.trim()
                val cleanNote = note.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    chosen == null -> "Choose what this source shows: Kept, In Progress, Broken, or Pending."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    cleanNote.length < 10 -> "Summarize the evidence (10–500 characters)."
                    else -> null
                }
                if (error == null && chosen != null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onSubmit(chosen, validated.url, cleanTitle, validated.domain, cleanNote)
                        submitting = false
                        if (ok) {
                            verdict = null; sourceUrl = ""; sourceTitle = ""; note = ""
                        }
                    }
                }
            },
        )
    }
}
