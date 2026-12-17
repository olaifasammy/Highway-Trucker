package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HighwayDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = CyanInk,
    secondary = HighwayGold,
    onSecondary = NightBase,
    tertiary = CharterBlueStart,
    background = NightBase,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = PillSurface,
    onSurfaceVariant = TextSecondary,
    outline = PillBorder,
    error = ErrorCoral,
    onError = NightBase,
)

@Composable
fun HighwayTruckerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HighwayDarkColorScheme,
        typography = HighwayTruckerTypography,
        content = content,
    )
}
