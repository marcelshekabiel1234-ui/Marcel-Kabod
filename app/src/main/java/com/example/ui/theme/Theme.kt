package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val BlowUpColorScheme = darkColorScheme(
    primary = CinemaVermilion,
    onPrimary = SilverHalide,
    primaryContainer = CinemaVermilionSoft,
    onPrimaryContainer = SilverHalide,
    secondary = TungstenGold,
    onSecondary = ObsidianBg,
    secondaryContainer = TungstenGoldSoft,
    onSecondaryContainer = TungstenGold,
    tertiary = TikTokCyan,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = SilverHalide,
    surface = DarkroomSurface,
    onSurface = SilverHalide,
    surfaceVariant = DarkroomElevated,
    onSurfaceVariant = SilverMuted,
    surfaceContainerHigh = DarkroomContainerHigh,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
)

@Composable
fun BlowUpTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = BlowUpColorScheme,
        typography = BlowUpTypography,
        content = content,
    )
}
