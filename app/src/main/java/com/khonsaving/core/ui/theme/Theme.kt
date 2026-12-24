package com.khonsaving.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

internal enum class KhonThemeMode { System, Light, Dark }

internal object KhonSpacing {
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 16.dp
    val ExtraLarge = 24.dp
    val DoubleExtraLarge = 32.dp
    val TouchTarget = 48.dp
}

private val KhonShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

internal val LocalKhonDarkTheme = staticCompositionLocalOf { false }
internal val LocalKhonColors = staticCompositionLocalOf { LightKhonColors }

private fun colorScheme(dark: Boolean, colors: KhonColors) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.soft,
        onPrimaryContainer = colors.text,
        inversePrimary = if (dark) LightKhonColors.primary else DarkKhonColors.primary,
        secondary = colors.accent,
        onSecondary = colors.onAccent,
        secondaryContainer = colors.soft,
        onSecondaryContainer = colors.text,
        tertiary = colors.accent,
        onTertiary = colors.onAccent,
        tertiaryContainer = colors.soft,
        onTertiaryContainer = colors.text,
        background = colors.page,
        onBackground = colors.text,
        surface = colors.surface,
        onSurface = colors.text,
        surfaceVariant = colors.soft,
        onSurfaceVariant = colors.secondaryText,
        surfaceTint = colors.primary,
        inverseSurface = if (dark) LightKhonColors.surface else DarkKhonColors.surface,
        inverseOnSurface = if (dark) LightKhonColors.text else DarkKhonColors.text,
        error = colors.danger,
        errorContainer = colors.soft,
        onErrorContainer = colors.danger,
        outline = colors.secondaryText,
        outlineVariant = colors.border,
        surfaceBright = colors.surface,
        surfaceDim = colors.page,
        surfaceContainer = colors.surface,
        surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.soft,
        surfaceContainerLow = colors.page,
        surfaceContainerLowest = colors.page,
    )

private val LightScheme = colorScheme(dark = false, colors = LightKhonColors)
private val DarkScheme = colorScheme(dark = true, colors = DarkKhonColors)

@Composable
internal fun KhonTheme(
    mode: KhonThemeMode = KhonThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        KhonThemeMode.System -> isSystemInDarkTheme()
        KhonThemeMode.Light -> false
        KhonThemeMode.Dark -> true
    }
    CompositionLocalProvider(
        LocalKhonColors provides if (dark) DarkKhonColors else LightKhonColors,
        LocalKhonDarkTheme provides dark,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = KhonTypography,
            shapes = KhonShapes,
            content = content,
        )
    }
}
