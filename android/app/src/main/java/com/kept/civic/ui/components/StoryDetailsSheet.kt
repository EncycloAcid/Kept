package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Visibility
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
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.TimelineStage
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
fun StoryDetailsSheet(
    promise: CivicPromise,
    effectiveStatus: PromiseStatus,
    actors: List<StoryActor>,
    events: List<StoryEvent>,
    verifications: List<SourceVerification>,
    initialShowVerifyForm: Boolean,
    currentUserId: String?,
    onDismiss: () -> Unit,
    onOpenActorProfile: (actorName: String) -> Unit,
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
    onDeleteVerification: (String) -> Unit,
    onDeleteActor: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showActorForm by remember(promise.id) { mutableStateOf(false) }
    var showEventForm by remember(promise.id) { mutableStateOf(false) }
    var showVerifyForm by remember(promise.id, initialShowVerifyForm) {
        mutableStateOf(initialShowVerifyForm)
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Top Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Behind the Promise",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.Accent,
                    )
                    Text(
                        text = "Story Details",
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

            // Story Hero Banner Card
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
                            .height(132.dp),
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
                        Text(
                            text = promise.officialName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.InkSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .clickable { onOpenActorProfile(promise.officialName) },
                        )
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = promise.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 23.sp,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = promise.details,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = KeptColors.InkSecondary,
                        )
                        Text(
                            text = "${actors.size} involved  ·  ${events.size} timeline steps  ·  ${verifications.size + 1} sources  ·  Target ${promise.targetDate}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkMuted,
                        )
                    }
                }
            }

            // =====================================================================
            // SECTION 1: EVERYONE INVOLVED (People & Organizations)
            // =====================================================================
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Everyone involved",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Tap any person or organization to view their Kept profile",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showActorForm) KeptColors.InputFill else KeptColors.GlassLight,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.clickable { showActorForm = !showActorForm },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (showActorForm) Icons.Outlined.Close else Icons.Outlined.Add,
                                contentDescription = null,
                                tint = KeptColors.InkPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (showActorForm) "Close" else "Add",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.InkPrimary,
                            )
                        }
                    }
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
            }

            HorizontalDivider(color = KeptColors.Hairline)

            // =====================================================================
            // SECTION 2: STORY TIMELINE
            // =====================================================================
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Story timeline",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "How this promise unfolded step by step",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showEventForm) KeptColors.InputFill else KeptColors.GlassLight,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.clickable { showEventForm = !showEventForm },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (showEventForm) Icons.Outlined.Close else Icons.Outlined.Add,
                                contentDescription = null,
                                tint = KeptColors.InkPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (showEventForm) "Close" else "Add step",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.InkPrimary,
                            )
                        }
                    }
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
                        text = "No timeline milestones logged yet. Add the first step with a source.",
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

            HorizontalDivider(color = KeptColors.Hairline)

            // =====================================================================
            // SECTION 3: SOURCES & EVIDENCE (+ Confirm Goal Status)
            // =====================================================================
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Sources & evidence",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Every status claim must cite a public source",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                }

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

                // Community status confirmations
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

                // Original promise evidence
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
                    contentDescription = "Open profile",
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
        // Vertical track + dot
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

        // Milestone content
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
    var verdict by remember { mutableStateOf(PromiseStatus.KEPT) }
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
                    val validated = validateSourceUrl(sourceUrl)
                    val cleanTitle = sourceTitle.trim()
                    val cleanNote = note.trim()
                    when {
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanTitle.length < 3 -> error = "Enter a brief source title (3–140 chars)."
                        cleanNote.length < 10 -> error = "Summarize the evidence (10–500 chars)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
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
