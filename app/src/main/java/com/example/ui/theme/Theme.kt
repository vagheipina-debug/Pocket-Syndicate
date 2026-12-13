package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NeonNoirColorScheme = darkColorScheme(
    primary = ViperCyan,
    onPrimary = MidnightObsidian,
    primaryContainer = CounterSteel,
    onPrimaryContainer = ViperCyan,
    secondary = ViperMagenta,
    onSecondary = ChalkWhite,
    secondaryContainer = ElevatedPanel,
    onSecondaryContainer = ChalkWhite,
    tertiary = GossipGold,
    onTertiary = MidnightObsidian,
    background = MidnightObsidian,
    onBackground = ChalkWhite,
    surface = RainWetSlate,
    onSurface = ChalkWhite,
    surfaceVariant = CounterSteel,
    onSurfaceVariant = MutedSteel,
    outline = HairlineNeonRim,
    error = BrawlCrimson,
    onError = ChalkWhite
)

@Composable
fun PocketSyndicateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonNoirColorScheme,
        typography = Typography,
        content = content
    )
}
