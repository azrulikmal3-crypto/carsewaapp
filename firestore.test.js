const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_operator_1";
const BOB_UID = "bob_operator_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAgreementPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    serialNumber: "23986",
    status: "ACTIVE",
    hirerName: "Ahmad Faizal bin Rosli",
    hirerAddress: "No. 14, Jalan Ampang, 50450 Kuala Lumpur",
    icOrPassportNo: "920415-14-5678",
    telephoneNo: "012-3456789",
    drivingLicenseNo: "DL8841209",
    licenseClass: "D",
    hotelName: "Hotel Perdana",
    roomNo: "402",
    yearText: "2026",
    takenDate: "20/11/2026",
    takenTime: "09:30 AM",
    returnDate: "22/11/2026",
    returnTime: "09:30 AM",
    days: 2,
    vehicleCategory: "CAR",
    vehicleModel: "Perodua Myvi 1.5 AV",
    registrationNo: "VAB 2398",
    dailyRateRm: 140.0,
    depositRm: 200.0,
    totalRm: 280.0,
    lateHours: 0,
    lateFeeRm: 0.0,
    notes: "Full tank on pickup",
    termsAccepted: true,
    hirerSignature: "0.1,0.5;0.4,0.4;0.8,0.6",
    authorisedSignature: "0.2,0.5;0.6,0.3;0.9,0.5",
    authorisedName: "Azrul Ikmal",
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated user: cannot read or write agreements", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/agreements`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_1").set(validAgreementPayload(ALICE_UID))
  );
});

test("Owner: can create, list, get, update, return, and delete valid agreement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_23986");

  // Create
  await assertSucceeds(docRef.set(validAgreementPayload(ALICE_UID)));

  // List & Get
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/agreements`).get());
  await assertSucceeds(docRef.get());

  // Partial update while ACTIVE
  await assertSucceeds(
    docRef.update({
      days: 3,
      totalRm: 420.0,
      notes: "Extended by 1 day",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Transition to RETURNED (terminal)
  await assertSucceeds(
    docRef.update({
      status: "RETURNED",
      lateHours: 2,
      lateFeeRm: 20.0,
      totalRm: 440.0,
      notes: "Returned 2 hours late - RM20 surcharge applied",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal lock: cannot edit once RETURNED
  await assertFails(
    docRef.update({
      notes: "Tamper after return",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner can delete
  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's agreements", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection(`users/${ALICE_UID}/agreements`).doc("memo_1").set(validAgreementPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/agreements`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_2").set(validAgreementPayload(BOB_UID)));
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_1").update({
      notes: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/agreements`).doc("memo_1").delete());
});

test("Schema & Red Team guards: rejects @DocumentId id key, ghost fields, future timestamps, invalid enum, immutable createdAt/userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection(`users/${ALICE_UID}/agreements`);

  // Reject extra @DocumentId 'id' field
  await assertFails(col.doc("memo_bad_id").set(validAgreementPayload(ALICE_UID, { id: "memo_bad_id" })));

  // Reject ghost field
  await assertFails(col.doc("memo_ghost").set(validAgreementPayload(ALICE_UID, { isAdmin: true })));

  // Reject userId spoofing
  await assertFails(col.doc("memo_spoof").set(validAgreementPayload(BOB_UID)));

  // Reject creating directly as RETURNED
  await assertFails(col.doc("memo_skip").set(validAgreementPayload(ALICE_UID, { status: "RETURNED" })));

  // Reject invalid vehicleCategory
  await assertFails(col.doc("memo_cat").set(validAgreementPayload(ALICE_UID, { vehicleCategory: "HELICOPTER" })));

  // Reject tampered future timestamp
  await assertFails(
    col.doc("memo_future").set(validAgreementPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid doc, then test immutable createdAt & userId on update
  await assertSucceeds(col.doc("memo_immut").set(validAgreementPayload(ALICE_UID)));
  await assertFails(
    col.doc("memo_immut").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    col.doc("memo_immut").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
