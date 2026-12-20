package com.kept.civic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PromiseStatus
import com.kept.civic.ui.theme.KeptColors

/**
 * One full-screen post in the feed: the photo, the status, the promise, who made it, and three
 * actions. Everything else lives in the story page.
 */
@Composable
fun PromiseReelSlide(
    promise: CivicPromise,
    effectiveStatus: PromiseStatus,
    saveCount: Int,
    isSaved: Boolean,
    isSaving: Boolean,
    contentPadding: PaddingValues,
    onOpenStory: () -> Unit,
    onOpenOfficial: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
    highlightLabel: String? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeptColors.Canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenStory,
            ),
    ) {
        PromiseImage(promise = promise, modifier = Modifier.fillMaxSize())

        // Light at the top for the app bar, deep at the bottom for the text.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0x990B0C0F),
                        0.18f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.72f to Color(0xB30B0C0F),
                        1.00f to Color(0xF50B0C0F),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(contentPadding)
                .padding(start = 20.dp, end = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (highlightLabel != null) {
                    Text(
                        text = highlightLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KeptColors.Accent,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                StatusBadge(status = effectiveStatus, onImage = true)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = promise.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = KeptColors.InkPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${promise.officialName} · ${promise.location}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = KeptColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenOfficial)
                        .padding(vertical = 2.dp),
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(KeptColors.InkPrimary)
                        .clickable(onClick = onOpenStory)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Read the story",
                        style = MaterialTheme.typography.labelLarge,
                        color = KeptColors.Canvas,
                    )
                    LucideArrowRightIcon(
                        tint = KeptColors.Canvas,
                        playOnAppear = true,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = 12.dp),
            ) {
                var saveTick by remember { mutableStateOf(0) }
                var shareTick by remember { mutableStateOf(0) }
                val saveBg by animateColorAsState(
                    targetValue = if (isSaved) KeptColors.InkPrimary else KeptColors.GlassDark,
                    label = "saveBg",
                )
                val saveTint = if (isSaved) KeptColors.Canvas else KeptColors.InkPrimary
                RailCustomAction(
                    label = if (saveCount > 0) compactCount(saveCount) else "Save",
                    container = saveBg,
                    enabled = !isSaving,
                    onClick = {
                        saveTick += 1
                        onSave()
                    },
                ) {
                    LucideBookmarkIcon(
                        tint = saveTint,
                        filled = isSaved,
                        trigger = saveTick,
                        modifier = Modifier.size(22.dp),
                    )
                }
                RailCustomAction(
                    label = "Share",
                    onClick = {
                        shareTick += 1
                        onShare()
                    },
                ) {
                    LucideShareIcon(
                        tint = KeptColors.InkPrimary,
                        trigger = shareTick,
                        modifier = Modifier.size(22.dp),
                    )
                }
                RailAction(
                    icon = KeptIcon.ELLIPSIS,
                    label = "More",
                    contentDescription = "More actions",
                    onClick = onMore,
                )
            }
        }
    }
}

/** A rail button whose icon plays when tapped. */
@Composable
private fun RailAction(
    icon: KeptIcon,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    container: Color = KeptColors.GlassDark,
    tint: Color = KeptColors.InkPrimary,
    enabled: Boolean = true,
) {
    var tick by remember { mutableStateOf(0) }
    RailCustomAction(
        label = label,
        onClick = {
            tick += 1
            onClick()
        },
        container = container,
        enabled = enabled,
    ) {
        KeptAnimatedIcon(
            icon,
            tint,
            Modifier
                .size(22.dp)
                .semantics { this.contentDescription = contentDescription },
            trigger = tick,
        )
    }
}

@Composable
private fun RailCustomAction(
    label: String,
    onClick: () -> Unit,
    container: Color = KeptColors.GlassDark,
    enabled: Boolean = true,
    iconContent: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CircleCustomButton(
            onClick = { if (enabled) onClick() },
            size = 48.dp,
            container = container,
        ) {
            iconContent()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KeptColors.InkPrimary,
        )
    }
}

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 10_000 -> "${n / 1000}K"
    n >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", n / 1000.0)
    else -> n.toString()
}
