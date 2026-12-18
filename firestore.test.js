const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_calorias_123";
const BOB_UID = "bob_calorias_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    selectedCoach: "SARGENTO",
    weightKg: 76.5,
    heightCm: 176.0,
    ageYears: 28,
    somatotype: "MESOMORFO",
    goal: "MANTENER",
    dailyCalorieGoal: 2450,
    dailyProteinGoal: 145,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMealPayload(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    dateKey: "2026-12-02",
    year: 2026,
    dishName: "Pollo a la plancha con arroz",
    ingredients: ["Pechuga de pollo", "Arroz blanco", "Brócoli"],
    isBeverage: false,
    portionGrams: 350,
    volumeCm3: 0,
    dietTags: ["Al horno / Plancha"],
    calories: 620,
    proteinGrams: 52,
    carbsGrams: 64,
    fatGrams: 14,
    saturatedFatGrams: 4,
    unsaturatedFatGrams: 10,
    coachPersona: "AMIGO",
    coachComment: "Un plato muy equilibrado: aporta buena proteína y energía sostenida para tu día.",
    healthTip: "Añade un vaso de agua y vegetales verdes para potenciar la fibra y la saciedad.",
    scannedWithAi: true,
    photoBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validActivityPayload(uid, dateKey = "2026-12-02", ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    dateKey,
    year: 2026,
    steps: 6500,
    bonusCalories: 260,
    activitySummary: "6,500 pasos sincronizados",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any Mr. Calorias collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set(validMealPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyActivities").get()
  );
});

test("Authenticated owner: valid UserProfile create, coach switch, and body profile update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Action 1: Switch active coach only
  await assertSucceeds(
    profileRef.update({
      selectedCoach: "ABUELA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Update body settings & recalculated daily goals
  await assertSucceeds(
    profileRef.update({
      selectedCoach: "CIENTIFICO",
      weightKg: 74.0,
      heightCm: 176.0,
      ageYears: 29,
      somatotype: "ECTOMORFO",
      goal: "GANAR_MUSCULO",
      dailyCalorieGoal: 2850,
      dailyProteinGoal: 155,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    profileRef.update({
      selectedCoach: "AMIGO",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      selectedCoach: "AMIGO",
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      selectedCoach: "AMIGO",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: valid MealEntry create, list, update, delete, and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mealsCol = aliceDb.collection("users").doc(ALICE_UID).collection("meals");

  // Empty subcollection list must succeed
  await assertSucceeds(mealsCol.get());

  // Create valid meal (mirrors Kotlin repository, no @DocumentId `id` field)
  await assertSucceeds(mealsCol.doc("meal_01").set(validMealPayload(ALICE_UID)));
  await assertSucceeds(mealsCol.where("year", "==", 2026).get());
  await assertSucceeds(mealsCol.doc("meal_01").get());

  // Partial update on meal
  await assertSucceeds(
    mealsCol.doc("meal_01").update({
      calories: 650,
      proteinGrams: 55,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject meal with forbidden `id` field (matches @DocumentId invariant)
  await assertFails(
    mealsCol.doc("meal_bad_id").set({
      id: "meal_bad_id",
      ...validMealPayload(ALICE_UID),
    })
  );

  // Reject invalid calories (negative)
  await assertFails(
    mealsCol.doc("meal_neg").set({
      ...validMealPayload(ALICE_UID),
      calories: -50,
    })
  );

  // Reject invalid dateKey format
  await assertFails(
    mealsCol.doc("meal_bad_date").set({
      ...validMealPayload(ALICE_UID),
      dateKey: "2026/12/02",
    })
  );

  // Reject oversized photoBase64 (> 120000 chars)
  await assertFails(
    mealsCol.doc("meal_huge_photo").set({
      ...validMealPayload(ALICE_UID),
      photoBase64: "A".repeat(120001),
    })
  );

  // Delete own meal
  await assertSucceeds(mealsCol.doc("meal_01").delete());
});

test("Authenticated owner: valid DailyActivity create, update, and list succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const activitiesCol = aliceDb.collection("users").doc(ALICE_UID).collection("dailyActivities");

  await assertSucceeds(activitiesCol.get());
  await assertSucceeds(
    activitiesCol.doc("2026-12-02").set(validActivityPayload(ALICE_UID, "2026-12-02"))
  );

  // Partial update when syncing additional steps
  await assertSucceeds(
    activitiesCol.doc("2026-12-02").update({
      steps: 9200,
      bonusCalories: 370,
      activitySummary: "9,200 pasos + 20 min trote",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mismatched dateKey vs document ID
  await assertFails(
    activitiesCol.doc("2026-12-03").set(validActivityPayload(ALICE_UID, "2026-12-02"))
  );
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("meals").doc("bob_meal").set(validMealPayload(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("dailyActivities")
      .doc("2026-12-02")
      .set(validActivityPayload(BOB_UID, "2026-12-02"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ selectedCoach: "AMIGO" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("meals").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("meals").doc("bob_meal").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("meals").doc("bob_meal").delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("dailyActivities").doc("2026-12-02").get()
  );
});
