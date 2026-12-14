package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = LightGreen,
    onPrimaryContainer = DarkGreen,
    secondary = SecondaryGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5E3),
    onSecondaryContainer = DarkGreen,
    tertiary = SalesBlue,
    onTertiary = Color.White,
    background = AppBackground,
    onBackground = TextPrimaryLight,
    surface = CardWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFEDF3F0),
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = ExpenseRose,
    onError = Color.White,
    errorContainer = ExpenseRoseContainer,
    onErrorContainer = ExpenseRose
)

private val DarkColors = darkColorScheme(
    primary = SecondaryGreen,
    onPrimary = Color(0xFF042614),
    primaryContainer = DarkGreen,
    onPrimaryContainer = LightGreen,
    secondary = Color(0xFF34D078),
    onSecondary = Color(0xFF042614),
    secondaryContainer = Color(0xFF11472A),
    onSecondaryContainer = LightGreen,
    tertiary = Color(0xFF64B5F6),
    onTertiary = Color(0xFF00213A),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF5D0000),
    errorContainer = Color(0xFF4F1818),
    onErrorContainer = Color(0xFFFFCDD2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HisabProTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
