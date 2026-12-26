const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hridoy_123";
const BOB_UID = "bob_other_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("settings").doc("assistant").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("memories").doc("m1").set({
      userId: ALICE_UID,
      content: "Unauthorized",
      category: "OTHER",
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation blocks Bob from accessing Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("settings").doc("assistant").set({
      userId: ALICE_UID,
      assistantName: "HRIDOY AI",
      userName: "Hridoy",
      personalityMode: "JARVIS",
      customInstructions: "",
      responseLanguage: "BN",
      voiceGender: "FEMALE",
      speechRate: 1.0,
      speechPitch: 1.0,
      autoSpeak: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(ALICE_UID).collection("memories").doc("mem1").set({
      userId: ALICE_UID,
      content: "আমার প্রিয় রং সবুজ",
      category: "PREFERENCE",
      pinned: true,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(ALICE_UID).collection("conversations").doc("conv1").set({
      userId: ALICE_UID,
      title: "নতুন আলাপ",
      preview: "হ্যালো",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("assistant").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem1").delete()
  );
});

test("Owner can create, update, and reject ghost/invalid fields in settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const settingsRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("assistant");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      assistantName: "HRIDOY AI",
      userName: "হৃদয়",
      personalityMode: "JARVIS",
      customInstructions: "সংক্ষিপ্ত ও স্মার্ট উত্তর দাও",
      responseLanguage: "BN",
      voiceGender: "MALE",
      speechRate: 1.05,
      speechPitch: 0.95,
      autoSpeak: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    settingsRef.update({
      voiceGender: "FEMALE",
      speechPitch: 1.1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    settingsRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    settingsRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range speechRate
  await assertFails(
    settingsRef.update({
      speechRate: 5.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    settingsRef.update({
      speechRate: 1.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage conversations and immutable messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "হ্যালো হৃদয়",
      preview: "আজকে আবহাওয়া কেমন?",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Empty subcollection list works safely without existing().userId
  await assertSucceeds(convRef.collection("messages").get());

  // Valid message create (no id field)
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "USER",
      text: "আজকে আবহাওয়া কেমন?",
      hasImage: false,
      imageSummary: "",
      createdAt: past,
    })
  );

  // Messages cannot be updated (immutable)
  await assertFails(msgRef.update({ text: "tampered" }));

  // Reject @DocumentId `id` key in create payload
  await assertFails(
    convRef.collection("messages").doc("msg_2").set({
      id: "msg_2",
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "MODEL",
      text: "Extra id key",
      hasImage: false,
      imageSummary: "",
      createdAt: past,
    })
  );

  // Reject conversationId mismatch
  await assertFails(
    convRef.collection("messages").doc("msg_3").set({
      userId: ALICE_UID,
      conversationId: "other_conv",
      role: "USER",
      text: "Mismatch",
      hasImage: false,
      imageSummary: "",
      createdAt: past,
    })
  );

  // Conversation partial update works
  await assertSucceeds(
    convRef.update({
      preview: "আমি সাহায্য করতে পারি!",
      messageCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can delete message and conversation
  await assertSucceeds(msgRef.delete());
  await assertSucceeds(convRef.delete());
});

test("Owner can manage memories with validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      content: "আমি ঢাকায় থাকি",
      category: "PERSONAL",
      pinned: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  await assertSucceeds(
    memRef.update({
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      userId: ALICE_UID,
      content: "Bad category",
      category: "INVALID_CAT",
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject oversized content (>400 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_3").set({
      userId: ALICE_UID,
      content: "ক".repeat(401),
      category: "OTHER",
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});
