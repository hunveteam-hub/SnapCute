const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice";
const CLIENT_UID = "client_bob";
const OUTSIDER_UID = "outsider_charlie";
const ROOM_CODE = "K7M9XP";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 1500);
}

function futureTs() {
  return new Date(Date.now() + 60000);
}

function validRoomPayload(hostUid = HOST_UID, code = ROOM_CODE, overrides = {}) {
  const ts = nowPast();
  return {
    code,
    hostUid,
    hostName: "Alice",
    eventTitle: "Snap Party",
    status: "WAITING",
    layoutId: "strip_4",
    groupModeId: "squad",
    countdownSeconds: 5,
    shotCount: 4,
    roundNumber: 0,
    memberUids: [hostUid],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validParticipantPayload(userId, role, displayName, overrides = {}) {
  const ts = nowPast();
  return {
    userId,
    displayName,
    role,
    ready: role === "HOST",
    shotsCompleted: 0,
    joinedAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

async function seedRoomWithHost(roomCode = ROOM_CODE, status = "WAITING", members = [HOST_UID]) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("boothRooms")
      .doc(roomCode)
      .set(validRoomPayload(HOST_UID, roomCode, { status, memberUids: members }));
    await db
      .collection("boothRooms")
      .doc(roomCode)
      .collection("participants")
      .doc(HOST_UID)
      .set(validParticipantPayload(HOST_UID, "HOST", "Alice"));
  });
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

test("Unauthenticated users cannot read, list, or create rooms", async () => {
  await seedRoomWithHost();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("boothRooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("boothRooms").get());
  await assertFails(unauthDb.collection("boothRooms").doc("AB23CD").set(validRoomPayload()));
});

test("Host atomically creates room and HOST participant in batch", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const batch = hostDb.batch();
  const roomRef = hostDb.collection("boothRooms").doc(ROOM_CODE);
  const partRef = roomRef.collection("participants").doc(HOST_UID);
  batch.set(roomRef, validRoomPayload());
  batch.set(partRef, validParticipantPayload(HOST_UID, "HOST", "Alice"));
  await assertSucceeds(batch.commit());
});

test("Host cannot create room with invalid code, extra id field, or future timestamp", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  // Invalid chars (0 and O disallowed)
  await assertFails(
    hostDb.collection("boothRooms").doc("00OOOO").set(validRoomPayload(HOST_UID, "00OOOO"))
  );
  // Shadow/extra @DocumentId field rejected
  await assertFails(
    hostDb.collection("boothRooms").doc("AB23CD").set({
      ...validRoomPayload(HOST_UID, "AB23CD"),
      id: "AB23CD",
    })
  );
  // Future timestamp rejected
  await assertFails(
    hostDb.collection("boothRooms").doc("AB23CD").set(
      validRoomPayload(HOST_UID, "AB23CD", { createdAt: futureTs(), updatedAt: futureTs() })
    )
  );
});

test("Client joins WAITING room via exact code and batch write, cannot join as HOST", async () => {
  await seedRoomWithHost();
  const bobDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const roomRef = bobDb.collection("boothRooms").doc(ROOM_CODE);

  // Lookup by exact code succeeds
  await assertSucceeds(roomRef.get());

  // Cannot impersonate HOST role during join
  const badBatch = bobDb.batch();
  badBatch.update(roomRef, {
    memberUids: [HOST_UID, CLIENT_UID],
    updatedAt: nowPast(),
  });
  badBatch.set(
    roomRef.collection("participants").doc(CLIENT_UID),
    validParticipantPayload(CLIENT_UID, "HOST", "Bob")
  );
  await assertFails(badBatch.commit());

  // Valid CLIENT join batch succeeds
  const okBatch = bobDb.batch();
  okBatch.update(roomRef, {
    memberUids: [HOST_UID, CLIENT_UID],
    updatedAt: nowPast(),
  });
  okBatch.set(
    roomRef.collection("participants").doc(CLIENT_UID),
    validParticipantPayload(CLIENT_UID, "CLIENT", "Bob")
  );
  await assertSucceeds(okBatch.commit());

  // Client can read participant roster once inside memberUids
  await assertSucceeds(roomRef.collection("participants").get());

  // Outsider cannot read participant roster
  const charlieDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(
    charlieDb.collection("boothRooms").doc(ROOM_CODE).collection("participants").get()
  );
});

test("Only Host can start countdown together or change layout; Client can only toggle self", async () => {
  await seedRoomWithHost(ROOM_CODE, "WAITING", [HOST_UID, CLIENT_UID]);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("boothRooms")
      .doc(ROOM_CODE)
      .collection("participants")
      .doc(CLIENT_UID)
      .set(validParticipantPayload(CLIENT_UID, "CLIENT", "Bob"));
  });

  const bobDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const roomRef = bobDb.collection("boothRooms").doc(ROOM_CODE);

  // Client cannot trigger COUNTDOWN
  await assertFails(
    roomRef.update({
      status: "COUNTDOWN",
      roundNumber: 1,
      startTriggerAt: nowPast(),
      updatedAt: nowPast(),
    })
  );

  // Client updates own ready + shotsCompleted
  await assertSucceeds(
    roomRef.collection("participants").doc(CLIENT_UID).update({
      ready: true,
      shotsCompleted: 2,
      updatedAt: nowPast(),
    })
  );

  // Client cannot modify Host's participant entry
  await assertFails(
    roomRef.collection("participants").doc(HOST_UID).update({
      ready: false,
      updatedAt: nowPast(),
    })
  );

  // Client cannot promote self to HOST
  await assertFails(
    roomRef.collection("participants").doc(CLIENT_UID).update({
      role: "HOST",
      updatedAt: nowPast(),
    })
  );

  // Host triggers synchronized countdown start
  await assertSucceeds(
    hostDb.collection("boothRooms").doc(ROOM_CODE).update({
      status: "COUNTDOWN",
      roundNumber: 1,
      startTriggerAt: nowPast(),
      updatedAt: nowPast(),
    })
  );

  // Host cannot mutate immutable hostUid or createdAt
  await assertFails(
    hostDb.collection("boothRooms").doc(ROOM_CODE).update({
      hostUid: CLIENT_UID,
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    hostDb.collection("boothRooms").doc(ROOM_CODE).update({
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Client can leave room cleanly and cannot join a non-WAITING room", async () => {
  await seedRoomWithHost(ROOM_CODE, "WAITING", [HOST_UID, CLIENT_UID]);
  const bobDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  await assertSucceeds(
    bobDb.collection("boothRooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID],
      updatedAt: nowPast(),
    })
  );

  await seedRoomWithHost("CD45EF", "CAPTURING", [HOST_UID]);
  const charlieDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(
    charlieDb.collection("boothRooms").doc("CD45EF").update({
      memberUids: [HOST_UID, OUTSIDER_UID],
      updatedAt: nowPast(),
    })
  );
});

test("Terminal FINISHED state locks further updates", async () => {
  await seedRoomWithHost(ROOM_CODE, "FINISHED", [HOST_UID]);
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  await assertFails(
    hostDb.collection("boothRooms").doc(ROOM_CODE).update({
      status: "WAITING",
      updatedAt: nowPast(),
    })
  );
});

test("List query requires memberUids filter", async () => {
  await seedRoomWithHost(ROOM_CODE, "WAITING", [HOST_UID]);
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  await assertSucceeds(
    hostDb.collection("boothRooms").where("memberUids", "array-contains", HOST_UID).get()
  );
  await assertFails(hostDb.collection("boothRooms").get());
});
