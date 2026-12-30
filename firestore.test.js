const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_merchant_1";
const BOB_UID = "bob_merchant_2";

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

const past = (ms = 5000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write any shop data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("shops").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauthDb
      .collection("shops")
      .doc(ALICE_UID)
      .collection("products")
      .doc("p1")
      .set({
        ownerUid: ALICE_UID,
        name: "Boisson",
        category: "Boissons",
        retailUnit: "bouteille",
        unitsPerPack: 12,
        buyPricePack: 4200,
        unitCost: 350,
        retailPrice: 500,
        stockQty: 12,
        lowStockThreshold: 4,
        createdAt: past(),
        updatedAt: past(),
      })
  );
});

test("Shop create, read non-existent, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const shopRef = aliceDb.collection("shops").doc(ALICE_UID);

  // Reading non-existent own shop doc should succeed for first-time initialization
  await assertSucceeds(shopRef.get());

  // Create shop
  await assertSucceeds(
    shopRef.set({
      ownerUid: ALICE_UID,
      name: "Boutique Bacongo",
      currency: "XAF",
      phone: "+242060000000",
      address: "Brazzaville",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Update shop
  await assertSucceeds(
    shopRef.update({
      name: "Boutique Bacongo Plus",
      updatedAt: past(1000),
    })
  );

  // Bob cannot read or update Alice's shop
  await assertFails(bobDb.collection("shops").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("shops").doc(ALICE_UID).update({
      name: "Hack",
      updatedAt: past(500),
    })
  );

  // Ghost field & createdAt mutation rejected
  await assertFails(
    shopRef.update({
      isAdmin: true,
      updatedAt: past(500),
    })
  );
  await assertFails(
    shopRef.update({
      createdAt: past(500),
      updatedAt: past(500),
    })
  );
});

test("Products: wholesale-to-retail payload, stock update, bounds, and @DocumentId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const productsCol = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("products");

  // Empty collection list succeeds for owner
  await assertSucceeds(productsCol.get());

  // Create product matching Kotlin wholesale example (carton of 12 @ 4200 FCFA -> 350 FCFA/bottle)
  await assertSucceeds(
    productsCol.doc("prod_1").set({
      ownerUid: ALICE_UID,
      name: "Soda 50cl",
      category: "Boissons",
      retailUnit: "bouteille",
      wholesaleUnit: "carton",
      unitsPerPack: 12,
      buyPricePack: 4200,
      unitCost: 350,
      retailPrice: 500,
      wholesalePrice: 5600,
      stockQty: 24,
      lowStockThreshold: 6,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Stock-only partial update (e.g. after sale)
  await assertSucceeds(
    productsCol.doc("prod_1").update({
      stockQty: 20,
      updatedAt: past(1000),
    })
  );

  // Reject extra `id` field (DocumentId guard)
  await assertFails(
    productsCol.doc("prod_2").set({
      id: "prod_2",
      ownerUid: ALICE_UID,
      name: "Bad",
      category: "Autres",
      retailUnit: "pièce",
      unitsPerPack: 1,
      buyPricePack: 100,
      unitCost: 100,
      retailPrice: 150,
      stockQty: 1,
      lowStockThreshold: 1,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Reject negative stock
  await assertFails(
    productsCol.doc("prod_1").update({
      stockQty: -1,
      updatedAt: past(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    productsCol.doc("prod_3").set({
      ownerUid: ALICE_UID,
      name: "Future",
      category: "Autres",
      retailUnit: "pièce",
      unitsPerPack: 1,
      buyPricePack: 100,
      unitCost: 100,
      retailPrice: 150,
      stockQty: 1,
      lowStockThreshold: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user list/read/write denied
  await assertFails(
    bobDb.collection("shops").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    bobDb
      .collection("shops")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_1")
      .get()
  );
});

test("Price history & stock movements are append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const phRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("priceHistory")
    .doc("ph_1");
  const smRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("stockMovements")
    .doc("sm_1");

  await assertSucceeds(
    phRef.set({
      ownerUid: ALICE_UID,
      productId: "prod_1",
      productName: "Soda 50cl",
      changeType: "RESTOCK",
      packQty: 12,
      buyPricePack: 4200,
      unitCost: 350,
      retailPrice: 500,
      previousUnitCost: 320,
      previousRetailPrice: 500,
      note: "Arrivage fournisseur",
      createdAt: past(),
    })
  );
  await assertFails(phRef.update({ unitCost: 999 }));

  await assertSucceeds(
    smRef.set({
      ownerUid: ALICE_UID,
      productId: "prod_1",
      productName: "Soda 50cl",
      type: "OUT_SALE",
      quantityDelta: -3,
      stockAfter: 21,
      unitCost: 350,
      note: "Vente comptoir",
      createdAt: past(),
    })
  );
  await assertFails(smRef.update({ quantityDelta: 0 }));
});

test("Sales: COMPLETED creation and terminal CANCELLED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const saleRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("sales")
    .doc("sale_1");

  await assertSucceeds(
    saleRef.set({
      ownerUid: ALICE_UID,
      items: [
        {
          productId: "prod_1",
          productName: "Soda 50cl",
          saleMode: "DETAIL",
          quantityUnits: 2,
          packCount: 0,
          unitPriceSnapshot: 500,
          unitCostSnapshot: 350,
          lineTotal: 1000,
          lineProfit: 300,
        },
      ],
      totalAmount: 1000,
      totalCost: 700,
      grossProfit: 300,
      paymentMethod: "CASH",
      amountPaid: 1000,
      creditAmount: 0,
      status: "COMPLETED",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Cancel sale succeeds
  await assertSucceeds(
    saleRef.update({
      status: "CANCELLED",
      note: "Erreur de saisie",
      updatedAt: past(1000),
    })
  );

  // Terminal state locked: cannot reactivate or edit cancelled sale
  await assertFails(
    saleRef.update({
      status: "COMPLETED",
      updatedAt: past(500),
    })
  );
});

test("Expenses & Customers & Ledger validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const expRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("expenses")
    .doc("exp_1");
  const custRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("customers")
    .doc("cust_1");
  const ledgerRef = aliceDb
    .collection("shops")
    .doc(ALICE_UID)
    .collection("customerLedger")
    .doc("led_1");

  await assertSucceeds(
    expRef.set({
      ownerUid: ALICE_UID,
      category: "TRANSPORT",
      amount: 1500,
      description: "Taxi marchandises marché Total",
      expenseDate: "2026-12-30",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(
    expRef.update({
      expenseDate: "30/12/2026",
      updatedAt: past(500),
    })
  );

  await assertSucceeds(
    custRef.set({
      ownerUid: ALICE_UID,
      name: "Maman Grace",
      phone: "066123456",
      totalPurchased: 5000,
      totalPaid: 2000,
      balanceDue: 3000,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    custRef.update({
      totalPurchased: 5000,
      totalPaid: 3500,
      balanceDue: 1500,
      updatedAt: past(1000),
    })
  );

  await assertSucceeds(
    ledgerRef.set({
      ownerUid: ALICE_UID,
      customerId: "cust_1",
      customerName: "Maman Grace",
      type: "REPAYMENT",
      amount: 1500,
      paymentMethod: "MOBILE_MONEY",
      note: "Acompte MTN MoMo",
      createdAt: past(),
    })
  );
  await assertFails(ledgerRef.update({ amount: 5000 }));
});
