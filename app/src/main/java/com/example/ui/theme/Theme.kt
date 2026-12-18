package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MotoYolColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureWhite,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDark,
    secondary = AsphaltInk,
    onSecondary = PureWhite,
    secondaryContainer = SoftChipBg,
    onSecondaryContainer = AsphaltInk,
    tertiary = SignalAmber,
    onTertiary = AsphaltInk,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberInk,
    background = PorcelainBg,
    onBackground = AsphaltInk,
    surface = PureWhite,
    onSurface = AsphaltInk,
    surfaceVariant = SoftChipBg,
    onSurfaceVariant = SlateText,
    outline = BorderSlate,
    error = CoralAlert,
    onError = PureWhite,
    errorContainer = CoralSoft,
    onErrorContainer = CoralAlert,
)

private val MotoYolShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MotoYolTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MotoYolColorScheme,
        typography = MotoYolTypography,
        shapes = MotoYolShapes,
        content = content,
    )
}
