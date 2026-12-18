package com.kept.civic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

private enum class MapFilter(val label: String) {
    ALL("All"),
    ACTORS("People & orgs"),
    PROMISES("Promises"),
}

/** Most nodes drawn around the hub; the rest are listed under the web so nothing overlaps. */
private const val MAX_NODES = 6

private val NodeHeight = 58.dp
private val HubHeight = 64.dp
private val EdgePad = 10.dp
private val ColumnGap = 24.dp
private val RowGap = 20.dp
private val HubGap = 26.dp

/** Where each node sits, worked out in dp so the web never overlaps or runs off the edge. */
private data class WebLayout(
    val width: Dp,
    val height: Dp,
    val nodeWidth: Dp,
    val hub: DpOffset,
    val nodes: List<DpOffset>,
)

/**
 * Nodes go in rows above and below the hub, never beside it, so names have room on a phone.
 * A side with more nodes than fit in one row puts the extra node centered in a second row,
 * where its line runs through the gap between the first row's nodes.
 */
private fun layoutWeb(width: Dp, count: Int): WebLayout {
    val perRow = if (width >= 420.dp) 3 else 2
    val nodeWidth = ((width - EdgePad * 2 - ColumnGap * (perRow - 1)) / perRow).coerceAtMost(150.dp)
    val top = (count + 1) / 2
    val bottom = count - top

    fun rowsFor(n: Int): List<Int> = when {
        n == 0 -> emptyList()
        n <= perRow -> listOf(n)
        else -> listOf(n - 1, 1) // near row, then one centered node beyond it
    }
    val topRows = rowsFor(top)
    val bottomRows = rowsFor(bottom)
    val rowStep = NodeHeight + RowGap

    val topBlock = if (topRows.isEmpty()) 0.dp else HubGap + NodeHeight + rowStep * (topRows.size - 1)
    val bottomBlock = if (bottomRows.isEmpty()) 0.dp else HubGap + NodeHeight + rowStep * (bottomRows.size - 1)
    val height = EdgePad * 2 + topBlock + HubHeight + bottomBlock + 16.dp
    val hubY = EdgePad + 8.dp + topBlock + HubHeight / 2
    val centerX = width / 2

    fun rowXs(n: Int): List<Dp> {
        if (n == 1) return listOf(centerX)
        val first = EdgePad + nodeWidth / 2
        val last = width - EdgePad - nodeWidth / 2
        val step = (last - first) / (n - 1)
        return List(n) { first + step * it }
    }

    val nodes = mutableListOf<DpOffset>()
    val nearOffset = HubHeight / 2 + HubGap + NodeHeight / 2
    topRows.forEachIndexed { row, n ->
        val y = hubY - nearOffset - rowStep * row
        rowXs(n).forEach { x -> nodes += DpOffset(x, y) }
    }
    bottomRows.forEachIndexed { row, n ->
        val y = hubY + nearOffset + rowStep * row
        rowXs(n).forEach { x -> nodes += DpOffset(x, y) }
    }
    return WebLayout(width, height, nodeWidth, DpOffset(centerX, hubY), nodes)
}

@OptIn(ExperimentalLayoutApi::class)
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
        when (filter) {
            MapFilter.ALL -> edges
            MapFilter.ACTORS -> edges.filter { it.targetKind != GraphNodeKind.PROMISE }
            MapFilter.PROMISES -> edges.filter { it.targetKind == GraphNodeKind.PROMISE }
        }
    }
    val drawn = filteredEdges.take(MAX_NODES)
    val extra = filteredEdges.drop(MAX_NODES)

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
        ChoiceChips(
            options = MapFilter.entries,
            selected = filter,
            label = { it.label },
            onSelect = { filter = it },
        )

        if (drawn.isEmpty()) {
            KeptCard {
                EmptyNote("No connections in this view yet.")
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val layout = remember(maxWidth, drawn.size) { layoutWeb(maxWidth, drawn.size) }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KeptColors.Surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(layout.height),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        // Lines first; the opaque nodes drawn after cover their ends.
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val hub = Offset(layout.hub.x.toPx(), layout.hub.y.toPx())
                            drawCircle(
                                color = KeptColors.Accent.copy(alpha = 0.06f),
                                radius = 52.dp.toPx(),
                                center = hub,
                            )
                            // Unselected first, so the selected line is never painted over.
                            drawn.indices
                                .sortedBy { drawn[it].id == selectedEdgeId }
                                .forEach { i ->
                                    val edge = drawn[i]
                                    val pos = layout.nodes[i]
                                    val selected = edge.id == selectedEdgeId
                                    drawLine(
                                        color = if (selected) edge.targetKind.nodeColor() else KeptColors.HairlineStrong,
                                        start = hub,
                                        end = Offset(pos.x.toPx(), pos.y.toPx()),
                                        strokeWidth = if (selected) 2.4.dp.toPx() else 1.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }
                        }

                        drawn.forEachIndexed { i, edge ->
                            val pos = layout.nodes[i]
                            WebNode(
                                edge = edge,
                                selected = edge.id == selectedEdgeId,
                                width = layout.nodeWidth,
                                modifier = Modifier.offset(
                                    x = pos.x - layout.nodeWidth / 2,
                                    y = pos.y - NodeHeight / 2,
                                ),
                                onClick = { selectedEdgeId = edge.id },
                            )
                        }

                        HubNode(
                            name = centerName,
                            modifier = Modifier
                                .offset(y = layout.hub.y - HubHeight / 2)
                                .align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }

        if (extra.isNotEmpty()) {
            MetaText("More connections")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                extra.forEach { edge ->
                    val selected = edge.id == selectedEdgeId
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) KeptColors.InkPrimary else KeptColors.SurfaceElevated)
                            .clickable { selectedEdgeId = edge.id }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(edge.nodeIcon(), contentDescription = null, tint = edge.targetKind.nodeColor(), modifier = Modifier.size(14.dp))
                        Text(
                            edge.targetName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp),
                        )
                    }
                }
            }
        }

        selectedEdge?.let { edge ->
            ConnectionCard(
                edge = edge,
                onOpenSource = { context.openUrl(edge.sourceUrl) },
                onExploreActor = onExploreActor,
                onOpenPromise = onOpenPromise,
            )
        }
    }
}

@Composable
private fun WebNode(
    edge: RelationshipEdge,
    selected: Boolean,
    width: Dp,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val tint = edge.targetKind.nodeColor()
    Surface(
        modifier = modifier
            .width(width)
            .height(NodeHeight)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        // Opaque, so lines behind never show through the name.
        color = if (selected) lerp(KeptColors.SurfaceElevated, tint, 0.16f) else KeptColors.SurfaceElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) tint else KeptColors.Hairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = edge.nodeIcon(),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = edge.targetName,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = KeptColors.InkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HubNode(name: String, modifier: Modifier) {
    Surface(
        modifier = modifier
            .height(HubHeight)
            .widthIn(min = 104.dp, max = 150.dp),
        shape = RoundedCornerShape(18.dp),
        color = KeptColors.Accent,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = Icons.Outlined.Hub,
                contentDescription = null,
                tint = KeptColors.AccentInk,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = name,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KeptColors.AccentInk,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConnectionCard(
    edge: RelationshipEdge,
    onOpenSource: () -> Unit,
    onExploreActor: (String) -> Unit,
    onOpenPromise: (String) -> Unit,
) {
    val tint = edge.targetKind.nodeColor()
    KeptCard(spacing = KeptSpace.m) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
            Text(
                text = edge.cardLabel(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = KeptColors.InkPrimary,
            )
        }
        Text(edge.targetName, style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
        Text(edge.documentedSummary, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSource)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        edge.sourceDomain,
                        style = MaterialTheme.typography.labelMedium,
                        color = KeptColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open cited source",
                        tint = KeptColors.InkMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.width(KeptSpace.s))
            when {
                edge.targetKind != GraphNodeKind.PROMISE ->
                    TextAction("See their connections", onClick = { onExploreActor(edge.targetName) }, icon = Icons.AutoMirrored.Rounded.ArrowForward)
                edge.linkedPromiseId != null ->
                    TextAction("Open story", onClick = { onOpenPromise(edge.linkedPromiseId) }, icon = Icons.AutoMirrored.Rounded.ArrowForward)
            }
        }
    }
}

/** "Organization · Oversight", or for a promise, this person's role in it. */
private fun RelationshipEdge.cardLabel(): String = when (targetKind) {
    GraphNodeKind.PROMISE -> "Promise · Their role: $relationshipLabel"
    GraphNodeKind.POLITICIAN -> "Official · $relationshipLabel"
    GraphNodeKind.COUNCIL -> "Decision-maker · $relationshipLabel"
    GraphNodeKind.DEPARTMENT -> "Department · $relationshipLabel"
    GraphNodeKind.ORGANIZATION -> "Organization · $relationshipLabel"
}

private fun GraphNodeKind.nodeColor(): Color = when (this) {
    GraphNodeKind.POLITICIAN -> Color(0xFF34D399)
    GraphNodeKind.COUNCIL -> Color(0xFF60A5FA)
    GraphNodeKind.DEPARTMENT -> Color(0xFFFBBF24)
    GraphNodeKind.ORGANIZATION -> Color(0xFF38BDF8)
    GraphNodeKind.PROMISE -> Color(0xFFE2E8F0)
}

/** Icon by the role they actually play (a funder gets money, oversight gets an eye), else by kind. */
private fun RelationshipEdge.nodeIcon(): ImageVector = when {
    targetKind == GraphNodeKind.PROMISE -> Icons.Outlined.Description
    actorRole != null -> actorRole.icon()
    targetKind == GraphNodeKind.POLITICIAN -> Icons.Outlined.AccountBalance
    else -> Icons.Outlined.Groups
}
