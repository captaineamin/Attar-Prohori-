import 'package:flutter/material.dart';

import '../models/campus_models.dart';
import '../state/attar_controller.dart';

class ModuleDetailScreen extends StatelessWidget {
  const ModuleDetailScreen({
    super.key,
    required this.entry,
    required this.controller,
  });

  final CampusModuleEntry entry;
  final AttarController controller;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final p = controller.policies;

    final statusText = switch (entry.route) {
      'offline_shield' => p.offlineShieldForced ? 'Enabled' : 'Standby',
      'youtube_study' => p.youtubeStudyForced ? 'Enabled' : 'Off',
      'night_curfew' => p.nightCurfewForced ? 'Enabled' : 'Off',
      'mindful_loop' => p.mindfulLoopForced ? 'Enabled' : 'Off',
      'apic_dashboard' => p.apicInsightsEnabled ? 'Active' : 'Paused',
      'hope_center' => p.hopeCenterEnabled ? 'Enabled' : 'Hidden',
      'sacred_tools' => p.readingRoomEnabled ? 'Enabled' : 'Hidden',
      _ => 'Ready',
    };

    return Scaffold(
      appBar: AppBar(title: Text(entry.title)),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          Card(
            color: cs.primaryContainer,
            child: Padding(
              padding: const EdgeInsets.all(22),
              child: Row(
                children: [
                  Icon(entry.icon, size: 38, color: cs.primary),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          entry.title,
                          style: TextStyle(
                            fontSize: 20,
                            fontWeight: FontWeight.w900,
                            color: cs.onPrimaryContainer,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          entry.subtitle,
                          style: TextStyle(
                            color:
                                cs.onPrimaryContainer.withValues(alpha: 0.85),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: ListTile(
              leading: const Icon(Icons.info_outline_rounded),
              title: const Text('Campus Policy Status'),
              trailing: Chip(label: Text(statusText)),
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Text(
                'Connected to Campus Control route "${entry.route}". '
                'Any remote toggle changed in Campus Control syncs immediately across Android, iOS, macOS, and Windows once Firebase is linked via flutterfire configure.',
                style: TextStyle(
                  fontSize: 13.5,
                  height: 1.45,
                  color: cs.onSurfaceVariant,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
