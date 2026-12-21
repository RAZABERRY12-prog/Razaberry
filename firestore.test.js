const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-razaberr-01b251dd-d5cb-4117-b8d0-f223747c3bfc";
const RULES = fs.readFileSync("firestore.rules", "utf8");

let testEnv;

function dbFor(uid) {
  return uid
    ? testEnv.authenticatedContext(uid).firestore(DATABASE_ID)
    : testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

function nowTs() {
  return new Date(Date.now() - 1000);
}

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test("unauthenticated users cannot read or write any collection", async () => {
  const unauth = dbFor(null);
  await assertFails(unauth.doc("publicProfiles/alice").get());
  await assertFails(unauth.doc("publicProfiles/alice").set({ userId: "alice" }));
  await assertFails(unauth.doc("friendRequests/alice_bob").get());
  await assertFails(unauth.doc("sharedSchedules/alice/days/2026-12-20").get());
  await assertFails(unauth.doc("sharedActivities/act1").get());
});

test("publicProfiles: owner can write valid profile, others can read but not overwrite", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const payload = {
    userId: "alice",
    username: "yusuf_r",
    usernameLower: "yusuf_r",
    razaberryId: "RAZA-108",
    displayName: "Yusuf",
    avatarInitial: "Y",
    course: "B.Tech CSE",
    streakDays: 6,
    totalXp: 485,
    currentActivity: "Study",
    upcomingActivity: "Gym",
    updatedAt: nowTs(),
  };

  await assertSucceeds(alice.doc("publicProfiles/alice").set(payload));
  await assertSucceeds(bob.doc("publicProfiles/alice").get());
  await assertFails(bob.doc("publicProfiles/alice").set({ ...payload, displayName: "Hacked" }));
  await assertFails(alice.doc("publicProfiles/alice").set({ ...payload, email: "secret@mail.com" }));
});

test("private settings & workspace persistence: strictly owner only and validated enum modes", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const settings = {
    visibilityCollege: "SHOW",
    visibilityStudy: "SHOW",
    visibilityExams: "HIDE",
    visibilityWorkout: "SHOW",
    visibilityWorkoutDetails: "BUSY",
    visibilityPersonal: "BUSY",
    visibilityMeals: "HIDE",
    visibilityFree: "SHOW",
    sharingPaused: false,
    notifyFriendRequests: true,
    notifyFriendAccepted: true,
    notifySharedInvites: true,
    notifySharedChanges: true,
    notifyUpcomingShared: true,
    updatedAt: nowTs(),
  };
  await assertSucceeds(alice.doc("users/alice/private/settings").set(settings));
  await assertFails(bob.doc("users/alice/private/settings").get());
  await assertFails(bob.doc("users/alice/private/settings").set(settings));
  await assertFails(alice.doc("users/alice/private/settings").set({ ...settings, visibilityCollege: "PUBLIC" }));

  const workspace = {
    ownerUid: "alice",
    name: "Alice",
    inviteCode: "RAZA-101",
    totalXp: 510,
    updatedAt: nowTs(),
  };
  await assertSucceeds(alice.doc("users/alice/workspace/profile").set(workspace));
  await assertFails(bob.doc("users/alice/workspace/profile").get());
  await assertFails(bob.doc("users/alice/workspace/profile").set({ ...workspace, ownerUid: "bob" }));
});

test("friend request & friendship lifecycle requires mutual acceptance", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const charlie = dbFor("charlie");

  const ts = nowTs();
  await assertSucceeds(
    alice.doc("friendRequests/alice_bob").set({
      fromUid: "alice",
      toUid: "bob",
      fromName: "Alice",
      fromCode: "RAZA-101",
      toName: "Bob",
      toCode: "RAZA-202",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(charlie.doc("friendRequests/alice_bob").get());
  await assertSucceeds(bob.collection("friendRequests").where("toUid", "==", "bob").get());
  // Sender cannot self-accept
  await assertFails(
    alice.doc("friendRequests/alice_bob").update({ status: "ACCEPTED", updatedAt: nowTs() })
  );
  // Cannot create friendship before acceptance
  await assertFails(
    bob.doc("friendships/alice_bob").set({
      memberUids: ["alice", "bob"],
      memberNames: { alice: "Alice", bob: "Bob" },
      memberCodes: { alice: "RAZA-101", bob: "RAZA-202" },
      status: "ACTIVE",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Atomic accept + create friendship
  const batch = bob.batch();
  batch.update(bob.doc("friendRequests/alice_bob"), { status: "ACCEPTED", updatedAt: nowTs() });
  batch.set(bob.doc("friendships/alice_bob"), {
    memberUids: ["alice", "bob"],
    memberNames: { alice: "Alice", bob: "Bob" },
    memberCodes: { alice: "RAZA-101", bob: "RAZA-202" },
    status: "ACTIVE",
    createdAt: nowTs(),
    updatedAt: nowTs(),
  });
  await assertSucceeds(batch.commit());

  await assertFails(charlie.doc("friendships/alice_bob").get());
  await assertFails(charlie.doc("friendships/alice_bob").delete());
  await assertSucceeds(alice.collection("friendships").where("memberUids", "array-contains", "alice").get());
});

test("sharedSchedules enforce authorizedUids for read and list", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const charlie = dbFor("charlie");

  await assertSucceeds(
    alice.doc("sharedSchedules/alice/days/2026-12-20").set({
      ownerId: "alice",
      ownerName: "Alice",
      dateIso: "2026-12-20",
      authorizedUids: ["bob"],
      blocks: [
        { title: "DSA Study", startMin: 540, endMin: 660, category: "Study", maskedFlag: false },
        { title: "BUSY", startMin: 780, endMin: 840, category: "Personal", maskedFlag: true },
      ],
      updatedAt: nowTs(),
    })
  );

  await assertSucceeds(bob.doc("sharedSchedules/alice/days/2026-12-20").get());
  await assertSucceeds(
    bob.collection("sharedSchedules/alice/days").where("authorizedUids", "array-contains", "bob").get()
  );
  await assertFails(charlie.doc("sharedSchedules/alice/days/2026-12-20").get());
  await assertFails(bob.doc("sharedSchedules/alice/days/2026-12-20").set({ ownerId: "alice" }));
});

test("sharedActivities enforce participant-only access and approval transitions", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const charlie = dbFor("charlie");

  await assertSucceeds(
    alice.doc("sharedActivities/act_1").set({
      creatorUid: "alice",
      creatorName: "Alice",
      participantUids: ["alice", "bob"],
      participantNames: { alice: "Alice", bob: "Bob" },
      title: "Evening Study Jam",
      description: "DSA graphs",
      location: "Library",
      category: "Study",
      dateIso: "2026-12-20",
      startMin: 1020,
      endMin: 1080,
      status: "PROPOSED",
      approvals: { alice: "APPROVED", bob: "PENDING" },
      lastUpdatedByUid: "alice",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  await assertFails(charlie.doc("sharedActivities/act_1").get());
  await assertSucceeds(
    bob.collection("sharedActivities").where("participantUids", "array-contains", "bob").get()
  );
  await assertSucceeds(
    bob.doc("sharedActivities/act_1").update({
      status: "ACCEPTED",
      approvals: { alice: "APPROVED", bob: "APPROVED" },
      lastUpdatedByUid: "bob",
      updatedAt: nowTs(),
    })
  );
  await assertFails(charlie.doc("sharedActivities/act_1").delete());
  await assertFails(
    alice.doc("sharedActivities/act_1").update({
      startMin: 1100,
      endMin: 1000,
      lastUpdatedByUid: "alice",
      updatedAt: nowTs(),
    })
  );
});

test("notifications allow targeted create and owner-only read/mark-read", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob");
  const charlie = dbFor("charlie");

  await assertSucceeds(
    alice.doc("users/bob/notifications/n1").set({
      recipientUid: "bob",
      actorUid: "alice",
      actorName: "Alice",
      type: "FRIEND_REQUEST",
      title: "New Friend Request",
      body: "Alice sent you a RAZABERRY CONNECT invite.",
      refId: "alice_bob",
      readFlag: false,
      createdAt: nowTs(),
    })
  );

  await assertFails(alice.doc("users/bob/notifications/n1").get());
  await assertFails(charlie.doc("users/bob/notifications/n1").get());
  await assertSucceeds(bob.doc("users/bob/notifications/n1").get());
  await assertSucceeds(bob.doc("users/bob/notifications/n1").update({ readFlag: true }));
  await assertFails(bob.doc("users/bob/notifications/n1").update({ title: "Tampered" }));
  await assertFails(
    charlie.doc("users/bob/notifications/n2").set({
      recipientUid: "bob",
      actorUid: "alice",
      actorName: "Alice",
      type: "FRIEND_REQUEST",
      title: "Spoof",
      body: "Spoof",
      readFlag: false,
      createdAt: nowTs(),
    })
  );
});

test("RAZABERRY HER collections are strictly owner-only and never exposed to friends or unauth", async () => {
  const alice = dbFor("alice");
  const bob = dbFor("bob"); // even if connected as friend
  const unauth = dbFor(null);
  const ts = nowTs();

  await assertSucceeds(
    alice.doc("users/alice/user_gender_preferences/main").set({
      ownerUid: "alice",
      gender: "Female",
      herEnabled: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/menstrual_profiles/main").set({
      ownerUid: "alice",
      age: 20,
      currentlyMenstruates: true,
      lastPeriodStartIso: "2026-12-05",
      avgCycleLength: 28,
      avgPeriodDuration: 5,
      regularity: "Regular",
      commonSymptoms: "Fatigue, Mild cramps",
      onboardingCompleted: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/menstrual_cycle_records/rec1").set({
      ownerUid: "alice",
      startDateIso: "2026-12-05",
      endDateIso: "2026-12-09",
      cycleLengthDays: 28,
      periodDurationDays: 5,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/period_logs/2026-12-05").set({
      ownerUid: "alice",
      dateIso: "2026-12-05",
      flow: "Medium",
      notes: "Warm tea helped",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/daily_wellness_logs/2026-12-20").set({
      ownerUid: "alice",
      dateIso: "2026-12-20",
      energyLevel: 4,
      mood: "Calm",
      sleepQuality: 4,
      discomfortLevel: 1,
      stressLevel: 2,
      exerciseComfort: "Normal",
      symptoms: "None",
      notes: "Slept well",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/cycle_predictions/next").set({
      ownerUid: "alice",
      estimatedStartIso: "2027-01-02",
      estimatedDurationDays: 5,
      confidence: "MODERATE",
      note: "Estimate only — varies naturally",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.doc("users/alice/wellness_preferences/main").set({
      ownerUid: "alice",
      notificationsEnabled: false,
      scheduleMode: "NORMAL",
      discreetNotifications: true,
      notifyUpcoming: false,
      notifyPrep: false,
      notifyLogging: false,
      notifyWellnessCheckIn: false,
      notifyMedication: false,
      updatedAt: ts,
    })
  );

  // Friends and unauthenticated users MUST be denied every single HER path
  for (const path of [
    "users/alice/user_gender_preferences/main",
    "users/alice/menstrual_profiles/main",
    "users/alice/menstrual_cycle_records/rec1",
    "users/alice/period_logs/2026-12-05",
    "users/alice/daily_wellness_logs/2026-12-20",
    "users/alice/cycle_predictions/next",
    "users/alice/wellness_preferences/main",
  ]) {
    await assertFails(bob.doc(path).get());
    await assertFails(bob.doc(path).delete());
    await assertFails(unauth.doc(path).get());
  }

  // Invalid wellness rating or invalid gender rejected
  await assertFails(
    alice.doc("users/alice/daily_wellness_logs/2026-12-21").set({
      ownerUid: "alice",
      dateIso: "2026-12-21",
      energyLevel: 99,
      sleepQuality: 3,
      discomfortLevel: 1,
      stressLevel: 1,
      updatedAt: ts,
    })
  );
});

