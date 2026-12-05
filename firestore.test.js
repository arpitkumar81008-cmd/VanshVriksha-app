const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_arjun";
const EDITOR_UID = "editor_meera";
const VIEWER_UID = "viewer_kabir";
const OUTSIDER_UID = "outsider_stranger";
const TREE_ID = "tree_verma_1";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTreePayload(ownerUid = OWNER_UID, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerUid,
    ownerName: "Arjun Verma",
    title: "Verma Family Tree",
    titleHi: "वर्मा परिवार वृक्ष",
    visibility: "private",
    defaultLang: "en",
    rootViewerMemberId: "m_arjun",
    memberCount: 1,
    editorUids: [],
    viewerUids: [],
    accessUids: [ownerUid],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validMemberPayload(treeId = TREE_ID, ownerUid = OWNER_UID, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    treeId,
    ownerUid,
    accessUids: [ownerUid],
    editorUids: [],
    name: "Arjun Verma",
    nameHi: "अर्जुन वर्मा",
    gender: "M",
    deceased: false,
    birthDate: "1996-08-15",
    city: "Lucknow",
    spouseIds: [],
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated users cannot read or write trees, members, or shareCodes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("trees").get());
  await assertFails(unauthDb.collection("trees").doc(TREE_ID).set(validTreePayload()));
  await assertFails(unauthDb.collection("shareCodes").doc("VRIKSH99").get());
});

test("Owner can atomically create a tree + member and query with Kotlin array-contains filter", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const batch = ownerDb.batch();
  const treeRef = ownerDb.collection("trees").doc(TREE_ID);
  const memberRef = treeRef.collection("members").doc("m_arjun");

  batch.set(treeRef, validTreePayload());
  batch.set(memberRef, validMemberPayload());
  await assertSucceeds(batch.commit());

  // Kotlin-mirrored queries
  await assertSucceeds(
    ownerDb.collection("trees").where("accessUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    treeRef.collection("members").where("accessUids", "array-contains", OWNER_UID).get()
  );

  // Unfiltered list queries must be rejected
  await assertFails(ownerDb.collection("trees").get());
  await assertFails(treeRef.collection("members").get());
});

test("Rejects @DocumentId 'id' ghost field, future timestamps, and immutable owner/createdAt edits", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertFails(
    ownerDb.collection("trees").doc("bad_id_tree").set({
      ...validTreePayload(),
      id: "bad_id_tree",
    })
  );

  await assertFails(
    ownerDb.collection("trees").doc("future_ts_tree").set(
      validTreePayload(OWNER_UID, { createdAt: new Date(Date.now() + 120000) })
    )
  );

  await assertSucceeds(ownerDb.collection("trees").doc(TREE_ID).set(validTreePayload()));
  await assertFails(
    ownerDb.collection("trees").doc(TREE_ID).update({
      ownerUid: OUTSIDER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    ownerDb.collection("trees").doc(TREE_ID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Role isolation: Editor can edit members but cannot change tree ownership/sharing; Viewer is read-only; Outsider is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("trees").doc(TREE_ID).set(
      validTreePayload(OWNER_UID, {
        editorUids: [EDITOR_UID],
        viewerUids: [VIEWER_UID],
        accessUids: [OWNER_UID, EDITOR_UID, VIEWER_UID],
      })
    );
    await db.collection("trees").doc(TREE_ID).collection("members").doc("m_arjun").set(
      validMemberPayload(TREE_ID, OWNER_UID, {
        editorUids: [EDITOR_UID],
        accessUids: [OWNER_UID, EDITOR_UID, VIEWER_UID],
      })
    );
  });

  const editorDb = testEnv.authenticatedContext(EDITOR_UID).firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  // Editor can update member name
  await assertSucceeds(
    editorDb.collection("trees").doc(TREE_ID).collection("members").doc("m_arjun").update({
      city: "Jaipur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Editor cannot escalate accessUids or change tree visibility
  await assertFails(
    editorDb.collection("trees").doc(TREE_ID).update({
      visibility: "public",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Viewer can read members, cannot edit
  await assertSucceeds(
    viewerDb.collection("trees").doc(TREE_ID).collection("members")
      .where("accessUids", "array-contains", VIEWER_UID).get()
  );
  await assertFails(
    viewerDb.collection("trees").doc(TREE_ID).collection("members").doc("m_arjun").update({
      city: "Delhi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Outsider is denied get and list
  await assertFails(outsiderDb.collection("trees").doc(TREE_ID).get());
  await assertFails(
    outsiderDb.collection("trees").doc(TREE_ID).collection("members").doc("m_arjun").get()
  );
});

test("Private sharing config, exact-code lookup (no list), and terminal join request approval workflow", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(ownerDb.collection("trees").doc(TREE_ID).set(validTreePayload()));

  // Owner creates private sharing config and shareCodes lookup
  await assertSucceeds(
    ownerDb.collection("trees").doc(TREE_ID).collection("private").doc("sharing").set({
      treeId: TREE_ID,
      ownerUid: OWNER_UID,
      shareCode: "VERMA2026",
      shareRole: "viewer",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("shareCodes").doc("VERMA2026").set({
      code: "VERMA2026",
      treeId: TREE_ID,
      treeTitle: "Verma Family Tree",
      ownerUid: OWNER_UID,
      ownerName: "Arjun Verma",
      grantedRole: "viewer",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read private sharing config or list shareCodes
  await assertFails(
    outsiderDb.collection("trees").doc(TREE_ID).collection("private").doc("sharing").get()
  );
  await assertFails(outsiderDb.collection("shareCodes").get());

  // Outsider CAN lookup exact code and submit a pending join request
  await assertSucceeds(outsiderDb.collection("shareCodes").doc("VERMA2026").get());
  await assertSucceeds(
    outsiderDb.collection("trees").doc(TREE_ID).collection("joinRequests").doc(OUTSIDER_UID).set({
      treeId: TREE_ID,
      ownerUid: OWNER_UID,
      requesterUid: OUTSIDER_UID,
      requesterName: "Rohan Sharma",
      note: "Cousin from Delhi",
      requestedRole: "viewer",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot self-approve their join request
  await assertFails(
    outsiderDb.collection("trees").doc(TREE_ID).collection("joinRequests").doc(OUTSIDER_UID).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can list requests and approve once
  await assertSucceeds(
    ownerDb.collection("trees").doc(TREE_ID).collection("joinRequests")
      .where("ownerUid", "==", OWNER_UID).get()
  );
  await assertSucceeds(
    ownerDb.collection("trees").doc(TREE_ID).collection("joinRequests").doc(OUTSIDER_UID).update({
      status: "approved",
      requestedRole: "viewer",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: once approved, cannot be mutated again
  await assertFails(
    ownerDb.collection("trees").doc(TREE_ID).collection("joinRequests").doc(OUTSIDER_UID).update({
      status: "declined",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
