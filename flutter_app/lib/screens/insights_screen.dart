import 'package:flutter/material.dart';

import '../models/campus_models.dart';
import '../state/attar_controller.dart';

class InsightsScreen extends StatelessWidget {
  const InsightsScreen({
    super.key,
    required this.controller,
    required this.isWide,
    required this.onOpenRoute,
  });

  final AttarController controller;
  final bool isWide;
  final ValueChanged<String> onOpenRoute;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final items = CampusControlRegistry.allModules
        .where((m) => m.category == 'Insights & Care')
        .toList();

    return ListView(
      padding: EdgeInsets.all(isWide ? 24 : 16),
      children: [
        const Text(
          'Insights, Wellness & Settings',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 12),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Appearance',
                  style: TextStyle(fontSize: 15, fontWeight: FontWeight.w800),
                ),
                const SizedBox(height: 8),
                SegmentedButton<ThemeMode>(
                  segments: const [
                    ButtonSegment(
                      value: ThemeMode.system,
                      label: Text('System'),
                      icon: Icon(Icons.brightness_auto_rounded),
                    ),
                    ButtonSegment(
                      value: ThemeMode.light,
                      label: Text('Light'),
                      icon: Icon(Icons.light_mode_rounded),
                    ),
                    ButtonSegment(
                      value: ThemeMode.dark,
                      label: Text('OLED Dark'),
                      icon: Icon(Icons.dark_mode_rounded),
                    ),
                  ],
                  selected: {controller.themeMode},
                  onSelectionChanged: (s) => controller.setThemeMode(s.first),
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 16),
        ...items.map(
          (entry) => Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: Card(
              child: ListTile(
                leading: Icon(entry.icon, color: cs.primary),
                title: Text(
                  entry.title,
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                subtitle: Text(entry.subtitle),
                trailing: const Icon(Icons.arrow_forward_rounded, size: 18),
                onTap: () => onOpenRoute(entry.route),
              ),
            ),
          ),
        ),
      ],
    );
  }
}
