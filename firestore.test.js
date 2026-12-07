const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_noor_111";
const BOB_UID = "bob_trader_222";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validUserProfile(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    email: "noor@example.com",
    displayName: "Noor Alam",
    instagramHandle: "@tradewithnoor111",
    niche: "Trading & Financial Markets",
    dailyPostTarget: 2,
    automationPaused: false,
    preferredLanguage: "ROMAN_HINDI",
    preferredVoiceGender: "MALE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validContentItem(uid, status = "DRAFT") {
  const ts = pastDate();
  return {
    userId: uid,
    contentType: "REEL",
    category: "Trading Psychology Reels",
    title: "Why Patience Beats Overtrading",
    hook: "90% traders lose money in the first 30 minutes of market open.",
    scriptOrBody: "Wait for liquidity sweep before entering your setup.",
    visualDirection: "Dark violet studio desk with candlestick overlay.",
    slides: ["Hook: Stop forcing setups", "Wait for structure", "Follow @tradewithnoor111"],
    caption: "Discipline is the real edge in trading. Educational only.",
    hashtags: ["#tradingpsychology", "#smc", "#tradewithnoor111"],
    language: "ROMAN_HINDI",
    voiceGender: "MALE",
    musicSuggestion: "Deep ambient cinematic synth",
    transitionStyle: "Smooth zoom whip",
    coverTitle: "STOP OVERTRADING",
    ctaText: "Save this reminder & follow @tradewithnoor111",
    riskDisclaimer: "Educational content only. Not financial advice.",
    status,
    scheduledEpochMs: Date.now() + 3600000,
    bestTimeLabel: "08:30 PM IST",
    retryCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("content_items").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("brand_kit").doc("default").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("trends").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("publish_logs").get()
  );
});

test("Owner can create and partially update UserProfile; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      automationPaused: true,
      dailyPostTarget: 3,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      automationPaused: false,
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      ...validUserProfile(BOB_UID),
      isAdmin: true,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("ContentItem lifecycle: create, edit, schedule, publish lock, and @DocumentId guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const itemsRef = aliceDb.collection("users").doc(ALICE_UID).collection("content_items");

  // Empty list query succeeds
  await assertSucceeds(itemsRef.get());

  // Create valid draft (no 'id' field)
  await assertSucceeds(itemsRef.doc("reel_01").set(validContentItem(ALICE_UID, "DRAFT")));

  // Reject extra 'id' field or invalid status
  await assertFails(
    itemsRef.doc("reel_02").set({ ...validContentItem(ALICE_UID), id: "reel_02" })
  );
  await assertFails(
    itemsRef.doc("reel_03").set(validContentItem(ALICE_UID, "VIRAL_GUARANTEE"))
  );

  // Partial creative edit succeeds
  await assertSucceeds(
    itemsRef.doc("reel_01").update({
      title: "Patience Is Your Real Edge",
      updatedAt: pastDate(1000),
    })
  );

  // Queue / publish state transition succeeds up to PUBLISHED
  await assertSucceeds(
    itemsRef.doc("reel_01").update({
      status: "PUBLISHED",
      igMediaId: "178900112233",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state locking: PUBLISHED item cannot be edited
  await assertFails(
    itemsRef.doc("reel_01").update({
      title: "Tampered After Publish",
      updatedAt: pastDate(100),
    })
  );

  // Bob cannot read or delete Alice's content
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("content_items").doc("reel_01").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("content_items").doc("reel_01").delete()
  );
});

test("BrandKit, TrendItem, and immutable PublishLog rules enforce ownership and schemas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // BrandKit
  const brandRef = aliceDb.collection("users").doc(ALICE_UID).collection("brand_kit").doc("default");
  await assertSucceeds(
    brandRef.set({
      userId: ALICE_UID,
      brandName: "Noor Social AI",
      username: "@tradewithnoor111",
      tagline: "Discipline. Structure. Patience.",
      primaryColorHex: "#7C3AED",
      accentColorHex: "#C084FC",
      backgroundColorHex: "#0D061A",
      watermarkPosition: "BOTTOM_RIGHT",
      watermarkOpacity: 0.85,
      defaultDisclaimer: "Educational content only. Not financial advice.",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    brandRef.update({
      watermarkOpacity: 0.9,
      updatedAt: pastDate(1000),
    })
  );

  // TrendItem
  const trendRef = aliceDb.collection("users").doc(ALICE_UID).collection("trends").doc("trend_1");
  await assertSucceeds(
    trendRef.set({
      userId: ALICE_UID,
      topic: "London Session Liquidity Sweep Breakdown",
      formatType: "REEL",
      hookIdea: "Watch what happens right before the real move starts.",
      angleDescription: "Compare retail breakout traps vs institutional liquidity grabs.",
      retentionScore: 88,
      savePotential: "HIGH",
      duplicateWarning: false,
      sourceNote: "Inspired by trading psychology engagement patterns.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // PublishLog (create allowed, update strictly denied)
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("publish_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      contentItemId: "reel_01",
      contentTitle: "Why Patience Beats Overtrading",
      contentType: "REEL",
      action: "ENQUEUED",
      status: "INFO",
      message: "Added to @tradewithnoor111 auto-publish queue.",
      httpCode: 200,
      createdAt: ts,
    })
  );
  await assertFails(logRef.update({ message: "Tampered log" }));
  await assertSucceeds(logRef.delete());
});
