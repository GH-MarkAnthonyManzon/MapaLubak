package com.pupspc.mapalubak.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Dark color scheme using your Figma tokens
private val DarkColorScheme = darkColorScheme(
    primary = LimeAccent,
    background = InkPrimary,
    surface = InkPrimary,
    surfaceVariant = Color(0xFF232328),
    onPrimary = InkPrimary,
    onBackground = BaseBackground,
    onSurface = BaseBackground,
    onSurfaceVariant = Color(0xFFA0A0AA)
)

// Light color scheme using your Figma tokens
private val LightColorScheme = lightColorScheme(
    primary = LimeAccent,
    background = BaseBackground,
    surface = BaseBackground,
    surfaceVariant = InsetGray,
    onPrimary = InkPrimary,
    onBackground = InkPrimary,
    onSurface = InkPrimary,
    onSurfaceVariant = TextMuted
)

@Composable
fun MapaLubakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+ (API 31+)
    // Set to false by default so Android doesn't override your custom Figma colors with system wallpaper colors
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

    // Colors the phone's system status bar to blend seamlessly with your app
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}