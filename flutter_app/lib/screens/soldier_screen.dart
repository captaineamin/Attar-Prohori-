import 'package:flutter/material.dart';

import '../state/attar_controller.dart';

/// Phone-Only SOLDIER Prayer Guard (Android & iOS handhelds ONLY).
/// Includes ONLY the unbreakable 1–365 day Strict Mode Lock (no Custom Mission Timer,
/// no Scheduled Daily Lock).
class SoldierScreen extends StatelessWidget {
  const SoldierScreen({super.key, required this.controller});

  final AttarController controller;

  Future<void> _confirmActivateStrictLock(BuildContext context) async {
    final days = controller.soldierStrictSelectedDays;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Activate Unbreakable Strict Lock?'),
        content: Text(
          'Once enabled for ${AttarController.describeStrictDays(days)}, SOLDIER Prayer Guard cannot be turned off or shortened until the countdown finishes.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(ctx).pop(true),
            child: const Text('Lock Now'),
          ),
        ],
      ),
    );

    if (confirmed == true) {
      controller.activateSoldierStrictLock(days);
    }
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final isLocked = controller.isSoldierStrictLocked;
    final remaining = controller.soldierRemainingDuration;

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const Text(
          'SOLDIER Prayer Guard',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 4),
        Text(
          'Phone-Only • 1 to 365 Day Unbreakable Strict Mode',
          style: TextStyle(fontSize: 13, color: cs.onSurfaceVariant),
        ),
        const SizedBox(height: 16),

        Card(
          color: isLocked ? cs.primaryContainer : cs.surfaceContainer,
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              children: [
                Icon(
                  isLocked ? Icons.lock_rounded : Icons.verified_user_rounded,
                  size: 42,
                  color: cs.primary,
                ),
                const SizedBox(height: 8),
                Text(
                  isLocked
                      ? AttarController.formatStrictCountdown(remaining)
                      : 'Strict Mode Ready',
                  style: TextStyle(
                    fontSize: isLocked ? 34 : 20,
                    fontWeight: FontWeight.w900,
                    color: cs.onPrimaryContainer,
                    fontFeatures: const [FontFeature.tabularFigures()],
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  isLocked
                      ? 'Unbreakable lock active — cannot be turned off or shortened.'
                      : 'Choose 1 day up to 1 full year (365 days) below.',
                  textAlign: TextAlign.center,
                  style: TextStyle(fontSize: 12.5, color: cs.onSurfaceVariant),
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 16),

        Card(
          child: SwitchListTile(
            title: const Text(
              '5-Waqt Prayer Shield',
              style: TextStyle(fontWeight: FontWeight.w700),
            ),
            subtitle: Text(
              isLocked
                  ? 'Locked ON by active Strict Mode'
                  : 'Protect all 5 daily prayer windows',
            ),
            value: controller.soldierEnabled,
            onChanged: isLocked
                ? null
                : (v) => controller.trySetSoldierEnabled(v),
          ),
        ),
        const SizedBox(height: 16),

        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Duration: ${AttarController.describeStrictDays(controller.soldierStrictSelectedDays)}',
                  style: const TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: AttarController.soldierPresetDays
                      .map(
                        (d) => ChoiceChip(
                          label: Text(d == 365 ? '365d (1y)' : '${d}d'),
                          selected: controller.soldierStrictSelectedDays == d,
                          onSelected: (_) =>
                              controller.setSoldierSelectedDays(d),
                        ),
                      )
                      .toList(),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    IconButton.outlined(
                      tooltip: 'Decrease 1 day',
                      onPressed: () => controller.setSoldierSelectedDays(
                        controller.soldierStrictSelectedDays - 1,
                      ),
                      icon: const Icon(Icons.remove_rounded),
                    ),
                    Expanded(
                      child: Slider(
                        min: 1,
                        max: 365,
                        divisions: 364,
                        value: controller.soldierStrictSelectedDays.toDouble(),
                        label: '${controller.soldierStrictSelectedDays}d',
                        onChanged: (v) =>
                            controller.setSoldierSelectedDays(v.round()),
                      ),
                    ),
                    IconButton.outlined(
                      tooltip: 'Increase 1 day',
                      onPressed: () => controller.setSoldierSelectedDays(
                        controller.soldierStrictSelectedDays + 1,
                      ),
                      icon: const Icon(Icons.add_rounded),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: () => _confirmActivateStrictLock(context),
                    icon: const Icon(Icons.lock_clock_rounded),
                    label: Text(
                      isLocked
                          ? 'Extend Strict Lock (${controller.soldierStrictSelectedDays}d)'
                          : 'Activate Strict Lock (${controller.soldierStrictSelectedDays}d)',
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
