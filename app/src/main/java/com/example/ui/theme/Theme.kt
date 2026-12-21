package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class RazaberryAccentState(
    val preset: AccentPreset = AccentPreset.ORANGE,
    val glowIntensity: Float = 0.7f
) {
    val primary: Color get() = preset.primary
    val bright: Color get() = preset.bright
    val soft: Color get() = preset.soft
    val glowHighlight: Color get() = preset.glowHighlight
    val deep: Color get() = preset.deep
    val darkContainer: Color get() = preset.darkContainer
    val subtleSurface: Color get() = preset.subtleSurface

    /** Scaled border alpha based on user's glow intensity setting (Subtle → Radiant). */
    val borderGlowAlpha: Float get() = (0.18f + (glowIntensity.coerceIn(0f, 1f) * 0.52f))

    /** Scaled radial/surface wash alpha for ambient dark-mode glow accents. */
    val ambientGlowAlpha: Float get() = (0.06f + (glowIntensity.coerceIn(0f, 1f) * 0.22f))
}

val LocalRazaberryAccent = staticCompositionLocalOf { RazaberryAccentState() }

private fun buildDarkScheme(preset: AccentPreset) = darkColorScheme(
    primary = preset.primary,
    onPrimary = Color(0xFF1A0904),
    primaryContainer = preset.darkContainer,
    onPrimaryContainer = preset.soft,
    secondary = preset.bright,
    onSecondary = Color(0xFF1A0904),
    secondaryContainer = preset.subtleSurface,
    onSecondaryContainer = preset.glowHighlight,
    tertiary = preset.soft,
    onTertiary = Color(0xFF281100),
    tertiaryContainer = preset.darkContainer,
    onTertiaryContainer = preset.glowHighlight,
    background = ObsidianBg,
    onBackground = WarmTextPrimary,
    surface = ObsidianSurface,
    onSurface = WarmTextPrimary,
    surfaceVariant = ObsidianCardHigh,
    onSurfaceVariant = WarmTextSecondary,
    surfaceContainerLowest = Color(0xFF0A0908),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ObsidianHighest,
    outline = WarmTextMuted,
    outlineVariant = WarmBorder,
    error = ErrorCoral,
    onError = Color(0xFF2D0A0A),
    errorContainer = ErrorDarkBg,
    onErrorContainer = Color(0xFFFECACA)
)

private fun buildLightScheme(preset: AccentPreset) = lightColorScheme(
    primary = preset.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = preset.lightContainer,
    onPrimaryContainer = preset.lightOnContainer,
    secondary = preset.primary,
    onSecondary = Color.White,
    secondaryContainer = preset.lightContainer.copy(alpha = 0.7f),
    onSecondaryContainer = preset.lightOnContainer,
    tertiary = preset.deep,
    onTertiary = Color.White,
    background = CreamBg,
    onBackground = EspressoText,
    surface = CreamCard,
    onSurface = EspressoText,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = EspressoSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF9F6),
    surfaceContainer = CreamSurface,
    surfaceContainerHigh = Color(0xFFECE4DC),
    surfaceContainerHighest = Color(0xFFE3D8CE),
    outline = Color(0xFF8C7D72),
    outlineVariant = CreamBorder,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

val RazaberryShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RazaberryTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.ORANGE,
    glowIntensity: Float = 0.7f,
    content: @Composable () -> Unit
) {
    val safeGlow = glowIntensity.coerceIn(0.15f, 1.0f)
    val accentState = RazaberryAccentState(preset = accentPreset, glowIntensity = safeGlow)
    val colorScheme = if (darkTheme) buildDarkScheme(accentPreset) else buildLightScheme(accentPreset)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalRazaberryAccent provides accentState) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RazaberryTypography,
            shapes = RazaberryShapes,
            content = content
        )
    }
}
