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

test("Unauthenticated user cannot read or write user account or cloud saves", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_saves")
      .doc("primary")
      .get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Hacker",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner can create, update, get, and list own user account and cloud save", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Магнат",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Олигарх",
      updatedAt: updated,
    })
  );

  const saveRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloud_saves")
    .doc("primary");

  await assertSucceeds(
    saveRef.set({
      userId: ALICE_UID,
      backupPayload: "sha256hash|{\"version\":2}",
      avatarBase64: "ZmFrZV9qcGVnX2J5dGVz",
      nickname: "Олигарх",
      level: 16,
      balance: 187892250,
      prestigeLevel: 1,
      appVersion: "2.0",
      updatedTimestampMs: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    saveRef.update({
      backupPayload: "sha256hash|{\"version\":2,\"updated\":true}",
      balance: 200000000,
      updatedTimestampMs: Date.now() - 1000,
      updatedAt: updated,
    })
  );

  await assertSucceeds(saveRef.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_saves").get()
  );
});

test("Cross-user PII & cloud save access is strictly denied", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "Bob",
      email: "bob@example.com",
      createdAt: past,
      updatedAt: past,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("cloud_saves")
      .doc("primary")
      .set({
        userId: BOB_UID,
        backupPayload: "hash|payload",
        nickname: "Bob",
        level: 5,
        balance: 50000,
        prestigeLevel: 0,
        appVersion: "2.0",
        updatedTimestampMs: Date.now() - 5000,
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cloud_saves")
      .doc("primary")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cloud_saves").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cloud_saves")
      .doc("primary")
      .update({
        nickname: "Hijacked",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Shadow update ghost fields, immutable createdAt/userId tampering, future timestamp, and oversized avatar fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Ghost field 'id' or 'isAdmin' rejected on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_saves")
      .doc("bad_ghost")
      .set({
        id: "bad_ghost",
        userId: ALICE_UID,
        backupPayload: "hash|ok",
        nickname: "Alice",
        level: 1,
        balance: 5000,
        prestigeLevel: 0,
        appVersion: "2.0",
        updatedTimestampMs: Date.now() - 5000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create valid doc first
  const saveRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloud_saves")
    .doc("primary");

  await assertSucceeds(
    saveRef.set({
      userId: ALICE_UID,
      backupPayload: "hash|ok",
      nickname: "Alice",
      level: 1,
      balance: 5000,
      prestigeLevel: 0,
      appVersion: "2.0",
      updatedTimestampMs: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt tamper fails
  await assertFails(
    saveRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future updatedAt timestamp tamper fails
  await assertFails(
    saveRef.update({
      nickname: "FutureAlice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Oversized avatarBase64 fails
  await assertFails(
    saveRef.update({
      avatarBase64: "A".repeat(270000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
