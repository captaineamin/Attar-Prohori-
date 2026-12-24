import 'package:flutter/material.dart';

import 'core/theme/attar_theme.dart';
import 'screens/app_shell.dart';
import 'state/attar_controller.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final controller = AttarController();
  await controller.init();
  runApp(AttarProhoriApp(controller: controller));
}

class AttarProhoriApp extends StatelessWidget {
  const AttarProhoriApp({super.key, required this.controller});

  final AttarController controller;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) {
        return MaterialApp(
          title: 'Attar Prohori',
          debugShowCheckedModeBanner: false,
          themeMode: controller.themeMode,
          theme: AttarTheme.light(),
          darkTheme: AttarTheme.dark(),
          home: AppShell(controller: controller),
        );
      },
    );
  }
}
