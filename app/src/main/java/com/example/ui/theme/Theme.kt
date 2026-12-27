package com.example.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val HikmatixLightColorScheme = lightColorScheme(
    primary = HikmatixLightPalette.deepEmerald,
    onPrimary = PureWhite,
    primaryContainer = HikmatixLightPalette.emeraldLightBg,
    onPrimaryContainer = HikmatixLightPalette.deepEmerald,
    secondary = HikmatixLightPalette.goldCrest,
    onSecondary = DarkInk,
    secondaryContainer = HikmatixLightPalette.goldSoftBg,
    onSecondaryContainer = HikmatixLightPalette.amberGoldSoft,
    tertiary = HikmatixLightPalette.neonBlue,
    onTertiary = PureWhite,
    tertiaryContainer = HikmatixLightPalette.alarmCardBg,
    onTertiaryContainer = HikmatixLightPalette.neonBlue,
    background = HikmatixLightPalette.surfaceWhite,
    onBackground = HikmatixLightPalette.inkPrimary,
    surface = HikmatixLightPalette.surfaceCard,
    onSurface = HikmatixLightPalette.inkPrimary,
    surfaceVariant = HikmatixLightPalette.surfaceSoft,
    onSurfaceVariant = HikmatixLightPalette.inkSecondary,
    surfaceContainerLowest = HikmatixLightPalette.surfaceCard,
    surfaceContainerLow = HikmatixLightPalette.surfaceWhite,
    surfaceContainer = HikmatixLightPalette.surfaceSoft,
    surfaceContainerHigh = HikmatixLightPalette.surfaceMuted,
    outline = HikmatixLightPalette.borderLight,
    outlineVariant = HikmatixLightPalette.borderLight,
    error = HikmatixLightPalette.alertRed,
    onError = PureWhite,
    errorContainer = HikmatixLightPalette.alertRedBg,
    onErrorContainer = HikmatixLightPalette.alertRedSoft
)

private val HikmatixOledDarkColorScheme = darkColorScheme(
    primary = HikmatixOledDarkPalette.emeraldBright,
    onPrimary = DarkInk,
    primaryContainer = HikmatixOledDarkPalette.emeraldLightBg,
    onPrimaryContainer = HikmatixOledDarkPalette.emeraldBright,
    secondary = HikmatixOledDarkPalette.goldCrest,
    onSecondary = DarkInk,
    secondaryContainer = HikmatixOledDarkPalette.goldSoftBg,
    onSecondaryContainer = HikmatixOledDarkPalette.amberGoldSoft,
    tertiary = HikmatixOledDarkPalette.neonBlueSoft,
    onTertiary = DarkInk,
    tertiaryContainer = HikmatixOledDarkPalette.alarmCardBg,
    onTertiaryContainer = HikmatixOledDarkPalette.neonBlueSoft,
    background = HikmatixOledDarkPalette.surfaceWhite,
    onBackground = HikmatixOledDarkPalette.inkPrimary,
    surface = HikmatixOledDarkPalette.surfaceCard,
    onSurface = HikmatixOledDarkPalette.inkPrimary,
    surfaceVariant = HikmatixOledDarkPalette.surfaceSoft,
    onSurfaceVariant = HikmatixOledDarkPalette.inkSecondary,
    surfaceContainerLowest = HikmatixOledDarkPalette.surfaceWhite,
    surfaceContainerLow = HikmatixOledDarkPalette.surfaceSoft,
    surfaceContainer = HikmatixOledDarkPalette.surfaceCard,
    surfaceContainerHigh = HikmatixOledDarkPalette.surfaceMuted,
    outline = HikmatixOledDarkPalette.borderLight,
    outlineVariant = HikmatixOledDarkPalette.borderLight,
    error = HikmatixOledDarkPalette.alertRed,
    onError = PureWhite,
    errorContainer = HikmatixOledDarkPalette.alertRedBg,
    onErrorContainer = HikmatixOledDarkPalette.alertRedSoft
)

val HikmatixShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Lightweight synchronous theme store so cold launches read the saved Light/Dark/System
 * mode on frame 0 without flashing the wrong background.
 */
object HikmatixThemePreferences {
    private const val PREFS_NAME = "hikmatix_theme_prefs"
    private const val KEY_MODE = "theme_mode"

    private val _modeFlow = MutableStateFlow(HikmatixThemeMode.SYSTEM)
    val modeFlow: StateFlow<HikmatixThemeMode> = _modeFlow.asStateFlow()

    fun init(context: Context): HikmatixThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = HikmatixThemeMode.fromCode(prefs.getString(KEY_MODE, HikmatixThemeMode.SYSTEM.code))
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val resolvedDark = when (saved) {
            HikmatixThemeMode.SYSTEM -> systemDark
            HikmatixThemeMode.LIGHT -> false
            HikmatixThemeMode.DARK -> true
        }
        _modeFlow.value = saved
        HikmatixThemeState.apply(saved, resolvedDark)
        return saved
    }

    fun setMode(context: Context, mode: HikmatixThemeMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MODE, mode.code).apply()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val resolvedDark = when (mode) {
            HikmatixThemeMode.SYSTEM -> systemDark
            HikmatixThemeMode.LIGHT -> false
            HikmatixThemeMode.DARK -> true
        }
        _modeFlow.value = mode
        HikmatixThemeState.apply(mode, resolvedDark)
    }
}

@Composable
fun HikmatixGuardTheme(
    themeMode: HikmatixThemeMode = HikmatixThemeState.mode,
    typography: androidx.compose.material3.Typography = HikmatixTypography,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        HikmatixThemeMode.SYSTEM -> systemDark
        HikmatixThemeMode.LIGHT -> false
        HikmatixThemeMode.DARK -> true
    }
    HikmatixThemeState.apply(themeMode, useDark)
    val activePalette = if (useDark) HikmatixOledDarkPalette else HikmatixLightPalette
    val activeScheme = if (useDark) HikmatixOledDarkColorScheme else HikmatixLightColorScheme

    CompositionLocalProvider(LocalHikmatixPalette provides activePalette) {
        MaterialTheme(
            colorScheme = activeScheme,
            typography = typography,
            shapes = HikmatixShapes,
            content = content
        )
    }
}
