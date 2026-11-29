package io.github.cat323.bakasu.ui.component.chart

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The gap left between two neighbouring slices, in degrees. */
private const val SliceGapDegrees = 2f

/** One count in the donut: how many it is, and the colour that carries it. */
@Immutable
data class PieSlice(
    val value: Int,
    val color: Color,
)

/**
 * Sweep angle of every slice, in degrees, for [values]. Slices without a count are dropped; the angles plus the gaps
 * between slices fill the circle. Pure, so it can be unit tested.
 */
internal fun pieSweeps(values: List<Int>, gapDegrees: Float = SliceGapDegrees): List<Float> {
    val active = values.filter { it > 0 }
    val total = active.sum()
    if (total <= 0) return emptyList()
    val gap = if (active.size > 1) gapDegrees else 0f
    val available = 360f - gap * active.size
    return active.map { it.toFloat() / total * available }
}

/**
 * The counts as a donut, so a card can show a proportion instead of a bare number. The ring grows in once (ease-out)
 * and a [center] slot sits in the hole. The caller sizes the chart with [modifier].
 *
 * Adapted from FinaSU (https://github.com/LyraVoid/FinaSU, GPL-3.0), `ui/component/chart/ModulePieChart.kt`.
 * Changes: package; ring width is a parameter (it has to fit a 42 dp card icon); a composable centre slot instead of a
 * text label; the angle maths moved to [pieSweeps]; a short ease-out grow-in.
 */
@Composable
fun ModulePieChart(
    slices: List<PieSlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 20.dp,
    center: @Composable () -> Unit = {},
) {
    val active = slices.filter { it.value > 0 }
    val sweeps = pieSweeps(slices.map { it.value })
    val gap = if (active.size > 1) SliceGapDegrees else 0f
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { target = 1f }
    val grow by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(400, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
        label = "pieGrow",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            // The track is always there; with nothing counted it is all that shows.
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            var startAngle = -90f
            active.forEachIndexed { i, slice ->
                val sweep = sweeps[i] * grow
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                startAngle += sweeps[i] * grow + gap
            }
        }
        center()
    }
}
