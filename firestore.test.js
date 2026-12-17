const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dz_123";
const BOB_UID = "bob_dz_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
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

test("Unauthenticated user: denied read/write on profiles and battles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("battles").get()
  );
});

test("Authenticated owner: valid Kotlin profile create & action updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Action 1: Update display name & avatar + vault
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "أسد الأطلس",
      avatarKey: "tassili",
      encryptedVault: "UPDATED_AES_VAULT",
      vaultSeal: "UPDATED_HMAC_SEAL",
      updatedAt: now,
    })
  );

  // Action 2: Mark optional tutorial completed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tutorialCompleted: true,
      updatedAt: now,
    })
  );

  // Action 3: Save battle results within fair reward caps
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

  // Action 4: Spend gold/gems for card upgrade (+1) & skin
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 65,
      gold: 280,
      archerCardLevel: 2,
      equippedSkin: "royal_gold",
      ownedSkins: ["classic", "royal_gold"],
      dailyUpgrades: 1,
      dailyResetDayKey: "2026-12-17",
      encryptedVault: "SHOP_AES_VAULT",
      vaultSeal: "SHOP_HMAC_SEAL",
      updatedAt: now,
    })
  );

  // Action 5: Daily streak & mission claim within cap
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 85,
      gold: 380,
      dailyStreakDay: 1,
      lastDailyClaimDayKey: "2026-12-17",
      freeChestLastClaimMs: Date.now(),
      claimedMissionIds: ["daily_kills_15"],
      encryptedVault: "DAILY_AES_VAULT",
      vaultSeal: "DAILY_HMAC_SEAL",
      updatedAt: now,
    })
  );
});

test("Anti-cheat currency guards: reject hacked starting gems/gold, currency inflation, and level jumps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  // Reject creating account with hacked starting gems/gold
  const hackedStart = { ...validProfilePayload(BOB_UID, created), gems: 99999, gold: 999999 };
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(hackedStart));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Reject injecting +50,000 gems via battle result
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 50000,
      gold: 300,
      updatedAt: now,
    })
  );

  // Reject inflating gold during a shop card upgrade
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 9999,
      archerCardLevel: 2,
      updatedAt: now,
    })
  );

  // Reject jumping card level directly from 1 to 5
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 100,
      archerCardLevel: 5,
      updatedAt: now,
    })
  );

  // Reject shadow field, immutable createdAt mutation, and future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tutorialCompleted: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation & BattleRecord subcollection rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("battles").doc("battle_001").set({
      userId: ALICE_UID,
      mapId: "casbah",
      won: true,
      stars: 3,
      kills: 24,
      castleHpPercent: 100,
      rewardGold: 220,
      rewardGems: 25,
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("battles").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("battles").doc("battle_001").update({
      stars: 1,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("battles").get()
  );
});
