package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CalculatorPalette(
    val displayBackground: Color,
    val keypadSurface: Color,
    val digitKeyBackground: Color,
    val digitKeyText: Color,
    val functionKeyBackground: Color,
    val functionKeyText: Color,
    val operatorKeyBackground: Color,
    val operatorKeyText: Color,
    val clearKeyBackground: Color,
    val clearKeyText: Color,
    val scientificKeyBackground: Color,
    val scientificKeyText: Color,
    val equalsKeyBackground: Color,
    val equalsKeyText: Color,
    val keyBorder: Color,
    val hairline: Color,
    val liveResultText: Color,
    val mutedText: Color,
    val isDark: Boolean,
)

private val DarkCalculatorPalette = CalculatorPalette(
    displayBackground = DarkDisplayBg,
    keypadSurface = DarkBg,
    digitKeyBackground = DarkKeyDigit,
    digitKeyText = DarkTextPrimary,
    functionKeyBackground = DarkKeyFunction,
    functionKeyText = DarkTextPrimary,
    operatorKeyBackground = DarkKeyOperator,
    operatorKeyText = DarkAccentCoral,
    clearKeyBackground = DarkErrorContainer,
    clearKeyText = DarkError,
    scientificKeyBackground = DarkSurfaceElevated,
    scientificKeyText = DarkAccentTeal,
    equalsKeyBackground = DarkAccentCoral,
    equalsKeyText = Color(0xFFFFFFFF),
    keyBorder = DarkKeyBorder,
    hairline = DarkHairline,
    liveResultText = DarkAccentTeal,
    mutedText = DarkTextSecondary,
    isDark = true,
)

private val LightCalculatorPalette = CalculatorPalette(
    displayBackground = LightDisplayBg,
    keypadSurface = LightBg,
    digitKeyBackground = LightKeyDigit,
    digitKeyText = LightTextPrimary,
    functionKeyBackground = LightKeyFunction,
    functionKeyText = LightTextPrimary,
    operatorKeyBackground = LightKeyOperator,
    operatorKeyText = LightAccentCoral,
    clearKeyBackground = LightErrorContainer,
    clearKeyText = LightError,
    scientificKeyBackground = LightSurfaceElevated,
    scientificKeyText = LightAccentTeal,
    equalsKeyBackground = LightAccentCoral,
    equalsKeyText = Color(0xFFFFFFFF),
    keyBorder = LightKeyBorder,
    hairline = LightHairline,
    liveResultText = LightAccentTeal,
    mutedText = LightTextSecondary,
    isDark = false,
)

val LocalCalculatorPalette = staticCompositionLocalOf { DarkCalculatorPalette }

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentCoral,
    onPrimary = Color.White,
    primaryContainer = DarkAccentCoralSoft,
    onPrimaryContainer = DarkAccentCoral,
    secondary = DarkAccentTeal,
    onSecondary = Color(0xFF06201D),
    secondaryContainer = DarkAccentTealSoft,
    onSecondaryContainer = DarkAccentTeal,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceElevated,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHighest,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkKeyBorder,
    outlineVariant = DarkHairline,
    error = DarkError,
    onError = Color.White,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError,
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccentCoral,
    onPrimary = Color.White,
    primaryContainer = LightAccentCoralSoft,
    onPrimaryContainer = LightAccentCoral,
    secondary = LightAccentTeal,
    onSecondary = Color.White,
    secondaryContainer = LightAccentTealSoft,
    onSecondaryContainer = LightAccentTeal,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurfaceElevated,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHighest,
    onSurfaceVariant = LightTextSecondary,
    outline = LightKeyBorder,
    outlineVariant = LightHairline,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightError,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SmartCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) DarkCalculatorPalette else LightCalculatorPalette

    CompositionLocalProvider(LocalCalculatorPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
