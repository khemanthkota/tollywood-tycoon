package com.khemanthkota.tollywoodtycoon.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

@Composable
fun TollywoodTycoonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

internal object CinemaPalette {
    val Gold = androidx.compose.ui.graphics.Color(0xFFF4C778)
    val Background = androidx.compose.ui.graphics.Color(0xFF130D1C)
    val Panel = androidx.compose.ui.graphics.Color(0xFF241A30)
    val Raised = androidx.compose.ui.graphics.Color(0xFF302038)
    val Line = androidx.compose.ui.graphics.Color(0xFF66506F)
    val Text = androidx.compose.ui.graphics.Color(0xFFFFF7E9)
    val Muted = androidx.compose.ui.graphics.Color(0xFFD2C4D6)
    val BackgroundBrush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Background, Raised))
}

internal val LocalCinemaDynamicLighting = staticCompositionLocalOf { true }

@Composable
internal fun CinemaBidTheme(visualTheme: String? = null, dynamicLighting: Boolean = true, content: @Composable () -> Unit) {
    val base = darkColorScheme(
        primary = CinemaPalette.Gold, onPrimary = Color(0xFF372400),
        secondary = Color(0xFF7FE0C0), tertiary = Color(0xFFC5B5F5),
        background = CinemaPalette.Background, onBackground = CinemaPalette.Text,
        surface = CinemaPalette.Panel, onSurface = CinemaPalette.Text,
        surfaceVariant = CinemaPalette.Raised, onSurfaceVariant = CinemaPalette.Muted,
        surfaceContainer = CinemaPalette.Panel, surfaceContainerHigh = CinemaPalette.Raised,
        outline = CinemaPalette.Line,
    )
    val scheme = when (visualTheme) {
        "FILM_CITY" -> base.copy(background = Color(0xFF17203D), surface = Color(0xFF253052), surfaceVariant = Color(0xFF34305C),
            surfaceContainer = Color(0xFF253052), surfaceContainerHigh = Color(0xFF34305C))
        "ROYAL" -> base.copy(background = Color(0xFF100E18), surface = Color(0xFF2D2728), surfaceVariant = Color(0xFF483623),
            surfaceContainer = Color(0xFF2D2728), surfaceContainerHigh = Color(0xFF483623))
        "RED_CARPET" -> base.copy(background = Color(0xFF310C25), surface = Color(0xFF46192D), surfaceVariant = Color(0xFF672A40),
            surfaceContainer = Color(0xFF46192D), surfaceContainerHigh = Color(0xFF672A40))
        "MODERN" -> base.copy(primary = Color(0xFFB6EFFF), onPrimary = Color(0xFF102B39), background = Color(0xFF142B45),
            surface = Color(0xFF1B3B50), surfaceVariant = Color(0xFF24536A),surfaceContainer = Color(0xFF1B3B50),surfaceContainerHigh = Color(0xFF24536A))
        else -> base
    }
    CompositionLocalProvider(LocalCinemaDynamicLighting provides dynamicLighting) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
