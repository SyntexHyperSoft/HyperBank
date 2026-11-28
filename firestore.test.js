const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hyper_123";
const BOB_UID = "bob_hyper_456";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      email: "h@x.com",
      balanceRub: 1000.0,
      cashbackPoints: 10,
      preferredFormation: "JARVIS_ORB",
      initialized: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid profile, card, and transaction lifecycle succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create user profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alexey",
      email: "alexey@hyperbank.io",
      balanceRub: 148500.5,
      cashbackPoints: 2450,
      preferredFormation: "JARVIS_ORB",
      initialized: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update formation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredFormation: "VORTEX",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create card (no @DocumentId `id` field in payload)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_quantum_1")
      .set({
        userId: ALICE_UID,
        title: "Hyper Quantum",
        lastFour: "4829",
        cardNumberMasked: "5536 91•• •••• 4829",
        expiry: "11/29",
        tier: "QUANTUM",
        balance: 98500.0,
        spendingLimit: 250000.0,
        frozen: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Partial update card freeze state
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_quantum_1")
      .update({
        frozen: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject card payload with explicit `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("card_bad_id")
      .set({
        id: "card_bad_id",
        userId: ALICE_UID,
        title: "Bad Card",
        lastFour: "1111",
        cardNumberMasked: "5536 91•• •••• 1111",
        expiry: "10/28",
        tier: "VIRTUAL",
        balance: 100.0,
        spendingLimit: 5000.0,
        frozen: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List cards
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );

  // Create immutable transaction
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_001")
      .set({
        userId: ALICE_UID,
        title: "Перевод по СБП",
        subtitle: "Hyper Quantum ••4829",
        category: "TRANSFER",
        amount: 4500.0,
        incoming: false,
        cardId: "card_quantum_1",
        createdAt: ts,
      })
  );

  // List transactions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject updating or deleting immutable transaction
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_001")
      .update({ amount: 1.0 })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_001")
      .delete()
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's data", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@hyperbank.io",
      balanceRub: 50000.0,
      cashbackPoints: 100,
      preferredFormation: "SPHERE",
      initialized: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("alice_card")
      .set({
        userId: ALICE_UID,
        title: "Alice Card",
        lastFour: "9900",
        cardNumberMasked: "4276 38•• •••• 9900",
        expiry: "09/29",
        tier: "OBSIDIAN",
        balance: 50000.0,
        spendingLimit: 100000.0,
        frozen: false,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cards")
      .doc("alice_card")
      .update({ frozen: true, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});
