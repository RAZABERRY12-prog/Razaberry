const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const INVESTOR_UID = "investor_alice";
const FARMER_UID = "farmer_bob";
const STUDENT_UID = "student_clara";
const ADMIN_UID = "admin_root";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write any CROPITALIZE collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(INVESTOR_UID).get());
  await assertFails(unauthDb.collection("harvests").get());
  await assertFails(
    unauthDb.collection("users").doc(INVESTOR_UID).set({
      userId: INVESTOR_UID,
      displayName: "Alice",
      role: "investor",
      accountStatus: "active",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Users can self-register as investor/farmer/student but cannot self-assign admin role", async () => {
  const aliceDb = testEnv.authenticatedContext(INVESTOR_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(INVESTOR_UID).set({
      userId: INVESTOR_UID,
      displayName: "Alice Investor",
      email: "alice@example.com",
      role: "investor",
      accountStatus: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Privilege escalation blocked
  await assertFails(
    aliceDb.collection("users").doc(INVESTOR_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const bobDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Fake Admin",
      role: "admin",
      accountStatus: "active",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Farmer profile enforces pending verification and prevents self-approval", async () => {
  const bobDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    bobDb.collection("farmers").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Bob Green",
      farmerCategory: "land_partner",
      landLocation: "Napa Valley Sector 4",
      acreageHectares: 12.5,
      soilType: "Loam",
      verificationStatus: "pending",
      monthlySalaryUsd: 0,
      profitSharePercent: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("farmers").doc(FARMER_UID).update({
      verificationStatus: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Investments validate project existence and enforce pending_verification on create", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("projects").doc("proj_1").set({
      title: "Organic Saffron Ridge",
      cropType: "Saffron",
      cultivationAreaHectares: 18.0,
      farmingStage: "vegetative",
      description: "High-value organic saffron cultivation.",
      fundingGoal: 50000,
      fundingRaised: 12000,
      expectedTimelineMonths: 9,
      projectedYieldNote: "Projected seasonal yield estimate; not guaranteed.",
      status: "open",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(INVESTOR_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("investments").doc("inv_1").set({
      investorUid: INVESTOR_UID,
      projectId: "proj_1",
      projectTitle: "Organic Saffron Ridge",
      amount: 2500,
      status: "pending_verification",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot create pre-verified investment
  await assertFails(
    aliceDb.collection("investments").doc("inv_2").set({
      investorUid: INVESTOR_UID,
      projectId: "proj_1",
      projectTitle: "Organic Saffron Ridge",
      amount: 2500,
      status: "verified",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unfiltered list on investments rejected for non-admin
  await assertFails(aliceDb.collection("investments").get());
  await assertSucceeds(
    aliceDb.collection("investments").where("investorUid", "==", INVESTOR_UID).get()
  );
});

test("Harvest 70/25/5 ledger can only be written by admin and enforces exact profit split", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      grantedAt: new Date(Date.now() - 10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(INVESTOR_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const validLedger = {
    projectId: "proj_1",
    projectTitle: "Organic Saffron Ridge",
    harvestWeightKg: 1200,
    harvestRevenue: 10000,
    projectExpenses: 2000,
    contractualAdjustments: 0,
    netDistributableProfit: 8000,
    investorPool70: 5600,
    corporationShare25: 2000,
    farmerIncentive5: 400,
    verifiedByAdminUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("harvests").doc("h_1").set(validLedger));
  await assertSucceeds(adminDb.collection("harvests").doc("h_1").set(validLedger));

  // Tampered split rejected even for admin
  await assertFails(
    adminDb.collection("harvests").doc("h_2").set({
      ...validLedger,
      investorPool70: 7000,
    })
  );
});

test("Farm monitoring restricts non-authorized reads and requires filtered queries", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("farm_monitoring").doc("mon_private").set({
      projectId: "proj_1",
      projectTitle: "Private Greenhouse",
      growthStage: "Flowering",
      moisturePercent: 64.5,
      healthNote: "Optimal canopy vigor.",
      streamProtocol: "NONE",
      cameraStatus: "unconfigured",
      publicPreview: false,
      authorizedUids: [INVESTOR_UID],
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(INVESTOR_UID).firestore();
  const bobDb = testEnv.authenticatedContext(FARMER_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("farm_monitoring").where("authorizedUids", "array-contains", INVESTOR_UID).get()
  );
  await assertFails(bobDb.collection("farm_monitoring").doc("mon_private").get());
  await assertFails(bobDb.collection("farm_monitoring").get());
});
