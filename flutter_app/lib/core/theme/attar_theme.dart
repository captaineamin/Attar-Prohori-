import 'package:flutter/material.dart';

/// Attar Prohori Material 3 Emerald + Gold OLED Dark & Porcelain Light Themes.
class AttarTheme {
  const AttarTheme._();

  // Brand palette (aligned with Attar Prohori design system)
  static const Color deepEmerald = Color(0xFF047857);
  static const Color emeraldBright = Color(0xFF34D399);
  static const Color emeraldDarkBg = Color(0xFF0B241B);
  static const Color emeraldLightBg = Color(0xFFECFDF5);

  static const Color goldCrest = Color(0xFFF59E0B);
  static const Color goldWarm = Color(0xFFD97706);
  static const Color goldDarkBg = Color(0xFF261C07);
  static const Color goldLightBg = Color(0xFFFEF3C7);

  static const Color accentBlueLight = Color(0xFF2563EB);
  static const Color accentBlueDark = Color(0xFF60A5FA);

  static const Color oledBackground = Color(0xFF0A0A0C);
  static const Color oledSurface = Color(0xFF111114);
  static const Color oledCard = Color(0xFF16161A);
  static const Color oledCardHigh = Color(0xFF1E1E24);
  static const Color oledBorder = Color(0xFF27272A);

  static const Color lightBackground = Color(0xFFF8FAFC);
  static const Color lightSurface = Color(0xFFF1F5F9);
  static const Color lightCard = Color(0xFFFFFFFF);
  static const Color lightCardHigh = Color(0xFFE2E8F0);
  static const Color lightBorder = Color(0xFFE2E8F0);

  static ThemeData light() {
    const scheme = ColorScheme(
      brightness: Brightness.light,
      primary: deepEmerald,
      onPrimary: Colors.white,
      primaryContainer: emeraldLightBg,
      onPrimaryContainer: Color(0xFF024E39),
      secondary: goldWarm,
      onSecondary: Colors.white,
      secondaryContainer: goldLightBg,
      onSecondaryContainer: Color(0xFF78350F),
      tertiary: accentBlueLight,
      onTertiary: Colors.white,
      tertiaryContainer: Color(0xFFEFF6FF),
      onTertiaryContainer: Color(0xFF1E3A8A),
      error: Color(0xFFDC2626),
      onError: Colors.white,
      errorContainer: Color(0xFFFEF2F2),
      onErrorContainer: Color(0xFF991B1B),
      surface: lightCard,
      onSurface: Color(0xFF0F172A),
      onSurfaceVariant: Color(0xFF475569),
      surfaceContainerLowest: Colors.white,
      surfaceContainerLow: lightBackground,
      surfaceContainer: lightSurface,
      surfaceContainerHigh: Color(0xFFEDF2F7),
      surfaceContainerHighest: lightCardHigh,
      outline: lightBorder,
      outlineVariant: lightBorder,
      shadow: Colors.black,
      scrim: Colors.black,
      inverseSurface: Color(0xFF0F172A),
      onInverseSurface: Colors.white,
      inversePrimary: emeraldBright,
    );

    return _build(scheme, lightBackground);
  }

  static ThemeData dark() {
    const scheme = ColorScheme(
      brightness: Brightness.dark,
      primary: emeraldBright,
      onPrimary: Color(0xFF042218),
      primaryContainer: emeraldDarkBg,
      onPrimaryContainer: emeraldBright,
      secondary: goldCrest,
      onSecondary: Color(0xFF1E1403),
      secondaryContainer: goldDarkBg,
      onSecondaryContainer: Color(0xFFFCD34D),
      tertiary: accentBlueDark,
      onTertiary: Color(0xFF0B192C),
      tertiaryContainer: Color(0xFF0D1B2A),
      onTertiaryContainer: Color(0xFF93C5FD),
      error: Color(0xFFEF4444),
      onError: Colors.white,
      errorContainer: Color(0xFF240D0E),
      onErrorContainer: Color(0xFFFCA5A5),
      surface: oledCard,
      onSurface: Color(0xFFF4F4F5),
      onSurfaceVariant: Color(0xFFA1A1AA),
      surfaceContainerLowest: oledBackground,
      surfaceContainerLow: oledSurface,
      surfaceContainer: oledCard,
      surfaceContainerHigh: oledCardHigh,
      surfaceContainerHighest: Color(0xFF27272E),
      outline: oledBorder,
      outlineVariant: oledBorder,
      shadow: Colors.black,
      scrim: Colors.black,
      inverseSurface: Color(0xFFF4F4F5),
      onInverseSurface: Color(0xFF0A0A0C),
      inversePrimary: deepEmerald,
    );

    return _build(scheme, oledBackground);
  }

  static ThemeData _build(ColorScheme scheme, Color scaffoldBg) {
    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: scaffoldBg,
      visualDensity: VisualDensity.adaptivePlatformDensity,
      appBarTheme: AppBarTheme(
        backgroundColor: scaffoldBg,
        foregroundColor: scheme.onSurface,
        elevation: 0,
        scrolledUnderElevation: 0.5,
        centerTitle: false,
      ),
      cardTheme: CardThemeData(
        color: scheme.surfaceContainer,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(20),
          side: BorderSide(color: scheme.outlineVariant),
        ),
      ),
      chipTheme: ChipThemeData(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        side: BorderSide(color: scheme.outlineVariant),
      ),
      navigationRailTheme: NavigationRailThemeData(
        backgroundColor: scheme.surfaceContainerLow,
        indicatorColor: scheme.primaryContainer,
        selectedIconTheme: IconThemeData(color: scheme.primary),
        selectedLabelTextStyle: TextStyle(
          color: scheme.primary,
          fontWeight: FontWeight.w700,
        ),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: scheme.surfaceContainerLow,
        indicatorColor: scheme.primaryContainer,
        labelTextStyle: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return TextStyle(
            fontSize: 11.5,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
            color: selected ? scheme.primary : scheme.onSurfaceVariant,
          );
        }),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: scheme.surfaceContainerHigh,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: scheme.outlineVariant),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: scheme.outlineVariant),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: scheme.primary, width: 1.6),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size(48, 48),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
          ),
          textStyle: const TextStyle(fontWeight: FontWeight.w700),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size(48, 48),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
          ),
        ),
      ),
    );
  }
}
