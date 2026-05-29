package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = TallySecondary,
    secondary = TallyPrimary,
    tertiary = TallyGreen,
    background = TallyTextDark,
    surface = TallyTextDark,
    onPrimary = TallySurface,
    onSecondary = TallySurface,
    onBackground = TallyBgLight,
    onSurface = TallyBgLight
)

private val LightColorScheme = lightColorScheme(
    primary = TallyPrimary,
    secondary = TallySecondary,
    tertiary = TallyGreen,
    background = TallyBgLight,
    surface = TallySurface,
    onPrimary = TallySurface,
    onSecondary = TallySurface,
    onBackground = TallyTextDark,
    onSurface = TallyTextDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Use our tailored brand color for brand consistency by default!
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
