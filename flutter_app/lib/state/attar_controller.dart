import 'dart:async';
import 'dart:convert';
import 'dart:math';

import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../models/campus_models.dart';

class MathChallenge {
  const MathChallenge({
    required this.prompt,
    required this.answer,
  });

  final String prompt;
  final int answer;
}

class AttarController extends ChangeNotifier {
  static const _kThemeMode = 'attar_theme_mode';
  static const _kCampusPolicies = 'attar_campus_policies_v5';
  static const _kCampusRole = 'attar_campus_role_v5';
  static const _kBlockedDomains = 'attar_blocked_domains_v5';
  static const _kSoldierEnabled = 'attar_soldier_enabled_v5';
  static const _kSoldierLockedUntil = 'attar_soldier_strict_until_ms_v5';
  static const _kSoldierSelectedDays = 'attar_soldier_selected_days_v5';
  static const _kAlarmEnabled = 'attar_alarm_enabled_v5';
  static const _kAlarmTime = 'attar_alarm_time_v5';
  static const _kExamLock = 'attar_exam_lock_v5';
  static const _kDailyLimitMin = 'attar_daily_limit_min_v5';

  static const List<int> soldierPresetDays = [1, 3, 7, 14, 30, 90, 180, 365];

  SharedPreferences? _prefs;
  Timer? _focusTimer;
  Timer? _clockTimer;
  final Random _random = Random();

  ThemeMode themeMode = ThemeMode.dark;
  CampusRole campusRole = CampusRole.admin;
  CampusExtendedPolicies policies = const CampusExtendedPolicies();

  // Protection state
  List<String> blockedDomains = ['tiktok.com', 'reels.instagram.com'];
  bool examLockActive = false;
  int dailyLimitMinutes = 90;

  // Focus Sanctuary timer
  bool focusRunning = false;
  int focusDurationMinutes = 25;
  int focusRemainingSeconds = 25 * 60;

  // Phone-only: SOLDIER Prayer Guard (1-365 Day Unbreakable Strict Mode ONLY)
  bool soldierEnabled = false;
  int soldierStrictLockedUntilMs = 0;
  int soldierStrictSelectedDays = 30;

  // Phone-only: Smart Math Alarm
  bool alarmEnabled = true;
  TimeOfDay alarmTime = const TimeOfDay(hour: 5, minute: 10);
  int alarmDifficulty = 2; // 1 easy, 2 medium, 3 hard
  late MathChallenge currentChallenge;

  // Campus directory state (replace with Cloud Firestore streams after flutterfire configure)
  List<CampusClassRoom> classes = const [
    CampusClassRoom(
      id: 'cls_10a',
      name: 'Class 10 — Science A',
      code: 'SCI10A',
      teacherName: 'Ustadha Fatima',
      studentCount: 38,
    ),
    CampusClassRoom(
      id: 'cls_12b',
      name: 'HSC Batch — Arts',
      code: 'HSC12B',
      teacherName: 'Mr. Tariqul Islam',
      studentCount: 44,
    ),
    CampusClassRoom(
      id: 'cls_hifz',
      name: 'Tahfiz Morning Wing',
      code: 'HFZ01M',
      teacherName: 'Hafiz Abdullah',
      studentCount: 22,
    ),
  ];

  List<CampusStudent> students = const [
    CampusStudent(
      id: 'st_1',
      name: 'Ayaan Rahman',
      rollNumber: '101',
      className: 'Class 10 — Science A',
      screenMinutesToday: 42,
      blockedAttempts: 6,
      shieldHealthy: true,
    ),
    CampusStudent(
      id: 'st_2',
      name: 'Nusrat Jahan',
      rollNumber: '104',
      className: 'HSC Batch — Arts',
      screenMinutesToday: 65,
      blockedAttempts: 2,
      shieldHealthy: true,
    ),
    CampusStudent(
      id: 'st_3',
      name: 'Samiul Hasan',
      rollNumber: '112',
      className: 'Tahfiz Morning Wing',
      screenMinutesToday: 18,
      blockedAttempts: 0,
      shieldHealthy: false,
    ),
  ];

  List<CampusNotice> notices = const [
    CampusNotice(
      id: 'nt_1',
      title: 'Model Test Week Study Lock',
      body:
          'YouTube Study Mode and Reels Blocking remain mandatory during campus hours (9:00 AM – 2:00 PM).',
      priority: 'EXAM',
      createdAtLabel: 'Today, 08:30 AM',
    ),
  ];

  AttarController() {
    currentChallenge = _generateChallenge(alarmDifficulty);
    _clockTimer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (isSoldierStrictLocked) {
        notifyListeners();
      }
    });
  }

  Future<void> init() async {
    _prefs = await SharedPreferences.getInstance();
    final modeName = _prefs?.getString(_kThemeMode);
    if (modeName == 'light') themeMode = ThemeMode.light;
    if (modeName == 'system') themeMode = ThemeMode.system;

    final roleCode = _prefs?.getString(_kCampusRole);
    campusRole = CampusRole.values.firstWhere(
      (r) => r.code == roleCode,
      orElse: () => CampusRole.admin,
    );

    final rawPol = _prefs?.getString(_kCampusPolicies);
    if (rawPol != null && rawPol.isNotEmpty) {
      try {
        final decoded = jsonDecode(rawPol) as Map<String, dynamic>;
        policies = CampusExtendedPolicies.fromMap(decoded);
      } catch (_) {}
    }

    blockedDomains = _prefs?.getStringList(_kBlockedDomains) ?? blockedDomains;
    examLockActive = _prefs?.getBool(_kExamLock) ?? false;
    dailyLimitMinutes = _prefs?.getInt(_kDailyLimitMin) ?? 90;

    soldierEnabled = _prefs?.getBool(_kSoldierEnabled) ?? false;
    soldierStrictLockedUntilMs = _prefs?.getInt(_kSoldierLockedUntil) ?? 0;
    soldierStrictSelectedDays =
        (_prefs?.getInt(_kSoldierSelectedDays) ?? 30).clamp(1, 365);

    alarmEnabled = _prefs?.getBool(_kAlarmEnabled) ?? true;
    final savedTime = _prefs?.getString(_kAlarmTime);
    if (savedTime != null && savedTime.contains(':')) {
      final parts = savedTime.split(':');
      final h = int.tryParse(parts[0]) ?? 5;
      final m = int.tryParse(parts[1]) ?? 10;
      alarmTime = TimeOfDay(hour: h.clamp(0, 23), minute: m.clamp(0, 59));
    }

    notifyListeners();
  }

  @override
  void dispose() {
    _focusTimer?.cancel();
    _clockTimer?.cancel();
    super.dispose();
  }

  void setThemeMode(ThemeMode mode) {
    themeMode = mode;
    _prefs?.setString(_kThemeMode, mode.name);
    notifyListeners();
  }

  void setCampusRole(CampusRole role) {
    campusRole = role;
    _prefs?.setString(_kCampusRole, role.code);
    notifyListeners();
  }

  void updatePolicies(CampusExtendedPolicies next) {
    policies = next;
    _prefs?.setString(_kCampusPolicies, jsonEncode(next.toMap()));
    notifyListeners();
  }

  void setExamLock(bool value) {
    examLockActive = value;
    _prefs?.setBool(_kExamLock, value);
    notifyListeners();
  }

  void setDailyLimitMinutes(int minutes) {
    dailyLimitMinutes = minutes.clamp(0, 720);
    _prefs?.setInt(_kDailyLimitMin, dailyLimitMinutes);
    notifyListeners();
  }

  void addBlockedDomain(String raw) {
    final clean = raw
        .trim()
        .toLowerCase()
        .replaceFirst(RegExp(r'^https?://'), '')
        .replaceFirst('www.', '')
        .split('/')
        .first;
    if (clean.length < 4 || !clean.contains('.') || blockedDomains.contains(clean)) {
      return;
    }
    blockedDomains = [...blockedDomains, clean];
    _prefs?.setStringList(_kBlockedDomains, blockedDomains);
    notifyListeners();
  }

  void removeBlockedDomain(String domain) {
    blockedDomains = blockedDomains.where((d) => d != domain).toList();
    _prefs?.setStringList(_kBlockedDomains, blockedDomains);
    notifyListeners();
  }

  // Class / Student / Notice actions
  void toggleClassExamLock(String classId) {
    classes = classes
        .map((c) => c.id == classId ? c.copyWith(examLockActive: !c.examLockActive) : c)
        .toList();
    notifyListeners();
  }

  void toggleStudentPause(String studentId) {
    students = students
        .map((s) => s.id == studentId ? s.copyWith(paused: !s.paused) : s)
        .toList();
    notifyListeners();
  }

  void addNotice({
    required String title,
    required String body,
    required String priority,
  }) {
    final t = title.trim();
    final b = body.trim();
    if (t.isEmpty || b.isEmpty) return;
    final entry = CampusNotice(
      id: 'nt_${DateTime.now().millisecondsSinceEpoch}',
      title: t,
      body: b,
      priority: priority,
      createdAtLabel: 'Just now',
    );
    notices = [entry, ...notices];
    notifyListeners();
  }

  // Focus Sanctuary timer
  void setFocusDuration(int minutes) {
    if (focusRunning) return;
    focusDurationMinutes = minutes.clamp(5, 180);
    focusRemainingSeconds = focusDurationMinutes * 60;
    notifyListeners();
  }

  void toggleFocusTimer() {
    if (focusRunning) {
      _focusTimer?.cancel();
      focusRunning = false;
      notifyListeners();
      return;
    }
    if (focusRemainingSeconds <= 0) {
      focusRemainingSeconds = focusDurationMinutes * 60;
    }
    focusRunning = true;
    _focusTimer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (focusRemainingSeconds <= 1) {
        timer.cancel();
        focusRunning = false;
        focusRemainingSeconds = 0;
      } else {
        focusRemainingSeconds -= 1;
      }
      notifyListeners();
    });
    notifyListeners();
  }

  void resetFocusTimer() {
    _focusTimer?.cancel();
    focusRunning = false;
    focusRemainingSeconds = focusDurationMinutes * 60;
    notifyListeners();
  }

  // Phone-only: SOLDIER 1-365 Day Unbreakable Strict Lock
  bool get isSoldierStrictLocked =>
      soldierStrictLockedUntilMs > DateTime.now().millisecondsSinceEpoch;

  Duration get soldierRemainingDuration {
    final diff =
        soldierStrictLockedUntilMs - DateTime.now().millisecondsSinceEpoch;
    return diff > 0 ? Duration(milliseconds: diff) : Duration.zero;
  }

  void setSoldierSelectedDays(int days) {
    soldierStrictSelectedDays = days.clamp(1, 365);
    _prefs?.setInt(_kSoldierSelectedDays, soldierStrictSelectedDays);
    notifyListeners();
  }

  /// Monotonic lock: once active, duration can be extended but NEVER shortened or disabled.
  int activateSoldierStrictLock(int days) {
    final clamped = days.clamp(1, 365);
    final now = DateTime.now().millisecondsSinceEpoch;
    final requestedUntil = now + clamped * 86400000;
    final nextUntil = requestedUntil > soldierStrictLockedUntilMs
        ? requestedUntil
        : soldierStrictLockedUntilMs;

    soldierEnabled = true;
    soldierStrictSelectedDays = clamped;
    soldierStrictLockedUntilMs = nextUntil;
    _prefs?.setBool(_kSoldierEnabled, true);
    _prefs?.setInt(_kSoldierSelectedDays, clamped);
    _prefs?.setInt(_kSoldierLockedUntil, nextUntil);
    notifyListeners();
    return nextUntil;
  }

  bool trySetSoldierEnabled(bool value) {
    if (!value && isSoldierStrictLocked) {
      return false; // Unbreakable until countdown expires
    }
    soldierEnabled = value;
    _prefs?.setBool(_kSoldierEnabled, value);
    notifyListeners();
    return true;
  }

  static String formatStrictCountdown(Duration d) {
    final totalSeconds = d.inSeconds.clamp(0, 366 * 86400);
    final days = totalSeconds ~/ 86400;
    final hours = (totalSeconds % 86400) ~/ 3600;
    final minutes = (totalSeconds % 3600) ~/ 60;
    final seconds = totalSeconds % 60;
    final hh = hours.toString().padLeft(2, '0');
    final mm = minutes.toString().padLeft(2, '0');
    final ss = seconds.toString().padLeft(2, '0');
    return days > 0 ? '${days}d $hh:$mm:$ss' : '$hh:$mm:$ss';
  }

  static String describeStrictDays(int days) {
    final d = days.clamp(1, 365);
    if (d == 1) return '1 Day';
    if (d == 7) return '7 Days • 1 Week';
    if (d == 30) return '30 Days • 1 Month';
    if (d == 90) return '90 Days • 3 Months';
    if (d == 180) return '180 Days • 6 Months';
    if (d == 365) return '365 Days • 1 Full Year';
    return '$d Days';
  }

  // Phone-only: Smart Math Alarm
  void setAlarmEnabled(bool value) {
    alarmEnabled = value;
    _prefs?.setBool(_kAlarmEnabled, value);
    notifyListeners();
  }

  void setAlarmTime(TimeOfDay time) {
    alarmTime = time;
    _prefs?.setString(_kAlarmTime, '${time.hour}:${time.minute}');
    notifyListeners();
  }

  void setAlarmDifficulty(int level) {
    alarmDifficulty = level.clamp(1, 3);
    currentChallenge = _generateChallenge(alarmDifficulty);
    notifyListeners();
  }

  void refreshMathChallenge() {
    currentChallenge = _generateChallenge(alarmDifficulty);
    notifyListeners();
  }

  MathChallenge _generateChallenge(int difficulty) {
    switch (difficulty) {
      case 1:
        final a = 10 + _random.nextInt(30);
        final b = 5 + _random.nextInt(25);
        return MathChallenge(prompt: '$a + $b = ?', answer: a + b);
      case 3:
        final a = 12 + _random.nextInt(15);
        final b = 4 + _random.nextInt(9);
        final c = 10 + _random.nextInt(40);
        return MathChallenge(prompt: '($a × $b) + $c = ?', answer: a * b + c);
      default:
        final a = 6 + _random.nextInt(12);
        final b = 4 + _random.nextInt(10);
        final c = 5 + _random.nextInt(20);
        return MathChallenge(prompt: '$a × $b − $c = ?', answer: a * b - c);
    }
  }
}
