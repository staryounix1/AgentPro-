const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, overrides = {}) {
  const nowPast = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "3 AI Tools Every Creator Needs",
    topic: "How to film and edit Reels in 10 minutes instead of 3 hours",
    platform: "TikTok / Reels",
    tone: "Viral",
    targetDuration: "60s",
    language: "Darija / Arabic",
    status: "SCRIPTED",
    hooks: [
      "Mazal katdaya3 3 swaya f montage?",
      "Stop using 4 apps for one Reel.",
    ],
    selectedHook: "Mazal katdaya3 3 swaya f montage?",
    scriptText: "Hook -> Problem -> ClipAgent workflow -> CTA",
    shotList: [
      "00:00-00:03 | Close-up | Holding phone looking stressed",
      "00:03-00:15 | Screen record | Showing 1-tap script & cut",
    ],
    caption: "Save 3 hours every single day with one workflow.",
    hashtags: ["#contentcreator", "#montage", "#reelsmorocco"],
    coverPrompt: "Creator studio desk with glowing neon timeline, bold framing",
    editingNotes: "Cut every 1.8s on beat drop. Zoom 110% on hook.",
    checklistMask: 3,
    createdAt: nowPast,
    updatedAt: nowPast,
    ...overrides,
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

test("Unauthenticated user cannot list, get, create, or delete projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validCreatePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .delete()
  );
});

test("Authenticated owner: Kotlin create, list, get, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Create
  await assertSucceeds(
    projectsRef.doc("proj_1").set(validCreatePayload(ALICE_UID))
  );

  // List (user-scoped subcollection query without document-field filter)
  await assertSucceeds(projectsRef.get());

  // Get
  await assertSucceeds(projectsRef.doc("proj_1").get());

  // Partial update mirroring Kotlin ContentRepository.updateProject
  await assertSucceeds(
    projectsRef.doc("proj_1").update({
      scriptText: "Updated punchier teleprompter script!",
      status: "FILMED",
      checklistMask: 7,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(projectsRef.doc("proj_1").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .set(validCreatePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProjects = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  await assertFails(aliceProjects.get());
  await assertFails(aliceProjects.doc("alice_proj").get());
  await assertFails(
    aliceProjects.doc("bob_injected").set(validCreatePayload(BOB_UID))
  );
  await assertFails(
    aliceProjects.doc("alice_proj").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceProjects.doc("alice_proj").delete());
});

test("Schema & integrity guards reject @DocumentId 'id', ghost fields, invalid status, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Reject 'id' field in create payload
  await assertFails(
    projectsRef.doc("proj_bad_id").set(
      validCreatePayload(ALICE_UID, {
        id: "proj_bad_id",
      })
    )
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    projectsRef.doc("proj_ghost").set(
      validCreatePayload(ALICE_UID, {
        isVerified: true,
      })
    )
  );

  // Reject invalid status enum
  await assertFails(
    projectsRef.doc("proj_bad_status").set(
      validCreatePayload(ALICE_UID, {
        status: "UNKNOWN_STATUS",
      })
    )
  );

  // Reject future timestamp
  await assertFails(
    projectsRef.doc("proj_future_ts").set(
      validCreatePayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject spoofed userId inside owner's subcollection
  await assertFails(
    projectsRef.doc("proj_spoof").set(
      validCreatePayload(ALICE_UID, {
        userId: BOB_UID,
      })
    )
  );

  // Create valid doc, then verify immutable fields cannot be mutated
  await assertSucceeds(
    projectsRef.doc("proj_valid").set(validCreatePayload(ALICE_UID))
  );
  await assertFails(
    projectsRef.doc("proj_valid").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    projectsRef.doc("proj_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    projectsRef.doc("proj_valid").update({
      checklistMask: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
