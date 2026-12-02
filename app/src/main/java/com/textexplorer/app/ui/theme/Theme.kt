package com.textexplorer.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.textexplorer.app.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1B4965),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE7F8),
    onPrimaryContainer = Color(0xFF062336),
    secondary = Color(0xFF3E667A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E6F0),
    onSecondaryContainer = Color(0xFF122B38),
    tertiary = Color(0xFF2D6A4F),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F9FB),
    onBackground = Color(0xFF171C20),
    surface = Color(0xFFF7F9FB),
    onSurface = Color(0xFF171C20),
    surfaceVariant = Color(0xFFE3E9EE),
    onSurfaceVariant = Color(0xFF444D54)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CC8EB),
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF144C6B),
    onPrimaryContainer = Color(0xFFCDE7F8),
    secondary = Color(0xFFAECBD9),
    onSecondary = Color(0xFF183543),
    secondaryContainer = Color(0xFF2E4B5A),
    onSecondaryContainer = Color(0xFFD5E6F0),
    tertiary = Color(0xFF88D4AB),
    onTertiary = Color(0xFF003823),
    background = Color(0xFF101417),
    onBackground = Color(0xFFE1E6EA),
    surface = Color(0xFF101417),
    onSurface = Color(0xFFE1E6EA),
    surfaceVariant = Color(0xFF242B30),
    onSurfaceVariant = Color(0xFFBDC6CD)
)

@Composable
fun TextExplorerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    uiFontScale: Float = 0f,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val baseDensity = LocalDensity.current
    val effectiveDensity = if (uiFontScale > 0f) {
        Density(density = baseDensity.density, fontScale = uiFontScale.coerceIn(0.75f, 1.35f))
    } else {
        baseDensity
    }

    CompositionLocalProvider(LocalDensity provides effectiveDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
