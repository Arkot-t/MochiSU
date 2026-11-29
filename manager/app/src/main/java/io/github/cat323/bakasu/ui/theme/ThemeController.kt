package io.github.cat323.bakasu.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.cat323.bakasu.R

enum class DarkMode(val key: Int, @param:StringRes val label: Int) {
    SYSTEM(0, R.string.dark_mode_system),
    LIGHT(1, R.string.dark_mode_light),
    DARK(2, R.string.dark_mode_dark);

    companion object {
        fun fromKey(key: Int) = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * Observable appearance settings. Every screen reads these through Compose
 * state, so a change in Customization restyles the whole app instantly.
 */
object ThemeController {
    private const val PREFS = "settings"
    const val KEY_PALETTE = "anime_palette"
    const val KEY_DARK_MODE = "dark_mode"
    const val KEY_AMOLED = "enable_amoled"
    const val KEY_PETALS = "enable_sakura_petals"
    const val KEY_MASCOT = "enable_mascot"

    var palette by mutableStateOf(AnimePalette.DEFAULT)
        private set
    var darkMode by mutableStateOf(DarkMode.SYSTEM)
        private set
    var amoled by mutableStateOf(false)
        private set
    var petals by mutableStateOf(true)
        private set
    var mascot by mutableStateOf(true)
        private set

    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        palette = AnimePalette.fromKey(prefs.getString(KEY_PALETTE, null))
        darkMode = DarkMode.fromKey(prefs.getInt(KEY_DARK_MODE, DarkMode.SYSTEM.key))
        amoled = prefs.getBoolean(KEY_AMOLED, false)
        petals = prefs.getBoolean(KEY_PETALS, true)
        mascot = prefs.getBoolean(KEY_MASCOT, true)
        loaded = true
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun setPalette(context: Context, value: AnimePalette) {
        palette = value
        prefs(context).edit { putString(KEY_PALETTE, value.key) }
    }

    fun setDarkMode(context: Context, value: DarkMode) {
        darkMode = value
        prefs(context).edit { putInt(KEY_DARK_MODE, value.key) }
    }

    fun setAmoled(context: Context, value: Boolean) {
        amoled = value
        prefs(context).edit { putBoolean(KEY_AMOLED, value) }
    }

    fun setPetals(context: Context, value: Boolean) {
        petals = value
        prefs(context).edit { putBoolean(KEY_PETALS, value) }
    }

    fun setMascot(context: Context, value: Boolean) {
        mascot = value
        prefs(context).edit { putBoolean(KEY_MASCOT, value) }
    }

    @Composable
    fun isDark(): Boolean = when (darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
}
