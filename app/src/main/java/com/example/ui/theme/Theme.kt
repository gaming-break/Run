package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val HaftKhanDarkScheme = darkColorScheme(
    primary = SaffronGold,
    onPrimary = LapisNight,
    primaryContainer = SaffronDeep,
    onPrimaryContainer = IvoryParchment,
    secondary = TurquoiseTile,
    onSecondary = LapisNight,
    secondaryContainer = TurquoiseDeep,
    onSecondaryContainer = TurquoiseBright,
    tertiary = TorchAmber,
    onTertiary = LapisNight,
    error = PomegranateRed,
    onError = IvoryParchment,
    errorContainer = PomegranateDark,
    onErrorContainer = IvoryParchment,
    background = LapisNight,
    onBackground = IvoryParchment,
    surface = LapisSurface,
    onSurface = IvoryParchment,
    surfaceVariant = LapisCard,
    onSurfaceVariant = SandstoneMuted,
    outline = LapisBorder
)

private val HaftKhanShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun HaftKhanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HaftKhanDarkScheme,
        typography = HaftKhanTypography,
        shapes = HaftKhanShapes,
        content = content
    )
}
