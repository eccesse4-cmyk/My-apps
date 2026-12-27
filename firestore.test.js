const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ayati_1";
const BOB_UID = "bob_ayati_2";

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

function makeValidProfile(uid, ts) {
  return {
    userId: uid,
    language: "fr",
    riwayah: "HAFS",
    scriptStyle: "UTHMANI",
    dailyGoalAyahs: 10,
    streakDays: 3,
    preferredReciterId: "alafasy",
    contentVersion: "2026.1-alqurancloud",
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidProgress(uid, ts) {
  return {
    userId: uid,
    surahNumber: 1,
    ayahNumber: 1,
    juzNumber: 1,
    hizbNumber: 1,
    rubNumber: 1,
    masteryScore: 80,
    easeFactor: 2.5,
    intervalDays: 6,
    repetitions: 2,
    lapses: 0,
    nextReviewEpochMs: Date.now() + 86400000,
    lastReviewedEpochMs: Date.now() - 1000,
    status: "REVIEW",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any Ayati data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Owner can create, read, and partially update profile; ghost fields and future timestamps denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "ar",
      riwayah: "WARSH",
      scriptStyle: "MAGHRIBI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalAyahs: 15,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can list empty/populated progress, bookmarks, validations; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty collection list must succeed without undefined property errors
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("validations").get());

  // Valid create + update progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_1").set(makeValidProgress(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_1").update({
      masteryScore: 95,
      status: "MASTERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable surahNumber mutation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_1").update({
      surahNumber: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid status enum must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_2").set({
      ...makeValidProgress(ALICE_UID, ts),
      ayahNumber: 2,
      status: "INVALID_STATE",
    })
  );

  // Cross-user read/list/write/delete must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("progress").doc("1_1").update({
      masteryScore: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid bookmark & validation create/delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("1_1").set({
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      riwayah: "HAFS",
      note: "Verset d'ouverture",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("validations").doc("1_1_TAFSIR").set({
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      contentType: "TAFSIR",
      reviewStatus: "PENDING",
      comment: "Révision recommandée sur la note",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("1_2").set({
      id: "1_2", // @DocumentId key must not be persisted
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 2,
      riwayah: "HAFS",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
