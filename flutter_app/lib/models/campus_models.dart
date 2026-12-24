import 'package:flutter/material.dart';

enum CampusRole {
  admin('INSTITUTION_ADMIN', 'Principal / Admin'),
  teacher('TEACHER', 'Teacher'),
  student('STUDENT', 'Student');

  const CampusRole(this.code, this.label);
  final String code;
  final String label;

  bool get isStaff => this == CampusRole.admin || this == CampusRole.teacher;
  bool get isAdmin => this == CampusRole.admin;
}

enum DnsPreset {
  adguardFamily('ADGUARD_FAMILY', 'AdGuard Family', '94.140.14.15'),
  cloudflareFamily('CLOUDFLARE_FAMILY', 'Cloudflare Family', '1.1.1.3'),
  openDnsFamily('OPENDNS_FAMILY', 'OpenDNS Family', '208.67.222.123'),
  cleanBrowsing('CLEANBROWSING_FAMILY', 'CleanBrowsing', '185.228.168.168');

  const DnsPreset(this.code, this.label, this.ip);
  final String code;
  final String label;
  final String ip;

  static DnsPreset fromCode(String? code) {
    return DnsPreset.values.firstWhere(
      (p) => p.code == code,
      orElse: () => DnsPreset.adguardFamily,
    );
  }
}

/// Complete Attar Prohori feature policy synchronized from Campus Control.
/// Matches Firestore schema (`institutions/{instId}.extendedPolicies`).
class CampusExtendedPolicies {
  const CampusExtendedPolicies({
    this.adultBlockForced = true,
    this.protectionLocked = true,
    this.reelsBlockForced = true,
    this.youtubeStudyForced = false,
    this.dnsGuardForced = false,
    this.dnsPreset = DnsPreset.adguardFamily,
    this.offlineShieldForced = false,
    this.focusModeForced = false,
    this.nightCurfewForced = false,
    this.mindfulLoopForced = false,
    this.focusDigestForced = false,
    this.strictAntiUninstallForced = false,
    this.strictSplitFloatingForced = false,
    this.studyTargetMinutes = 120,
    this.readingRoomEnabled = true,
    this.hopeCenterEnabled = true,
    this.apicInsightsEnabled = true,
    // Phone-only hardware/mobile policies (hidden on Windows/macOS/desktop)
    this.smartAlarmForced = false,
    this.soldierPrayerForced = false,
    this.prayerSilenceForced = false,
  });

  final bool adultBlockForced;
  final bool protectionLocked;
  final bool reelsBlockForced;
  final bool youtubeStudyForced;
  final bool dnsGuardForced;
  final DnsPreset dnsPreset;
  final bool offlineShieldForced;
  final bool focusModeForced;
  final bool nightCurfewForced;
  final bool mindfulLoopForced;
  final bool focusDigestForced;
  final bool strictAntiUninstallForced;
  final bool strictSplitFloatingForced;
  final int studyTargetMinutes;
  final bool readingRoomEnabled;
  final bool hopeCenterEnabled;
  final bool apicInsightsEnabled;
  final bool smartAlarmForced;
  final bool soldierPrayerForced;
  final bool prayerSilenceForced;

  CampusExtendedPolicies copyWith({
    bool? adultBlockForced,
    bool? protectionLocked,
    bool? reelsBlockForced,
    bool? youtubeStudyForced,
    bool? dnsGuardForced,
    DnsPreset? dnsPreset,
    bool? offlineShieldForced,
    bool? focusModeForced,
    bool? nightCurfewForced,
    bool? mindfulLoopForced,
    bool? focusDigestForced,
    bool? strictAntiUninstallForced,
    bool? strictSplitFloatingForced,
    int? studyTargetMinutes,
    bool? readingRoomEnabled,
    bool? hopeCenterEnabled,
    bool? apicInsightsEnabled,
    bool? smartAlarmForced,
    bool? soldierPrayerForced,
    bool? prayerSilenceForced,
  }) {
    return CampusExtendedPolicies(
      adultBlockForced: adultBlockForced ?? this.adultBlockForced,
      protectionLocked: protectionLocked ?? this.protectionLocked,
      reelsBlockForced: reelsBlockForced ?? this.reelsBlockForced,
      youtubeStudyForced: youtubeStudyForced ?? this.youtubeStudyForced,
      dnsGuardForced: dnsGuardForced ?? this.dnsGuardForced,
      dnsPreset: dnsPreset ?? this.dnsPreset,
      offlineShieldForced: offlineShieldForced ?? this.offlineShieldForced,
      focusModeForced: focusModeForced ?? this.focusModeForced,
      nightCurfewForced: nightCurfewForced ?? this.nightCurfewForced,
      mindfulLoopForced: mindfulLoopForced ?? this.mindfulLoopForced,
      focusDigestForced: focusDigestForced ?? this.focusDigestForced,
      strictAntiUninstallForced:
          strictAntiUninstallForced ?? this.strictAntiUninstallForced,
      strictSplitFloatingForced:
          strictSplitFloatingForced ?? this.strictSplitFloatingForced,
      studyTargetMinutes:
          (studyTargetMinutes ?? this.studyTargetMinutes).clamp(0, 480),
      readingRoomEnabled: readingRoomEnabled ?? this.readingRoomEnabled,
      hopeCenterEnabled: hopeCenterEnabled ?? this.hopeCenterEnabled,
      apicInsightsEnabled: apicInsightsEnabled ?? this.apicInsightsEnabled,
      smartAlarmForced: smartAlarmForced ?? this.smartAlarmForced,
      soldierPrayerForced: soldierPrayerForced ?? this.soldierPrayerForced,
      prayerSilenceForced: prayerSilenceForced ?? this.prayerSilenceForced,
    );
  }

  Map<String, dynamic> toMap() => {
        'adultBlockForced': adultBlockForced,
        'protectionLocked': protectionLocked,
        'reelsBlockForced': reelsBlockForced,
        'youtubeStudyForced': youtubeStudyForced,
        'dnsGuardForced': dnsGuardForced,
        'dnsPreset': dnsPreset.code,
        'offlineShieldForced': offlineShieldForced,
        'focusModeForced': focusModeForced,
        'nightCurfewForced': nightCurfewForced,
        'mindfulLoopForced': mindfulLoopForced,
        'focusDigestForced': focusDigestForced,
        'strictAntiUninstallForced': strictAntiUninstallForced,
        'strictSplitFloatingForced': strictSplitFloatingForced,
        'studyTargetMinutes': studyTargetMinutes.clamp(0, 480),
        'readingRoomEnabled': readingRoomEnabled,
        'hopeCenterEnabled': hopeCenterEnabled,
        'apicInsightsEnabled': apicInsightsEnabled,
        'smartAlarmForced': smartAlarmForced,
        'soldierPrayerForced': soldierPrayerForced,
        'prayerSilenceForced': prayerSilenceForced,
      };

  factory CampusExtendedPolicies.fromMap(Map<String, dynamic>? raw) {
    if (raw == null || raw.isEmpty) return const CampusExtendedPolicies();
    bool b(String k, bool d) => raw[k] is bool ? raw[k] as bool : d;
    int i(String k, int d) => raw[k] is num ? (raw[k] as num).toInt() : d;
    return CampusExtendedPolicies(
      adultBlockForced: b('adultBlockForced', true),
      protectionLocked: b('protectionLocked', true),
      reelsBlockForced: b('reelsBlockForced', true),
      youtubeStudyForced: b('youtubeStudyForced', false),
      dnsGuardForced: b('dnsGuardForced', false),
      dnsPreset: DnsPreset.fromCode(raw['dnsPreset'] as String?),
      offlineShieldForced: b('offlineShieldForced', false),
      focusModeForced: b('focusModeForced', false),
      nightCurfewForced: b('nightCurfewForced', false),
      mindfulLoopForced: b('mindfulLoopForced', false),
      focusDigestForced: b('focusDigestForced', false),
      strictAntiUninstallForced: b('strictAntiUninstallForced', false),
      strictSplitFloatingForced: b('strictSplitFloatingForced', false),
      studyTargetMinutes: i('studyTargetMinutes', 120).clamp(0, 480),
      readingRoomEnabled: b('readingRoomEnabled', true),
      hopeCenterEnabled: b('hopeCenterEnabled', true),
      apicInsightsEnabled: b('apicInsightsEnabled', true),
      smartAlarmForced: b('smartAlarmForced', false),
      soldierPrayerForced: b('soldierPrayerForced', false),
      prayerSilenceForced: b('prayerSilenceForced', false),
    );
  }
}

class CampusModuleEntry {
  const CampusModuleEntry({
    required this.route,
    required this.title,
    required this.subtitle,
    required this.category,
    required this.icon,
    this.isPhoneOnly = false,
  });

  final String route;
  final String title;
  final String subtitle;
  final String category;
  final IconData icon;
  final bool isPhoneOnly;
}

class CampusControlRegistry {
  const CampusControlRegistry._();

  static const List<CampusModuleEntry> allModules = [
    // Protection & Web (Cross-Platform)
    CampusModuleEntry(
      route: 'protection',
      title: 'Protection & DNS Guard',
      subtitle: 'Adult filter, Safe Web & Reels guard',
      category: 'Protection',
      icon: Icons.shield_rounded,
    ),
    CampusModuleEntry(
      route: 'app_block',
      title: 'App Block',
      subtitle: 'Block distracting & gaming apps',
      category: 'Protection',
      icon: Icons.block_rounded,
    ),
    CampusModuleEntry(
      route: 'offline_shield',
      title: 'Offline Shield Suite',
      subtitle: 'Local DNS filter, Detox Veil & posture',
      category: 'Protection',
      icon: Icons.wifi_protected_setup_rounded,
    ),
    CampusModuleEntry(
      route: 'activation_guide',
      title: '7-Step Activation',
      subtitle: 'Platform permissions, DNS & setup checks',
      category: 'Protection',
      icon: Icons.checklist_rounded,
    ),

    // Study & Focus (Cross-Platform)
    CampusModuleEntry(
      route: 'focus_mode',
      title: 'Focus Sanctuary',
      subtitle: 'Deep focus sessions & calm soundscapes',
      category: 'Study & Focus',
      icon: Icons.self_improvement_rounded,
    ),
    CampusModuleEntry(
      route: 'study_lock',
      title: 'Study Lock',
      subtitle: 'Daily target, exam countdown & plan',
      category: 'Study & Focus',
      icon: Icons.menu_book_rounded,
    ),
    CampusModuleEntry(
      route: 'youtube_study',
      title: 'YouTube Study Mode',
      subtitle: 'Academic channels & Shorts blocker',
      category: 'Study & Focus',
      icon: Icons.play_lesson_rounded,
    ),
    CampusModuleEntry(
      route: 'night_curfew',
      title: 'Night Curfew Lock',
      subtitle: 'Communication-only bedtime curfew',
      category: 'Study & Focus',
      icon: Icons.bedtime_rounded,
    ),
    CampusModuleEntry(
      route: 'mindful_loop',
      title: 'Impulse Control (SIC)',
      subtitle: 'Break mindless loops & pickups',
      category: 'Study & Focus',
      icon: Icons.psychology_rounded,
    ),

    // Insights & Care (Cross-Platform)
    CampusModuleEntry(
      route: 'apic_dashboard',
      title: 'APIC Intelligence',
      subtitle: 'Focus & distraction analytics',
      category: 'Insights & Care',
      icon: Icons.insights_rounded,
    ),
    CampusModuleEntry(
      route: 'ap_hif_hub',
      title: 'AP-HIF Lab',
      subtitle: 'Adaptive habit friction engine',
      category: 'Insights & Care',
      icon: Icons.science_rounded,
    ),
    CampusModuleEntry(
      route: 'hope_center',
      title: 'Hope & Motivation',
      subtitle: 'Daily reminders & reflection feed',
      category: 'Insights & Care',
      icon: Icons.auto_awesome_rounded,
    ),
    CampusModuleEntry(
      route: 'usage_report',
      title: 'Usage Report',
      subtitle: 'Daily screen time & block metrics',
      category: 'Insights & Care',
      icon: Icons.bar_chart_rounded,
    ),
    CampusModuleEntry(
      route: 'weekly_report',
      title: 'Weekly Report',
      subtitle: '7-day trend summary & streak',
      category: 'Insights & Care',
      icon: Icons.calendar_view_week_rounded,
    ),
    CampusModuleEntry(
      route: 'schedule',
      title: 'App Schedule',
      subtitle: 'Timed daily app & site rules',
      category: 'Insights & Care',
      icon: Icons.schedule_rounded,
    ),
    CampusModuleEntry(
      route: 'parental_control',
      title: 'Parent & Kids Control',
      subtitle: 'Family safety pairing & PIN lock',
      category: 'Insights & Care',
      icon: Icons.family_restroom_rounded,
    ),
    CampusModuleEntry(
      route: 'sacred_tools',
      title: 'Sacred Tools',
      subtitle: 'Tasbih, Reading Room & quiet hours',
      category: 'Insights & Care',
      icon: Icons.mosque_rounded,
    ),
    CampusModuleEntry(
      route: 'settings',
      title: 'Settings & Sync',
      subtitle: 'Theme, backup & cross-device sync',
      category: 'Insights & Care',
      icon: Icons.settings_rounded,
    ),

    // Phone-Only Mobile Modules (automatically excluded on Windows / macOS / wide desktop)
    CampusModuleEntry(
      route: 'alarm',
      title: 'Smart Math / QR Alarm',
      subtitle: 'Morning wake-up math challenge',
      category: 'Phone Only',
      icon: Icons.alarm_rounded,
      isPhoneOnly: true,
    ),
    CampusModuleEntry(
      route: 'soldier',
      title: 'SOLDIER Prayer Guard',
      subtitle: '1–365 day strict unbreakable lock',
      category: 'Phone Only',
      icon: Icons.verified_user_rounded,
      isPhoneOnly: true,
    ),
    CampusModuleEntry(
      route: 'prayer_silence',
      title: 'Prayer Silence (DND)',
      subtitle: 'Auto-silent phone during waqt',
      category: 'Phone Only',
      icon: Icons.notifications_off_rounded,
      isPhoneOnly: true,
    ),
  ];

  static List<CampusModuleEntry> forPlatform({required bool allowPhoneOnly}) {
    if (allowPhoneOnly) return allModules;
    return allModules.where((m) => !m.isPhoneOnly).toList(growable: false);
  }
}

class CampusClassRoom {
  const CampusClassRoom({
    required this.id,
    required this.name,
    required this.code,
    required this.teacherName,
    required this.studentCount,
    this.examLockActive = false,
  });

  final String id;
  final String name;
  final String code;
  final String teacherName;
  final int studentCount;
  final bool examLockActive;

  CampusClassRoom copyWith({bool? examLockActive}) => CampusClassRoom(
        id: id,
        name: name,
        code: code,
        teacherName: teacherName,
        studentCount: studentCount,
        examLockActive: examLockActive ?? this.examLockActive,
      );
}

class CampusStudent {
  const CampusStudent({
    required this.id,
    required this.name,
    required this.rollNumber,
    required this.className,
    required this.screenMinutesToday,
    required this.blockedAttempts,
    this.shieldHealthy = true,
    this.paused = false,
  });

  final String id;
  final String name;
  final String rollNumber;
  final String className;
  final int screenMinutesToday;
  final int blockedAttempts;
  final bool shieldHealthy;
  final bool paused;

  CampusStudent copyWith({bool? paused}) => CampusStudent(
        id: id,
        name: name,
        rollNumber: rollNumber,
        className: className,
        screenMinutesToday: screenMinutesToday,
        blockedAttempts: blockedAttempts,
        shieldHealthy: shieldHealthy,
        paused: paused ?? this.paused,
      );
}

class CampusNotice {
  const CampusNotice({
    required this.id,
    required this.title,
    required this.body,
    required this.priority,
    required this.createdAtLabel,
  });

  final String id;
  final String title;
  final String body;
  final String priority; // NORMAL, EXAM, URGENT
  final String createdAtLabel;
}
