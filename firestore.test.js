const test = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const DATABASE_ID = "ai-studio-android-bcekka-6a0a7848-ff6a-402b-a5c0-c3975052992b";
const HOST = "127.0.0.1";
const PORT = 8085;

const ALICE_UID = "alice_motoyol_1";
const BOB_UID = "bob_motoyol_2";

function pastDate() {
  return new Date(Date.now() - 2000);
}

function validProfile(userId, overrides = {}) {
  const now = pastDate();
  return {
    userId,
    displayName: "Emre K.",
    preferredRole: "PASSENGER",
    totalTrips: 0,
    driverTrips: 0,
    driverEarningsTry: 0,
    walletBalanceTry: 450,
    ratingAvg: 4.9,
    vehicleModel: "Yamaha NMAX 155",
    vehiclePlate: "34 MY 482",
    defaultPayment: "CARD",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validTrip(userId, overrides = {}) {
  return {
    userId,
    role: "PASSENGER",
    tier: "MOTO_TAG",
    status: "COMPLETED",
    pickupName: "Kadıköy Rıhtım",
    dropoffName: "Beşiktaş Meydan",
    distanceKm: 6.4,
    durationMin: 14,
    fareTry: 145,
    tipTry: 20,
    paymentMethod: "CARD",
    partnerName: "Kerem Y.",
    plate: "34 MOT 19",
    vehicleModel: "Honda PCX 125",
    rating: 5,
    createdAt: pastDate(),
    ...overrides,
  };
}

function validPlace(userId, overrides = {}) {
  const now = pastDate();
  return {
    userId,
    label: "Ev",
    districtId: "kadikoy",
    addressNote: "Moda Cad. No: 12",
    kind: "HOME",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("MotoYol Firestore rules suite", async (t) => {
  const testEnv = await initializeTestEnvironment({
    projectId: "demo-no-project",
    firestore: {
      databaseId: DATABASE_ID,
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: HOST,
      port: PORT,
    },
  });

  t.after(async () => {
    await testEnv.cleanup();
  });

  await t.test("unauthenticated access is denied everywhere", async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
    await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
    await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trips").get());
    await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savedPlaces").get());
  });

  await t.test("owner can CRUD own profile and rejects invalid mutations", async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DATABASE_ID);
    await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
    await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
    await assertSucceeds(
      aliceDb.collection("users").doc(ALICE_UID).update({
        preferredRole: "DRIVER",
        driverTrips: 1,
        driverEarningsTry: 120,
        updatedAt: pastDate(),
      }),
    );
    await assertFails(
      aliceDb.collection("users").doc(ALICE_UID).update({
        isAdmin: true,
        updatedAt: pastDate(),
      }),
    );
    await assertFails(
      aliceDb.collection("users").doc(ALICE_UID).update({
        ratingAvg: 9.5,
        updatedAt: pastDate(),
      }),
    );
  });

  await t.test("cross-user access is strictly denied", async () => {
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore(DATABASE_ID);
    await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
    await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trips").doc("t1").set(validTrip(ALICE_UID)));
    await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedPlaces").get());
  });

  await t.test("trips are immutable logs and savedPlaces allow owner updates", async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DATABASE_ID);
    const tripRef = aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_1");
    await assertSucceeds(tripRef.set(validTrip(ALICE_UID)));
    await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("trips").get());
    await assertFails(tripRef.update({ fareTry: 1 }));
    await assertFails(
      aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_bad").set(validTrip(ALICE_UID, { tier: "HELICOPTER" })),
    );

    const placeRef = aliceDb.collection("users").doc(ALICE_UID).collection("savedPlaces").doc("home");
    await assertSucceeds(placeRef.set(validPlace(ALICE_UID)));
    await assertSucceeds(placeRef.update({ label: "Evim", addressNote: "Bahariye", updatedAt: pastDate() }));
    await assertSucceeds(placeRef.delete());
  });
});
