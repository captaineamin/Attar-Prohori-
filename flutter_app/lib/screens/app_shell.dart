import 'package:flutter/material.dart';

import '../core/platform_capabilities.dart';
import '../models/campus_models.dart';
import '../state/attar_controller.dart';
import 'alarm_screen.dart';
import 'campus_control_screen.dart';
import 'focus_study_screen.dart';
import 'home_screen.dart';
import 'insights_screen.dart';
import 'module_detail_screen.dart';
import 'protection_screen.dart';
import 'soldier_screen.dart';

class _NavDestinationItem {
  const _NavDestinationItem({
    required this.id,
    required this.label,
    required this.icon,
    required this.selectedIcon,
  });

  final String id;
  final String label;
  final IconData icon;
  final IconData selectedIcon;
}

class AppShell extends StatefulWidget {
  const AppShell({super.key, required this.controller});

  final AttarController controller;

  @override
  State<AppShell> createState() => _AppShellState();
}

class _AppShellState extends State<AppShell> {
  String _selectedId = 'home';

  void _openRoute(String route) {
    final allowPhoneOnly =
        PlatformCapabilities.supportsPhoneOnlyFromContext(context);
    final entry = CampusControlRegistry.allModules.firstWhere(
      (m) => m.route == route,
      orElse: () => const CampusModuleEntry(
        route: 'home',
        title: 'Home',
        subtitle: '',
        category: '',
        icon: Icons.home_rounded,
      ),
    );

    if (entry.isPhoneOnly && !allowPhoneOnly) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'This module is available exclusively on Android and iOS phones.',
          ),
        ),
      );
      return;
    }

    if (const {'protection', 'focus_mode', 'alarm', 'soldier', 'campus'}
        .contains(route)) {
      setState(() => _selectedId = route);
      return;
    }

    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => ModuleDetailScreen(
          entry: entry,
          controller: widget.controller,
        ),
      ),
    );
  }

  List<_NavDestinationItem> _destinations({required bool allowPhoneOnly}) {
    return [
      const _NavDestinationItem(
        id: 'home',
        label: 'Home',
        icon: Icons.home_outlined,
        selectedIcon: Icons.home_rounded,
      ),
      const _NavDestinationItem(
        id: 'protection',
        label: 'Shield',
        icon: Icons.shield_outlined,
        selectedIcon: Icons.shield_rounded,
      ),
      const _NavDestinationItem(
        id: 'focus_mode',
        label: 'Focus',
        icon: Icons.self_improvement_outlined,
        selectedIcon: Icons.self_improvement_rounded,
      ),
      const _NavDestinationItem(
        id: 'campus',
        label: 'Campus',
        icon: Icons.school_outlined,
        selectedIcon: Icons.school_rounded,
      ),
      if (allowPhoneOnly) ...const [
        _NavDestinationItem(
          id: 'soldier',
          label: 'SOLDIER',
          icon: Icons.verified_user_outlined,
          selectedIcon: Icons.verified_user_rounded,
        ),
        _NavDestinationItem(
          id: 'alarm',
          label: 'Alarm',
          icon: Icons.alarm_outlined,
          selectedIcon: Icons.alarm_rounded,
        ),
      ] else
        const _NavDestinationItem(
          id: 'insights',
          label: 'Insights',
          icon: Icons.insights_outlined,
          selectedIcon: Icons.insights_rounded,
        ),
    ];
  }

  Widget _buildBody({
    required bool isWide,
    required bool allowPhoneOnly,
  }) {
    switch (_selectedId) {
      case 'protection':
        return ProtectionScreen(
          controller: widget.controller,
          isWide: isWide,
        );
      case 'focus_mode':
        return FocusStudyScreen(
          controller: widget.controller,
          isWide: isWide,
        );
      case 'campus':
        return CampusControlScreen(
          controller: widget.controller,
          isWide: isWide,
          allowPhoneOnly: allowPhoneOnly,
          onOpenRoute: _openRoute,
        );
      case 'soldier':
        return allowPhoneOnly
            ? SoldierScreen(controller: widget.controller)
            : HomeScreen(
                controller: widget.controller,
                isWide: isWide,
                allowPhoneOnly: false,
                onOpenRoute: _openRoute,
              );
      case 'alarm':
        return allowPhoneOnly
            ? AlarmScreen(controller: widget.controller)
            : HomeScreen(
                controller: widget.controller,
                isWide: isWide,
                allowPhoneOnly: false,
                onOpenRoute: _openRoute,
              );
      case 'insights':
        return InsightsScreen(
          controller: widget.controller,
          isWide: isWide,
          onOpenRoute: _openRoute,
        );
      default:
        return HomeScreen(
          controller: widget.controller,
          isWide: isWide,
          allowPhoneOnly: allowPhoneOnly,
          onOpenRoute: _openRoute,
        );
    }
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth;
        final isWide = PlatformCapabilities.isWideLayout(width);
        final allowPhoneOnly =
            PlatformCapabilities.supportsPhoneOnlyModules(width);
        final items = _destinations(allowPhoneOnly: allowPhoneOnly);

        var selectedIndex = items.indexWhere((d) => d.id == _selectedId);
        if (selectedIndex < 0) selectedIndex = 0;

        // Compact NavigationBar supports max 5 comfortably on phones.
        final bottomItems =
            items.length > 5 ? items.take(5).toList() : items;
        var bottomIndex = bottomItems.indexWhere((d) => d.id == _selectedId);
        if (bottomIndex < 0) bottomIndex = 0;

        final themeIcon = switch (widget.controller.themeMode) {
          ThemeMode.dark => Icons.dark_mode_rounded,
          ThemeMode.light => Icons.light_mode_rounded,
          ThemeMode.system => Icons.brightness_auto_rounded,
        };

        final appBar = AppBar(
          title: Row(
            children: [
              Container(
                width: 34,
                height: 34,
                decoration: BoxDecoration(
                  color: cs.primaryContainer,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: cs.primary.withValues(alpha: 0.4),
                  ),
                ),
                child: Icon(Icons.shield_rounded, color: cs.primary, size: 20),
              ),
              const SizedBox(width: 10),
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Text(
                    'Attar Prohori',
                    style: TextStyle(fontSize: 16, fontWeight: FontWeight.w800),
                  ),
                  Text(
                    PlatformCapabilities.platformLabel,
                    style: TextStyle(
                      fontSize: 11,
                      color: cs.onSurfaceVariant,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ],
              ),
            ],
          ),
          actions: [
            IconButton(
              tooltip: 'Insights & Settings',
              icon: const Icon(Icons.insights_rounded),
              onPressed: () => setState(() => _selectedId = 'insights'),
            ),
            IconButton(
              tooltip: 'Switch Theme',
              icon: Icon(themeIcon),
              onPressed: () {
                final next = switch (widget.controller.themeMode) {
                  ThemeMode.dark => ThemeMode.light,
                  ThemeMode.light => ThemeMode.system,
                  ThemeMode.system => ThemeMode.dark,
                };
                widget.controller.setThemeMode(next);
              },
            ),
            const SizedBox(width: 6),
          ],
        );

        final content = AnimatedSwitcher(
          duration: const Duration(milliseconds: 220),
          child: KeyedSubtree(
            key: ValueKey('$_selectedId-$isWide-$allowPhoneOnly'),
            child: _buildBody(
              isWide: isWide,
              allowPhoneOnly: allowPhoneOnly,
            ),
          ),
        );

        if (isWide) {
          return Scaffold(
            appBar: appBar,
            body: Row(
              children: [
                NavigationRail(
                  selectedIndex: selectedIndex,
                  extended: width >= 1120,
                  labelType: width >= 1120
                      ? NavigationRailLabelType.none
                      : NavigationRailLabelType.all,
                  onDestinationSelected: (idx) {
                    setState(() => _selectedId = items[idx].id);
                  },
                  destinations: items
                      .map(
                        (d) => NavigationRailDestination(
                          icon: Icon(d.icon),
                          selectedIcon: Icon(d.selectedIcon),
                          label: Text(d.label),
                        ),
                      )
                      .toList(),
                ),
                VerticalDivider(width: 1, color: cs.outlineVariant),
                Expanded(
                  child: Align(
                    alignment: Alignment.topCenter,
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 1240),
                      child: content,
                    ),
                  ),
                ),
              ],
            ),
          );
        }

        return Scaffold(
          appBar: appBar,
          body: content,
          bottomNavigationBar: NavigationBar(
            selectedIndex: bottomIndex,
            onDestinationSelected: (idx) {
              setState(() => _selectedId = bottomItems[idx].id);
            },
            destinations: bottomItems
                .map(
                  (d) => NavigationDestination(
                    icon: Icon(d.icon),
                    selectedIcon: Icon(d.selectedIcon),
                    label: d.label,
                  ),
                )
                .toList(),
          ),
        );
      },
    );
  }
}
