const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";
const ADMIN = "admin_nugia_uid";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const pastTs = () => new Date(Date.now() - 2000);

test("Unauthenticated users are denied access to all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("public_profiles").get());
  await assertFails(unauth.collection("live_streams").get());
});

test("User onboarding: owner can create profile, cross-user read denied, self-admin denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB, { email: "bob@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set({
    userId: ALICE,
    email: "alice@gmail.com",
    username: "alice_chat",
    displayName: "Alice",
    bio: "Hello",
    avatarData: "",
    deviceId: "dev_abc123456789",
    status: "ACTIVE",
    blockReason: "",
    violationInfo: "",
    caseId: "",
    premiumTier: "NONE",
    premiumExpiresAtMillis: 0,
    acceptedLiveTerms: false,
    privacyLastSeen: "EVERYONE",
    privacyOnline: "EVERYONE",
    privacyMessages: "EVERYONE",
    blockedUids: [],
    online: true,
    lastSeenAt: pastTs(),
    createdAt: pastTs(),
    updatedAt: pastTs(),
  }));

  // Bob cannot read Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE).get());

  // Alice cannot self-promote to Admin or Premium
  await assertFails(aliceDb.collection("admins").doc(ALICE).set({
    email: "alice@gmail.com",
    createdAt: pastTs(),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE).update({
    premiumTier: "ONE_MONTH",
    premiumExpiresAtMillis: Date.now() + 86400000,
    updatedAt: pastTs(),
  }));
});

test("Multi-account device limit: max 5 accounts enforced by rules", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("devices").doc("dev_limit_test").set({
      deviceId: "dev_limit_test",
      accountUids: ["u1", "u2", "u3", "u4", "u5"],
      accountCount: 5,
      blocked: false,
      blockReason: "",
      caseId: "",
      suspiciousAttempts: 0,
      lastModel: "Pixel",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const u6Db = testEnv.authenticatedContext("u6", { email: "u6@gmail.com", email_verified: true }).firestore();
  await assertFails(u6Db.collection("devices").doc("dev_limit_test").update({
    accountUids: ["u1", "u2", "u3", "u4", "u5", "u6"],
    accountCount: 6,
    updatedAt: pastTs(),
  }));
});

test("Host QRIS: strictly owner-only write; LIVE LOCK access cannot be self-approved by viewer", async () => {
  const hostDb = testEnv.authenticatedContext(ALICE, { email: "alice@gmail.com", email_verified: true }).firestore();
  const viewerDb = testEnv.authenticatedContext(BOB, { email: "bob@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(hostDb.collection("qris_configs").doc(ALICE).set({
    ownerUid: ALICE,
    imageData: "data:image/jpeg;base64,abc",
    merchantName: "Alice Store",
    instructions: "Pay via QRIS",
    updatedAt: pastTs(),
  }));

  // Bob cannot overwrite Alice's QRIS
  await assertFails(viewerDb.collection("qris_configs").doc(ALICE).set({
    ownerUid: ALICE,
    imageData: "data:image/jpeg;base64,hacked",
    merchantName: "Evil",
    instructions: "Send to me",
    updatedAt: pastTs(),
  }));

  // Bob submits pending payment proof
  await assertSucceeds(viewerDb.collection("live_payments").doc("pay_1").set({
    streamId: "stream_1",
    streamTitle: "VIP Show",
    hostUid: ALICE,
    payerUid: BOB,
    payerName: "Bob",
    amountIdr: 15000,
    durationMinutes: 60,
    proofData: "data:image/jpeg;base64,proof",
    referenceNote: "Ref 123",
    status: "PENDING",
    hostNote: "",
    createdAt: pastTs(),
    updatedAt: pastTs(),
  }));

  // Bob CANNOT self-approve or grant himself access
  await assertFails(viewerDb.collection("live_payments").doc("pay_1").update({
    status: "APPROVED",
    updatedAt: pastTs(),
  }));
  await assertFails(viewerDb.collection("live_access").doc("stream_1_bob_uid_2").set({
    streamId: "stream_1",
    hostUid: ALICE,
    viewerUid: BOB,
    paymentId: "pay_1",
    expiresAtMillis: Date.now() + 3600000,
    grantedAt: pastTs(),
  }));

  // Host CAN approve and grant access
  await assertSucceeds(hostDb.collection("live_payments").doc("pay_1").update({
    status: "APPROVED",
    hostNote: "Valid",
    updatedAt: pastTs(),
  }));
  await assertSucceeds(hostDb.collection("live_access").doc("stream_1_bob_uid_2").set({
    streamId: "stream_1",
    hostUid: ALICE,
    viewerUid: BOB,
    paymentId: "pay_1",
    expiresAtMillis: Date.now() + 3600000,
    grantedAt: pastTs(),
  }));
});

test("Verified primary admin nugiaxantika@gmail.com can manage global config; spoofed unverified email denied", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof", { email: "nugiaxantika@gmail.com", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN, { email: "nugiaxantika@gmail.com", email_verified: true }).firestore();

  await assertFails(spoofDb.collection("app_config").doc("global").set({
    maintenanceMode: true,
    updatedAt: pastTs(),
  }));

  await assertSucceeds(adminDb.collection("app_config").doc("global").set({
    maintenanceMode: false,
    allowNewRegistrations: true,
    maxAccountsPerDevice: 5,
    liveEnabled: true,
    premiumEnabled: true,
    premiumQrisData: "data:image/jpeg;base64,qris",
    premiumQrisMerchant: "LASAK CHAT Official",
    premiumQrisInstructions: "Bayar sesuai nominal",
    announcement: "Selamat datang!",
    updatedAt: pastTs(),
  }));
});
