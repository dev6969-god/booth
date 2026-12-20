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

function buildArtistPayload(uid, username = "luna_synth") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username,
    artistName: "Luna Synth",
    bio: "Analog synth & late night vocals.",
    city: "Los Angeles",
    category: "Producer",
    preferredGenres: ["Electronic", "Indie"],
    approximateLat: 34.05,
    approximateLng: -118.24,
    mapVisible: true,
    discoverable: true,
    uploadsCount: 0,
    totalLikesReceived: 0,
    followersCount: 0,
    followingCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function buildPostPayload(authorId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId,
    authorUsername: "luna_synth",
    authorName: "Luna Synth",
    authorCity: "Los Angeles",
    title: "Midnight Tape 04",
    description: "Recorded on a 4-track in Echo Park.",
    mediaType: "AUDIO",
    mimeType: "audio/mpeg",
    mediaUrl: "file:///data/user/0/com.aistudio.booth.kvnxrm/files/booth_media/post_1.mp3",
    fileName: "midnight_tape.mp3",
    fileSizeBytes: 2048000,
    durationMs: 142000,
    genre: "Electronic",
    hashtags: ["synth", "indie"],
    taggedArtists: ["@kai_beats"],
    visibility: "PUBLIC",
    likesCount: 0,
    commentsCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write users, artists, or posts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("artists").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("artists").doc(ALICE_UID).set(buildArtistPayload(ALICE_UID)));
});

test("Private user account PII is strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ email: "hijack@example.com" })
  );
});

test("Artist profile create, partial update, map opt-out, and cross-user protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("artists").doc(ALICE_UID).set(buildArtistPayload(ALICE_UID)));

  // Reject ghost fields and @DocumentId `id` injection
  await assertFails(
    bobDb.collection("artists").doc(BOB_UID).set({
      ...buildArtistPayload(BOB_UID, "bob_bass"),
      id: BOB_UID,
    })
  );

  // Alice can opt out of map visibility via partial update
  await assertSucceeds(
    aliceDb.collection("artists").doc(ALICE_UID).update({
      mapVisible: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot edit Alice's bio
  await assertFails(
    bobDb.collection("artists").doc(ALICE_UID).update({
      bio: "Hacked bio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Aligned queries succeed; unfiltered list query fails
  await assertSucceeds(aliceDb.collection("artists").where("discoverable", "==", true).get());
  await assertSucceeds(aliceDb.collection("artists").where("mapVisible", "==", true).get());
  await assertFails(bobDb.collection("artists").get());
});

test("Post creation enforces 3-minute max duration, valid mimeType, videoAspectRatio, and owner-only deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Over 3 minutes (180001 ms) must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_too_long").set(
      buildPostPayload(ALICE_UID, { durationMs: 180001 })
    )
  );

  // Unsupported MIME type must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_mime").set(
      buildPostPayload(ALICE_UID, { mimeType: "application/octet-stream" })
    )
  );

  // Out-of-bounds aspect ratio must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_ratio").set(
      buildPostPayload(ALICE_UID, {
        mediaType: "VIDEO",
        mimeType: "video/mp4",
        videoAspectRatio: 10.0,
      })
    )
  );

  // Valid video upload with 9:16 aspect ratio succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set(
      buildPostPayload(ALICE_UID, {
        mediaType: "VIDEO",
        mimeType: "video/mp4",
        videoAspectRatio: 0.5625,
      })
    )
  );

  // Public feed query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot delete Alice's post; Alice can
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});

test("Likes and comments enforce strict atomic delta, comment deletion decrement, and author identity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("artists").doc(ALICE_UID).set(buildArtistPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(buildPostPayload(ALICE_UID)));

  // Bob likes Alice's post and increments totalLikesReceived
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("likedPosts").doc("post_1").set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(ALICE_UID).update({
      totalLikesReceived: 1,
      updatedAt: now,
    })
  );

  // Bob cannot inflate likesCount by +10
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob adds a comment and increments commentsCount by +1, then deletes and decrements by -1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorUsername: "bob_bass",
      authorName: "Bob Bass",
      text: "Clean mix on the low end!",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").delete()
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Comment query aligned with visibility == PUBLIC succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("visibility", "==", "PUBLIC").get()
  );
});

test("Multi-user follow records enforce identity, prevent self-follow, and enforce atomic follower deltas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("artists").doc(ALICE_UID).set(buildArtistPayload(ALICE_UID, "luna_synth")));
  await assertSucceeds(bobDb.collection("artists").doc(BOB_UID).set(buildArtistPayload(BOB_UID, "bob_bass")));

  // Self-follow must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(ALICE_UID).set({
      followerId: ALICE_UID,
      targetArtistId: ALICE_UID,
      createdAt: now,
    })
  );

  // Bob follows Alice
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      followerId: BOB_UID,
      targetArtistId: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      followerId: BOB_UID,
      targetArtistId: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(BOB_UID).update({
      followingCount: 1,
      updatedAt: now,
    })
  );

  // Bob cannot inflate Alice's followersCount by +5
  await assertFails(
    bobDb.collection("artists").doc(ALICE_UID).update({
      followersCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot impersonate Bob in following list
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).get()
  );

  // Bob unfollows Alice
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(ALICE_UID).collection("followers").doc(BOB_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("artists").doc(ALICE_UID).update({
      followersCount: 0,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Visibility levels protect PRIVATE tracks while allowing PUBLIC and COMMUNITY discovery", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("private_demo").set(
      buildPostPayload(ALICE_UID, {
        visibility: "PRIVATE",
        trackType: "UNRELEASED",
        rightsConfirmed: true,
        feedbackPreferences: ["Hook", "Mix"],
      })
    )
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("community_demo").set(
      buildPostPayload(ALICE_UID, {
        visibility: "COMMUNITY",
        trackType: "DEMO",
        editionId: "vol_001",
      })
    )
  );

  // Alice sees her private demo; Bob cannot read it
  await assertSucceeds(aliceDb.collection("posts").doc("private_demo").get());
  await assertFails(bobDb.collection("posts").doc("private_demo").get());

  // Bob CAN read COMMUNITY track
  await assertSucceeds(bobDb.collection("posts").doc("community_demo").get());
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "COMMUNITY").get());
});

test("Saved posts and playlists are strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").set({
      userId: ALICE_UID,
      postId: "post_1",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      ownerId: ALICE_UID,
      name: "Late Night Desi Drill",
      description: "Underground gems on repeat",
      postIds: ["post_1"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").get()
  );
});

test("Structured feedback validates 1..5 ratings and Drop votes enforce voter identity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(buildPostPayload(ALICE_UID)));

  // Invalid rating (6) must fail
  await assertFails(
    bobDb.collection("posts").doc("post_1").collection("feedback").doc(BOB_UID).set({
      postId: "post_1",
      reviewerId: BOB_UID,
      reviewerUsername: "bob_bass",
      reviewerName: "Bob Bass",
      overallAppeal: 6,
      hookQuality: 4,
      production: 5,
      lyrics: 4,
      replayInterest: 5,
      listeningPreference: "Save to Playlist",
      comment: "Hard hook!",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid structured feedback succeeds
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("feedback").doc(BOB_UID).set({
      postId: "post_1",
      reviewerId: BOB_UID,
      reviewerUsername: "bob_bass",
      reviewerName: "Bob Bass",
      overallAppeal: 5,
      hookQuality: 4,
      production: 5,
      lyrics: 4,
      replayInterest: 5,
      listeningPreference: "Save to Playlist",
      comment: "808s knock nicely.",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob votes in The Drop; Alice cannot spoof Bob's vote doc
  await assertFails(
    aliceDb.collection("posts").doc("post_1").collection("dropVotes").doc(BOB_UID).set({
      postId: "post_1",
      voterId: BOB_UID,
      editionId: "vol_001",
      category: "Best Production",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("dropVotes").doc(BOB_UID).set({
      postId: "post_1",
      voterId: BOB_UID,
      editionId: "vol_001",
      category: "Best Production",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );
});

test("Community posts, replies, and reports enforce isolation and atomic counts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("cp_1").set({
      authorId: ALICE_UID,
      authorUsername: "luna_synth",
      authorName: "Luna Synth",
      room: "Indian Hip-Hop",
      text: "Who is dropping raw boom bap demos this week?",
      visibility: "PUBLIC",
      likesCount: 0,
      repliesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("cp_1").collection("replies").doc("r_1").set({
      communityPostId: "cp_1",
      authorId: BOB_UID,
      authorUsername: "bob_bass",
      authorName: "Bob Bass",
      text: "Just uploaded a tape flip!",
      visibility: "PUBLIC",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("cp_1").update({
      repliesCount: 1,
      updatedAt: now,
    })
  );

  // Reports are create-only and strictly isolated to reporter
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "POST",
      targetId: "post_1",
      reason: "COPYRIGHT",
      details: "Sample clearance concern",
      status: "SUBMITTED",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").doc("rep_1").delete());
});

