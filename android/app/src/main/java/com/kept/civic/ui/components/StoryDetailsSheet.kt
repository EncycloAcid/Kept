package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RelatedStoryLink
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.formatCompactUsd
import com.kept.civic.model.formatShortDate
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.dotColor
import com.kept.civic.ui.theme.pillTextColor
import com.kept.civic.ui.theme.pillTint
import kotlinx.coroutines.launch

private enum class StoryTab(val label: String) {
    OVERVIEW("People & Map"),
    TIMELINE("Timeline & Clips"),
    FOLLOW_MONEY("Follow the Money"),
    INVESTIGATE("Investigate"),
    EVIDENCE("Evidence"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryDetailsSheet(
    promise: CivicPromise,
    effectiveStatus: PromiseStatus,
    actors: List<StoryActor>,
    events: List<StoryEvent>,
    records: List<StoryRecord>,
    investigations: List<CommunityInvestigation>,
    verifications: List<SourceVerification>,
    relatedStories: List<RelatedStoryLink>,
    allPromises: List<CivicPromise>,
    initialShowVerifyForm: Boolean,
    currentUserId: String?,
    onDismiss: () -> Unit,
    onOpenActorProfile: (actorName: String) -> Unit,
    onOpenRelatedStory: (promiseId: String) -> Unit,
    onSubmitVerification: suspend (
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) -> Boolean,
    onAddActor: suspend (
        name: String,
        roleType: ActorRoleType,
        roleSummary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
    onAddEvent: suspend (
        eventDate: String,
        stage: TimelineStage,
        title: String,
        description: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
    onAddRecord: suspend (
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
    onDeleteVerification: (String) -> Unit,
    onDeleteActor: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onDeleteInvestigation: (String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember(promise.id, initialShowVerifyForm) {
        mutableStateOf(if (initialShowVerifyForm) StoryTab.EVIDENCE else StoryTab.OVERVIEW)
    }
    var showActorForm by remember(promise.id) { mutableStateOf(false) }
    var showEventForm by remember(promise.id) { mutableStateOf(false) }
    var showRecordForm by remember(promise.id) { mutableStateOf(false) }
    var defaultRecordType by remember(promise.id) { mutableStateOf(StoryRecordType.LAW_POLICY) }
    var showVerifyForm by remember(promise.id, initialShowVerifyForm) {
        mutableStateOf(initialShowVerifyForm)
    }

    val statementsAndVideos = remember(records) {
        records.filter { it.recordType == StoryRecordType.STATEMENT || it.recordType == StoryRecordType.VIDEO }
    }
    val lawsAndPolicies = remember(records) {
        records.filter { it.recordType == StoryRecordType.LAW_POLICY }
    }
    val fundingRecords = remember(records) {
        records.filter { it.recordType == StoryRecordType.FUNDING }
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
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "The Story · Investigation",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.Accent,
                    )
                    Text(
                        text = "Behind the Promise",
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

            // Compact Hero Banner Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KeptColors.SurfaceElevated,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp),
                    ) {
                        Image(
                            painter = painterResource(id = promise.backdropKey.drawableRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color(0x280A0B0E),
                                        1f to Color(0xF01A1D25),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StoryStatusPill(status = effectiveStatus)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xB80A0B0E),
                            ) {
                                Text(
                                    text = promise.location,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KeptColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xCC0A0B0E),
                            border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clickable { onOpenActorProfile(promise.officialName) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Hub,
                                    contentDescription = null,
                                    tint = KeptColors.Accent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Map",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KeptColors.InkPrimary,
                                )
                            }
                        }
                        Text(
                            text = promise.officialName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.InkSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                .clickable { onOpenActorProfile(promise.officialName) },
                        )
                    }

                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = promise.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "${actors.size} involved  ·  ${events.size} events  ·  ${fundingRecords.size} budgets  ·  ${investigations.size} investigations  ·  Target ${promise.targetDate}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkMuted,
                        )
                    }
                }
            }

            // Sleek Horizontal Story Investigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoryTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) KeptColors.InkPrimary else KeptColors.InputFill,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { activeTab = tab },
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // =====================================================================
            // TAB 1: PEOPLE, RELATIONSHIP MAP & RELATED STORIES
            // =====================================================================
            if (activeTab == StoryTab.OVERVIEW) {
                // Quick Visual Map Entry Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KeptColors.AccentSoft,
                    border = BorderStroke(1.dp, KeptColors.Accent.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenActorProfile(promise.officialName) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KeptColors.Accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Hub,
                                contentDescription = null,
                                tint = KeptColors.AccentInk,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Explore Political Relationship Map",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkPrimary,
                            )
                            Text(
                                text = "See how ${promise.officialName} connects to councils, agencies, funders, and projects",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = KeptColors.InkSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KeptColors.Accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Everyone Involved Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Everyone involved",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Tap any person or org to explore their map",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SmallActionPill(
                        label = if (showActorForm) "Close" else "Add",
                        isClose = showActorForm,
                        onClick = { showActorForm = !showActorForm },
                    )
                }

                // Accountability Distinction Note
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x14FFFFFF),
                    border = BorderStroke(1.dp, KeptColors.Hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = KeptColors.InkSecondary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp),
                        )
                        Text(
                            text = "Being involved doesn’t automatically mean being responsible for the outcome. Kept documents each person or organization’s actual role and cites the evidence.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = KeptColors.InkSecondary,
                        )
                    }
                }

                AnimatedVisibility(visible = showActorForm) {
                    AddActorForm(
                        isSignedIn = currentUserId != null,
                        onSubmit = { name, role, summary, url, title, domain ->
                            val ok = onAddActor(name, role, summary, url, title, domain)
                            if (ok) showActorForm = false
                            ok
                        },
                    )
                }

                actors.forEach { actor ->
                    ActorRoleCard(
                        actor = actor,
                        canDelete = !actor.isSeedFallback && currentUserId != null && currentUserId == actor.ownerId,
                        onClickProfile = { onOpenActorProfile(actor.name) },
                        onOpenSource = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(actor.sourceUrl)),
                                )
                            }
                        },
                        onDelete = { onDeleteActor(actor.id) },
                    )
                }

                // Related Promises & Stories
                if (relatedStories.isNotEmpty()) {
                    HorizontalDivider(color = KeptColors.Hairline)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Related promises & stories",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "See how decisions, funding, and actors connect across Kept",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                        relatedStories.forEach { related ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = KeptColors.SurfaceElevated,
                                border = BorderStroke(1.dp, KeptColors.Hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenRelatedStory(related.promise.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            StoryStatusPill(status = related.effectiveStatus)
                                            Text(
                                                text = related.connectionReason,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = KeptColors.Accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = related.promise.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KeptColors.InkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${related.promise.officialName} · ${related.promise.location}",
                                            fontSize = 12.sp,
                                            color = KeptColors.InkMuted,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open related story",
                                        tint = KeptColors.InkMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =====================================================================
            // TAB 2: TIMELINE & ORIGINAL STATEMENTS / VIDEOS
            // =====================================================================
            if (activeTab == StoryTab.TIMELINE) {
                // Original Statements & Videos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Original statements & videos",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Speeches, press briefings, and official quotes",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SmallActionPill(
                        label = if (showRecordForm && (defaultRecordType == StoryRecordType.STATEMENT || defaultRecordType == StoryRecordType.VIDEO)) "Close" else "Add",
                        isClose = showRecordForm && (defaultRecordType == StoryRecordType.STATEMENT || defaultRecordType == StoryRecordType.VIDEO),
                        onClick = {
                            defaultRecordType = StoryRecordType.VIDEO
                            showRecordForm = !showRecordForm
                        },
                    )
                }

                AnimatedVisibility(
                    visible = showRecordForm && (defaultRecordType == StoryRecordType.STATEMENT || defaultRecordType == StoryRecordType.VIDEO),
                ) {
                    AddStoryRecordForm(
                        allowedTypes = listOf(StoryRecordType.VIDEO, StoryRecordType.STATEMENT),
                        initialType = defaultRecordType,
                        isSignedIn = currentUserId != null,
                        onSubmit = { type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain ->
                            val ok = onAddRecord(
                                type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain,
                            )
                            if (ok) showRecordForm = false
                            ok
                        },
                    )
                }

                if (statementsAndVideos.isEmpty()) {
                    Text(
                        text = "No extra speeches or video clips added yet—tap Add to link a press briefing or statement.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    statementsAndVideos.forEach { rec ->
                        StoryRecordCard(
                            record = rec,
                            canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                            onOpen = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)),
                                    )
                                }
                            },
                            onDelete = { onDeleteRecord(rec.id) },
                        )
                    }
                }

                HorizontalDivider(color = KeptColors.Hairline)

                // Story Timeline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Timeline of events",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "How one decision led to the next",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SmallActionPill(
                        label = if (showEventForm) "Close" else "Add step",
                        isClose = showEventForm,
                        onClick = { showEventForm = !showEventForm },
                    )
                }

                AnimatedVisibility(visible = showEventForm) {
                    AddEventForm(
                        isSignedIn = currentUserId != null,
                        onSubmit = { date, stage, title, desc, url, srcTitle, domain ->
                            val ok = onAddEvent(date, stage, title, desc, url, srcTitle, domain)
                            if (ok) showEventForm = false
                            ok
                        },
                    )
                }

                if (events.isEmpty()) {
                    Text(
                        text = "No timeline milestones logged yet.",
                        fontSize = 13.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        events.forEachIndexed { idx, event ->
                            TimelineNodeRow(
                                event = event,
                                isLast = idx == events.lastIndex,
                                canDelete = !event.isSeedFallback && currentUserId != null && currentUserId == event.ownerId,
                                onOpenSource = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(event.sourceUrl)),
                                        )
                                    }
                                },
                                onDelete = { onDeleteEvent(event.id) },
                            )
                        }
                    }
                }
            }

            // =====================================================================
            // TAB 3: FOLLOW THE MONEY & CONNECTED LAWS / POLICIES
            // =====================================================================
            if (activeTab == StoryTab.FOLLOW_MONEY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Follow the money",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Proposed budget, approved funding, actual spending, recipients & progress",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SmallActionPill(
                        label = if (showRecordForm && defaultRecordType == StoryRecordType.FUNDING) "Close" else "Add",
                        isClose = showRecordForm && defaultRecordType == StoryRecordType.FUNDING,
                        onClick = {
                            defaultRecordType = StoryRecordType.FUNDING
                            showRecordForm = !showRecordForm
                        },
                    )
                }

                AnimatedVisibility(visible = showRecordForm && defaultRecordType == StoryRecordType.FUNDING) {
                    AddStoryRecordForm(
                        allowedTypes = listOf(StoryRecordType.FUNDING),
                        initialType = StoryRecordType.FUNDING,
                        isSignedIn = currentUserId != null,
                        onSubmit = { type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain ->
                            val ok = onAddRecord(
                                type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain,
                            )
                            if (ok) showRecordForm = false
                            ok
                        },
                    )
                }

                if (fundingRecords.isEmpty()) {
                    Text(
                        text = "No public spending records logged yet—add a budget, bond, or contract document to track public money.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    fundingRecords.forEach { rec ->
                        FundingRecordCard(
                            record = rec,
                            canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                            onOpen = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)),
                                    )
                                }
                            },
                            onOpenRecipientProfile = onOpenActorProfile,
                            onDelete = { onDeleteRecord(rec.id) },
                        )
                    }
                }

                HorizontalDivider(color = KeptColors.Hairline)

                // Connected Laws & Policies
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Laws & policies connected",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Bills, ordinances, rules, and agreements",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    SmallActionPill(
                        label = if (showRecordForm && defaultRecordType == StoryRecordType.LAW_POLICY) "Close" else "Add",
                        isClose = showRecordForm && defaultRecordType == StoryRecordType.LAW_POLICY,
                        onClick = {
                            defaultRecordType = StoryRecordType.LAW_POLICY
                            showRecordForm = !showRecordForm
                        },
                    )
                }

                AnimatedVisibility(visible = showRecordForm && defaultRecordType == StoryRecordType.LAW_POLICY) {
                    AddStoryRecordForm(
                        allowedTypes = listOf(StoryRecordType.LAW_POLICY),
                        initialType = StoryRecordType.LAW_POLICY,
                        isSignedIn = currentUserId != null,
                        onSubmit = { type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain ->
                            val ok = onAddRecord(
                                type, title, sub, summary, proposed, alloc, spent, progressPct, recipients, url, srcTitle, domain,
                            )
                            if (ok) showRecordForm = false
                            ok
                        },
                    )
                }

                if (lawsAndPolicies.isEmpty()) {
                    Text(
                        text = "No legislation or policy rules linked yet.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    lawsAndPolicies.forEach { rec ->
                        StoryRecordCard(
                            record = rec,
                            canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                            onOpen = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)),
                                    )
                                }
                            },
                            onDelete = { onDeleteRecord(rec.id) },
                        )
                    }
                }
            }

            // =====================================================================
            // TAB 4: COMMUNITY INVESTIGATIONS
            // =====================================================================
            if (activeTab == StoryTab.INVESTIGATE) {
                CommunityInvestigationsSection(
                    currentPromiseId = promise.id,
                    investigations = investigations,
                    allPromises = allPromises,
                    currentUserId = currentUserId,
                    onOpenRelatedStory = onOpenRelatedStory,
                    onAddInvestigation = onAddInvestigation,
                    onReviseInvestigation = onReviseInvestigation,
                    onDeleteInvestigation = onDeleteInvestigation,
                )
            }

            // =====================================================================
            // TAB 5: EVIDENCE OF PROGRESS OR COMPLETION
            // =====================================================================
            if (activeTab == StoryTab.EVIDENCE) {
                Text(
                    text = "Evidence of progress & completion",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )

                Button(
                    onClick = { showVerifyForm = !showVerifyForm },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showVerifyForm) KeptColors.InputFill else KeptColors.Accent,
                        contentColor = if (showVerifyForm) KeptColors.InkSecondary else KeptColors.AccentInk,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Icon(
                        imageVector = if (showVerifyForm) Icons.Outlined.Close else Icons.Rounded.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = if (showVerifyForm) "Hide verification form" else "Confirm goal status with source",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                AnimatedVisibility(visible = showVerifyForm) {
                    InlineVerifyForm(
                        isSignedIn = currentUserId != null,
                        onSubmit = { verdict, url, title, domain, note ->
                            val ok = onSubmitVerification(verdict, url, title, domain, note)
                            if (ok) showVerifyForm = false
                            ok
                        },
                    )
                }

                verifications.forEach { ver ->
                    EvidenceSourceCard(
                        badgeText = ver.verdict.label,
                        badgeDot = ver.verdict.dotColor(),
                        badgeTint = ver.verdict.pillTint(),
                        badgeTextColor = ver.verdict.pillTextColor(),
                        title = ver.sourceTitle,
                        subtitle = ver.note,
                        meta = "${ver.authorName} · ${formatShortDate(ver.createdAt)} · ${ver.sourceDomain}",
                        canDelete = currentUserId != null && currentUserId == ver.ownerId,
                        onOpen = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(ver.sourceUrl)),
                                )
                            }
                        },
                        onDelete = { onDeleteVerification(ver.id) },
                    )
                }

                EvidenceSourceCard(
                    badgeText = "Original promise",
                    badgeDot = KeptColors.InkSecondary,
                    badgeTint = KeptColors.GlassLight,
                    badgeTextColor = KeptColors.InkPrimary,
                    title = promise.sourceTitle,
                    subtitle = "Primary record establishing this commitment.",
                    meta = "${promise.authorName} · ${formatShortDate(promise.createdAt)} · ${promise.sourceDomain}",
                    canDelete = false,
                    onOpen = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(promise.sourceUrl)),
                            )
                        }
                    },
                    onDelete = {},
                )
            }
        }
    }
}

@Composable
private fun SmallActionPill(label: String, isClose: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isClose) KeptColors.InputFill else KeptColors.GlassLight,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isClose) Icons.Outlined.Close else Icons.Outlined.Add,
                contentDescription = null,
                tint = KeptColors.InkPrimary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkPrimary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundingRecordCard(
    record: StoryRecord,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onOpenRecipientProfile: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val maxAmount = maxOf(record.proposedUsd, record.allocatedUsd, record.spentUsd, 1L).toFloat()
    val hasMoneyFigures = record.proposedUsd > 0L || record.allocatedUsd > 0L || record.spentUsd > 0L
    val recipientList = remember(record.recipients) {
        record.recipients
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = record.subtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (canDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete funding record",
                        tint = KeptColors.InkMuted,
                        modifier = Modifier
                            .size(17.dp)
                            .clickable(onClick = onDelete),
                    )
                }
            }

            Text(
                text = record.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            // 3-Stage Public Spending Visualization: Proposed -> Approved -> Actual Expenditure
            if (hasMoneyFigures) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KeptColors.Canvas,
                    border = BorderStroke(1.dp, KeptColors.Hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (record.proposedUsd > 0L) {
                            BudgetComparisonBar(
                                label = "Original proposed budget",
                                amountText = formatCompactUsd(record.proposedUsd),
                                ratio = (record.proposedUsd / maxAmount).coerceIn(0f, 1f),
                                barColor = Color(0xFF94A3B8),
                            )
                        }
                        if (record.allocatedUsd > 0L) {
                            BudgetComparisonBar(
                                label = "Approved funding",
                                amountText = formatCompactUsd(record.allocatedUsd),
                                ratio = (record.allocatedUsd / maxAmount).coerceIn(0f, 1f),
                                barColor = Color(0xFF38BDF8),
                            )
                        }
                        BudgetComparisonBar(
                            label = "Actual reported expenditure",
                            amountText = formatCompactUsd(record.spentUsd),
                            ratio = (record.spentUsd / maxAmount).coerceIn(0f, 1f),
                            barColor = KeptColors.Accent,
                        )
                    }
                }
            }

            // Project Progress Indicator
            if (record.progressPercent > 0 || hasMoneyFigures) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Project progress",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.InkSecondary,
                        )
                        Text(
                            text = "${record.progressPercent}% complete",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (record.progressPercent >= 100) KeptColors.Accent else Color(0xFFFBBF24),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (record.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (record.progressPercent >= 100) KeptColors.Accent else Color(0xFFFBBF24),
                        trackColor = KeptColors.Canvas,
                    )
                }
            }

            Text(
                text = record.summary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = KeptColors.InkSecondary,
            )

            // Contractors & Recipients Chips
            if (recipientList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Contractors & recipients",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.InkMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recipientList.forEach { recipient ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = KeptColors.Canvas,
                                border = BorderStroke(1.dp, KeptColors.Hairline),
                                modifier = Modifier.clickable { onOpenRecipientProfile(recipient) },
                            ) {
                                Text(
                                    text = recipient,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KeptColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Government Document Source Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = KeptColors.Canvas,
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Government document · ${record.sourceDomain}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.Accent,
                        )
                        Text(
                            text = record.sourceTitle,
                            fontSize = 12.sp,
                            color = KeptColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open government document",
                        tint = KeptColors.Accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetComparisonBar(
    label: String,
    amountText: String,
    ratio: Float,
    barColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = KeptColors.InkSecondary,
            )
            Text(
                text = amountText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = barColor,
            )
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = barColor,
            trackColor = KeptColors.SurfaceElevated,
        )
    }
}

@Composable
private fun StoryRecordCard(
    record: StoryRecord,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val (icon, accentColor) = when (record.recordType) {
        StoryRecordType.VIDEO -> Icons.Outlined.PlayCircle to Color(0xFFFB923C)
        StoryRecordType.STATEMENT -> Icons.Outlined.RecordVoiceOver to Color(0xFF34D399)
        StoryRecordType.LAW_POLICY -> Icons.Outlined.Balance to Color(0xFF60A5FA)
        StoryRecordType.FUNDING -> Icons.Outlined.Payments to Color(0xFF38BDF8)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${record.recordType.label} · ${record.subtitle}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete record",
                            tint = KeptColors.InkMuted,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable(onClick = onDelete),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open source",
                        tint = KeptColors.Accent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Text(
                text = record.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = record.summary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = KeptColors.InkSecondary,
            )
            Text(
                text = "Source · ${record.sourceDomain} · ${record.sourceTitle}",
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddStoryRecordForm(
    allowedTypes: List<StoryRecordType>,
    initialType: StoryRecordType,
    isSignedIn: Boolean,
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
    var recordType by remember(initialType) { mutableStateOf(initialType) }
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
                text = "Add ${recordType.label.lowercase()} record",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            if (allowedTypes.size > 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allowedTypes.forEach { t ->
                        val selected = recordType == t
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) KeptColors.InkPrimary else KeptColors.Canvas,
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color.Transparent else KeptColors.Hairline,
                            ),
                            modifier = Modifier.clickable { recordType = t },
                        ) {
                            Text(
                                text = t.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text("Title *") },
                placeholder = {
                    Text(
                        when (recordType) {
                            StoryRecordType.FUNDING -> "e.g., FY2026 Transit Capital Bond"
                            StoryRecordType.LAW_POLICY -> "e.g., City Ordinance 2025-14"
                            StoryRecordType.VIDEO -> "e.g., Mayor Press Conference Clip"
                            StoryRecordType.STATEMENT -> "e.g., Official Campaign Pledge"
                        },
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { if (it.length <= 120) subtitle = it },
                label = { Text("Status / Tag *") },
                placeholder = {
                    Text(
                        when (recordType) {
                            StoryRecordType.FUNDING -> "e.g., Municipal Bond · FY25–FY27"
                            StoryRecordType.LAW_POLICY -> "e.g., Enacted · City Council"
                            else -> "e.g., Official Briefing · Mar 2026"
                        },
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            if (recordType == StoryRecordType.FUNDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = proposedInput,
                        onValueChange = { proposedInput = it.filter { ch -> ch.isDigit() }.take(13) },
                        label = { Text("Proposed (USD)") },
                        placeholder = { Text("18000000") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = allocatedInput,
                        onValueChange = { allocatedInput = it.filter { ch -> ch.isDigit() }.take(13) },
                        label = { Text("Approved (USD)") },
                        placeholder = { Text("15000000") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = spentInput,
                        onValueChange = { spentInput = it.filter { ch -> ch.isDigit() }.take(13) },
                        label = { Text("Actual spent (USD)") },
                        placeholder = { Text("8200000") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = progressInput,
                        onValueChange = { progressInput = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Progress (0–100%)") },
                        placeholder = { Text("55") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = keptFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = recipientsInput,
                    onValueChange = { if (it.length <= 240) recipientsInput = it },
                    label = { Text("Contractors & recipients") },
                    placeholder = { Text("e.g., Public Works Dept., Metro Paving LLC (comma-separated)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = keptFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { if (it.length <= 400) summary = it },
                label = { Text("Summary *") },
                placeholder = { Text("Factual overview of what this document, video, or budget covers") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Primary source URL *") },
                placeholder = { Text("https://official.gov/document-or-video") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            UrlValidationHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Government document / source title *") },
                placeholder = { Text("e.g., Official City Budget PDF") },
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
                    val cleanSub = subtitle.trim()
                    val cleanSum = summary.trim()
                    val cleanSrcTitle = sourceTitle.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    val proposed = proposedInput.toLongOrNull() ?: 0L
                    val alloc = allocatedInput.toLongOrNull() ?: 0L
                    val spent = spentInput.toLongOrNull() ?: 0L
                    val progressPct = (progressInput.toIntOrNull() ?: 0).coerceIn(0, 100)
                    val cleanRecipients = recipientsInput.trim().take(240)
                    when {
                        cleanTitle.length < 5 -> error = "Enter a title (5–140 chars)."
                        cleanSub.length < 2 -> error = "Enter a brief tag or status (2–120 chars)."
                        cleanSum.length < 10 -> error = "Add a factual summary (10–400 chars)."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanSrcTitle.length < 3 -> error = "Enter a source title (3–140 chars)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    recordType,
                                    cleanTitle,
                                    cleanSub,
                                    cleanSum,
                                    proposed,
                                    alloc,
                                    spent,
                                    progressPct,
                                    cleanRecipients,
                                    validated.url,
                                    cleanSrcTitle,
                                    validated.domain,
                                )
                                submitting = false
                                if (ok) {
                                    title = ""
                                    subtitle = ""
                                    summary = ""
                                    proposedInput = ""
                                    allocatedInput = ""
                                    spentInput = ""
                                    progressInput = ""
                                    recipientsInput = ""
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
                    text = if (submitting) "Saving…" else if (isSignedIn) "Save record" else "Sign in with Google & save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun ActorRoleCard(
    actor: StoryActor,
    canDelete: Boolean,
    onClickProfile: () -> Unit,
    onOpenSource: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickProfile),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(actor.roleType.badgeTint()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = actor.roleType.icon(),
                        contentDescription = null,
                        tint = actor.roleType.badgeColor(),
                        modifier = Modifier.size(21.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = actor.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = actor.roleType.badgeTint(),
                        ) {
                            Text(
                                text = actor.roleType.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = actor.roleType.badgeColor(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = actor.roleSummary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = KeptColors.InkSecondary,
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open profile & relationship map",
                    tint = KeptColors.InkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = KeptColors.Canvas,
                    modifier = Modifier.clickable(onClick = onOpenSource),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "Source · ${actor.sourceDomain}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.Accent,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open source",
                            tint = KeptColors.Accent,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                if (canDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove stakeholder",
                        tint = KeptColors.InkMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onDelete),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineNodeRow(
    event: StoryEvent,
    isLast: Boolean,
    canDelete: Boolean,
    onOpenSource: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isLast) KeptColors.Accent else KeptColors.InkSecondary),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(KeptColors.Hairline),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 4.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${event.eventDate}  ·  ${event.stage.label}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KeptColors.Accent,
                )
                if (canDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete milestone",
                        tint = KeptColors.InkMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onDelete),
                    )
                }
            }
            Text(
                text = event.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = event.description,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = KeptColors.InkSecondary,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenSource)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "${event.sourceDomain} · ${event.sourceTitle}",
                    fontSize = 11.sp,
                    color = KeptColors.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open source",
                    tint = KeptColors.InkMuted,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun EvidenceSourceCard(
    badgeText: String,
    badgeDot: Color,
    badgeTint: Color,
    badgeTextColor: Color,
    title: String,
    subtitle: String,
    meta: String,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeTint,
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
                                .background(badgeDot),
                        )
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeTextColor,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (canDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = KeptColors.InkMuted,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable(onClick = onDelete),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open source",
                        tint = KeptColors.Accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = KeptColors.InkSecondary,
            )
            Text(
                text = meta,
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddActorForm(
    isSignedIn: Boolean,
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
                text = "Add person or organization",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it },
                label = { Text("Name *") },
                placeholder = { Text("e.g., City Council, Public Works Dept.") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ActorRoleType.entries.forEach { role ->
                    val selected = roleType == role
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) role.badgeTint() else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) role.badgeColor() else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { roleType = role },
                    ) {
                        Text(
                            text = role.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) role.badgeColor() else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { if (it.length <= 240) summary = it },
                label = { Text("Documented role in this story *") },
                placeholder = { Text("What specific action or role did they have?") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Source URL confirming role *") },
                placeholder = { Text("https://city.gov/minutes-or-report") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            UrlValidationHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title *") },
                placeholder = { Text("e.g., Council Roll Call Vote Record") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let {
                Text(text = it, fontSize = 12.sp, color = KeptColors.ErrorRed)
            }

            Button(
                enabled = !submitting,
                onClick = {
                    val cleanName = name.trim()
                    val cleanSummary = summary.trim()
                    val cleanTitle = sourceTitle.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    when {
                        cleanName.length < 2 -> error = "Enter a name (2–100 characters)."
                        cleanSummary.length < 5 -> error = "Describe their role (5–240 characters)."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanTitle.length < 3 -> error = "Enter a source title (3–140 characters)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    cleanName,
                                    roleType,
                                    cleanSummary,
                                    validated.url,
                                    cleanTitle,
                                    validated.domain,
                                )
                                submitting = false
                                if (ok) {
                                    name = ""
                                    summary = ""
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
                    text = if (submitting) "Saving…" else if (isSignedIn) "Save stakeholder" else "Sign in with Google & save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEventForm(
    isSignedIn: Boolean,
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
    var eventDate by remember { mutableStateOf("Dec 2026") }
    var stage by remember { mutableStateOf(TimelineStage.IMPLEMENTATION) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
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
                text = "Add timeline milestone",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            OutlinedTextField(
                value = eventDate,
                onValueChange = { if (it.length <= 32) eventDate = it },
                label = { Text("Date or period *") },
                placeholder = { Text("e.g., Mar 2026 or 2026-05-12") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TimelineStage.entries.forEach { st ->
                    val selected = stage == st
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) KeptColors.InkPrimary else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { stage = st },
                    ) {
                        Text(
                            text = st.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text("Milestone headline *") },
                placeholder = { Text("e.g., City Council approves funding") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 400) description = it },
                label = { Text("What happened? *") },
                placeholder = { Text("Factual summary of this step in the chain of events") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Source URL *") },
                placeholder = { Text("https://city.gov/budget-or-press-release") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            UrlValidationHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title *") },
                placeholder = { Text("e.g., FY2026 Adopted City Budget") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let {
                Text(text = it, fontSize = 12.sp, color = KeptColors.ErrorRed)
            }

            Button(
                enabled = !submitting,
                onClick = {
                    val cleanDate = eventDate.trim()
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    val cleanSrcTitle = sourceTitle.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    when {
                        cleanDate.length < 4 -> error = "Enter a date or period (e.g., Mar 2026)."
                        cleanTitle.length < 5 -> error = "Enter a milestone headline (5–140 chars)."
                        cleanDesc.length < 10 -> error = "Summarize what happened (10–400 chars)."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanSrcTitle.length < 3 -> error = "Enter a source title (3–140 chars)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    cleanDate,
                                    stage,
                                    cleanTitle,
                                    cleanDesc,
                                    validated.url,
                                    cleanSrcTitle,
                                    validated.domain,
                                )
                                submitting = false
                                if (ok) {
                                    title = ""
                                    description = ""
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
                    text = if (submitting) "Saving…" else if (isSignedIn) "Save timeline step" else "Sign in with Google & save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineVerifyForm(
    isSignedIn: Boolean,
    onSubmit: suspend (
        verdict: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        note: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    // No verdict is preselected, so the form doesn't nudge people toward any outcome.
    var verdict by remember { mutableStateOf<PromiseStatus?>(null) }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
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
                text = "Confirm goal status",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                PromiseStatus.entries.forEach { option ->
                    val selected = verdict == option
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) option.pillTint() else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) option.dotColor() else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { verdict = option },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(option.dotColor()),
                            )
                            Text(
                                text = option.label,
                                fontSize = 12.sp,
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
                label = { Text("Confirming source URL *") },
                placeholder = { Text("https://city.gov/report-or-article") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            UrlValidationHint(urlCheck)

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title or outlet *") },
                placeholder = { Text("e.g., City Comptroller Audit or Reuters") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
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
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let {
                Text(text = it, fontSize = 12.sp, color = KeptColors.ErrorRed)
            }

            Button(
                enabled = !submitting,
                onClick = {
                    val chosenVerdict = verdict
                    val validated = validateSourceUrl(sourceUrl)
                    val cleanTitle = sourceTitle.trim()
                    val cleanNote = note.trim()
                    when {
                        chosenVerdict == null -> error = "Choose what this source shows: Kept, In Progress, Broken, or Pending."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanTitle.length < 3 -> error = "Enter a brief source title (3–140 chars)."
                        cleanNote.length < 10 -> error = "Summarize the evidence (10–500 chars)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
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
                    text = if (submitting) "Publishing…" else if (isSignedIn) "Publish confirmation" else "Sign in with Google & publish",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun UrlValidationHint(check: UrlValidation?) {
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

@Composable
fun StoryStatusPill(status: PromiseStatus) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = status.pillTint(),
        border = BorderStroke(1.dp, status.dotColor().copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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

fun ActorRoleType.icon(): ImageVector = when (this) {
    ActorRoleType.PROMISOR -> Icons.Outlined.AccountBalance
    ActorRoleType.DECISION_MAKER -> Icons.Outlined.Gavel
    ActorRoleType.IMPLEMENTER -> Icons.Outlined.Engineering
    ActorRoleType.FUNDER -> Icons.Outlined.Payments
    ActorRoleType.AFFECTED_PARTY -> Icons.Outlined.Groups
    ActorRoleType.OVERSIGHT -> Icons.Outlined.Visibility
}

fun ActorRoleType.badgeColor(): Color = when (this) {
    ActorRoleType.PROMISOR -> Color(0xFF34D399)
    ActorRoleType.DECISION_MAKER -> Color(0xFF60A5FA)
    ActorRoleType.IMPLEMENTER -> Color(0xFFFBBF24)
    ActorRoleType.FUNDER -> Color(0xFF38BDF8)
    ActorRoleType.AFFECTED_PARTY -> Color(0xFFFB923C)
    ActorRoleType.OVERSIGHT -> Color(0xFFCBD5E1)
}

fun ActorRoleType.badgeTint(): Color = badgeColor().copy(alpha = 0.16f)
