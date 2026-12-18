const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const MERCHANT_UID = "merchant_uid_03";
const RIDER_UID = "rider_uid_04";
const ADMIN_UID = "admin_uid_05";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("merchants").get());
  await assertFails(unauthDb.collection("ride_requests").where("customerId", "==", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("ride_requests").doc("ride_1").set({
      customerId: ALICE_UID,
      customerName: "Alice",
      vehicleType: "boda",
      pickupAddress: "Westlands",
      destinationAddress: "CBD",
      distanceKm: 5.2,
      estimatedFareKes: 250,
      paymentMethod: "mpesa",
      paymentStatus: "pending",
      status: "requested",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User registration prevents self-assigned admin/rider roles and enforces ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Valid customer account creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Wanjiku",
      email: "alice@example.com",
      phoneNumber: "+254712345678",
      preferredLanguage: "en",
      activeRole: "customer",
      approvedRoles: ["customer"],
      requestedRoles: [],
      accountStatus: "active",
      city: "Nairobi",
      consentAccepted: true,
      createdAt: pastTime(10000),
      updatedAt: pastTime(10000),
    })
  );

  // Reject self-escalation to admin role on create
  await assertFails(
    aliceDb.collection("users").doc("evil_user").set({
      userId: "evil_user",
      fullName: "Evil User",
      preferredLanguage: "en",
      activeRole: "admin",
      approvedRoles: ["customer", "admin"],
      accountStatus: "active",
      consentAccepted: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Reject Ghost / @DocumentId 'id' field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      approvedRoles: ["customer", "admin"],
      updatedAt: pastTime(1000),
    })
  );

  // Valid partial update (language + city)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "sw",
      city: "Kilimani, Nairobi",
      updatedAt: pastTime(1000),
    })
  );
});

test("Email spoofing attack without email_verified=true is rejected for admin access", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "agootooz@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(
    spoofedAdminDb.collection("pricing_rules").doc("boda_ride").set({
      serviceType: "boda_ride",
      baseFareKes: 10,
      perKmKes: 5,
      minimumFareKes: 50,
      peakMultiplier: 1.0,
      platformCommissionPct: 5,
      cancellationFeeKes: 0,
      updatedAt: pastTime(),
    })
  );

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "agootooz@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    realAdminDb.collection("pricing_rules").doc("boda_ride").set({
      serviceType: "boda_ride",
      baseFareKes: 80,
      perKmKes: 35,
      minimumFareKes: 120,
      peakMultiplier: 1.2,
      platformCommissionPct: 15,
      cancellationFeeKes: 50,
      updatedBy: ADMIN_UID,
      updatedAt: pastTime(),
    })
  );
});

test("Ride requests enforce ownership, rider acceptance, terminal lock, and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("ride_requests").doc("ride_101").set({
      customerId: ALICE_UID,
      customerName: "Alice Wanjiku",
      vehicleType: "boda",
      pickupAddress: "Sarit Centre, Westlands",
      destinationAddress: "Kencom, Nairobi CBD",
      distanceKm: 5.4,
      estimatedFareKes: 270,
      paymentMethod: "mpesa",
      paymentStatus: "pending",
      status: "requested",
      createdAt: pastTime(10000),
      updatedAt: pastTime(10000),
    })
  );

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(
    aliceDb.collection("ride_requests").where("customerId", "==", ALICE_UID).get()
  );

  // Unfiltered list query fails
  await assertFails(bobDb.collection("ride_requests").get());

  // Bob cannot cancel Alice's ride
  await assertFails(
    bobDb.collection("ride_requests").doc("ride_101").update({
      status: "cancelled",
      updatedAt: pastTime(1000),
    })
  );

  // Rider accepts requested ride
  await assertSucceeds(
    riderDb.collection("ride_requests").doc("ride_101").update({
      driverId: RIDER_UID,
      driverName: "Juma Otieno",
      vehiclePlate: "KMFA 482Q",
      status: "matched",
      updatedAt: pastTime(500),
    })
  );

  // Rider completes ride
  await assertSucceeds(
    riderDb.collection("ride_requests").doc("ride_101").update({
      status: "completed",
      paymentStatus: "verified",
      updatedAt: pastTime(200),
    })
  );

  // Terminal state lock: customer cannot cancel after completed
  await assertFails(
    aliceDb.collection("ride_requests").doc("ride_101").update({
      status: "cancelled",
      updatedAt: pastTime(100),
    })
  );
});

test("Multi-restaurant food orders and wallets enforce strict zero-trust controls", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "agootooz@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();

  // Admin seeds approved restaurant
  await assertSucceeds(
    adminDb.collection("merchants").doc("merch_nyama").set({
      ownerId: MERCHANT_UID,
      businessName: "Nyama Mama Express",
      merchantType: "restaurant",
      category: "Kenyan Grill",
      zone: "Westlands",
      openingHours: "08:00 - 22:00",
      deliveryFeeKes: 150,
      etaMinutes: 30,
      rating: 4.8,
      storeOpen: true,
      verificationStatus: "approved",
      commissionRatePct: 18,
      createdAt: pastTime(10000),
      updatedAt: pastTime(10000),
    })
  );

  // Alice places food order for that restaurant
  await assertSucceeds(
    aliceDb.collection("food_orders").doc("food_1").set({
      customerId: ALICE_UID,
      customerName: "Alice Wanjiku",
      merchantId: "merch_nyama",
      merchantName: "Nyama Mama Express",
      merchantOwnerId: MERCHANT_UID,
      deliveryAddress: "Kilimani",
      itemsSummary: "1x Nyama Choma Platter, 2x Ugali",
      subtotalKes: 1200,
      deliveryFeeKes: 150,
      totalKes: 1350,
      paymentMethod: "mpesa",
      paymentStatus: "pending_verification",
      otpCode: "4829",
      status: "placed",
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    })
  );

  // Merchant accepts and sets prep time
  await assertSucceeds(
    merchantDb.collection("food_orders").doc("food_1").update({
      status: "preparing",
      prepMinutes: 25,
      updatedAt: pastTime(1000),
    })
  );

  // Wallet zero-balance creation allowed; direct balance inflation rejected!
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balanceKes: 0,
      pendingPayoutKes: 0,
      loyaltyPoints: 0,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    })
  );
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balanceKes: 999999,
      updatedAt: pastTime(500),
    })
  );
});
