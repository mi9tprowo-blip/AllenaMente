const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Giulia",
    ageCohort: "25-34",
    termsAccepted: true,
    calibrationCompleted: false,
    selectedTheme: "ZEN_PEBBLE",
    selectedMascot: "OWL",
    soundEnabled: true,
    zenFlowMode: false,
    reminderEnabled: false,
    reminderHour: 9,
    reminderMinute: 0,
    currentStreak: 1,
    bestStreak: 1,
    streakFreezesAvailable: 1,
    lastFreezeRefillMonth: "2026-11",
    logicScore: 50,
    memoryScore: 50,
    reflexScore: 50,
    empathyScore: 50,
    speedIndex: 520,
    unlockedLevels: {
      "raven-matrix": 1,
      "neural-circuit": 1,
      "perspective-compass": 1,
    },
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSessionPayload(uid, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    gameId: "neural-circuit",
    pillar: "LOGIC",
    level: 3,
    score: 840,
    accuracyPercent: 92,
    avgReactionMs: 680,
    durationSec: 45,
    zenModeUsed: false,
    dateKey: "2026-11-26",
    createdAt: ts,
  };
}

function validDailyStatPayload(uid, dateKey = "2026-11-26", ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    dateKey,
    sessionsCount: 2,
    totalScore: 1520,
    logicCompleted: true,
    memoryCompleted: true,
    reflexCompleted: false,
    empathyCompleted: false,
    avgAccuracy: 88,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBadgePayload(uid, badgeId = "first_spark", ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    badgeId,
    titleIt: "Prima Scintilla",
    tier: "BRONZE",
    category: "EXPLORER",
    milestoneValue: 1,
    unlockedAt: ts,
  };
}

function validFeedbackPayload(uid, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    displayName: "Giulia",
    category: "IMPROVEMENT",
    message: "Sarebbe utile avere una vista dedicata per tablet!",
    appVersion: "1.0",
    status: "NEW",
    createdAt: ts,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyStats").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("badges").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("first_spark")
      .set(validBadgePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("feedback").get());
  await assertFails(
    unauthDb.collection("feedback").doc("fb_1").set(validFeedbackPayload(ALICE_UID))
  );
});

test("UserProfile: owner can create, read, partially update settings & progress, and delete; ghost fields & immutable tampering rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Valid settings update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedTheme: "OBSIDIAN_DARK",
      zenFlowMode: true,
      selectedMascot: "FOX",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid progression update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentStreak: 2,
      bestStreak: 2,
      logicScore: 68,
      speedIndex: 615,
      lastWorkoutDate: "2026-11-26",
      unlockedLevels: { "raven-matrix": 2, "neural-circuit": 2 },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field ("isAdmin")
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      logicScore: 70,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid theme value
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedTheme: "INVALID_THEME",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject currentStreak > bestStreak on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentStreak: 5,
      bestStreak: 3,
      updatedAt: new Date(Date.now() - 180),
    })
  );

  // Reject unknown key in unlockedLevels
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedLevels: { "unknown-game": 1 },
      updatedAt: new Date(Date.now() - 160),
    })
  );

  // Reject out-of-range level (< 1 or > 100) and non-integer level in unlockedLevels
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedLevels: { "raven-matrix": 0 },
      updatedAt: new Date(Date.now() - 150),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedLevels: { "raven-matrix": 101 },
      updatedAt: new Date(Date.now() - 140),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedLevels: { "raven-matrix": "2" },
      updatedAt: new Date(Date.now() - 130),
    })
  );

  // Allow legacy game ID with valid integer level (1..100) for pre-migration profiles
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedLevels: { "raven-matrix": 2, "kinetic-mirror": 3 },
      updatedAt: new Date(Date.now() - 120),
    })
  );

  // Owner GDPR delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Cross-user isolation: Bob cannot read, write, or delete Alice's profile, sessions, or dailyStats", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .set(validSessionPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyStats")
      .doc("2026-11-26")
      .set(validDailyStatPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("first_spark")
      .set(validBadgePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_2").set(validSessionPayload(BOB_UID))
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyStats").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("badges").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("badges").doc("first_spark").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("week_streak")
      .set(validBadgePayload(BOB_UID, "week_streak"))
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("badges").doc("first_spark").delete()
  );
});

test("TrainingSession: owner can create, list (including empty), and delete; updates & extra id field denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Empty subcollection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").orderBy("createdAt", "desc").limit(50).get()
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set(validSessionPayload(ALICE_UID))
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_bad")
      .set({ ...validSessionPayload(ALICE_UID), id: "sess_bad" })
  );

  // Append-only: update denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({ score: 9999 })
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").delete()
  );
});

test("DailyStat: owner can create, list, update rings/totals, and delete; date mismatch rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyStats").orderBy("dateKey", "desc").limit(30).get()
  );

  // Valid create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyStats")
      .doc("2026-11-26")
      .set(validDailyStatPayload(ALICE_UID, "2026-11-26", created))
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyStats").doc("2026-11-26").update({
      sessionsCount: 3,
      totalScore: 2200,
      reflexCompleted: true,
      avgAccuracy: 90,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Date key mismatch with doc ID rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyStats")
      .doc("2026-11-25")
      .set(validDailyStatPayload(ALICE_UID, "2026-11-26", created))
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyStats").doc("2026-11-26").delete()
  );
});

test("UserBadge: owner can list (including empty), create, get, and delete; updates, mismatches, ghost fields, and invalid enums denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Empty subcollection list matching Kotlin repository query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").orderBy("unlockedAt", "desc").get()
  );

  // Valid create succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("first_spark")
      .set(validBadgePayload(ALICE_UID, "first_spark"))
  );

  // Owner get succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("first_spark").get()
  );

  // Immutable once earned: update denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("first_spark")
      .update({ tier: "PLATINUM" })
  );

  // Reject extra @DocumentId 'id' or ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("week_streak")
      .set({ ...validBadgePayload(ALICE_UID, "week_streak"), id: "week_streak" })
  );

  // Reject badgeId mismatch with document ID
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("week_streak")
      .set(validBadgePayload(ALICE_UID, "first_spark"))
  );

  // Reject invalid tier enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("level_5")
      .set({ ...validBadgePayload(ALICE_UID, "level_5"), tier: "DIAMOND" })
  );

  // Reject tampered future unlockedAt timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("badges")
      .doc("speed_750")
      .set(validBadgePayload(ALICE_UID, "speed_750", new Date(Date.now() + 60000)))
  );

  // Owner GDPR delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("first_spark").delete()
  );
});

test("UserFeedback: authenticated user can create, get, list own (filtered), and delete; unfiltered list, cross-user access, updates, and invalid payloads denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("feedback").doc("fb_1").set(validFeedbackPayload(ALICE_UID))
  );

  // Owner get succeeds
  await assertSucceeds(aliceDb.collection("feedback").doc("fb_1").get());

  // Filtered list matching Kotlin GDPR query succeeds
  await assertSucceeds(
    aliceDb.collection("feedback").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list on top-level collection must fail
  await assertFails(aliceDb.collection("feedback").get());

  // Cross-user read, filtered query on Alice, spoofed create, and delete must fail
  await assertFails(bobDb.collection("feedback").doc("fb_1").get());
  await assertFails(bobDb.collection("feedback").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("feedback").doc("fb_spoof").set(validFeedbackPayload(ALICE_UID)));
  await assertFails(bobDb.collection("feedback").doc("fb_1").delete());

  // Immutable: update denied even for owner
  await assertFails(
    aliceDb.collection("feedback").doc("fb_1").update({ message: "Modificato dopo invio" })
  );

  // Reject too-short message (< 5 chars)
  await assertFails(
    aliceDb.collection("feedback").doc("fb_short").set({
      ...validFeedbackPayload(ALICE_UID),
      message: "Ciao",
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("feedback").doc("fb_bad_cat").set({
      ...validFeedbackPayload(ALICE_UID),
      category: "SPAM",
    })
  );

  // Reject spoofed status != NEW
  await assertFails(
    aliceDb.collection("feedback").doc("fb_bad_status").set({
      ...validFeedbackPayload(ALICE_UID),
      status: "RESOLVED",
    })
  );

  // Reject extra ghost field / @DocumentId id
  await assertFails(
    aliceDb.collection("feedback").doc("fb_extra").set({
      ...validFeedbackPayload(ALICE_UID),
      id: "fb_extra",
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb
      .collection("feedback")
      .doc("fb_future")
      .set(validFeedbackPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Owner GDPR delete succeeds
  await assertSucceeds(aliceDb.collection("feedback").doc("fb_1").delete());
});
