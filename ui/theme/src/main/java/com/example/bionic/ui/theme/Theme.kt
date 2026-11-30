package com.example.bionic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val OrganicColorScheme = lightColorScheme(
    primary = ColorAccent,
    onPrimary = Neutral100,
    primaryContainer = Accent200,
    onPrimaryContainer = Accent800,
    secondary = ColorAccent2,
    onSecondary = Neutral100,
    secondaryContainer = Accent2_200,
    onSecondaryContainer = Accent2_800,
    background = ColorBg,
    onBackground = ColorText,
    surface = ColorSurface,
    onSurface = ColorText,
    surfaceVariant = Neutral200,
    onSurfaceVariant = Neutral700,
    outline = ColorDivider,
    error = Accent700,
    onError = Neutral100
)

@Composable
fun BionicOrganicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OrganicColorScheme,
        typography = BionicTypography,
        content = content
    )
}
