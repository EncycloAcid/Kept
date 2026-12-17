package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.SourceVerification
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.dotColor
import com.kept.civic.ui.theme.pillTextColor
import com.kept.civic.ui.theme.pillTint

@Composable
fun PromiseReelSlide(
    promise: CivicPromise,
    verifications: List<SourceVerification>,
    actorCount: Int,
    displayEndorseCount: Int,
    index: Int,
    total: Int,
    isEndorsed: Boolean,
    isOwner: Boolean,
    isEndorsing: Boolean,
    topInsetPadding: PaddingValues,
    bottomInsetPadding: PaddingValues,
    onEndorse: () -> Unit,
    onOpenStoryDetails: (startInVerifyMode: Boolean) -> Unit,
    onOpenOfficialProfile: () -> Unit,
    onShare: () -> Unit,
    onShuffle: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var expanded by remember(promise.id) { mutableStateOf(false) }
    var confirmDelete by remember(promise.id) { mutableStateOf(false) }

    val latestVer = verifications.firstOrNull()
    val effectiveStatus = latestVer?.verdict ?: promise.status
    val activeSourceUrl = latestVer?.sourceUrl ?: promise.sourceUrl
    val activeSourceDomain = latestVer?.sourceDomain ?: promise.sourceDomain
    val activeSourceTitle = latestVer?.sourceTitle ?: promise.sourceTitle
    val totalSources = verifications.size + 1

    val bookmarkBg by animateColorAsState(
        targetValue = if (isEndorsed) KeptColors.Accent else Color(0x8A12141A),
        label = "bookmarkBg",
    )
    val bookmarkTint by animateColorAsState(
        targetValue = if (isEndorsed) KeptColors.AccentInk else KeptColors.InkPrimary,
        label = "bookmarkTint",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeptColors.Canvas),
    ) {
        // Full-bleed atmospheric backdrop
        Image(
            painter = painterResource(id = promise.backdropKey.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Smooth modern cinema scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x880A0B0E),
                        0.26f to Color(0x180A0B0E),
                        0.50f to Color(0x700A0B0E),
                        0.76f to Color(0xE80A0B0E),
                        1.0f to Color(0xFA0A0B0E),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(topInsetPadding)
                .padding(bottomInsetPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Main Content Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Status Pill + Involved Count + Counter
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = effectiveStatus.pillTint(),
                            border = BorderStroke(1.dp, effectiveStatus.dotColor().copy(alpha = 0.42f)),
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
                                        .background(effectiveStatus.dotColor()),
                                )
                                Text(
                                    text = effectiveStatus.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = effectiveStatus.pillTextColor(),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = KeptColors.GlassLight,
                            modifier = Modifier.clickable { onOpenStoryDetails(false) },
                        ) {
                            Text(
                                text = "$actorCount involved · $totalSources ${if (totalSources == 1) "source" else "sources"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = KeptColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }

                        Text(
                            text = "${index + 1}/$total",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkMuted,
                        )
                    }

                    // Clickable Official & Location Metadata
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenOfficialProfile),
                    ) {
                        Text(
                            text = promise.officialName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "  ·  ${promise.location}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = KeptColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Hero Promise Headline
                    Text(
                        text = promise.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = KeptColors.InkPrimary,
                    )

                    // Expandable Measurable Details
                    Text(
                        text = promise.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeptColors.InkSecondary,
                        maxLines = if (expanded) 12 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { expanded = !expanded },
                    )

                    // Concise target & category footer
                    Text(
                        text = "${promise.category.label}  ·  Target ${promise.targetDate}  ·  By ${promise.authorName}",
                        fontSize = 12.sp,
                        color = KeptColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Sleek Frosted Primary Source Pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(activeSourceUrl)),
                                    )
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xCC161922),
                        border = BorderStroke(1.dp, KeptColors.Hairline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(KeptColors.GlassLight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = KeptColors.Accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = activeSourceDomain,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KeptColors.Accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeSourceTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KeptColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open source",
                                tint = KeptColors.InkSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    // Primary Action Row: Behind the Promise + Verify + Owner Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable { onOpenStoryDetails(false) },
                            shape = RoundedCornerShape(14.dp),
                            color = KeptColors.InkPrimary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Groups,
                                    contentDescription = null,
                                    tint = KeptColors.Canvas,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Behind the Promise",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KeptColors.Canvas,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (isOwner && !confirmDelete) {
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { confirmDelete = true },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x99161922),
                                border = BorderStroke(1.dp, KeptColors.Hairline),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete promise",
                                        tint = KeptColors.InkSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        } else if (isOwner && confirmDelete) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clickable {
                                            confirmDelete = false
                                            onDelete()
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = KeptColors.BrokenDot,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Delete",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clickable { confirmDelete = false },
                                    shape = RoundedCornerShape(12.dp),
                                    color = KeptColors.SurfaceElevated,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            fontSize = 12.sp,
                                            color = KeptColors.InkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Minimal Modern Vertical Action Rail (4 crisp buttons)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 2.dp),
                ) {
                    ModernRailAction(
                        icon = if (isEndorsed) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = displayEndorseCount.toString(),
                        bg = bookmarkBg,
                        tint = bookmarkTint,
                        enabled = !isEndorsing,
                        onClick = onEndorse,
                    )
                    ModernRailAction(
                        icon = Icons.Rounded.Verified,
                        label = "Verify",
                        bg = Color(0x8A12141A),
                        tint = KeptColors.Accent,
                        onClick = { onOpenStoryDetails(true) },
                    )
                    ModernRailAction(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        onClick = onShare,
                    )
                    ModernRailAction(
                        icon = Icons.Outlined.Shuffle,
                        label = "Shuffle",
                        onClick = onShuffle,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernRailAction(
    icon: ImageVector,
    label: String,
    bg: Color = Color(0x8A12141A),
    tint: Color = KeptColors.InkPrimary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, KeptColors.Hairline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = KeptColors.InkSecondary,
        )
    }
}
