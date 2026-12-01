package com.saku.finance.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.saku.finance.domain.model.ThemeMode

@Immutable
data class SakuExtendedColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val mutedText: Color,
    val isDark: Boolean
)

val LocalSakuColors = staticCompositionLocalOf {
    SakuExtendedColors(
        income = IncomeGreen,
        expense = ExpenseRose,
        warning = WarningAmber,
        cardBorder = AmoledBorder,
        subtleSurface = AmoledSurfaceElevated,
        mutedText = AmoledTextSecondary,
        isDark = true
    )
}

private val AmoledColorScheme = darkColorScheme(
    primary = AccentPrimaryDark,
    onPrimary = Color(0xFF0A0C10),
    secondary = BrandIndigo,
    onSecondary = Color.White,
    background = AmoledBackground,
    onBackground = AmoledTextPrimary,
    surface = AmoledSurface,
    onSurface = AmoledTextPrimary,
    surfaceVariant = AmoledSurfaceElevated,
    onSurfaceVariant = AmoledTextSecondary,
    outline = AmoledBorder,
    error = ExpenseRose,
    onError = Color.White
)

private val MinimalLightColorScheme = lightColorScheme(
    primary = AccentPrimaryLight,
    onPrimary = Color.White,
    secondary = BrandIndigo,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = ExpenseRose,
    onError = Color.White
)

@Composable
fun SakuTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.AMOLED_DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) AmoledColorScheme else MinimalLightColorScheme
    val extendedColors = if (useDark) {
        SakuExtendedColors(
            income = IncomeGreen,
            expense = ExpenseRose,
            warning = WarningAmber,
            cardBorder = AmoledBorder,
            subtleSurface = AmoledSurfaceElevated,
            mutedText = AmoledTextSecondary,
            isDark = true
        )
    } else {
        SakuExtendedColors(
            income = IncomeGreen,
            expense = ExpenseRose,
            warning = WarningAmber,
            cardBorder = LightBorder,
            subtleSurface = LightSurfaceElevated,
            mutedText = LightTextSecondary,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSakuColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SakuTypography,
            content = content
        )
    }
}
