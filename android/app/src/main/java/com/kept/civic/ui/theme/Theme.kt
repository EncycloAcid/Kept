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
    val Canvas = Color(0xFF0A0B0E)
    val Surface = Color(0xFF12141A)
    val SurfaceElevated = Color(0xFF1A1D25)
    val InputFill = Color(0xFF161920)

    val GlassLight = Color(0x1AFFFFFF)
    val GlassMedium = Color(0x26FFFFFF)
    val GlassDark = Color(0xA60E1015)

    val InkPrimary = Color(0xFFFAFAFC)
    val InkSecondary = Color(0xFFB4B9C5)
    val InkMuted = Color(0xFF7B8291)

    val Hairline = Color(0x18FFFFFF)
    val HairlineStrong = Color(0x30FFFFFF)

    // Primary modern civic accent (crisp emerald)
    val Accent = Color(0xFF10B981)
    val AccentSoft = Color(0x2410B981)
    val AccentInk = Color(0xFF032219)

    // Semantic status colors
    val KeptDot = Color(0xFF10B981)
    val KeptTint = Color(0x2E10B981)
    val KeptText = Color(0xFFA7F3D0)

    val ProgressDot = Color(0xFFF59E0B)
    val ProgressTint = Color(0x2EF59E0B)
    val ProgressText = Color(0xFFFDE68A)

    val BrokenDot = Color(0xFFEF4444)
    val BrokenTint = Color(0x2EEF4444)
    val BrokenText = Color(0xFFFECACA)

    val PendingDot = Color(0xFF94A3B8)
    val PendingTint = Color(0x2E94A3B8)
    val PendingText = Color(0xFFE2E8F0)

    val ValidGreen = Color(0xFF34D399)
    val ErrorRed = Color(0xFFF87171)
}

fun PromiseStatus.dotColor(): Color = when (this) {
    PromiseStatus.KEPT -> KeptColors.KeptDot
    PromiseStatus.IN_PROGRESS -> KeptColors.ProgressDot
    PromiseStatus.BROKEN -> KeptColors.BrokenDot
    PromiseStatus.PENDING -> KeptColors.PendingDot
}

fun PromiseStatus.pillTint(): Color = when (this) {
    PromiseStatus.KEPT -> KeptColors.KeptTint
    PromiseStatus.IN_PROGRESS -> KeptColors.ProgressTint
    PromiseStatus.BROKEN -> KeptColors.BrokenTint
    PromiseStatus.PENDING -> KeptColors.PendingTint
}

fun PromiseStatus.pillTextColor(): Color = when (this) {
    PromiseStatus.KEPT -> KeptColors.KeptText
    PromiseStatus.IN_PROGRESS -> KeptColors.ProgressText
    PromiseStatus.BROKEN -> KeptColors.BrokenText
    PromiseStatus.PENDING -> KeptColors.PendingText
}

private val KeptDarkScheme = darkColorScheme(
    primary = KeptColors.Accent,
    onPrimary = KeptColors.AccentInk,
    secondary = KeptColors.InkPrimary,
    onSecondary = KeptColors.Canvas,
    background = KeptColors.Canvas,
    onBackground = KeptColors.InkPrimary,
    surface = KeptColors.Surface,
    onSurface = KeptColors.InkPrimary,
    surfaceVariant = KeptColors.SurfaceElevated,
    onSurfaceVariant = KeptColors.InkSecondary,
    outline = KeptColors.Hairline,
)

private val KeptTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.7).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.1.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp,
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
