package io.github.cat323.bakasu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.cat323.bakasu.R

/**
 * Nunito: a soft, rounded typeface that fits the BakaSU anime look.
 * Licensed under the SIL Open Font License 1.1 (docs/licenses/Nunito-OFL.txt).
 * Glyphs missing from Nunito (CJK, Arabic, ...) fall back to the system font.
 */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

private val Default = Typography()

private fun TextStyle.nunito(weight: FontWeight? = null) =
    copy(fontFamily = Nunito, fontWeight = weight ?: fontWeight)

val Typography = Typography(
    displayLarge = Default.displayLarge.nunito(FontWeight.Black),
    displayMedium = Default.displayMedium.nunito(FontWeight.Black),
    displaySmall = Default.displaySmall.nunito(FontWeight.ExtraBold),
    headlineLarge = Default.headlineLarge.nunito(FontWeight.ExtraBold),
    headlineMedium = Default.headlineMedium.nunito(FontWeight.ExtraBold),
    headlineSmall = Default.headlineSmall.nunito(FontWeight.Bold),
    titleLarge = Default.titleLarge.nunito(FontWeight.ExtraBold),
    titleMedium = Default.titleMedium.nunito(FontWeight.Bold),
    titleSmall = Default.titleSmall.nunito(FontWeight.Bold),
    bodyLarge = Default.bodyLarge.nunito(),
    bodyMedium = Default.bodyMedium.nunito(),
    bodySmall = Default.bodySmall.nunito(),
    labelLarge = Default.labelLarge.nunito(FontWeight.Bold),
    labelMedium = Default.labelMedium.nunito(FontWeight.Bold),
    labelSmall = Default.labelSmall.nunito(FontWeight.Bold),
)
