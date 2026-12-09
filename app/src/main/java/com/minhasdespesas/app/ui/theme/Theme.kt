package com.minhasdespesas.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class SemanticColors(
    val incomeGreen: Color,
    val incomeGreenContainer: Color,
    val warningAmber: Color,
    val warningAmberContainer: Color,
    val dangerRed: Color,
    val dangerRedContainer: Color
)

private val LightSemanticColors = SemanticColors(
    incomeGreen = Color(0xFF1B8A4B),
    incomeGreenContainer = Color(0xFFD7F5E3),
    warningAmber = Color(0xFFD97706),
    warningAmberContainer = Color(0xFFFEF3C7),
    dangerRed = Color(0xFFDC2626),
    dangerRedContainer = Color(0xFFFEE2E2)
)

private val DarkSemanticColors = SemanticColors(
    incomeGreen = Color(0xFF4ADE80),
    incomeGreenContainer = Color(0xFF14532D),
    warningAmber = Color(0xFFFBBF24),
    warningAmberContainer = Color(0xFF78350F),
    dangerRed = Color(0xFFF87171),
    dangerRedContainer = Color(0xFF7F1D1D)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F62FE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Color(0xFF001A4D),
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF7F1),
    onSecondaryContainer = Color(0xFF00201C),
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF0F4),
    onSurfaceVariant = Color(0xFF4B5563)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7AA7FF),
    onPrimary = Color(0xFF002D7A),
    primaryContainer = Color(0xFF0043B3),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFF4DB6AC),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF005048),
    onSecondaryContainer = Color(0xFFCFF7F1),
    background = Color(0xFF0F141A),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF171D26),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF232B38),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

@Composable
fun MinhasDespesasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    androidx.compose.runtime.CompositionLocalProvider(
        LocalSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
