package io.github.cat323.bakasu.ui.component.anime

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Petal(
    val x: Float,          // horizontal start, fraction of width
    val phase: Float,      // 0..1 offset so petals don't fall in sync
    val speed: Float,      // screen heights per second
    val sizeDp: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val spin: Float,       // turns per second
    val tilt: Float,       // initial rotation in degrees
    val alpha: Float,
)

/** Builds a sakura petal (rounded, with the characteristic notch) centered on 0,0. */
private fun petalPath(size: Float): Path {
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

/**
 * Gently falling sakura petals. Drawing happens only in the draw phase, so the
 * animation never triggers recomposition. Respects the system "remove
 * animations" setting by showing still petals.
 */
@Composable
fun SakuraPetals(
    color: Color,
    modifier: Modifier = Modifier,
    count: Int = 14,
    seed: Int = 7,
) {
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) > 0f
    }

    val petals = remember(count, seed) {
        val rnd = Random(seed)
        List(count) {
            Petal(
                x = rnd.nextFloat(),
                phase = rnd.nextFloat(),
                speed = 0.035f + rnd.nextFloat() * 0.045f,
                sizeDp = 9f + rnd.nextFloat() * 9f,
                swayAmpDp = 10f + rnd.nextFloat() * 26f,
                swayFreq = 0.4f + rnd.nextFloat() * 0.7f,
                spin = (rnd.nextFloat() - 0.5f) * 0.35f,
                tilt = rnd.nextFloat() * 360f,
                alpha = 0.35f + rnd.nextFloat() * 0.45f,
            )
        }
    }
    val path = remember { petalPath(1f) }

    var time by remember { mutableFloatStateOf(0f) }
    if (animationsEnabled) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it }
            while (true) {
                withFrameNanos { now -> time = (now - start) / 1_000_000_000f }
            }
        }
    }

    Canvas(modifier) {
        val t = time
        petals.forEach { p -> drawPetal(p, path, t, color) }
    }
}

private fun DrawScope.drawPetal(p: Petal, unitPath: Path, t: Float, color: Color) {
    val sizePx = p.sizeDp * density
    val margin = sizePx * 2
    val progress = (p.phase + t * p.speed) % 1f
    val y = -margin + progress * (size.height + margin * 2)
    val sway = sin((t * p.swayFreq + p.phase) * 2f * PI.toFloat()) * p.swayAmpDp * density
    val x = p.x * size.width + sway
    val angle = p.tilt + t * p.spin * 360f + sway * 0.6f

    translate(x, y) {
        rotate(angle, pivot = Offset.Zero) {
            scale(sizePx, sizePx, pivot = Offset.Zero) {
                drawPath(unitPath, color.copy(alpha = color.alpha * p.alpha))
            }
        }
    }
}
