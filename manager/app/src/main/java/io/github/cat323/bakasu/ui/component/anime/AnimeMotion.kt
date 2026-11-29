package io.github.cat323.bakasu.ui.component.anime

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** False when the user turned animations off in the system developer/accessibility settings. */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) > 0f
    }
}

/**
 * Cards float up and fade in one after another the first time the screen is shown.
 * [index] is the position in the list: each step waits a little longer.
 */
@Composable
fun Staggered(index: Int, content: @Composable () -> Unit) {
    val enabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enabled && progress.value < 1f) {
            // steps shrink with the position (0, 110, 155, 190, 220 ms...): a uniform delay moves like a metronome
            delay((110 * kotlin.math.sqrt(index.toDouble())).toLong())
            progress.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
        }
    }
    Box(
        Modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * 32.dp.toPx()
            val s = 0.94f + 0.06f * p
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * A gradient that slowly drifts back and forth, like light moving across the card.
 * The animated value is only read while drawing, so it never recomposes the card.
 */
@Composable
fun Modifier.flowingGradient(colors: List<Color>): Modifier {
    if (!rememberAnimationsEnabled()) {
        return this.drawBehind { drawRect(Brush.linearGradient(colors)) }
    }
    val transition = rememberInfiniteTransition(label = "flowingGradient")
    val t = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse),
        label = "flowingGradientT"
    )
    return this.drawBehind {
        val shift = t.value * size.width * 0.8f
        drawRect(
            Brush.linearGradient(
                colors = colors,
                start = Offset(-shift, 0f),
                end = Offset(size.width * 1.1f - shift, size.height),
                tileMode = TileMode.Mirror
            )
        )
    }
}

/** Soft blinking for decorative sparkles. */
@Composable
fun Modifier.twinkle(periodMillis: Int = 1600): Modifier {
    if (!rememberAnimationsEnabled()) return this
    val transition = rememberInfiniteTransition(label = "twinkle")
    val t = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "twinkleT"
    )
    return this.graphicsLayer {
        alpha = t.value
        val s = 0.85f + 0.15f * t.value
        scaleX = s
        scaleY = s
    }
}

/**
 * A little explosion of hearts. Every time [trigger] changes (e.g. the mascot is
 * tapped) the hearts fly out from the center and fade away. Draws outside its
 * own bounds on purpose, so give it the size of the thing it bursts from.
 */
@Composable
fun HeartBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(Color.White, Color(0xFFFF8FB5), Color(0xFFFFD1E3)),
) {
    val enabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0 && enabled) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val count = 10
        val unit = 1.dp.toPx()
        for (i in 0 until count) {
            // spread around the circle with a bit of jitter, biased upwards
            val angle = (i / count.toFloat()) * 2f * PI.toFloat() + sin(i * 1.7f) * 0.3f
            val distance = (20f + 62f * p) * unit
            val rise = 18f * unit * p
            val x = center.x + cos(angle) * distance
            val y = center.y + sin(angle) * distance - rise
            val radius = (5f + 3f * (i % 3)) * unit * (1f - 0.35f * p)
            val alpha = (1f - p) * (if (p < 0.15f) p / 0.15f else 1f)
            drawPath(heartPath(x, y, radius), colors[i % colors.size].copy(alpha = alpha))
        }
    }
}

private val PressEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * A clickable that shrinks to 97% while the finger is down (120 ms, ease-out) and springs back on release: a card or
 * button has to feel that it heard the press. Put it after `clip(...)` so the ripple keeps the shape.
 */
@Composable
fun Modifier.pressClickable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120, easing = PressEaseOut),
        label = "pressScale"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
}
