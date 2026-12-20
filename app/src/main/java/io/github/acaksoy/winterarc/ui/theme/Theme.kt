package io.github.acaksoy.winterarc.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val WaColorScheme = darkColorScheme(
    primary = WaColors.Accent,
    onPrimary = WaColors.OnAccent,
    primaryContainer = WaColors.Accent,
    onPrimaryContainer = WaColors.OnAccent,
    secondary = WaColors.Raised,
    onSecondary = WaColors.Text,
    background = WaColors.Background,
    onBackground = WaColors.Text,
    surface = WaColors.Background,
    onSurface = WaColors.Text,
    surfaceVariant = WaColors.Card,
    onSurfaceVariant = WaColors.Muted,
    surfaceContainerLowest = WaColors.Background,
    surfaceContainerLow = WaColors.Card,
    surfaceContainer = WaColors.Card,
    surfaceContainerHigh = WaColors.Raised,
    surfaceContainerHighest = WaColors.Raised,
    inverseSurface = WaColors.Text,
    inverseOnSurface = WaColors.Background,
    outline = WaColors.Hairline,
    outlineVariant = WaColors.Hairline,
    error = WaColors.Destructive,
    onError = WaColors.OnAccent,
    scrim = WaColors.Background,
)

val WaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** Minimum touch target from the design spec. */
val MinTouch = 44.dp

@Composable
fun WinterArcTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WaColorScheme,
        typography = WaTypography,
        shapes = WaShapes,
    ) {
        CompositionLocalProvider(LocalContentColor provides WaColors.Text, content = content)
    }
}
