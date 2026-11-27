package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MonochromeColorScheme = lightColorScheme(
    primary = MonoBlack,
    onPrimary = MonoWhite,
    primaryContainer = MonoCharcoal,
    onPrimaryContainer = MonoWhite,
    secondary = MonoDarkGrey,
    onSecondary = MonoWhite,
    secondaryContainer = MonoSoftGrey,
    onSecondaryContainer = MonoBlack,
    tertiary = MonoSlate,
    onTertiary = MonoWhite,
    tertiaryContainer = MonoBorder,
    onTertiaryContainer = MonoBlack,
    background = MonoCanvas,
    onBackground = MonoBlack,
    surface = MonoWhite,
    onSurface = MonoBlack,
    surfaceVariant = MonoSoftGrey,
    onSurfaceVariant = MonoSlate,
    outline = MonoBorder,
    outlineVariant = MonoLightMuted,
    error = MonoBlack,
    onError = MonoWhite,
    errorContainer = MonoSoftGrey,
    onErrorContainer = MonoBlack
)

val HisabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CustomHisabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = HisabTypography,
        shapes = HisabShapes,
        content = content
    )
}
