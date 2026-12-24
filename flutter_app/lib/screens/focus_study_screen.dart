import 'package:flutter/material.dart';

import '../state/attar_controller.dart';

class FocusStudyScreen extends StatelessWidget {
  const FocusStudyScreen({
    super.key,
    required this.controller,
    required this.isWide,
  });

  final AttarController controller;
  final bool isWide;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final p = controller.policies;
    final mins = controller.focusRemainingSeconds ~/ 60;
    final secs = controller.focusRemainingSeconds % 60;
    final timeStr =
        '${mins.toString().padLeft(2, '0')}:${secs.toString().padLeft(2, '0')}';

    return ListView(
      padding: EdgeInsets.all(isWide ? 24 : 16),
      children: [
        const Text(
          'Focus Sanctuary & Study Lock',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              children: [
                Text(
                  timeStr,
                  style: TextStyle(
                    fontSize: isWide ? 60 : 48,
                    fontWeight: FontWeight.w900,
                    color: cs.primary,
                    fontFeatures: const [FontFeature.tabularFigures()],
                  ),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  alignment: WrapAlignment.center,
                  children: [15, 25, 45, 60, 90, 120]
                      .map(
                        (m) => ChoiceChip(
                          label: Text('${m}m'),
                          selected: controller.focusDurationMinutes == m,
                          onSelected: controller.focusRunning
                              ? null
                              : (_) => controller.setFocusDuration(m),
                        ),
                      )
                      .toList(),
                ),
                const SizedBox(height: 16),
                Wrap(
                  spacing: 12,
                  children: [
                    FilledButton.icon(
                      onPressed: controller.toggleFocusTimer,
                      icon: Icon(
                        controller.focusRunning
                            ? Icons.pause_rounded
                            : Icons.play_arrow_rounded,
                      ),
                      label: Text(
                        controller.focusRunning ? 'Pause Session' : 'Start Focus',
                      ),
                    ),
                    OutlinedButton.icon(
                      onPressed: controller.resetFocusTimer,
                      icon: const Icon(Icons.refresh_rounded),
                      label: const Text('Reset'),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('YouTube Study Mode'),
                  subtitle: const Text('Allow educational channels only'),
                  value: p.youtubeStudyForced,
                  onChanged: (v) => controller
                      .updatePolicies(p.copyWith(youtubeStudyForced: v)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Night Curfew Lock'),
                  subtitle: const Text('Quiet bedtime restriction'),
                  value: p.nightCurfewForced,
                  onChanged: (v) => controller
                      .updatePolicies(p.copyWith(nightCurfewForced: v)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Impulse Control (SIC)'),
                  subtitle: const Text('Mindful friction pause before opening apps'),
                  value: p.mindfulLoopForced,
                  onChanged: (v) => controller
                      .updatePolicies(p.copyWith(mindfulLoopForced: v)),
                ),
                const SizedBox(height: 8),
                Text(
                  'Daily Study Target: ${p.studyTargetMinutes == 0 ? "Off" : "${p.studyTargetMinutes}m"}',
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [0, 30, 60, 120, 180, 240]
                      .map(
                        (m) => ChoiceChip(
                          label: Text(m == 0 ? 'Off' : '${m}m'),
                          selected: p.studyTargetMinutes == m,
                          onSelected: (_) => controller.updatePolicies(
                            p.copyWith(studyTargetMinutes: m),
                          ),
                        ),
                      )
                      .toList(),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
