import 'package:flutter/material.dart';

import '../core/platform_capabilities.dart';
import '../state/attar_controller.dart';

class HomeScreen extends StatelessWidget {
  const HomeScreen({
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
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final p = controller.policies;
    final activeShields = [
      p.adultBlockForced,
      p.reelsBlockForced,
      p.dnsGuardForced,
      p.offlineShieldForced,
      p.nightCurfewForced,
      p.focusModeForced,
      p.strictAntiUninstallForced,
    ].where((v) => v).length;

    return ListView(
      padding: EdgeInsets.all(isWide ? 24 : 16),
      children: [
        // Flagship Hero Banner
        Container(
          padding: EdgeInsets.all(isWide ? 28 : 20),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(24),
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [
                Color(0xFF041B15),
                Color(0xFF073A2E),
                Color(0xFF047857),
              ],
            ),
            border: Border.all(
              color: const Color(0xFFF59E0B).withValues(alpha: 0.35),
            ),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(
                        horizontal: 10, vertical: 5),
                    decoration: BoxDecoration(
                      color: const Color(0xFFF59E0B).withValues(alpha: 0.2),
                      borderRadius: BorderRadius.circular(999),
                      border: Border.all(
                        color: const Color(0xFFF59E0B).withValues(alpha: 0.5),
                      ),
                    ),
                    child: Text(
                      allowPhoneOnly
                          ? 'PHONE EDITION • ALL MODULES'
                          : 'DESKTOP EDITION • CAMPUS SYNCED',
                      style: const TextStyle(
                        color: Color(0xFFFDE68A),
                        fontSize: 10.5,
                        fontWeight: FontWeight.w800,
                        letterSpacing: 0.6,
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              const Text(
                'আত্মার প্রহরী — Attar Prohori',
                style: TextStyle(
                  color: Colors.white,
                  fontSize: 24,
                  fontWeight: FontWeight.w900,
                  height: 1.2,
                ),
              ),
              const SizedBox(height: 6),
              Text(
                'Guard your focus, family, and campus across Android, iOS, macOS, and Windows with unified Material 3 protection.',
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.86),
                  fontSize: 13.5,
                  height: 1.4,
                ),
              ),
              const SizedBox(height: 18),
              Wrap(
                spacing: 10,
                runSpacing: 10,
                children: [
                  FilledButton.icon(
                    onPressed: () => onOpenRoute('campus'),
                    style: FilledButton.styleFrom(
                      backgroundColor: const Color(0xFFF59E0B),
                      foregroundColor: const Color(0xFF1E1403),
                    ),
                    icon: const Icon(Icons.school_rounded),
                    label: const Text('Open Campus Control'),
                  ),
                  OutlinedButton.icon(
                    onPressed: () => onOpenRoute('protection'),
                    style: OutlinedButton.styleFrom(
                      foregroundColor: Colors.white,
                      side: BorderSide(
                        color: Colors.white.withValues(alpha: 0.45),
                      ),
                    ),
                    icon: const Icon(Icons.shield_rounded),
                    label: Text('$activeShields / 7 Shields On'),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 20),

        // KPI Row
        LayoutBuilder(
          builder: (context, c) {
            final cols = PlatformCapabilities.gridColumns(c.maxWidth);
            final kpis = [
              _KpiCard(
                label: 'Active Shields',
                value: '$activeShields / 7',
                icon: Icons.shield_rounded,
                accent: cs.primary,
              ),
              _KpiCard(
                label: 'Study Target',
                value: p.studyTargetMinutes == 0
                    ? 'Off'
                    : '${p.studyTargetMinutes}m',
                icon: Icons.menu_book_rounded,
                accent: cs.secondary,
              ),
              _KpiCard(
                label: 'DNS Preset',
                value: p.dnsPreset.label,
                icon: Icons.dns_rounded,
                accent: cs.tertiary,
              ),
            ];
            if (cols == 1) {
              return Column(
                children: kpis
                    .map((w) => Padding(
                          padding: const EdgeInsets.only(bottom: 10),
                          child: w,
                        ))
                    .toList(),
              );
            }
            return Row(
              children: kpis
                  .map(
                    (w) => Expanded(
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 5),
                        child: w,
                      ),
                    ),
                  )
                  .toList(),
            );
          },
        ),
        const SizedBox(height: 20),

        Text(
          'QUICK COMMANDS',
          style: TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w800,
            color: cs.primary,
            letterSpacing: 0.8,
          ),
        ),
        const SizedBox(height: 10),

        Wrap(
          spacing: 12,
          runSpacing: 12,
          children: [
            _ActionTile(
              width: isWide ? 280 : double.infinity,
              title: 'Protection & DNS Guard',
              subtitle: 'Adult filter, Safe Web, Reels blocker',
              icon: Icons.shield_rounded,
              onTap: () => onOpenRoute('protection'),
            ),
            _ActionTile(
              width: isWide ? 280 : double.infinity,
              title: 'Focus Sanctuary',
              subtitle: 'Start ${controller.focusDurationMinutes}m deep session',
              icon: Icons.self_improvement_rounded,
              onTap: () => onOpenRoute('focus_mode'),
            ),
            _ActionTile(
              width: isWide ? 280 : double.infinity,
              title: 'Campus Control Hub',
              subtitle: 'Control all Attar Prohori features',
              icon: Icons.school_rounded,
              onTap: () => onOpenRoute('campus'),
            ),
            if (allowPhoneOnly) ...[
              _ActionTile(
                width: isWide ? 280 : double.infinity,
                title: 'SOLDIER Prayer Guard',
                subtitle: controller.isSoldierStrictLocked
                    ? 'Strict lock active: ${AttarController.formatStrictCountdown(controller.soldierRemainingDuration)}'
                    : '1–365 day strict mode lock',
                icon: Icons.verified_user_rounded,
                badge: 'PHONE ONLY',
                onTap: () => onOpenRoute('soldier'),
              ),
              _ActionTile(
                width: isWide ? 280 : double.infinity,
                title: 'Smart Math / QR Alarm',
                subtitle: controller.alarmEnabled
                    ? 'Next: ${controller.alarmTime.format(context)}'
                    : 'Alarm paused',
                icon: Icons.alarm_rounded,
                badge: 'PHONE ONLY',
                onTap: () => onOpenRoute('alarm'),
              ),
            ],
          ],
        ),
      ],
    );
  }
}

class _KpiCard extends StatelessWidget {
  const _KpiCard({
    required this.label,
    required this.value,
    required this.icon,
    required this.accent,
  });

  final String label;
  final String value;
  final IconData icon;
  final Color accent;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            Container(
              width: 42,
              height: 42,
              decoration: BoxDecoration(
                color: accent.withValues(alpha: 0.14),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, color: accent, size: 22),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    label,
                    style: TextStyle(fontSize: 12, color: cs.onSurfaceVariant),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    value,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _ActionTile extends StatelessWidget {
  const _ActionTile({
    required this.width,
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.onTap,
    this.badge,
  });

  final double width;
  final String title;
  final String subtitle;
  final IconData icon;
  final VoidCallback onTap;
  final String? badge;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return SizedBox(
      width: width,
      child: Card(
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Row(
              children: [
                Icon(icon, color: cs.primary, size: 24),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Flexible(
                            child: Text(
                              title,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                fontWeight: FontWeight.w700,
                                fontSize: 14.5,
                              ),
                            ),
                          ),
                          if (badge != null) ...[
                            const SizedBox(width: 6),
                            Container(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 6,
                                vertical: 2,
                              ),
                              decoration: BoxDecoration(
                                color: cs.secondaryContainer,
                                borderRadius: BorderRadius.circular(6),
                              ),
                              child: Text(
                                badge!,
                                style: TextStyle(
                                  fontSize: 9,
                                  fontWeight: FontWeight.w800,
                                  color: cs.onSecondaryContainer,
                                ),
                              ),
                            ),
                          ],
                        ],
                      ),
                      const SizedBox(height: 2),
                      Text(
                        subtitle,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontSize: 12,
                          color: cs.onSurfaceVariant,
                        ),
                      ),
                    ],
                  ),
                ),
                Icon(Icons.arrow_forward_rounded,
                    color: cs.onSurfaceVariant, size: 18),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
