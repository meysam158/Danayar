const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "سارا محمدی",
    role: "STUDENT",
    grade: 10,
    academicTrack: "MATH_PHYSICS",
    selectedSubjects: ["math_10", "physics_10"],
    dailyGoalMinutes: 30,
    learningStyle: "STEP_BY_STEP",
    xp: 120,
    streakDays: 3,
    diamonds: 45,
    leagueTier: "BRONZE",
    weeklyXp: 120,
    vipPlan: "FREE",
    dailyAiQuestionsUsed: 1,
    dailyRewardedAdsUsed: 0,
    parentPinEnabled: false,
    parentDailyLimitMinutes: 90,
    parentSpendingBlocked: true,
    onboardingCompleted: true,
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

test("Unauthenticated users are denied on all Danayar collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("classrooms").get());
});

test("Student can create, read, and partially update own profile; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 220,
      weeklyXp: 220,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Client must not be able to grant itself VIP or privileged roles.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      vipPlan: "VIP_ANNUAL",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "TEACHER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ xp: 9999, updatedAt: new Date(Date.now() - 500) }));
});

test("Student lessonProgress and examAttempts enforce owner isolation and valid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonProgress").doc("math10_ch1_l1").set({
      userId: ALICE_UID,
      lessonId: "math10_ch1_l1",
      subjectId: "math_10",
      chapterId: "math10_ch1",
      status: "COMPLETED",
      bestScorePercent: 95,
      xpEarned: 50,
      mistakesCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered list on own subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lessonProgress").get()
  );

  // Cross-user subcollection read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lessonProgress").get()
  );

  // Exam attempt creation succeeds; update denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("exam_att_1").set({
      userId: ALICE_UID,
      examId: "diag_10",
      examTitle: "آزمون تعیین سطح ریاضی دهم",
      examType: "DIAGNOSTIC",
      subjectId: "math_10",
      grade: 10,
      scorePercent: 80,
      correctCount: 4,
      totalQuestions: 5,
      durationSeconds: 180,
      weakTopics: ["مجموعه‌ها"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").doc("exam_att_1").update({
      scorePercent: 100,
    })
  );
});

test("Classrooms enforce teacher ownership and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("classrooms").doc("cls_math_10a").set({
      teacherUid: ALICE_UID,
      teacherName: "استاد رضایی",
      title: "ریاضی دهم - گروه الف",
      grade: 10,
      subjectId: "math_10",
      inviteCode: "DANA10A",
      memberUids: [BOB_UID],
      assignmentCount: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher filtered list succeeds
  await assertSucceeds(
    aliceDb.collection("classrooms").where("teacherUid", "==", ALICE_UID).get()
  );

  // Enrolled student can get classroom
  await assertSucceeds(
    bobDb.collection("classrooms").doc("cls_math_10a").get()
  );

  // Enrolled student cannot update teacher's classroom
  await assertFails(
    bobDb.collection("classrooms").doc("cls_math_10a").update({
      assignmentCount: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unfiltered classrooms list fails
  await assertFails(bobDb.collection("classrooms").get());
});
