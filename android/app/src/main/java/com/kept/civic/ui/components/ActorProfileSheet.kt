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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.ui.theme.KeptColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActorProfileSheet(
    actorName: String,
    involvements: List<ActorInvolvement>,
    relationshipEdges: List<RelationshipEdge>,
    onDismiss: () -> Unit,
    onExploreActor: (nextActorName: String) -> Unit,
    onSelectStory: (promiseId: String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val distinctRoles = involvements.map { it.actor.roleType }.distinct()
    val primaryRole = distinctRoles.firstOrNull()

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
            // Header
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
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(primaryRole.badgeTint()),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = primaryRole.icon(),
                                contentDescription = null,
                                tint = primaryRole.badgeColor(),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Profile & Relationship Map",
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

            // Roles summary
            if (distinctRoles.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    distinctRoles.forEach { role ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = role.badgeTint(),
                        ) {
                            Text(
                                text = role.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = role.badgeColor(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = KeptColors.GlassLight,
                    ) {
                        Text(
                            text = "${involvements.size} Kept ${if (involvements.size == 1) "story" else "stories"} · ${relationshipEdges.size} links",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Interactive Political Relationship Map
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Political relationship map",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = KeptColors.InkPrimary,
                )
                PoliticalRelationshipMap(
                    centerName = actorName,
                    edges = relationshipEdges,
                    onExploreActor = onExploreActor,
                    onOpenPromise = onSelectStory,
                )
            }

            // Accountability note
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
                        text = "Involvement shows this person or organization’s documented role in each story—not automatic responsibility for the final outcome.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = KeptColors.InkSecondary,
                    )
                }
            }

            HorizontalDivider(color = KeptColors.Hairline)

            Text(
                text = "Involvement in Kept stories",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = KeptColors.InkPrimary,
            )

            if (involvements.isEmpty()) {
                Text(
                    text = "No linked stories found yet for $actorName.",
                    fontSize = 13.sp,
                    color = KeptColors.InkMuted,
                )
            } else {
                involvements.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = KeptColors.SurfaceElevated,
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectStory(item.promise.id) },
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
                                fontSize = 15.sp,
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
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(item.actor.sourceUrl)),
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
                                        text = "Cited role source · ${item.actor.sourceDomain}",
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
            }
        }
    }
}
