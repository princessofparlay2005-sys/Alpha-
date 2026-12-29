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

function validRunPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    pantheonId: "NATIVE_SKY",
    chapterIndex: 0,
    nodeId: "ch1_intro",
    phase: "STORY",
    worldFate: 10,
    hp: 100,
    maxHp: 115,
    faith: 50,
    maxFaith: 50,
    mana: 60,
    maxMana: 60,
    scriptureBonus: 2,
    magicBonus: 6,
    battlesWon: 0,
    battlesLost: 0,
    scriptureUses: 0,
    magicUses: 0,
    goodChoices: 0,
    darkChoices: 0,
    status: "ACTIVE",
    lastChoiceSummary: "Called upon the Thunderbird wind.",
    enemyHp: 0,
    enemyShield: 0,
    turnNumber: 0,
    dilemmaUsed: false,
    signatureCooldown: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validChroniclePayload(userId, runId = "run_001", overrides = {}) {
  return {
    userId,
    runId,
    pantheonId: "NATIVE_SKY",
    entryType: "CHOICE",
    chapterLabel: "Chapter I",
    title: "Song of the Cedar Wind",
    detail: "You sheltered the pilgrims with sacred storm-light.",
    fateDelta: 15,
    pathTag: "LIGHT",
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated users cannot read or write runs or chronicle", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("runs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set(validRunPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chronicle").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chronicle").doc("entry_1").set(validChroniclePayload(ALICE_UID))
  );
});

test("Owner can list empty runs and chronicle, create, update active run, and finalize terminal state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const runsCol = aliceDb.collection("users").doc(ALICE_UID).collection("runs");
  const chronicleCol = aliceDb.collection("users").doc(ALICE_UID).collection("chronicle");

  await assertSucceeds(runsCol.get());
  await assertSucceeds(chronicleCol.get());

  await assertSucceeds(runsCol.doc("run_001").set(validRunPayload(ALICE_UID)));

  // Partial update during battle
  await assertSucceeds(
    runsCol.doc("run_001").update({
      phase: "BATTLE",
      nodeId: "ch1_battle",
      enemyId: "anubis",
      enemyHp: 68,
      enemyShield: 8,
      turnNumber: 2,
      dilemmaUsed: false,
      signatureCooldown: 1,
      scriptureUses: 1,
      worldFate: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Append chronicle entry
  await assertSucceeds(chronicleCol.doc("entry_001").set(validChroniclePayload(ALICE_UID, "run_001")));

  // Chronicle entries are immutable
  await assertFails(chronicleCol.doc("entry_001").update({ title: "Tampered" }));

  // Finalize run to terminal state VICTORY
  await assertSucceeds(
    runsCol.doc("run_001").update({
      phase: "ENDING",
      status: "VICTORY",
      endingId: "RADIANT_COVENANT",
      battlesWon: 5,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock rejects further updates
  await assertFails(
    runsCol.doc("run_001").update({
      worldFate: 100,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Rejects cross-user access, extra ghost fields, @DocumentId 'id', invalid enums, and future timestamps", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("runs").doc("bob_run").set(validRunPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRuns = aliceDb.collection("users").doc(ALICE_UID).collection("runs");

  // Cross-user read/write denied
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").doc("bob_run").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("runs").doc("bob_run").update({ worldFate: -50 })
  );

  // Extra ghost field rejected
  await assertFails(aliceRuns.doc("run_bad1").set(validRunPayload(ALICE_UID, { isAdmin: true })));

  // DocumentId 'id' inside body rejected
  await assertFails(aliceRuns.doc("run_bad2").set(validRunPayload(ALICE_UID, { id: "run_bad2" })));

  // Invalid pantheon enum rejected
  await assertFails(aliceRuns.doc("run_bad3").set(validRunPayload(ALICE_UID, { pantheonId: "UNKNOWN" })));

  // Future timestamp rejected
  await assertFails(
    aliceRuns.doc("run_bad4").set(validRunPayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) }))
  );

  // Out-of-bounds worldFate rejected
  await assertFails(aliceRuns.doc("run_bad5").set(validRunPayload(ALICE_UID, { worldFate: 999 })));
});
