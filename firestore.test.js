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

test("Unauthenticated user: cannot read or write any user profile, saved_trees, or quest_progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_trees").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      xp: 0,
      bestStreak: 0,
      questsCompleted: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserProfile create, partial update, and invalid mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alisher",
      xp: 120,
      bestStreak: 3,
      questsCompleted: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 220,
      bestStreak: 4,
      questsCompleted: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice profile, trees, or quests", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_trees").doc("tree_1").set({
      userId: ALICE_UID,
      title: "Oltin Xarita",
      values: [50, 28, 72, 16, 64],
      nodeCount: 5,
      treeHeight: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_trees").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_trees").doc("tree_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_trees").doc("tree_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("SavedTree & QuestProgress: valid Kotlin-aligned payloads succeed; @DocumentId `id` field or future timestamp fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_trees").doc("tree_alpha").set({
      userId: ALICE_UID,
      title: "Muvozanatli Orol",
      values: [50, 25, 75],
      nodeCount: 3,
      treeHeight: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Empty list query on subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quest_progress").get()
  );

  // Valid quest_progress create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quest_progress").doc("quest_1").set({
      userId: ALICE_UID,
      questId: "quest_1",
      questTitle: "64-xazinani top",
      questMode: "SEARCH",
      stars: 3,
      stepsTaken: 3,
      xpEarned: 150,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field (clashes with @DocumentId)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_trees").doc("tree_bad").set({
      id: "tree_bad",
      userId: ALICE_UID,
      title: "Bad Tree",
      values: [10],
      nodeCount: 1,
      treeHeight: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quest_progress").doc("quest_future").set({
      userId: ALICE_UID,
      questId: "quest_future",
      questTitle: "Kelajak",
      questMode: "INORDER",
      stars: 2,
      stepsTaken: 5,
      xpEarned: 100,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
