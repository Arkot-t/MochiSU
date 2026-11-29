package io.github.cat323.bakasu.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.cat323.bakasu.R

/** Key colors of one palette in one brightness. Everything else is derived. */
data class PaletteColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val onBackground: Color,
    /** Second stop of the signature gradient (hero card, nav pill). */
    val gradientEnd: Color,
)

private val SakuraLight = PaletteColors(
    primary = Color(0xFFD6457F),
    secondary = Color(0xFF8A63C9),
    tertiary = Color(0xFF2A9D8F),
    background = Color(0xFFFFF6F9),
    onBackground = Color(0xFF2B1A22),
    gradientEnd = Color(0xFF9B6BE0),
)

private val SakuraDark = PaletteColors(
    primary = Color(0xFFFF9CC5),
    secondary = Color(0xFFCFB8FF),
    tertiary = Color(0xFF8EE3D4),
    background = Color(0xFF1B1217),
    onBackground = Color(0xFFF5E4EC),
    gradientEnd = Color(0xFFC4A5FF),
)

/**
 * Hand-tuned anime inspired palettes. [MONET] follows the wallpaper colors on
 * Android 12+ and falls back to [SAKURA] on older releases.
 */
enum class AnimePalette(
    val key: String,
    @param:StringRes val label: Int,
    val light: PaletteColors,
    val dark: PaletteColors,
) {
    SAKURA(
        key = "sakura",
        label = R.string.palette_sakura,
        light = SakuraLight,
        dark = SakuraDark,
    ),
    YORU(
        key = "yoru",
        label = R.string.palette_yoru,
        light = PaletteColors(
            primary = Color(0xFF5458C8),
            secondary = Color(0xFFB0398A),
            tertiary = Color(0xFFB86E00),
            background = Color(0xFFF7F6FF),
            onBackground = Color(0xFF1C1B2E),
            gradientEnd = Color(0xFFB0398A),
        ),
        dark = PaletteColors(
            primary = Color(0xFFAEB2FF),
            secondary = Color(0xFFFF9BDD),
            tertiary = Color(0xFFFFD27C),
            background = Color(0xFF0F0F1C),
            onBackground = Color(0xFFE6E4FA),
            gradientEnd = Color(0xFFFF9BDD),
        ),
    ),
    SORA(
        key = "sora",
        label = R.string.palette_sora,
        light = PaletteColors(
            primary = Color(0xFF1D7CC0),
            secondary = Color(0xFFD9623F),
            tertiary = Color(0xFF6A5BC0),
            background = Color(0xFFF4F9FF),
            onBackground = Color(0xFF16202B),
            gradientEnd = Color(0xFF6A5BC0),
        ),
        dark = PaletteColors(
            primary = Color(0xFF8FCBFF),
            secondary = Color(0xFFFFB49B),
            tertiary = Color(0xFFC9BFFF),
            background = Color(0xFF0D151E),
            onBackground = Color(0xFFE1ECF7),
            gradientEnd = Color(0xFFC9BFFF),
        ),
    ),
    MATCHA(
        key = "matcha",
        label = R.string.palette_matcha,
        light = PaletteColors(
            primary = Color(0xFF4C8A3B),
            secondary = Color(0xFF9C6E35),
            tertiary = Color(0xFFC24E78),
            background = Color(0xFFF7FAF1),
            onBackground = Color(0xFF1B2117),
            gradientEnd = Color(0xFF2E9A86),
        ),
        dark = PaletteColors(
            primary = Color(0xFFAAD98F),
            secondary = Color(0xFFE9C38E),
            tertiary = Color(0xFFFFAFC9),
            background = Color(0xFF11160F),
            onBackground = Color(0xFFE3EBDC),
            gradientEnd = Color(0xFF8EDFC9),
        ),
    ),
    MONET(
        key = "monet",
        label = R.string.palette_monet,
        light = SakuraLight,
        dark = SakuraDark,
    );

    fun colors(dark: Boolean) = if (dark) this.dark else light

    companion object {
        /** Mochi starts on Sakura, Hoshi (Samsung) on the night palette, Kitsune (SuSFS) on Matcha. */
        val DEFAULT = when (io.github.cat323.bakasu.BuildConfig.EDITION) {
            "hoshi" -> YORU
            "kitsune" -> MATCHA
            else -> SAKURA
        }
        fun fromKey(key: String?): AnimePalette = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

private val White = Color.White
private val Black = Color.Black

/** Readable content color on top of [c]. */
private fun onColor(c: Color) = if (c.luminance() > 0.4f) c.blend(Black, 0.85f) else White

/**
 * Builds a complete Material 3 [ColorScheme] from the few key colors of a palette.
 * Surfaces are tinted with the primary color so every screen feels on-theme.
 */
fun animeColorScheme(p: PaletteColors, dark: Boolean, amoled: Boolean = false): ColorScheme {
    val bg = if (dark && amoled) AMOLED_BLACK else p.background
    val onBg = p.onBackground

    fun container(c: Color) = if (dark) c.blend(bg, 0.70f) else c.blend(White, 0.74f)
    fun onContainer(c: Color) = if (dark) c.blend(White, 0.62f) else c.blend(Black, 0.62f)
    fun tint(ratio: Float) = bg.blend(p.primary, ratio)

    val primaryContainer = container(p.primary)
    val secondaryContainer = container(p.secondary)
    val tertiaryContainer = container(p.tertiary)

    return if (dark) {
        darkColorScheme(
            primary = p.primary,
            onPrimary = onColor(p.primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onContainer(p.primary),
            inversePrimary = p.primary.blend(Black, 0.45f),
            secondary = p.secondary,
            onSecondary = onColor(p.secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onContainer(p.secondary),
            tertiary = p.tertiary,
            onTertiary = onColor(p.tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onContainer(p.tertiary),
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = tint(if (amoled) 0.10f else 0.14f),
            onSurfaceVariant = onBg.blend(bg, 0.28f),
            surfaceTint = p.primary,
            inverseSurface = onBg,
            inverseOnSurface = bg,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            // softer than Material's #93000A so warnings don't scream on dark themes
            errorContainer = Color(0xFFFFB4AB).blend(bg, 0.72f),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = onBg.blend(bg, 0.55f),
            outlineVariant = onBg.blend(bg, 0.80f),
            scrim = Black,
            surfaceBright = tint(0.20f),
            surfaceDim = bg,
            surfaceContainerLowest = if (amoled) AMOLED_BLACK else bg.blend(Black, 0.35f),
            surfaceContainerLow = tint(0.04f),
            surfaceContainer = tint(0.07f),
            surfaceContainerHigh = tint(0.10f),
            surfaceContainerHighest = tint(0.13f),
        )
    } else {
        lightColorScheme(
            primary = p.primary,
            onPrimary = onColor(p.primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onContainer(p.primary),
            inversePrimary = p.primary.blend(White, 0.45f),
            secondary = p.secondary,
            onSecondary = onColor(p.secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onContainer(p.secondary),
            tertiary = p.tertiary,
            onTertiary = onColor(p.tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onContainer(p.tertiary),
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = tint(0.10f),
            onSurfaceVariant = onBg.blend(bg, 0.30f),
            surfaceTint = p.primary,
            inverseSurface = onBg,
            inverseOnSurface = bg,
            error = Color(0xFFBA1A1A),
            onError = White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            outline = onBg.blend(bg, 0.55f),
            outlineVariant = onBg.blend(bg, 0.82f),
            scrim = Black,
            surfaceBright = White,
            surfaceDim = tint(0.12f),
            surfaceContainerLowest = White,
            surfaceContainerLow = tint(0.03f),
            surfaceContainer = tint(0.05f),
            surfaceContainerHigh = tint(0.08f),
            surfaceContainerHighest = tint(0.11f),
        )
    }
}
