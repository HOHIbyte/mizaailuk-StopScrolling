package com.mizaailuk.app.ui

import androidx.compose.ui.graphics.Color

data class MiZaiLukColors(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val subtext: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color
)

val LightColors = MiZaiLukColors(
    bg = Color(0xFFF7F6F2),
    card = Color(0xFFFFFFFF),
    ink = Color(0xFF2C3034),
    subtext = Color(0xFF6C757D),
    line = Color(0xFFDDD9D0),
    accent = Color(0xFF1A574A),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFF9A5A4A)
)

val DarkColors = MiZaiLukColors(
    bg = Color(0xFF18191A),
    card = Color(0xFF242526),
    ink = Color(0xFFE4E6EB),
    subtext = Color(0xFFA0A4AB),
    line = Color(0xFF3D3E40),
    accent = Color(0xFF7FA9A5),
    onAccent = Color(0xFF18191A),
    danger = Color(0xFFD4978A)
)
