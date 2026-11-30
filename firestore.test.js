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

test("Unauthenticated user cannot read or write user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.edu",
      displayName: "Alice",
      role: "student",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create profile with student or teacher role and complete school onboarding", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Step 1: Role selection creates profile with onboardingCompleted = false
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.edu",
      displayName: "Alice",
      role: "student",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Step 2: School selection completes onboarding
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      school: "University of the Philippines",
      schoolSetupSkipped: false,
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Step 3: Post-onboarding profile can update school, cannot switch role or revert onboarding
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      school: "Ateneo de Manila University",
      schoolSetupSkipped: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "teacher",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingCompleted: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects invalid roles, extra fields, @DocumentId id field, immutable changes, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "admin",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      role: "teacher",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "teacher",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "teacher",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Owner cannot read, list, create, update, or delete another user's profile", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.edu",
      displayName: "Bob",
      role: "teacher",
      school: "De La Salle University",
      schoolSetupSkipped: false,
      onboardingCompleted: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: ALICE_UID,
      role: "student",
      school: "",
      schoolSetupSkipped: false,
      onboardingCompleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      school: "Hijacked School",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("User can read/write their own subcollections; others and unauth are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("1").set({
      id: 1,
      userId: ALICE_UID,
      name: "Mathematics"
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subjects").doc("1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subjects").doc("2").set({
      id: 2,
      userId: BOB_UID,
      name: "Physics"
    })
  );

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").doc("1").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").doc("3").set({
      id: 3,
      userId: "unauth",
      name: "Chemistry"
    })
  );
});
