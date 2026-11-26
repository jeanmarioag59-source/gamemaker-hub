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

function sampleLevelPayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Mi Primer Nivel",
    authorName: "Alice",
    tiles: [
      { x: 0, y: 280, type: "bloque" },
      { x: 40, y: 280, type: "bloque" },
      { x: 240, y: 200, type: "meta" },
    ],
    playsCount: 0,
    winsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write profiles or levels", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("levels").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_1").set(sampleLevelPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, read, list, update, and delete own level", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const levelRef = aliceDb.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_1");

  await assertSucceeds(levelRef.set(sampleLevelPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("levels").get());

  // Action 1: Edit level name and tiles
  await assertSucceeds(
    levelRef.update({
      name: "Nivel Editado",
      tiles: [
        { x: 0, y: 280, type: "bloque" },
        { x: 120, y: 280, type: "lava" },
        { x: 240, y: 200, type: "meta" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Increment plays/wins stats
  await assertSucceeds(
    levelRef.update({
      playsCount: 1,
      winsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(levelRef.delete());
});

test("Rejects ghost fields, immutable mutations, empty tiles, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const levelsCol = aliceDb.collection("users").doc(ALICE_UID).collection("levels");

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    levelsCol.doc("lvl_bad_id").set({
      ...sampleLevelPayload(ALICE_UID),
      id: "lvl_bad_id",
    })
  );

  // Empty tiles rejected
  await assertFails(
    levelsCol.doc("lvl_empty").set({
      ...sampleLevelPayload(ALICE_UID),
      tiles: [],
    })
  );

  // Future timestamp rejected
  await assertFails(
    levelsCol.doc("lvl_future").set(sampleLevelPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Valid create followed by invalid immutable update
  await assertSucceeds(levelsCol.doc("lvl_ok").set(sampleLevelPayload(ALICE_UID)));
  await assertFails(
    levelsCol.doc("lvl_ok").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Shadow/ghost field update rejected
  await assertFails(
    levelsCol.doc("lvl_ok").update({
      name: "Hack",
      isVerified: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's levels or profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalWins: 3,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
    await db.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_alice").set(
      sampleLevelPayload(ALICE_UID, new Date(Date.now() - 10000))
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("levels").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_alice").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_alice").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("levels").doc("lvl_alice").delete());
});
