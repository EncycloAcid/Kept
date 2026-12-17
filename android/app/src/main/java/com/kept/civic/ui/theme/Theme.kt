package com.kept.civic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kept.civic.model.PromiseStatus

object KeptColors {
    val StudioBg = Color(0xFF090A0C)
    val CardBg = Color(0xFF111316)
    val SheetBg = Color(0xFF15171B)
    val ElevatedBg = Color(0xFF1C1F24)
    val InputBg = Color(0xFF101215)

    val InkPrimary = Color(0xFFF6F3EC)
    val InkSecondary = Color(0xFFC4BEB3)
    val InkMuted = Color(0xFF8B867D)

    val BorderSubtle = Color(0x1CF6F3EC)
    val BorderStrong = Color(0x38F6F3EC)

    val WarmGold = Color(0xFFE6C78C)
    val WarmGoldInk = Color(0xFF111316)

    val StatusKeptBg = Color(0xFF178658)
    val StatusKeptInk = Color(0xFFEFAFA2).copy(alpha = 0f).let { Color(0xFFEAFAF2) }

    val StatusProgressBg = Color(0xFFB97515)
    val StatusProgressInk = Color(0xFFFFF7E8)

    val StatusBrokenBg = Color(0xFFB83333)
    val StatusBrokenInk = Color(0xFFFFECEC)

    val StatusPendingBg = Color(0xFF49525E)
    val StatusPendingInk = Color(0xFFEDF1F5)

    val ValidGreen = Color(0xFF6CE0A9)
    val ErrorRed = Color(0xFFFF9C9C)
}

fun PromiseStatus.badgeBg(): Color = when (this) {
    PromiseStatus.KEPT -> KeptColors.StatusKeptBg
    PromiseStatus.IN_PROGRESS -> KeptColors.StatusProgressBg
    PromiseStatus.BROKEN -> KeptColors.StatusBrokenBg
    PromiseStatus.PENDING -> KeptColors.StatusPendingBg
}

fun PromiseStatus.badgeInk(): Color = when (this) {
    PromiseStatus.KEPT -> KeptColors.StatusKeptInk
    PromiseStatus.IN_PROGRESS -> KeptColors.StatusProgressInk
    PromiseStatus.BROKEN -> KeptColors.StatusBrokenInk
    PromiseStatus.PENDING -> KeptColors.StatusPendingInk
}

private val KeptDarkScheme = darkColorScheme(
    primary = KeptColors.WarmGold,
    onPrimary = KeptColors.WarmGoldInk,
    secondary = KeptColors.StatusKeptBg,
    onSecondary = KeptColors.StatusKeptInk,
    background = KeptColors.StudioBg,
    onBackground = KeptColors.InkPrimary,
    surface = KeptColors.SheetBg,
    onSurface = KeptColors.InkPrimary,
    surfaceVariant = KeptColors.ElevatedBg,
    onSurfaceVariant = KeptColors.InkSecondary,
    outline = KeptColors.BorderSubtle,
)

private val KeptTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun KeptTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeptDarkScheme,
        typography = KeptTypography,
        content = content,
    )
}
