import 'package:flutter/material.dart';

import '../state/attar_controller.dart';

/// Phone-Only Smart Math / QR Morning Alarm (Android & iOS handhelds ONLY).
class AlarmScreen extends StatefulWidget {
  const AlarmScreen({super.key, required this.controller});

  final AttarController controller;

  @override
  State<AlarmScreen> createState() => _AlarmScreenState();
}

class _AlarmScreenState extends State<AlarmScreen> {
  final TextEditingController _answerCtrl = TextEditingController();
  String _feedback = '';

  @override
  void dispose() {
    _answerCtrl.dispose();
    super.dispose();
  }

  void _checkAnswer() {
    final parsed = int.tryParse(_answerCtrl.text.trim());
    if (parsed == widget.controller.currentChallenge.answer) {
      setState(() => _feedback = 'Solved! Alarm dismissed cleanly.');
      _answerCtrl.clear();
      widget.controller.refreshMathChallenge();
    } else {
      setState(() => _feedback = 'Incorrect answer — try again to wake up!');
    }
  }

  @override
  Widget build(BuildContext context) {
    final ctrl = widget.controller;
    final cs = Theme.of(context).colorScheme;

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const Text(
          'Smart Math / QR Alarm',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 4),
        Text(
          'Phone-Only morning discipline alarm (hidden on Windows & macOS).',
          style: TextStyle(fontSize: 13, color: cs.onSurfaceVariant),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              children: [
                Text(
                  ctrl.alarmTime.format(context),
                  style: TextStyle(
                    fontSize: 44,
                    fontWeight: FontWeight.w900,
                    color: cs.primary,
                  ),
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 10,
                  children: [
                    FilledButton.icon(
                      onPressed: () async {
                        final picked = await showTimePicker(
                          context: context,
                          initialTime: ctrl.alarmTime,
                        );
                        if (picked != null) ctrl.setAlarmTime(picked);
                      },
                      icon: const Icon(Icons.access_time_rounded),
                      label: const Text('Pick Time'),
                    ),
                    FilterChip(
                      label: Text(ctrl.alarmEnabled ? 'Enabled' : 'Paused'),
                      selected: ctrl.alarmEnabled,
                      onSelected: ctrl.setAlarmEnabled,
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
                const Text(
                  'Math Challenge Preview',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w800),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  children: [
                    (1, 'Easy'),
                    (2, 'Medium'),
                    (3, 'Hard'),
                  ]
                      .map(
                        (e) => ChoiceChip(
                          label: Text(e.$2),
                          selected: ctrl.alarmDifficulty == e.$1,
                          onSelected: (_) => ctrl.setAlarmDifficulty(e.$1),
                        ),
                      )
                      .toList(),
                ),
                const SizedBox(height: 14),
                Text(
                  ctrl.currentChallenge.prompt,
                  style: const TextStyle(
                    fontSize: 28,
                    fontWeight: FontWeight.w900,
                  ),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _answerCtrl,
                        keyboardType: TextInputType.number,
                        decoration:
                            const InputDecoration(hintText: 'Enter answer'),
                        onSubmitted: (_) => _checkAnswer(),
                      ),
                    ),
                    const SizedBox(width: 10),
                    FilledButton(
                      onPressed: _checkAnswer,
                      child: const Text('Verify'),
                    ),
                  ],
                ),
                if (_feedback.isNotEmpty) ...[
                  const SizedBox(height: 10),
                  Text(
                    _feedback,
                    style: TextStyle(
                      fontWeight: FontWeight.w700,
                      color: _feedback.startsWith('Solved')
                          ? cs.primary
                          : cs.error,
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ],
    );
  }
}
