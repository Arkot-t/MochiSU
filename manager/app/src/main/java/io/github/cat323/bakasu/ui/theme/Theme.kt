package io.github.cat323.bakasu.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

fun Color.blend(other: Color, ratio: Float): Color {
    val inverse = 1f - ratio
    return Color(
        red = red * inverse + other.red * ratio,
        green = green * inverse + other.green * ratio,
        blue = blue * inverse + other.blue * ratio,
        alpha = alpha
    )
}

/** Second color of the signature gradient for the active palette. */
val LocalGradientEnd = staticCompositionLocalOf { Color.Unspecified }

/** Extra-round shapes for the soft, sticker-like anime look. */
val AnimeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = AMOLED_BLACK,
    surface = AMOLED_BLACK,
    surfaceVariant = surfaceVariant.blend(AMOLED_BLACK, 0.6f),
    surfaceContainer = surfaceContainer.blend(AMOLED_BLACK, 0.6f),
    surfaceContainerLow = surfaceContainerLow.blend(AMOLED_BLACK, 0.6f),
    surfaceContainerLowest = surfaceContainerLowest.blend(AMOLED_BLACK, 0.6f),
    surfaceContainerHigh = surfaceContainerHigh.blend(AMOLED_BLACK, 0.6f),
    surfaceContainerHighest = surfaceContainerHighest.blend(AMOLED_BLACK, 0.6f),
)

/**
 * BakaSU theme. Name kept as KernelSUTheme so upstream KernelSU-Next code that
 * wraps content in it keeps working unchanged.
 */
@Composable
fun KernelSUTheme(
    darkTheme: Boolean = ThemeController.isDark(),
    amoledMode: Boolean = ThemeController.amoled,
    palette: AnimePalette = ThemeController.palette,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val amoled = amoledMode && darkTheme
    val useMonet = palette == AnimePalette.MONET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = remember(darkTheme, amoled, palette, useMonet) {
        if (useMonet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (amoled) dynamic.toAmoled() else dynamic
        } else {
            animeColorScheme(palette.colors(darkTheme), darkTheme, amoled)
        }
    }

    val gradientEnd = if (useMonet) colorScheme.tertiary else palette.colors(darkTheme).gradientEnd

    SystemBarStyle(darkMode = darkTheme)

    CompositionLocalProvider(LocalGradientEnd provides gradientEnd) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AnimeShapes,
            content = content
        )
    }
}

/** Signature diagonal gradient used by hero cards, the splash and the nav pill. */
@Composable
fun animeGradientColors(alpha: Float = 1f): List<Color> {
    val scheme = MaterialTheme.colorScheme
    val end = LocalGradientEnd.current.takeIf { it != Color.Unspecified } ?: scheme.tertiary
    return listOf(
        scheme.primary.copy(alpha = alpha),
        scheme.primary.blend(end, 0.5f).copy(alpha = alpha),
        end.copy(alpha = alpha),
    )
}

@Composable
fun animeGradient(alpha: Float = 1f): Brush = Brush.linearGradient(animeGradientColors(alpha))

@Composable
private fun SystemBarStyle(
    darkMode: Boolean,
    statusBarScrim: Color = Color.Transparent,
    navigationBarScrim: Color = Color.Transparent,
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity ?: return

    SideEffect {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                statusBarScrim.toArgb(),
                statusBarScrim.toArgb(),
            ) { darkMode },
            navigationBarStyle = when {
                darkMode -> SystemBarStyle.dark(
                    navigationBarScrim.toArgb()
                )

                else -> SystemBarStyle.light(
                    navigationBarScrim.toArgb(),
                    navigationBarScrim.toArgb(),
                )
            }
        )
    }
}
