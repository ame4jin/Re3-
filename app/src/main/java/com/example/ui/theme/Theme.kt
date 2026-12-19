package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StealthDarkColorScheme = darkColorScheme(
    primary = BrassPrimary,
    onPrimary = OnBrass,
    primaryContainer = BrassContainer,
    onPrimaryContainer = ParchmentText,
    secondary = LeatherSecondary,
    onSecondary = ParchmentText,
    tertiary = StealthHidden,
    background = ObsidianBg,
    onBackground = ParchmentText,
    surface = CharcoalSurfaceSolid,
    onSurface = ParchmentText,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = MistText,
    outline = SlateBorder,
    error = StealthDetected
)

@Composable
fun ShadeStepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StealthDarkColorScheme,
        typography = Typography,
        content = content
    )
}
