import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';

/// Determines which Attar Prohori features are available on the current OS & screen class.
///
/// Rule requested by product spec:
/// - Smart Math / QR Alarm, SOLDIER Prayer Guard (1-365d Strict Mode), and Prayer Silence (DND)
///   are strictly **Phone-Only** (Android / iOS handhelds).
/// - On Windows, macOS, Linux, Web, or wide desktop-class viewports they are automatically hidden.
class PlatformCapabilities {
  const PlatformCapabilities._();

  static const double desktopBreakpoint = 840.0;
  static const double wideGridBreakpoint = 1120.0;

  static bool get isMobileOs {
    if (kIsWeb) return false;
    return defaultTargetPlatform == TargetPlatform.android ||
        defaultTargetPlatform == TargetPlatform.iOS;
  }

  static bool get isDesktopOs {
    if (kIsWeb) return false;
    return defaultTargetPlatform == TargetPlatform.macOS ||
        defaultTargetPlatform == TargetPlatform.windows ||
        defaultTargetPlatform == TargetPlatform.linux;
  }

  static String get platformLabel {
    if (kIsWeb) return 'Web';
    return switch (defaultTargetPlatform) {
      TargetPlatform.android => 'Android Phone',
      TargetPlatform.iOS => 'iPhone / iOS',
      TargetPlatform.macOS => 'macOS Desktop',
      TargetPlatform.windows => 'Windows Desktop',
      TargetPlatform.linux => 'Linux Desktop',
      TargetPlatform.fuchsia => 'Fuchsia',
    };
  }

  /// True only when running on Android/iOS with a handheld (non-desktop-wide) viewport.
  static bool supportsPhoneOnlyModules(double availableWidth) {
    if (!isMobileOs) return false;
    return availableWidth < desktopBreakpoint;
  }

  /// Uses Material 3 NavigationRail and multi-column grids on tablets & desktops.
  static bool isWideLayout(double availableWidth) {
    return availableWidth >= desktopBreakpoint || isDesktopOs && availableWidth >= 700;
  }

  static int gridColumns(double availableWidth) {
    if (availableWidth >= wideGridBreakpoint) return 3;
    if (availableWidth >= desktopBreakpoint) return 2;
    return 1;
  }

  static bool supportsPhoneOnlyFromContext(BuildContext context) {
    return supportsPhoneOnlyModules(MediaQuery.sizeOf(context).width);
  }
}
