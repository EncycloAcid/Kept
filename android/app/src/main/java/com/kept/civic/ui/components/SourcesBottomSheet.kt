package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.font.FontFamily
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
import com.kept.civic.ui.theme.badgeBg
import com.kept.civic.ui.theme.badgeInk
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
    var verdict by remember(promise.id) { mutableStateOf(PromiseStatus.KEPT) }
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
        containerColor = KeptColors.SheetBg,
        contentColor = KeptColors.InkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${promise.officialRole.label.uppercase()} · ${promise.officialName.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = KeptColors.WarmGold,
                    )
                    Text(
                        text = "Source Verification Log",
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

            // Summary card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KeptColors.ElevatedBg,
                border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "“${promise.title}”",
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = KeptColors.InkPrimary,
                    )
                    Button(
                        onClick = { showForm = !showForm },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showForm) KeptColors.InputBg else KeptColors.WarmGold,
                            contentColor = if (showForm) KeptColors.InkSecondary else KeptColors.WarmGoldInk,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = if (showForm) Icons.Outlined.Close else Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showForm) "Hide form" else "Submit source confirmation",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (showForm) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x18E6C78C),
                    border = BorderStroke(1.dp, Color(0x3DE6C78C)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = KeptColors.WarmGold,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = "A public source link is required to confirm whether this goal was completed, remains in progress, or was broken.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }

                Text(
                    text = "Goal status verdict",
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
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) option.badgeBg().copy(alpha = 0.28f) else KeptColors.InputBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) option.badgeBg() else KeptColors.BorderSubtle,
                            ),
                            modifier = Modifier.clickable { verdict = option },
                        ) {
                            Text(
                                text = option.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("Confirming source URL *") },
                    placeholder = { Text("https://city.gov/report-or-news") },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                    singleLine = true,
                    colors = keptFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                when (val check = liveUrlCheck) {
                    is UrlValidation.Valid -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = KeptColors.ValidGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Source domain verified: ${check.domain}",
                                fontSize = 12.sp,
                                color = KeptColors.ValidGreen,
                            )
                        }
                    }
                    is UrlValidation.Invalid -> {
                        Text(
                            text = check.error,
                            fontSize = 12.sp,
                            color = KeptColors.ErrorRed,
                        )
                    }
                    null -> Unit
                }

                OutlinedTextField(
                    value = sourceTitle,
                    onValueChange = { if (it.length <= 140) sourceTitle = it },
                    label = { Text("Source title or outlet *") },
                    placeholder = { Text("e.g., City Comptroller 2026 Audit or AP News") },
                    singleLine = true,
                    colors = keptFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 500) note = it },
                    label = { Text("Evidence summary *") },
                    placeholder = { Text("How does this source confirm whether the goal was completed?") },
                    minLines = 3,
                    maxLines = 5,
                    colors = keptFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                error?.let { errMsg ->
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0x33B83333),
                        border = BorderStroke(1.dp, Color(0x8CB83333)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errMsg,
                            fontSize = 12.sp,
                            color = Color(0xFFFFD0D0),
                            modifier = Modifier.padding(11.dp),
                        )
                    }
                }

                Button(
                    enabled = !submitting,
                    onClick = {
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
                                verdict,
                                validated.url,
                                cleanTitle,
                                validated.domain,
                                cleanNote,
                            )
                            submitting = false
                            if (ok) {
                                sourceUrl = ""
                                sourceTitle = ""
                                note = ""
                                showForm = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KeptColors.WarmGold,
                        contentColor = KeptColors.WarmGoldInk,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(
                        text = when {
                            submitting -> "Publishing verification…"
                            currentUserId != null -> "Publish source confirmation"
                            else -> "Sign in with Google & publish"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Community confirmations
            Text(
                text = "COMMUNITY CONFIRMATIONS (${verifications.size})",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
            )

            if (verifications.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KeptColors.InputBg,
                    border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No follow-up verifications yet. Add a primary source above to confirm whether this goal was completed.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = KeptColors.InkMuted,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                verifications.forEach { ver ->
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = KeptColors.ElevatedBg,
                        border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ver.verdict.badgeBg())
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = ver.verdict.shortLabel,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ver.verdict.badgeInk(),
                                    )
                                }
                                Text(
                                    text = "${ver.authorName} · ${formatShortDate(ver.createdAt)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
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
                            SourceLinkRow(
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

            // Original promise source
            Text(
                text = "ORIGINAL PROMISE SOURCE",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
            )
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = KeptColors.InputBg,
                border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(promise.status.badgeBg())
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "INITIAL · ${promise.status.shortLabel}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = promise.status.badgeInk(),
                            )
                        }
                        Text(
                            text = "${promise.authorName} · ${formatShortDate(promise.createdAt)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SourceLinkRow(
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
private fun SourceLinkRow(domain: String, title: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = KeptColors.InputBg,
        border = BorderStroke(1.dp, KeptColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = domain,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = KeptColors.WarmGold,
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
                imageVector = Icons.Outlined.OpenInNew,
                contentDescription = "Open source link",
                tint = KeptColors.InkSecondary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
fun keptFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KeptColors.WarmGold,
    unfocusedBorderColor = KeptColors.BorderSubtle,
    focusedContainerColor = KeptColors.InputBg,
    unfocusedContainerColor = KeptColors.InputBg,
    focusedTextColor = KeptColors.InkPrimary,
    unfocusedTextColor = KeptColors.InkPrimary,
    focusedLabelColor = KeptColors.WarmGold,
    unfocusedLabelColor = KeptColors.InkSecondary,
    cursorColor = KeptColors.WarmGold,
)
