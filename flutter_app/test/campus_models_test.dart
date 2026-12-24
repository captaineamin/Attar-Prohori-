import 'package:attar_prohori/models/campus_models.dart';
import 'package:attar_prohori/state/attar_controller.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('CampusControlRegistry hides phone-only modules on desktop', () {
    final phone = CampusControlRegistry.forPlatform(allowPhoneOnly: true);
    final desktop = CampusControlRegistry.forPlatform(allowPhoneOnly: false);

    expect(phone.length, 21);
    expect(desktop.length, 18);
    expect(desktop.any((m) => m.route == 'alarm'), isFalse);
    expect(desktop.any((m) => m.route == 'soldier'), isFalse);
    expect(desktop.any((m) => m.route == 'prayer_silence'), isFalse);
  });

  test('CampusExtendedPolicies round-trip clamps study target & validates DNS', () {
    const original = CampusExtendedPolicies(
      dnsGuardForced: true,
      dnsPreset: DnsPreset.cloudflareFamily,
      studyTargetMinutes: 180,
      soldierPrayerForced: true,
    );
    final restored = CampusExtendedPolicies.fromMap(original.toMap());
    expect(restored.dnsGuardForced, isTrue);
    expect(restored.dnsPreset, DnsPreset.cloudflareFamily);
    expect(restored.studyTargetMinutes, 180);

    final clamped = CampusExtendedPolicies.fromMap({
      'studyTargetMinutes': 999,
      'dnsPreset': 'INVALID',
    });
    expect(clamped.studyTargetMinutes, 480);
    expect(clamped.dnsPreset, DnsPreset.adguardFamily);
  });

  test('SOLDIER strict lock is monotonic and cannot be disabled early', () {
    final ctrl = AttarController();
    addTearDown(ctrl.dispose);

    final firstUnlock = ctrl.activateSoldierStrictLock(30);
    expect(ctrl.isSoldierStrictLocked, isTrue);
    expect(ctrl.trySetSoldierEnabled(false), isFalse);
    expect(ctrl.soldierEnabled, isTrue);

    final shortenAttempt = ctrl.activateSoldierStrictLock(7);
    expect(shortenAttempt, firstUnlock);

    final extendAttempt = ctrl.activateSoldierStrictLock(365);
    expect(extendAttempt, greaterThan(firstUnlock));
  });
}
