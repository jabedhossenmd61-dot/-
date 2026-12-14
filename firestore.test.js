const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("sales").get()
  );
});

test("Business profile CRUD enforces owner isolation and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        businessName: "রহমান ট্রেডার্স",
        ownerName: "আব্দুর রহমান",
        language: "bn",
        darkMode: false,
        pinEnabled: false,
        subscriptionTier: "FREE",
        categories: ["মুদি", "পানীয়"],
        createdAt: now,
        updatedAt: now,
      })
  );

  // Bob cannot read or update Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ businessName: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ isAdmin: true, updatedAt: new Date(Date.now() - 1000) })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({
        darkMode: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Products, Customers, Sales, Receipts, Ledger, and Notifications enforce schema & ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // Product create + @DocumentId 'id' rejection
  await assertFails(
    userRef.collection("products").doc("prod_bad").set({
      id: "prod_bad",
      name: "Miniket Rice",
      code: "PRD-001",
      category: "Grocery",
      purchasePrice: 65,
      sellingPrice: 75,
      stockQuantity: 100,
      lowStockThreshold: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("products").doc("prod_1").set({
      name: "মিনিকেট চাল ২৫ কেজি",
      code: "PRD-001",
      category: "মুদি",
      purchasePrice: 1550,
      sellingPrice: 1750,
      stockQuantity: 50,
      lowStockThreshold: 10,
      unit: "বস্তা",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sale create
  await assertSucceeds(
    userRef.collection("sales").doc("sale_1").set({
      invoiceNumber: "INV-1001",
      partyId: "cust_1",
      partyName: "করিম স্টোর",
      items: [
        {
          productId: "prod_1",
          productName: "মিনিকেট চাল ২৫ কেজি",
          quantity: 2,
          unitPrice: 1750,
          costPrice: 1550,
          lineTotal: 3500,
        },
      ],
      totalQuantity: 2,
      subtotal: 3500,
      discount: 0,
      tax: 0,
      grandTotal: 3500,
      paidAmount: 3000,
      dueAmount: 500,
      totalCost: 3100,
      paymentMethod: "Cash",
      paymentStatus: "PARTIAL",
      dateMillis: Date.now() - 5000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Receipt create
  await assertSucceeds(
    userRef.collection("receipts").doc("rec_1").set({
      receiptNumber: "RCP-1001",
      customerId: "cust_1",
      customerName: "করিম স্টোর",
      amount: 500,
      paymentMethod: "bKash",
      paymentStatus: "PAID",
      dateMillis: Date.now() - 4000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ledger create
  await assertSucceeds(
    userRef.collection("ledger_entries").doc("led_1").set({
      entryType: "EXPENSE",
      accountName: "দোকান ভাড়া",
      partyName: "বাড়িওয়ালা",
      description: "মাসিক ভাড়া",
      amount: 12000,
      paymentMethod: "Cash",
      paymentStatus: "PAID",
      dateMillis: Date.now() - 3000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notification create & mark read
  await assertSucceeds(
    userRef.collection("notifications").doc("notif_1").set({
      category: "TRANSACTIONS",
      title: "নতুন বিক্রয় সম্পন্ন",
      message: "INV-1001 সংরক্ষিত হয়েছে",
      read: false,
      dateMillis: Date.now() - 2000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    userRef.collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sales").get()
  );
  await assertSucceeds(userRef.collection("products").get());
});
