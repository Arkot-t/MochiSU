package io.github.cat323.bakasu.ui.component.anime

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.cat323.bakasu.R
import java.util.Calendar

/** Little text faces that give each state some personality. */
object Kaomoji {
    private val happy = listOf("(≧▽≦)", "(｡•̀ᴗ-)✧", "ヽ(>∀<☆)ノ", "(=^･ω･^=)", "٩(◕‿◕｡)۶")
    private val sleepy = listOf("(－_－) zzZ", "(=ｘェｘ=)", "(￣o￣) zzZ")
    private val sad = listOf("(｡•́︿•̀｡)", "(╥﹏╥)", "(；へ：)", "(つ﹏⊂)")
    private val love = listOf("(♡˙︶˙♡)", "(=^‥^=)♡", "ฅ^•ﻌ•^ฅ", "(〃＾▽＾〃)", "nya~ ♡")

    fun random(mood: MascotMood): String = when (mood) {
        MascotMood.HAPPY -> happy
        MascotMood.SLEEPY -> sleepy
        MascotMood.SAD -> sad
        MascotMood.LOVE -> love
    }.random()
}

/** Japanese-style greeting that follows the time of day. */
@StringRes
fun greetingResFor(hour: Int): Int = when (hour) {
    in 5..11 -> R.string.greeting_morning
    in 12..17 -> R.string.greeting_afternoon
    in 18..22 -> R.string.greeting_evening
    else -> R.string.greeting_night
}

@Composable
@StringRes
fun greetingRes(): Int {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return greetingResFor(hour)
}
