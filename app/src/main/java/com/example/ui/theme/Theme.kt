package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ClassicBikeColorScheme = darkColorScheme(
    primary = HondaCrimson,
    onPrimary = WarmIvory,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = WarmIvory,
    secondary = ChromeSilver,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedChrome,
    onSecondaryContainer = WarmIvory,
    tertiary = IndicatorAmber,
    onTertiary = ObsidianBlack,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberGlow,
    background = ObsidianBlack,
    onBackground = WarmIvory,
    surface = AsphaltSurface,
    onSurface = WarmIvory,
    surfaceVariant = GunmetalSurface,
    onSurfaceVariant = ChromeSilver,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = AsphaltSurface,
    surfaceContainer = GunmetalSurface,
    surfaceContainerHigh = ElevatedChrome,
    outline = MutedSteel,
    outlineVariant = ChromeBorder,
    error = CrimsonBright,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = WarmIvory,
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ClassicBikeColorScheme,
        typography = Typography,
        content = content
    )
}
