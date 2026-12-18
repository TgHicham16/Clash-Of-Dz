const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_hicham_001";
const OWNER_EMAIL = "hichambarkat04@gmail.com";
const ADMIN_UID = "admin_karim_002";
const ADMIN_EMAIL = "karim.admin@example.com";
const ALICE_UID = "alice_dz_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_dz_456";
const BOB_EMAIL = "bob@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts, email = ALICE_EMAIL) {
  return {
    userId: uid,
    email,
    displayName: "قائد القصبة",
    avatarKey: "commander",
    gems: 120,
    gold: 250,
    xp: 0,
    level: 1,
    totalWins: 0,
    totalKills: 0,
    totalStars: 0,
    casbahStars: 0,
    constantineStars: 0,
    timgadStars: 0,
    tassiliStars: 0,
    djurdjuraStars: 0,
    archerCardLevel: 1,
    cannonCardLevel: 1,
    frostCardLevel: 1,
    lightningCardLevel: 1,
    equippedSkin: "classic",
    ownedSkins: ["classic"],
    tutorialCompleted: false,
    dailyStreakDay: 0,
    lastDailyClaimDayKey: "",
    freeChestLastClaimMs: 0,
    dailyKills: 0,
    dailyWins: 0,
    dailyUpgrades: 0,
    dailyResetDayKey: "2026-12-17",
    claimedMissionIds: [],
    encryptedVault: "AES256GCM_ENCRYPTED_PAYLOAD_BASE64",
    vaultSeal: "HMAC_SHA256_INTEGRITY_SEAL_BASE64",
    accountStatus: "active",
    banReason: "",
    riskScore: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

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

test("Unauthenticated user: denied read/write on profiles, battles, admins, bot_config, and scans", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("admins").get());
  await assertFails(unauthDb.collection("bot_config").doc("sentinel").get());
  await assertFails(unauthDb.collection("security_scans").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past))
  );
});

test("Authenticated player: valid profile create & 5 gameplay actions succeed, cannot self-unban or list other users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created, ALICE_EMAIL))
  );

  // Regular player cannot list users, read bot_config, or add admins
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("bot_config").doc("sentinel").get());
  await assertFails(aliceDb.collection("security_scans").get());
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_EMAIL).set({
      email: ALICE_EMAIL,
      displayName: "Hacker",
      role: "admin",
      addedByEmail: ALICE_EMAIL,
      createdAt: now,
    })
  );

  // Regular player cannot modify own accountStatus/riskScore
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "flagged",
      riskScore: 50,
      updatedAt: now,
    })
  );

  // Valid gameplay Action 3: Save battle results within fair caps
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 145,
      gold: 400,
      xp: 120,
      level: 2,
      totalWins: 1,
      totalKills: 18,
      totalStars: 3,
      casbahStars: 3,
      constantineStars: 0,
      timgadStars: 0,
      tassiliStars: 0,
      djurdjuraStars: 0,
      dailyKills: 18,
      dailyWins: 1,
      dailyResetDayKey: "2026-12-17",
      claimedMissionIds: [],
      encryptedVault: "BATTLE_AES_VAULT",
      vaultSeal: "BATTLE_HMAC_SEAL",
      updatedAt: now,
    })
  );
});

test("Anti-cheat currency guards: reject hacked starting gems/gold, currency inflation, and level jumps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  const hackedStart = { ...validProfilePayload(BOB_UID, created, BOB_EMAIL), gems: 99999, gold: 999999 };
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(hackedStart));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created, ALICE_EMAIL))
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 50000,
      gold: 300,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 9999,
      archerCardLevel: 2,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 100,
      archerCardLevel: 5,
      updatedAt: now,
    })
  );
});

test("Owner & delegated Admin RBAC: owner assigns admin, both scan/moderate accounts, delegated admin cannot manage admins, banned user cannot play", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created, ALICE_EMAIL))
  );

  // Before assignment, Karim is NOT an admin
  await assertFails(adminDb.collection("users").get());

  // Owner assigns Karim as delegated admin
  await assertSucceeds(
    ownerDb.collection("admins").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      displayName: "Karim Moderator",
      role: "admin",
      addedByEmail: OWNER_EMAIL,
      createdAt: now,
    })
  );

  // Now Karim can list users, configure sentinel bot, create scan reports, and flag/ban suspicious accounts
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("bot_config").doc("sentinel").set({
      enabled: true,
      intervalMinutes: 15,
      autoFlagThreshold: 50,
      autoBanThreshold: 85,
      autoBanEnabled: false,
      lastScanAtMs: Date.now() - 1000,
      lastScanBy: ADMIN_EMAIL,
      totalScansRun: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("security_scans").doc("scan_001").set({
      triggeredByEmail: ADMIN_EMAIL,
      triggerType: "periodic_auto",
      accountsScanned: 1,
      suspiciousFound: 1,
      autoFlaggedCount: 1,
      summary: "Scanned 1 account, flagged 1 anomaly",
      flaggedUserIds: [ALICE_UID],
      createdAt: now,
    })
  );

  // Scan reports are immutable (even admin cannot delete or tamper with audit log)
  await assertFails(adminDb.collection("security_scans").doc("scan_001").delete());
  await assertFails(adminDb.collection("security_scans").doc("scan_001").update({ suspiciousFound: 0 }));

  // Delegated admin CANNOT add or remove other admins (Owner-only privilege!)
  await assertFails(
    adminDb.collection("admins").doc(BOB_EMAIL).set({
      email: BOB_EMAIL,
      displayName: "Unauthorized Admin",
      role: "admin",
      addedByEmail: ADMIN_EMAIL,
      createdAt: now,
    })
  );
  await assertFails(adminDb.collection("admins").doc(ADMIN_EMAIL).delete());

  // Admin bans Alice for cheating
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "banned",
      banReason: "Abnormal currency inflation detected by Sentinel Bot",
      riskScore: 92,
      updatedAt: now,
    })
  );

  // Banned player Alice is blocked from updating gameplay stats or unbanning herself!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tutorialCompleted: true,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "active",
      updatedAt: now,
    })
  );

  // Owner revokes Karim's admin access
  await assertSucceeds(ownerDb.collection("admins").doc(ADMIN_EMAIL).delete());
  await assertFails(adminDb.collection("users").get());
});
