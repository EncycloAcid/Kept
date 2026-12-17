package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import kotlinx.coroutines.launch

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
) {
    val context = LocalContext.current
    var showAddForm by remember(currentPromiseId) { mutableStateOf(false) }
    var selectedFilter by remember(currentPromiseId) { mutableStateOf<InvestigationType?>(null) }

    val otherPromises = remember(allPromises, currentPromiseId) {
        allPromises.filter { it.id != currentPromiseId }
    }
    val promisesById = remember(allPromises) {
        allPromises.associateBy { it.id }
    }
    val filtered = remember(investigations, selectedFilter) {
        if (selectedFilter == null) investigations else investigations.filter { it.contributionType == selectedFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header + Contribute Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Community investigations",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )
                Text(
                    text = "Every entry cites a public source & logs revision history",
                    fontSize = 12.sp,
                    color = KeptColors.InkMuted,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (showAddForm) KeptColors.InputFill else KeptColors.Accent,
                border = BorderStroke(
                    1.dp,
                    if (showAddForm) KeptColors.Hairline else Color.Transparent,
                ),
                modifier = Modifier.clickable { showAddForm = !showAddForm },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Outlined.Close else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (showAddForm) KeptColors.InkPrimary else KeptColors.AccentInk,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (showAddForm) "Close" else "Contribute",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showAddForm) KeptColors.InkPrimary else KeptColors.AccentInk,
                    )
                }
            }
        }

        // Filter Chips by Contribution Type
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            InvestigationFilterChip(
                label = "All (${investigations.size})",
                selected = selectedFilter == null,
                accentColor = KeptColors.InkPrimary,
                onClick = { selectedFilter = null },
            )
            InvestigationType.entries.forEach { type ->
                val count = investigations.count { it.contributionType == type }
                InvestigationFilterChip(
                    label = if (count > 0) "${type.label} ($count)" else type.label,
                    selected = selectedFilter == type,
                    accentColor = type.accentColor(),
                    onClick = { selectedFilter = if (selectedFilter == type) null else type },
                )
            }
        }

        // Collapsible Add Contribution Form
        AnimatedVisibility(visible = showAddForm) {
            AddInvestigationForm(
                otherPromises = otherPromises,
                isSignedIn = currentUserId != null,
                onSubmit = { type, title, body, relatedId, url, srcTitle, domain ->
                    val ok = onAddInvestigation(type, title, body, relatedId, url, srcTitle, domain)
                    if (ok) showAddForm = false
                    ok
                },
            )
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KeptColors.SurfaceElevated,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (selectedFilter == null) {
                            "No community investigations yet"
                        } else {
                            "No ${selectedFilter?.label?.lowercase()} entries yet"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeptColors.InkPrimary,
                    )
                    Text(
                        text = "Link an official document, flag missing evidence, suggest a correction, connect related stories, or challenge an unsupported claim.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = KeptColors.InkSecondary,
                    )
                }
            }
        } else {
            filtered.forEach { inv ->
                InvestigationCard(
                    investigation = inv,
                    linkedPromise = inv.relatedPromiseId.takeIf { it.isNotEmpty() }?.let { promisesById[it] },
                    canEditOrDelete = !inv.isSeedFallback && currentUserId != null && currentUserId == inv.ownerId,
                    onOpenSource = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(inv.sourceUrl)),
                            )
                        }
                    },
                    onOpenRelatedStory = {
                        if (inv.relatedPromiseId.isNotEmpty()) {
                            onOpenRelatedStory(inv.relatedPromiseId)
                        }
                    },
                    onRevise = { title, body, url, srcTitle, domain, changeNote ->
                        onReviseInvestigation(inv, title, body, url, srcTitle, domain, changeNote)
                    },
                    onDelete = { onDeleteInvestigation(inv.id) },
                )
            }
        }
    }
}

@Composable
private fun InvestigationFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = 0.2f) else KeptColors.InputFill,
        border = BorderStroke(
            1.dp,
            if (selected) accentColor.copy(alpha = 0.55f) else KeptColors.Hairline,
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) accentColor else KeptColors.InkSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun InvestigationCard(
    investigation: CommunityInvestigation,
    linkedPromise: CivicPromise?,
    canEditOrDelete: Boolean,
    onOpenSource: () -> Unit,
    onOpenRelatedStory: () -> Unit,
    onRevise: suspend (
        title: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        changeNote: String,
    ) -> Boolean,
    onDelete: () -> Unit,
) {
    var showHistory by remember(investigation.id) { mutableStateOf(false) }
    var showReviseForm by remember(investigation.id) { mutableStateOf(false) }
    val accent = investigation.contributionType.accentColor()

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
            // Top Row: Type Badge + Revision Count + Owner Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = investigation.contributionType.icon(),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = investigation.contributionType.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = KeptColors.Canvas,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.clickable { showHistory = !showHistory },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Toggle revision history",
                                tint = KeptColors.InkSecondary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Rev ${investigation.revisionCount}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkSecondary,
                            )
                        }
                    }
                }

                if (canEditOrDelete) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (showReviseForm) Icons.Outlined.Close else Icons.Outlined.Edit,
                            contentDescription = "Revise contribution",
                            tint = if (showReviseForm) KeptColors.Accent else KeptColors.InkMuted,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable { showReviseForm = !showReviseForm },
                        )
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete contribution",
                            tint = KeptColors.InkMuted,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable(onClick = onDelete),
                        )
                    }
                }
            }

            // Title & Body
            Text(
                text = investigation.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = investigation.body,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = KeptColors.InkSecondary,
            )

            // Connected Story Pill (if linked)
            if (linkedPromise != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x1A60A5FA),
                    border = BorderStroke(1.dp, Color(0x4D60A5FA)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRelatedStory),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(15.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Connected story · ${linkedPromise.location}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF60A5FA),
                            )
                            Text(
                                text = linkedPromise.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open connected story",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            // Visible Cited Primary Source Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = KeptColors.Canvas,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSource),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cited source · ${investigation.sourceDomain}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.Accent,
                        )
                        Text(
                            text = investigation.sourceTitle,
                            fontSize = 12.sp,
                            color = KeptColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open cited source",
                        tint = KeptColors.Accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            // Footer Metadata + Revision History Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${investigation.authorName} · Updated ${formatShortDate(investigation.updatedAt)}",
                    fontSize = 11.sp,
                    color = KeptColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (showHistory) "Hide history" else "History (${investigation.revisionNotes.size.coerceAtLeast(1)})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.Accent,
                    modifier = Modifier.clickable { showHistory = !showHistory },
                )
            }

            // Transparent Revision History Log
            AnimatedVisibility(visible = showHistory) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KeptColors.Canvas,
                    border = BorderStroke(1.dp, KeptColors.Hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = "Revision history (${investigation.revisionCount} ${if (investigation.revisionCount == 1) "version" else "versions"})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkSecondary,
                        )
                        val notes = investigation.revisionNotes.ifEmpty {
                            listOf("Rev 1 (${formatShortDate(investigation.createdAt)}): Initial submission")
                        }
                        notes.forEachIndexed { idx, entry ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == notes.lastIndex) KeptColors.Accent else KeptColors.InkMuted,
                                        ),
                                )
                                Text(
                                    text = entry,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = KeptColors.InkSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Inline Owner Revision Editor
            AnimatedVisibility(visible = showReviseForm && canEditOrDelete) {
                ReviseInvestigationForm(
                    existing = investigation,
                    onSubmit = { title, body, url, srcTitle, domain, changeNote ->
                        val ok = onRevise(title, body, url, srcTitle, domain, changeNote)
                        if (ok) {
                            showReviseForm = false
                            showHistory = true
                        }
                        ok
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddInvestigationForm(
    otherPromises: List<CivicPromise>,
    isSignedIn: Boolean,
    onSubmit: suspend (
        contributionType: InvestigationType,
        title: String,
        body: String,
        relatedPromiseId: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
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

    val urlCheck = remember(sourceUrl) { if (sourceUrl.isBlank()) null else validateSourceUrl(sourceUrl) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.InputFill,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Add community investigation",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InvestigationType.entries.forEach { option ->
                    val selected = type == option
                    val color = option.accentColor()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) color.copy(alpha = 0.22f) else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) color else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable {
                            type = option
                            if (option != InvestigationType.STORY_CONNECTION) {
                                relatedPromiseId = ""
                            }
                        },
                    ) {
                        Text(
                            text = option.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) color else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Text(
                text = type.promptHint,
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
            )

            if (type == InvestigationType.STORY_CONNECTION && otherPromises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Select connected Kept story *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.InkSecondary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        otherPromises.take(8).forEach { candidate ->
                            val picked = relatedPromiseId == candidate.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (picked) Color(0x2660A5FA) else KeptColors.Canvas,
                                border = BorderStroke(
                                    1.dp,
                                    if (picked) Color(0xFF60A5FA) else KeptColors.Hairline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { relatedPromiseId = candidate.id },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = candidate.title,
                                        fontSize = 12.sp,
                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                        color = KeptColors.InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${candidate.officialName} · ${candidate.location}",
                                        fontSize = 10.sp,
                                        color = KeptColors.InkMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text("Headline *") },
                placeholder = { Text("Concise factual summary (5–140 chars)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 500) body = it },
                label = { Text("Evidence & details *") },
                placeholder = { Text("Explain what the source shows, what is missing, or what needs correction") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Required primary source URL *") },
                placeholder = { Text("https://city.gov/audit-or-document") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            InvestigationUrlHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source document title *") },
                placeholder = { Text("e.g., City Auditor FY2025 Capital Spending Report") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let { Text(text = it, fontSize = 12.sp, color = KeptColors.ErrorRed) }

            Button(
                enabled = !submitting,
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanBody = body.trim()
                    val cleanSrcTitle = sourceTitle.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    when {
                        type == InvestigationType.STORY_CONNECTION && relatedPromiseId.isEmpty() ->
                            error = "Choose a related Kept story to connect."
                        cleanTitle.length < 5 -> error = "Enter a headline (5–140 characters)."
                        cleanBody.length < 10 -> error = "Add factual details (10–500 characters)."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanSrcTitle.length < 3 -> error = "Enter a source title (3–140 characters)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    type,
                                    cleanTitle,
                                    cleanBody,
                                    if (type == InvestigationType.STORY_CONNECTION) relatedPromiseId else "",
                                    validated.url,
                                    cleanSrcTitle,
                                    validated.domain,
                                )
                                submitting = false
                                if (ok) {
                                    title = ""
                                    body = ""
                                    relatedPromiseId = ""
                                    sourceUrl = ""
                                    sourceTitle = ""
                                }
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KeptColors.Accent,
                    contentColor = KeptColors.AccentInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Text(
                    text = if (submitting) "Publishing…" else if (isSignedIn) "Publish with source" else "Sign in with Google & publish",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun ReviseInvestigationForm(
    existing: CommunityInvestigation,
    onSubmit: suspend (
        title: String,
        body: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        changeNote: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var title by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.title) }
    var body by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.body) }
    var sourceUrl by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.sourceUrl) }
    var sourceTitle by remember(existing.id, existing.revisionCount) { mutableStateOf(existing.sourceTitle) }
    var changeNote by remember(existing.id, existing.revisionCount) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val urlCheck = remember(sourceUrl) { if (sourceUrl.isBlank()) null else validateSourceUrl(sourceUrl) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = KeptColors.Canvas,
        border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = "Publish Revision #${existing.revisionCount + 1}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.Accent,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text("Updated headline *") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 500) body = it },
                label = { Text("Updated details *") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Primary source URL *") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            InvestigationUrlHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title *") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = changeNote,
                onValueChange = { if (it.length <= 180) changeNote = it },
                label = { Text("Revision note (logged in public history) *") },
                placeholder = { Text("e.g., Added Q2 audit link and corrected spending figure") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let { Text(text = it, fontSize = 12.sp, color = KeptColors.ErrorRed) }

            Button(
                enabled = !submitting,
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanBody = body.trim()
                    val cleanSrcTitle = sourceTitle.trim()
                    val cleanNote = changeNote.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    when {
                        cleanTitle.length < 5 -> error = "Headline must be at least 5 characters."
                        cleanBody.length < 10 -> error = "Details must be at least 10 characters."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanSrcTitle.length < 3 -> error = "Source title must be at least 3 characters."
                        cleanNote.length < 5 -> error = "Describe what changed (5–180 characters) for revision history."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    cleanTitle,
                                    cleanBody,
                                    validated.url,
                                    cleanSrcTitle,
                                    validated.domain,
                                    cleanNote,
                                )
                                submitting = false
                                if (ok) changeNote = ""
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KeptColors.Accent,
                    contentColor = KeptColors.AccentInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            ) {
                Text(
                    text = if (submitting) "Saving revision…" else "Save revision #${existing.revisionCount + 1}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun InvestigationUrlHint(check: UrlValidation?) {
    when (check) {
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
                    text = "Verified domain: ${check.domain}",
                    fontSize = 12.sp,
                    color = KeptColors.ValidGreen,
                )
            }
        }
        is UrlValidation.Invalid -> {
            Text(text = check.error, fontSize = 12.sp, color = KeptColors.ErrorRed)
        }
        null -> Unit
    }
}

private fun InvestigationType.icon(): ImageVector = when (this) {
    InvestigationType.SOURCE_DOCUMENT -> Icons.Outlined.Description
    InvestigationType.MISSING_EVIDENCE -> Icons.Outlined.Search
    InvestigationType.CORRECTION -> Icons.AutoMirrored.Outlined.FactCheck
    InvestigationType.STORY_CONNECTION -> Icons.Outlined.Hub
    InvestigationType.CLAIM_CHALLENGE -> Icons.Outlined.Flag
}

private fun InvestigationType.accentColor(): Color = when (this) {
    InvestigationType.SOURCE_DOCUMENT -> Color(0xFF38BDF8)
    InvestigationType.MISSING_EVIDENCE -> Color(0xFFFBBF24)
    InvestigationType.CORRECTION -> Color(0xFF34D399)
    InvestigationType.STORY_CONNECTION -> Color(0xFF60A5FA)
    InvestigationType.CLAIM_CHALLENGE -> Color(0xFFF87171)
}
