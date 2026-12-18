package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CalorIaWhiteGreenColorScheme = lightColorScheme(
    primary = CaloriaGreen,
    onPrimary = Color.White,
    primaryContainer = CaloriaGreenContainer,
    onPrimaryContainer = CaloriaGreenDark,
    secondary = CaloriaGreenDark,
    onSecondary = Color.White,
    secondaryContainer = CaloriaCardTinted,
    onSecondaryContainer = CaloriaGreenDark,
    tertiary = WarmApricot,
    onTertiary = Color.White,
    tertiaryContainer = CaloriaSurfaceTint,
    onTertiaryContainer = CaloriaInk,
    background = CaloriaWhiteBg,
    onBackground = CaloriaInk,
    surface = CaloriaWhiteBg,
    onSurface = CaloriaInk,
    surfaceVariant = CaloriaSurfaceTint,
    onSurfaceVariant = CaloriaBody,
    surfaceContainerLowest = CaloriaCard,
    surfaceContainerLow = CaloriaWhiteBg,
    surfaceContainer = CaloriaSurfaceTint,
    surfaceContainerHigh = CaloriaCardTinted,
    surfaceContainerHighest = CaloriaGreenContainer,
    outline = CaloriaGreenBorder,
    outlineVariant = CaloriaGreenBorderSoft,
    error = HeatmapRed,
    onError = Color.White,
    errorContainer = HeatmapRedContainer,
    onErrorContainer = HeatmapRed
)

val CalorIaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MrCaloriasTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CalorIaWhiteGreenColorScheme,
        typography = MrCaloriasTypography,
        shapes = CalorIaShapes,
        content = content
    )
}
