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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.WorkHistory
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import kotlinx.coroutines.launch

private enum class ProfileTab(val label: String) {
    OVERVIEW("Bio & Offices"),
    MAP("Relationship Map"),
    PROMISES("Promises & Stories"),
    RECORD("Votes & Statements"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActorProfileSheet(
    actorName: String,
    bio: PoliticianBio?,
    involvements: List<ActorInvolvement>,
    relationshipEdges: List<RelationshipEdge>,
    politicianRecords: List<PoliticianRecord>,
    storyStatements: List<StoryRecord>,
    currentUserId: String?,
    onDismiss: () -> Unit,
    onExploreActor: (nextActorName: String) -> Unit,
    onSelectStory: (promiseId: String) -> Unit,
    onAddPoliticianRecord: suspend (
        entryType: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
    onDeletePoliticianRecord: (String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember(actorName) { mutableStateOf(ProfileTab.OVERVIEW) }
    var showAddForm by remember(actorName) { mutableStateOf(false) }
    var formDefaultType by remember(actorName) { mutableStateOf(PoliticianRecordType.VOTE_RECORD) }

    val distinctRoles = involvements.map { it.actor.roleType }.distinct()
    val primaryRole = distinctRoles.firstOrNull()

    val promisesMade = remember(involvements) {
        involvements.filter { it.actor.roleType == ActorRoleType.PROMISOR }
    }
    val otherStories = remember(involvements) {
        involvements.filter { it.actor.roleType != ActorRoleType.PROMISOR }
    }
    val voteRecords = remember(politicianRecords) {
        politicianRecords.filter { it.entryType == PoliticianRecordType.VOTE_RECORD }
    }
    val publicStatements = remember(politicianRecords) {
        politicianRecords.filter { it.entryType == PoliticianRecordType.PUBLIC_STATEMENT }
    }
    val communityOffices = remember(politicianRecords) {
        politicianRecords.filter { it.entryType == PoliticianRecordType.OFFICE_HISTORY }
    }
    val communityPositions = remember(politicianRecords) {
        politicianRecords.filter { it.entryType == PoliticianRecordType.POSITION }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Profile Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (primaryRole != null) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(primaryRole.badgeTint()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = primaryRole.icon(),
                                contentDescription = null,
                                tint = primaryRole.badgeColor(),
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = bio?.currentOffice ?: "Public Official / Organization",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.Accent,
                        )
                        Text(
                            text = actorName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = KeptColors.InkPrimary,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close profile",
                        tint = KeptColors.InkSecondary,
                    )
                }
            }

            // Party, Jurisdiction & Story Count Pills (No Scores)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                bio?.let { b ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x2460A5FA),
                    ) {
                        Text(
                            text = b.party,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF93C5FD),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = KeptColors.GlassLight,
                    ) {
                        Text(
                            text = b.jurisdiction,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KeptColors.AccentSoft,
                ) {
                    Text(
                        text = "${promisesMade.size} promises · ${involvements.size} stories",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.Accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Factual Neutrality Banner (Explicitly no overall politician score)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x14FFFFFF),
                border = BorderStroke(1.dp, KeptColors.Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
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
                        text = "Factual & sourced only: Kept documents offices, votes, statements, and promises without assigning politicians an overall score.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = KeptColors.InkSecondary,
                    )
                }
            }

            // Profile Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfileTab.entries.forEach { tab ->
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
            // TAB 1: BIOGRAPHY, POSITIONS & CURRENT / PREVIOUS OFFICES
            // =====================================================================
            if (activeTab == ProfileTab.OVERVIEW) {
                if (bio != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KeptColors.SurfaceElevated,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Biography",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkPrimary,
                            )
                            Text(
                                text = bio.biography,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = KeptColors.InkSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = KeptColors.Canvas,
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(bio.sourceUrl)),
                                        )
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = "Source · ${bio.sourceDomain}",
                                        fontSize = 11.sp,
                                        color = KeptColors.Accent,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open biography source",
                                        tint = KeptColors.Accent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Political Positions
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Documented political positions",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        bio.positions.forEach { pos ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = KeptColors.SurfaceElevated,
                                border = BorderStroke(1.dp, KeptColors.Hairline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(KeptColors.Accent),
                                    )
                                    Text(
                                        text = pos,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = KeptColors.InkPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Current & Previous Offices
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Current & previous offices",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkPrimary,
                            )
                            ProfileAddPill(
                                label = if (showAddForm) "Close" else "Add",
                                isClose = showAddForm,
                                onClick = {
                                    formDefaultType = PoliticianRecordType.OFFICE_HISTORY
                                    showAddForm = !showAddForm
                                },
                            )
                        }

                        bio.offices.forEach { office ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = KeptColors.SurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (office.isCurrent) KeptColors.Accent.copy(alpha = 0.45f) else KeptColors.Hairline,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WorkHistory,
                                        contentDescription = null,
                                        tint = if (office.isCurrent) KeptColors.Accent else KeptColors.InkMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = office.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KeptColors.InkPrimary,
                                        )
                                        Text(
                                            text = office.period,
                                            fontSize = 12.sp,
                                            color = if (office.isCurrent) KeptColors.Accent else KeptColors.InkMuted,
                                        )
                                    }
                                    if (office.isCurrent) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = KeptColors.AccentSoft,
                                        ) {
                                            Text(
                                                text = "Current",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = KeptColors.Accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KeptColors.SurfaceElevated,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Community-documented profile",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KeptColors.InkPrimary,
                            )
                            Text(
                                text = "$actorName appears in ${involvements.size} Kept ${if (involvements.size == 1) "story" else "stories"}. Add sourced offices held, policy positions, voting records, or public statements below.",
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = KeptColors.InkSecondary,
                            )
                            ProfileAddPill(
                                label = if (showAddForm) "Close form" else "Add sourced profile info",
                                isClose = showAddForm,
                                onClick = {
                                    formDefaultType = PoliticianRecordType.OFFICE_HISTORY
                                    showAddForm = !showAddForm
                                },
                            )
                        }
                    }
                }

                // Community-added offices & positions
                (communityOffices + communityPositions).forEach { rec ->
                    PoliticianRecordCard(
                        record = rec,
                        canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                        onOpen = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)))
                            }
                        },
                        onDelete = { onDeletePoliticianRecord(rec.id) },
                    )
                }

                AnimatedVisibility(visible = showAddForm) {
                    AddPoliticianRecordForm(
                        actorName = actorName,
                        initialType = formDefaultType,
                        isSignedIn = currentUserId != null,
                        onSubmit = { type, title, meta, summary, url, srcTitle, domain ->
                            val ok = onAddPoliticianRecord(type, title, meta, summary, url, srcTitle, domain)
                            if (ok) showAddForm = false
                            ok
                        },
                    )
                }
            }

            // =====================================================================
            // TAB 2: INTERACTIVE POLITICAL RELATIONSHIP MAP
            // =====================================================================
            if (activeTab == ProfileTab.MAP) {
                PoliticalRelationshipMap(
                    centerName = actorName,
                    edges = relationshipEdges,
                    onExploreActor = onExploreActor,
                    onOpenPromise = onSelectStory,
                )
            }

            // =====================================================================
            // TAB 3: PROMISES MADE & STORIES INVOLVED IN
            // =====================================================================
            if (activeTab == ProfileTab.PROMISES) {
                Text(
                    text = "Promises made (${promisesMade.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )
                if (promisesMade.isEmpty()) {
                    Text(
                        text = "No direct promises logged as Promisor yet.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    promisesMade.forEach { item ->
                        InvolvementStoryCard(
                            item = item,
                            onSelectStory = { onSelectStory(item.promise.id) },
                            onOpenSource = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.actor.sourceUrl)),
                                    )
                                }
                            },
                        )
                    }
                }

                if (otherStories.isNotEmpty()) {
                    HorizontalDivider(color = KeptColors.Hairline)
                    Text(
                        text = "Other stories involved in (${otherStories.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeptColors.InkPrimary,
                    )
                    otherStories.forEach { item ->
                        InvolvementStoryCard(
                            item = item,
                            onSelectStory = { onSelectStory(item.promise.id) },
                            onOpenSource = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.actor.sourceUrl)),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            // =====================================================================
            // TAB 4: VOTING & LEGISLATIVE RECORD + PUBLIC STATEMENTS
            // =====================================================================
            if (activeTab == ProfileTab.RECORD) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Voting & legislative record",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                        )
                        Text(
                            text = "Documented votes, signed bills, and official rules",
                            fontSize = 12.sp,
                            color = KeptColors.InkMuted,
                        )
                    }
                    ProfileAddPill(
                        label = if (showAddForm) "Close" else "Add",
                        isClose = showAddForm,
                        onClick = {
                            formDefaultType = PoliticianRecordType.VOTE_RECORD
                            showAddForm = !showAddForm
                        },
                    )
                }

                AnimatedVisibility(visible = showAddForm) {
                    AddPoliticianRecordForm(
                        actorName = actorName,
                        initialType = formDefaultType,
                        isSignedIn = currentUserId != null,
                        onSubmit = { type, title, meta, summary, url, srcTitle, domain ->
                            val ok = onAddPoliticianRecord(type, title, meta, summary, url, srcTitle, domain)
                            if (ok) showAddForm = false
                            ok
                        },
                    )
                }

                if (voteRecords.isEmpty()) {
                    Text(
                        text = "No voting or legislative actions logged yet—tap Add to cite an official roll call or signed bill.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    voteRecords.forEach { rec ->
                        PoliticianRecordCard(
                            record = rec,
                            canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                            onOpen = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)))
                                }
                            },
                            onDelete = { onDeletePoliticianRecord(rec.id) },
                        )
                    }
                }

                HorizontalDivider(color = KeptColors.Hairline)

                Text(
                    text = "Public statements & sources",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )

                if (publicStatements.isEmpty() && storyStatements.isEmpty()) {
                    Text(
                        text = "No public statements linked yet.",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                    )
                } else {
                    publicStatements.forEach { rec ->
                        PoliticianRecordCard(
                            record = rec,
                            canDelete = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId,
                            onOpen = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rec.sourceUrl)))
                                }
                            },
                            onDelete = { onDeletePoliticianRecord(rec.id) },
                        )
                    }
                    storyStatements.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = KeptColors.SurfaceElevated,
                            border = BorderStroke(1.dp, KeptColors.Hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(st.sourceUrl)),
                                        )
                                    }
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${st.recordType.label} · ${st.subtitle}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KeptColors.Accent,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open source",
                                        tint = KeptColors.Accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = st.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KeptColors.InkPrimary,
                                )
                                Text(
                                    text = st.summary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = KeptColors.InkSecondary,
                                )
                                Text(
                                    text = "Source · ${st.sourceDomain}",
                                    fontSize = 11.sp,
                                    color = KeptColors.InkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileAddPill(label: String, isClose: Boolean, onClick: () -> Unit) {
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

@Composable
private fun InvolvementStoryCard(
    item: ActorInvolvement,
    onSelectStory: () -> Unit,
    onOpenSource: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KeptColors.SurfaceElevated,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectStory),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = item.actor.roleType.badgeTint(),
                    ) {
                        Text(
                            text = item.actor.roleType.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = item.actor.roleType.badgeColor(),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    StoryStatusPill(status = item.effectiveStatus)
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open story",
                    tint = KeptColors.InkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = item.promise.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                color = KeptColors.InkPrimary,
            )

            Text(
                text = "${item.promise.location}  ·  ${item.actor.roleSummary}",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = KeptColors.InkSecondary,
            )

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
                        text = "Source · ${item.actor.sourceDomain}",
                        fontSize = 11.sp,
                        color = KeptColors.Accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open source",
                        tint = KeptColors.Accent,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PoliticianRecordCard(
    record: PoliticianRecord,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val (icon, tint) = when (record.entryType) {
        PoliticianRecordType.VOTE_RECORD -> Icons.Outlined.Gavel to Color(0xFF60A5FA)
        PoliticianRecordType.PUBLIC_STATEMENT -> Icons.Outlined.RecordVoiceOver to Color(0xFF34D399)
        PoliticianRecordType.OFFICE_HISTORY -> Icons.Outlined.WorkHistory to Color(0xFFFBBF24)
        PoliticianRecordType.POSITION -> Icons.Outlined.Info to Color(0xFF38BDF8)
    }

    Surface(
        shape = RoundedCornerShape(15.dp),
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
                    color = tint.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = record.metaLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tint,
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
private fun AddPoliticianRecordForm(
    actorName: String,
    initialType: PoliticianRecordType,
    isSignedIn: Boolean,
    onSubmit: suspend (
        entryType: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var entryType by remember(initialType) { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var metaLabel by remember { mutableStateOf("") }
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
                text = "Add factual record for $actorName",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PoliticianRecordType.entries.forEach { t ->
                    val selected = entryType == t
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) KeptColors.InkPrimary else KeptColors.Canvas,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { entryType = t },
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

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text("Title / Bill / Office *") },
                placeholder = { Text("e.g., Transit Modernization Bill or City Councilor") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = metaLabel,
                onValueChange = { if (it.length <= 100) metaLabel = it },
                label = { Text("Action / Term / Date *") },
                placeholder = { Text("e.g., Voted Yes · Roll Call #42 or 2018–2022") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = summary,
                onValueChange = { if (it.length <= 400) summary = it },
                label = { Text("Factual summary *") },
                placeholder = { Text("Neutral, source-backed description") },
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
                placeholder = { Text("https://legislature.gov/rollcall-or-bio") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            when (urlCheck) {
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
                            text = "Verified domain: ${urlCheck.domain}",
                            fontSize = 12.sp,
                            color = KeptColors.ValidGreen,
                        )
                    }
                }
                is UrlValidation.Invalid -> {
                    Text(text = urlCheck.error, fontSize = 12.sp, color = KeptColors.ErrorRed)
                }
                null -> Unit
            }

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title *") },
                placeholder = { Text("e.g., Official Legislative Journal") },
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
                    val cleanMeta = metaLabel.trim()
                    val cleanSummary = summary.trim()
                    val cleanSrcTitle = sourceTitle.trim()
                    val validated = validateSourceUrl(sourceUrl)
                    when {
                        cleanTitle.length < 5 -> error = "Enter a title (5–140 chars)."
                        cleanMeta.length < 2 -> error = "Enter an action, term, or date (2–100 chars)."
                        cleanSummary.length < 10 -> error = "Add a factual summary (10–400 chars)."
                        validated !is UrlValidation.Valid -> error = (validated as UrlValidation.Invalid).error
                        cleanSrcTitle.length < 3 -> error = "Enter a source title (3–140 chars)."
                        else -> {
                            error = null
                            submitting = true
                            scope.launch {
                                val ok = onSubmit(
                                    entryType,
                                    cleanTitle,
                                    cleanMeta,
                                    cleanSummary,
                                    validated.url,
                                    cleanSrcTitle,
                                    validated.domain,
                                )
                                submitting = false
                                if (ok) {
                                    title = ""
                                    metaLabel = ""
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
                    text = if (submitting) "Saving…" else if (isSignedIn) "Save sourced record" else "Sign in with Google & save",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}
