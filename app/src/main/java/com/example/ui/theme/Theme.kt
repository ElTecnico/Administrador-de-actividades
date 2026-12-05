package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryTint,
    onPrimaryContainer = EmeraldPrimary,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSecondaryTint,
    onSecondaryContainer = TealSecondary,
    background = NeutralBackground,
    onBackground = TextPrimary,
    surface = PureSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureSurface,
    surfaceContainerLow = SurfaceDim,
    surfaceContainer = SurfaceContainer,
    outline = BorderOutline,
    outlineVariant = BorderSubtle,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorTint,
    onErrorContainer = ErrorRed
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioLightColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
