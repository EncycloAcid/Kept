package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.ui.theme.KeptColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class MapFilter(val label: String) {
    ALL("All"),
    ACTORS("People & Orgs"),
    PROMISES("Promises"),
}

@Composable
fun PoliticalRelationshipMap(
    centerName: String,
    edges: List<RelationshipEdge>,
    onExploreActor: (actorName: String) -> Unit,
    onOpenPromise: (promiseId: String) -> Unit,
) {
    val context = LocalContext.current
    var filter by remember(centerName) { mutableStateOf(MapFilter.ALL) }

    val filteredEdges = remember(edges, filter) {
        val base = when (filter) {
            MapFilter.ALL -> edges
            MapFilter.ACTORS -> edges.filter { it.targetKind != GraphNodeKind.PROMISE }
            MapFilter.PROMISES -> edges.filter { it.targetKind == GraphNodeKind.PROMISE }
        }
        base.take(8)
    }

    var selectedEdgeId by remember(centerName, filter) {
        mutableStateOf(filteredEdges.firstOrNull()?.id)
    }

    LaunchedEffect(filteredEdges) {
        if (filteredEdges.none { it.id == selectedEdgeId }) {
            selectedEdgeId = filteredEdges.firstOrNull()?.id
        }
    }

    val selectedEdge = filteredEdges.firstOrNull { it.id == selectedEdgeId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Filter chips + legend hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapFilter.entries.forEach { tab ->
                    val active = filter == tab
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) KeptColors.InkPrimary else KeptColors.InputFill,
                        border = BorderStroke(
                            1.dp,
                            if (active) Color.Transparent else KeptColors.Hairline,
                        ),
                        modifier = Modifier.clickable { filter = tab },
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) KeptColors.Canvas else KeptColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Text(
                text = "Tap any node",
                fontSize = 11.sp,
                color = KeptColors.InkMuted,
            )
        }

        // Visual Node-Link Canvas
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KeptColors.Canvas,
            border = BorderStroke(1.dp, KeptColors.Hairline),
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp),
        ) {
            if (filteredEdges.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No connections in this view yet.",
                        fontSize = 13.sp,
                        color = KeptColors.InkMuted,
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }
                    val centerX = widthPx / 2f
                    val centerY = heightPx / 2f
                    val radiusX = (widthPx * 0.34f).coerceAtLeast(80f)
                    val radiusY = (heightPx * 0.34f).coerceAtLeast(78f)

                    val nodeOffsets = remember(filteredEdges, widthPx, heightPx) {
                        val count = filteredEdges.size
                        filteredEdges.mapIndexed { idx, edge ->
                            val angle = (-PI / 2.0) + (2.0 * PI * idx / count.coerceAtLeast(1))
                            val x = centerX + (cos(angle) * radiusX).toFloat()
                            val y = centerY + (sin(angle) * radiusY).toFloat()
                            edge.id to Offset(x, y)
                        }.toMap()
                    }

                    // Draw orbital ring & connection lines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0x14FFFFFF),
                            radius = minOf(radiusX, radiusY),
                            center = Offset(centerX, centerY),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
                            ),
                        )
                        drawCircle(
                            color = KeptColors.Accent.copy(alpha = 0.08f),
                            radius = 52.dp.toPx(),
                            center = Offset(centerX, centerY),
                        )

                        filteredEdges.forEach { edge ->
                            val end = nodeOffsets[edge.id] ?: return@forEach
                            val isSelected = edge.id == selectedEdgeId
                            val lineColor = if (isSelected) {
                                edge.targetKind.nodeColor()
                            } else {
                                Color(0x38FFFFFF)
                            }
                            drawLine(
                                color = lineColor,
                                start = Offset(centerX, centerY),
                                end = end,
                                strokeWidth = if (isSelected) 2.6.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Outer interactive nodes
                    filteredEdges.forEach { edge ->
                        val pos = nodeOffsets[edge.id] ?: return@forEach
                        val isSelected = edge.id == selectedEdgeId
                        val nodeWidthDp = 104.dp
                        val nodeHeightDp = 42.dp
                        val halfW = with(density) { (nodeWidthDp / 2).toPx() }
                        val halfH = with(density) { (nodeHeightDp / 2).toPx() }

                        Surface(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (pos.x - halfW).roundToInt(),
                                        (pos.y - halfH).roundToInt(),
                                    )
                                }
                                .width(nodeWidthDp)
                                .height(nodeHeightDp)
                                .clickable { selectedEdgeId = edge.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                edge.targetKind.nodeColor().copy(alpha = 0.22f)
                            } else {
                                KeptColors.SurfaceElevated
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) edge.targetKind.nodeColor() else KeptColors.Hairline,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = edge.targetKind.nodeIcon(),
                                    contentDescription = null,
                                    tint = edge.targetKind.nodeColor(),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = edge.targetName,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = KeptColors.InkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Center Hub Node
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(min = 96.dp, max = 132.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = KeptColors.Accent,
                        border = BorderStroke(2.dp, Color(0x88FFFFFF)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Hub,
                                contentDescription = null,
                                tint = KeptColors.AccentInk,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = centerName,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KeptColors.AccentInk,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Documented Relationship Inspector Card for the selected node
        selectedEdge?.let { edge ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KeptColors.SurfaceElevated,
                border = BorderStroke(1.dp, edge.targetKind.nodeColor().copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = edge.targetKind.nodeColor().copy(alpha = 0.16f),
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
                                        .background(edge.targetKind.nodeColor()),
                                )
                                Text(
                                    text = "${edge.targetKind.label} · ${edge.relationshipLabel}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = edge.targetKind.nodeColor(),
                                )
                            }
                        }
                    }

                    Text(
                        text = edge.targetName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KeptColors.InkPrimary,
                    )

                    Text(
                        text = edge.documentedSummary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = KeptColors.InkSecondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = KeptColors.Canvas,
                            modifier = Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(edge.sourceUrl)),
                                    )
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = edge.sourceDomain,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KeptColors.Accent,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open cited source",
                                    tint = KeptColors.Accent,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (edge.targetKind != GraphNodeKind.PROMISE) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KeptColors.InkPrimary,
                                modifier = Modifier.clickable { onExploreActor(edge.targetName) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Explore map",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeptColors.Canvas,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = KeptColors.Canvas,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        } else if (edge.linkedPromiseId != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KeptColors.InkPrimary,
                                modifier = Modifier.clickable { onOpenPromise(edge.linkedPromiseId) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Open story",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeptColors.Canvas,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = KeptColors.Canvas,
                                        modifier = Modifier.size(13.dp),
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

private fun GraphNodeKind.nodeColor(): Color = when (this) {
    GraphNodeKind.POLITICIAN -> Color(0xFF34D399)
    GraphNodeKind.COUNCIL -> Color(0xFF60A5FA)
    GraphNodeKind.DEPARTMENT -> Color(0xFFFBBF24)
    GraphNodeKind.ORGANIZATION -> Color(0xFF38BDF8)
    GraphNodeKind.PROMISE -> Color(0xFFF8FAFC)
}

private fun GraphNodeKind.nodeIcon(): ImageVector = when (this) {
    GraphNodeKind.POLITICIAN -> Icons.Outlined.AccountBalance
    GraphNodeKind.COUNCIL -> Icons.Outlined.Gavel
    GraphNodeKind.DEPARTMENT -> Icons.Outlined.Engineering
    GraphNodeKind.ORGANIZATION -> Icons.Outlined.Payments
    GraphNodeKind.PROMISE -> Icons.Outlined.Description
}
