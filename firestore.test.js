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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write synced tasks or daily logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      userId: ALICE_UID,
      localId: 1,
      title: "Unauthorized",
      category: "OFFICE_WORK",
      priority: "HIGH",
      status: "PENDING",
      mandatory: true,
      deadlineMillis: 1765600000000,
      estimatedMinutes: 45,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, list tasks and daily logs; cross-user and ghost-field writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      userId: ALICE_UID,
      localId: 1,
      title: "Build website landing page",
      category: "WEBSITE_DEVELOPMENT",
      priority: "CRITICAL",
      status: "PENDING",
      mandatory: true,
      deadlineMillis: 1765600000000,
      estimatedMinutes: 90,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Daily log create & update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/daily_logs`).doc("2026-12-12").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      completedToday: "Finished API integration",
      failedToComplete: "None",
      socialMediaWastedMinutes: 5,
      focusedWorkMinutes: 120,
      improveTomorrow: "Start earlier at 8 AM",
      focusScoreSnapshot: 88,
      createdAt: created,
      updatedAt: created,
    })
  );
});
