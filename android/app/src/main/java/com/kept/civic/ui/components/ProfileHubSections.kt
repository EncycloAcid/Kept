package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.HubEntry
import com.kept.civic.data.HubEntryKind
import com.kept.civic.data.ProfileHub
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import com.kept.civic.ui.theme.dotColor

/** How many promises a person made, by status: counts only, never a score. */
@Composable
fun PromiseRecordCard(counts: Map<PromiseStatus, Int>, onOpenStatus: (PromiseStatus?) -> Unit) {
    val total = counts.values.sum()
    KeptCard(onClick = { onOpenStatus(null) }, spacing = KeptSpace.m) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Their promises", style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
                MetaText(if (total == 1) "1 promise tracked on Kept" else "$total promises tracked on Kept")
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "See promises", tint = KeptColors.InkMuted)
        }
        if (total == 0) {
            MetaText("No promises logged yet.")
            return@KeptCard
        }
        StatusBar(counts)
        ProfileHub.STATUS_ORDER.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
                pair.forEach { s ->
                    val n = counts[s] ?: 0
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenStatus(s) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusDot(s, size = 8.dp)
                        Text(
                            s.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (n > 0) KeptColors.InkSecondary else KeptColors.InkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            n.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (n > 0) KeptColors.InkPrimary else KeptColors.InkMuted,
                        )
                    }
                }
            }
        }
        MetaText(ProfileHub.NO_SCORE, maxLines = 3)
    }
}

@Composable
private fun StatusBar(counts: Map<PromiseStatus, Int>) {
    val shown = ProfileHub.STATUS_ORDER.filter { (counts[it] ?: 0) > 0 }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(KeptColors.SurfaceElevated),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        shown.forEach { s ->
            Box(
                Modifier
                    .weight((counts[s] ?: 0).toFloat())
                    .fillMaxHeight()
                    .background(s.dotColor()),
            )
        }
    }
}

private fun HubEntry.dotColor(): Color = when {
    status != null && (kind == HubEntryKind.STATUS_CHECK || kind == HubEntryKind.PROMISE) -> status.dotColor()
    kind == HubEntryKind.RESPONSE -> KeptColors.Accent
    else -> KeptColors.InkSecondary
}

/** A tappable line naming the promise something is about. */
@Composable
fun PromiseLink(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    HubLink(KeptIcon.FLAG, title, onClick, modifier)

@Composable
private fun HubLink(icon: KeptIcon, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var tick by remember { mutableIntStateOf(0) }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                tick += 1
                onClick()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeptAnimatedIcon(icon, KeptColors.Accent, Modifier.size(14.dp), trigger = tick)
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = KeptColors.Accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/** One step on a person's timeline, on a rail like a story's timeline. */
@Composable
fun HubTimelineRow(
    entry: HubEntry,
    isLast: Boolean,
    showPromise: Boolean,
    onOpenSource: () -> Unit,
    onOpenPromise: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight(),
        ) {
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(entry.dotColor()),
            )
            if (!isLast) {
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(KeptColors.HairlineStrong),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else KeptSpace.l),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val meta = listOfNotNull(
                    entry.kindLabel,
                    entry.dateLabel.takeIf { entry.sortKey > 0 },
                    entry.status?.label?.takeIf { entry.kind == HubEntryKind.PROMISE }?.let { "Now $it" },
                ).joinToString(" · ")
                MetaText(meta, modifier = Modifier.weight(1f))
                if (onDelete != null) DeleteIconButton("Remove entry", onDelete)
            }
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = KeptColors.InkPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.detail.isNotBlank() && entry.detail != entry.title) {
                Text(
                    entry.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = KeptColors.InkSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val pid = entry.promiseId
            if (showPromise && pid != null && entry.promiseTitle != null && entry.kind != HubEntryKind.PROMISE) {
                PromiseLink(entry.promiseTitle, onClick = { onOpenPromise(pid) })
            }
            if (entry.sourceUrl.isNotBlank()) {
                SourceLink(domain = entry.sourceDomain, title = "", onClick = onOpenSource)
            }
        }
    }
}

/** A statement or response, quoted, with the promise it's about and its source. */
@Composable
fun WordsCard(
    entry: HubEntry,
    onOpenSource: () -> Unit,
    onOpenPromise: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onOpenSpeaker: (() -> Unit)? = null,
) {
    KeptCard(onClick = onOpenSource) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val meta = listOfNotNull(
                entry.kind.label,
                entry.dateLabel.takeIf { entry.sortKey > 0 },
                entry.speaker.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            MetaText(meta, modifier = Modifier.weight(1f))
            if (onDelete != null) DeleteIconButton("Remove entry", onDelete)
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
        ) {
            Box(
                Modifier
                    .padding(vertical = 3.dp)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (entry.kind == HubEntryKind.RESPONSE) KeptColors.Accent else KeptColors.HairlineStrong),
            )
            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary, modifier = Modifier.weight(1f))
        }
        if (entry.detail.isNotBlank()) {
            Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        val pid = entry.promiseId
        if (pid != null && entry.promiseTitle != null) PromiseLink(entry.promiseTitle, onClick = { onOpenPromise(pid) })
        if (onOpenSpeaker != null && entry.speaker.isNotBlank()) HubLink(KeptIcon.USER, entry.speaker, onOpenSpeaker)
        SourceLink(domain = entry.sourceDomain, title = entry.record?.sourceTitle.orEmpty(), onClick = onOpenSource)
    }
}

/** A person or organization they're connected to, in one line. */
@Composable
fun ConnectionPreviewRow(edge: RelationshipEdge, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = KeptSpace.l, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        Avatar(name = edge.targetName, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(edge.targetName, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            MetaText(
                listOf(
                    if (edge.targetKind == GraphNodeKind.ORGANIZATION) "Organization" else edge.targetKind.label.substringBefore(" /"),
                    edge.relationshipLabel,
                ).joinToString(" · "),
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(20.dp))
    }
}

/** A statement or response someone added to a profile and linked to this promise, as a timeline entry. */
fun PoliticianRecord.asLinkedWords(): HubEntry = HubEntry(
    id = "record:$id",
    kind = if (entryType == PoliticianRecordType.RESPONSE) HubEntryKind.RESPONSE else HubEntryKind.STATEMENT,
    sortKey = ProfileHub.dateKey(metaLabel) ?: (if (isSeedFallback) null else ProfileHub.dateKey(createdAt)) ?: 0,
    title = title,
    detail = summary,
    promiseId = null,
    promiseTitle = null,
    status = null,
    sourceUrl = sourceUrl,
    sourceDomain = sourceDomain,
    record = this,
    speaker = actorName,
)
