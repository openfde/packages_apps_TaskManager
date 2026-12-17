package com.fde.taskmanager.ui.theme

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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Semantic colors used throughout the app that are not covered by the
 * Material 3 color scheme. Values are supplied by [TaskmanagerTheme] and
 * automatically switch when the system dark mode changes.
 */
@Immutable
data class TaskColors(
    val toolbar: Color,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val textPrimary: Color,
    val divider: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val tabSelectedBg: Color,
    val tabUnselectedBg: Color,
    val scrollbar: Color,
    val scrollbarActive: Color,
    val progressTrack: Color,
    val chartGrid: Color,
    val chartLabel: Color,
)

private val LightTaskColors = TaskColors(
    toolbar = LightToolbar,
    background = LightBackground,
    surface = LightSurface,
    surfaceAlt = LightSurfaceAlt,
    textPrimary = LightTextPrimary,
    divider = LightDivider,
    fieldBg = LightFieldBg,
    fieldBorder = LightFieldBorder,
    tabSelectedBg = LightTabSelectedBg,
    tabUnselectedBg = LightTabUnselectedBg,
    scrollbar = LightScrollbar,
    scrollbarActive = LightScrollbarActive,
    progressTrack = LightProgressTrack,
    chartGrid = LightChartGrid,
    chartLabel = LightChartLabel,
)

private val DarkTaskColors = TaskColors(
    toolbar = DarkToolbar,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceAlt = DarkSurfaceAlt,
    textPrimary = DarkTextPrimary,
    divider = DarkDivider,
    fieldBg = DarkFieldBg,
    fieldBorder = DarkFieldBorder,
    tabSelectedBg = DarkTabSelectedBg,
    tabUnselectedBg = DarkTabUnselectedBg,
    scrollbar = DarkScrollbar,
    scrollbarActive = DarkScrollbarActive,
    progressTrack = DarkProgressTrack,
    chartGrid = DarkChartGrid,
    chartLabel = DarkChartLabel,
)

val LocalTaskColors = staticCompositionLocalOf { LightTaskColors }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    secondary = Color(0xFF9AA0A6),
    tertiary = Color(0xFFF28B82),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkBackground,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = Color(0xFFC8C9CC)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4469C9),
    secondary = Color(0xFF5F6368),
    tertiary = Color(0xFFC5221F),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightBackground,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = Color(0xFF5F6368)
)

@Composable
fun TaskmanagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Keep the app's own color palette instead of wallpaper-based dynamic colors.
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

    val taskColors = if (darkTheme) DarkTaskColors else LightTaskColors

    CompositionLocalProvider(LocalTaskColors provides taskColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
