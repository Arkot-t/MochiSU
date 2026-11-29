package io.github.cat323.bakasu.ui.component.anime

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Expressions of the MochiSU mascots: Mochi (any phone), Hoshi (Samsung edition) and Kitsune (SuSFS edition). */
enum class MascotMood {
    /** Root is working. */
    HAPPY,

    /** Not installed yet: waiting to be woken up. */
    SLEEPY,

    /** Something is wrong (unsupported kernel, root denied, ...). */
    SAD,

    /** Shown for a moment after being tapped. */
    LOVE,
}

/** Colours and accessory of one mascot: Mochi (common edition) and Hoshi (the Samsung edition: a lavender cat with a star). */
private data class MascotSkin(
    val fur: Color,
    val outline: Color,
    val innerEar: Color,
    val eyeDark: Color,
    /** When set, replaces the palette accent in the eyes. */
    val iris: Color?,
    /** Draws a star clip instead of the sakura clip. */
    val star: Boolean,
    /** Kitsune: cream muzzle and a ninja headband, no clip. */
    val fox: Boolean = false,
)

private val MochiSkin = MascotSkin(
    fur = Color(0xFFFFF7EA), outline = Color(0xFF4A3442), innerEar = Color(0xFFFFC4D3),
    eyeDark = Color(0xFF34202F), iris = null, star = false,
)
private val KitsuneSkin = MascotSkin(
    fur = Color(0xFFF4A259), outline = Color(0xFFB4642A), innerEar = Color(0xFF3A2A35),
    eyeDark = Color(0xFF2B2540), iris = null, star = false, fox = true,
)
private val HoshiSkin = MascotSkin(
    fur = Color(0xFFCDBDFB), outline = Color(0xFF5A4A9C), innerEar = Color(0xFFFFC4D3),
    eyeDark = Color(0xFF2B2540), iris = null, star = true,
)

private val Blush = Color(0xFFFF8FB5)
private val InnerEar = Color(0xFFFFC2D6)
private val Tear = Color(0xFF8CCBFF)
private val FlowerCenter = Color(0xFFFFD66B)

/**
 * Baka-neko: a kawaii cat drawn entirely with Canvas paths (no bitmap assets),
 * so it scales to any size and recolors its accents with the active palette.
 * It blinks, bobs gently and shows heart eyes when tapped.
 */
@Composable
fun BakaMascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    animate: Boolean = true,
    /** "mochi", "hoshi" or "kitsune"; defaults to the edition this APK was built as. */
    edition: String = io.github.cat323.bakasu.BuildConfig.EDITION,
    onClick: (() -> Unit)? = null,
) {
    val skin = when (edition) {
        "hoshi" -> HoshiSkin
        "kitsune" -> KitsuneSkin
        else -> MochiSkin
    }
    val haptic = LocalHapticFeedback.current
    var tapCount by remember { mutableIntStateOf(0) }
    var showLove by remember { mutableStateOf(false) }
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            showLove = true
            delay(1200)
            showLove = false
        }
    }

    // Blink: eyes close for a short moment every few seconds
    var blinkTarget by remember { mutableFloatStateOf(1f) }
    if (animate) {
        LaunchedEffect(Unit) {
            val rnd = Random(System.nanoTime())
            while (true) {
                delay(2400L + rnd.nextLong(2600L))
                blinkTarget = 0.1f
                delay(120)
                blinkTarget = 1f
            }
        }
    }

    // Blink: ease-out so the lids move fast at the start (feels responsive), 90 ms
    val blink by animateFloatAsState(
        targetValue = blinkTarget,
        animationSpec = tween(90, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
        label = "blink"
    )
    // No idle bobbing: the mascot is on screen every time the app opens, so only motion with a purpose
    // stays (the blink, the "zz" of the sleepy state and the reaction to a tap).
    val phase = if (animate && mood == MascotMood.SLEEPY) sleepPhase() else 0f
    val shownMood = if (showLove) MascotMood.LOVE else mood

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
        label = "press"
    )
    val clickModifier = if (onClick != null) {
        Modifier.graphicsLayer { scaleX = pressScale; scaleY = pressScale }.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            tapCount++
            onClick()
        }
    } else Modifier

    Canvas(modifier.then(clickModifier)) {
        val unit = size.minDimension / 100f
        translate(
            left = (size.width - 100f * unit) / 2f,
            top = (size.height - 100f * unit) / 2f
        ) {
            scale(unit, unit, pivot = Offset.Zero) {
                drawMascot(shownMood, accent, blink, phase, skin)
            }
        }
    }
}

private fun mirror(x: Float) = 100f - x

private fun earPath(inner: Boolean, right: Boolean): Path {
    fun x(v: Float) = if (right) mirror(v) else v
    return Path().apply {
        if (!inner) {
            moveTo(x(15f), 47f)
            quadraticTo(x(18f), 22f, x(26f), 10f)
            quadraticTo(x(30.5f), 5.5f, x(34.5f), 10.5f)
            quadraticTo(x(42f), 19f, x(48f), 31f)
        } else {
            moveTo(x(22.5f), 39f)
            quadraticTo(x(24.5f), 24f, x(28.5f), 17f)
            quadraticTo(x(30.5f), 15f, x(32.5f), 17.5f)
            quadraticTo(x(37f), 23.5f, x(41f), 31f)
        }
        close()
    }
}

internal fun heartPath(cx: Float, cy: Float, r: Float) = Path().apply {
    moveTo(cx, cy + r * 0.95f)
    cubicTo(cx - r * 1.7f, cy - r * 0.15f, cx - r * 0.7f, cy - r * 1.45f, cx, cy - r * 0.45f)
    cubicTo(cx + r * 0.7f, cy - r * 1.45f, cx + r * 1.7f, cy - r * 0.15f, cx, cy + r * 0.95f)
    close()
}

private fun petal(size: Float): Path {
    val w = size * 0.5f
    val h = size * 0.5f
    return Path().apply {
        moveTo(0f, h)
        cubicTo(w * 1.15f, h * 0.35f, w * 1.05f, -h * 0.85f, w * 0.42f, -h)
        quadraticTo(w * 0.14f, -h * 1.02f, 0f, -h * 0.68f)
        quadraticTo(-w * 0.14f, -h * 1.02f, -w * 0.42f, -h)
        cubicTo(-w * 1.05f, -h * 0.85f, -w * 1.15f, h * 0.35f, 0f, h)
        close()
    }
}

private fun DrawScope.drawMascot(mood: MascotMood, accent: Color, blink: Float, phase: Float, skin: MascotSkin) {
    val outline = Stroke(width = 2.6f, cap = StrokeCap.Round)
    val thin = Stroke(width = 1.8f, cap = StrokeCap.Round)

    // Ears (drawn first so the head covers their base)
    for (right in listOf(false, true)) {
        val ear = earPath(inner = false, right = right)
        drawPath(ear, skin.fur)
        drawPath(ear, skin.outline, style = outline)
        drawPath(earPath(inner = true, right = right), skin.innerEar)
    }

    // Head
    val headTopLeft = Offset(12f, 26f)
    val headSize = Size(76f, 64f)
    drawOval(skin.fur, headTopLeft, headSize)
    drawOval(skin.outline, headTopLeft, headSize, style = outline)

    if (skin.fox) {
        // Cream muzzle and a ninja headband
        val muzzle = Path().apply {
            moveTo(12.6f, 60f)
            quadraticTo(30f, 88f, 50f, 89f)
            quadraticTo(70f, 88f, 87.4f, 60f)
            quadraticTo(70f, 66f, 50f, 64f)
            quadraticTo(30f, 66f, 12.6f, 60f)
            close()
        }
        drawPath(muzzle, Color(0xFFFFF4E3))
        drawPath(muzzle, skin.outline, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
        drawRoundRect(Color(0xFF3A3A5E), Offset(13.5f, 38f), Size(73f, 8.5f), androidx.compose.ui.geometry.CornerRadius(3f, 3f))
        drawRoundRect(Color(0xFFC9C3E6), Offset(42.5f, 35f), Size(15f, 14.5f), androidx.compose.ui.geometry.CornerRadius(3f, 3f))
        drawRoundRect(Color(0xFF26264A), Offset(42.5f, 35f), Size(15f, 14.5f), androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = Stroke(width = 1.2f))
    }

    // Accessory on the right ear: sakura clip (Mochi, tinted with the palette accent) or a star clip (Hoshi, Samsung edition)
    translate(70f, 31f) {
        if (skin.fox) {
            // the fox wears the headband instead of a clip
        } else if (skin.star) {
            drawPath(starPath(5.2f), FlowerCenter)
            drawPath(starPath(5.2f), skin.outline, style = Stroke(width = 1f, cap = StrokeCap.Round))
        } else {
            val p = petal(7.5f)
            for (i in 0 until 5) {
                rotate(i * 72f + 8f, pivot = Offset.Zero) {
                    translate(0f, -3.6f) { drawPath(p, accent) }
                }
            }
            drawCircle(FlowerCenter, radius = 1.6f, center = Offset.Zero)
        }
    }

    // Blush
    drawOval(Blush.copy(alpha = 0.55f), Offset(21f, 66f), Size(12f, 6.5f))
    drawOval(Blush.copy(alpha = 0.55f), Offset(67f, 66f), Size(12f, 6.5f))

    // Whiskers
    for (right in listOf(false, true)) {
        fun x(v: Float) = if (right) mirror(v) else v
        drawLine(skin.outline.copy(alpha = 0.6f), Offset(x(9f), 61f), Offset(x(21f), 63.5f), 1.4f, StrokeCap.Round)
        drawLine(skin.outline.copy(alpha = 0.6f), Offset(x(9f), 69f), Offset(x(21f), 67.5f), 1.4f, StrokeCap.Round)
    }

    // Eyes
    val leftEye = Offset(36f, 57f)
    val rightEye = Offset(64f, 57f)
    when (mood) {
        MascotMood.HAPPY -> {
            for (c in listOf(leftEye, rightEye)) drawAnimeEye(c, skin.iris ?: accent, blink, skin)
        }

        MascotMood.LOVE -> {
            for (c in listOf(leftEye, rightEye)) drawPath(heartPath(c.x, c.y, 6.5f), accent)
        }

        MascotMood.SLEEPY -> {
            for (c in listOf(leftEye, rightEye)) {
                val closed = Path().apply {
                    moveTo(c.x - 6f, c.y)
                    quadraticTo(c.x, c.y + 5f, c.x + 6f, c.y)
                }
                drawPath(closed, skin.eyeDark, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
            }
            // Floating "z z"
            val float = phase * 6f
            drawZ(Offset(80f, 18f - float * 0.5f), 6f, (1f - phase).coerceIn(0.2f, 1f), skin)
            drawZ(Offset(88f, 8f - float * 0.3f), 4f, phase.coerceIn(0.2f, 1f), skin)
        }

        MascotMood.SAD -> {
            for (c in listOf(leftEye, rightEye)) drawAnimeEye(c, skin.iris ?: accent, blink * 0.8f, skin, small = true)
            // Worried brows (inner ends raised)
            drawLine(skin.eyeDark, Offset(29f, 47.5f), Offset(40f, 45f), 2f, StrokeCap.Round)
            drawLine(skin.eyeDark, Offset(60f, 45f), Offset(71f, 47.5f), 2f, StrokeCap.Round)
            // A tear
            val tear = Path().apply {
                moveTo(30f, 63f)
                quadraticTo(27f, 69f, 30f, 70.5f)
                quadraticTo(33f, 69f, 30f, 63f)
                close()
            }
            drawPath(tear, Tear)
        }
    }

    // Nose
    val nose = Path().apply {
        moveTo(48.2f, 63.2f)
        lineTo(51.8f, 63.2f)
        lineTo(50f, 65.4f)
        close()
    }
    drawPath(nose, Blush)

    // Mouth
    when (mood) {
        MascotMood.SAD -> {
            val frown = Path().apply {
                moveTo(45f, 71f)
                quadraticTo(50f, 67f, 55f, 71f)
            }
            drawPath(frown, skin.outline, style = thin)
        }

        MascotMood.LOVE -> {
            // Little open smile
            val smile = Path().apply {
                moveTo(45.5f, 67f)
                quadraticTo(50f, 74f, 54.5f, 67f)
                close()
            }
            drawPath(smile, Color(0xFFE86A8E))
            drawPath(smile, skin.outline, style = thin)
        }

        else -> {
            // Cat "ω" mouth
            val omega = Path().apply {
                moveTo(44.5f, 66.5f)
                quadraticTo(47.2f, 71f, 50f, 67f)
                quadraticTo(52.8f, 71f, 55.5f, 66.5f)
            }
            drawPath(omega, if (skin.star) Color(0xFFE9E4FF) else skin.outline, style = thin)
        }
    }
}

private fun DrawScope.drawAnimeEye(center: Offset, accent: Color, blink: Float, skin: MascotSkin, small: Boolean = false) {
    val rx = if (small) 5.4f else 6.6f
    val ry = (if (small) 7f else 8.8f) * blink
    if (blink < 0.3f) {
        // Closed: a soft line
        drawLine(skin.eyeDark, Offset(center.x - rx, center.y), Offset(center.x + rx, center.y), 2.4f, StrokeCap.Round)
        return
    }
    val topLeft = Offset(center.x - rx, center.y - ry)
    val size = Size(rx * 2, ry * 2)
    // Dark top fading into the palette color at the bottom, like anime irises
    drawOval(
        Brush.verticalGradient(
            listOf(skin.eyeDark, skin.eyeDark, accent.copy(alpha = 0.95f)),
            startY = topLeft.y,
            endY = topLeft.y + size.height
        ),
        topLeft,
        size
    )
    // Highlights
    drawCircle(Color.White, radius = rx * 0.38f, center = Offset(center.x - rx * 0.3f, center.y - ry * 0.38f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = rx * 0.18f, center = Offset(center.x + rx * 0.35f, center.y + ry * 0.3f))
}

private fun DrawScope.drawZ(origin: Offset, s: Float, alpha: Float, skin: MascotSkin) {
    val z = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + s, origin.y)
        lineTo(origin.x, origin.y + s)
        lineTo(origin.x + s, origin.y + s)
    }
    drawPath(z, skin.outline.copy(alpha = alpha), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
}

private fun starPath(r: Float) = Path().apply {
    for (i in 0 until 10) {
        val ang = -Math.PI / 2 + i * Math.PI / 5
        val rad = if (i % 2 == 0) r else r * 0.46f
        val x = (rad * kotlin.math.cos(ang)).toFloat()
        val y = (rad * kotlin.math.sin(ang)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** 0..1 loop for the "zz" of the sleepy state. Only created while the mascot is sleepy. */
@Composable
private fun sleepPhase(): Float {
    val transition = rememberInfiniteTransition(label = "sleep")
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sleepPhase"
    )
    return value
}
