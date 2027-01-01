package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class HikmatixThemeMode(val code: String, val label: String) {
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromCode(code: String?): HikmatixThemeMode {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DARK
        }
    }
}

/**
 * Tactical Cyber-Sanctuary core identity tokens:
 * obsidian black, slate glass, electric cyan, emerald, amber gold, crimson alert,
 * sapphire calm, and soft gold.
 */
object TacticalCyberSanctuary {
    val ObsidianBg = Color(0xFF0A0E17)        // Deep blue-black (never flat #000000)
    val DeepSlate = Color(0xFF0F1626)         // Soft ambient depth layer
    val SlateGlass = Color(0xFF131C2E)        // Frosted glass card surface
    val SlateElevated = Color(0xFF1B2740)     // Elevated interactive chip/track
    val GlassBorder = Color(0xFF233352)       // Subtle luminous hairline border
    val ElectricCyan = Color(0xFF00F5D4)
    val SanctuaryEmerald = Color(0xFF10B981)
    val TacticalAmber = Color(0xFFF59E0B)
    val CrimsonAlert = Color(0xFFEF4444)
    val SapphireCalm = Color(0xFF3B82F6)
    val SoftGold = Color(0xFFFBBF24)
    val IndigoNight = Color(0xFF6366F1)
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

// Vibrant Crisp White, Emerald-Teal & Luminous Gold Light Palette (WCAG High Contrast)
val HikmatixLightPalette = HikmatixPalette(
    isDark = false,
    surfaceWhite = Color(0xFFFFFFFF),     // Pure crisp radiant white background
    surfaceSoft = Color(0xFFF3F8F6),      // Airy mint-tinted pill/header surface
    surfaceCard = Color(0xFFFFFFFF),      // Clean elevated card
    surfaceMuted = Color(0xFFE6F0EC),     // Fresh soft track/chip
    borderLight = Color(0xFFDCE7E2),      // Crisp delicate mint-slate hairline
    inkPrimary = Color(0xFF0B1F1A),       // Deep crisp forest-slate (~16:1)
    inkSecondary = Color(0xFF3A554E),     // Clean readable teal-slate (~7.5:1)
    inkMuted = Color(0xFF5D766F),         // Soft slate (~4.9:1)
    neonBlue = Color(0xFF0284C7),         // Vibrant sky-sapphire
    neonBlueSoft = Color(0xFF0369A1),
    alarmCardBg = Color(0xFFF0F9FF),
    alarmCardBorder = Color(0xFFBAE6FD),
    guardGreen = Color(0xFF059669),       // Lively emerald
    guardGreenSoft = Color(0xFF047857),
    protectionCardBg = Color(0xFFECFDF5),
    protectionCardBorder = Color(0xFF6EE7B7),
    neonPurple = Color(0xFF0D9488),       // Clean fresh teal (replaces clashing purple on white)
    neonPurpleSoft = Color(0xFF0F766E),
    mathCardBg = Color(0xFFF0FDFA),
    mathCardBorder = Color(0xFF99F6E4),
    amberGold = Color(0xFFF59E0B),        // Warm radiant gold
    amberGoldSoft = Color(0xFFD97706),
    blockCardBg = Color(0xFFFFFBEB),
    blockCardBorder = Color(0xFFFCD34D),
    alertRed = Color(0xFFEF4444),         // Crisp coral-red
    alertRedSoft = Color(0xFFDC2626),
    alertRedBg = Color(0xFFFEF2F2),
    deepEmerald = Color(0xFF059669),      // Vibrant primary emerald matching pure white
    emeraldBright = Color(0xFF10B981),
    emeraldLightBg = Color(0xFFECFDF5),
    goldCrest = Color(0xFFF59E0B),
    goldWarm = Color(0xFFD97706),
    goldSoftBg = Color(0xFFFEF3C7)
)

// Tactical Cyber-Sanctuary Palette — Deep Obsidian, Slate Glass & Electric Cyan
val HikmatixOledDarkPalette = HikmatixPalette(
    isDark = true,
    surfaceWhite = TacticalCyberSanctuary.ObsidianBg,     // #070A0F Deep Obsidian
    surfaceSoft = TacticalCyberSanctuary.DeepSlate,       // #0D131F Recessed Slate
    surfaceCard = TacticalCyberSanctuary.SlateGlass,      // #111622 Translucent Slate Card
    surfaceMuted = TacticalCyberSanctuary.SlateElevated,  // #182235 Elevated Chip/Track
    borderLight = TacticalCyberSanctuary.GlassBorder,     // #1E2D45 Luminous Hairline Border
    inkPrimary = Color(0xFFF1F5F9),                       // Slate-100 crisp readability
    inkSecondary = Color(0xFF94A3B8),                     // Slate-400 clean contrast
    inkMuted = Color(0xFF64748B),                         // Slate-500 muted metadata
    neonBlue = TacticalCyberSanctuary.SapphireCalm,       // #3B82F6 Sacred/Focus Sapphire
    neonBlueSoft = Color(0xFF60A5FA),
    alarmCardBg = Color(0xFF0C182B),
    alarmCardBorder = Color(0xFF1D4ED8),
    guardGreen = TacticalCyberSanctuary.SanctuaryEmerald, // #10B981 Protection Emerald
    guardGreenSoft = TacticalCyberSanctuary.ElectricCyan, // #00F5D4 Electric Cyan
    protectionCardBg = Color(0xFF081D1A),
    protectionCardBorder = Color(0xFF0F766E),
    neonPurple = TacticalCyberSanctuary.IndigoNight,      // #6366F1 Night Curfew Indigo
    neonPurpleSoft = Color(0xFF818CF8),
    mathCardBg = Color(0xFF13152A),
    mathCardBorder = Color(0xFF3730A3),
    amberGold = TacticalCyberSanctuary.TacticalAmber,     // #F59E0B Friction Amber Gold
    amberGoldSoft = TacticalCyberSanctuary.SoftGold,      // #FBBF24 Soft Gold
    blockCardBg = Color(0xFF1E170A),
    blockCardBorder = Color(0xFF78350F),
    alertRed = TacticalCyberSanctuary.CrimsonAlert,       // #EF4444 Crimson Threat Red
    alertRedSoft = Color(0xFFF87171),
    alertRedBg = Color(0xFF260D12),
    deepEmerald = TacticalCyberSanctuary.SanctuaryEmerald,
    emeraldBright = TacticalCyberSanctuary.ElectricCyan,
    emeraldLightBg = Color(0xFF072320),
    goldCrest = TacticalCyberSanctuary.SoftGold,
    goldWarm = TacticalCyberSanctuary.TacticalAmber,
    goldSoftBg = Color(0xFF241B08)
)

/**
 * Snapshot-backed theme holder so every existing token reference—including inside
 * DrawScope/Canvas lambdas—updates reactively when the user switches Light or Dark.
 */
object HikmatixThemeState {
    var mode by mutableStateOf(HikmatixThemeMode.DARK)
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
