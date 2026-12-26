const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validReading(uid, now) {
  return {
    userId: uid,
    timestampMs: 1700000000000,
    titleFr: "Tirage Sacre",
    titleAr: "تخت الرمل",
    question: "Issue du voyage ?",
    houseIdsCsv: "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16",
    overriddenCsv: "",
    interpretationText: "Analyse complete du theme.",
    readingType: "RAML",
    taskinId: "boudah",
    updatedAtMs: 1700000000000,
    deleted: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validTasbih(uid, now) {
  return {
    userId: uid,
    dayLabelFr: "Dimanche",
    verseTarget: 100,
    verseCount: 50,
    nameTarget: 100,
    nameCount: 33,
    secretTarget: 100,
    secretCount: 17,
    totalCount: 100,
    updatedAtMs: 1700000000000,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write any user sync collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("readings").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readings")
      .doc("raml_1")
      .set(validReading(ALICE_UID, now))
  );
});

test("Owner can create, read, list, update, and delete readings while enforcing schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("readings")
    .doc("raml_1");

  await assertSucceeds(docRef.set(validReading(ALICE_UID, created)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("readings").get()
  );

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    docRef.update({
      interpretationText: "Mise a jour",
      updatedAtMs: 1700000005000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unexpected ghost field / @DocumentId 'id'
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readings")
      .doc("raml_2")
      .set({
        ...validReading(ALICE_UID, created),
        id: "raml_2",
      })
  );

  // Reject future tampered timestamp (> request.time)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readings")
      .doc("raml_3")
      .set(validReading(ALICE_UID, new Date(Date.now() + 60000)))
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user access is strictly denied across subcollections", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("readings")
      .doc("bob_r1")
      .set(validReading(BOB_UID, now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("readings")
      .doc("bob_r1")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("readings").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("readings")
      .doc("bob_r1")
      .update({
        titleFr: "Hijacked",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Tasbih logs enforce yyyy-MM-dd document key and owner scoping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasbih_logs")
      .doc("2026-12-26")
      .set(validTasbih(ALICE_UID, now))
  );

  // Invalid date key rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasbih_logs")
      .doc("bad-date-key")
      .set(validTasbih(ALICE_UID, now))
  );
});
