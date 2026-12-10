const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_drl_host_01";
const BOB_UID = "bob_intruder_02";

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

function buildValidHostPayload(uid, now) {
  return {
    ownerId: uid,
    deviceId: "drl_android_host_01",
    deviceModel: "Google Pixel 9 Pro (Android 16)",
    serverStatus: "ONLINE",
    directAccessLink: "http://192.168.1.50:8989/?device=drl_android_host_01",
    localLanUrl: "http://192.168.1.50:8989",
    batteryLevel: 88,
    batteryTempCelsius: 31.5,
    freeRamMb: 6144,
    totalRamMb: 12288,
    networkLatencyMs: 14,
    activeVirtualDisplays: 2,
    videoResolution: "1080p",
    targetFps: 60,
    bitrateMbps: 8,
    preferredCodec: "H.264 Hardware",
    remoteAudioEnabled: true,
    mutePhoneSpeaker: true,
    createdAt: now,
    updatedAt: now,
  };
}

function buildValidAppPayload(uid, now) {
  return {
    ownerId: uid,
    packageName: "com.whatsapp",
    appName: "WhatsApp Messenger",
    category: "Comunicação",
    allowedRemote: true,
    favorite: true,
    preferredOrientation: "PORTRAIT",
    accentColorHex: "#10B981",
    createdAt: now,
    updatedAt: now,
  };
}

function buildValidSessionPayload(uid, now) {
  return {
    ownerId: uid,
    packageName: "com.whatsapp",
    appName: "WhatsApp Messenger",
    virtualDisplayId: 102,
    resolution: "1080x1920",
    orientation: "PORTRAIT",
    currentFps: 60,
    estimatedRamMb: 340,
    bitrateKbps: 6500,
    sessionState: "STREAMING",
    webrtcOfferSdp: "v=0\r\no=- 4611731400430051336 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\n",
    webrtcAnswerSdp: "v=0\r\no=- 8911731400430051331 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\n",
    iceState: "CONNECTED",
    lastInputAction: "TAP(540,960)@Display#102",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied read and write across all DRL collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("hosts").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hosts")
      .doc("drl_android_host_01")
      .set(buildValidHostPayload(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("apps").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
});

test("Authenticated owner: DrlHostNode create, partial update, list, and shadow update rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const hostRef = aliceDb.collection("users").doc(ALICE_UID).collection("hosts").doc("drl_android_host_01");

  await assertSucceeds(hostRef.set(buildValidHostPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("hosts").get());

  // Valid partial update matching Kotlin repository updateHostTelemetry
  await assertSucceeds(
    hostRef.update({
      serverStatus: "STANDBY",
      batteryLevel: 84,
      activeVirtualDisplays: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable createdAt or deviceId
  await assertFails(
    hostRef.update({
      deviceId: "tampered_device_id",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hosts")
      .doc("drl_android_host_02")
      .set({
        id: "drl_android_host_02",
        ...buildValidHostPayload(ALICE_UID, created),
      })
  );
});

test("Authenticated owner: DrlWhitelistedApp create, partial toggle update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const appRef = aliceDb.collection("users").doc(ALICE_UID).collection("apps").doc("com.whatsapp");

  await assertSucceeds(appRef.set(buildValidAppPayload(ALICE_UID, created)));
  await assertSucceeds(
    appRef.update({
      allowedRemote: false,
      preferredOrientation: "LANDSCAPE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user Bob cannot read, list, or modify Alice's whitelisted apps
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("apps").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("apps").doc("com.whatsapp").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("apps").doc("com.whatsapp").update({
      allowedRemote: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: DrlVirtualSession create, WebRTC signaling update, and invalid displayId rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("session_102");

  await assertSucceeds(sessionRef.set(buildValidSessionPayload(ALICE_UID, created)));

  // Valid partial update for gesture injection / WebRTC signaling
  await assertSucceeds(
    sessionRef.update({
      orientation: "LANDSCAPE",
      resolution: "1920x1080",
      lastInputAction: "GLOBAL_ACTION_HOME@Display#102",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject DEFAULT_DISPLAY (virtualDisplayId == 0) to guarantee physical display isolation!
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("session_invalid_0")
      .set({
        ...buildValidSessionPayload(ALICE_UID, created),
        virtualDisplayId: 0,
      })
  );
});
