const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    email: `${uid}@example.com`,
    authProvider: "google",
    phoneNumber: "+628123456789",
    phoneVerified: true,
    displayName: "Nadia Laut",
    gender: "FEMALE",
    preferredGender: "OPPOSITE",
    avatarId: "female_1",
    bio: "Suka ombak & musik",
    country: "Indonesia",
    interests: ["Musik", "Travel"],
    latitude: -6.2,
    longitude: 106.8,
    searchTokens: 10,
    fishingQuota: 5,
    ballGameBonusTokensToday: 0,
    ballGameStagesCleared: 0,
    lastResetDate: "2026-11-26",
    appLanguage: "id",
    blockedUserIds: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validPublicProfilePayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Nadia Laut",
    gender: "FEMALE",
    preferredGender: "OPPOSITE",
    avatarId: "female_1",
    bio: "Suka ombak",
    country: "Indonesia",
    interests: ["Musik", "Travel"],
    latitude: -6.2,
    longitude: 106.8,
    discoverable: true,
    fishingActive: false,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("stories").where("visibilityScope", "==", "NEARBY_20KM").get());
  await assertFails(unauth.collection("voice_rooms").where("active", "==", true).get());
});

test("Users private collection isolates PII and blocks ghost fields or future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      searchTokens: 9,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or modify Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ searchTokens: 0 }));

  // Reject ghost field or future timestamp
  await assertFails(
    aliceDb.collection("users").doc("extra_doc").set({
      ...validUserPayload(ALICE_UID),
      isAdmin: true,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public profiles support aligned discovery query and block cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").where("discoverable", "==", true).get()
  );
  await assertFails(bobDb.collection("public_profiles").get()); // unfiltered rejected
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({ displayName: "Hacked" })
  );
});

test("Chat rooms and messages enforce memberUids isolation and allow bot single reply", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("room_1").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID, "bot_1"],
      partnerId: "bot_1",
      partnerName: "Ayu Samudra",
      partnerAvatarId: "female_2",
      partnerGender: "FEMALE",
      partnerCountry: "Indonesia",
      partnerBot: true,
      sourceType: "MATCH",
      gameWon: true,
      gameType: "PUZZLE",
      messageCount: 0,
      consent10UserA: "PENDING",
      consent10UserB: "PENDING",
      consent20UserA: "PENDING",
      consent20UserB: "PENDING",
      profileVisibleAToB: false,
      profileVisibleBToA: false,
      blockedBy: "",
      botRepliedOnce: false,
      lastMessage: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chat_rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("chat_rooms").doc("room_1").get());

  // User message + bot single reply
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("room_1").collection("messages").doc("msg_1").set({
      roomId: "room_1",
      senderId: ALICE_UID,
      senderName: "Nadia Laut",
      memberUids: [ALICE_UID, "bot_1"],
      text: "Hai!",
      hasSensitiveWarning: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("room_1").collection("messages").doc("msg_2").set({
      roomId: "room_1",
      senderId: "bot_1",
      senderName: "Ayu Samudra",
      memberUids: [ALICE_UID, "bot_1"],
      text: "hallo",
      hasSensitiveWarning: false,
      createdAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("chat_rooms").doc("room_1").collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("chat_rooms").doc("room_1").collection("messages").doc("msg_1").get()
  );
});

test("Stories and comments enforce schema, ownership, and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Nadia Laut",
      authorAvatarId: "female_1",
      authorGender: "FEMALE",
      contentText: "Ombak sore ini tenang sekali",
      mediaType: "TEXT",
      mediaUri: "",
      latitude: -6.2,
      longitude: 106.8,
      likesCount: 0,
      likedBy: [],
      commentsCount: 0,
      visibilityScope: "NEARBY_20KM",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("stories").where("visibilityScope", "==", "NEARBY_20KM").get()
  );
  await assertFails(bobDb.collection("stories").get());
  await assertSucceeds(
    bobDb.collection("stories").doc("story_1").update({
      likesCount: 1,
      likedBy: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("stories").doc("story_1").collection("comments").doc("c_1").set({
      storyId: "story_1",
      authorId: BOB_UID,
      authorName: "Bima",
      authorAvatarId: "male_1",
      text: "Keren!",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("stories").doc("story_1").update({ contentText: "Tampered" })
  );
});

test("Voice rooms enforce max 5 participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("v_1").set({
      hostId: ALICE_UID,
      hostName: "Nadia Laut",
      title: "Santai Malam",
      language: "Indonesia",
      active: true,
      participantUids: [ALICE_UID],
      participantNames: ["Nadia Laut"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("voice_rooms").doc("v_1").update({
      participantUids: ["1", "2", "3", "4", "5", "6"],
      participantNames: ["a", "b", "c", "d", "e", "f"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
