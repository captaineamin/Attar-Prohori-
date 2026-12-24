const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hikmatix_1";
const BOB_UID = "bob_hikmatix_2";
const CHARLIE_UID = "charlie_hikmatix_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across user and Study Squad collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("custom_filters").get());
  await assertFails(unauthDb.collection("study_sessions").doc("cs_test").get());
  await assertFails(unauthDb.collection("study_squads").doc("sq_test").get());
  await assertFails(unauthDb.collection("squad_invites").doc("AP7K4M").get());
});

test("Authenticated owner: valid UserGuardProfile create, partial update, and permanent lock rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "bn",
      protectionEnabled: true,
      adultBlurEnabled: true,
      antiTamperEnabled: true,
      customFilterFiveHourLock: false,
      dailyChallengeStreak: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Permanent lock field is strictly disallowed
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      permanentAntiRemoval: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can freely toggle protections without any permanent lock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      protectionEnabled: false,
      antiTamperEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      language: "en",
      protectionEnabled: true,
      adultBlurEnabled: true,
      antiTamperEnabled: true,
      customFilterFiveHourLock: false,
      dailyChallengeStreak: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated user: custom_filters create, update, list, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_filters").doc("rule_1").set({
      userId: ALICE_UID,
      pattern: "gambling.com",
      ruleType: "DOMAIN",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("custom_filters").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_filters").doc("rule_1").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_filters").doc("rule_2").set({
      id: "rule_2",
      userId: ALICE_UID,
      pattern: "betting",
      ruleType: "KEYWORD",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_filters").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("custom_filters").doc("rule_1").delete());
});

test("Deprecated Study Squad collections remain denied for all signed-in users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(aliceDb.collection("study_sessions").doc("cs_test").get());
  await assertFails(aliceDb.collection("study_squads").doc("sq_test").set({ name: "Test", createdAt: ts }));
  await assertFails(aliceDb.collection("squad_invites").doc("AP7K4M").get());
});

test("Live Reading Room: signed-in leaderboard read and owner-only presence/stats write", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("reading_room_members").get());

  await assertSucceeds(
    aliceDb.collection("reading_room_members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      subject: "Physics",
      isStudyingNow: true,
      sessionStartedAtMillis: Date.now() - 60000,
      todayMinutes: 45,
      totalMinutes: 320,
      totalSessions: 7,
      lastActiveAtMillis: Date.now() - 1000,
      updatedAt: ts,
    })
  );

  // Bob can read leaderboard list, but cannot spoof Alice's reading room record
  await assertSucceeds(bobDb.collection("reading_room_members").get());
  await assertFails(
    bobDb.collection("reading_room_members").doc(ALICE_UID).update({
      totalMinutes: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin Panel: verified designated email vs unverified spoof & regular users", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);

  // Alice creates her regular FREE profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      language: "bn",
      protectionEnabled: true,
      adultBlurEnabled: true,
      antiTamperEnabled: true,
      customFilterFiveHourLock: false,
      dailyChallengeStreak: 2,
      isPremium: false,
      subscriptionTier: "FREE",
      subscriptionExpiresAtMillis: 0,
      accountSuspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice CANNOT list /users or self-upgrade to Premium
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isPremium: true,
      subscriptionTier: "LIFETIME",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified spoof with admin email CANNOT list users or write app_config
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(
    spoofAdminDb.collection("app_config").doc("global").set({
      noticeTitle: "Spoof",
      noticeMessage: "Hacked",
      noticeActive: true,
      globalBlockedDomains: [],
      globalBlockedKeywords: [],
      updatedByUid: "spoof_uid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified Admin CAN list users, grant Alice YEARLY Pro, and suspend/unsuspend
  await assertSucceeds(adminDb.collection("users").get());
  const expiry = Date.now() + 365 * 24 * 60 * 60 * 1000;
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      isPremium: true,
      subscriptionTier: "YEARLY",
      subscriptionExpiresAtMillis: expiry,
      accountSuspended: true,
      adminNote: "Paid via bKash",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Alice CANNOT unsuspend herself
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountSuspended: false,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Alice CAN still update her own language preference while Admin fields remain protected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Verified Admin writes /app_config/global; signed-in Alice can read it, cannot write it
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      noticeTitle: "Exam Notice",
      noticeMessage: "Stay focused this Friday!",
      noticeActive: true,
      globalBlockedDomains: ["badsite.example.com"],
      globalBlockedKeywords: ["gambleword"],
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(
    aliceDb.collection("app_config").doc("global").update({
      noticeActive: false,
      updatedByUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Verified Admin can list & moderate Reading Room entries
  await assertSucceeds(
    aliceDb.collection("reading_room_members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      subject: "Physics",
      isStudyingNow: true,
      sessionStartedAtMillis: Date.now() - 5000,
      todayMinutes: 600,
      totalMinutes: 1200,
      totalSessions: 4,
      lastActiveAtMillis: Date.now() - 1000,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("reading_room_members").doc(ALICE_UID).update({
      isStudyingNow: false,
      todayMinutes: 0,
      totalMinutes: 0,
      totalSessions: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Business Model: bKash/Nagad payment requests and atomic multi-seat license code redemption", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";
  const DAVE_UID = "dave_hikmatix_4";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID, {
    email: "dave@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);

  // Create regular FREE profiles for Alice, Bob, Charlie, Dave
  for (const [uid, db] of [
    [ALICE_UID, aliceDb],
    [BOB_UID, bobDb],
    [CHARLIE_UID, charlieDb],
    [DAVE_UID, daveDb],
  ]) {
    await assertSucceeds(
      db.collection("users").doc(uid).set({
        userId: uid,
        displayName: uid,
        email: `${uid}@example.com`,
        language: "bn",
        protectionEnabled: true,
        adultBlurEnabled: true,
        antiTamperEnabled: true,
        customFilterFiveHourLock: false,
        dailyChallengeStreak: 0,
        isPremium: false,
        subscriptionTier: "FREE",
        subscriptionExpiresAtMillis: 0,
        accountSuspended: false,
        activeLicenseCode: "",
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  // Admin saves live pricing & payment numbers in /app_config/global
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      noticeTitle: "",
      noticeMessage: "",
      noticeActive: false,
      globalBlockedDomains: [],
      globalBlockedKeywords: [],
      monthlyPriceBdt: 99,
      yearlyPriceBdt: 799,
      lifetimePriceBdt: 1999,
      bkashNumber: "01700000001",
      nagadNumber: "01800000002",
      supportContact: "mstrotnakhatun24ph@gmail.com",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());

  // Alice submits a valid PENDING bKash payment request
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_alice_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      planTier: "MONTHLY",
      amountBdt: 99,
      method: "BKASH",
      senderNumber: "01712345678",
      trxId: "TRX998877",
      note: "Monthly subscription",
      status: "PENDING",
      adminFeedback: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice CANNOT forge an APPROVED payment request or approve her own pending request
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_alice_spoof").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      planTier: "LIFETIME",
      amountBdt: 1999,
      method: "BKASH",
      senderNumber: "01712345678",
      trxId: "SPOOF123",
      note: "",
      status: "APPROVED",
      adminFeedback: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_alice_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT read or list Alice's payment request
  await assertFails(bobDb.collection("payment_requests").doc("pay_alice_1").get());
  await assertFails(bobDb.collection("payment_requests").get());

  // Admin lists payment requests and atomically approves Alice's request + grants Pro
  await assertSucceeds(adminDb.collection("payment_requests").get());
  const approveBatch = adminDb.batch();
  const approveTime = new Date(Date.now() - 800);
  approveBatch.update(adminDb.collection("payment_requests").doc("pay_alice_1"), {
    status: "APPROVED",
    adminFeedback: "Verified bKash TrxID",
    updatedAt: approveTime,
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    isPremium: true,
    subscriptionTier: "MONTHLY",
    subscriptionExpiresAtMillis: Date.now() + 30 * 24 * 60 * 60 * 1000,
    adminNote: "bKash TRX998877",
    updatedAt: approveTime,
  });
  await assertSucceeds(approveBatch.commit());

  // Admin generates a 2-seat school license code
  await assertSucceeds(
    adminDb.collection("license_codes").doc("SCHOOL-2026").set({
      code: "SCHOOL-2026",
      tier: "YEARLY",
      durationDays: 365,
      maxUses: 2,
      usedCount: 0,
      buyerLabel: "Dhaka Science Coaching",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob CANNOT list license codes or self-upgrade without an atomic redemption
  await assertFails(bobDb.collection("license_codes").get());
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      isPremium: true,
      subscriptionTier: "YEARLY",
      subscriptionExpiresAtMillis: Date.now() + 365 * 24 * 60 * 60 * 1000,
      activeLicenseCode: "SCHOOL-2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob redeems SCHOOL-2026 via atomic 3-write batch (seat 1 of 2)
  const bobExpiry = Date.now() + 365 * 24 * 60 * 60 * 1000;
  const bobRedeemTs = new Date(Date.now() - 400);
  const bobBatch = bobDb.batch();
  bobBatch.set(
    bobDb.collection("license_codes").doc("SCHOOL-2026").collection("redemptions").doc(BOB_UID),
    {
      uid: BOB_UID,
      code: "SCHOOL-2026",
      userName: "Bob",
      redeemedAt: bobRedeemTs,
    }
  );
  bobBatch.update(bobDb.collection("license_codes").doc("SCHOOL-2026"), {
    usedCount: 1,
    updatedAt: bobRedeemTs,
  });
  bobBatch.update(bobDb.collection("users").doc(BOB_UID), {
    isPremium: true,
    subscriptionTier: "YEARLY",
    subscriptionExpiresAtMillis: bobExpiry,
    activeLicenseCode: "SCHOOL-2026",
    updatedAt: bobRedeemTs,
  });
  await assertSucceeds(bobBatch.commit());

  // Bob CANNOT redeem the same code twice
  const bobDupBatch = bobDb.batch();
  bobDupBatch.update(bobDb.collection("license_codes").doc("SCHOOL-2026"), {
    usedCount: 2,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(bobDupBatch.commit());

  // Charlie redeems SCHOOL-2026 (seat 2 of 2)
  const charlieRedeemTs = new Date(Date.now() - 250);
  const charlieBatch = charlieDb.batch();
  charlieBatch.set(
    charlieDb.collection("license_codes").doc("SCHOOL-2026").collection("redemptions").doc(CHARLIE_UID),
    {
      uid: CHARLIE_UID,
      code: "SCHOOL-2026",
      userName: "Charlie",
      redeemedAt: charlieRedeemTs,
    }
  );
  charlieBatch.update(charlieDb.collection("license_codes").doc("SCHOOL-2026"), {
    usedCount: 2,
    updatedAt: charlieRedeemTs,
  });
  charlieBatch.update(charlieDb.collection("users").doc(CHARLIE_UID), {
    isPremium: true,
    subscriptionTier: "YEARLY",
    subscriptionExpiresAtMillis: bobExpiry,
    activeLicenseCode: "SCHOOL-2026",
    updatedAt: charlieRedeemTs,
  });
  await assertSucceeds(charlieBatch.commit());

  // Dave is rejected because all 2 seats of SCHOOL-2026 are now exhausted
  const daveRedeemTs = new Date(Date.now() - 100);
  const daveBatch = daveDb.batch();
  daveBatch.set(
    daveDb.collection("license_codes").doc("SCHOOL-2026").collection("redemptions").doc(DAVE_UID),
    {
      uid: DAVE_UID,
      code: "SCHOOL-2026",
      userName: "Dave",
      redeemedAt: daveRedeemTs,
    }
  );
  daveBatch.update(daveDb.collection("license_codes").doc("SCHOOL-2026"), {
    usedCount: 3,
    updatedAt: daveRedeemTs,
  });
  daveBatch.update(daveDb.collection("users").doc(DAVE_UID), {
    isPremium: true,
    subscriptionTier: "YEARLY",
    subscriptionExpiresAtMillis: bobExpiry,
    activeLicenseCode: "SCHOOL-2026",
    updatedAt: daveRedeemTs,
  });
  await assertFails(daveBatch.commit());
});

test("v2.0 Onboarding, Reading Room cohorts, and Admin Motivations CMS rules", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 4000);

  // Valid 3-step onboarding profile creation (ISLAM + BD + HSC)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      language: "bn",
      religion: "ISLAM",
      countryCode: "BD",
      countryName: "Bangladesh",
      studyGroup: "HSC",
      onboardingCompleted: true,
      protectionEnabled: true,
      adultBlurEnabled: true,
      antiTamperEnabled: true,
      customFilterFiveHourLock: false,
      dailyChallengeStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid religion value (must reject non-enumerated values)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      religion: "JUDAISM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid update of cohort & country
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      religion: "HINDUISM",
      countryCode: "IN",
      countryName: "India",
      studyGroup: "JEE / NEET",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Reading Room member with country & study group
  await assertSucceeds(
    aliceDb.collection("reading_room_members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      subject: "Chemistry",
      countryCode: "BD",
      countryName: "Bangladesh",
      studyGroup: "HSC",
      isStudyingNow: true,
      sessionStartedAtMillis: Date.now() - 30000,
      todayMinutes: 25,
      totalMinutes: 250,
      totalSessions: 4,
      lastActiveAtMillis: Date.now() - 500,
      updatedAt: ts,
    })
  );

  // Motivations CMS: unauth denied, non-admin write denied, admin create/update/delete succeeds, signed-in read succeeds
  await assertFails(unauthDb.collection("motivations").get());
  await assertFails(
    aliceDb.collection("motivations").doc("mot_1").set({
      title: "Fake Motivation",
      message: "Non admin cannot publish.",
      sourceRef: "User",
      targetCountry: "ALL",
      targetReligion: "ALL",
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("motivations").doc("mot_1").set({
      title: "Stay Disciplined Today",
      message: "Consistent daily effort beats last-minute cramming.",
      sourceRef: "Attar Editorial",
      targetCountry: "BD",
      targetReligion: "ISLAM",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("motivations").get());
  await assertSucceeds(
    adminDb.collection("motivations").doc("mot_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(adminDb.collection("motivations").doc("mot_1").delete());
});

test("v2.5 Reels Blocker profile sync & Reading Room custom groups + invite codes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  // UserGuardProfile with reelsBlockEnabled = true
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "en",
      religion: "ISLAM",
      countryCode: "BD",
      countryName: "Bangladesh",
      studyGroup: "HSC (Class 11-12)",
      onboardingCompleted: true,
      protectionEnabled: true,
      adultBlurEnabled: true,
      antiTamperEnabled: true,
      customFilterFiveHourLock: false,
      reelsBlockEnabled: true,
      dailyChallengeStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      reelsBlockEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice creates a private Reading Group + Invite doc atomically
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("reading_groups").doc("grp_hsc_night_1"), {
    groupId: "grp_hsc_night_1",
    name: "Dhaka HSC Physics Grind",
    countryCode: "BD",
    countryName: "Bangladesh",
    studyGroup: "HSC (Class 11-12)",
    subject: "Physics",
    inviteCode: "HSC9922",
    isPrivate: true,
    ownerUid: ALICE_UID,
    memberUids: [ALICE_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("reading_group_invites").doc("HSC9922"), {
    inviteCode: "HSC9922",
    groupId: "grp_hsc_night_1",
    groupName: "Dhaka HSC Physics Grind",
    countryCode: "BD",
    studyGroup: "HSC (Class 11-12)",
    ownerUid: ALICE_UID,
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Unauth cannot read groups or invites; Bob cannot list invites or read private group before joining
  await assertFails(unauthDb.collection("reading_groups").doc("grp_hsc_night_1").get());
  await assertFails(bobDb.collection("reading_group_invites").get());
  await assertFails(bobDb.collection("reading_groups").doc("grp_hsc_night_1").get());

  // Bob looks up exact invite code, then joins private group with arrayUnion equivalent
  await assertSucceeds(bobDb.collection("reading_group_invites").doc("HSC9922").get());
  await assertSucceeds(
    bobDb.collection("reading_groups").doc("grp_hsc_night_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Now Bob can read & list his joined groups
  await assertSucceeds(bobDb.collection("reading_groups").doc("grp_hsc_night_1").get());
  await assertSucceeds(
    bobDb.collection("reading_groups").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Open group listing query succeeds for any signed-in user
  await assertSucceeds(
    aliceDb.collection("reading_groups").doc("grp_open_bd").set({
      groupId: "grp_open_bd",
      name: "Bangladesh Open SSC Room",
      countryCode: "BD",
      countryName: "Bangladesh",
      studyGroup: "Class 9-10 (SSC)",
      subject: "General Study",
      inviteCode: "BDSSC01",
      isPrivate: false,
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("reading_groups").where("isPrivate", "==", false).get()
  );

  // ReadingRoomMember with activeReadingGroupId/Name succeeds
  await assertSucceeds(
    bobDb.collection("reading_room_members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      subject: "Physics",
      countryCode: "BD",
      countryName: "Bangladesh",
      studyGroup: "HSC (Class 11-12)",
      activeReadingGroupId: "grp_hsc_night_1",
      activeReadingGroupName: "Dhaka HSC Physics Grind",
      isStudyingNow: true,
      sessionStartedAtMillis: Date.now() - 20000,
      todayMinutes: 15,
      totalMinutes: 150,
      totalSessions: 2,
      lastActiveAtMillis: Date.now() - 1000,
      updatedAt: ts,
    })
  );
});

test("Parental Control: Child setup, Parent pairing via code, remote policy control & privilege escalation blocked", async () => {
  const childDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const parentDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Child creates parental_links doc + pairing code atomically
  const batch = childDb.batch();
  batch.set(childDb.collection("parental_links").doc(ALICE_UID), {
    childUid: ALICE_UID,
    childName: "Child Phone",
    parentUid: "",
    parentName: "",
    pairingCode: "KID77889",
    protectionLocked: true,
    blockAdultWebsitesForced: true,
    reelsBlockForced: true,
    youtubeStudyForced: false,
    instantLockActive: false,
    dailyScreenLimitMinutes: 90,
    bedtimeEnabled: true,
    bedtimeStartMinute: 1290,
    bedtimeEndMinute: 360,
    blockedDomains: ["tiktok.com"],
    childTodayScreenMinutes: 12,
    childBlockedAttempts: 1,
    childLastSyncAtMillis: Date.now() - 2000,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(childDb.collection("parental_pairing_codes").doc("KID77889"), {
    code: "KID77889",
    childUid: ALICE_UID,
    childName: "Child Phone",
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Stranger cannot list pairing codes or read child's parental_links
  await assertFails(strangerDb.collection("parental_pairing_codes").get());
  await assertFails(strangerDb.collection("parental_links").doc(ALICE_UID).get());

  // Parent looks up pairing code and claims child link
  await assertSucceeds(parentDb.collection("parental_pairing_codes").doc("KID77889").get());
  await assertSucceeds(
    parentDb.collection("parental_links").doc(ALICE_UID).update({
      parentUid: BOB_UID,
      parentName: "Parent Controller",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Linked Parent can list linked children and push instant lock + domain rules
  await assertSucceeds(
    parentDb.collection("parental_links").where("parentUid", "==", BOB_UID).get()
  );
  await assertSucceeds(
    parentDb.collection("parental_links").doc(ALICE_UID).update({
      instantLockActive: true,
      dailyScreenLimitMinutes: 45,
      blockedDomains: ["tiktok.com", "instagram.com"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Child CAN update telemetry (todayScreenMinutes / blockedAttempts)
  await assertSucceeds(
    childDb.collection("parental_links").doc(ALICE_UID).update({
      childTodayScreenMinutes: 30,
      childBlockedAttempts: 3,
      childLastSyncAtMillis: Date.now() - 400,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Child CANNOT bypass Parent lock, unlink Parent, or turn off instantLockActive!
  await assertFails(
    childDb.collection("parental_links").doc(ALICE_UID).update({
      instantLockActive: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    childDb.collection("parental_links").doc(ALICE_UID).update({
      protectionLocked: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    childDb.collection("parental_links").doc(ALICE_UID).update({
      parentUid: "",
      parentName: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(childDb.collection("parental_links").doc(ALICE_UID).delete());

  // Stranger cannot tamper with child policy
  await assertFails(
    strangerDb.collection("parental_links").doc(ALICE_UID).update({
      instantLockActive: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Linked Parent CAN unlink cleanly
  await assertSucceeds(
    parentDb.collection("parental_links").doc(ALICE_UID).update({
      parentUid: "",
      parentName: "",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("v5.0 Campus Control: Institution creation, Teacher invite, Student consent enrollment, Exam Lock & RBAC isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const principalDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const studentDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const strangerDb = testEnv.authenticatedContext("stranger_hikmatix_4").firestore();
  const ts = new Date(Date.now() - 5000);

  const instId = "inst_demo1";
  const studentCode = "SCH12345";
  const teacherCode = "TCH12345";

  // 1. Unauthenticated denied across Campus Control
  await assertFails(unauthDb.collection("institutions").doc(instId).get());
  await assertFails(unauthDb.collection("institution_codes").doc(studentCode).get());

  // 2. Principal atomically creates Institution + Student Join Code + Teacher Invite Code
  const createBatch = principalDb.batch();
  createBatch.set(principalDb.collection("institutions").doc(instId), {
    instId,
    name: "Dhaka Ideal High School",
    type: "SCHOOL",
    city: "Dhaka",
    joinCode: studentCode,
    teacherInviteCode: teacherCode,
    adminUid: ALICE_UID,
    adminName: "Principal Alice",
    staffUids: [ALICE_UID],
    studentCount: 0,
    protectionLocked: true,
    adultBlockForced: true,
    reelsBlockForced: true,
    youtubeStudyForced: false,
    examLockActive: false,
    examLockUntilMillis: 0,
    examLockLabel: "",
    classScheduleEnabled: true,
    classStartMinute: 540,
    classEndMinute: 840,
    classActiveDays: [1, 2, 3, 4, 5],
    dailyLimitMinutes: 90,
    blockedDomains: ["tiktok.com"],
    allowedYouTubeChannels: ["khanacademy"],
    blockedAppPackages: ["com.zhiliaoapp.musically"],
    noticeTitle: "",
    noticeMessage: "",
    noticeUpdatedAtMillis: 0,
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.set(principalDb.collection("institution_codes").doc(studentCode), {
    code: studentCode,
    instId,
    instName: "Dhaka Ideal High School",
    instType: "SCHOOL",
    role: "STUDENT",
    createdByUid: ALICE_UID,
    createdAt: ts,
  });
  createBatch.set(principalDb.collection("institution_codes").doc(teacherCode), {
    code: teacherCode,
    instId,
    instName: "Dhaka Ideal High School",
    instType: "SCHOOL",
    role: "TEACHER",
    createdByUid: ALICE_UID,
    createdAt: ts,
  });
  await assertSucceeds(createBatch.commit());

  // 3. Stranger cannot list institution_codes or institutions they do not belong to
  await assertFails(strangerDb.collection("institution_codes").get());
  await assertFails(strangerDb.collection("institutions").get());
  await assertSucceeds(
    principalDb.collection("institutions").where("staffUids", "array-contains", ALICE_UID).get()
  );

  // 4. Teacher cannot add arbitrary UIDs or drop Principal; CAN join via valid invite code
  await assertFails(
    teacherDb.collection("institutions").doc(instId).update({
      staffUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 4000),
    })
  );
  await assertFails(
    teacherDb.collection("institutions").doc(instId).update({
      staffUids: [ALICE_UID, "extra_fake_uid"],
      updatedAt: new Date(Date.now() - 4000),
    })
  );
  await assertSucceeds(teacherDb.collection("institution_codes").doc(teacherCode).get());
  await assertSucceeds(
    teacherDb.collection("institutions").doc(instId).update({
      staffUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 3500),
    })
  );

  // Teacher can toggle Exam Lock, CANNOT change protectionLocked/blockedDomains or delete institution
  await assertSucceeds(
    teacherDb.collection("institutions").doc(instId).update({
      examLockActive: true,
      examLockUntilMillis: Date.now() + 3600000,
      examLockLabel: "Physics Mid-Term",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertFails(
    teacherDb.collection("institutions").doc(instId).update({
      protectionLocked: false,
      updatedAt: new Date(Date.now() - 2900),
    })
  );
  await assertFails(
    teacherDb.collection("institutions").doc(instId).update({
      blockedDomains: [],
      updatedAt: new Date(Date.now() - 2900),
    })
  );
  await assertFails(teacherDb.collection("institutions").doc(instId).delete());

  // 5. Principal creates a class with synced staffUids
  const classId = "cls_10_a";
  await assertSucceeds(
    principalDb.collection("institutions").doc(instId).collection("classes").doc(classId).set({
      classId,
      instId,
      name: "Class 10 - Science A",
      classCode: "CLS10A",
      adminUid: ALICE_UID,
      teacherUid: BOB_UID,
      teacherName: "Mr. Bob",
      staffUids: [ALICE_UID, BOB_UID],
      overrideExamLockActive: false,
      overrideExamLockUntilMillis: 0,
      overrideScheduleEnabled: false,
      overrideStartMinute: 540,
      overrideEndMinute: 840,
      overrideBlockedDomains: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 6. Student enrollment REQUIRES explicit guardianConsentGiven == true
  const baseStudent = {
    studentUid: CHARLIE_UID,
    instId,
    adminUid: ALICE_UID,
    staffUids: [ALICE_UID, BOB_UID],
    classId,
    className: "Class 10 - Science A",
    studentName: "Charlie",
    rollNumber: "12",
    guardianConsentGiven: false,
    status: "ACTIVE",
    todayScreenMinutes: 0,
    blockedAttempts: 0,
    accessibilityEnabled: true,
    lastSyncAtMillis: Date.now() - 2500,
    individualPaused: false,
    approvedExceptionUntilMillis: 0,
    studentNote: "",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).set(baseStudent)
  );
  await assertSucceeds(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).set({
      ...baseStudent,
      guardianConsentGiven: true,
    })
  );

  // Exact Kotlin staff query succeeds for Teacher; Stranger denied reading student doc
  await assertSucceeds(
    teacherDb
      .collection("institutions")
      .doc(instId)
      .collection("students")
      .where("staffUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    strangerDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).get()
  );

  // Student CAN update own telemetry; CANNOT self-unpause, self-approve exception, or mutate staffUids
  await assertSucceeds(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).update({
      todayScreenMinutes: 42,
      blockedAttempts: 3,
      accessibilityEnabled: true,
      lastSyncAtMillis: Date.now() - 2000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).update({
      individualPaused: true,
      updatedAt: new Date(Date.now() - 1800),
    })
  );
  await assertFails(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).update({
      approvedExceptionUntilMillis: Date.now() + 3600000,
      updatedAt: new Date(Date.now() - 1800),
    })
  );
  await assertFails(
    studentDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).update({
      staffUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 1800),
    })
  );

  // Teacher CANNOT delete institution student, Principal CAN pause/remove
  await assertSucceeds(
    teacherDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).update({
      individualPaused: true,
      updatedAt: new Date(Date.now() - 1600),
    })
  );
  await assertFails(
    teacherDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID).delete()
  );

  // 7. Exception request: Stranger cannot spam; Enrolled Student creates PENDING; Teacher approves atomically
  const excId = "exc_pass_1";
  const excPayload = {
    exceptionId: excId,
    instId,
    adminUid: ALICE_UID,
    staffUids: [ALICE_UID, BOB_UID],
    studentUid: CHARLIE_UID,
    studentName: "Charlie",
    rollNumber: "12",
    classId,
    reason: "Need calculator & PDF notes for lab",
    requestedMinutes: 20,
    status: "PENDING",
    reviewedByUid: "",
    reviewedByName: "",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(
    strangerDb.collection("institutions").doc(instId).collection("exceptions").doc("exc_spam").set({
      ...excPayload,
      exceptionId: "exc_spam",
      studentUid: "stranger_hikmatix_4",
    })
  );
  await assertSucceeds(
    studentDb.collection("institutions").doc(instId).collection("exceptions").doc(excId).set(excPayload)
  );
  await assertSucceeds(
    studentDb
      .collection("institutions")
      .doc(instId)
      .collection("exceptions")
      .where("studentUid", "==", CHARLIE_UID)
      .get()
  );
  await assertFails(
    strangerDb.collection("institutions").doc(instId).collection("exceptions").doc(excId).get()
  );

  const approveBatch = teacherDb.batch();
  approveBatch.update(
    teacherDb.collection("institutions").doc(instId).collection("exceptions").doc(excId),
    {
      status: "APPROVED",
      reviewedByUid: BOB_UID,
      reviewedByName: "Mr. Bob",
      updatedAt: new Date(Date.now() - 1200),
    }
  );
  approveBatch.update(
    teacherDb.collection("institutions").doc(instId).collection("students").doc(CHARLIE_UID),
    {
      approvedExceptionUntilMillis: Date.now() + 20 * 60000,
      updatedAt: new Date(Date.now() - 1200),
    }
  );
  await assertSucceeds(approveBatch.commit());

  // 8. Notices: Teacher broadcasts, Student reads, Student CANNOT create/update
  const noticeId = "ntc_exam_1";
  const noticePayload = {
    noticeId,
    instId,
    adminUid: ALICE_UID,
    staffUids: [ALICE_UID, BOB_UID],
    title: "Exam Starts at 9 AM",
    body: "Please keep phones on Campus Shield during exam hours.",
    targetClassId: classId,
    priority: "EXAM",
    authorUid: BOB_UID,
    authorName: "Mr. Bob",
    createdAt: ts,
  };
  await assertSucceeds(
    teacherDb.collection("institutions").doc(instId).collection("notices").doc(noticeId).set(noticePayload)
  );
  await assertSucceeds(
    studentDb.collection("institutions").doc(instId).collection("notices").get()
  );
  await assertFails(
    studentDb.collection("institutions").doc(instId).collection("notices").doc("ntc_bad").set({
      ...noticePayload,
      noticeId: "ntc_bad",
      authorUid: CHARLIE_UID,
    })
  );
  await assertFails(
    teacherDb.collection("institutions").doc(instId).collection("notices").doc(noticeId).update({
      title: "Tampered",
    })
  );

  // 9. Principal can sync/remove institution cleanly
  await assertSucceeds(principalDb.collection("institutions").doc(instId).delete());
});

test("v5.1 Motivation Popups: Admin writes rich popup with image/audio/targeting, users read-only", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  const motId = "mot_v51_test";
  await assertSucceeds(
    adminDb.collection("motivations").doc(motId).set({
      title: "Stay Disciplined",
      message: "Every focused minute shapes your future.",
      sourceRef: "Admin Team",
      targetCountry: "ALL",
      targetReligion: "MUSLIM",
      imageUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQ==",
      audioUrl: "https://example.com/audio.mp3",
      speakMessageAloud: true,
      soundPreset: "CHIME",
      requireViewSeconds: 15,
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user CAN read/list active motivations
  await assertSucceeds(userDb.collection("motivations").doc(motId).get());
  await assertSucceeds(userDb.collection("motivations").where("active", "==", true).limit(10).get());

  // Regular user CANNOT create, update, or delete motivations
  await assertFails(
    userDb.collection("motivations").doc("mot_spoof").set({
      title: "Spoof",
      message: "Unauthorized popup attempt",
      sourceRef: "",
      targetCountry: "ALL",
      targetReligion: "ALL",
      active: true,
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    userDb.collection("motivations").doc(motId).update({ active: false, updatedAt: new Date() })
  );
  await assertFails(userDb.collection("motivations").doc(motId).delete());

  // Admin CANNOT set invalid requireViewSeconds > 120 or invalid targetReligion
  await assertFails(
    adminDb.collection("motivations").doc("mot_bad_sec").set({
      title: "Too Long",
      message: "Invalid duration check",
      sourceRef: "",
      targetCountry: "ALL",
      targetReligion: "NON_MUSLIM",
      requireViewSeconds: 300,
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can toggle active and delete
  await assertSucceeds(
    adminDb.collection("motivations").doc(motId).update({
      active: false,
      targetReligion: "NON_MUSLIM",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("motivations").doc(motId).delete());
});

test("v5.2 Hope & Motivation Center: scheduled campaign fields and atomic +1 analytics only", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const userDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);
  const now = Date.now();
  const campId = "mot_hope_sched_1";

  await assertSucceeds(
    adminDb.collection("motivations").doc(campId).set({
      title: "Exam Week Hope",
      message: "Take one calm step forward today.",
      sourceRef: "Hope Center",
      campaignName: "Exam Drive",
      contentType: "VIDEO",
      category: "STUDY",
      accentHex: "#10B981",
      displayMode: "FULLSCREEN",
      triggerType: "SCHEDULED",
      targetCountry: "BD",
      targetReligion: "ALL",
      targetLanguage: "bn",
      targetUserId: "",
      imageUrl: "",
      audioUrl: "",
      videoUrl: "https://example.com/hope.mp4",
      startAtMillis: now - 3600000,
      endAtMillis: now + 86400000,
      dailyStartMinute: 1080,
      dailyEndMinute: 1320,
      activeDaysMask: 127,
      maxDisplaysPerDay: 2,
      autoDownload: true,
      requireConsentPlay: true,
      speakMessageAloud: true,
      soundPreset: "GENTLE",
      requireViewSeconds: 10,
      viewCount: 0,
      listenCount: 0,
      savedCount: 0,
      dismissCount: 0,
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user CAN increment viewCount by +1 ONLY
  await assertSucceeds(
    userDb.collection("motivations").doc(campId).update({ viewCount: 1 })
  );
  // Regular user CANNOT jump viewCount by +5 or decrement
  await assertFails(
    userDb.collection("motivations").doc(campId).update({ viewCount: 5 })
  );
  await assertFails(
    userDb.collection("motivations").doc(campId).update({ viewCount: 0 })
  );
  // Regular user CANNOT alter title or campaign fields while incrementing
  await assertFails(
    userDb.collection("motivations").doc(campId).update({ viewCount: 2, title: "Hacked" })
  );
});

test("v5.3 Admin Logs, Support Tickets & Remote System Config security guards", async () => {
  const ADMIN_UID = "admin_owner_1";
  const ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  // 1. Remote System Config: Admin can set HTTPS URLs & feature flags; HTTP URL rejected; user denied
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      noticeTitle: "Maintenance Check",
      noticeMessage: "All systems healthy.",
      noticeActive: false,
      globalBlockedDomains: [],
      globalBlockedKeywords: [],
      maintenanceMode: false,
      maintenanceMessage: "",
      emergencyShutdown: false,
      minSupportedVersionCode: 2,
      featureRolloutPercent: 100,
      apicEnabled: true,
      sicEnabled: true,
      hopeCenterEnabled: true,
      globalCheckInEnabled: true,
      autoDownloadDefault: true,
      dnsProviderPreset: "ADGUARD_FAMILY",
      privacyPolicyUrl: "https://hikmatix.example/privacy",
      termsUrl: "https://hikmatix.example/terms",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("global").update({
      privacyPolicyUrl: "http://insecure.example/privacy",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("global").update({
      emergencyShutdown: true,
      updatedByUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Immutable Admin Logs: Admin can create & read; nobody can update or delete; user denied
  await assertSucceeds(
    adminDb.collection("admin_logs").doc("log_1").set({
      action: "SYSTEM_CONFIG",
      module: "OWNER_CONTROL",
      targetId: "global",
      summary: "Updated remote flags",
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      createdAt: ts,
    })
  );
  await assertSucceeds(adminDb.collection("admin_logs").get());
  await assertFails(aliceDb.collection("admin_logs").get());
  await assertFails(
    aliceDb.collection("admin_logs").doc("log_spoof").set({
      action: "SPOOF",
      module: "SYSTEM",
      targetId: "global",
      summary: "Unauthorized log",
      adminUid: ALICE_UID,
      adminEmail: "alice@example.com",
      createdAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("admin_logs").doc("log_1").update({ summary: "Tampered" })
  );
  await assertFails(adminDb.collection("admin_logs").doc("log_1").delete());

  // 3. Support Tickets: User creates OPEN ticket; cannot forge RESOLVED; Bob isolated; Admin replies & deletes
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      category: "BUG",
      priority: "HIGH",
      subject: "Dark mode contrast issue",
      message: "Please check contrast in one screen.",
      status: "OPEN",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_bad").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@example.com",
      category: "BUG",
      priority: "HIGH",
      subject: "Fake resolved",
      message: "Trying to bypass initial status.",
      status: "RESOLVED",
      adminReply: "Done",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertFails(bobDb.collection("support_tickets").get());
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Self reply",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("support_tickets").get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Fixed in v5.3!",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("support_tickets").doc("tkt_1").delete());
});
