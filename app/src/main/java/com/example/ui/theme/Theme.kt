package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SpensaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC8F0),
    onPrimary = SpensaNavyDark,
    primaryContainer = SpensaSkyDark,
    onPrimaryContainer = SpensaSky,
    secondary = SpensaGoldBright,
    onSecondary = Color(0xFF3A2800),
    secondaryContainer = SpensaGoldContainerDark,
    onSecondaryContainer = SpensaGoldContainer,
    tertiary = Color(0xFF8CD3DB),
    onTertiary = Color(0xFF00363C),
    tertiaryContainer = SpensaTealContainerDark,
    onTertiaryContainer = SpensaTealContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight,
)

private val SpensaLightColorScheme = lightColorScheme(
    primary = SpensaNavy,
    onPrimary = Color.White,
    primaryContainer = SpensaSky,
    onPrimaryContainer = SpensaNavyDark,
    secondary = SpensaGold,
    onSecondary = Color.White,
    secondaryContainer = SpensaGoldContainer,
    onSecondaryContainer = Color(0xFF332300),
    tertiary = SpensaTeal,
    onTertiary = Color.White,
    tertiaryContainer = SpensaTealContainer,
    onTertiaryContainer = Color(0xFF062C30),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
)

val SpensaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SpensaAppsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SpensaDarkColorScheme else SpensaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpensaTypography,
        shapes = SpensaShapes,
        content = content,
    )
}
