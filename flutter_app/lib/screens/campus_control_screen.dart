import 'package:flutter/material.dart';

import '../core/platform_capabilities.dart';
import '../models/campus_models.dart';
import '../state/attar_controller.dart';

/// Updated Campus Control Hub — manages & launches ALL Attar Prohori features.
/// Automatically hides Phone-Only modules (Alarm, SOLDIER, Prayer Silence)
/// when running on Windows, macOS, or wide desktop viewports.
class CampusControlScreen extends StatefulWidget {
  const CampusControlScreen({
    super.key,
    required this.controller,
    required this.isWide,
    required this.allowPhoneOnly,
    required this.onOpenRoute,
  });

  final AttarController controller;
  final bool isWide;
  final bool allowPhoneOnly;
  final ValueChanged<String> onOpenRoute;

  @override
  State<CampusControlScreen> createState() => _CampusControlScreenState();
}

class _CampusControlScreenState extends State<CampusControlScreen> {
  int _tabIndex = 0;
  final TextEditingController _noticeTitle = TextEditingController();
  final TextEditingController _noticeBody = TextEditingController();
  String _noticePriority = 'NORMAL';

  static const _tabs = [
    ('Overview', Icons.dashboard_rounded),
    ('All Controls', Icons.tune_rounded),
    ('Classes', Icons.class_rounded),
    ('Students', Icons.groups_rounded),
    ('Notices', Icons.campaign_rounded),
  ];

  @override
  void dispose() {
    _noticeTitle.dispose();
    _noticeBody.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final role = widget.controller.campusRole;

    final body = switch (_tabIndex) {
      1 => _buildAllControlsTab(context),
      2 => _buildClassesTab(context),
      3 => _buildStudentsTab(context),
      4 => _buildNoticesTab(context),
      _ => _buildOverviewTab(context),
    };

    return Column(
      children: [
        Padding(
          padding: EdgeInsets.fromLTRB(
            widget.isWide ? 24 : 16,
            widget.isWide ? 20 : 12,
            widget.isWide ? 24 : 16,
            8,
          ),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'Campus Control Hub',
                      style:
                          TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
                    ),
                    Text(
                      'Control all Attar Prohori features across campus devices',
                      style: TextStyle(fontSize: 12.5, color: cs.onSurfaceVariant),
                    ),
                  ],
                ),
              ),
              DropdownButton<CampusRole>(
                value: role,
                borderRadius: BorderRadius.circular(14),
                underline: const SizedBox.shrink(),
                onChanged: (next) {
                  if (next != null) widget.controller.setCampusRole(next);
                },
                items: CampusRole.values
                    .map(
                      (r) => DropdownMenuItem(
                        value: r,
                        child: Text(
                          r.label,
                          style: const TextStyle(
                            fontSize: 13,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                    )
                    .toList(),
              ),
            ],
          ),
        ),
        SingleChildScrollView(
          scrollDirection: Axis.horizontal,
          padding: EdgeInsets.symmetric(
            horizontal: widget.isWide ? 24 : 16,
            vertical: 6,
          ),
          child: Row(
            children: List.generate(_tabs.length, (i) {
              final (label, icon) = _tabs[i];
              return Padding(
                padding: const EdgeInsets.only(right: 8),
                child: ChoiceChip(
                  avatar: Icon(icon, size: 17),
                  label: Text(label),
                  selected: _tabIndex == i,
                  onSelected: (_) => setState(() => _tabIndex = i),
                ),
              );
            }),
          ),
        ),
        Expanded(
          child: ListView(
            padding: EdgeInsets.all(widget.isWide ? 24 : 16),
            children: [body],
          ),
        ),
      ],
    );
  }

  Widget _buildOverviewTab(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final ctrl = widget.controller;
    final totalStudents = ctrl.students.length;
    final healthyCount = ctrl.students.where((s) => s.shieldHealthy).length;
    final totalBlocked =
        ctrl.students.fold<int>(0, (sum, s) => sum + s.blockedAttempts);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Card(
          color: cs.primaryContainer,
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Attar Model Campus',
                  style: TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w900,
                    color: cs.onPrimaryContainer,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  'Join Code: ATTAR26 • Role: ${ctrl.campusRole.label} • ${PlatformCapabilities.platformLabel}',
                  style: TextStyle(
                    fontSize: 12.5,
                    color: cs.onPrimaryContainer.withValues(alpha: 0.85),
                  ),
                ),
                const SizedBox(height: 14),
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  children: [
                    FilledButton.icon(
                      onPressed: () => setState(() => _tabIndex = 1),
                      icon: const Icon(Icons.tune_rounded),
                      label: const Text('Control All Features'),
                    ),
                    OutlinedButton.icon(
                      onPressed: ctrl.campusRole.isAdmin
                          ? () => ctrl.setExamLock(!ctrl.examLockActive)
                          : null,
                      icon: Icon(
                        ctrl.examLockActive
                            ? Icons.lock_rounded
                            : Icons.lock_open_rounded,
                      ),
                      label: Text(
                        ctrl.examLockActive
                            ? 'Exam Lock: ACTIVE'
                            : 'Start Exam Lock',
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 16),
        LayoutBuilder(
          builder: (context, c) {
            final cols = PlatformCapabilities.gridColumns(c.maxWidth);
            final cards = [
              _StatBox('Students', '$totalStudents', Icons.groups_rounded),
              _StatBox(
                'Healthy Shields',
                '$healthyCount / $totalStudents',
                Icons.verified_user_rounded,
              ),
              _StatBox('Blocks Today', '$totalBlocked', Icons.shield_rounded),
              _StatBox(
                'Daily Limit',
                ctrl.dailyLimitMinutes == 0
                    ? 'Off'
                    : '${ctrl.dailyLimitMinutes}m',
                Icons.timer_rounded,
              ),
            ];
            return GridView.count(
              crossAxisCount: cols == 1 ? 2 : 4,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              childAspectRatio: cols == 1 ? 1.85 : 1.75,
              children: cards,
            );
          },
        ),
      ],
    );
  }

  Widget _buildAllControlsTab(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final ctrl = widget.controller;
    final p = ctrl.policies;
    final isAdmin = ctrl.campusRole.isAdmin;
    final modules = CampusControlRegistry.forPlatform(
      allowPhoneOnly: widget.allowPhoneOnly,
    );

    final grouped = <String, List<CampusModuleEntry>>{};
    for (final m in modules) {
      grouped.putIfAbsent(m.category, () => []).add(m);
    }

    void update(CampusExtendedPolicies next) {
      if (!isAdmin) return;
      ctrl.updatePolicies(next);
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        if (!widget.allowPhoneOnly)
          Card(
            margin: const EdgeInsets.only(bottom: 14),
            color: cs.surfaceContainerHigh,
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Row(
                children: [
                  Icon(Icons.desktop_windows_rounded, color: cs.primary),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Text(
                      'Desktop / Wide layout active — Phone-only modules (Smart Alarm, SOLDIER Prayer Guard, Prayer Silence) are reserved for Android & iOS phones.',
                      style: TextStyle(fontSize: 12.5, color: cs.onSurfaceVariant),
                    ),
                  ),
                ],
              ),
            ),
          ),

        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Icon(Icons.admin_panel_settings_rounded, color: cs.primary),
                    const SizedBox(width: 8),
                    Text(
                      isAdmin
                          ? 'Remote Campus Feature Policies'
                          : 'Active Campus Policies (Read-Only)',
                      style: const TextStyle(
                        fontSize: 16,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                _policySwitch('Force Adult / Unsafe Web Shield',
                    p.adultBlockForced, isAdmin, (v) => update(p.copyWith(adultBlockForced: v))),
                _policySwitch('Lock Anti-Tamper Protection',
                    p.protectionLocked, isAdmin, (v) => update(p.copyWith(protectionLocked: v))),
                _policySwitch('Force DNS Guard (Family Safe)',
                    p.dnsGuardForced, isAdmin, (v) => update(p.copyWith(dnsGuardForced: v))),
                Padding(
                  padding: const EdgeInsets.only(bottom: 6),
                  child: Wrap(
                    spacing: 6,
                    runSpacing: 6,
                    children: DnsPreset.values
                        .map(
                          (preset) => ChoiceChip(
                            label: Text(preset.label),
                            selected: p.dnsPreset == preset,
                            onSelected: isAdmin
                                ? (_) => update(p.copyWith(dnsPreset: preset))
                                : null,
                          ),
                        )
                        .toList(),
                  ),
                ),
                _policySwitch('Force Offline Shield Suite',
                    p.offlineShieldForced, isAdmin, (v) => update(p.copyWith(offlineShieldForced: v))),
                _policySwitch('Force Block Reels / Shorts / TikTok',
                    p.reelsBlockForced, isAdmin, (v) => update(p.copyWith(reelsBlockForced: v))),
                _policySwitch('Force YouTube Study Mode',
                    p.youtubeStudyForced, isAdmin, (v) => update(p.copyWith(youtubeStudyForced: v))),
                _policySwitch('Force Focus Mode Sessions',
                    p.focusModeForced, isAdmin, (v) => update(p.copyWith(focusModeForced: v))),
                _policySwitch('Force Night Curfew Lock',
                    p.nightCurfewForced, isAdmin, (v) => update(p.copyWith(nightCurfewForced: v))),
                _policySwitch('Force Impulse Control (SIC)',
                    p.mindfulLoopForced, isAdmin, (v) => update(p.copyWith(mindfulLoopForced: v))),
                _policySwitch('Force Focus Digest Batching',
                    p.focusDigestForced, isAdmin, (v) => update(p.copyWith(focusDigestForced: v))),
                _policySwitch('Strict Anti-Uninstall Lock',
                    p.strictAntiUninstallForced, isAdmin, (v) => update(p.copyWith(strictAntiUninstallForced: v))),
                _policySwitch('Block Split-Screen & Floating Window',
                    p.strictSplitFloatingForced, isAdmin, (v) => update(p.copyWith(strictSplitFloatingForced: v))),
                _policySwitch('Enable Reading Room Access',
                    p.readingRoomEnabled, isAdmin, (v) => update(p.copyWith(readingRoomEnabled: v))),
                _policySwitch('Enable Hope & Motivation Center',
                    p.hopeCenterEnabled, isAdmin, (v) => update(p.copyWith(hopeCenterEnabled: v))),
                _policySwitch('Enable APIC Analytics Insights',
                    p.apicInsightsEnabled, isAdmin, (v) => update(p.copyWith(apicInsightsEnabled: v))),
                if (widget.allowPhoneOnly) ...[
                  const Divider(height: 20),
                  Text(
                    'PHONE-ONLY POLICIES',
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w800,
                      color: cs.secondary,
                    ),
                  ),
                  _policySwitch('Enforce Smart Math / QR Alarm',
                      p.smartAlarmForced, isAdmin, (v) => update(p.copyWith(smartAlarmForced: v))),
                  _policySwitch('Enforce SOLDIER Prayer Guard',
                      p.soldierPrayerForced, isAdmin, (v) => update(p.copyWith(soldierPrayerForced: v))),
                  _policySwitch('Enforce Prayer Silence (DND)',
                      p.prayerSilenceForced, isAdmin, (v) => update(p.copyWith(prayerSilenceForced: v))),
                ],
                const SizedBox(height: 10),
                Text(
                  'Daily Study Target: ${p.studyTargetMinutes == 0 ? "Off" : "${p.studyTargetMinutes}m"}',
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 6),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: [0, 30, 60, 120, 180, 240]
                      .map(
                        (m) => ChoiceChip(
                          label: Text(m == 0 ? 'Off' : '${m}m'),
                          selected: p.studyTargetMinutes == m,
                          onSelected: isAdmin
                              ? (_) => update(p.copyWith(studyTargetMinutes: m))
                              : null,
                        ),
                      )
                      .toList(),
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 20),

        // Direct Module Launchers (adaptive multi-column grid on desktop/tablet)
        ...grouped.entries.map((entry) {
          return Padding(
            padding: const EdgeInsets.only(bottom: 18),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  entry.key.toUpperCase(),
                  style: TextStyle(
                    fontSize: 11.5,
                    fontWeight: FontWeight.w800,
                    color: cs.primary,
                    letterSpacing: 0.8,
                  ),
                ),
                const SizedBox(height: 8),
                LayoutBuilder(
                  builder: (context, c) {
                    final cols = PlatformCapabilities.gridColumns(c.maxWidth);
                    return GridView.builder(
                      itemCount: entry.value.length,
                      shrinkWrap: true,
                      physics: const NeverScrollableScrollPhysics(),
                      gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                        crossAxisCount: cols,
                        crossAxisSpacing: 10,
                        mainAxisSpacing: 10,
                        mainAxisExtent: 74,
                      ),
                      itemBuilder: (context, i) {
                        final mod = entry.value[i];
                        return Card(
                          clipBehavior: Clip.antiAlias,
                          child: InkWell(
                            onTap: () => widget.onOpenRoute(mod.route),
                            child: Padding(
                              padding:
                                  const EdgeInsets.symmetric(horizontal: 14),
                              child: Row(
                                children: [
                                  Icon(mod.icon, color: cs.primary, size: 22),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: Column(
                                      mainAxisAlignment:
                                          MainAxisAlignment.center,
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          mod.title,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: const TextStyle(
                                            fontWeight: FontWeight.w700,
                                            fontSize: 13.5,
                                          ),
                                        ),
                                        Text(
                                          mod.subtitle,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: TextStyle(
                                            fontSize: 11.5,
                                            color: cs.onSurfaceVariant,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  Icon(
                                    Icons.arrow_forward_rounded,
                                    size: 18,
                                    color: cs.primary,
                                  ),
                                ],
                              ),
                            ),
                          ),
                        );
                      },
                    );
                  },
                ),
              ],
            ),
          );
        }),
      ],
    );
  }

  Widget _policySwitch(
    String label,
    bool value,
    bool editable,
    ValueChanged<bool> onChanged,
  ) {
    final cs = Theme.of(context).colorScheme;
    return ListTile(
      contentPadding: EdgeInsets.zero,
      dense: true,
      title: Text(label, style: const TextStyle(fontSize: 13.5)),
      trailing: editable
          ? Switch(value: value, onChanged: onChanged)
          : Icon(
              value ? Icons.check_circle_rounded : Icons.lock_outline_rounded,
              color: value ? cs.primary : cs.onSurfaceVariant,
              size: 20,
            ),
    );
  }

  Widget _buildClassesTab(BuildContext context) {
    final ctrl = widget.controller;
    final canEdit = ctrl.campusRole.isStaff;
    return Column(
      children: ctrl.classes
          .map(
            (c) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: Card(
                child: ListTile(
                  leading: const Icon(Icons.class_rounded),
                  title: Text(
                    c.name,
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                  subtitle: Text(
                    'Code: ${c.code} • ${c.teacherName} • ${c.studentCount} students',
                  ),
                  trailing: canEdit
                      ? FilterChip(
                          label: Text(
                            c.examLockActive ? 'Exam Lock ON' : 'Exam Lock',
                          ),
                          selected: c.examLockActive,
                          onSelected: (_) => ctrl.toggleClassExamLock(c.id),
                        )
                      : null,
                ),
              ),
            ),
          )
          .toList(),
    );
  }

  Widget _buildStudentsTab(BuildContext context) {
    final ctrl = widget.controller;
    final cs = Theme.of(context).colorScheme;
    final canPause = ctrl.campusRole.isStaff;
    return Column(
      children: ctrl.students
          .map(
            (s) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: Card(
                child: ListTile(
                  leading: CircleAvatar(
                    backgroundColor: s.shieldHealthy
                        ? cs.primaryContainer
                        : cs.errorContainer,
                    child: Icon(
                      s.shieldHealthy
                          ? Icons.shield_rounded
                          : Icons.warning_amber_rounded,
                      color: s.shieldHealthy ? cs.primary : cs.error,
                      size: 20,
                    ),
                  ),
                  title: Text(
                    '${s.name} (Roll ${s.rollNumber})',
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                  subtitle: Text(
                    '${s.className} • ${s.screenMinutesToday}m today • ${s.blockedAttempts} blocked',
                  ),
                  trailing: canPause
                      ? OutlinedButton(
                          onPressed: () => ctrl.toggleStudentPause(s.id),
                          child: Text(s.paused ? 'Resume' : 'Pause'),
                        )
                      : null,
                ),
              ),
            ),
          )
          .toList(),
    );
  }

  Widget _buildNoticesTab(BuildContext context) {
    final ctrl = widget.controller;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        if (ctrl.campusRole.isStaff)
          Card(
            margin: const EdgeInsets.only(bottom: 14),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Broadcast Campus Notice',
                    style: TextStyle(fontSize: 15, fontWeight: FontWeight.w800),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _noticeTitle,
                    decoration: const InputDecoration(hintText: 'Notice title'),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: _noticeBody,
                    maxLines: 2,
                    decoration: const InputDecoration(
                      hintText: 'Announcement details for students',
                    ),
                  ),
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Wrap(
                        spacing: 6,
                        children: ['NORMAL', 'EXAM', 'URGENT']
                            .map(
                              (pr) => ChoiceChip(
                                label: Text(pr),
                                selected: _noticePriority == pr,
                                onSelected: (_) =>
                                    setState(() => _noticePriority = pr),
                              ),
                            )
                            .toList(),
                      ),
                      const Spacer(),
                      FilledButton(
                        onPressed: () {
                          ctrl.addNotice(
                            title: _noticeTitle.text,
                            body: _noticeBody.text,
                            priority: _noticePriority,
                          );
                          _noticeTitle.clear();
                          _noticeBody.clear();
                        },
                        child: const Text('Post'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),
        ...ctrl.notices.map(
          (n) => Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: Card(
              child: ListTile(
                leading: const Icon(Icons.campaign_rounded),
                title: Text(
                  n.title,
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                subtitle: Text('${n.body}\n${n.priority} • ${n.createdAtLabel}'),
                isThreeLine: true,
              ),
            ),
          ),
        ),
      ],
    );
  }
}

class _StatBox extends StatelessWidget {
  const _StatBox(this.label, this.value, this.icon);
  final String label;
  final String value;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, color: cs.primary, size: 20),
            const Spacer(),
            Text(
              value,
              style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w900),
            ),
            Text(
              label,
              style: TextStyle(fontSize: 11.5, color: cs.onSurfaceVariant),
            ),
          ],
        ),
      ),
    );
  }
}
