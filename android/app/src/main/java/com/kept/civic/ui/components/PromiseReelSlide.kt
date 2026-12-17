package com.kept.civic.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.badgeBg
import com.kept.civic.ui.theme.badgeInk

@Composable
fun PromiseReelSlide(
    promise: CivicPromise,
    verifications: List<SourceVerification>,
    displayEndorseCount: Int,
    index: Int,
    total: Int,
    isEndorsed: Boolean,
    isOwner: Boolean,
    isEndorsing: Boolean,
    topInsetPadding: PaddingValues,
    bottomInsetPadding: PaddingValues,
    onEndorse: () -> Unit,
    onOpenSources: (startInVerifyMode: Boolean) -> Unit,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeptColors.CardBg),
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
                        0.0f to Color(0x94090A0C),
                        0.28f to Color(0x28090A0C),
                        0.56f to Color(0xB3090A0C),
                        0.82f to Color(0xF2090A0C),
                        1.0f to Color(0xFA090A0C),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(topInsetPadding)
                .padding(bottomInsetPadding)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Meta Tags + Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetaChip(text = promise.officialRole.label.uppercase(), highlighted = true)
                    MetaChip(text = promise.category.label.uppercase(), highlighted = false)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x9E0F1114))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${(index + 1).toString().padStart(2, '0')} / ${total.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = KeptColors.InkSecondary,
                    )
                }
            }

            // Bottom Copy Column + Right Vertical TikTok Rail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Status stamp + source count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(effectiveStatus.badgeBg())
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = effectiveStatus.shortLabel,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = effectiveStatus.badgeInk(),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenSources(false) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = KeptColors.WarmGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "$totalSources ${if (totalSources == 1) "verified source" else "verified sources"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.WarmGold,
                            )
                        }
                    }

                    // Official & Location
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = promise.officialName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = KeptColors.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(text = "·", color = KeptColors.InkMuted)
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = KeptColors.InkSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = promise.location,
                            fontSize = 13.sp,
                            color = KeptColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Promise Headline
                    Text(
                        text = promise.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = KeptColors.InkPrimary,
                    )

                    // Measurable Details
                    Text(
                        text = promise.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeptColors.InkSecondary,
                        maxLines = if (expanded) 12 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (promise.details.length > 135) {
                        Text(
                            text = if (expanded) "Show less" else "Read full promise",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KeptColors.WarmGold,
                            modifier = Modifier.clickable { expanded = !expanded },
                        )
                    }

                    // Target & Author Submeta
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = KeptColors.InkMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Target ${promise.targetDate} · ${promise.authorName} · ${
                                formatShortDate(latestVer?.createdAt ?: promise.updatedAt)
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = KeptColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Clickable Primary Source Card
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
                        shape = RoundedCornerShape(13.dp),
                        color = Color(0xD4191C21),
                        border = BorderStroke(1.dp, KeptColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${if (latestVer != null) "LATEST CONFIRMING SOURCE" else "PRIMARY SOURCE"} · ${activeSourceDomain.uppercase()}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = KeptColors.WarmGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeSourceTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KeptColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Open source",
                                tint = KeptColors.InkSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    // Primary Verify CTA + Owner Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onOpenSources(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x28E6C78C),
                                contentColor = KeptColors.InkPrimary,
                            ),
                            border = BorderStroke(1.dp, Color(0x66E6C78C)),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = KeptColors.WarmGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add source to confirm status",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (isOwner && !confirmDelete) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xB3111316))
                                    .border(1.dp, KeptColors.BorderSubtle, RoundedCornerShape(11.dp))
                                    .clickable { confirmDelete = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete promise",
                                    tint = KeptColors.InkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else if (isOwner && confirmDelete) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(KeptColors.StatusBrokenBg)
                                        .clickable {
                                            confirmDelete = false
                                            onDelete()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "Delete",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeptColors.StatusBrokenInk,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(KeptColors.ElevatedBg)
                                        .clickable { confirmDelete = false }
                                        .padding(horizontal = 9.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "No",
                                        fontSize = 12.sp,
                                        color = KeptColors.InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Right-Hand Vertical Action Rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 2.dp),
                ) {
                    ActionRailButton(
                        icon = if (isEndorsed) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = displayEndorseCount.toString(),
                        containerColor = if (isEndorsed) KeptColors.StatusKeptBg else Color(0xB0111316),
                        iconTint = if (isEndorsed) KeptColors.StatusKeptInk else KeptColors.InkPrimary,
                        enabled = !isEndorsing,
                        onClick = onEndorse,
                    )
                    ActionRailButton(
                        icon = Icons.Outlined.Description,
                        label = totalSources.toString(),
                        onClick = { onOpenSources(false) },
                    )
                    ActionRailButton(
                        icon = Icons.Rounded.Verified,
                        label = "Verify",
                        containerColor = KeptColors.WarmGold,
                        iconTint = KeptColors.WarmGoldInk,
                        onClick = { onOpenSources(true) },
                    )
                    ActionRailButton(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        onClick = onShare,
                    )
                    ActionRailButton(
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
private fun MetaChip(text: String, highlighted: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) Color(0x28F6F3EC) else Color(0xAD0F1114))
            .border(1.dp, KeptColors.BorderSubtle, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.6.sp,
            color = if (highlighted) KeptColors.InkPrimary else KeptColors.InkSecondary,
        )
    }
}

@Composable
private fun ActionRailButton(
    icon: ImageVector,
    label: String,
    containerColor: Color = Color(0xB0111316),
    iconTint: Color = KeptColors.InkPrimary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.dp, KeptColors.BorderSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = KeptColors.InkSecondary,
        )
    }
}
