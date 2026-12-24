import 'package:flutter/material.dart';

import '../models/campus_models.dart';
import '../state/attar_controller.dart';

class ProtectionScreen extends StatefulWidget {
  const ProtectionScreen({
    super.key,
    required this.controller,
    required this.isWide,
  });

  final AttarController controller;
  final bool isWide;

  @override
  State<ProtectionScreen> createState() => _ProtectionScreenState();
}

class _ProtectionScreenState extends State<ProtectionScreen> {
  final TextEditingController _domainInput = TextEditingController();

  @override
  void dispose() {
    _domainInput.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final p = widget.controller.policies;

    void setPol(CampusExtendedPolicies next) =>
        widget.controller.updatePolicies(next);

    return ListView(
      padding: EdgeInsets.all(widget.isWide ? 24 : 16),
      children: [
        const Text(
          'Protection & DNS Guard',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 4),
        Text(
          'Cross-platform policy shield for adult blocking, Reels/Shorts control, and Family Safe DNS.',
          style: TextStyle(fontSize: 13, color: cs.onSurfaceVariant),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              children: [
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Adult & Unsafe Web Shield'),
                  subtitle: const Text('Blocks adult, gambling & phishing domains'),
                  value: p.adultBlockForced,
                  onChanged: (v) => setPol(p.copyWith(adultBlockForced: v)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Anti-Tamper Protection Lock'),
                  subtitle: const Text('Prevents disabling shield during active mode'),
                  value: p.protectionLocked,
                  onChanged: (v) => setPol(p.copyWith(protectionLocked: v)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Reels / Shorts / TikTok Blocker'),
                  subtitle: const Text('Suppresses infinite short-video feeds'),
                  value: p.reelsBlockForced,
                  onChanged: (v) => setPol(p.copyWith(reelsBlockForced: v)),
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Family Safe DNS Guard'),
                  subtitle: Text('Active resolver: ${p.dnsPreset.label} (${p.dnsPreset.ip})'),
                  value: p.dnsGuardForced,
                  onChanged: (v) => setPol(p.copyWith(dnsGuardForced: v)),
                ),
                const SizedBox(height: 8),
                Align(
                  alignment: Alignment.centerLeft,
                  child: Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: DnsPreset.values
                        .map(
                          (preset) => ChoiceChip(
                            label: Text(preset.label),
                            selected: p.dnsPreset == preset,
                            onSelected: (_) =>
                                setPol(p.copyWith(dnsPreset: preset)),
                          ),
                        )
                        .toList(),
                  ),
                ),
                const SizedBox(height: 8),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Offline Shield Suite'),
                  subtitle: const Text('Applies local filter rules even offline'),
                  value: p.offlineShieldForced,
                  onChanged: (v) => setPol(p.copyWith(offlineShieldForced: v)),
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
                  'Custom Blocked Domains',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w800),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _domainInput,
                        decoration: const InputDecoration(
                          hintText: 'e.g. facebook.com or shorts.example.com',
                        ),
                        onSubmitted: (val) {
                          widget.controller.addBlockedDomain(val);
                          _domainInput.clear();
                        },
                      ),
                    ),
                    const SizedBox(width: 10),
                    FilledButton(
                      onPressed: () {
                        widget.controller.addBlockedDomain(_domainInput.text);
                        _domainInput.clear();
                      },
                      child: const Text('Block'),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: widget.controller.blockedDomains
                      .map(
                        (d) => InputChip(
                          label: Text(d),
                          onDeleted: () =>
                              widget.controller.removeBlockedDomain(d),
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
