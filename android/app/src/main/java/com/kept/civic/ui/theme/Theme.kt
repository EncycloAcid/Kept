package com.kept.civic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.PromiseStatus

/**
 * Kept design tokens: one dark neutral canvas, one accent, four status colors.
 * Keep new UI on these tokens instead of one-off hex values.
 */
object KeptColors {
    val Canvas = Color(0xFF0B0C0F)
    val Surface = Color(0xFF15171B)
    val SurfaceElevated = Color(0xFF1D2025)
    val InputFill = Color(0xFF1A1D22)

    val GlassLight = Color(0x1FFFFFFF)
    val GlassMedium = Color(0x2EFFFFFF)
    val GlassDark = Color(0x8C0B0C0F)

    val InkPrimary = Color(0xFFF4F5F7)
    val InkSecondary = Color(0xFFA8AEB9)
    val InkMuted = Color(0xFF6F7682)

    val Hairline = Color(0x14FFFFFF)
    val HairlineStrong = Color(0x29FFFFFF)

    val Accent = Color(0xFF3DD68C)
    val AccentSoft = Color(0x1F3DD68C)
    val AccentInk = Color(0xFF04210F)

    val KeptDot = Color(0xFF3DD68C)
    val KeptTint = Color(0x263DD68C)
    val KeptText = Color(0xFFB4F2D2)

    val ProgressDot = Color(0xFFF5B84A)
    val ProgressTint = Color(0x26F5B84A)
    val ProgressText = Color(0xFFFBE2B0)

    val BrokenDot = Color(0xFFF2706B)
    val BrokenTint = Color(0x26F2706B)
    val BrokenText = Color(0xFFFAC9C6)

    val PendingDot = Color(0xFF9AA4B5)
    val PendingTint = Color(0x269AA4B5)
    val PendingText = Color(0xFFDDE2EA)

    val ValidGreen = Color(0xFF3DD68C)
    val ErrorRed = Color(0xFFF2706B)
}

/** Spacing scale. */
object KeptSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screen = 20.dp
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
    surfaceContainer = KeptColors.Surface,
    surfaceContainerHigh = KeptColors.SurfaceElevated,
    surfaceContainerHighest = KeptColors.SurfaceElevated,
    surfaceContainerLow = KeptColors.Surface,
    outline = KeptColors.HairlineStrong,
    outlineVariant = KeptColors.Hairline,
    error = KeptColors.ErrorRed,
)

private val Sans = FontFamily.SansSerif

private val KeptTypography = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 35.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-0.6).sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp),
)

@Composable
fun KeptTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeptDarkScheme,
        typography = KeptTypography,
        content = content,
    )
}
