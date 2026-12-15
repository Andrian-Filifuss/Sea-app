package com.example.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

// Light ocean-blue surfaces paired with PureBlack text for full readability
private val SeaOceanColorScheme = lightColorScheme(
    primary = LagoonCyan,
    onPrimary = PureBlack,
    primaryContainer = SeaFoam,
    onPrimaryContainer = PureBlack,
    secondary = AquaTurquoise,
    onSecondary = PureBlack,
    secondaryContainer = PearlMist,
    onSecondaryContainer = PureBlack,
    tertiary = EmeraldKelp,
    onTertiary = PureBlack,
    background = SunlitWater,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = PearlMist,
    onSurfaceVariant = PureBlack,
    error = CoralWarning,
    onError = PureBlack
)

@Composable
fun SeaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SeaOceanColorScheme,
        typography = SeaTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides PureBlack) {
            content()
        }
    }
}
