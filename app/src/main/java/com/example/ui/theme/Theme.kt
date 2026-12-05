package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.TextScalePreference
import com.example.domain.ThemePreference

private val VanshLightScheme = lightColorScheme(
    primary = LightVanshColors.accentCta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF41000D),
    secondary = Color(0xFF76565B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2C1519),
    tertiary = Color(0xFF795831),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB7),
    onTertiaryContainer = Color(0xFF2B1700),
    background = LightVanshColors.bg,
    onBackground = LightVanshColors.ink,
    surface = LightVanshColors.surface,
    onSurface = LightVanshColors.ink,
    surfaceVariant = LightVanshColors.surfaceElevated,
    onSurfaceVariant = LightVanshColors.muted,
    outline = LightVanshColors.lineStrong,
    outlineVariant = LightVanshColors.line,
    error = LightVanshColors.danger,
    onError = Color.White
)

private val VanshDarkScheme = darkColorScheme(
    primary = DarkVanshColors.accentCta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5D0F22),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE5BDC3),
    onSecondary = Color(0xFF43292D),
    secondaryContainer = Color(0xFF5B3F44),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFE9BF8F),
    onTertiary = Color(0xFF452B07),
    tertiaryContainer = Color(0xFF5F411C),
    onTertiaryContainer = Color(0xFFFFDDB7),
    background = DarkVanshColors.bg,
    onBackground = DarkVanshColors.ink,
    surface = DarkVanshColors.surface,
    onSurface = DarkVanshColors.ink,
    surfaceVariant = DarkVanshColors.surfaceElevated,
    onSurfaceVariant = DarkVanshColors.muted,
    outline = DarkVanshColors.lineStrong,
    outlineVariant = DarkVanshColors.line,
    error = DarkVanshColors.danger,
    onError = Color.White
)

private val VanshShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VanshVrikshaTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    language: AppLanguage = AppLanguage.EN,
    textScale: TextScalePreference = TextScalePreference.DEFAULT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val vanshColors = if (darkTheme) DarkVanshColors else LightVanshColors
    val colorScheme = if (darkTheme) VanshDarkScheme else VanshLightScheme
    val typography = buildVanshTypography(language, textScale)

    CompositionLocalProvider(LocalVanshColors provides vanshColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = VanshShapes,
            content = content
        )
    }
}
