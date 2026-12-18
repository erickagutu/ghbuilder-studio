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

private val TembezaDarkColorScheme = darkColorScheme(
    primary = TembezaRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF690008),
    onPrimaryContainer = TembezaRedContainer,
    secondary = TembezaGold,
    onSecondary = TembezaBlack,
    secondaryContainer = Color(0xFF473700),
    onSecondaryContainer = TembezaGoldContainer,
    tertiary = TembezaFlame,
    onTertiary = Color.White,
    background = TembezaDarkBg,
    onBackground = Color(0xFFF3F4F6),
    surface = TembezaDarkSurface,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = TembezaDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5BAC4),
    outline = TembezaDarkOutline,
    error = Color(0xFFFF6B6B),
    onError = TembezaBlack
)

private val TembezaLightColorScheme = lightColorScheme(
    primary = TembezaRed,
    onPrimary = Color.White,
    primaryContainer = TembezaRedContainer,
    onPrimaryContainer = TembezaOnRedContainer,
    secondary = TembezaGold,
    onSecondary = TembezaBlack,
    secondaryContainer = TembezaGoldContainer,
    onSecondaryContainer = TembezaOnGoldContainer,
    tertiary = TembezaFlame,
    onTertiary = Color.White,
    background = TembezaLightBg,
    onBackground = TembezaBlack,
    surface = TembezaLightSurface,
    onSurface = TembezaBlack,
    surfaceVariant = TembezaLightSurfaceVariant,
    onSurfaceVariant = TembezaSlate,
    outline = TembezaLightOutline,
    error = TembezaRedDark,
    onError = Color.White
)

val TembezaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TembezaChapChapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TembezaDarkColorScheme else TembezaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TembezaTypography,
        shapes = TembezaShapes,
        content = content
    )
}
