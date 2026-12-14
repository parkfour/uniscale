package com.uniscale.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class UniScaleColors(
    val amber: Color,
    val sky: Color,
    val emerald: Color,
    val purple: Color,
    val wellSurface: Color,
    val wellTrack: Color,
    val wellGrid: Color,
    val red: Color,
    val indigo: Color,
    val teal: Color,
    val pink: Color,
    val yellow: Color,
    val slate: Color
)

private val DarkUniScaleColors = UniScaleColors(
    amber = Color(0xFFF59E0B),
    sky = Color(0xFF38BDF8),
    emerald = Color(0xFF10B981),
    purple = Color(0xFFA78BFA),
    wellSurface = Color(0xFF0F172A),
    wellTrack = Color(0xFF334155),
    wellGrid = Color(0xFF1E293B),
    red = Color(0xFFF87171),
    indigo = Color(0xFF818CF8),
    teal = Color(0xFF2DD4BF),
    pink = Color(0xFFF472B6),
    yellow = Color(0xFFFACC15),
    slate = Color(0xFF94A3B8)
)

private val LightUniScaleColors = UniScaleColors(
    amber = Color(0xFFB45309),
    sky = Color(0xFF0369A1),
    emerald = Color(0xFF047857),
    purple = Color(0xFF6D28D9),
    wellSurface = Color(0xFFE2E8F0),
    wellTrack = Color(0xFFCBD5E1),
    wellGrid = Color(0xFFCBD5E1),
    // 700-weight variants: >=4.5:1 as text on white; the dark-theme 400s wash out on light (yellow was ~1.5:1)
    red = Color(0xFFB91C1C),
    indigo = Color(0xFF4338CA),
    teal = Color(0xFF0F766E),
    pink = Color(0xFFBE185D),
    yellow = Color(0xFFA16207),
    slate = Color(0xFF475569)
)

private val LocalUniScaleColors = staticCompositionLocalOf { DarkUniScaleColors }

object UniScaleTheme {
    val colors: UniScaleColors
        @Composable
        @ReadOnlyComposable
        get() = LocalUniScaleColors.current
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF0369A1),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF1E1B4B),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    background = Color(0xFF020617),
    onBackground = Color(0xFFF8FAFC),
    outline = Color(0xFF64748B)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0369A1),
    secondary = Color(0xFF6366F1),
    onSecondary = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    outline = Color(0xFF94A3B8)
)

@Composable
fun UniScaleTheme(
    themeMode: String = "system",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode.lowercase()) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val uniColors = if (darkTheme) DarkUniScaleColors else LightUniScaleColors
    CompositionLocalProvider(LocalUniScaleColors provides uniColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
