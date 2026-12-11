const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_vaishali";
const ADMIN_EMAIL = "vaishalikumre60@gmail.com";
const CUSTOMER_A_UID = "cust_alice";
const CUSTOMER_B_UID = "cust_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validVegetablePayload(now = new Date(Date.now() - 2000)) {
  return {
    nameEn: "Potato",
    nameHi: "आलू",
    searchKeywords: "potato aloo batata",
    category: "ROOTS",
    pricePerKg: 32,
    inStock: true,
    prepAvailable: true,
    imageKey: "potato",
    sortOrder: 1,
    catalogActive: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(userId, now = new Date(Date.now() - 2000)) {
  return {
    userId,
    customerName: "Ramesh Patil",
    phoneNumber: "9876543210",
    deliveryAddress: "Ramnagar, Near Hanuman Mandir, Wardha",
    deliveryCity: "Wardha, Maharashtra",
    items: [
      {
        vegId: "potato",
        nameEn: "Potato",
        nameHi: "आलू",
        weightLabel: "1kg",
        prepOption: "WHOLE",
        pricePerKg: 32,
        unitPrice: 32,
        quantity: 2,
        lineTotal: 64,
      },
    ],
    subtotal: 64,
    deliveryCharge: 50,
    totalAmount: 114,
    status: "PENDING",
    whatsappSent: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validAddressPayload(now = new Date(Date.now() - 2000)) {
  return {
    label: "Home",
    recipientName: "Ramesh Patil",
    phoneNumber: "9876543210",
    streetAddress: "Plot 14, Ramnagar",
    landmark: "Near Hanuman Mandir",
    city: "Wardha, Maharashtra",
    pincode: "442001",
    defaultAddress: true,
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

test("Unauthenticated users cannot read or write vegetables, orders, or addresses", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("vegetables").where("catalogActive", "==", true).get());
  await assertFails(unauth.collection("vegetables").doc("potato").set(validVegetablePayload()));
  await assertFails(unauth.collection("orders").where("userId", "==", CUSTOMER_A_UID).get());
  await assertFails(unauth.collection("orders").doc("order_1").set(validOrderPayload(CUSTOMER_A_UID)));
  await assertFails(unauth.collection("users").doc(CUSTOMER_A_UID).collection("addresses").get());
});

test("Admin can create, update price/stock, and delete vegetables; customers can only read catalog", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_A_UID, {
    email: "customer@example.com",
    email_verified: true,
  }).firestore();

  // Admin creates vegetable
  await assertSucceeds(adminDb.collection("vegetables").doc("potato").set(validVegetablePayload()));

  // Customer reads aligned catalog query
  await assertSucceeds(custDb.collection("vegetables").where("catalogActive", "==", true).get());

  // Customer unfiltered query fails
  await assertFails(custDb.collection("vegetables").get());

  // Customer cannot mutate catalog
  await assertFails(custDb.collection("vegetables").doc("potato").update({ pricePerKg: 1 }));
  await assertFails(custDb.collection("vegetables").doc("onion").set(validVegetablePayload()));

  // Admin updates price and stock
  await assertSucceeds(
    adminDb.collection("vegetables").doc("potato").update({
      pricePerKg: 36,
      inStock: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' injection
  await assertFails(
    adminDb.collection("vegetables").doc("onion").set({
      ...validVegetablePayload(),
      id: "onion",
    })
  );

  // Admin deletes vegetable
  await assertSucceeds(adminDb.collection("vegetables").doc("potato").delete());
});

test("Spoofed admin email with email_verified=false cannot manage catalog or list all orders", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofDb.collection("vegetables").doc("potato").set(validVegetablePayload()));
  await assertFails(spoofDb.collection("orders").get());
});

test("Customer order creation, deliveryCharge==50 enforcement, isolation, and admin status updates", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const custBDb = testEnv.authenticatedContext(CUSTOMER_B_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Valid order succeeds
  await assertSucceeds(custADb.collection("orders").doc("order_a1").set(validOrderPayload(CUSTOMER_A_UID)));

  // Reject tampered deliveryCharge != 50 or tampered totalAmount
  await assertFails(
    custADb.collection("orders").doc("order_bad_fee").set({
      ...validOrderPayload(CUSTOMER_A_UID),
      deliveryCharge: 0,
      totalAmount: 64,
    })
  );

  // Reject creating order directly as CONFIRMED
  await assertFails(
    custADb.collection("orders").doc("order_bad_status").set({
      ...validOrderPayload(CUSTOMER_A_UID),
      status: "CONFIRMED",
    })
  );

  // Customer A can list own orders; Customer B cannot read or modify Customer A's order
  await assertSucceeds(custADb.collection("orders").where("userId", "==", CUSTOMER_A_UID).get());
  await assertFails(custBDb.collection("orders").doc("order_a1").get());
  await assertFails(custBDb.collection("orders").get());
  await assertFails(
    custBDb.collection("orders").doc("order_a1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer A can mark whatsappSent = true
  await assertSucceeds(
    custADb.collection("orders").doc("order_a1").update({
      whatsappSent: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all orders and update status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("order_a1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Customer A cannot cancel after Admin confirmed (terminal/state lock)
  await assertFails(
    custADb.collection("orders").doc("order_a1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Customer saved delivery addresses are strictly isolated per user", async () => {
  const custADb = testEnv.authenticatedContext(CUSTOMER_A_UID).firestore();
  const custBDb = testEnv.authenticatedContext(CUSTOMER_B_UID).firestore();

  await assertSucceeds(
    custADb.collection("users").doc(CUSTOMER_A_UID).collection("addresses").doc("addr_1").set(validAddressPayload())
  );
  await assertSucceeds(
    custADb.collection("users").doc(CUSTOMER_A_UID).collection("addresses").get()
  );

  await assertSucceeds(
    custADb.collection("users").doc(CUSTOMER_A_UID).collection("addresses").doc("addr_1").update({
      landmark: "Near Bajaj Square",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(
    custBDb.collection("users").doc(CUSTOMER_A_UID).collection("addresses").get()
  );
  await assertFails(
    custBDb.collection("users").doc(CUSTOMER_A_UID).collection("addresses").doc("addr_1").set(validAddressPayload())
  );
});
