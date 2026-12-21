package com.example.cropitalize.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CropitalizeLightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = SageSurface,
    onPrimaryContainer = ForestDark,
    secondary = HarvestGold,
    onSecondary = Color.White,
    secondaryContainer = HarvestGoldSoft,
    onSecondaryContainer = SoilInk,
    tertiary = EmeraldAccent,
    background = OffWhiteBg,
    onBackground = SoilInk,
    surface = EarthCard,
    onSurface = SoilInk,
    surfaceVariant = WarmStone,
    onSurfaceVariant = SlateEarth,
    outline = BorderMist,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = ErrorCrimson
)

private val CropitalizeDarkColors = darkColorScheme(
    primary = NightSagePrimary,
    onPrimary = NightSoilBg,
    primaryContainer = Color(0xFF1E3E24),
    onPrimaryContainer = NightTextPrimary,
    secondary = HarvestGold,
    onSecondary = NightSoilBg,
    secondaryContainer = Color(0xFF3A2D14),
    onSecondaryContainer = Color(0xFFFFE5B8),
    background = NightSoilBg,
    onBackground = NightTextPrimary,
    surface = NightSoilSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSoilCard,
    onSurfaceVariant = NightTextMuted,
    outline = Color(0xFF2F4034),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val CropitalizeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun CropitalizeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) CropitalizeDarkColors else CropitalizeLightColors,
        typography = CropitalizeTypography,
        shapes = CropitalizeShapes,
        content = content
    )
}
