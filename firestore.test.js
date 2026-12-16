const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validApplicationPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    jobId: "nl-driver-01",
    jobTitle: "Heavy Goods & Delivery Driver",
    companyName: "Van Der Berg Transport BV",
    country: "Netherlands",
    location: "Rotterdam, Netherlands",
    salaryRange: "€2,600 – €3,200 / mo",
    applicantName: "Alice Nakato",
    applicantPhone: "+256776854853",
    passportNumber: "B1234567",
    financingOption: "LOAN",
    depositAmountUgx: 2000000,
    status: "SUBMITTED",
    processingDays: 60,
    notes: "5 years commercial driving experience",
    fullPhotoBase64: "SAMPLE_FULL_PHOTO_BASE64_PAYLOAD_OK",
    passportPhotoBase64: "SAMPLE_PASSPORT_PHOTO_BASE64_PAYLOAD_OK",
    passportDetailsBase64: "SAMPLE_PASSPORT_DETAILS_BASE64_PAYLOAD_OK",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validUserProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Nakato",
    email: "alice@example.com",
    phone: "+256776854853",
    preferredCountry: "Netherlands",
    fcmToken: "",
    notificationsEnabled: true,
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

test("Unauthenticated user cannot read or write user profiles or applications", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("applications").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("applications")
      .doc("app_1")
      .set(validApplicationPayload(ALICE_UID))
  );
});

test("Authenticated user can save and update own FCM token and notification preference", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProfile = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(aliceProfile.set(validUserProfilePayload(ALICE_UID)));
  await assertSucceeds(
    aliceProfile.update({
      fcmToken: "fcm_sample_device_token_123456",
      notificationsEnabled: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Oversized token fails
  await assertFails(
    aliceProfile.update({
      fcmToken: "T".repeat(513),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user token tamper fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fcmToken: "hijacked_token",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Authenticated user can create, list, update, withdraw, and delete own applications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const appsRef = aliceDb.collection("users").doc(ALICE_UID).collection("applications");

  // Empty collection list succeeds
  await assertSucceeds(appsRef.get());

  // Valid create (matches Kotlin toCreateMap without @DocumentId id)
  await assertSucceeds(appsRef.doc("app_1").set(validApplicationPayload(ALICE_UID)));

  // Populated list succeeds
  await assertSucceeds(appsRef.get());

  // Partial update of mutable applicant/financing details succeeds
  await assertSucceeds(
    appsRef.doc("app_1").update({
      applicantName: "Alice K. Nakato",
      applicantPhone: "+256776854853",
      passportNumber: "B9998887",
      financingOption: "FULL_INPUT",
      depositAmountUgx: 8500000,
      notes: "Upgraded to Full Input package",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Withdraw application succeeds
  await assertSucceeds(
    appsRef.doc("app_1").update({
      status: "WITHDRAWN",
      notes: "Changed target country",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: cannot update once WITHDRAWN
  await assertFails(
    appsRef.doc("app_1").update({
      notes: "Trying to edit withdrawn app",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner can delete own application
  await assertSucceeds(appsRef.doc("app_1").delete());
});

test("Cross-user isolation: Bob cannot read or write Alice's profile or applications", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserProfilePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("applications")
      .doc("app_1")
      .set(validApplicationPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("applications").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("applications")
      .doc("app_1")
      .update({ notes: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
});

test("Security bounds reject extra @DocumentId field, future timestamps, invalid deposits, and self-approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const appsRef = aliceDb.collection("users").doc(ALICE_UID).collection("applications");

  // Reject extra 'id' field
  await assertFails(
    appsRef.doc("app_bad_id").set({
      id: "app_bad_id",
      ...validApplicationPayload(ALICE_UID),
    })
  );

  // Reject future timestamp
  await assertFails(
    appsRef.doc("app_future").set(
      validApplicationPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject deposit below 2M UGX minimum
  await assertFails(
    appsRef.doc("app_low_deposit").set(
      validApplicationPayload(ALICE_UID, {
        depositAmountUgx: 500000,
      })
    )
  );

  // Reject self-setting VISA_APPROVED on create
  await assertFails(
    appsRef.doc("app_self_approve").set(
      validApplicationPayload(ALICE_UID, {
        status: "VISA_APPROVED",
      })
    )
  );

  // Reject missing/empty required upload photos on create
  await assertFails(
    appsRef.doc("app_missing_photo").set(
      validApplicationPayload(ALICE_UID, {
        passportDetailsBase64: "",
      })
    )
  );

  // Reject oversized photo upload exceeding 220,000 characters
  await assertFails(
    appsRef.doc("app_huge_photo").set(
      validApplicationPayload(ALICE_UID, {
        fullPhotoBase64: "A".repeat(220001),
      })
    )
  );

  // Reject immutable field mutation (createdAt or jobId)
  await assertSucceeds(appsRef.doc("app_ok").set(validApplicationPayload(ALICE_UID)));
  await assertSucceeds(
    appsRef.doc("app_ok").update({
      passportDetailsBase64: "UPDATED_PASSPORT_DETAILS_BASE64_OK",
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertFails(
    appsRef.doc("app_ok").update({
      jobId: "de-nurse-01",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    appsRef.doc("app_ok").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

function validPaymentPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1500);
  return {
    userId: uid,
    applicationId: "app_1",
    jobTitle: "Heavy Goods & Delivery Driver",
    payerName: "Alice Nakato",
    payerPhone: "+256772111222",
    paymentMethod: "MTN_MOMO",
    amountUgx: 2000000,
    recipientPhone: "+256776854853",
    recipientName: "EDWARD VILLA LUKWAGO",
    transactionRef: "MP2612161234A",
    status: "PENDING_VERIFICATION",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Authenticated owner can create and cancel own payment; cross-user and tampered payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const alicePayments = aliceDb.collection("users").doc(ALICE_UID).collection("payments");

  // Unauthenticated cannot read payments
  await assertFails(
    testEnv.unauthenticatedContext().firestore().collection("users").doc(ALICE_UID).collection("payments").get()
  );

  // Valid payment submission succeeds
  await assertSucceeds(alicePayments.doc("pay_1").set(validPaymentPayload(ALICE_UID)));

  // Reject tampered recipient phone
  await assertFails(
    alicePayments.doc("pay_bad_recipient").set(
      validPaymentPayload(ALICE_UID, { recipientPhone: "+256700000000" })
    )
  );

  // Reject self-verification
  await assertFails(
    alicePayments.doc("pay_self_verified").set(
      validPaymentPayload(ALICE_UID, { status: "VERIFIED" })
    )
  );

  // Bob cannot read Alice's payment
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").get()
  );

  // Alice can update Transaction ID / payer phone while PENDING_VERIFICATION
  await assertSucceeds(
    alicePayments.doc("pay_1").update({
      payerPhone: "+256701999888",
      paymentMethod: "AIRTEL_MONEY",
      transactionRef: "AIR99887766",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Alice can cancel pending payment
  await assertSucceeds(
    alicePayments.doc("pay_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal lock: cannot edit cancelled payment
  await assertFails(
    alicePayments.doc("pay_1").update({
      transactionRef: "NEWREF123",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

