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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleRoomPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    hostUid: ALICE_UID,
    roomCode: "LUDO42",
    isPublic: true,
    status: "WAITING",
    ruleVariant: "CLASSIC",
    maxPlayers: 4,
    entryStake: 100,
    potCoins: 100,
    memberUids: [ALICE_UID],
    playerNames: ["Alice"],
    playerColors: ["RED"],
    tokensFlat: Array(16).fill(-1),
    capturesFlat: [0, 0, 0, 0],
    currentPlayerIndex: 0,
    diceValue: 6,
    consecutiveSixes: 0,
    turnPhase: "WAITING_FOR_ROLL",
    lastActionMessage: "Alice created room LUDO42",
    winnerColors: [],
    turnNumber: 1,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write profiles, leaderboard, or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("online_rooms").doc("LUDO42").set(sampleRoomPayload()));
  await assertFails(unauthDb.collection("online_rooms").where("isPublic", "==", true).where("status", "==", "WAITING").get());
});

test("Users can read/write only their own profile with valid virtualCoins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      matchesPlayed: 0,
      wins: 0,
      virtualCoins: 1000,
      lastDailyBonusEpochMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject negative coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      virtualCoins: -50,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      wins: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Signed-in users can read leaderboard, but only write their own entry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      virtualCoins: 1500,
      wins: 2,
      matchesPlayed: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can query leaderboard ordered by virtualCoins
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("virtualCoins", "desc").limit(20).get()
  );

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      virtualCoins: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Host creates staked room, Bob joins contributing stake to pot, Host starts, only active turn player moves", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Alice creates room LUDO42 with entryStake=100, potCoins=100
  await assertSucceeds(aliceDb.collection("online_rooms").doc("LUDO42").set(sampleRoomPayload()));

  // Reject room with mismatched initial potCoins != entryStake
  await assertFails(
    aliceDb.collection("online_rooms").doc("BADPOT").set(
      sampleRoomPayload({ roomCode: "BADPOT", entryStake: 100, potCoins: 9999 })
    )
  );

  // 2. Bob joins room LUDO42 without adding entryStake -> fails
  await assertFails(
    bobDb.collection("online_rooms").doc("LUDO42").update({
      memberUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      playerColors: ["RED", "YELLOW"],
      tokensFlat: Array(16).fill(-1),
      potCoins: 100,
      lastActionMessage: "Bob cheated pot",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. Bob joins room LUDO42 and contributes entryStake (potCoins 100 -> 200)
  await assertSucceeds(
    bobDb.collection("online_rooms").doc("LUDO42").update({
      memberUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      playerColors: ["RED", "YELLOW"],
      tokensFlat: Array(16).fill(-1),
      potCoins: 200,
      lastActionMessage: "Bob joined the table",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Bob (non-host) cannot start the match
  await assertFails(
    bobDb.collection("online_rooms").doc("LUDO42").update({
      status: "PLAYING",
      turnPhase: "WAITING_FOR_ROLL",
      currentPlayerIndex: 0,
      lastActionMessage: "Bob forced start",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // 5. Alice (host) starts match
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc("LUDO42").update({
      status: "PLAYING",
      turnPhase: "WAITING_FOR_ROLL",
      currentPlayerIndex: 0,
      lastActionMessage: "Match started! Alice's turn",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // 6. Charlie cannot read PLAYING room
  await assertFails(charlieDb.collection("online_rooms").doc("LUDO42").get());

  // 7. Alice makes valid turn update and finishes match
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc("LUDO42").update({
      tokensFlat: [56, 56, 56, 56, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1],
      capturesFlat: [1, 0, 0, 0],
      currentPlayerIndex: 0,
      diceValue: 6,
      consecutiveSixes: 1,
      turnPhase: "GAME_OVER",
      lastActionMessage: "Alice wins!",
      winnerColors: ["RED", "YELLOW"],
      status: "FINISHED",
      turnNumber: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // 8. Terminal state locking: no updates allowed after FINISHED
  await assertFails(
    aliceDb.collection("online_rooms").doc("LUDO42").update({
      lastActionMessage: "Reopened",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});
