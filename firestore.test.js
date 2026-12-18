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

  // Valid rewarded Google Ad gem payout (+15 gems, dailyAdsWatched = 1) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 160,
      dailyAdsWatched: 1,
      lastRewardedAdAtMs: Date.now() - 1000,
      dailyResetDayKey: "2026-12-17",
      encryptedVault: "AD_AES_VAULT",
      vaultSeal: "AD_HMAC_SEAL",
      updatedAt: now,
    })
  );

  // Exceeding daily rewarded ad cap (dailyAdsWatched > 5) is rejected by server rules
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 175,
      dailyAdsWatched: 6,
      lastRewardedAdAtMs: Date.now() - 500,
      updatedAt: now,
    })
  );

  // Valid Google Play Gem Pack purchase (+250 gems + unique orderId + immutable receipt) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 410,
      lastPurchaseOrderId: "GPA.3311-2200-4455-99881",
      totalPurchasedGems: 250,
      encryptedVault: "IAP_AES_VAULT",
      vaultSeal: "IAP_HMAC_SEAL",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("gp_hash1234567890").set({
      userId: ALICE_UID,
      orderId: "GPA.3311-2200-4455-99881",
      productId: "clashofdz_gems_250",
      purchaseTokenHash: "abcdef1234567890abcdef123456",
      gemsGranted: 250,
      provider: "google_play",
      createdAt: now,
    })
  );

  // Replaying the exact same orderId or faking an unsupported pack size (+9999) is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 660,
      lastPurchaseOrderId: "GPA.3311-2200-4455-99881",
      totalPurchasedGems: 500,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 10409,
      lastPurchaseOrderId: "GPA.FAKE-9999",
      totalPurchasedGems: 10249,
      updatedAt: now,
    })
  );
  // Purchase audit receipts are strictly immutable (cannot edit or delete)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("gp_hash1234567890").delete()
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

test("Maintenance Mode (appConfig/status): public read of status doc only, Owner-only validated writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Assign Karim as delegated admin to verify even delegated admins CANNOT toggle maintenance mode
  await assertSucceeds(
    ownerDb.collection("admins").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      displayName: "Karim Moderator",
      role: "admin",
      addedByEmail: OWNER_EMAIL,
      createdAt: now,
    })
  );

  // Owner can enable maintenance mode with valid localized messages
  await assertSucceeds(
    ownerDb.collection("appConfig").doc("status").set({
      enabled: true,
      updatedAt: now,
      updatedByEmail: OWNER_EMAIL,
      message_ar: "صيانة سريعة لتحسين الخوادم",
      message_en: "Quick server upgrade in progress",
    })
  );

  // Everyone (even unauthenticated) can read appConfig/status
  await assertSucceeds(unauthDb.collection("appConfig").doc("status").get());
  await assertSucceeds(aliceDb.collection("appConfig").doc("status").get());

  // Nobody can list appConfig or read arbitrary other doc IDs
  await assertFails(unauthDb.collection("appConfig").get());
  await assertFails(aliceDb.collection("appConfig").doc("secret").get());

  // Regular player & delegated admin CANNOT modify maintenance status
  await assertFails(
    aliceDb.collection("appConfig").doc("status").set({
      enabled: false,
      updatedAt: now,
      updatedByEmail: ALICE_EMAIL,
    })
  );
  await assertFails(
    adminDb.collection("appConfig").doc("status").set({
      enabled: false,
      updatedAt: now,
      updatedByEmail: ADMIN_EMAIL,
    })
  );

  // Owner writes with spoofed email, extra rogue fields, or message > 300 chars are rejected
  await assertFails(
    ownerDb.collection("appConfig").doc("status").set({
      enabled: true,
      updatedAt: now,
      updatedByEmail: "spoofed@example.com",
    })
  );
  await assertFails(
    ownerDb.collection("appConfig").doc("status").set({
      enabled: true,
      updatedAt: now,
      updatedByEmail: OWNER_EMAIL,
      unexpectedField: "hack",
    })
  );
  await assertFails(
    ownerDb.collection("appConfig").doc("status").set({
      enabled: true,
      updatedAt: now,
      updatedByEmail: OWNER_EMAIL,
      message_ar: "أ".repeat(301),
    })
  );

  // Delete is denied even for Owner
  await assertFails(ownerDb.collection("appConfig").doc("status").delete());
});

test("Public player cards, Friends system & Profile customization: valid updates & friend wall lookup succeed, scraping & hijacking fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created, ALICE_EMAIL))
  );

  // Alice updates her rich profile details (first/last name, age, gender, bio, playerTag, pinned achievements, legal consent)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerTag: "DZ-A7K9M2",
      displayName: "Amira DZ",
      firstName: "Amira",
      lastName: "Benali",
      age: 23,
      gender: "female",
      bio: "Defending the Casbah!",
      avatarKey: "atlas_eagle",
      customAvatarBase64: "",
      pinnedAchievementIds: ["first_victory", "casbah_guardian"],
      legalConsentVersion: "2026.1",
      legalAcceptedAtMs: Date.now() - 5000,
      updatedAt: now,
    })
  );

  // Invalid age (< 10) or > 4 pinned achievements are rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      age: 5,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pinnedAchievementIds: ["a1", "a2", "a3", "a4", "a5"],
      updatedAt: now,
    })
  );

  // Alice publishes her public showcase card at /public_profiles/DZ-A7K9M2
  const aliceCard = {
    userId: ALICE_UID,
    playerTag: "DZ-A7K9M2",
    displayName: "Amira DZ",
    firstName: "Amira",
    lastName: "Benali",
    age: 23,
    gender: "female",
    bio: "Defending the Casbah!",
    avatarKey: "atlas_eagle",
    customAvatarBase64: "",
    level: 4,
    totalWins: 8,
    totalKills: 120,
    totalStars: 9,
    unlockedAchievements: ["first_victory", "casbah_guardian", "slayer_50"],
    pinnedAchievements: ["first_victory", "casbah_guardian"],
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("public_profiles").doc("DZ-A7K9M2").set(aliceCard));

  // Unauthenticated cannot read public_profiles; Bob can GET Alice's card by ID but CANNOT LIST all players
  await assertFails(unauthDb.collection("public_profiles").doc("DZ-A7K9M2").get());
  await assertSucceeds(bobDb.collection("public_profiles").doc("DZ-A7K9M2").get());
  await assertFails(bobDb.collection("public_profiles").get());

  // Bob CANNOT hijack/overwrite Alice's public showcase card
  await assertFails(
    bobDb.collection("public_profiles").doc("DZ-A7K9M2").set({ ...aliceCard, userId: BOB_UID, displayName: "Hacked" })
  );

  // Bob adds Alice as a friend cleanly, but cannot add himself or read Alice's friends list
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("friends").doc("DZ-A7K9M2").set({
      userId: BOB_UID,
      friendTag: "DZ-A7K9M2",
      friendUserId: ALICE_UID,
      friendDisplayName: "Amira DZ",
      friendAvatarKey: "atlas_eagle",
      addedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("friends").doc("DZ-B8M3Q4").set({
      userId: BOB_UID,
      friendTag: "DZ-B8M3Q4",
      friendUserId: BOB_UID,
      friendDisplayName: "Myself",
      friendAvatarKey: "commander",
      addedAt: now,
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("friends").get());

  // Bob can remove Alice from his friends list
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("friends").doc("DZ-A7K9M2").delete());
});

test("Global Leaderboard, Clans, Endless/Hero/Codex & Owner Vault Passphrase Lock security rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  // Assign Karim as delegated admin to verify even delegated admin CANNOT touch /owner_security/vault_lock
  await assertSucceeds(
    ownerDb.collection("admins").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      displayName: "Karim Moderator",
      role: "admin",
      addedByEmail: OWNER_EMAIL,
      createdAt: now,
    })
  );

  // 1. Owner Vault Passphrase Lock (/owner_security/vault_lock): Owner-only!
  const vaultPayload = {
    ownerEmail: OWNER_EMAIL,
    saltBase64: "MTIzNDU2Nzg5MDEyMzQ1Ng==",
    hashBase64: "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    encryptedSeal: "QUVTMjU2R0NNX0VOQ1JZUFRFRF9WRVJJRklFUl9WRVJTSU9OXzE=",
    iterations: 120000,
    updatedAt: now,
  };
  await assertSucceeds(ownerDb.collection("owner_security").doc("vault_lock").set(vaultPayload));
  await assertSucceeds(ownerDb.collection("owner_security").doc("vault_lock").get());
  await assertFails(adminDb.collection("owner_security").doc("vault_lock").get());
  await assertFails(aliceDb.collection("owner_security").doc("vault_lock").get());
  await assertFails(unauthDb.collection("owner_security").doc("vault_lock").get());
  await assertFails(adminDb.collection("owner_security").doc("vault_lock").set({ ...vaultPayload, ownerEmail: ADMIN_EMAIL }));
  await assertFails(ownerDb.collection("owner_security").doc("vault_lock").delete());

  // 2. Alice profile with countryCode, Hero Upgrade (spending gold), Codex Claim (+10 gems), and Endless Battle record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, created, ALICE_EMAIL),
      countryCode: "FR",
      heroLevel: 1,
      bestEndlessWave: 0,
      claimedCodexIds: [],
      clanId: "",
      clanName: "",
    })
  );
  // Hero upgrade with gold reduction succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 70,
      heroLevel: 2,
      updatedAt: now,
    })
  );
  // Hero upgrade while inflating gold fails!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 500,
      heroLevel: 3,
      updatedAt: now,
    })
  );
  // Codex claim (+10 gems) & Endless wave record succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 130,
      claimedCodexIds: ["codex_casbah"],
      bestEndlessWave: 7,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("battles").doc("endless_01").set({
      userId: ALICE_UID,
      mapId: "endless",
      won: false,
      stars: 0,
      kills: 45,
      castleHpPercent: 0,
      rewardGold: 220,
      rewardGems: 14,
      createdAt: now,
    })
  );

  // 3. Global Leaderboard (/leaderboard/{uid})
  const lbEntry = {
    userId: ALICE_UID,
    playerTag: "DZ-A7K9M2",
    displayName: "Amira Paris",
    countryCode: "FR",
    avatarKey: "commander",
    level: 5,
    totalStars: 12,
    totalWins: 14,
    bestEndlessWave: 7,
    heroLevel: 2,
    clanName: "",
    score: 1670,
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(lbEntry));
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("leaderboard").get());
  // Bob cannot overwrite Alice's leaderboard entry or inflate stars > 15
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).set({ ...lbEntry, userId: BOB_UID }));
  await assertFails(bobDb.collection("leaderboard").doc(BOB_UID).set({ ...lbEntry, userId: BOB_UID, totalStars: 99 }));

  // 4. Global Clans (/clans/{clanId} + /members/{uid})
  await assertSucceeds(
    aliceDb.collection("clans").doc("clan_numidia01").set({
      name: "Numidian Lions",
      tag: "DZFR",
      motto: "Heritage & Honor",
      countryCode: "DZ",
      leaderUid: ALICE_UID,
      leaderName: "Amira Paris",
      memberCount: 1,
      totalStars: 12,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("clans").doc("clan_numidia01").collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      playerTag: "DZ-A7K9M2",
      displayName: "Amira Paris",
      countryCode: "FR",
      avatarKey: "commander",
      role: "leader",
      totalStars: 12,
      bestEndlessWave: 7,
      joinedAt: now,
    })
  );
  // Bob joins Alice's clan and increments memberCount by 1
  await assertSucceeds(
    bobDb.collection("clans").doc("clan_numidia01").collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      playerTag: "DZ-B8M3Q4",
      displayName: "Bob UK",
      countryCode: "GB",
      avatarKey: "knight",
      role: "member",
      totalStars: 6,
      bestEndlessWave: 4,
      joinedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("clans").doc("clan_numidia01").update({
      memberCount: 2,
      totalStars: 18,
      updatedAt: now,
    })
  );
  // Bob CANNOT hijack clan leaderUid or delete Alice's clan!
  await assertFails(
    bobDb.collection("clans").doc("clan_numidia01").update({
      leaderUid: BOB_UID,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("clans").doc("clan_numidia01").delete());
  // Bob leaves cleanly, then Alice (leader) deletes her clan
  await assertSucceeds(bobDb.collection("clans").doc("clan_numidia01").collection("members").doc(BOB_UID).delete());
  await assertSucceeds(aliceDb.collection("clans").doc("clan_numidia01").delete());
});


