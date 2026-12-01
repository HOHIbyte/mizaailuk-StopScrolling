package com.mizaailuk.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mizaailuk.app.data.ThemePref

data class MiZaiLukColors(
    val bg: Color,
    val card: Color,
    val text: Color,
    val subtext: Color,
    val accent: Color
)

fun paletteFor(pref: ThemePref): MiZaiLukColors = when (pref) {
    ThemePref.LIGHT -> MiZaiLukColors(
        bg = Color(0xFFF7F6F2),
        card = Color(0xFFFFFFFF),
        text = Color(0xFF2C3034),
        subtext = Color(0xFF6C757D),
        accent = Color(0xFF5C8D89)
    )
    ThemePref.DARK -> MiZaiLukColors(
        bg = Color(0xFF18191A),
        card = Color(0xFF242526),
        text = Color(0xFFE4E6EB),
        subtext = Color(0xFFA0A4AB),
        accent = Color(0xFF7FA9A5)
    )
}

@Composable
fun MiZaiLukTheme(pref: ThemePref, content: @Composable () -> Unit) {
    val p = paletteFor(pref)
    val scheme = if (pref == ThemePref.DARK) {
        darkColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.text, onSurface = p.text)
    } else {
        lightColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.text, onSurface = p.text)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
