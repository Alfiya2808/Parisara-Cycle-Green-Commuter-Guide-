package com.parisara.cycle.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = Lime,
    onPrimaryContainer = LeafGreenDark,
    secondary = Earth,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = Sun,
    onTertiary = androidx.compose.ui.graphics.Color.Black,
    error = Danger,
    background = Surface,
    onBackground = OnSurface,
    surface = Surface,
    onSurface = OnSurface,
)

private val DarkColors = darkColorScheme(
    primary = LeafGreenLight,
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    primaryContainer = LeafGreenDark,
    onPrimaryContainer = Lime,
    secondary = Earth,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = Sun,
    onTertiary = androidx.compose.ui.graphics.Color.Black,
    error = Danger,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
)

@Composable
fun ParisaraCycleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ParisaraTypography,
        content = content,
    )
}
