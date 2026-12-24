package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class HikmatixThemeMode(val code: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromCode(code: String?): HikmatixThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

@Immutable
data class HikmatixPalette(
    val isDark: Boolean,
    val surfaceWhite: Color,
    val surfaceSoft: Color,
    val surfaceCard: Color,
    val surfaceMuted: Color,
    val borderLight: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val neonBlue: Color,
    val neonBlueSoft: Color,
    val alarmCardBg: Color,
    val alarmCardBorder: Color,
    val guardGreen: Color,
    val guardGreenSoft: Color,
    val protectionCardBg: Color,
    val protectionCardBorder: Color,
    val neonPurple: Color,
    val neonPurpleSoft: Color,
    val mathCardBg: Color,
    val mathCardBorder: Color,
    val amberGold: Color,
    val amberGoldSoft: Color,
    val blockCardBg: Color,
    val blockCardBorder: Color,
    val alertRed: Color,
    val alertRedSoft: Color,
    val alertRedBg: Color,
    val deepEmerald: Color,
    val emeraldBright: Color,
    val emeraldLightBg: Color,
    val goldCrest: Color,
    val goldWarm: Color,
    val goldSoftBg: Color
)

// Flagship Porcelain & Emerald Light Palette (WCAG High Contrast)
val HikmatixLightPalette = HikmatixPalette(
    isDark = false,
    surfaceWhite = Color(0xFFF8FAFC),     // Crisp porcelain app background
    surfaceSoft = Color(0xFFF1F5F9),      // Subtle recessed pill/header surface
    surfaceCard = Color(0xFFFFFFFF),      // Clean elevated card
    surfaceMuted = Color(0xFFE2E8F0),     // Muted interactive track/chip
    borderLight = Color(0xFFE2E8F0),      // Crisp hairline border
    inkPrimary = Color(0xFF0F172A),       // Slate-900 (~16:1)
    inkSecondary = Color(0xFF475569),     // Slate-600 (~7:1)
    inkMuted = Color(0xFF64748B),         // Slate-500 (~4.8:1)
    neonBlue = Color(0xFF2563EB),
    neonBlueSoft = Color(0xFF2563EB),
    alarmCardBg = Color(0xFFEFF6FF),
    alarmCardBorder = Color(0xFFBFDBFE),
    guardGreen = Color(0xFF059669),
    guardGreenSoft = Color(0xFF047857),
    protectionCardBg = Color(0xFFECFDF5),
    protectionCardBorder = Color(0xFFA7F3D0),
    neonPurple = Color(0xFF7C3AED),
    neonPurpleSoft = Color(0xFF6D28D9),
    mathCardBg = Color(0xFFF5F3FF),
    mathCardBorder = Color(0xFFDDD6FE),
    amberGold = Color(0xFFD97706),
    amberGoldSoft = Color(0xFFB45309),
    blockCardBg = Color(0xFFFFFBEB),
    blockCardBorder = Color(0xFFFDE68A),
    alertRed = Color(0xFFDC2626),
    alertRedSoft = Color(0xFFB91C1C),
    alertRedBg = Color(0xFFFEF2F2),
    deepEmerald = Color(0xFF047857),
    emeraldBright = Color(0xFF059669),
    emeraldLightBg = Color(0xFFECFDF5),
    goldCrest = Color(0xFFD97706),
    goldWarm = Color(0xFFB45309),
    goldSoftBg = Color(0xFFFEF3C7)
)

// Flagship OLED Dark Palette — HIKMATIX APIC v1.0
val HikmatixOledDarkPalette = HikmatixPalette(
    isDark = true,
    surfaceWhite = Color(0xFF0A0A0C),     // True OLED background
    surfaceSoft = Color(0xFF111114),      // Subtle recessed surface
    surfaceCard = Color(0xFF16161A),      // Elevated surface card
    surfaceMuted = Color(0xFF1E1E24),     // Muted interactive chip/surface
    borderLight = Color(0xFF27272A),      // Crisp hairline border
    inkPrimary = Color(0xFFF4F4F5),       // Zinc-100 (~17:1)
    inkSecondary = Color(0xFFA1A1AA),     // Zinc-400 (~7.5:1)
    inkMuted = Color(0xFF71717A),         // Zinc-500
    neonBlue = Color(0xFF3B82F6),
    neonBlueSoft = Color(0xFF60A5FA),
    alarmCardBg = Color(0xFF0D1B2A),
    alarmCardBorder = Color(0xFF1E3A5F),
    guardGreen = Color(0xFF10B981),
    guardGreenSoft = Color(0xFF34D399),
    protectionCardBg = Color(0xFF0A1F18),
    protectionCardBorder = Color(0xFF134E3A),
    neonPurple = Color(0xFF8B5CF6),
    neonPurpleSoft = Color(0xFFA78BFA),
    mathCardBg = Color(0xFF181129),
    mathCardBorder = Color(0xFF3B2168),
    amberGold = Color(0xFFF59E0B),
    amberGoldSoft = Color(0xFFFBBF24),
    blockCardBg = Color(0xFF1F1808),
    blockCardBorder = Color(0xFF523C0E),
    alertRed = Color(0xFFEF4444),
    alertRedSoft = Color(0xFFF87171),
    alertRedBg = Color(0xFF240D0E),
    deepEmerald = Color(0xFF059669),
    emeraldBright = Color(0xFF34D399),
    emeraldLightBg = Color(0xFF0B241B),
    goldCrest = Color(0xFFF59E0B),
    goldWarm = Color(0xFFD97706),
    goldSoftBg = Color(0xFF261C07)
)

/**
 * Snapshot-backed theme holder so every existing token reference—including inside
 * DrawScope/Canvas lambdas—updates reactively when the user switches Light/Dark/System.
 */
object HikmatixThemeState {
    var mode by mutableStateOf(HikmatixThemeMode.SYSTEM)
        private set

    var isDark by mutableStateOf(true)
        private set

    val palette: HikmatixPalette
        get() = if (isDark) HikmatixOledDarkPalette else HikmatixLightPalette

    fun apply(mode: HikmatixThemeMode, resolvedIsDark: Boolean) {
        if (this.mode != mode) this.mode = mode
        if (this.isDark != resolvedIsDark) this.isDark = resolvedIsDark
    }
}

val LocalHikmatixPalette = staticCompositionLocalOf<HikmatixPalette> {
    HikmatixOledDarkPalette
}

// Reactive semantic tokens (automatically adapt between Light & OLED Dark)
val SurfaceWhite: Color get() = HikmatixThemeState.palette.surfaceWhite
val SurfaceSoft: Color get() = HikmatixThemeState.palette.surfaceSoft
val SurfaceCard: Color get() = HikmatixThemeState.palette.surfaceCard
val SurfaceMuted: Color get() = HikmatixThemeState.palette.surfaceMuted
val BorderLight: Color get() = HikmatixThemeState.palette.borderLight

val InkPrimary: Color get() = HikmatixThemeState.palette.inkPrimary
val InkSecondary: Color get() = HikmatixThemeState.palette.inkSecondary
val InkMuted: Color get() = HikmatixThemeState.palette.inkMuted

val NeonBlue: Color get() = HikmatixThemeState.palette.neonBlue
val NeonBlueSoft: Color get() = HikmatixThemeState.palette.neonBlueSoft
val AlarmCardBg: Color get() = HikmatixThemeState.palette.alarmCardBg
val AlarmCardBorder: Color get() = HikmatixThemeState.palette.alarmCardBorder

val GuardGreen: Color get() = HikmatixThemeState.palette.guardGreen
val GuardGreenSoft: Color get() = HikmatixThemeState.palette.guardGreenSoft
val ProtectionCardBg: Color get() = HikmatixThemeState.palette.protectionCardBg
val ProtectionCardBorder: Color get() = HikmatixThemeState.palette.protectionCardBorder

val NeonPurple: Color get() = HikmatixThemeState.palette.neonPurple
val NeonPurpleSoft: Color get() = HikmatixThemeState.palette.neonPurpleSoft
val MathCardBg: Color get() = HikmatixThemeState.palette.mathCardBg
val MathCardBorder: Color get() = HikmatixThemeState.palette.mathCardBorder

val AmberGold: Color get() = HikmatixThemeState.palette.amberGold
val AmberGoldSoft: Color get() = HikmatixThemeState.palette.amberGoldSoft
val BlockCardBg: Color get() = HikmatixThemeState.palette.blockCardBg
val BlockCardBorder: Color get() = HikmatixThemeState.palette.blockCardBorder

val AlertRed: Color get() = HikmatixThemeState.palette.alertRed
val AlertRedSoft: Color get() = HikmatixThemeState.palette.alertRedSoft
val AlertRedBg: Color get() = HikmatixThemeState.palette.alertRedBg

val DeepEmerald: Color get() = HikmatixThemeState.palette.deepEmerald
val EmeraldBright: Color get() = HikmatixThemeState.palette.emeraldBright
val EmeraldLightBg: Color get() = HikmatixThemeState.palette.emeraldLightBg
val GoldCrest: Color get() = HikmatixThemeState.palette.goldCrest
val GoldWarm: Color get() = HikmatixThemeState.palette.goldWarm
val GoldSoftBg: Color get() = HikmatixThemeState.palette.goldSoftBg

// Fixed high-contrast tokens (never invert — safe on buttons, hero banners & QR frames)
val PureWhite = Color(0xFFFFFFFF)
val DarkInk = Color(0xFF0A0A0C)
val EmeraldRich = Color(0xFF047857)
val GoldCream = Color(0xFFFEF3C7)
