const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_ALICE = "alice_customer_1";
const CUSTOMER_BOB = "bob_customer_2";
const OWNER_UID = "nitin_owner_uid";
const OWNER_EMAIL = "nitingarg148@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    orderNumber: "MKP-1001",
    customerName: "Rajesh Sharma",
    customerPhone: "9876543210",
    addressLine: "Plot 14, Timber Market, Garh Road",
    city: "Hapur",
    state: "Uttar Pradesh",
    pincode: "245101",
    itemsSummary: "P U Sealer (10 x Litre), Epoxy Thinner (1 x Bucket 20L)",
    lineItems: ["pu_sealer|P U Sealer|Litre|10|230.0|2300.0", "epoxy_thinner|Epoxy Thinner|Bucket (20L)|1|1800.0|1800.0"],
    itemCount: 2,
    totalLitres: 30,
    totalAmount: 4100,
    paymentMethod: "COD",
    status: "Pending",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validInquiryPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    inquiryNumber: "INQ-5001",
    customerName: "Vikas Furniture Works",
    customerPhone: "9811223344",
    city: "Jaipur",
    state: "Rajasthan",
    productInterest: "Melamine Clear (Glossy)",
    estimatedQuantity: "5 Drums (1000 Litres)",
    message: "Need bulk wholesale quote for Jaipur delivery next week.",
    status: "New",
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

test("Unauthenticated user cannot read or write orders or inquiries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("orders").doc("ord_1").set(validOrderPayload(CUSTOMER_ALICE)));
  await assertFails(unauthDb.collection("inquiries").doc("inq_1").set(validInquiryPayload(CUSTOMER_ALICE)));
});

test("Customer can create order, query own orders, and cancel Pending order", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set(validOrderPayload(CUSTOMER_ALICE))
  );

  // Scoped query matching Kotlin OrderRepository
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", CUSTOMER_ALICE).get()
  );

  // Unfiltered query as customer must fail
  await assertFails(aliceDb.collection("orders").get());

  // Customer can cancel own Pending order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state locking: customer cannot re-open Cancelled order
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Confirmed",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Shadow update, ghost id field, spoofed userId, and invalid pincode are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();

  // Ghost @DocumentId 'id' field must fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_ghost").set(validOrderPayload(CUSTOMER_ALICE, { id: "ord_ghost" }))
  );

  // Spoofed userId must fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_spoof").set(validOrderPayload(CUSTOMER_BOB))
  );

  // Invalid pincode (5 digits) must fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_pin").set(validOrderPayload(CUSTOMER_ALICE, { pincode: "24510" }))
  );

  // Bypassing initial status Pending -> Confirmed must fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_stat").set(validOrderPayload(CUSTOMER_ALICE, { status: "Confirmed" }))
  );

  // Future timestamp (> request.time) must fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_future").set(validOrderPayload(CUSTOMER_ALICE, { createdAt: new Date(Date.now() + 120000) }))
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's order or shipping profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_alice").set(validOrderPayload(CUSTOMER_ALICE));
    await ctx.firestore().collection("users").doc(CUSTOMER_ALICE).collection("shipping").doc("default").set({
      userId: CUSTOMER_ALICE,
      customerName: "Alice",
      customerPhone: "9876543210",
      addressLine: "Main Market",
      city: "Hapur",
      state: "UP",
      pincode: "245101",
      updatedAt: new Date(Date.now() - 2000),
    });
  });

  const bobDb = testEnv.authenticatedContext(CUSTOMER_BOB).firestore();
  await assertFails(bobDb.collection("orders").doc("ord_alice").get());
  await assertFails(bobDb.collection("orders").doc("ord_alice").update({
    status: "Cancelled",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(bobDb.collection("users").doc(CUSTOMER_ALICE).collection("shipping").get());
});

test("Verified store admin can list all orders and update fulfillment status; unverified email spoof fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_alice").set(validOrderPayload(CUSTOMER_ALICE));
    await ctx.firestore().collection("inquiries").doc("inq_alice").set(validInquiryPayload(CUSTOMER_ALICE));
  });

  // Spoofed admin with email_verified: false MUST fail
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collection("orders").get());
  await assertFails(spoofAdminDb.collection("orders").doc("ord_alice").update({
    status: "Confirmed",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Verified store owner Nitin Garg succeeds
  const adminDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(adminDb.collection("inquiries").get());
  await assertSucceeds(adminDb.collection("orders").doc("ord_alice").update({
    status: "Dispatched",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(adminDb.collection("inquiries").doc("inq_alice").update({
    status: "Contacted",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Customer can create inquiry and save shipping profile", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();
  await assertSucceeds(
    aliceDb.collection("inquiries").doc("inq_1").set(validInquiryPayload(CUSTOMER_ALICE))
  );
  await assertSucceeds(
    aliceDb.collection("inquiries").where("userId", "==", CUSTOMER_ALICE).get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_ALICE).collection("shipping").doc("default").set({
      userId: CUSTOMER_ALICE,
      customerName: "Alice",
      customerPhone: "9876543210",
      addressLine: "Plot 12, Sector 4",
      city: "Meerut",
      state: "Uttar Pradesh",
      pincode: "250001",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
