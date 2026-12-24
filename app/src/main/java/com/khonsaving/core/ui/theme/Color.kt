package com.khonsaving.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
internal data class KhonColors(
    val page: Color,
    val surface: Color,
    val soft: Color,
    val hero: Color,
    val heroEnd: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val text: Color,
    val secondaryText: Color,
    val border: Color,
    val income: Color,
    val danger: Color,
    val warning: Color,
    val warningSoft: Color,
    val dangerSoft: Color,
)

internal val LightKhonColors = KhonColors(
    page = Color(0xFFF6F9F8),
    surface = Color(0xFFFFFFFF),
    soft = Color(0xFFE6F5EF),
    hero = Color(0xFF08523F),
    heroEnd = Color(0xFF12936A),
    primary = Color(0xFF0B7A58),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFF12936A),
    onAccent = Color(0xFFFFFFFF),
    text = Color(0xFF0F1F1A),
    secondaryText = Color(0xFF5C6B66),
    border = Color(0xFFE6EDEA),
    income = Color(0xFF087A4F),
    danger = Color(0xFFC0362C),
    warning = Color(0xFF8A5A00),
    warningSoft = Color(0xFFFFF2D0),
    dangerSoft = Color(0xFFFDECEA),
)

internal val DarkKhonColors = KhonColors(
    page = Color(0xFF0B1210),
    surface = Color(0xFF141D1A),
    soft = Color(0xFF17332A),
    hero = Color(0xFF0A4A39),
    heroEnd = Color(0xFF117A58),
    primary = Color(0xFF3DD6A0),
    onPrimary = Color(0xFF06241A),
    accent = Color(0xFF3DD6A0),
    onAccent = Color(0xFF06241A),
    text = Color(0xFFEEF6F3),
    secondaryText = Color(0xFF9DB0A8),
    border = Color(0xFF25342E),
    income = Color(0xFF4ADE9B),
    danger = Color(0xFFFF9C8F),
    warning = Color(0xFFF2C66D),
    warningSoft = Color(0xFF3D3117),
    dangerSoft = Color(0xFF44211E),
)

internal object KhonCategoryColors {
    val Food = Color(0xFFEF6C57)
    val Transport = Color(0xFF6D5DE7)
    val Shopping = Color(0xFFD98A0B)
    val Bills = Color(0xFF2F7DE1)
    val Health = Color(0xFFDB3F86)
    val Education = Color(0xFF8B55D9)
    val Income = Color(0xFF0F9D6E)
    val Other = Color(0xFF66756F)
}
