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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
@Composable
private fun rememberIconPhase(
    durationMs: Int,
    loop: Boolean = false,
    trigger: Int = 0,
    playOnAppear: Boolean = false,
): Float {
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
