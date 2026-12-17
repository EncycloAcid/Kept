package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.dotColor
import com.kept.civic.ui.theme.pillTextColor
import com.kept.civic.ui.theme.pillTint
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SourcesBottomSheet(
    promise: CivicPromise,
    verifications: List<SourceVerification>,
    initialShowForm: Boolean,
    currentUserId: String?,
    onDismiss: () -> Unit,
    onSubmitVerification: suspend (
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) -> Boolean,
    onDeleteVerification: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showForm by remember(promise.id, initialShowForm) { mutableStateOf(initialShowForm) }
    // No verdict is preselected, so the form doesn't nudge people toward any outcome.
    var verdict by remember(promise.id) { mutableStateOf<PromiseStatus?>(null) }
    var sourceUrl by remember(promise.id) { mutableStateOf("") }
    var sourceTitle by remember(promise.id) { mutableStateOf("") }
    var note by remember(promise.id) { mutableStateOf("") }
    var error by remember(promise.id) { mutableStateOf<String?>(null) }
    var submitting by remember(promise.id) { mutableStateOf(false) }

    val liveUrlCheck = remember(sourceUrl) {
        if (sourceUrl.isBlank()) null else validateSourceUrl(sourceUrl)
    }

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
                .padding(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${promise.officialName} · ${promise.location}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = KeptColors.Accent,
                    )
                    Text(
                        text = "Verified Sources",
                        style = MaterialTheme.typography.headlineSmall,
                        color = KeptColors.InkPrimary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = KeptColors.InkSecondary,
                    )
                }
            }

            // Promise Quote + Toggle CTA
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = KeptColors.SurfaceElevated,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = promise.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 21.sp,
                        color = KeptColors.InkPrimary,
                    )
                    Button(
                        onClick = { showForm = !showForm },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showForm) KeptColors.InputFill else KeptColors.InkPrimary,
                            contentColor = if (showForm) KeptColors.InkSecondary else KeptColors.Canvas,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Icon(
                            imageVector = if (showForm) Icons.Outlined.Close else Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showForm) "Close verification form" else "Add source confirmation",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            // Collapsible Source Confirmation Form
            AnimatedVisibility(visible = showForm) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KeptColors.AccentSoft,
                        border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = KeptColors.Accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Include a public link confirming whether this promise was kept, is in progress, or was broken.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = KeptColors.InkPrimary,
                            )
                        }
                    }

                    Text(
                        text = "Status verdict",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.InkSecondary,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PromiseStatus.entries.forEach { option ->
                            val selected = verdict == option
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) option.pillTint() else KeptColors.InputFill,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) option.dotColor() else KeptColors.Hairline,
                                ),
                                modifier = Modifier.clickable { verdict = option },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(option.dotColor()),
                                    )
                                    Text(
                                        text = option.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) option.pillTextColor() else KeptColors.InkSecondary,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = { sourceUrl = it },
                        label = { Text("Source URL *") },
                        placeholder = { Text("https://city.gov/report-or-article") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    when (val check = liveUrlCheck) {
                        is UrlValidation.Valid -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = KeptColors.ValidGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Verified domain: ${check.domain}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KeptColors.ValidGreen,
                                )
                            }
                        }
                        is UrlValidation.Invalid -> {
                            Text(text = check.error, fontSize = 12.sp, color = KeptColors.ErrorRed)
                        }
                        null -> Unit
                    }

                    OutlinedTextField(
                        value = sourceTitle,
                        onValueChange = { if (it.length <= 140) sourceTitle = it },
                        label = { Text("Source title or publication *") },
                        placeholder = { Text("e.g., City Budget Report or Reuters") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        label = { Text("What does this source confirm? *") },
                        placeholder = { Text("Briefly summarize the key milestone or evidence...") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    error?.let { errMsg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KeptColors.BrokenTint,
                            border = BorderStroke(1.dp, KeptColors.BrokenDot.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errMsg,
                                fontSize = 12.sp,
                                color = KeptColors.BrokenText,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        enabled = !submitting,
                        onClick = {
                            val chosenVerdict = verdict
                            if (chosenVerdict == null) {
                                error = "Choose what this source shows: Kept, In Progress, Broken, or Pending."
                                return@Button
                            }
                            val validated = validateSourceUrl(sourceUrl)
                            if (validated !is UrlValidation.Valid) {
                                error = (validated as UrlValidation.Invalid).error
                                return@Button
                            }
                            val cleanTitle = sourceTitle.trim()
                            if (cleanTitle.length < 3) {
                                error = "Enter a brief source title (3–140 characters)."
                                return@Button
                            }
                            val cleanNote = note.trim()
                            if (cleanNote.length < 10) {
                                error = "Explain in 10–500 characters how this source confirms the status."
                                return@Button
                            }
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmitVerification(
                                    chosenVerdict,
                                    validated.url,
                                    cleanTitle,
                                    validated.domain,
                                    cleanNote,
                                )
                                submitting = false
                                if (ok) {
                                    verdict = null
                                    sourceUrl = ""
                                    sourceTitle = ""
                                    note = ""
                                    showForm = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KeptColors.Accent,
                            contentColor = KeptColors.AccentInk,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = when {
                                submitting -> "Publishing…"
                                currentUserId != null -> "Publish confirmation"
                                else -> "Sign in with Google & publish"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            HorizontalDivider(color = KeptColors.Hairline)

            // Community Verifications Section
            Text(
                text = "Community confirmations (${verifications.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkSecondary,
            )

            if (verifications.isEmpty()) {
                Text(
                    text = "No follow-up verifications yet. Be the first to add a primary source confirming whether this goal was completed.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = KeptColors.InkMuted,
                )
            } else {
                verifications.forEach { ver ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KeptColors.SurfaceElevated,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusMiniPill(status = ver.verdict)
                                Text(
                                    text = "${ver.authorName} · ${formatShortDate(ver.createdAt)}",
                                    fontSize = 12.sp,
                                    color = KeptColors.InkMuted,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (currentUserId != null && currentUserId == ver.ownerId) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete verification",
                                        tint = KeptColors.InkMuted,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { onDeleteVerification(ver.id) },
                                    )
                                }
                            }
                            Text(
                                text = ver.note,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = KeptColors.InkPrimary,
                            )
                            SourceLinkCard(
                                domain = ver.sourceDomain,
                                title = ver.sourceTitle,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(ver.sourceUrl)),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Original Source Section
            Text(
                text = "Original promise source",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkSecondary,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KeptColors.InputFill,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusMiniPill(status = promise.status)
                        Text(
                            text = "${promise.authorName} · ${formatShortDate(promise.createdAt)}",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SourceLinkCard(
                        domain = promise.sourceDomain,
                        title = promise.sourceTitle,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(promise.sourceUrl)),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMiniPill(status: PromiseStatus) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = status.pillTint(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(status.dotColor()),
            )
            Text(
                text = status.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = status.pillTextColor(),
            )
        }
    }
}

@Composable
private fun SourceLinkCard(domain: String, title: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = KeptColors.Canvas,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = domain,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.Accent,
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = KeptColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open link",
                tint = KeptColors.InkSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
fun keptFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KeptColors.Accent,
    unfocusedBorderColor = KeptColors.Hairline,
    focusedContainerColor = KeptColors.InputFill,
    unfocusedContainerColor = KeptColors.InputFill,
    focusedTextColor = KeptColors.InkPrimary,
    unfocusedTextColor = KeptColors.InkPrimary,
    focusedLabelColor = KeptColors.Accent,
    unfocusedLabelColor = KeptColors.InkSecondary,
    cursorColor = KeptColors.Accent,
)
