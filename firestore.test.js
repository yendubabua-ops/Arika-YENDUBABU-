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

test("Unauthenticated user: cannot read or write exam_attempts, bookmarks, or lesson_progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("exam_attempts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exam_attempts")
      .doc("att_1")
      .set({
        userId: ALICE_UID,
        examType: "LESSON_PRACTICE",
        sourceId: "c6_l1",
        title: "6th Class History",
        totalQuestions: 40,
        correctCount: 35,
        wrongCount: 5,
        skippedCount: 0,
        scorePercent: 87.5,
        durationSeconds: 420,
        selectedIndices: [0, 1, 2],
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lesson_progress").get()
  );
});

test("Authenticated owner: valid exam_attempt create, list, and reject ghost/id fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exam_attempts")
      .doc("att_1")
      .set({
        userId: ALICE_UID,
        examType: "MODEL_PAPER",
        sourceId: "tet_model_1",
        title: "AP TET SA Social Model Paper 1",
        totalQuestions: 30,
        correctCount: 24,
        wrongCount: 4,
        skippedCount: 2,
        scorePercent: 80.0,
        durationSeconds: 950,
        selectedIndices: [0, 1, -1, 2],
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exam_attempts").get()
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exam_attempts")
      .doc("att_2")
      .set({
        id: "att_2",
        userId: ALICE_UID,
        examType: "MODEL_PAPER",
        sourceId: "tet_model_1",
        title: "Bad payload",
        totalQuestions: 30,
        correctCount: 20,
        wrongCount: 10,
        skippedCount: 0,
        scorePercent: 66.6,
        durationSeconds: 600,
        selectedIndices: [0, 1],
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exam_attempts")
      .doc("att_3")
      .set({
        userId: ALICE_UID,
        examType: "MODEL_PAPER",
        sourceId: "tet_model_1",
        title: "Future timestamp",
        totalQuestions: 30,
        correctCount: 20,
        wrongCount: 10,
        skippedCount: 0,
        scorePercent: 66.6,
        durationSeconds: 600,
        selectedIndices: [0, 1],
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Authenticated owner: valid bookmark and lesson_progress create/update/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("c6_l1_q1")
      .set({
        userId: ALICE_UID,
        questionId: "c6_l1_q1",
        lessonTitle: "6th Social - Lesson 1",
        questionText: "సింధు లోయ నాగరికత ప్రధాన ఓడరేవు?",
        options: ["లోథాల్", "హరప్పా", "మొహెంజోదారో", "కాలీబంగన్"],
        correctIndex: 0,
        explanation: "గుజరాత్‌లోని లోథాల్ ప్రధాన ఓడరేవు పట్టణం.",
        examTag: "AP DSC",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .set({
        userId: ALICE_UID,
        lessonId: "c6_l1",
        className: "6వ తరగతి",
        lessonTitle: "మన భూమి - చరిత్ర",
        textbookCompleted: true,
        bitsReviewed: false,
        bestPracticeScore: 32,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .update({
        bitsReviewed: true,
        bestPracticeScore: 38,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .update({
        createdAt: new Date(Date.now() - 100),
        updatedAt: new Date(Date.now() - 100),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("c6_l1_q1")
      .delete()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .set({
        userId: ALICE_UID,
        lessonId: "c6_l1",
        className: "6వ తరగతి",
        lessonTitle: "Lesson 1",
        textbookCompleted: true,
        bitsReviewed: true,
        bestPracticeScore: 40,
        createdAt: new Date(Date.now() - 5000),
        updatedAt: new Date(Date.now() - 5000),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lesson_progress").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("c6_l1")
      .update({ bestPracticeScore: 0, updatedAt: new Date(Date.now() - 1000) })
  );
});
