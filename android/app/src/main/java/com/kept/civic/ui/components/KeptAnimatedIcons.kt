package com.kept.civic.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom thin-stroke (1.25 / 24) animated Lucide icon library for Kept, matching the exact
 * SVG geometry, keyframe curves, and prefers-reduced-motion behavior.
 */

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Drives a normalized animation phase [0f..1f]:
 * - When [loop] is true, cycles continuously over [durationMs].
 * - Otherwise, plays one full cycle whenever [trigger] increments (or on initial composition when
 *   [playOnAppear] is true), then rests cleanly at phase 1f (resting state).
 * - Immediately returns resting phase 1f if system reduced-motion is enabled.
 */
/** Holds every animated icon below it at one phase (0..1), for previews and screenshot checks. */
internal val LocalIconPhaseOverride = staticCompositionLocalOf<Float?> { null }

@Composable
private fun rememberIconPhase(
    durationMs: Int,
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
): Float {
    LocalIconPhaseOverride.current?.let { return it }
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) return 1f

    if (loop) {
        val transition = rememberInfiniteTransition(label = "lucideLoop")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "lucidePhase",
        )
        return phase
    }

    val anim = remember { Animatable(if (playOnAppear) 0f else 1f) }
    LaunchedEffect(trigger, playOnAppear) {
        if (trigger > 0 || playOnAppear) {
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = tween(durationMillis = durationMs, easing = LinearEasing))
        }
    }
    return anim.value
}

private fun easeInOut(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c < 0.5f) 2f * c * c else 1f - (-2f * c + 2f) * (-2f * c + 2f) / 2f
}

private fun easeOut(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c)
}

private fun seg(p: Float, start: Float, end: Float): Float =
    ((p - start) / (end - start)).coerceIn(0f, 1f)

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun DrawScope.lucideStroke(strokeWidthFactor: Float = 1.25f): Stroke {
    val s = minOf(size.width, size.height) / 24f
    return Stroke(
        width = strokeWidthFactor * s,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
}

private fun DrawScope.drawPathProgress(
    fullPath: Path,
    progress: Float,
    color: Color,
    stroke: Stroke,
) {
    val p = progress.coerceIn(0f, 1f)
    if (p <= 0.001f) return
    if (p >= 0.999f) {
        drawPath(fullPath, color = color, style = stroke)
        return
    }
    val measure = PathMeasure()
    measure.setPath(fullPath, false)
    val segment = Path()
    measure.getSegment(0f, measure.length * p, segment, true)
    drawPath(segment, color = color, style = stroke)
}

/**
 * 1. lucide-search (a-search): 2s orbital scanning motion (2px radius around 11,11).
 */
@Composable
fun LucideSearchIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // 0% -> 15%: slide out to r=2; 15% -> 85%: 360° orbit; 85% -> 100%: slide back to 0
        val (dx, dy) = when {
            p < 0.15f -> lerp(0f, 2f, easeInOut(seg(p, 0f, 0.15f))) to 0f
            p < 0.85f -> {
                val angle = easeInOut(seg(p, 0.15f, 0.85f)) * (2.0 * PI)
                (2f * cos(angle).toFloat()) to (2f * sin(angle).toFloat())
            }
            else -> lerp(2f, 0f, easeInOut(seg(p, 0.85f, 1f))) to 0f
        }

        withTransform({
            translate(left = dx * s, top = dy * s)
        }) {
            drawCircle(
                color = tint,
                radius = 8f * s,
                center = Offset(11f * s, 11f * s),
                style = stroke,
            )
            drawLine(
                color = tint,
                start = Offset(21f * s, 21f * s),
                end = Offset(16.66f * s, 16.66f * s),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * 2. lucide-globe (a-globe): 2.4s horizontal meridian spin (scaleX 1 -> -1 -> 1 around 12,12).
 */
@Composable
fun LucideGlobeIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // Outer circle + equator
        drawCircle(color = tint, radius = 10f * s, center = Offset(12f * s, 12f * s), style = stroke)
        drawLine(
            color = tint,
            start = Offset(2f * s, 12f * s),
            end = Offset(22f * s, 12f * s),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )

        // Spinning meridian oval
        val scaleX = if (p < 0.5f) lerp(1f, -1f, seg(p, 0f, 0.5f)) else lerp(-1f, 1f, seg(p, 0.5f, 1f))
        val meridian = Path().apply {
            moveTo(12f * s, 2f * s)
            cubicTo(16.2f * s, 6f * s, 16.2f * s, 18f * s, 12f * s, 22f * s)
            cubicTo(7.8f * s, 18f * s, 7.8f * s, 6f * s, 12f * s, 2f * s)
            close()
        }
        withTransform({
            scale(scaleX = scaleX, scaleY = 1f, pivot = Offset(12f * s, 12f * s))
        }) {
            drawPath(meridian, color = tint, style = stroke)
        }
    }
}

/**
 * 3. lucide-eye (a-eye): 3s look left/right + blink animation.
 */
@Composable
fun LucideEyeIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(3000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // Eye blink scaleY: 0..40% = 1, 40..46% -> 0.1, 46..52% -> 1, 52..100% = 1
        val scaleY = when {
            p < 0.40f -> 1f
            p < 0.46f -> lerp(1f, 0.1f, easeInOut(seg(p, 0.40f, 0.46f)))
            p < 0.52f -> lerp(0.1f, 1f, easeInOut(seg(p, 0.46f, 0.52f)))
            else -> 1f
        }

        // Pupil glance X: 0..12% -> -2.5, 12..20% hold -2.5, 20..28% -> +2.5, 28..35% hold +2.5, 35..40% -> 0
        val pupilDx = when {
            p < 0.12f -> lerp(0f, -2.5f, easeInOut(seg(p, 0f, 0.12f)))
            p < 0.20f -> -2.5f
            p < 0.28f -> lerp(-2.5f, 2.5f, easeInOut(seg(p, 0.20f, 0.28f)))
            p < 0.35f -> 2.5f
            p < 0.40f -> lerp(2.5f, 0f, easeInOut(seg(p, 0.35f, 0.40f)))
            else -> 0f
        }

        val eyePath = Path().apply {
            moveTo(2.062f * s, 12f * s)
            cubicTo(4.6f * s, 6.2f * s, 8.2f * s, 5f * s, 12f * s, 5f * s)
            cubicTo(15.8f * s, 5f * s, 19.4f * s, 6.2f * s, 21.938f * s, 12f * s)
            cubicTo(19.4f * s, 17.8f * s, 15.8f * s, 19f * s, 12f * s, 19f * s)
            cubicTo(8.2f * s, 19f * s, 4.6f * s, 17.8f * s, 2.062f * s, 12f * s)
            close()
        }

        withTransform({
            scale(scaleX = 1f, scaleY = scaleY, pivot = Offset(12f * s, 12f * s))
        }) {
            drawPath(eyePath, color = tint, style = stroke)
            drawCircle(
                color = tint,
                radius = 3f * s,
                center = Offset((12f + pupilDx) * s, 12f * s),
                style = stroke,
            )
        }
    }
}

/**
 * 4. lucide-bookmark (a-bookmark): 1.8s bouncy vertical drop from top (12, 3).
 */
@Composable
fun LucideBookmarkIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    filled: Boolean = false,
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // 0% -> 35%: 0.2 -> 1.12; 35% -> 50%: 1.12 -> 0.95; 50% -> 62%: 0.95 -> 1; 62%..100%: 1
        val scaleY = when {
            p < 0.35f -> lerp(0.2f, 1.12f, easeOut(seg(p, 0f, 0.35f)))
            p < 0.50f -> lerp(1.12f, 0.95f, easeOut(seg(p, 0.35f, 0.50f)))
            p < 0.62f -> lerp(0.95f, 1f, easeOut(seg(p, 0.50f, 0.62f)))
            else -> 1f
        }

        val ribbon = Path().apply {
            moveTo(7f * s, 3f * s)
            lineTo(17f * s, 3f * s)
            cubicTo(18.1f * s, 3f * s, 19f * s, 3.9f * s, 19f * s, 5f * s)
            lineTo(19f * s, 20.4f * s)
            cubicTo(19f * s, 21.05f * s, 18.28f * s, 21.44f * s, 17.72f * s, 21.12f * s)
            lineTo(12.5f * s, 18.15f * s)
            cubicTo(12.19f * s, 17.97f * s, 11.81f * s, 17.97f * s, 11.5f * s, 18.15f * s)
            lineTo(6.28f * s, 21.12f * s)
            cubicTo(5.72f * s, 21.44f * s, 5f * s, 21.05f * s, 5f * s, 20.4f * s)
            lineTo(5f * s, 5f * s)
            cubicTo(5f * s, 3.9f * s, 5.9f * s, 3f * s, 7f * s, 3f * s)
            close()
        }

        withTransform({
            scale(scaleX = 1f, scaleY = scaleY, pivot = Offset(12f * s, 3f * s))
        }) {
            if (filled) {
                drawPath(ribbon, color = tint, style = Fill)
            }
            drawPath(ribbon, color = tint, style = stroke)
        }
    }
}

/**
 * 5. lucide-check (a-check): 1.6s progressive stroke-draw checkmark (0%..40% draw, 40%..100% hold).
 */
@Composable
fun LucideCheckIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = true,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()
        val drawProgress = easeOut(seg(p, 0f, 0.40f))
        val check = Path().apply {
            moveTo(4f * s, 12f * s)
            lineTo(9f * s, 17f * s)
            lineTo(20f * s, 6f * s)
        }
        drawPathProgress(check, progress = drawProgress, color = tint, stroke = stroke)
    }
}

/**
 * 6. lucide-shield-check (a-shield-check): 2s shield pulse (1 -> 1.08 -> 1) + stroke-drawing check.
 */
@Composable
fun LucideShieldCheckIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // Shield scale: 0..20% 1->1.08, 20..35% 1.08->1, 35..100% 1
        val shieldScale = when {
            p < 0.20f -> lerp(1f, 1.08f, easeInOut(seg(p, 0f, 0.20f)))
            p < 0.35f -> lerp(1.08f, 1f, easeInOut(seg(p, 0.20f, 0.35f)))
            else -> 1f
        }
        // Check draw: 0..20% hidden, 20..50% draw 0->1, 50..100% full
        val checkProgress = if (p < 0.20f) 0f else easeOut(seg(p, 0.20f, 0.50f))

        val shield = Path().apply {
            moveTo(12f * s, 2.2f * s)
            cubicTo(14.51f * s, 3.81f * s, 17f * s, 5f * s, 19f * s, 5f * s)
            cubicTo(19.55f * s, 5f * s, 20f * s, 5.45f * s, 20f * s, 6f * s)
            lineTo(20f * s, 13f * s)
            cubicTo(20f * s, 18f * s, 16.5f * s, 20.5f * s, 12.34f * s, 21.95f * s)
            cubicTo(12.12f * s, 22.02f * s, 11.88f * s, 22.02f * s, 11.67f * s, 21.94f * s)
            cubicTo(7.5f * s, 20.5f * s, 4f * s, 18f * s, 4f * s, 13f * s)
            lineTo(4f * s, 6f * s)
            cubicTo(4f * s, 5.45f * s, 4.45f * s, 5f * s, 5f * s, 5f * s)
            cubicTo(7f * s, 5f * s, 9.49f * s, 3.81f * s, 12f * s, 2.2f * s)
            close()
        }

        withTransform({
            scale(scaleX = shieldScale, scaleY = shieldScale, pivot = Offset(12f * s, 12f * s))
        }) {
            drawPath(shield, color = tint, style = stroke)
        }

        val check = Path().apply {
            moveTo(9f * s, 12f * s)
            lineTo(11f * s, 14f * s)
            lineTo(15f * s, 10f * s)
        }
        drawPathProgress(check, progress = checkProgress, color = tint, stroke = stroke)
    }
}

/**
 * 7. lucide-dice-5 (a-dice-5): 2s hop (-3px) + 360° roll + micro-bounce settle.
 */
@Composable
fun LucideDiceIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        val (dy, deg) = when {
            p < 0.40f -> {
                val t = easeOut(seg(p, 0f, 0.40f))
                lerp(0f, -3f, t) to lerp(0f, 180f, t)
            }
            p < 0.70f -> {
                val t = easeOut(seg(p, 0.40f, 0.70f))
                lerp(-3f, 0f, t) to lerp(180f, 360f, t)
            }
            p < 0.78f -> lerp(0f, -0.6f, easeOut(seg(p, 0.70f, 0.78f))) to 360f
            p < 0.85f -> lerp(-0.6f, 0f, easeOut(seg(p, 0.78f, 0.85f))) to 360f
            else -> 0f to 360f
        }

        withTransform({
            translate(top = dy * s)
            rotate(degrees = deg, pivot = Offset(12f * s, 12f * s))
        }) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(3f * s, 3f * s),
                size = Size(18f * s, 18f * s),
                cornerRadius = CornerRadius(2f * s, 2f * s),
                style = stroke,
            )
            val pipRadius = 0.85f * s
            listOf(
                Offset(8f * s, 8f * s),
                Offset(16f * s, 8f * s),
                Offset(12f * s, 12f * s),
                Offset(8f * s, 16f * s),
                Offset(16f * s, 16f * s),
            ).forEach { pip ->
                drawCircle(color = tint, radius = pipRadius, center = pip)
            }
        }
    }
}

/**
 * 8. lucide-image (a-image): 2.4s rising sun (translateY 4->0, opacity 0->1) + stroke-drawing hills.
 */
@Composable
fun LucideImageIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        // Frame
        drawRoundRect(
            color = tint,
            topLeft = Offset(3f * s, 3f * s),
            size = Size(18f * s, 18f * s),
            cornerRadius = CornerRadius(2f * s, 2f * s),
            style = stroke,
        )

        // Sun rise: 0..25% hidden at dy=+4, 25..60% rise & fade in, 60..100% steady
        val sunT = if (p < 0.25f) 0f else easeOut(seg(p, 0.25f, 0.60f))
        val sunDy = lerp(4f, 0f, sunT)
        if (sunT > 0.01f) {
            drawCircle(
                color = tint.copy(alpha = tint.alpha * sunT),
                radius = 2f * s,
                center = Offset(9f * s, (9f + sunDy) * s),
                style = stroke,
            )
        }

        // Hills draw: 0..35% stroke draw, 35..100% full
        val hillsProgress = easeOut(seg(p, 0f, 0.35f))
        val hills = Path().apply {
            moveTo(21f * s, 15f * s)
            lineTo(17.914f * s, 11.914f * s)
            cubicTo(17.13f * s, 11.13f * s, 15.87f * s, 11.13f * s, 15.086f * s, 11.914f * s)
            lineTo(6f * s, 21f * s)
        }
        drawPathProgress(hills, progress = hillsProgress, color = tint, stroke = stroke)
    }
}

/**
 * 9. lucide-megaphone (a-megaphone): 1.8s energetic tilt (-6° -> +4° -> -6° -> 0°) + scale 1.06 around (5,12).
 */
@Composable
fun LucideMegaphoneIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        val (deg, sc) = when {
            p < 0.10f -> {
                val t = easeInOut(seg(p, 0f, 0.10f))
                lerp(0f, -6f, t) to lerp(1f, 1.06f, t)
            }
            p < 0.20f -> lerp(-6f, 4f, easeInOut(seg(p, 0.10f, 0.20f))) to 1.06f
            p < 0.30f -> lerp(4f, -6f, easeInOut(seg(p, 0.20f, 0.30f))) to 1.06f
            p < 0.45f -> {
                val t = easeInOut(seg(p, 0.30f, 0.45f))
                lerp(-6f, 0f, t) to lerp(1.06f, 1f, t)
            }
            else -> 0f to 1f
        }

        val horn = Path().apply {
            moveTo(11f * s, 6f * s)
            cubicTo(14.5f * s, 5.6f * s, 17.5f * s, 4.4f * s, 19.4f * s, 3.2f * s)
            cubicTo(20.1f * s, 2.75f * s, 21f * s, 3.2f * s, 21f * s, 4f * s)
            lineTo(21f * s, 16f * s)
            cubicTo(21f * s, 16.8f * s, 20.1f * s, 17.25f * s, 19.4f * s, 16.8f * s)
            cubicTo(17.5f * s, 15.6f * s, 14.5f * s, 14.4f * s, 11f * s, 14f * s)
            lineTo(5f * s, 14f * s)
            cubicTo(3.9f * s, 14f * s, 3f * s, 13.1f * s, 3f * s, 12f * s)
            lineTo(3f * s, 8f * s)
            cubicTo(3f * s, 6.9f * s, 3.9f * s, 6f * s, 5f * s, 6f * s)
            close()
        }

        val handle = Path().apply {
            moveTo(6f * s, 14f * s)
            cubicTo(6.2f * s, 16.6f * s, 7.1f * s, 19.2f * s, 8.4f * s, 21.2f * s)
            cubicTo(9.4f * s, 22.1f * s, 11.4f * s, 21.1f * s, 11.6f * s, 18.8f * s)
            cubicTo(11.3f * s, 17.1f * s, 10.6f * s, 15.5f * s, 10f * s, 14f * s)
        }

        withTransform({
            rotate(degrees = deg, pivot = Offset(5f * s, 12f * s))
            scale(scaleX = sc, scaleY = sc, pivot = Offset(5f * s, 12f * s))
        }) {
            drawPath(horn, color = tint, style = stroke)
            drawPath(handle, color = tint, style = stroke)
            drawLine(
                color = tint,
                start = Offset(8f * s, 6f * s),
                end = Offset(8f * s, 14f * s),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * 10. lucide-share (a-share): 1.6s scale pulse (1 -> 1.18 -> 1 around 12,12).
 */
@Composable
fun LucideShareIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        val sc = when {
            p < 0.25f -> lerp(1f, 1.18f, easeInOut(seg(p, 0f, 0.25f)))
            p < 0.50f -> lerp(1.18f, 1f, easeInOut(seg(p, 0.25f, 0.50f)))
            else -> 1f
        }

        val arrowHead = Path().apply {
            moveTo(8f * s, 6f * s)
            lineTo(12f * s, 2f * s)
            lineTo(16f * s, 6f * s)
        }
        val tray = Path().apply {
            moveTo(4f * s, 12f * s)
            lineTo(4f * s, 20f * s)
            cubicTo(4f * s, 21.1f * s, 4.9f * s, 22f * s, 6f * s, 22f * s)
            lineTo(18f * s, 22f * s)
            cubicTo(19.1f * s, 22f * s, 20f * s, 21.1f * s, 20f * s, 20f * s)
            lineTo(20f * s, 12f * s)
        }

        withTransform({
            scale(scaleX = sc, scaleY = sc, pivot = Offset(12f * s, 12f * s))
        }) {
            drawLine(
                color = tint,
                start = Offset(12f * s, 2f * s),
                end = Offset(12f * s, 15f * s),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
            drawPath(arrowHead, color = tint, style = stroke)
            drawPath(tray, color = tint, style = stroke)
        }
    }
}

/**
 * 11. lucide-archive (a-archive): 1.4s lid lift (0% -> 30%: up 3px; 30% -> 60%: settles with a
 * small bounce) while the label slot redraws (40% -> 80%). Rests as the plain Lucide archive box.
 */
@Composable
fun LucideArchiveIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = lucideStroke()

        val lift = when {
            p < 0.30f -> lerp(0f, -3f, easeOut(seg(p, 0f, 0.30f)))
            p < 0.50f -> lerp(-3f, 0.6f, easeInOut(seg(p, 0.30f, 0.50f)))
            p < 0.60f -> lerp(0.6f, 0f, easeOut(seg(p, 0.50f, 0.60f)))
            else -> 0f
        }
        val slot = if (p >= 1f) 1f else easeOut(seg(p, 0.40f, 0.80f))

        // Lid: rect x=2 y=3 w=20 h=5 rx=1
        drawRoundRect(
            color = tint,
            topLeft = Offset(2f * s, (3f + lift) * s),
            size = Size(20f * s, 5f * s),
            cornerRadius = CornerRadius(1f * s, 1f * s),
            style = stroke,
        )
        // Box: M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8
        val box = Path().apply {
            moveTo(4f * s, 8f * s)
            lineTo(4f * s, 19f * s)
            cubicTo(4f * s, 20.1f * s, 4.9f * s, 21f * s, 6f * s, 21f * s)
            lineTo(18f * s, 21f * s)
            cubicTo(19.1f * s, 21f * s, 20f * s, 20.1f * s, 20f * s, 19f * s)
            lineTo(20f * s, 8f * s)
        }
        drawPath(box, color = tint, style = stroke)
        // Label slot: M10 12h4, drawn from the centre out
        val half = 2f * slot
        if (half > 0.01f) {
            drawLine(
                color = tint,
                start = Offset((12f - half) * s, 12f * s),
                end = Offset((12f + half) * s, 12f * s),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// More icons. These draw on Lucide's own 24-unit grid, straight from its SVG path data, with the
// canvas scaled to the grid. Same weight (1.25 / 24), same phase rules, same reduced-motion rest.
// ---------------------------------------------------------------------------------------------

/** Kept's stroke in grid units: the canvas is scaled, so this matches [lucideStroke]. */
private val GridStroke = Stroke(width = 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

/** Draws [block] on the 24-unit grid, scaled to the canvas the same way as the icons above. */
private inline fun DrawScope.onGrid(block: DrawScope.() -> Unit) {
    val s = minOf(size.width, size.height) / 24f
    withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset.Zero) }) { block() }
}

private fun DrawScope.strokePath(path: Path, tint: Color) = drawPath(path, color = tint, style = GridStroke)

private fun DrawScope.gridLine(tint: Color, x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(
    color = tint,
    start = Offset(x1, y1),
    end = Offset(x2, y2),
    strokeWidth = GridStroke.width,
    cap = StrokeCap.Round,
)

/** 0 -> 1 -> 0 over [start]..[end], eased both ways: a there-and-back move. */
private fun swing(p: Float, start: Float, end: Float): Float {
    val t = seg(p, start, end)
    return if (t < 0.5f) easeInOut(t * 2f) else easeInOut((1f - t) * 2f)
}

private fun easeIn(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c
}

/** A small hop: up by [height], down past rest by a fifth of it, then settle. Ends at 0. */
private fun hop(p: Float, height: Float, start: Float = 0f, end: Float = 0.6f): Float {
    val t = seg(p, start, end)
    return when {
        t <= 0f || t >= 1f -> 0f
        t < 0.42f -> lerp(0f, -height, easeOut(t / 0.42f))
        t < 0.75f -> lerp(-height, height / 5f, easeInOut((t - 0.42f) / 0.33f))
        else -> lerp(height / 5f, 0f, easeOut((t - 0.75f) / 0.25f))
    }
}

/** lucide-house: 1.4s small hop while the door swings open on its hinge and shuts. */
@Composable
fun LucideHouseIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dy = hop(p, 1.6f, 0f, 0.55f)
        // Door: M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8, narrowed toward its hinge at x=9.
        val w = 6f * (1f - 0.75f * swing(p, 0.15f, 0.85f))
        val r = minOf(1f, w / 2f)
        val door = Path().apply {
            moveTo(9f + w, 21f)
            lineTo(9f + w, 12f + r)
            arcTo(Rect(9f + w - 2f * r, 12f, 9f + w, 12f + 2f * r), 0f, -90f, false)
            lineTo(9f + r, 12f)
            arcTo(Rect(9f, 12f, 9f + 2f * r, 12f + 2f * r), 270f, -90f, false)
            lineTo(9f, 21f)
        }
        onGrid {
            withTransform({ translate(top = dy) }) {
                strokePath(HouseBody, tint)
                strokePath(door, tint)
            }
        }
    }
}

private val HouseBody by lazy {
    svgPath("M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
}

/** lucide-plus: 0.9s quarter turn with a little overshoot. */
@Composable
fun LucidePlusIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(900, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val deg = when {
            p < 0.45f -> lerp(0f, 105f, easeOut(seg(p, 0f, 0.45f)))
            p < 0.75f -> lerp(105f, 90f, easeInOut(seg(p, 0.45f, 0.75f)))
            else -> 90f
        }
        onGrid {
            withTransform({ rotate(degrees = deg, pivot = Offset(12f, 12f)) }) {
                gridLine(tint, 5f, 12f, 19f, 12f)
                gridLine(tint, 12f, 5f, 12f, 19f)
            }
        }
    }
}

/** lucide-user: 1.4s head bob. */
@Composable
fun LucideUserIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dy = hop(p, 1.6f)
        onGrid {
            strokePath(UserShoulders, tint)
            drawCircle(color = tint, radius = 4f, center = Offset(12f, 7f + dy), style = GridStroke)
        }
    }
}

private val UserShoulders by lazy { svgPath("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2") }

/** lucide-sliders-horizontal: 1.6s each knob slides out and back, one after another. */
@Composable
fun LucideSlidersIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val k1 = 14f - 5f * swing(p, 0f, 0.6f)
        val k2 = 8f + 6f * swing(p, 0.1f, 0.7f)
        val k3 = 16f - 5f * swing(p, 0.2f, 0.8f)
        onGrid {
            // Top: line 21 -> knob, gap of 4, line -> 3.
            gridLine(tint, 21f, 4f, k1, 4f)
            if (k1 - 4f > 3.05f) gridLine(tint, k1 - 4f, 4f, 3f, 4f)
            gridLine(tint, k1, 2f, k1, 6f)
            // Middle: line knob -> 3, gap of 4 on the right.
            if (k2 > 3.05f) gridLine(tint, k2, 12f, 3f, 12f)
            if (k2 + 4f < 20.95f) gridLine(tint, 21f, 12f, k2 + 4f, 12f)
            gridLine(tint, k2, 10f, k2, 14f)
            // Bottom: like the top.
            gridLine(tint, 21f, 20f, k3, 20f)
            if (k3 - 4f > 3.05f) gridLine(tint, k3 - 4f, 20f, 3f, 20f)
            gridLine(tint, k3, 18f, k3, 22f)
        }
    }
}

/** lucide-arrow-right: 1.2s nudge forward, twice, the second smaller. */
@Composable
fun LucideArrowRightIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1200, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dx = 3f * swing(p, 0f, 0.4f) + 1.5f * swing(p, 0.4f, 0.7f)
        onGrid {
            withTransform({ translate(left = dx) }) {
                gridLine(tint, 5f, 12f, 19f, 12f)
                strokePath(ArrowRightHead, tint)
            }
        }
    }
}

private val ArrowRightHead by lazy { svgPath("m12 5 7 7-7 7") }

/** lucide-ellipsis: 1.1s the three dots hop in a wave. */
@Composable
fun LucideEllipsisIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1100, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        onGrid {
            listOf(5f, 12f, 19f).forEachIndexed { i, x ->
                val dy = -2.4f * swing(p, i * 0.12f, i * 0.12f + 0.42f)
                drawCircle(color = tint, radius = 1.3f, center = Offset(x, 12f + dy))
            }
        }
    }
}

/** lucide-circle-play: 1.6s the play triangle pulses. */
@Composable
fun LucideCirclePlayIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val sc = when {
            p < 0.25f -> lerp(1f, 1.22f, easeOut(seg(p, 0f, 0.25f)))
            p < 0.45f -> lerp(1.22f, 0.94f, easeInOut(seg(p, 0.25f, 0.45f)))
            p < 0.60f -> lerp(0.94f, 1f, easeOut(seg(p, 0.45f, 0.60f)))
            else -> 1f
        }
        onGrid {
            drawCircle(color = tint, radius = 10f, center = Offset(12f, 12f), style = GridStroke)
            withTransform({ scale(scaleX = sc, scaleY = sc, pivot = Offset(12f, 12f)) }) {
                strokePath(PlayTriangle, tint)
            }
        }
    }
}

private val PlayTriangle by lazy {
    svgPath("M9 9.003a1 1 0 0 1 1.517-.859l4.997 2.997a1 1 0 0 1 0 1.718l-4.997 2.997A1 1 0 0 1 9 14.996z")
}

/** lucide-scale: 2s the beam tips one way, then the other, and settles; the pans ride its ends. */
@Composable
fun LucideScaleIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val deg = when {
            p < 0.20f -> lerp(0f, 9f, easeOut(seg(p, 0f, 0.20f)))
            p < 0.45f -> lerp(9f, -6f, easeInOut(seg(p, 0.20f, 0.45f)))
            p < 0.65f -> lerp(-6f, 3f, easeInOut(seg(p, 0.45f, 0.65f)))
            p < 0.80f -> lerp(3f, 0f, easeOut(seg(p, 0.65f, 0.80f)))
            else -> 0f
        }
        val rad = deg * PI.toFloat() / 180f
        // Where a pan's hook (x, 7) goes when the beam turns about (12, 5).
        fun moved(x: Float): Offset {
            val dx = x - 12f
            val dy = 2f
            return Offset(12f + dx * cos(rad) - dy * sin(rad) - x, 5f + dx * sin(rad) + dy * cos(rad) - 7f)
        }
        val left = moved(5f)
        val right = moved(19f)
        onGrid {
            gridLine(tint, 12f, 3f, 12f, 21f)
            gridLine(tint, 7f, 21f, 17f, 21f)
            withTransform({ rotate(degrees = deg, pivot = Offset(12f, 5f)) }) { strokePath(ScaleBeam, tint) }
            withTransform({ translate(left = left.x, top = left.y) }) { strokePath(ScalePanLeft, tint) }
            withTransform({ translate(left = right.x, top = right.y) }) { strokePath(ScalePanRight, tint) }
        }
    }
}

private val ScaleBeam by lazy { svgPath("M3 7h2c2 0 5-1 7-2 2 1 5 2 7 2h2") }
private val ScalePanLeft by lazy { svgPath("m2 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z") }
private val ScalePanRight by lazy { svgPath("m16 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z") }

/** lucide-banknote: 1.6s the coin in the middle spins twice while the note lifts. */
@Composable
fun LucideBanknoteIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val spin = cos(4f * PI.toFloat() * easeInOut(seg(p, 0f, 0.6f)))
        val coin = if (spin < 0f) minOf(spin, -0.12f) else maxOf(spin, 0.12f)
        val lift = -1f * swing(p, 0f, 0.6f)
        onGrid {
            withTransform({ translate(top = lift) }) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2f, 6f),
                    size = Size(20f, 12f),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = GridStroke,
                )
                strokePath(BanknoteDots, tint)
                withTransform({ scale(scaleX = coin, scaleY = 1f, pivot = Offset(12f, 12f)) }) {
                    drawCircle(color = tint, radius = 2f, center = Offset(12f, 12f), style = GridStroke)
                }
            }
        }
    }
}

private val BanknoteDots by lazy { svgPath("M6 12h.01M18 12h.01") }

/** lucide-landmark: 1.8s the roof lifts, the columns rise one by one, and the roof settles back. */
@Composable
fun LucideLandmarkIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val roofDy = when {
            p < 0.15f -> lerp(0f, -2f, easeOut(seg(p, 0f, 0.15f)))
            p < 0.55f -> -2f
            p < 0.70f -> lerp(-2f, 0.4f, easeIn(seg(p, 0.55f, 0.70f)))
            p < 0.80f -> lerp(0.4f, 0f, easeOut(seg(p, 0.70f, 0.80f)))
            else -> 0f
        }
        onGrid {
            withTransform({ translate(top = roofDy) }) { strokePath(LandmarkRoof, tint) }
            listOf(6f, 10f, 14f, 18f).forEachIndexed { i, x ->
                val grow = if (p >= 1f) 1f else easeOut(seg(p, 0.12f + i * 0.08f, 0.32f + i * 0.08f))
                if (grow > 0.01f) gridLine(tint, x, 18f, x, 18f - 7f * grow)
            }
            gridLine(tint, 3f, 22f, 21f, 22f)
        }
    }
}

private val LandmarkRoof by lazy {
    svgPath("M11.12 2.198a2 2 0 0 1 1.76.006l7.866 3.847c.476.233.31.949-.22.949H3.474c-.53 0-.695-.716-.22-.949z")
}

/** lucide-gavel: 1.6s the gavel rises, strikes and settles. */
@Composable
fun LucideGavelIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val deg = when {
            p < 0.30f -> lerp(0f, -18f, easeOut(seg(p, 0f, 0.30f)))
            p < 0.42f -> lerp(-18f, 5f, easeIn(seg(p, 0.30f, 0.42f)))
            p < 0.56f -> lerp(5f, 0f, easeOut(seg(p, 0.42f, 0.56f)))
            else -> 0f
        }
        onGrid {
            withTransform({ rotate(degrees = deg, pivot = Offset(4f, 20f)) }) {
                strokePath(GavelHandle, tint)
                strokePath(GavelHead, tint)
            }
        }
    }
}

private val GavelHandle by lazy { svgPath("m14 13-8.381 8.38a1 1 0 0 1-3.001-3l8.384-8.381") }
private val GavelHead by lazy { svgPath("M16 16l6-6M21.5 10.5l-8-8M8 8l6-6M8.5 7.5l8 8") }

/** lucide-hard-hat: 1.6s a tip of the hat. */
@Composable
fun LucideHardHatIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dy = hop(p, 2f)
        val tilt = -10f * swing(p, 0f, 0.5f)
        onGrid {
            withTransform({
                translate(top = dy)
                rotate(degrees = tilt, pivot = Offset(12f, 17f))
            }) {
                strokePath(HardHatCrown, tint)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2f, 15f),
                    size = Size(20f, 4f),
                    cornerRadius = CornerRadius(1f, 1f),
                    style = GridStroke,
                )
            }
        }
    }
}

private val HardHatCrown by lazy {
    svgPath("M10 10V5a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1v5M14 6a6 6 0 0 1 6 6v3M4 15v-3a6 6 0 0 1 6-6")
}

/** lucide-users: 1.6s the person behind leans out and back while the front one nods. */
@Composable
fun LucideUsersIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val backDx = 1.2f * swing(p, 0f, 0.5f)
        val headDy = -1.3f * swing(p, 0.2f, 0.6f)
        onGrid {
            withTransform({ translate(left = backDx) }) { strokePath(UsersBack, tint) }
            strokePath(UsersFront, tint)
            drawCircle(color = tint, radius = 4f, center = Offset(9f, 7f + headDy), style = GridStroke)
        }
    }
}

private val UsersFront by lazy { svgPath("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2") }
private val UsersBack by lazy { svgPath("M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75") }

/** lucide-pencil: 1.4s writes a quick scribble about its tip. */
@Composable
fun LucidePencilIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val t = seg(p, 0f, 0.65f)
        val envelope = sin(PI.toFloat() * t)
        val wave = sin(2f * PI.toFloat() * 3f * t)
        val dx = 1.2f * wave * envelope
        val dy = 0.6f * sin(2f * PI.toFloat() * 6f * t) * envelope
        val deg = 4f * wave * envelope
        onGrid {
            withTransform({
                translate(left = dx, top = dy)
                rotate(degrees = deg, pivot = Offset(2.5f, 21.5f))
            }) {
                strokePath(PencilBody, tint)
                gridLine(tint, 15f, 5f, 19f, 9f)
            }
        }
    }
}

private val PencilBody by lazy {
    svgPath(
        "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622" +
            "l4.353-1.32a2 2 0 0 0 .83-.497z",
    )
}

/** lucide-file-text: 1.8s the lines of text write themselves in, top to bottom. */
@Composable
fun LucideFileTextIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        onGrid {
            strokePath(FileBody, tint)
            strokePath(FileFold, tint)
            listOf(9f to 2f, 13f to 8f, 17f to 8f).forEachIndexed { i, (y, length) ->
                val grow = if (p >= 1f) 1f else easeOut(seg(p, 0.1f + i * 0.17f, 0.4f + i * 0.17f))
                if (grow > 0.01f) gridLine(tint, 8f, y, 8f + length * grow, y)
            }
        }
    }
}

private val FileBody by lazy { svgPath("M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z") }
private val FileFold by lazy { svgPath("M14 2v4a2 2 0 0 0 2 2h4") }

/** lucide-list-checks: 1.8s the two ticks draw in, one after the other. */
@Composable
fun LucideListChecksIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        onGrid {
            drawPathProgress(ListCheckTop, easeOut(seg(p, 0.05f, 0.35f)), tint, GridStroke)
            drawPathProgress(ListCheckBottom, easeOut(seg(p, 0.35f, 0.65f)), tint, GridStroke)
            gridLine(tint, 13f, 6f, 21f, 6f)
            gridLine(tint, 13f, 12f, 21f, 12f)
            gridLine(tint, 13f, 18f, 21f, 18f)
        }
    }
}

private val ListCheckTop by lazy { svgPath("m3 7 2 2 4-4") }
private val ListCheckBottom by lazy { svgPath("m3 17 2 2 4-4") }

/** lucide-network: 1.8s the top node pulses, the links run down to the others, and they pop. */
@Composable
fun LucideNetworkIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val top = 1f + 0.12f * swing(p, 0f, 0.2f)
        val stem = if (p >= 1f) 1f else easeOut(seg(p, 0.05f, 0.25f))
        val branches = if (p >= 1f) 1f else easeOut(seg(p, 0.25f, 0.55f))
        val bottom = 1f + 0.15f * swing(p, 0.5f, 0.8f)
        onGrid {
            fun node(x: Float, y: Float, scale: Float) = withTransform({
                scale(scaleX = scale, scaleY = scale, pivot = Offset(x + 3f, y + 3f))
            }) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(x, y),
                    size = Size(6f, 6f),
                    cornerRadius = CornerRadius(1f, 1f),
                    style = GridStroke,
                )
            }
            node(9f, 2f, top)
            node(2f, 16f, bottom)
            node(16f, 16f, bottom)
            if (stem > 0.01f) gridLine(tint, 12f, 8f, 12f, 8f + 4f * stem)
            drawPathProgress(NetworkLeft, branches, tint, GridStroke)
            drawPathProgress(NetworkRight, branches, tint, GridStroke)
        }
    }
}

private val NetworkLeft by lazy { svgPath("M12 12H6a1 1 0 0 0-1 1v3") }
private val NetworkRight by lazy { svgPath("M12 12h6a1 1 0 0 1 1 1v3") }

/** lucide-flag: 2s one wave runs along the cloth, from the pole to the tip. */
@Composable
fun LucideFlagIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(2000, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val phase = -2f * PI.toFloat() * easeInOut(seg(p, 0f, 0.85f))
        onGrid { strokePath(flagPath(phase), tint) }
    }
}

/** The classic Lucide flag (pole x=4, cloth y 3..15, x 4..20), its edges a sine wave at [phase]. */
private fun flagPath(phase: Float): Path {
    fun wave(x: Float) = sin(PI.toFloat() * (x - 4f) / 8f + phase) - sin(phase)
    val steps = 16
    return Path().apply {
        moveTo(4f, 22f)
        lineTo(4f, 3f)
        for (i in 1..steps) {
            val x = 4f + 16f * i / steps
            lineTo(x, 3f - wave(x))
        }
        lineTo(20f, 15f)
        for (i in steps - 1 downTo 0) {
            val x = 4f + 16f * i / steps
            lineTo(x, 15f - wave(x))
        }
    }
}

/** lucide-info: 1.4s the dot of the i bounces. */
@Composable
fun LucideInfoIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dy = when {
            p < 0.20f -> lerp(0f, -2.5f, easeOut(seg(p, 0f, 0.20f)))
            p < 0.40f -> lerp(-2.5f, 0f, easeIn(seg(p, 0.20f, 0.40f)))
            p < 0.50f -> lerp(0f, -0.7f, easeOut(seg(p, 0.40f, 0.50f)))
            p < 0.60f -> lerp(-0.7f, 0f, easeIn(seg(p, 0.50f, 0.60f)))
            else -> 0f
        }
        onGrid {
            drawCircle(color = tint, radius = 10f, center = Offset(12f, 12f), style = GridStroke)
            gridLine(tint, 12f, 16f, 12f, 12f)
            drawCircle(color = tint, radius = 0.85f, center = Offset(12f, 8f + dy))
        }
    }
}

/** lucide-external-link: 1.2s the arrow pops out of its box and back, twice. */
@Composable
fun LucideExternalLinkIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1200, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val d = 1.8f * swing(p, 0f, 0.45f) + 0.6f * swing(p, 0.45f, 0.7f)
        onGrid {
            strokePath(ExternalBox, tint)
            withTransform({ translate(left = d, top = -d) }) { strokePath(ExternalArrow, tint) }
        }
    }
}

private val ExternalBox by lazy { svgPath("M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6") }
private val ExternalArrow by lazy { svgPath("M15 3h6v6M10 14 21 3") }

/** lucide-reply: 1.4s the arrow pulls back, twice. */
@Composable
fun LucideReplyIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dx = -1.8f * swing(p, 0f, 0.4f) - 0.6f * swing(p, 0.4f, 0.65f)
        onGrid {
            withTransform({ translate(left = dx) }) {
                strokePath(ReplyTail, tint)
                strokePath(ReplyHead, tint)
            }
        }
    }
}

private val ReplyTail by lazy { svgPath("M20 18v-2a4 4 0 0 0-4-4H4") }
private val ReplyHead by lazy { svgPath("m9 17-5-5 5-5") }

/** lucide-briefcase: 1.6s picked up by the handle: lifts, swings and sets down. */
@Composable
fun LucideBriefcaseIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val lift = -1.5f * swing(p, 0f, 0.5f)
        val tilt = when {
            p < 0.25f -> lerp(0f, -4f, easeOut(seg(p, 0f, 0.25f)))
            p < 0.50f -> lerp(-4f, 3f, easeInOut(seg(p, 0.25f, 0.50f)))
            p < 0.70f -> lerp(3f, 0f, easeOut(seg(p, 0.50f, 0.70f)))
            else -> 0f
        }
        onGrid {
            withTransform({
                translate(top = lift)
                rotate(degrees = tilt, pivot = Offset(12f, 2f))
            }) {
                strokePath(BriefcaseHandle, tint)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(2f, 6f),
                    size = Size(20f, 14f),
                    cornerRadius = CornerRadius(2f, 2f),
                    style = GridStroke,
                )
            }
        }
    }
}

private val BriefcaseHandle by lazy { svgPath("M16 20V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16") }

/** lucide-map-pin: 1.6s the pin hops and lands with a little squash. */
@Composable
fun LucideMapPinIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dy = when {
            p < 0.30f -> lerp(0f, -2.5f, easeOut(seg(p, 0f, 0.30f)))
            p < 0.50f -> lerp(-2.5f, 0f, easeIn(seg(p, 0.30f, 0.50f)))
            else -> 0f
        }
        val squash = swing(p, 0.5f, 0.75f)
        onGrid {
            withTransform({
                translate(top = dy)
                scale(scaleX = 1f + 0.08f * squash, scaleY = 1f - 0.1f * squash, pivot = Offset(12f, 22f))
            }) {
                strokePath(MapPinBody, tint)
                drawCircle(color = tint, radius = 3f, center = Offset(12f, 10f), style = GridStroke)
            }
        }
    }
}

private val MapPinBody by lazy {
    svgPath("M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0")
}

/** lucide-trash-2: 1.4s the lid lifts on its right hinge and drops shut. */
@Composable
fun LucideTrashIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val open = when {
            p < 0.30f -> lerp(0f, 10f, easeOut(seg(p, 0f, 0.30f)))
            p < 0.50f -> lerp(10f, -2f, easeInOut(seg(p, 0.30f, 0.50f)))
            p < 0.62f -> lerp(-2f, 0f, easeOut(seg(p, 0.50f, 0.62f)))
            else -> 0f
        }
        val lift = -0.6f * swing(p, 0f, 0.5f)
        onGrid {
            strokePath(TrashCan, tint)
            gridLine(tint, 10f, 11f, 10f, 17f)
            gridLine(tint, 14f, 11f, 14f, 17f)
            withTransform({
                translate(top = lift)
                rotate(degrees = open, pivot = Offset(20f, 6f))
            }) {
                strokePath(TrashLid, tint)
            }
        }
    }
}

private val TrashCan by lazy { svgPath("M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6") }
private val TrashLid by lazy { svgPath("M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2") }

/** lucide-book-open: 1.8s a page turns from right to left. */
@Composable
fun LucideBookOpenIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val t = easeInOut(seg(p, 0.1f, 0.75f))
        onGrid {
            strokePath(BookOpen, tint)
            if (t > 0.001f && t < 0.999f) {
                val turn = cos(PI.toFloat() * t)
                val sx = if (turn < 0f) minOf(turn, -0.08f) else maxOf(turn, 0.08f)
                val lift = -1.2f * sin(PI.toFloat() * t)
                withTransform({
                    translate(top = lift)
                    scale(scaleX = sx, scaleY = 1f, pivot = Offset(12f, 12f))
                }) {
                    strokePath(BookPage, tint)
                }
            }
        }
    }
}

private val BookOpen by lazy {
    svgPath(
        "M12 7v14M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13" +
            "a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
    )
}
private val BookPage by lazy { svgPath("M12 7a4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3") }

/** lucide-history: 1.6s the hands wind back a full turn while the arrow pulls back. */
@Composable
fun LucideHistoryIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val hands = -360f * easeInOut(seg(p, 0f, 0.7f))
        val arc = -18f * swing(p, 0f, 0.6f)
        onGrid {
            withTransform({ rotate(degrees = arc, pivot = Offset(12f, 12f)) }) { strokePath(HistoryArc, tint) }
            withTransform({ rotate(degrees = hands, pivot = Offset(12f, 12f)) }) { strokePath(HistoryHands, tint) }
        }
    }
}

private val HistoryArc by lazy { svgPath("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5") }
private val HistoryHands by lazy { svgPath("M12 7v5l4 2") }

/** lucide-link: 1.4s the two links pull apart and snap back together. */
@Composable
fun LucideLinkIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val d = when {
            p < 0.25f -> lerp(0f, 1.4f, easeOut(seg(p, 0f, 0.25f)))
            p < 0.45f -> lerp(1.4f, -0.35f, easeInOut(seg(p, 0.25f, 0.45f)))
            p < 0.60f -> lerp(-0.35f, 0f, easeOut(seg(p, 0.45f, 0.60f)))
            else -> 0f
        }
        onGrid {
            withTransform({ translate(left = d, top = -d) }) { strokePath(LinkUpper, tint) }
            withTransform({ translate(left = -d, top = d) }) { strokePath(LinkLower, tint) }
        }
    }
}

private val LinkUpper by lazy { svgPath("M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71") }
private val LinkLower by lazy { svgPath("M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71") }

/** lucide-sparkles: 1.8s the star twists and swells; the two small sparkles twinkle in turn. */
@Composable
fun LucideSparklesIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val star = when {
            p < 0.25f -> lerp(1f, 0.8f, easeOut(seg(p, 0f, 0.25f)))
            p < 0.50f -> lerp(0.8f, 1.1f, easeInOut(seg(p, 0.25f, 0.50f)))
            p < 0.65f -> lerp(1.1f, 1f, easeOut(seg(p, 0.50f, 0.65f)))
            else -> 1f
        }
        val twist = 12f * swing(p, 0f, 0.6f)
        fun twinkle(start: Float): Float {
            val t = seg(p, start, start + 0.4f)
            return when {
                t < 0.3f -> lerp(1f, 0f, easeIn(t / 0.3f))
                t < 0.75f -> lerp(0f, 1.25f, easeOut((t - 0.3f) / 0.45f))
                else -> lerp(1.25f, 1f, easeInOut((t - 0.75f) / 0.25f))
            }
        }
        val big = twinkle(0.15f)
        val small = twinkle(0.3f)
        onGrid {
            withTransform({
                rotate(degrees = twist, pivot = Offset(12f, 12f))
                scale(scaleX = star, scaleY = star, pivot = Offset(12f, 12f))
            }) {
                strokePath(SparkleStar, tint)
            }
            if (big > 0.02f) {
                gridLine(tint, 20f, 5f - 2f * big, 20f, 5f + 2f * big)
                gridLine(tint, 20f - 2f * big, 5f, 20f + 2f * big, 5f)
            }
            if (small > 0.02f) {
                gridLine(tint, 4f, 18f - small, 4f, 18f + small)
                gridLine(tint, 4f - small, 18f, 4f + small, 18f)
            }
        }
    }
}

private val SparkleStar by lazy {
    svgPath(
        "M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5" +
            "l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964" +
            "L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z",
    )
}

/** lucide-log-out: 1.4s the arrow steps out of the door, twice. */
@Composable
fun LucideLogOutIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1400, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val dx = 2f * swing(p, 0f, 0.45f) + 0.8f * swing(p, 0.45f, 0.7f)
        onGrid {
            strokePath(LogOutDoor, tint)
            withTransform({ translate(left = dx) }) { strokePath(LogOutArrow, tint) }
        }
    }
}

private val LogOutDoor by lazy { svgPath("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4") }
private val LogOutArrow by lazy { svgPath("m16 17 5-5-5-5M21 12H9") }

/** lucide-image-off: 1.6s the slash draws across the picture. */
@Composable
fun LucideImageOffIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        onGrid {
            strokePath(ImageOffParts, tint)
            drawPathProgress(ImageOffSlash, easeOut(seg(p, 0.1f, 0.5f)), tint, GridStroke)
        }
    }
}

private val ImageOffParts by lazy {
    svgPath(
        "M10.41 10.41a2 2 0 1 1-2.83-2.83M13.5 13.5 6 21M18 12l3 3" +
            "M3.59 3.59A1.99 1.99 0 0 0 3 5v14a2 2 0 0 0 2 2h14c.55 0 1.052-.22 1.41-.59M21 15V5a2 2 0 0 0-2-2H9",
    )
}
private val ImageOffSlash by lazy { svgPath("M2 2l20 20") }

// ---------------------------------------------------------------------------------------------
// One name for every animated icon, so components can take one as a value.
// ---------------------------------------------------------------------------------------------

/** Every animated icon in Kept. Components take one of these the way they would an ImageVector. */
/** lucide-newspaper: 1.8s the picture box draws in, then the lines of the story write themselves. */
@Composable
fun LucideNewspaperIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1800, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        onGrid {
            strokePath(NewspaperBody, tint)
            drawPathProgress(NewspaperPicture, if (p >= 1f) 1f else easeOut(seg(p, 0.05f, 0.4f)), tint, GridStroke)
            listOf(14f to 8f, 18f to 5f).forEachIndexed { i, (y, length) ->
                val grow = if (p >= 1f) 1f else easeOut(seg(p, 0.4f + i * 0.2f, 0.7f + i * 0.2f))
                if (grow > 0.01f) gridLine(tint, 10f, y, 10f + length * grow, y)
            }
        }
    }
}

private val NewspaperBody by lazy {
    svgPath("M4 22h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-2 2Zm0 0a2 2 0 0 1-2-2v-9c0-1.1.9-2 2-2h2")
}
private val NewspaperPicture by lazy { svgPath("M10 6h8v4h-8V6Z") }

/** lucide-messages-square: 1.6s one bubble pops, then the answer slides in beside it. */
@Composable
fun LucideMessagesIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    val p = rememberIconPhase(1600, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    Canvas(modifier = modifier) {
        val pop = 1f + 0.14f * swing(p, 0f, 0.35f)
        val answer = if (p >= 1f) 1f else easeOut(seg(p, 0.3f, 0.7f))
        onGrid {
            // Inside onGrid, units are the 24-unit icon grid.
            withTransform({ scale(scaleX = pop, scaleY = pop, pivot = Offset(8f, 8f)) }) {
                strokePath(MessageFirst, tint)
            }
            if (answer > 0.01f) {
                withTransform({ translate(left = (1f - answer) * 3f, top = (1f - answer) * 2f) }) {
                    drawPathProgress(MessageSecond, answer, tint, GridStroke)
                }
            }
        }
    }
}

private val MessageFirst by lazy { svgPath("M14 9a2 2 0 0 1-2 2H6l-4 4V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2z") }
private val MessageSecond by lazy { svgPath("M18 9h2a2 2 0 0 1 2 2v11l-4-4h-6a2 2 0 0 1-2-2v-1") }

enum class KeptIcon {
    ARCHIVE, ARROW_RIGHT, BANKNOTE, BOOK_OPEN, BOOKMARK, BRIEFCASE, CHECK, CIRCLE_PLAY, DICE, ELLIPSIS,
    EXTERNAL_LINK, EYE, FILE_TEXT, FLAG, GAVEL, GLOBE, HARD_HAT, HISTORY, HOUSE, IMAGE, IMAGE_OFF, INFO,
    LANDMARK, LINK, LIST_CHECKS, LOG_OUT, MAP_PIN, MEGAPHONE, MESSAGES, NETWORK, NEWSPAPER, PENCIL, PLUS, REPLY,
    SCALE, SEARCH,
    SHARE, SHIELD_CHECK, SLIDERS, SPARKLES, TRASH, USER, USERS,
}

/**
 * Draws [icon]. It plays once when [trigger] goes up (tap to play), once when it first appears if
 * [playOnAppear], or forever if [loop]; otherwise it rests. Reduced motion always rests.
 */
@Composable
fun KeptAnimatedIcon(
    icon: KeptIcon,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp),
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
) {
    when (icon) {
        KeptIcon.ARCHIVE -> LucideArchiveIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.ARROW_RIGHT -> LucideArrowRightIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.BANKNOTE -> LucideBanknoteIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.BOOK_OPEN -> LucideBookOpenIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.BOOKMARK -> LucideBookmarkIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.BRIEFCASE -> LucideBriefcaseIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.CHECK -> LucideCheckIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.CIRCLE_PLAY -> LucideCirclePlayIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.DICE -> LucideDiceIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.ELLIPSIS -> LucideEllipsisIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.EXTERNAL_LINK -> LucideExternalLinkIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.EYE -> LucideEyeIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.FILE_TEXT -> LucideFileTextIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.FLAG -> LucideFlagIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.GAVEL -> LucideGavelIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.GLOBE -> LucideGlobeIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.HARD_HAT -> LucideHardHatIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.HISTORY -> LucideHistoryIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.HOUSE -> LucideHouseIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.IMAGE -> LucideImageIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.IMAGE_OFF -> LucideImageOffIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.INFO -> LucideInfoIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.LANDMARK -> LucideLandmarkIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.LINK -> LucideLinkIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.LIST_CHECKS -> LucideListChecksIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.LOG_OUT -> LucideLogOutIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.MAP_PIN -> LucideMapPinIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.MEGAPHONE -> LucideMegaphoneIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.MESSAGES -> LucideMessagesIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.NETWORK -> LucideNetworkIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.NEWSPAPER -> LucideNewspaperIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.PENCIL -> LucidePencilIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.PLUS -> LucidePlusIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.REPLY -> LucideReplyIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SCALE -> LucideScaleIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SEARCH -> LucideSearchIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SHARE -> LucideShareIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SHIELD_CHECK -> LucideShieldCheckIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SLIDERS -> LucideSlidersIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.SPARKLES -> LucideSparklesIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.TRASH -> LucideTrashIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.USER -> LucideUserIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
        KeptIcon.USERS -> LucideUsersIcon(tint = tint, modifier = modifier, loop = loop, trigger = trigger, playOnAppear = playOnAppear)
    }
}
