const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_raxxon_01";
const DELEGATED_ADMIN_UID = "admin_sekretaris_02";
const JEMAAT_ALICE = "jemaat_alice_01";
const JEMAAT_BOB = "jemaat_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "Raxxon47@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: "Raxxon47@gmail.com",
    email_verified: false,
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

// 1. Guest (unauthenticated) read-only access to published bulletin items; drafts, private collections, unfiltered queries & all writes denied
test("Guest users can read published bulletin items only; drafts, private data, unfiltered queries, and all writes are denied", async () => {
  const adminDb = adminContext().firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(10000);

  // Seed one published news, one draft news, one published schedule, one published photo
  await assertSucceeds(
    adminDb.collection("news").doc("pub_news").set({
      title: "Warta Minggu Terbuka",
      summary: "Ringkasan ibadah minggu untuk tamu & jemaat.",
      content: "Isi lengkap warta jemaat SIB Toburon yang dipublikasikan.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "SANCTUARY",
      pinned: true,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("news").doc("draft_news").set({
      title: "Draf Internal",
      summary: "Draf belum dipublikasikan.",
      content: "Tamu tidak boleh dapat membaca draf internal gereja.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("schedules").doc("pub_sched").set({
      title: "Ibadah Raya Minggu",
      description: "Ibadah umum SIB Toburon.",
      category: "IBADAH",
      dateLabel: "Setiap Minggu",
      timeLabel: "08:00 - 10:00 WITA",
      location: "Gedung Utama SIB Toburon",
      speaker: "Pdt. Markus",
      sortOrder: 100,
      recurring: true,
      published: true,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("pub_photo").set({
      title: "Foto Ibadah",
      caption: "Dokumentasi ibadah minggu.",
      category: "IBADAH",
      eventDate: "Nov 2026",
      coverPreset: "WORSHIP",
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest CAN read published items via filtered queries & direct get
  await assertSucceeds(unauthDb.collection("news").where("published", "==", true).get());
  await assertSucceeds(unauthDb.collection("news").doc("pub_news").get());
  await assertSucceeds(unauthDb.collection("schedules").where("published", "==", true).get());
  await assertSucceeds(unauthDb.collection("gallery_photos").where("published", "==", true).get());

  // Guest CANNOT run unfiltered queries or read drafts or private user/admin collections
  await assertFails(unauthDb.collection("news").get());
  await assertFails(unauthDb.collection("schedules").get());
  await assertFails(unauthDb.collection("gallery_photos").get());
  await assertFails(unauthDb.collection("news").doc("draft_news").get());
  await assertFails(unauthDb.collection("users").doc(JEMAAT_ALICE).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());

  // Guest CANNOT create, update, or delete any document
  await assertFails(
    unauthDb.collection("news").doc("guest_write").set({
      title: "Warta Tamu",
      summary: "Percobaan tulis tamu.",
      content: "Tamu tidak diizinkan menulis ke Firestore.",
      category: "WARTA",
      authorId: "guest",
      authorName: "Tamu",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("gallery_photos").doc("pub_photo").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
});

// 2. Email Spoofing Attack (email matches admin, email_verified == false)
test("Spoofed admin with unverified email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const ts = pastDate();

  await assertFails(
    spoofDb.collection("news").doc("spoof_news").set({
      title: "Warta Palsu",
      summary: "Ringkasan percobaan spoof",
      content: "Ini adalah percobaan spoofing email tanpa verifikasi.",
      category: "WARTA",
      authorId: "spoof_uid",
      authorName: "Spoof",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 3. News CRUD, query alignment, shadow field rejection & future timestamp rejection
test("Admin can create/update/delete news; jemaat can only read published news via filtered query", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const created = pastDate(10000);

  // Admin creates published news (mirrors Kotlin NewsRepository.createNews map - no "id" key)
  await assertSucceeds(
    adminDb.collection("news").doc("news_001").set({
      title: "Ibadah Syukur Hari Ulang Tahun SIB Toburon",
      summary: "Undangan bagi seluruh jemaat menghadiri ibadah syukur bersama.",
      content: "Shalom jemaat SIB Toburon, mari hadir bersama dalam ibadah syukur hari Minggu ini pukul 08:00 WITA.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Sekretariat SIB Toburon",
      coverPreset: "SANCTUARY",
      pinned: true,
      published: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin creates draft news
  await assertSucceeds(
    adminDb.collection("news").doc("news_draft").set({
      title: "Draf Pengumuman Natal",
      summary: "Draf jadwal persiapan panitia natal.",
      content: "Konten ini masih berupa draf dan belum dipublikasikan ke jemaat.",
      category: "PENGUMUMAN",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "WORSHIP",
      pinned: false,
      published: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject shadow field (`id` or `isVerified`)
  await assertFails(
    adminDb.collection("news").doc("news_bad").set({
      id: "news_bad",
      title: "Berita dengan ID",
      summary: "Ringkasan berita tidak sah.",
      content: "Tidak boleh menyertakan key id dalam payload dokumen.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    adminDb.collection("news").doc("news_future").set({
      title: "Berita Masa Depan",
      summary: "Ringkasan timestamp tidak sah.",
      content: "Timestamp tidak boleh melampaui request.time server.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Admin partial update preserves createdAt
  await assertSucceeds(
    adminDb.collection("news").doc("news_001").update({
      title: "Ibadah Syukur HUT SIB Toburon (Diperbarui)",
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    adminDb.collection("news").doc("news_001").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Jemaat filtered query succeeds (matches Kotlin observePublishedNews)
  await assertSucceeds(
    aliceDb.collection("news").where("published", "==", true).get()
  );

  // Jemaat unfiltered query fails (Query Trust Test)
  await assertFails(aliceDb.collection("news").get());

  // Jemaat cannot get unpublished draft
  await assertFails(aliceDb.collection("news").doc("news_draft").get());

  // Jemaat cannot create, update, or delete news
  await assertFails(
    aliceDb.collection("news").doc("news_001").update({
      title: "Dibajak Jemaat",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("news").doc("news_001").delete());

  // Admin can list all news and delete draft
  await assertSucceeds(adminDb.collection("news").get());
  await assertSucceeds(adminDb.collection("news").doc("news_draft").delete());
});

// 4. Schedules CRUD & Query alignment
test("Schedules enforce admin writes and published-only jemaat list queries", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    adminDb.collection("schedules").doc("sched_001").set({
      title: "Ibadah Raya Minggu",
      description: "Ibadah umum jemaat SIB Toburon disertai perjamuan kasih.",
      category: "IBADAH",
      dateLabel: "Minggu, 22 Nov 2026",
      timeLabel: "08:00 - 10:00 WITA",
      location: "Gedung Utama SIB Toburon",
      speaker: "Pdt. Markus L. T.",
      sortOrder: 202611220800,
      recurring: true,
      published: true,
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin CAN toggle pinned and featuredInNews on schedules
  await assertSucceeds(
    adminDb.collection("schedules").doc("sched_001").update({
      pinned: true,
      featuredInNews: true,
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    adminDb.collection("schedules").doc("sched_001").update({
      pinned: false,
      featuredInNews: false,
      updatedAt: pastDate(1200),
    })
  );

  // Jemaat filtered query succeeds
  await assertSucceeds(
    aliceDb.collection("schedules").where("published", "==", true).get()
  );
  // Jemaat unfiltered query fails
  await assertFails(aliceDb.collection("schedules").get());
  // Jemaat write fails (including trying to toggle pinned or featuredInNews)
  await assertFails(
    aliceDb.collection("schedules").doc("sched_001").update({
      pinned: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("schedules").doc("sched_001").update({
      featuredInNews: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("schedules").doc("sched_001").update({
      location: "Lokasi Palsu",
      updatedAt: pastDate(1000),
    })
  );

  // Admin CAN create detailed Ibadah Ahad SIBTT schedule (>1500 chars up to 4000 chars) and rejects >4000
  await assertSucceeds(
    adminDb.collection("schedules").doc("sched_ibadah_sibtt").set({
      title: "⛪ *IBADAH AHAD SIBTT* ⛪",
      description: "🎤 *MC*\nPn. Anna\n\n" + "a".repeat(2000),
      category: "IBADAH",
      dateLabel: "Ahad, 06 Dis 2026",
      timeLabel: "8:00 AM - 10:00 AM",
      location: "Bangunan Utama SIB Toburon",
      speaker: "Pdt. Markus",
      sortOrder: 202612060800,
      recurring: true,
      published: true,
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    adminDb.collection("schedules").doc("sched_too_long").set({
      title: "⛪ *IBADAH AHAD SIBTT* ⛪",
      description: "a".repeat(4001),
      category: "IBADAH",
      dateLabel: "Ahad, 06 Dis 2026",
      timeLabel: "8:00 AM",
      location: "Bangunan Utama SIB Toburon",
      speaker: "",
      sortOrder: 202612060800,
      recurring: false,
      published: true,
      authorId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
});

// 5. Gallery Photos & Atomic Like/Unlike via WriteBatch
test("Gallery photos enforce atomic likesCount updates paired with user liked_photos", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_001").set({
      title: "Persekutuan Padang Pemuda",
      caption: "Kebersamaan kaum muda SIB Toburon di bukit hijau.",
      category: "PEMUDA",
      eventDate: "15 Nov 2026",
      coverPreset: "FELLOWSHIP",
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Tim Multimedia",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Direct standalone likesCount increment without creating liked_photos fails (Atomicity Guarantee!)
  await assertFails(
    aliceDb.collection("gallery_photos").doc("photo_001").update({
      likesCount: 1,
      updatedAt: pastDate(2000),
    })
  );

  // Atomic batch: create /users/alice/liked_photos/photo_001 + increment likesCount succeeds!
  const likeBatch = aliceDb.batch();
  const likeTime = pastDate(2000);
  likeBatch.set(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_photos").doc("photo_001"),
    {
      photoId: "photo_001",
      createdAt: likeTime,
    }
  );
  likeBatch.update(aliceDb.collection("gallery_photos").doc("photo_001"), {
    likesCount: 1,
    updatedAt: likeTime,
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic unlike batch: delete liked_photos + decrement likesCount succeeds!
  const unlikeBatch = aliceDb.batch();
  unlikeBatch.delete(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_photos").doc("photo_001")
  );
  unlikeBatch.update(aliceDb.collection("gallery_photos").doc("photo_001"), {
    likesCount: 0,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Jemaat cannot edit photo title or jump likesCount by +5
  await assertFails(
    aliceDb.collection("gallery_photos").doc("photo_001").update({
      title: "Judul Diubah Jemaat",
      updatedAt: pastDate(500),
    })
  );

  // Admin can upload a multi-photo album (1 primary + up to 7 extraImagesBase64)
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_multi_01").set({
      title: "Album Retret Belia",
      caption: "Kumpulan gambar kebersamaan belia SIB Toburon.",
      category: "PEMUDA",
      eventDate: "20 Nov 2026",
      coverPreset: "CUSTOM",
      imageBase64: "dGVzdF9pbWFnZV8x",
      extraImagesBase64: ["dGVzdF9pbWFnZV8y", "dGVzdF9pbWFnZV8z", "dGVzdF9pbWFnZV80"],
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin can update extraImagesBase64 on an existing gallery album
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_multi_01").update({
      extraImagesBase64: ["dGVzdF9pbWFnZV8y"],
      updatedAt: pastDate(400),
    })
  );

  // Reject exceeding 7 extraImagesBase64 items (> 8 total photos per upload)
  await assertFails(
    adminDb.collection("gallery_photos").doc("photo_multi_too_many").set({
      title: "Album Terlalu Banyak",
      caption: "Melebihi had 8 gambar.",
      category: "UMUM",
      eventDate: "20 Nov 2026",
      coverPreset: "CUSTOM",
      imageBase64: "img0",
      extraImagesBase64: ["1", "2", "3", "4", "5", "6", "7", "8"],
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// 6. User Profile Isolation, Bookmarks & Delegated Admin Management
test("User profiles and bookmarks are strictly owner-isolated; admins collection is protected", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const ts = pastDate(5000);

  // Alice creates her own profile (with Google email & lastLoginAt; no role/isAdmin field allowed)
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).set({
      displayName: "Alice Toburon",
      email: "alice@example.com",
      fellowshipGroup: "PEMUDA",
      createdAt: ts,
      updatedAt: ts,
      lastLoginAt: ts,
    })
  );

  // Self-assigned privilege escalation rejected
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_BOB).set({
      displayName: "Bob",
      fellowshipGroup: "UMUM",
      role: "admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob and Guest cannot read Alice's profile or list /users (PII Blanket Test)
  const guestDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(bobDb.collection("users").doc(JEMAAT_ALICE).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(guestDb.collection("users").get());

  // Alice can update and clear her own profile photoBase64; oversized photoBase64 and cross-user writes fail
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).update({
      photoBase64: "dGVzdF9hdmF0YXJfYmFzZTY0",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).update({
      photoBase64: null,
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(JEMAAT_ALICE).update({
      photoBase64: "a".repeat(160001),
      updatedAt: pastDate(1200),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).update({
      photoBase64: "aGlqYWNr",
      updatedAt: pastDate(1000),
    })
  );

  // Admin CAN list signed-in Google users and inspect user profiles
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").doc(JEMAAT_ALICE).get());

  // Alice can create & list her own bookmarks; Bob cannot
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("bookmarks").doc("bm_1").set({
      itemId: "news_001",
      itemType: "NEWS",
      title: "Ibadah Syukur",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("bookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).collection("bookmarks").get()
  );

  // Non-admin cannot add themselves to /admins
  await assertFails(
    aliceDb.collection("admins").doc(JEMAAT_ALICE).set({
      displayName: "Alice",
      roleTitle: "Admin Palsu",
      addedBy: JEMAAT_ALICE,
      createdAt: ts,
    })
  );

  // Bootstrapped admin can delegate a church staff admin
  await assertSucceeds(
    adminDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Sekretaris Gereja",
      roleTitle: "Sekretaris Jemaat",
      addedBy: ADMIN_UID,
      createdAt: ts,
    })
  );

  // Delegated admin can now publish news!
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID).firestore();
  await assertSucceeds(
    delegatedDb.collection("news").doc("news_delegated").set({
      title: "Pengumuman Latihan Koor",
      summary: "Latihan paduan suara Jumat malam.",
      content: "Seluruh anggota paduan suara diharapkan hadir Jumat pukul 19:00 WITA.",
      category: "PELAYANAN",
      authorId: DELEGATED_ADMIN_UID,
      authorName: "Sekretaris Gereja",
      coverPreset: "WORSHIP",
      pinned: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 7. FCM Notification Events Outbox & Owner-Isolated FCM Token Storage
test("FCM notification_events enforces admin creation & filtered reads; fcm_tokens are strictly owner-isolated", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);

  // Admin atomically publishes news + notification_event (mirrors Kotlin createNews WriteBatch)
  const publishBatch = adminDb.batch();
  publishBatch.set(adminDb.collection("news").doc("news_push_01"), {
    title: "Warta Khusus Akhir Bulan",
    summary: "Ibadah syukur keluarga diadakan hari Minggu pukul 08:00 WITA.",
    content: "Seluruh jemaat SIB Toburon diundang menghadiri ibadah syukur akhir bulan.",
    category: "WARTA",
    authorId: ADMIN_UID,
    authorName: "Sekretariat SIB Toburon",
    coverPreset: "SANCTUARY",
    pinned: false,
    published: true,
    createdAt: ts,
    updatedAt: ts,
  });
  publishBatch.set(adminDb.collection("notification_events").doc("notif_01"), {
    title: "Berita Baru: Warta Khusus Akhir Bulan",
    body: "Ibadah syukur keluarga diadakan hari Minggu pukul 08:00 WITA.",
    eventType: "NEWS",
    targetId: "news_push_01",
    topic: "sib_toburon_news",
    published: true,
    authorId: ADMIN_UID,
    createdAt: ts,
  });
  await assertSucceeds(publishBatch.commit());

  // Admin can also publish GALLERY & INFO notification_events readable by Guest and Jemaat
  await assertSucceeds(
    adminDb.collection("notification_events").doc("notif_gallery_01").set({
      title: "Foto Galeri Baharu: Kebaktian Belia",
      body: "Album foto baharu dimuat naik ke Galeri SIB Toburon.",
      eventType: "GALLERY",
      targetId: "photo_001",
      topic: "sib_toburon_gallery",
      published: true,
      authorId: ADMIN_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("notification_events").doc("notif_info_01").set({
      title: "Info / Lirik Baharu: Kuduslah Tuhan",
      body: "Lirik lagu baharu ditambah di tab Info.",
      eventType: "INFO",
      targetId: "LIRIK_LAGU",
      topic: "sib_toburon_info",
      published: true,
      authorId: ADMIN_UID,
      createdAt: ts,
    })
  );

  // Guest and Jemaat can read published notification_events via filtered query
  await assertSucceeds(
    guestDb.collection("notification_events").where("published", "==", true).get()
  );
  await assertSucceeds(
    aliceDb.collection("notification_events").where("published", "==", true).get()
  );

  // Guest and Jemaat CANNOT run unfiltered list query on notification_events
  await assertFails(guestDb.collection("notification_events").get());
  await assertFails(aliceDb.collection("notification_events").get());

  // Non-admin and Guest CANNOT create or delete notification_events
  await assertFails(
    aliceDb.collection("notification_events").doc("notif_fake").set({
      title: "Notifikasi Palsu",
      body: "Jemaat tidak boleh menyiarkan notifikasi.",
      eventType: "NEWS",
      targetId: "news_push_01",
      topic: "sib_toburon_news",
      published: true,
      authorId: JEMAAT_ALICE,
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.collection("notification_events").doc("notif_01").delete());
  await assertFails(guestDb.collection("notification_events").doc("notif_01").delete());

  // Admin CAN delete notification_events
  await assertSucceeds(adminDb.collection("notification_events").doc("notif_01").delete());
  await assertSucceeds(adminDb.collection("notification_events").doc("notif_gallery_01").delete());
  await assertSucceeds(adminDb.collection("notification_events").doc("notif_info_01").delete());

  // Owner (Alice) can save, update, list, and delete her own FCM token record
  const aliceTokenRef = aliceDb
    .collection("users")
    .doc(JEMAAT_ALICE)
    .collection("fcm_tokens")
    .doc("token_abc123");

  await assertSucceeds(
    aliceTokenRef.set({
      token: "fcm_device_token_example_1234567890",
      newsEnabled: true,
      schedulesEnabled: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceTokenRef.set({
      token: "fcm_device_token_example_1234567890",
      newsEnabled: true,
      schedulesEnabled: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("fcm_tokens").get()
  );

  // Cross-user (Bob) and Guest CANNOT read or write Alice's FCM tokens
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).collection("fcm_tokens").doc("token_abc123").get()
  );
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).collection("fcm_tokens").get()
  );
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).collection("fcm_tokens").doc("token_hijack").set({
      token: "fcm_hijack_token_0987654321",
      newsEnabled: true,
      schedulesEnabled: true,
      updatedAt: ts,
    })
  );
  await assertFails(
    guestDb.collection("users").doc(JEMAAT_ALICE).collection("fcm_tokens").doc("token_abc123").get()
  );

  // Owner can delete her token
  await assertSucceeds(aliceTokenRef.delete());
});

// 8. Church Members Directory (Public Names Only) & Admin-Only Member Details (PII Protection)
test("Church members directory exposes full names only; personal details are strictly Admin-only", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(5000);

  // Admin atomically registers a member (with optional passportPhotoBase64) across /church_members and /church_member_details
  const createBatch = adminDb.batch();
  createBatch.set(adminDb.collection("church_members").doc("member_001"), {
    fullName: "Daniel Petrus Toburon",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    passportPhotoBase64: "dGVzdF9wYXNzcG9ydF9waG90bw==",
    published: true,
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.set(adminDb.collection("church_member_details").doc("member_001"), {
    fullName: "Daniel Petrus Toburon",
    gender: "LELAKI",
    birthDate: "1995-06-14",
    baptismStatus: "DIBAPTIS",
    denomination: "SIB",
    maritalStatus: "BUJANG",
    passportPhotoBase64: "dGVzdF9wYXNzcG9ydF9waG90bw==",
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(createBatch.commit());

  // Guest CANNOT read church_members list or doc (members hidden from Guest mode)
  await assertFails(
    guestDb.collection("church_members").where("published", "==", true).get()
  );
  await assertFails(
    guestDb.collection("church_members").doc("member_001").get()
  );

  // Signed-in Jemaat CAN read church_members (fullName, gender, baptismStatus, optional passportPhotoBase64) via filtered query
  await assertSucceeds(
    aliceDb.collection("church_members").where("published", "==", true).get()
  );

  // Guest and Jemaat CANNOT read private member details (birthDate, denomination)
  await assertFails(
    guestDb.collection("church_member_details").doc("member_001").get()
  );
  await assertFails(
    aliceDb.collection("church_member_details").doc("member_001").get()
  );
  await assertFails(
    aliceDb.collection("church_member_details").get()
  );

  // Reject leaking birthDate or denomination into /church_members
  await assertFails(
    adminDb.collection("church_members").doc("member_leak").set({
      fullName: "Leak Test",
      gender: "LELAKI",
      baptismStatus: "DIBAPTIS",
      birthDate: "1995-06-14",
      published: true,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-admin CANNOT create, update, or delete members
  await assertFails(
    aliceDb.collection("church_members").doc("member_fake").set({
      fullName: "Jemaat Palsu",
      gender: "LELAKI",
      baptismStatus: "BELUM_DIBAPTIS",
      published: true,
      authorId: JEMAAT_ALICE,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("church_members").doc("member_001").delete());

  // Admin CAN read single detail & list all details (for Excel/PDF export), update/clear passport photo atomically, and delete atomically
  await assertSucceeds(
    adminDb.collection("church_member_details").doc("member_001").get()
  );
  await assertSucceeds(
    adminDb.collection("church_member_details").get()
  );

  const updateBatch = adminDb.batch();
  const updateTs = pastDate(1000);
  updateBatch.update(adminDb.collection("church_members").doc("member_001"), {
    fullName: "Daniel Petrus Sibin",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    passportPhotoBase64: null,
    updatedAt: updateTs,
  });
  updateBatch.update(adminDb.collection("church_member_details").doc("member_001"), {
    fullName: "Daniel Petrus Sibin",
    gender: "LELAKI",
    birthDate: "1995-06-14",
    baptismStatus: "DIBAPTIS",
    denomination: "SIB",
    maritalStatus: "BERKAHWIN",
    passportPhotoBase64: null,
    updatedAt: updateTs,
  });
  await assertSucceeds(updateBatch.commit());

  // Reject oversized passportPhotoBase64 (> 160000 chars) on both collections
  await assertFails(
    adminDb.collection("church_members").doc("member_001").update({
      passportPhotoBase64: "p".repeat(160001),
      updatedAt: pastDate(600),
    })
  );
  await assertFails(
    adminDb.collection("church_member_details").doc("member_001").update({
      passportPhotoBase64: "p".repeat(160001),
      updatedAt: pastDate(600),
    })
  );

  // Reject invalid birthDate format and invalid maritalStatus enum
  await assertFails(
    adminDb.collection("church_member_details").doc("member_001").update({
      birthDate: "14/06/1995",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    adminDb.collection("church_member_details").doc("member_001").update({
      maritalStatus: "INVALID_STATUS",
      updatedAt: pastDate(400),
    })
  );

  // Admin links member_001 to Alice's verified Google email with MyKad, phoneNumber, spouseName, and SIB membership number
  await assertSucceeds(
    adminDb.collection("church_member_details").doc("member_001").update({
      memberEmail: "alice@example.com",
      myKadNumber: "950614-12-5431",
      phoneNumber: "012-3456789",
      spouseName: "Maria Toburon",
      sibMembershipNumber: "SIB-TBR-0042",
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    adminDb.collection("church_member_details").doc("member_001").update({
      phoneNumber: "0".repeat(26),
      updatedAt: pastDate(290),
    })
  );

  // Admin can register an unbaptized member with empty denomination and no SIB membership number
  await assertSucceeds(
    adminDb.collection("church_member_details").doc("member_002").set({
      fullName: "Hannah Lukas",
      gender: "PEREMPUAN",
      birthDate: "2004-03-11",
      baptismStatus: "BELUM_DIBAPTIS",
      denomination: "",
      maritalStatus: "BUJANG",
      myKadNumber: "040311-12-0912",
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allow baptized member with empty denomination (Church Denomination field removed from UI)
  await assertSucceeds(
    adminDb.collection("church_member_details").doc("member_002").update({
      baptismStatus: "DIBAPTIS",
      denomination: "",
      myKadNumber: null,
      updatedAt: pastDate(250),
    })
  );
  // Reject oversized denomination (> 80 chars)
  await assertFails(
    adminDb.collection("church_member_details").doc("member_002").update({
      denomination: "d".repeat(81),
      updatedAt: pastDate(240),
    })
  );

  const aliceVerifiedDb = testEnv.authenticatedContext(JEMAAT_ALICE, {
    email: "Alice@Example.com",
    email_verified: true,
  }).firestore();
  const bobVerifiedDb = testEnv.authenticatedContext(JEMAAT_BOB, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Verified Alice CAN query and read ONLY her own linked member detail record
  await assertSucceeds(
    aliceVerifiedDb
      .collection("church_member_details")
      .where("memberEmail", "==", "alice@example.com")
      .get()
  );
  await assertSucceeds(
    aliceVerifiedDb.collection("church_member_details").doc("member_001").get()
  );

  // Verified Bob CANNOT query Alice's record, read member_001, or run an unfiltered list query
  await assertFails(
    bobVerifiedDb
      .collection("church_member_details")
      .where("memberEmail", "==", "alice@example.com")
      .get()
  );
  await assertFails(
    bobVerifiedDb.collection("church_member_details").doc("member_001").get()
  );
  await assertFails(bobVerifiedDb.collection("church_member_details").get());

  // Unverified Alice token CANNOT read member_001
  const aliceUnverifiedDb = testEnv.authenticatedContext(JEMAAT_ALICE, {
    email: "alice@example.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    aliceUnverifiedDb.collection("church_member_details").doc("member_001").get()
  );

  // Verified Alice CAN update her own Admin-linked record (member_001) across both collections,
  // but CANNOT change memberEmail to hijack someone else's email
  const aliceSelfEditBatch = aliceVerifiedDb.batch();
  aliceSelfEditBatch.update(aliceVerifiedDb.collection("church_members").doc("member_001"), {
    fullName: "Alice Petrus Sibin",
    gender: "PEREMPUAN",
    baptismStatus: "DIBAPTIS",
    updatedAt: pastDate(200),
  });
  aliceSelfEditBatch.update(aliceVerifiedDb.collection("church_member_details").doc("member_001"), {
    fullName: "Alice Petrus Sibin",
    gender: "PEREMPUAN",
    myKadNumber: "950614-12-5432",
    updatedAt: pastDate(200),
  });
  await assertSucceeds(aliceSelfEditBatch.commit());

  await assertFails(
    aliceVerifiedDb.collection("church_member_details").doc("member_001").update({
      memberEmail: "bob@example.com",
      updatedAt: pastDate(150),
    })
  );

  // Verified Bob CAN self-register atomically with doc ID `member_${JEMAAT_BOB}` + admin-only MEMBER_REGISTERED notification
  const bobSelfId = `member_${JEMAAT_BOB}`;
  const bobRegTs = pastDate(180);
  const bobRegBatch = bobVerifiedDb.batch();
  bobRegBatch.set(bobVerifiedDb.collection("church_members").doc(bobSelfId), {
    fullName: "Bob Lukas Toburon",
    gender: "LELAKI",
    baptismStatus: "BELUM_DIBAPTIS",
    published: true,
    authorId: JEMAAT_BOB,
    createdAt: bobRegTs,
    updatedAt: bobRegTs,
  });
  bobRegBatch.set(bobVerifiedDb.collection("church_member_details").doc(bobSelfId), {
    fullName: "Bob Lukas Toburon",
    myKadNumber: "980210-12-1121",
    gender: "LELAKI",
    birthDate: "1998-02-10",
    baptismStatus: "BELUM_DIBAPTIS",
    denomination: "",
    maritalStatus: "BUJANG",
    memberEmail: "bob@example.com",
    authorId: JEMAAT_BOB,
    createdAt: bobRegTs,
    updatedAt: bobRegTs,
  });
  bobRegBatch.set(bobVerifiedDb.collection("notification_events").doc("notif_reg_bob"), {
    title: "Ahli Baharu Berdaftar",
    body: "Bob Lukas Toburon telah mengisi maklumat ahli SIB Toburon.",
    eventType: "MEMBER_REGISTERED",
    targetId: bobSelfId,
    topic: "sib_toburon_admin_members",
    published: false,
    authorId: JEMAAT_BOB,
    createdAt: bobRegTs,
  });
  await assertSucceeds(bobRegBatch.commit());

  // Bob CANNOT self-register with arbitrary doc ID, CANNOT publish public notification, and CANNOT delete his record
  await assertFails(
    bobVerifiedDb.collection("church_members").doc("member_arbitrary_id").set({
      fullName: "Bob Palsu",
      gender: "LELAKI",
      baptismStatus: "BELUM_DIBAPTIS",
      published: true,
      authorId: JEMAAT_BOB,
      createdAt: bobRegTs,
      updatedAt: bobRegTs,
    })
  );
  await assertFails(
    bobVerifiedDb.collection("notification_events").doc("notif_reg_bob_pub").set({
      title: "Broadcast Palsu",
      body: "Tidak boleh published true.",
      eventType: "MEMBER_REGISTERED",
      targetId: bobSelfId,
      topic: "sib_toburon_admin_members",
      published: true,
      authorId: JEMAAT_BOB,
      createdAt: bobRegTs,
    })
  );
  await assertFails(bobVerifiedDb.collection("church_member_details").doc(bobSelfId).delete());

  // Other Jemaat (Alice) & Guest CANNOT read Bob's private MEMBER_REGISTERED admin notification; Admin CAN
  await assertFails(aliceVerifiedDb.collection("notification_events").doc("notif_reg_bob").get());
  await assertFails(guestDb.collection("notification_events").doc("notif_reg_bob").get());
  await assertSucceeds(adminDb.collection("notification_events").doc("notif_reg_bob").get());
  await assertSucceeds(adminDb.collection("notification_events").get());

  const deleteBatch = adminDb.batch();
  deleteBatch.delete(adminDb.collection("church_members").doc("member_001"));
  deleteBatch.delete(adminDb.collection("church_member_details").doc("member_001"));
  deleteBatch.delete(adminDb.collection("church_member_details").doc("member_002"));
  deleteBatch.delete(adminDb.collection("church_members").doc(bobSelfId));
  deleteBatch.delete(adminDb.collection("church_member_details").doc(bobSelfId));
  deleteBatch.delete(adminDb.collection("notification_events").doc("notif_reg_bob"));
  await assertSucceeds(deleteBatch.commit());
});

// 9. Gallery Comments & Threaded Replies (/gallery_photos/{photoId}/comments/{commentId})
test("Gallery comments support signed-in comments and replies, guest read on published posts, and owner/admin deletion", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(5000);

  // Seed published gallery photo and draft gallery photo
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_comment_pub").set({
      title: "Ibadah Pujian",
      caption: "Malam pujian dan penyembahan SIB Toburon.",
      category: "IBADAH",
      eventDate: "21 Nov 2026",
      coverPreset: "WORSHIP",
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_comment_draft").set({
      title: "Draf Galeri",
      caption: "Belum diterbitkan.",
      category: "UMUM",
      eventDate: "21 Nov 2026",
      coverPreset: "FELLOWSHIP",
      likesCount: 0,
      published: false,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in Alice posts a top-level comment
  await assertSucceeds(
    aliceDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("comment_1")
      .set({
        photoId: "photo_comment_pub",
        authorId: JEMAAT_ALICE,
        authorName: "Alice Toburon",
        text: "Puji Tuhan, gambar yang sangat indah!",
        createdAt: pastDate(4000),
      })
  );

  // Signed-in Bob posts a reply referencing parentCommentId = comment_1
  await assertSucceeds(
    bobDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("reply_1")
      .set({
        photoId: "photo_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob Toburon",
        text: "Amin! Terima kasih pasukan multimedia.",
        parentCommentId: "comment_1",
        replyToAuthorName: "Alice Toburon",
        createdAt: pastDate(3000),
      })
  );

  // Guest & signed-in users CAN read comments on published photo
  await assertSucceeds(
    guestDb.collection("gallery_photos").doc("photo_comment_pub").collection("comments").get()
  );
  await assertSucceeds(
    aliceDb.collection("gallery_photos").doc("photo_comment_pub").collection("comments").get()
  );

  // Guest & non-admin CANNOT read or comment on unpublished draft photo
  await assertFails(
    guestDb.collection("gallery_photos").doc("photo_comment_draft").collection("comments").get()
  );
  await assertFails(
    aliceDb
      .collection("gallery_photos")
      .doc("photo_comment_draft")
      .collection("comments")
      .doc("draft_comment")
      .set({
        photoId: "photo_comment_draft",
        authorId: JEMAAT_ALICE,
        authorName: "Alice",
        text: "Tidak dibenarkan pada draf.",
        createdAt: pastDate(2000),
      })
  );

  // Guest CANNOT post a comment
  await assertFails(
    guestDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("guest_comment")
      .set({
        photoId: "photo_comment_pub",
        authorId: "guest",
        authorName: "Guest",
        text: "Komen tetamu",
        createdAt: pastDate(2000),
      })
  );

  // Reject spoofed authorId, non-existent parentCommentId, and oversized text (> 500 chars)
  await assertFails(
    bobDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("spoof_comment")
      .set({
        photoId: "photo_comment_pub",
        authorId: JEMAAT_ALICE,
        authorName: "Alice",
        text: "Spoofing authorId",
        createdAt: pastDate(2000),
      })
  );
  await assertFails(
    bobDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("bad_parent_reply")
      .set({
        photoId: "photo_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob",
        text: "Balasan kepada komen tiada",
        parentCommentId: "missing_parent_id",
        createdAt: pastDate(2000),
      })
  );
  await assertFails(
    bobDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("too_long_comment")
      .set({
        photoId: "photo_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob",
        text: "x".repeat(501),
        createdAt: pastDate(2000),
      })
  );

  // Bob CANNOT delete Alice's comment; Alice CAN delete her own comment; Admin CAN delete Bob's reply
  await assertFails(
    bobDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("comment_1")
      .delete()
  );
  await assertSucceeds(
    aliceDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("comment_1")
      .delete()
  );
  await assertSucceeds(
    adminDb
      .collection("gallery_photos")
      .doc("photo_comment_pub")
      .collection("comments")
      .doc("reply_1")
      .delete()
  );
});

// 10. News Comments & Threaded Replies (/news/{newsId}/comments/{commentId})
test("News comments support signed-in comments and replies, guest read on published news, and owner/admin deletion", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(5000);

  // Seed published news article and unpublished draft news article
  await assertSucceeds(
    adminDb.collection("news").doc("news_comment_pub").set({
      title: "Warta Minggu Kebangkitan",
      summary: "Jadual ibadah dan kegiatan pelayanan minggu ini.",
      content: "Shalom jemaat SIB Toburon, marilah kita bersama menghadiri ibadah minggu ini.",
      category: "WARTA",
      authorId: ADMIN_UID,
      authorName: "Sekretariat",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("news").doc("news_comment_draft").set({
      title: "Draf Warta Dalaman",
      summary: "Masih dalam semakan admin.",
      content: "Draf ini belum diterbitkan untuk tatapan umum.",
      category: "PENGUMUMAN",
      authorId: ADMIN_UID,
      authorName: "Sekretariat",
      coverPreset: "WORSHIP",
      pinned: false,
      published: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in Alice posts a top-level comment on published news
  await assertSucceeds(
    aliceDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("news_c1")
      .set({
        newsId: "news_comment_pub",
        authorId: JEMAAT_ALICE,
        authorName: "Alice Toburon",
        text: "Terima kasih atas makluman ini, Tuhan memberkati!",
        createdAt: pastDate(4000),
      })
  );

  // Signed-in Bob posts a reply referencing parentCommentId = news_c1
  await assertSucceeds(
    bobDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("news_r1")
      .set({
        newsId: "news_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob Toburon",
        text: "Amin, jumpa di gereja hari Ahad ini!",
        parentCommentId: "news_c1",
        replyToAuthorName: "Alice Toburon",
        createdAt: pastDate(3000),
      })
  );

  // Guest & signed-in users CAN read comments on published news
  await assertSucceeds(
    guestDb.collection("news").doc("news_comment_pub").collection("comments").get()
  );
  await assertSucceeds(
    aliceDb.collection("news").doc("news_comment_pub").collection("comments").get()
  );

  // Guest & non-admin CANNOT read or comment on unpublished draft news
  await assertFails(
    guestDb.collection("news").doc("news_comment_draft").collection("comments").get()
  );
  await assertFails(
    aliceDb
      .collection("news")
      .doc("news_comment_draft")
      .collection("comments")
      .doc("draft_c1")
      .set({
        newsId: "news_comment_draft",
        authorId: JEMAAT_ALICE,
        authorName: "Alice",
        text: "Tidak dibenarkan pada draf berita.",
        createdAt: pastDate(2000),
      })
  );

  // Guest CANNOT post a comment
  await assertFails(
    guestDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("guest_c1")
      .set({
        newsId: "news_comment_pub",
        authorId: "guest",
        authorName: "Guest",
        text: "Komen tetamu",
        createdAt: pastDate(2000),
      })
  );

  // Reject spoofed authorId, non-existent parentCommentId, and oversized text (> 500 chars)
  await assertFails(
    bobDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("spoof_c1")
      .set({
        newsId: "news_comment_pub",
        authorId: JEMAAT_ALICE,
        authorName: "Alice",
        text: "Spoofing authorId",
        createdAt: pastDate(2000),
      })
  );
  await assertFails(
    bobDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("bad_parent_r1")
      .set({
        newsId: "news_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob",
        text: "Balasan kepada komen tiada",
        parentCommentId: "missing_parent_id",
        createdAt: pastDate(2000),
      })
  );
  await assertFails(
    bobDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("too_long_c1")
      .set({
        newsId: "news_comment_pub",
        authorId: JEMAAT_BOB,
        authorName: "Bob",
        text: "x".repeat(501),
        createdAt: pastDate(2000),
      })
  );

  // Bob CANNOT delete Alice's comment; Alice CAN delete her own comment; Admin CAN delete Bob's reply
  await assertFails(
    bobDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("news_c1")
      .delete()
  );
  await assertSucceeds(
    aliceDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("news_c1")
      .delete()
  );
  await assertSucceeds(
    adminDb
      .collection("news")
      .doc("news_comment_pub")
      .collection("comments")
      .doc("news_r1")
      .delete()
  );
});

// 11. App Version Config (/app_config/version): public get, Admin-only write, no list/delete, strict HTTPS URL validation
test("App version config allows public get on version doc and Admin-only validated writes", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);

  // Admin CAN create and update /app_config/version
  await assertSucceeds(
    adminDb.collection("app_config").doc("version").set({
      latestVersionCode: 2,
      latestVersionName: "1.1.0",
      releaseNotes: "Pendaftaran ahli kendiri di tab Akaun, logo rasmi SIB, dan penambahbaikan galeri.",
      updateUrl: "https://play.google.com/store/apps/details?id=com.aistudio.buletinsib.kxmrtv",
      forceUpdate: false,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Guest and Jemaat CAN get /app_config/version
  await assertSucceeds(guestDb.collection("app_config").doc("version").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("version").get());

  // Nobody can list /app_config or read arbitrary config docs
  await assertFails(guestDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(adminDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").doc("other_secret").get());

  // Non-admin and Guest CANNOT write or delete /app_config/version
  await assertFails(
    aliceDb.collection("app_config").doc("version").set({
      latestVersionCode: 99,
      latestVersionName: "9.9.9",
      releaseNotes: "Fake update",
      updateUrl: "https://evil.example.com/app.apk",
      forceUpdate: true,
      updatedBy: JEMAAT_ALICE,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(guestDb.collection("app_config").doc("version").delete());
  await assertFails(adminDb.collection("app_config").doc("version").delete());

  // Reject non-HTTPS updateUrl, invalid versionCode, and non-version doc IDs even for Admin
  await assertFails(
    adminDb.collection("app_config").doc("version").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      releaseNotes: "Insecure link test",
      updateUrl: "http://insecure.example.com/app.apk",
      forceUpdate: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("version").set({
      latestVersionCode: 0,
      latestVersionName: "0.0.0",
      releaseNotes: "Invalid code",
      updateUrl: "",
      forceUpdate: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("other_doc").set({
      latestVersionCode: 2,
      latestVersionName: "1.1.0",
      releaseNotes: "Wrong doc ID",
      updateUrl: "",
      forceUpdate: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Admin CAN update /app_config/version with empty updateUrl (announcement-only notice)
  await assertSucceeds(
    adminDb.collection("app_config").doc("version").set({
      latestVersionCode: 3,
      latestVersionName: "1.2.0",
      releaseNotes: "Kemas kini baharu tersedia.",
      updateUrl: "",
      forceUpdate: true,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );
});

// 12. Automatic Member Card Google Account Linking (User-first auto-add & Admin-first email auto-link)
test("User self-registration auto-adds to Admin members list and Admin-first registration auto-links when matching Google user signs in", async () => {
  const adminDb = adminContext().firestore();
  const delegatedAdminDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, {
    email: "sekretaris@sibtoburon.org",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, {
    email: "Alice.Member@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB, {
    email: "bob.other@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  // Register delegated admin
  await assertSucceeds(
    adminDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Sekretaris Gereja",
      roleTitle: "Setiausaha",
      addedBy: ADMIN_UID,
      createdAt: ts,
    })
  );

  // Scenario A: User checks own non-existent member_$uid doc without permission error, then self-registers
  const aliceDocId = `member_${JEMAAT_ALICE}`;
  await assertSucceeds(
    aliceDb.collection("church_member_details").doc(aliceDocId).get()
  );

  const selfBatch = aliceDb.batch();
  selfBatch.set(aliceDb.collection("church_members").doc(aliceDocId), {
    fullName: "Alice Toburon",
    gender: "PEREMPUAN",
    baptismStatus: "DIBAPTIS",
    published: true,
    authorId: JEMAAT_ALICE,
    createdAt: ts,
    updatedAt: ts,
  });
  selfBatch.set(aliceDb.collection("church_member_details").doc(aliceDocId), {
    fullName: "Alice Toburon",
    myKadNumber: "950101-12-5678",
    gender: "PEREMPUAN",
    birthDate: "1995-01-01",
    baptismStatus: "DIBAPTIS",
    denomination: "SIB",
    maritalStatus: "BUJANG",
    memberEmail: "alice.member@gmail.com",
    authorId: JEMAAT_ALICE,
    createdAt: ts,
    updatedAt: ts,
  });
  selfBatch.set(aliceDb.collection("notification_events").doc("evt_alice_01"), {
    title: "Ahli Baharu Berdaftar",
    body: "Alice Toburon telah mengisi maklumat ahli SIB Toburon.",
    eventType: "MEMBER_REGISTERED",
    targetId: aliceDocId,
    topic: "sib_toburon_admin_members",
    published: false,
    authorId: JEMAAT_ALICE,
    createdAt: ts,
  });
  await assertSucceeds(selfBatch.commit());

  // Admin & Delegated Admin immediately see Alice in church_members and church_member_details
  await assertSucceeds(
    delegatedAdminDb.collection("church_members").where("published", "==", true).get()
  );
  await assertSucceeds(
    delegatedAdminDb.collection("church_member_details").where("memberEmail", "==", "alice.member@gmail.com").get()
  );

  // Alice can update her own Member Card details (including baptized with empty denomination and null optional MyKad) and it syncs to both collections
  const selfUpdateBatch = aliceDb.batch();
  selfUpdateBatch.update(aliceDb.collection("church_members").doc(aliceDocId), {
    fullName: "Alice Toburon Updated",
    gender: "PEREMPUAN",
    baptismStatus: "DIBAPTIS",
    passportPhotoBase64: null,
    updatedAt: pastDate(1000),
  });
  selfUpdateBatch.update(aliceDb.collection("church_member_details").doc(aliceDocId), {
    fullName: "Alice Toburon Updated",
    myKadNumber: null,
    phoneNumber: null,
    gender: "PEREMPUAN",
    birthDate: "1995-01-01",
    baptismStatus: "DIBAPTIS",
    denomination: "",
    maritalStatus: "BUJANG",
    spouseName: null,
    sibMembershipNumber: "SIB-0099",
    passportPhotoBase64: null,
    memberEmail: "alice.member@gmail.com",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(selfUpdateBatch.commit());

  // Bootstrapped Admin can also batch-update their own baptized member_<uid> record with empty denomination & null optional fields
  const adminSelfId = `member_${ADMIN_UID}`;
  const adminSelfCreate = adminDb.batch();
  adminSelfCreate.set(adminDb.collection("church_members").doc(adminSelfId), {
    fullName: "Raxx Kunang",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    published: true,
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  adminSelfCreate.set(adminDb.collection("church_member_details").doc(adminSelfId), {
    fullName: "Raxx Kunang",
    gender: "LELAKI",
    birthDate: "1995-04-30",
    baptismStatus: "DIBAPTIS",
    denomination: "",
    maritalStatus: "BUJANG",
    memberEmail: "raxxon47@gmail.com",
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(adminSelfCreate.commit());

  const adminSelfUpdate = adminDb.batch();
  adminSelfUpdate.update(adminDb.collection("church_members").doc(adminSelfId), {
    fullName: "Raxx Kunang",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    passportPhotoBase64: null,
    updatedAt: pastDate(900),
  });
  adminSelfUpdate.update(adminDb.collection("church_member_details").doc(adminSelfId), {
    fullName: "Raxx Kunang",
    myKadNumber: null,
    phoneNumber: null,
    gender: "LELAKI",
    birthDate: "1995-04-30",
    baptismStatus: "DIBAPTIS",
    denomination: "",
    maritalStatus: "BUJANG",
    spouseName: null,
    sibMembershipNumber: null,
    passportPhotoBase64: null,
    memberEmail: "raxxon47@gmail.com",
    updatedAt: pastDate(900),
  });
  await assertSucceeds(adminSelfUpdate.commit());

  // Scenario B: Admin registers Bob FIRST with his Google email before Bob ever signs up
  const adminCreatedId = "admin_pre_bob_01";
  const adminBatch = adminDb.batch();
  adminBatch.set(adminDb.collection("church_members").doc(adminCreatedId), {
    fullName: "Bob Pre-Registered",
    gender: "LELAKI",
    baptismStatus: "BELUM_DIBAPTIS",
    published: true,
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  adminBatch.set(adminDb.collection("church_member_details").doc(adminCreatedId), {
    fullName: "Bob Pre-Registered",
    gender: "LELAKI",
    birthDate: "1990-05-12",
    baptismStatus: "BELUM_DIBAPTIS",
    denomination: "",
    maritalStatus: "BUJANG",
    memberEmail: "bob.other@gmail.com",
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(adminBatch.commit());

  // Bob signs in with Google (matching email) -> auto-links via where("memberEmail", "==", email)
  const bobQuerySnap = await assertSucceeds(
    bobDb.collection("church_member_details").where("memberEmail", "==", "bob.other@gmail.com").get()
  );
  if (bobQuerySnap.size !== 1 || bobQuerySnap.docs[0].id !== adminCreatedId) {
    throw new Error("Expected Bob to auto-link to admin-registered member record");
  }

  // Bob can update his auto-linked admin-registered Member Card directly
  const bobUpdateBatch = bobDb.batch();
  bobUpdateBatch.update(bobDb.collection("church_members").doc(adminCreatedId), {
    fullName: "Bob Updated Himself",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    passportPhotoBase64: null,
    updatedAt: pastDate(500),
  });
  bobUpdateBatch.update(bobDb.collection("church_member_details").doc(adminCreatedId), {
    fullName: "Bob Updated Himself",
    myKadNumber: "900512-12-1111",
    gender: "LELAKI",
    birthDate: "1990-05-12",
    baptismStatus: "DIBAPTIS",
    denomination: "SIB",
    maritalStatus: "BUJANG",
    spouseName: null,
    sibMembershipNumber: null,
    passportPhotoBase64: null,
    memberEmail: "bob.other@gmail.com",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(bobUpdateBatch.commit());

  // Cross-user isolation: Alice CANNOT query or read Bob's private member details, and Bob CANNOT edit Alice's
  await assertFails(
    aliceDb.collection("church_member_details").where("memberEmail", "==", "bob.other@gmail.com").get()
  );
  await assertFails(
    aliceDb.collection("church_member_details").doc(adminCreatedId).get()
  );
  await assertFails(
    bobDb.collection("church_member_details").doc(aliceDocId).update({
      fullName: "Hacked",
      updatedAt: pastDate(100),
    })
  );
});

// 13. Dynamic News & Schedule Categories (/news_categories/{catId}, /schedule_categories/{catId})
test("Dynamic news and schedule categories allow public read, admin-only CRUD, and custom category codes in news/schedules", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);

  // Admin CAN create categories in both collections
  await assertSucceeds(
    adminDb.collection("news_categories").doc("MISI_GLOBAL").set({
      code: "MISI_GLOBAL",
      labelMs: "Misi Global",
      labelEn: "Global Mission",
      sortOrder: 5,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("schedule_categories").doc("LATIHAN_MUZIK").set({
      code: "LATIHAN_MUZIK",
      labelMs: "Latihan Muzik",
      labelEn: "Music Practice",
      sortOrder: 6,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("gallery_categories").doc("KEM_BELIA").set({
      code: "KEM_BELIA",
      labelMs: "Kem Belia",
      labelEn: "Youth Camp",
      sortOrder: 5,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Guest and Jemaat CAN read & list all dynamic category collections
  await assertSucceeds(guestDb.collection("news_categories").get());
  await assertSucceeds(guestDb.collection("news_categories").doc("MISI_GLOBAL").get());
  await assertSucceeds(aliceDb.collection("schedule_categories").get());
  await assertSucceeds(aliceDb.collection("schedule_categories").doc("LATIHAN_MUZIK").get());
  await assertSucceeds(guestDb.collection("gallery_categories").get());
  await assertSucceeds(aliceDb.collection("gallery_categories").doc("KEM_BELIA").get());

  // Non-admin & Guest CANNOT create, update, or delete categories
  await assertFails(
    aliceDb.collection("news_categories").doc("FAKE_CAT").set({
      code: "FAKE_CAT",
      labelMs: "Palsu",
      labelEn: "Fake",
      sortOrder: 0,
      updatedBy: JEMAAT_ALICE,
      updatedAt: ts,
    })
  );
  await assertFails(
    guestDb.collection("schedule_categories").doc("LATIHAN_MUZIK").delete()
  );
  await assertFails(
    aliceDb.collection("gallery_categories").doc("KEM_BELIA").delete()
  );
  await assertFails(
    aliceDb.collection("news_categories").doc("MISI_GLOBAL").update({
      labelMs: "Ubah",
      labelEn: "Edit",
      updatedBy: JEMAAT_ALICE,
      updatedAt: pastDate(1000),
    })
  );

  // Admin CAN update labels & delete categories, but CANNOT mutate immutable `code`
  await assertSucceeds(
    adminDb.collection("news_categories").doc("MISI_GLOBAL").update({
      labelMs: "Misi & Penginjilan",
      labelEn: "Mission & Evangelism",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("news_categories").doc("MISI_GLOBAL").update({
      code: "CHANGED_CODE",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Custom dynamic category codes are accepted in /news and /schedules
  await assertSucceeds(
    adminDb.collection("news").doc("news_custom_cat").set({
      title: "Laporan Misi 2026",
      summary: "Perkembangan pelayanan misi SIB Toburon.",
      content: "Laporan penuh pelayanan misi luar dan tempatan untuk makluman jemaat.",
      category: "MISI_GLOBAL",
      authorId: ADMIN_UID,
      authorName: "Admin",
      coverPreset: "SANCTUARY",
      pinned: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("schedules").doc("sched_custom_cat").set({
      title: "Latihan Pujian & Muzik",
      description: "Persiapan pasukan pujian untuk ibadah Ahad.",
      category: "LATIHAN_MUZIK",
      dateLabel: "Setiap Sabtu",
      timeLabel: "19:00 - 21:00",
      location: "Dewan Utama",
      speaker: "Pasukan Muzik",
      sortOrder: 200,
      recurring: true,
      published: true,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("gallery_photos").doc("photo_custom_cat").set({
      title: "Kem Belia 2026",
      caption: "Dokumentasi aktiviti kem belia SIB Toburon.",
      category: "KEM_BELIA",
      eventDate: "28 Nov 2026",
      coverPreset: "FELLOWSHIP",
      likesCount: 0,
      published: true,
      authorId: ADMIN_UID,
      photographerName: "Multimedia",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin CAN update & delete gallery categories too
  await assertSucceeds(
    adminDb.collection("gallery_categories").doc("KEM_BELIA").update({
      labelMs: "Kem Belia & Remaja",
      labelEn: "Youth & Teens Camp",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(900),
    })
  );
  await assertSucceeds(
    adminDb.collection("schedule_categories").doc("LATIHAN_MUZIK").delete()
  );
  await assertSucceeds(
    adminDb.collection("gallery_categories").doc("KEM_BELIA").delete()
  );
});

// 14. Web QR Member Registration (/app_config/member_registration + token-gated webreg_* creation)
test("Admin manages /app_config/member_registration privately and valid QR token allows browser member registration", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, {
    email: "webuser@gmail.com",
    email_verified: true,
  }).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);
  const validToken = "SibRegToken2026AbCdEf99";

  // Admin creates /app_config/member_registration
  await assertSucceeds(
    adminDb.collection("app_config").doc("member_registration").set({
      portalUrl: "https://gen-lang-client-0216024023.web.app",
      accessToken: validToken,
      enabled: true,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Admin can read /app_config/member_registration; non-admin & guest CANNOT read secret token
  await assertSucceeds(adminDb.collection("app_config").doc("member_registration").get());
  await assertFails(aliceDb.collection("app_config").doc("member_registration").get());
  await assertFails(guestDb.collection("app_config").doc("member_registration").get());

  // Browser user with wrong token or invalid doc prefix CANNOT register
  await assertFails(
    guestDb.collection("church_members").doc("webreg_bad_01").set({
      fullName: "Invalid Token User",
      gender: "LELAKI",
      baptismStatus: "BELUM_DIBAPTIS",
      published: true,
      authorId: "web_qr_reg",
      registrationToken: "wrong_token_12345678",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    guestDb.collection("church_members").doc("member_spoof_01").set({
      fullName: "Wrong Prefix User",
      gender: "LELAKI",
      baptismStatus: "BELUM_DIBAPTIS",
      published: true,
      authorId: "web_qr_reg",
      registrationToken: validToken,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Browser/iOS user with valid registration token CAN register atomically into church_members + church_member_details + notification_events
  const webId = "webreg_ios_test_01";
  const webBatch = guestDb.batch();
  webBatch.set(guestDb.collection("church_members").doc(webId), {
    fullName: "Daniel iOS Safari",
    gender: "LELAKI",
    baptismStatus: "DIBAPTIS",
    published: true,
    authorId: "web_qr_reg",
    registrationToken: validToken,
    createdAt: ts,
    updatedAt: ts,
  });
  webBatch.set(guestDb.collection("church_member_details").doc(webId), {
    fullName: "Daniel iOS Safari",
    myKadNumber: "920815-12-3456",
    phoneNumber: "+6019-8881234",
    gender: "LELAKI",
    birthDate: "1992-08-15",
    baptismStatus: "DIBAPTIS",
    denomination: "SIB",
    maritalStatus: "BERKAHWIN",
    spouseName: "Grace",
    memberEmail: "webuser@gmail.com",
    authorId: "web_qr_reg",
    registrationToken: validToken,
    createdAt: ts,
    updatedAt: ts,
  });
  webBatch.set(guestDb.collection("notification_events").doc("evt_web_01"), {
    title: "Ahli Baharu (Pautan Web)",
    body: "Daniel iOS Safari telah mendaftar melalui pautan QR.",
    eventType: "MEMBER_REGISTERED",
    targetId: webId,
    topic: "sib_toburon_admin_members",
    published: false,
    authorId: "web_qr_reg",
    registrationToken: validToken,
    createdAt: ts,
  });
  await assertSucceeds(webBatch.commit());

  // Admin can read, edit, and delete web-registered member; matching Google email auto-links
  await assertSucceeds(adminDb.collection("church_member_details").doc(webId).get());
  await assertSucceeds(
    aliceDb.collection("church_member_details").where("memberEmail", "==", "webuser@gmail.com").get()
  );
  await assertSucceeds(
    adminDb.collection("church_member_details").doc(webId).update({
      sibMembershipNumber: "SIB-2026-088",
      updatedAt: pastDate(1000),
    })
  );

  // When Admin pauses the registration link, new browser submissions are rejected
  await assertSucceeds(
    adminDb.collection("app_config").doc("member_registration").set({
      portalUrl: "https://gen-lang-client-0216024023.web.app",
      accessToken: validToken,
      enabled: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    guestDb.collection("church_members").doc("webreg_paused_02").set({
      fullName: "Paused Link User",
      gender: "PEREMPUAN",
      baptismStatus: "BELUM_DIBAPTIS",
      published: true,
      authorId: "web_qr_reg",
      registrationToken: validToken,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 15. Main Tab Theme Config (/app_config/main_theme)
test("Main tab theme config allows public read and admin-only updates/resets with size validation", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(2000);

  // Admin creates/updates /app_config/main_theme with custom base64 photo
  await assertSucceeds(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: "dGVzdF90aGVtZV9pbWFnZQ==",
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Guest and signed-in Jemaat CAN read /app_config/main_theme
  await assertSucceeds(guestDb.collection("app_config").doc("main_theme").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("main_theme").get());

  // Non-admin and Guest CANNOT modify or delete /app_config/main_theme
  await assertFails(
    aliceDb.collection("app_config").doc("main_theme").set({
      imageUrl: "https://example.com/hijack.jpg",
      imageBase64: null,
      updatedBy: JEMAAT_ALICE,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    guestDb.collection("app_config").doc("main_theme").set({
      imageUrl: "https://example.com/guest.jpg",
      imageBase64: null,
      updatedBy: "guest",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(adminDb.collection("app_config").doc("main_theme").delete());

  // Oversized imageBase64 (> 260000 chars) is rejected
  await assertFails(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: "t".repeat(260001),
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Admin CAN update theme tagline text (taglineMs, taglineEn) and rejects >120 chars
  await assertSucceeds(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: "dGVzdF90aGVtZV9pbWFnZQ==",
      taglineMs: "Bertumbuh Bersama Kristus",
      taglineEn: "Growing Together in Christ",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(450),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: null,
      taglineMs: "m".repeat(121),
      taglineEn: null,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: null,
      taglineMs: null,
      taglineEn: "e".repeat(121),
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(400),
    })
  );

  // Admin CAN enable/disable christmasMode boolean and invalid types are rejected
  await assertSucceeds(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: null,
      taglineMs: null,
      taglineEn: null,
      christmasMode: true,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(350),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: null,
      taglineMs: null,
      taglineEn: null,
      christmasMode: "yes",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(320),
    })
  );

  // Admin CAN reset theme back to default (null imageUrl, imageBase64, taglineMs, taglineEn, christmasMode=false)
  await assertSucceeds(
    adminDb.collection("app_config").doc("main_theme").set({
      imageUrl: null,
      imageBase64: null,
      taglineMs: null,
      taglineEn: null,
      christmasMode: false,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(300),
    })
  );
});

// 16. News Cover Presets (/news_cover_presets/{presetId})
test("News cover presets allow public read and admin-only CRUD with immutable code", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(2000);

  // Admin creates a custom news cover preset
  await assertSucceeds(
    adminDb.collection("news_cover_presets").doc("KRISMAS_2026").set({
      code: "KRISMAS_2026",
      labelMs: "Tema Krismas",
      labelEn: "Christmas Theme",
      fallbackPreset: "WORSHIP",
      imageUrl: null,
      imageBase64: "dGVzdF9wcmVzZXRfaW1hZ2U=",
      sortOrder: 3,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Guest and Jemaat CAN read/list presets
  await assertSucceeds(guestDb.collection("news_cover_presets").get());
  await assertSucceeds(aliceDb.collection("news_cover_presets").doc("KRISMAS_2026").get());

  // Non-admin & Guest CANNOT create, update, or delete presets
  await assertFails(
    aliceDb.collection("news_cover_presets").doc("FAKE_PRESET").set({
      code: "FAKE_PRESET",
      labelMs: "Palsu",
      labelEn: "Fake",
      fallbackPreset: "SANCTUARY",
      sortOrder: 4,
      updatedBy: JEMAAT_ALICE,
      updatedAt: ts,
    })
  );
  await assertFails(
    guestDb.collection("news_cover_presets").doc("KRISMAS_2026").delete()
  );

  // Admin CAN update preset labels, fallbackPreset, and image, but CANNOT mutate immutable code
  await assertSucceeds(
    adminDb.collection("news_cover_presets").doc("KRISMAS_2026").update({
      labelMs: "Sambutan Krismas",
      labelEn: "Christmas Celebration",
      fallbackPreset: "FELLOWSHIP",
      imageUrl: "https://example.com/christmas.jpg",
      imageBase64: null,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("news_cover_presets").doc("KRISMAS_2026").update({
      code: "RENAMED_CODE",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Admin CAN delete preset
  await assertSucceeds(
    adminDb.collection("news_cover_presets").doc("KRISMAS_2026").delete()
  );
});

// 17. Info Tab Sections & Lyrics/Entries (/info_sections/{sectionId}, /info_entries/{entryId})
test("Info sections and entries allow public read and admin-only validated CRUD", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(2000);

  // Admin creates Lyrics section
  await assertSucceeds(
    adminDb.collection("info_sections").doc("LYRICS").set({
      code: "LYRICS",
      titleMs: "Lirik Lagu",
      titleEn: "Lyrics",
      descriptionMs: "Koleksi lirik lagu pujian & penyembahan",
      descriptionEn: "Collection of praise & worship song lyrics",
      sortOrder: 0,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Guest and Jemaat CAN read/list info_sections
  await assertSucceeds(guestDb.collection("info_sections").get());
  await assertSucceeds(aliceDb.collection("info_sections").doc("LYRICS").get());

  // Non-admin & Guest CANNOT create, update, or delete info_sections
  await assertFails(
    aliceDb.collection("info_sections").doc("FAKE_INFO").set({
      code: "FAKE_INFO",
      titleMs: "Palsu",
      titleEn: "Fake",
      descriptionMs: "",
      descriptionEn: "",
      sortOrder: 1,
      updatedBy: JEMAAT_ALICE,
      updatedAt: ts,
    })
  );
  await assertFails(
    guestDb.collection("info_sections").doc("LYRICS").delete()
  );

  // Admin CAN update info section title, description & sortOrder, but CANNOT mutate immutable code
  await assertSucceeds(
    adminDb.collection("info_sections").doc("LYRICS").update({
      titleMs: "Lirik Lagu Pujian",
      titleEn: "Worship Lyrics",
      sortOrder: 3,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    adminDb.collection("info_sections").doc("LYRICS").update({
      code: "CHANGED",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(900),
    })
  );

  // Admin creates a manual lyric entry inside LYRICS section
  await assertSucceeds(
    adminDb.collection("info_entries").doc("lyric_001").set({
      sectionId: "LYRICS",
      title: "Tuhan Adalah Gembalaku",
      subtitle: "Key: G",
      content: "Tuhan adalah gembalaku\nTakkan kekurangan aku\nIa membaringkan aku di padang yang berumput hijau",
      pinned: true,
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Guest and Jemaat CAN read/list info_entries
  await assertSucceeds(guestDb.collection("info_entries").get());
  await assertSucceeds(aliceDb.collection("info_entries").doc("lyric_001").get());

  // Non-admin & Guest CANNOT create, update, reorder, or delete info_entries
  await assertFails(
    aliceDb.collection("info_entries").doc("lyric_fake").set({
      sectionId: "LYRICS",
      title: "Palsu",
      content: "Kandungan palsu",
      authorId: JEMAAT_ALICE,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("info_entries").doc("lyric_001").update({
      title: "Hijack",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    aliceDb.collection("info_entries").doc("lyric_001").update({
      sortOrder: 0,
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    guestDb.collection("info_entries").doc("lyric_001").delete()
  );

  // Admin CAN update lyric title/content/sortOrder, but CANNOT mutate createdAt, authorId, or sectionId
  await assertSucceeds(
    adminDb.collection("info_entries").doc("lyric_001").update({
      title: "Tuhan Gembalaku (Dikemas kini)",
      content: "Tuhan adalah gembalaku\nTakkan kekurangan aku.",
      pinned: false,
      sortOrder: 2,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    adminDb.collection("info_entries").doc("lyric_001").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject oversized content (> 12000 chars)
  await assertFails(
    adminDb.collection("info_entries").doc("lyric_too_long").set({
      sectionId: "LYRICS",
      title: "Terlalu Panjang",
      content: "a".repeat(12001),
      authorId: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin CAN delete entry and section
  await assertSucceeds(adminDb.collection("info_entries").doc("lyric_001").delete());
  await assertSucceeds(adminDb.collection("info_sections").doc("LYRICS").delete());
});

// 18. Info Tab Checklist Sections & Items (/info_sections with sectionType CHECKLIST + /info_checklist_items)
test("Info checklist sections and items allow public read and admin-only CRUD with check toggles", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(2000);

  // Admin atomically creates a CHECKLIST InfoSection + multiple ordered checklist items (Keep Notes style batch)
  const batch = adminDb.batch();
  batch.set(adminDb.collection("info_sections").doc("PERSIAPAN_IBADAH"), {
    code: "PERSIAPAN_IBADAH",
    titleMs: "Persiapan Ibadah",
    titleEn: "Service Prep",
    descriptionMs: "Senarai semak sebelum ibadah bermula",
    descriptionEn: "Checklist before worship begins",
    sectionType: "CHECKLIST",
    sortOrder: 2,
    updatedBy: ADMIN_UID,
    updatedAt: ts,
  });
  batch.set(adminDb.collection("info_checklist_items").doc("chk_001"), {
    sectionId: "PERSIAPAN_IBADAH",
    title: "Uji mikrofon dan audio",
    note: "Pasukan Multimedia",
    checked: false,
    sortOrder: 0,
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(adminDb.collection("info_checklist_items").doc("chk_002"), {
    sectionId: "PERSIAPAN_IBADAH",
    title: "Sediakan susunan kerusi",
    note: null,
    checked: true,
    sortOrder: 1,
    authorId: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Guest and Jemaat CAN read/list checklist items
  await assertSucceeds(guestDb.collection("info_checklist_items").get());
  await assertSucceeds(aliceDb.collection("info_checklist_items").doc("chk_001").get());

  // Non-admin and Guest CANNOT create, toggle, or delete checklist items
  await assertFails(
    aliceDb.collection("info_checklist_items").doc("chk_fake").set({
      sectionId: "PERSIAPAN_IBADAH",
      title: "Palsu",
      checked: false,
      sortOrder: 2,
      authorId: JEMAAT_ALICE,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("info_checklist_items").doc("chk_001").update({
      checked: true,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    guestDb.collection("info_checklist_items").doc("chk_001").delete()
  );

  // Admin CAN toggle checked and update title/note, but CANNOT mutate authorId or createdAt
  await assertSucceeds(
    adminDb.collection("info_checklist_items").doc("chk_001").update({
      checked: true,
      note: "Siap diuji",
      updatedAt: pastDate(700),
    })
  );
  await assertFails(
    adminDb.collection("info_checklist_items").doc("chk_001").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Admin CAN delete checklist items and section
  await assertSucceeds(adminDb.collection("info_checklist_items").doc("chk_001").delete());
  await assertSucceeds(adminDb.collection("info_checklist_items").doc("chk_002").delete());
  await assertSucceeds(adminDb.collection("info_sections").doc("PERSIAPAN_IBADAH").delete());
});

// 19. Reddit-style Community Discussions & Multi-layer Replies (/discussions/{discussionId}, /discussions/{discussionId}/replies/{replyId})
test("Discussions allow all signed-in users to create, multi-layer reply, edit/delete own chats, attach small compressed images, and share links", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(3000);

  // Guest CANNOT create a discussion post
  await assertFails(
    guestDb.collection("discussions").doc("disc_guest").set({
      title: "Perbincangan Tetamu",
      content: "Tidak sepatutnya dibenarkan.",
      authorId: "guest",
      authorName: "Guest",
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular signed-in user (Alice) CAN create a discussion post with a clickable link and compressed image
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").set({
      title: "Cadangan Aktiviti Belia Bulan Ini",
      content: "Shalom! Jom bincang aktiviti kita: https://sibtoburon.example/plan",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      imageBase64: "dGVzdF9jb21wcmVzc2VkX2ltYWdl",
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob CAN create an image-only discussion post (with title + compressed image, empty content)
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_002").set({
      title: "Poster Gotong-Royong Gereja",
      content: "",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      imageBase64: "dGVzdF9wb3N0ZXI=",
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in user CAN create a discussion post with long title (>160 chars), long content (>4000 chars), and large imageBase64 (>120000 chars)
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_unlimited").set({
      title: "T".repeat(220),
      content: "Kandungan panjang ".repeat(350),
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      imageBase64: "x".repeat(250000),
      fileChunkCount: 0,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("discussions").doc("disc_unlimited").delete());

  // Guest & signed-in users CAN read published discussions via filtered query; unfiltered query fails for non-bootstrapped
  await assertSucceeds(guestDb.collection("discussions").where("published", "==", true).get());
  await assertSucceeds(bobDb.collection("discussions").where("published", "==", true).get());
  await assertFails(bobDb.collection("discussions").get());

  // Author (Alice) CAN edit her own discussion post (setting edited: true); Bob CANNOT edit Alice's post
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").update({
      title: "Cadangan Aktiviti Belia Bulan Ini (Dikemas Kini)",
      content: "Lihat jadual terkini di https://sibtoburon.example/plan-v2",
      imageBase64: null,
      edited: true,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("discussions").doc("disc_001").update({
      title: "Hijack Perbincangan",
      content: "Diubah oleh Bob",
      edited: true,
      updatedAt: pastDate(1500),
    })
  );

  // Multi-layer reply chain: Layer 0 (Bob) -> Layer 1 (Alice) -> Layer 2 (Bob with compressed image)
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l0").set({
      discussionId: "disc_001",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "Setuju! Saya cadangkan gotong-royong Sabtu pagi.",
      edited: false,
      createdAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l1").set({
      discussionId: "disc_001",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      text: "Idea bagus Bob! Rujuk peta lokasi: https://maps.example/toburon",
      parentReplyId: "rep_l0",
      replyToAuthorName: "Bob Toburon",
      edited: false,
      createdAt: pastDate(1600),
      updatedAt: pastDate(1600),
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2").set({
      discussionId: "disc_001",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "Berikut gambar contoh lokasi:",
      imageBase64: "cmVwbHlfaW1hZ2VfY29tcHJlc3NlZA==",
      parentReplyId: "rep_l1",
      replyToAuthorName: "Alice Toburon",
      edited: false,
      createdAt: pastDate(1400),
      updatedAt: pastDate(1400),
    })
  );

  // Reject reply pointing to missing parentReplyId or Guest reply; ALLOW large reply text (>2000) and large reply image (>100000)
  await assertFails(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_bad_parent").set({
      discussionId: "disc_001",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      text: "Balasan yatim",
      parentReplyId: "non_existent_reply",
      edited: false,
      createdAt: pastDate(1200),
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_big_img").set({
      discussionId: "disc_001",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      text: "Balasan panjang ".repeat(200),
      imageBase64: "y".repeat(200000),
      fileChunkCount: 0,
      edited: false,
      createdAt: pastDate(1200),
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_big_img").delete()
  );
  await assertFails(
    guestDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_guest").set({
      discussionId: "disc_001",
      authorId: "guest",
      authorName: "Guest",
      text: "Tetamu tidak boleh membalas",
      edited: false,
      createdAt: pastDate(1200),
      updatedAt: pastDate(1200),
    })
  );

  // Bob CAN edit his own nested reply (rep_l2), Alice CANNOT edit Bob's reply
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2").update({
      text: "Lokasi dikemas kini (Sabtu jam 8 pagi).",
      imageBase64: "cmVwbHlfaW1hZ2VfY29tcHJlc3NlZA==",
      edited: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2").update({
      text: "Hijack balasan Bob",
      edited: true,
      updatedAt: pastDate(900),
    })
  );

  // Bob CANNOT delete Alice's reply while discussion exists; Alice CAN delete her own reply
  await assertFails(
    bobDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l1").delete()
  );

  // Bob can still edit rep_l2 even after its parentReplyId (rep_l1) was deleted
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2").update({
      text: "Balasan masih boleh diedit.",
      edited: true,
      updatedAt: pastDate(700),
    })
  );

  // Owner (Alice) CANNOT delete Bob's individual reply directly while discussion exists,
  // but CAN atomically delete her own discussion along with all remaining replies in a batch!
  await assertFails(
    aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2").delete()
  );
  const cleanupBatch = aliceDb.batch();
  cleanupBatch.delete(aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l0"));
  cleanupBatch.delete(aliceDb.collection("discussions").doc("disc_001").collection("replies").doc("rep_l2"));
  cleanupBatch.delete(aliceDb.collection("discussions").doc("disc_001"));
  await assertSucceeds(cleanupBatch.commit());

  // Bob CANNOT delete Admin or someone else's post, but Admin CAN delete Bob's post
  await assertFails(aliceDb.collection("discussions").doc("disc_002").delete());
  await assertSucceeds(adminDb.collection("discussions").doc("disc_002").delete());

  // Document attachment (PDF, DOCX, TXT) creation, reply attachment, clear-on-edit, and validation rejections
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_doc_pdf").set({
      title: "Minit Mesyuarat PDF",
      content: "",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      fileName: "Minit_Mesyuarat.pdf",
      fileMimeType: "application/pdf",
      fileSizeBytes: 20480,
      fileBase64: "gz:H4sIAAAAAAAA/ytJLS4BAA==",
      fileChunkCount: 0,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob & Alice can attach large inline/chunked DOCX / TXT replies (even > 20 MB original fileSizeBytes)
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_docx").set({
      discussionId: "disc_doc_pdf",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "",
      fileName: "Jadual_Tugasan.docx",
      fileMimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      fileSizeBytes: 15360,
      fileBase64: "dGVzdF9kb2N4",
      fileChunkCount: 0,
      edited: false,
      createdAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_txt").set({
      discussionId: "disc_doc_pdf",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      text: "Nota ringkas dalam fail teks.",
      fileName: "Nota_Ibadah.txt",
      fileMimeType: "text/plain",
      fileSizeBytes: 512,
      fileBase64: "Tm90YSBJa2xhcyBTaUIgVG9idXJvbg==",
      fileChunkCount: 0,
      parentReplyId: "rep_docx",
      replyToAuthorName: "Bob Toburon",
      edited: false,
      createdAt: pastDate(1600),
      updatedAt: pastDate(1600),
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_pptx").set({
      discussionId: "disc_doc_pdf",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "Slaid pembentangan khotbah minggu ini.",
      fileName: "Khotbah_Belia.pptx",
      fileMimeType: "application/vnd.openxmlformats-officedocument.presentationml.presentation",
      fileSizeBytes: 40960,
      fileBase64: "dGVzdF9wcHR4",
      fileChunkCount: 0,
      edited: false,
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Author can update text & clear file attachment (setting file fields to null and fileChunkCount: 0)
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_doc_pdf").update({
      title: "Minit Mesyuarat PDF (Dikemas Kini)",
      content: "Fail dikeluarkan dan diganti mesej ringkas.",
      fileName: null,
      fileMimeType: null,
      fileSizeBytes: null,
      fileBase64: null,
      fileChunkCount: 0,
      edited: true,
      updatedAt: pastDate(1200),
    })
  );

  // Reject unsupported MIME type (e.g. application/zip)
  await assertFails(
    bobDb.collection("discussions").doc("disc_bad_mime").set({
      title: "Fail ZIP Tidak Dibenarkan",
      content: "Ujian MIME",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      fileName: "arkib.zip",
      fileMimeType: "application/zip",
      fileSizeBytes: 1024,
      fileBase64: "UEsDBBQ=",
      fileChunkCount: 0,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allow large inline fileBase64 (> 450000) and large >10MB metadata, plus chunked attachments via file_chunks subcollection
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_big_file").set({
      title: "Fail Besar Tanpa Had",
      content: "",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      fileName: "fail_besar.pdf",
      fileMimeType: "application/pdf",
      fileSizeBytes: 25 * 1024 * 1024,
      fileBase64: "A".repeat(520000),
      fileChunkCount: 0,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_chunked_post").set({
      title: "Dokumen Berpecah Tanpa Had",
      content: "",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      fileName: "laporan_tahunan.pdf",
      fileMimeType: "application/pdf",
      fileSizeBytes: 30 * 1024 * 1024,
      fileChunkCount: 2,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("0").set({
      index: 0,
      data: "A".repeat(650000),
      authorId: JEMAAT_BOB,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("1").set({
      index: 1,
      data: "B".repeat(120000),
      authorId: JEMAAT_BOB,
      createdAt: ts,
    })
  );
  // Signed-in/Guest readers CAN read chunks of a published discussion; Alice CANNOT overwrite/forge Bob's chunks
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").get()
  );
  await assertSucceeds(
    guestDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("0").get()
  );
  await assertFails(
    aliceDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("2").set({
      index: 2,
      data: "FORGED",
      authorId: JEMAAT_ALICE,
      createdAt: ts,
    })
  );
  // Editing text on a chunked post preserves fileChunkCount & metadata
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_chunked_post").update({
      title: "Dokumen Berpecah (Disunting)",
      content: "Ringkasan ditambah.",
      imageBase64: null,
      fileName: "laporan_tahunan.pdf",
      fileMimeType: "application/pdf",
      fileSizeBytes: 30 * 1024 * 1024,
      fileBase64: null,
      fileChunkCount: 2,
      edited: true,
      updatedAt: pastDate(1100),
    })
  );

  // Large & chunked file attachment in reply + security boundary on reply file_chunks
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_big_file").set({
      discussionId: "disc_doc_pdf",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "",
      fileName: "terlalu_besar.txt",
      fileMimeType: "text/plain",
      fileSizeBytes: 18 * 1024 * 1024,
      fileChunkCount: 1,
      edited: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_big_file").collection("file_chunks").doc("0").set({
      index: 0,
      data: "C".repeat(450000),
      authorId: JEMAAT_BOB,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_big_file").collection("file_chunks").doc("1").set({
      index: 1,
      data: "FORGED",
      authorId: JEMAAT_ALICE,
      createdAt: pastDate(1000),
    })
  );

  // Clean up remaining doc test records including chunked posts/replies
  await assertSucceeds(bobDb.collection("discussions").doc("disc_big_file").delete());
  const chunkPostCleanup = bobDb.batch();
  chunkPostCleanup.delete(bobDb.collection("discussions").doc("disc_chunked_post"));
  chunkPostCleanup.delete(bobDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("0"));
  chunkPostCleanup.delete(bobDb.collection("discussions").doc("disc_chunked_post").collection("file_chunks").doc("1"));
  await assertSucceeds(chunkPostCleanup.commit());

  const docCleanup = aliceDb.batch();
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_docx"));
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_txt"));
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_pptx"));
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_big_file").collection("file_chunks").doc("0"));
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf").collection("replies").doc("rep_big_file"));
  docCleanup.delete(aliceDb.collection("discussions").doc("disc_doc_pdf"));
  await assertSucceeds(docCleanup.commit());
});

// 20. Discussions & Replies Atomic Love/Unlove (/users/{uid}/liked_discussions, /users/{uid}/liked_discussion_replies)
test("Discussions and replies enforce atomic likesCount updates, legacy compatibility, and anti-abuse Love rules", async () => {
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(8000);

  // Cannot create discussion post with spoofed non-zero likesCount
  await assertFails(
    aliceDb.collection("discussions").doc("disc_spoof_like").set({
      title: "Topik Spoof Like",
      content: "Cuba tipu jumlah like.",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      likesCount: 5,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create new discussion post with likesCount: 0 AND a legacy post without likesCount
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_love_01").set({
      title: "Perbincangan Dengan Love",
      content: "Sila tekan ikon Love jika setuju.",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      likesCount: 0,
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("discussions").doc("disc_love_legacy").set({
      title: "Perbincangan Lama Tanpa Medan likesCount",
      content: "Rekod lama sebelum ciri Love.",
      authorId: JEMAAT_ALICE,
      authorName: "Alice Toburon",
      edited: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create reply with likesCount: 0 AND legacy reply without likesCount
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_love_01").collection("replies").doc("rep_love_01").set({
      discussionId: "disc_love_01",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "Setuju sekali!",
      likesCount: 0,
      edited: false,
      createdAt: pastDate(7000),
      updatedAt: pastDate(7000),
    })
  );
  await assertSucceeds(
    bobDb.collection("discussions").doc("disc_love_01").collection("replies").doc("rep_love_legacy").set({
      discussionId: "disc_love_01",
      authorId: JEMAAT_BOB,
      authorName: "Bob Toburon",
      text: "Balasan lama tanpa likesCount.",
      edited: false,
      createdAt: pastDate(6500),
      updatedAt: pastDate(6500),
    })
  );

  // Standalone likesCount increment without creating user's like record fails
  await assertFails(
    bobDb.collection("discussions").doc("disc_love_01").update({
      likesCount: 1,
      updatedAt: pastDate(5000),
    })
  );

  // Unearned unlike fails when Bob hasn't liked disc_love_01
  await assertFails(
    bobDb.collection("discussions").doc("disc_love_01").update({
      likesCount: 0,
      updatedAt: pastDate(5000),
    })
  );

  // Guest cannot like discussion or write liked_discussions
  await assertFails(
    guestDb.collection("users").doc(JEMAAT_BOB).collection("liked_discussions").doc("disc_love_01").set({
      discussionId: "disc_love_01",
      createdAt: pastDate(5000),
    })
  );

  // Bob CANNOT write into Alice's liked_discussions
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussions").doc("disc_love_01").set({
      discussionId: "disc_love_01",
      createdAt: pastDate(5000),
    })
  );

  // Atomic batch Love (+1) by Bob on disc_love_01 succeeds
  const bobLikePost = bobDb.batch();
  const t1 = pastDate(4500);
  bobLikePost.set(
    bobDb.collection("users").doc(JEMAAT_BOB).collection("liked_discussions").doc("disc_love_01"),
    { discussionId: "disc_love_01", createdAt: t1 }
  );
  bobLikePost.update(bobDb.collection("discussions").doc("disc_love_01"), {
    likesCount: 1,
    updatedAt: t1,
  });
  await assertSucceeds(bobLikePost.commit());

  // Double-like by Bob fails (liked_discussions/disc_love_01 already exists)
  const bobDoubleLike = bobDb.batch();
  bobDoubleLike.set(
    bobDb.collection("users").doc(JEMAAT_BOB).collection("liked_discussions").doc("disc_love_01"),
    { discussionId: "disc_love_01", createdAt: pastDate(4000) }
  );
  bobDoubleLike.update(bobDb.collection("discussions").doc("disc_love_01"), {
    likesCount: 2,
    updatedAt: pastDate(4000),
  });
  await assertFails(bobDoubleLike.commit());

  // Alice CAN Love legacy discussion (missing likesCount treated as 0 -> 1)
  const aliceLikeLegacy = aliceDb.batch();
  const t2 = pastDate(3800);
  aliceLikeLegacy.set(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussions").doc("disc_love_legacy"),
    { discussionId: "disc_love_legacy", createdAt: t2 }
  );
  aliceLikeLegacy.update(aliceDb.collection("discussions").doc("disc_love_legacy"), {
    likesCount: 1,
    updatedAt: t2,
  });
  await assertSucceeds(aliceLikeLegacy.commit());

  // Author Alice CANNOT tamper with likesCount during a normal post edit
  await assertFails(
    aliceDb.collection("discussions").doc("disc_love_01").update({
      title: "Perbincangan Dengan Love (Diedit)",
      content: "Cuba ubah likesCount masa edit.",
      likesCount: 99,
      edited: true,
      updatedAt: pastDate(3500),
    })
  );

  // Alice CAN Unlove disc_love_01 ONLY after she liked it; cannot decrement Bob's like without her own
  const aliceFakeUnlike = aliceDb.batch();
  aliceFakeUnlike.delete(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussions").doc("disc_love_01")
  );
  aliceFakeUnlike.update(aliceDb.collection("discussions").doc("disc_love_01"), {
    likesCount: 0,
    updatedAt: pastDate(3400),
  });
  await assertFails(aliceFakeUnlike.commit());

  // Bob CAN atomically Unlove disc_love_01 (1 -> 0)
  const bobUnlikePost = bobDb.batch();
  bobUnlikePost.delete(
    bobDb.collection("users").doc(JEMAAT_BOB).collection("liked_discussions").doc("disc_love_01")
  );
  bobUnlikePost.update(bobDb.collection("discussions").doc("disc_love_01"), {
    likesCount: 0,
    updatedAt: pastDate(3200),
  });
  await assertSucceeds(bobUnlikePost.commit());

  // Atomic Love (+1) & Unlove (-1) on DiscussionReply (both normal and legacy)
  const compositeKey = "disc_love_01__rep_love_01";
  const aliceLikeReply = aliceDb.batch();
  const t3 = pastDate(2800);
  aliceLikeReply.set(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussion_replies").doc(compositeKey),
    { discussionId: "disc_love_01", replyId: "rep_love_01", createdAt: t3 }
  );
  aliceLikeReply.update(
    aliceDb.collection("discussions").doc("disc_love_01").collection("replies").doc("rep_love_01"),
    { likesCount: 1, updatedAt: t3 }
  );
  await assertSucceeds(aliceLikeReply.commit());

  // Mismatched composite key in liked_discussion_replies fails
  await assertFails(
    bobDb.collection("users").doc(JEMAAT_BOB).collection("liked_discussion_replies").doc("wrong_key_01").set({
      discussionId: "disc_love_01",
      replyId: "rep_love_01",
      createdAt: pastDate(2600),
    })
  );

  // Alice CAN Love legacy reply (missing likesCount -> 1)
  const legacyReplyKey = "disc_love_01__rep_love_legacy";
  const aliceLikeLegacyReply = aliceDb.batch();
  const t4 = pastDate(2400);
  aliceLikeLegacyReply.set(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussion_replies").doc(legacyReplyKey),
    { discussionId: "disc_love_01", replyId: "rep_love_legacy", createdAt: t4 }
  );
  aliceLikeLegacyReply.update(
    aliceDb.collection("discussions").doc("disc_love_01").collection("replies").doc("rep_love_legacy"),
    { likesCount: 1, updatedAt: t4 }
  );
  await assertSucceeds(aliceLikeLegacyReply.commit());

  // Alice CAN atomically Unlove rep_love_01 (1 -> 0)
  const aliceUnlikeReply = aliceDb.batch();
  aliceUnlikeReply.delete(
    aliceDb.collection("users").doc(JEMAAT_ALICE).collection("liked_discussion_replies").doc(compositeKey)
  );
  aliceUnlikeReply.update(
    aliceDb.collection("discussions").doc("disc_love_01").collection("replies").doc("rep_love_01"),
    { likesCount: 0, updatedAt: pastDate(2000) }
  );
  await assertSucceeds(aliceUnlikeReply.commit());
});

// 19. Discussions Push Notifications (Anyone receives; signed-in post/reply authors emit safely)
test("Discussions emit published notification_events readable by anyone while blocking spoofing", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate(2000);

  // Alice atomically creates a discussion post + DISCUSSION notification_event
  const postBatch = aliceDb.batch();
  postBatch.set(aliceDb.collection("discussions").doc("disc_push_01"), {
    title: "Jadual Doa Subuh Minggu Ini",
    content: "Mari sertai doa subuh bersama pada hari Sabtu.",
    authorId: JEMAAT_ALICE,
    authorName: "Alice",
    likesCount: 0,
    edited: false,
    published: true,
    createdAt: ts,
    updatedAt: ts,
  });
  postBatch.set(aliceDb.collection("notification_events").doc("notif_disc_post_01"), {
    title: "Perbincangan Baharu: Jadual Doa Subuh Minggu Ini",
    body: "Alice: Mari sertai doa subuh bersama pada hari Sabtu.",
    eventType: "DISCUSSION",
    targetId: "disc_push_01",
    topic: "sib_toburon_discussions",
    published: true,
    authorId: JEMAAT_ALICE,
    createdAt: ts,
  });
  await assertSucceeds(postBatch.commit());

  // Bob atomically replies to Alice's discussion + emits DISCUSSION notification_event with replyId
  const replyBatch = bobDb.batch();
  replyBatch.set(
    bobDb.collection("discussions").doc("disc_push_01").collection("replies").doc("rep_push_01"),
    {
      discussionId: "disc_push_01",
      authorId: JEMAAT_BOB,
      authorName: "Bob",
      text: "Puji Tuhan, saya akan hadir bersama keluarga!",
      likesCount: 0,
      edited: false,
      createdAt: ts,
      updatedAt: ts,
    }
  );
  replyBatch.set(bobDb.collection("notification_events").doc("notif_disc_reply_01"), {
    title: "Balasan Baharu: Jadual Doa Subuh Minggu Ini",
    body: "Bob: Puji Tuhan, saya akan hadir bersama keluarga!",
    eventType: "DISCUSSION",
    targetId: "disc_push_01",
    replyId: "rep_push_01",
    topic: "sib_toburon_discussions",
    published: true,
    authorId: JEMAAT_BOB,
    createdAt: ts,
  });
  await assertSucceeds(replyBatch.commit());

  // ANYONE (Guest, Alice, Bob, Admin) can receive published DISCUSSION notification events
  const guestSnap = await assertSucceeds(
    guestDb.collection("notification_events").where("published", "==", true).get()
  );
  const bobSnap = await assertSucceeds(
    bobDb.collection("notification_events").where("published", "==", true).get()
  );
  const adminSnap = await assertSucceeds(
    adminDb.collection("notification_events").where("published", "==", true).get()
  );
  const guestEventIds = new Set(guestSnap.docs.map((d) => d.id));
  assert.ok(guestEventIds.has("notif_disc_post_01"));
  assert.ok(guestEventIds.has("notif_disc_reply_01"));
  assert.equal(bobSnap.docs.length >= 2, true);
  assert.equal(adminSnap.docs.length >= 2, true);

  // Guest CANNOT create a DISCUSSION notification event
  await assertFails(
    guestDb.collection("notification_events").doc("notif_guest_spam").set({
      title: "Perbincangan Baharu: Spam",
      body: "Tetamu tidak dibenarkan mencipta notifikasi.",
      eventType: "DISCUSSION",
      targetId: "disc_push_01",
      topic: "sib_toburon_discussions",
      published: true,
      authorId: "guest_user",
      createdAt: ts,
    })
  );

  // Bob CANNOT emit a post-level DISCUSSION notification for Alice's discussion without his own replyId
  await assertFails(
    bobDb.collection("notification_events").doc("notif_bob_forge_post").set({
      title: "Notifikasi Palsu",
      body: "Bob cuba menumpang topik Alice tanpa balasan.",
      eventType: "DISCUSSION",
      targetId: "disc_push_01",
      topic: "sib_toburon_discussions",
      published: true,
      authorId: JEMAAT_BOB,
      createdAt: ts,
    })
  );

  // Bob CANNOT emit a DISCUSSION notification with a non-existent replyId
  await assertFails(
    bobDb.collection("notification_events").doc("notif_bob_fake_reply").set({
      title: "Balasan Palsu",
      body: "ID balasan tiada dalam pangkalan data.",
      eventType: "DISCUSSION",
      targetId: "disc_push_01",
      replyId: "rep_does_not_exist",
      topic: "sib_toburon_discussions",
      published: true,
      authorId: JEMAAT_BOB,
      createdAt: ts,
    })
  );

  // Alice CANNOT emit a DISCUSSION notification by referencing Bob's replyId
  await assertFails(
    aliceDb.collection("notification_events").doc("notif_alice_hijack_reply").set({
      title: "Balasan Palsu",
      body: "Alice cuba gunakan replyId milik Bob.",
      eventType: "DISCUSSION",
      targetId: "disc_push_01",
      replyId: "rep_push_01",
      topic: "sib_toburon_discussions",
      published: true,
      authorId: JEMAAT_ALICE,
      createdAt: ts,
    })
  );

  // Alice CANNOT spoof authorId = JEMAAT_BOB
  await assertFails(
    aliceDb.collection("notification_events").doc("notif_alice_spoof_uid").set({
      title: "Perbincangan Palsu",
      body: "Alice cuba menyamar sebagai Bob.",
      eventType: "DISCUSSION",
      targetId: "disc_push_01",
      topic: "sib_toburon_discussions",
      published: true,
      authorId: JEMAAT_BOB,
      createdAt: ts,
    })
  );

  // Non-admin CANNOT emit NEWS notification events even if targetId points to a discussion
  await assertFails(
    aliceDb.collection("notification_events").doc("notif_alice_fake_news").set({
      title: "Berita Palsu",
      body: "Bukan admin tidak boleh siar NEWS.",
      eventType: "NEWS",
      targetId: "disc_push_01",
      topic: "sib_toburon_news",
      published: true,
      authorId: JEMAAT_ALICE,
      createdAt: ts,
    })
  );
});

test("dev_installs enforces owner-write and bootstrapped owner-only global read/delete", async () => {
  const ts = pastDate(5000);
  const laterTs = pastDate(1000);
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB, { email: "bob@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "delegated@example.com", email_verified: true }).firestore();
  const spoofedDb = spoofedAdminContext().firestore();
  const ownerDb = adminContext().firestore();

  // Seed delegated admin doc
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Delegated Admin",
      roleTitle: "Secretary",
      addedBy: ADMIN_UID,
      createdAt: ts,
    });
  });

  const validInstall = {
    userId: JEMAAT_ALICE,
    userEmail: "alice@example.com",
    userName: "Alice",
    installSource: "DRIVE_APK",
    installerPackage: "com.google.android.packageinstaller",
    initiatingPackage: "com.google.android.apps.docs",
    appVersionName: "1.2.0",
    appVersionCode: 12,
    deviceModel: "Samsung SM-A556E",
    osVersion: "Android 15 (API 35)",
    firstInstallTimeMs: Date.now() - 86400000,
    sessionCount: 1,
    totalActiveSeconds: 0,
    lastSessionSeconds: 0,
    activeNow: true,
    lastScreen: "news",
    lastActiveAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated cannot read or write
  await assertFails(guestDb.collection("dev_installs").doc("dev_alice_01").set(validInstall));
  await assertFails(guestDb.collection("dev_installs").doc("dev_alice_01").get());

  // Invalid installSource or extra ghost field denied
  await assertFails(aliceDb.collection("dev_installs").doc("dev_alice_bad").set({ ...validInstall, installSource: "TORRENT" }));
  await assertFails(aliceDb.collection("dev_installs").doc("dev_alice_ghost").set({ ...validInstall, extra: "nope" }));
  await assertFails(bobDb.collection("dev_installs").doc("dev_alice_spoof").set(validInstall));

  // Owner (Alice) can create, read own, list own, and update activity
  await assertSucceeds(aliceDb.collection("dev_installs").doc("dev_alice_01").set(validInstall));
  await assertSucceeds(aliceDb.collection("dev_installs").doc("dev_alice_01").get());
  await assertSucceeds(aliceDb.collection("dev_installs").where("userId", "==", JEMAAT_ALICE).get());
  await assertSucceeds(
    aliceDb.collection("dev_installs").doc("dev_alice_01").update({
      sessionCount: 2,
      totalActiveSeconds: 180,
      lastSessionSeconds: 180,
      activeNow: false,
      lastScreen: "schedules",
      lastActiveAt: laterTs,
      updatedAt: laterTs,
    })
  );

  // Immutable userId & createdAt cannot change
  await assertFails(aliceDb.collection("dev_installs").doc("dev_alice_01").update({ userId: JEMAAT_BOB, updatedAt: laterTs }));
  await assertFails(aliceDb.collection("dev_installs").doc("dev_alice_01").update({ createdAt: laterTs, updatedAt: laterTs }));

  // Bob, delegated admin, and spoofed unverified raxxon47 CANNOT read/list all or delete Alice's install
  await assertFails(bobDb.collection("dev_installs").doc("dev_alice_01").get());
  await assertFails(bobDb.collection("dev_installs").get());
  await assertFails(delegatedDb.collection("dev_installs").doc("dev_alice_01").get());
  await assertFails(delegatedDb.collection("dev_installs").get());
  await assertFails(delegatedDb.collection("dev_installs").doc("dev_alice_01").delete());
  await assertFails(spoofedDb.collection("dev_installs").doc("dev_alice_01").get());
  await assertFails(spoofedDb.collection("dev_installs").get());
  await assertFails(aliceDb.collection("dev_installs").doc("dev_alice_01").delete());

  // Verified bootstrapped owner (raxxon47@gmail.com) CAN get, list all, and delete
  await assertSucceeds(ownerDb.collection("dev_installs").doc("dev_alice_01").get());
  await assertSucceeds(ownerDb.collection("dev_installs").get());
  await assertSucceeds(ownerDb.collection("dev_installs").doc("dev_alice_01").delete());
});

test("dev_installs supports write-only guest telemetry strictly on guest_<uuid> docs", async () => {
  const ts = pastDate(5000);
  const laterTs = pastDate(1000);
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const bobDb = testEnv.authenticatedContext(JEMAAT_BOB, { email: "bob@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "delegated@example.com", email_verified: true }).firestore();
  const ownerDb = adminContext().firestore();

  const guestDocId = "guest_abcdef1234567890abcd";
  const validGuestInstall = {
    userId: "guest",
    userName: "Guest",
    installSource: "GOOGLE_PLAY",
    installerPackage: "com.android.vending",
    appVersionName: "1.2.0",
    appVersionCode: 12,
    deviceModel: "Pixel 8",
    osVersion: "Android 15 (API 35)",
    firstInstallTimeMs: Date.now() - 86400000,
    sessionCount: 1,
    totalActiveSeconds: 0,
    lastSessionSeconds: 0,
    activeNow: true,
    lastScreen: "main",
    lastActiveAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };

  // Disallowed guest creates: email present, spoofed userId, non-guest docId, short suffix, non-zero counters
  await assertFails(
    guestDb.collection("dev_installs").doc("guest_bad_email_123456").set({
      ...validGuestInstall,
      userEmail: "spy@example.com",
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc("guest_bad_uid_12345678").set({
      ...validGuestInstall,
      userId: JEMAAT_ALICE,
    })
  );
  await assertFails(guestDb.collection("dev_installs").doc("dev_guest_1234567890").set(validGuestInstall));
  await assertFails(guestDb.collection("dev_installs").doc("guest_short").set(validGuestInstall));
  await assertFails(
    guestDb.collection("dev_installs").doc("guest_bad_cnt_12345678").set({
      ...validGuestInstall,
      sessionCount: 5,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc("guest_bad_sec_12345678").set({
      ...validGuestInstall,
      totalActiveSeconds: 100,
    })
  );

  // Valid write-only guest create and bounded monotonic update succeed
  await assertSucceeds(guestDb.collection("dev_installs").doc(guestDocId).set(validGuestInstall));
  await assertSucceeds(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      sessionCount: 2,
      totalActiveSeconds: 120,
      lastSessionSeconds: 120,
      activeNow: false,
      lastScreen: "pedoman",
      lastActiveAt: laterTs,
      updatedAt: laterTs,
    })
  );

  // Disallowed guest updates: decreasing counters, jumping >3600s, adding email, changing userId or createdAt
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      sessionCount: 1,
      updatedAt: laterTs,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      totalActiveSeconds: 60,
      updatedAt: laterTs,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      totalActiveSeconds: 5000,
      updatedAt: laterTs,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      userEmail: "guest@example.com",
      updatedAt: laterTs,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      userId: JEMAAT_BOB,
      updatedAt: laterTs,
    })
  );
  await assertFails(
    guestDb.collection("dev_installs").doc(guestDocId).update({
      createdAt: laterTs,
      updatedAt: laterTs,
    })
  );

  // Guests, normal users, and delegated admins CANNOT get, list, or delete guest telemetry
  await assertFails(guestDb.collection("dev_installs").doc(guestDocId).get());
  await assertFails(guestDb.collection("dev_installs").get());
  await assertFails(guestDb.collection("dev_installs").doc(guestDocId).delete());
  await assertFails(bobDb.collection("dev_installs").doc(guestDocId).get());
  await assertFails(delegatedDb.collection("dev_installs").doc(guestDocId).get());
  await assertFails(delegatedDb.collection("dev_installs").doc(guestDocId).delete());

  // Verified bootstrapped owner (raxxon47@gmail.com) CAN get, list, and delete guest records
  await assertSucceeds(ownerDb.collection("dev_installs").doc(guestDocId).get());
  await assertSucceeds(ownerDb.collection("dev_installs").get());
  await assertSucceeds(ownerDb.collection("dev_installs").doc(guestDocId).delete());
});

test("admin_audit_logs is append-only for admins and readable/deletable strictly by raxxon47@gmail.com", async () => {
  const ts = pastDate(5000);
  const futureTs = new Date(Date.now() + 60 * 60 * 1000);
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, { email: "alice@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "delegated@example.com", email_verified: true }).firestore();
  const spoofedDb = spoofedAdminContext().firestore();
  const ownerDb = adminContext().firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Delegated Admin",
      roleTitle: "Editor",
      addedBy: ADMIN_UID,
      createdAt: ts,
    });
  });

  const validLog = {
    actorUid: DELEGATED_ADMIN_UID,
    actorName: "Delegated Admin",
    actorEmail: "delegated@example.com",
    action: "CREATE",
    entityType: "NEWS",
    entityId: "news_123",
    entityTitle: "Warta Minggu Ini",
    details: "Published • Pinned",
    createdAt: ts,
  };

  // Non-admin cannot create audit logs
  await assertFails(aliceDb.collection("admin_audit_logs").doc("log_alice").set({ ...validLog, actorUid: JEMAAT_ALICE }));

  // Delegated admin can append own valid audit log
  await assertSucceeds(delegatedDb.collection("admin_audit_logs").doc("log_01").set(validLog));

  // Invalid action/entityType/future timestamp/spoofed actorUid denied
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_bad_act").set({ ...validLog, action: "DROP" }));
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_bad_ent").set({ ...validLog, entityType: "SYSTEM" }));
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_future").set({ ...validLog, createdAt: futureTs }));
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_spoof_actor").set({ ...validLog, actorUid: ADMIN_UID }));
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_ghost").set({ ...validLog, extra: true }));

  // Delegated admin and spoofed admin CANNOT read, list, update, or delete audit logs
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_01").get());
  await assertFails(delegatedDb.collection("admin_audit_logs").get());
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_01").update({ entityTitle: "Tampered" }));
  await assertFails(delegatedDb.collection("admin_audit_logs").doc("log_01").delete());
  await assertFails(spoofedDb.collection("admin_audit_logs").get());

  // Verified bootstrapped owner can read, list, and delete — but CANNOT update (append-only)
  await assertSucceeds(ownerDb.collection("admin_audit_logs").doc("log_01").get());
  await assertSucceeds(ownerDb.collection("admin_audit_logs").get());
  await assertFails(ownerDb.collection("admin_audit_logs").doc("log_01").update({ entityTitle: "Tampered" }));
  await assertSucceeds(ownerDb.collection("admin_audit_logs").doc("log_01").delete());
});

test("app_config/ui_theme is publicly readable by get and writable strictly by raxxon47@gmail.com", async () => {
  const ts = pastDate(5000);
  const laterTs = pastDate(1000);
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, { email: "alice@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "delegated@example.com", email_verified: true }).firestore();
  const spoofedDb = spoofedAdminContext().firestore();
  const ownerDb = adminContext().firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Delegated Admin",
      roleTitle: "Editor",
      addedBy: ADMIN_UID,
      createdAt: ts,
    });
  });

  const validTheme = {
    activeThemeId: "ocean_sapphire",
    activeThemeName: "Ocean Sapphire",
    enabled: true,
    lightPrimaryHex: "#0F4C81",
    lightSecondaryHex: "#C9822B",
    lightTertiaryHex: "#8C4A5F",
    lightBackgroundHex: "#F5F8FC",
    lightSurfaceHex: "#FFFFFF",
    darkPrimaryHex: "#7FB9F0",
    darkSecondaryHex: "#F2BC6B",
    darkTertiaryHex: "#E8A2B8",
    darkBackgroundHex: "#0D1520",
    darkSurfaceHex: "#142030",
    updatedBy: ADMIN_UID,
    updatedAt: ts,
  };

  // Unauthorized writes fail (guest, normal user, delegated admin, spoofed unverified owner)
  await assertFails(guestDb.collection("app_config").doc("ui_theme").set(validTheme));
  await assertFails(aliceDb.collection("app_config").doc("ui_theme").set({ ...validTheme, updatedBy: JEMAAT_ALICE }));
  await assertFails(delegatedDb.collection("app_config").doc("ui_theme").set({ ...validTheme, updatedBy: DELEGATED_ADMIN_UID }));
  await assertFails(spoofedDb.collection("app_config").doc("ui_theme").set({ ...validTheme, updatedBy: "spoof_uid" }));

  // Invalid hex color values and ghost fields rejected even for owner
  await assertFails(ownerDb.collection("app_config").doc("ui_theme").set({ ...validTheme, lightPrimaryHex: "blue" }));
  await assertFails(ownerDb.collection("app_config").doc("ui_theme").set({ ...validTheme, darkSurfaceHex: "#12345" }));
  await assertFails(ownerDb.collection("app_config").doc("ui_theme").set({ ...validTheme, extraField: true }));
  await assertFails(ownerDb.collection("app_config").doc("ui_theme").set({ ...validTheme, updatedBy: JEMAAT_ALICE }));

  // Verified owner creates & updates valid 15-key global theme config
  await assertSucceeds(ownerDb.collection("app_config").doc("ui_theme").set(validTheme));
  await assertSucceeds(ownerDb.collection("app_config").doc("ui_theme").update({
    activeThemeName: "Ocean Sapphire v2",
    enabled: false,
    updatedAt: laterTs,
  }));

  // Anyone (including guest & signed-in user) can get ui_theme; list & delete are denied
  await assertSucceeds(guestDb.collection("app_config").doc("ui_theme").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("ui_theme").get());
  await assertFails(guestDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(ownerDb.collection("app_config").doc("ui_theme").delete());
});

test("ui_theme_presets allows CRUD strictly for verified raxxon47@gmail.com with immutable createdAt", async () => {
  const ts = pastDate(5000);
  const laterTs = pastDate(1000);
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(JEMAAT_ALICE, { email: "alice@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "delegated@example.com", email_verified: true }).firestore();
  const spoofedDb = spoofedAdminContext().firestore();
  const ownerDb = adminContext().firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(DELEGATED_ADMIN_UID).set({
      displayName: "Delegated Admin",
      roleTitle: "Editor",
      addedBy: ADMIN_UID,
      createdAt: ts,
    });
  });

  const validPreset = {
    name: "Royal Indigo",
    lightPrimaryHex: "#2F3E8E",
    lightSecondaryHex: "#C7832A",
    lightTertiaryHex: "#9A4260",
    lightBackgroundHex: "#F7F7FC",
    lightSurfaceHex: "#FFFFFF",
    darkPrimaryHex: "#9AA8F8",
    darkSecondaryHex: "#F2C06F",
    darkTertiaryHex: "#EE9EB8",
    darkBackgroundHex: "#101222",
    darkSurfaceHex: "#191C31",
    updatedBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthorized creates rejected
  await assertFails(guestDb.collection("ui_theme_presets").doc("preset_1").set(validPreset));
  await assertFails(aliceDb.collection("ui_theme_presets").doc("preset_1").set({ ...validPreset, updatedBy: JEMAAT_ALICE }));
  await assertFails(delegatedDb.collection("ui_theme_presets").doc("preset_1").set({ ...validPreset, updatedBy: DELEGATED_ADMIN_UID }));
  await assertFails(spoofedDb.collection("ui_theme_presets").doc("preset_1").set({ ...validPreset, updatedBy: "spoof_uid" }));

  // Owner validation failures (invalid hex, extra field)
  await assertFails(ownerDb.collection("ui_theme_presets").doc("preset_bad").set({ ...validPreset, lightBackgroundHex: "#ZZZZZZ" }));
  await assertFails(ownerDb.collection("ui_theme_presets").doc("preset_ghost").set({ ...validPreset, notes: "nope" }));

  // Owner creates, gets, and lists preset
  await assertSucceeds(ownerDb.collection("ui_theme_presets").doc("preset_1").set(validPreset));
  await assertSucceeds(ownerDb.collection("ui_theme_presets").doc("preset_1").get());
  await assertSucceeds(ownerDb.collection("ui_theme_presets").get());

  // Non-owners cannot get, list, update, or delete
  await assertFails(guestDb.collection("ui_theme_presets").doc("preset_1").get());
  await assertFails(guestDb.collection("ui_theme_presets").get());
  await assertFails(aliceDb.collection("ui_theme_presets").doc("preset_1").get());
  await assertFails(delegatedDb.collection("ui_theme_presets").doc("preset_1").get());
  await assertFails(delegatedDb.collection("ui_theme_presets").get());
  await assertFails(delegatedDb.collection("ui_theme_presets").doc("preset_1").delete());
  await assertFails(spoofedDb.collection("ui_theme_presets").get());

  // Owner update enforces immutable createdAt and valid hex
  await assertFails(ownerDb.collection("ui_theme_presets").doc("preset_1").update({
    createdAt: laterTs,
    updatedAt: laterTs,
  }));
  await assertFails(ownerDb.collection("ui_theme_presets").doc("preset_1").update({
    lightPrimaryHex: "not-a-hex",
    updatedAt: laterTs,
  }));
  await assertSucceeds(ownerDb.collection("ui_theme_presets").doc("preset_1").update({
    name: "Royal Indigo Updated",
    lightPrimaryHex: "#26337A",
    updatedAt: laterTs,
  }));

  // Owner deletes preset
  await assertSucceeds(ownerDb.collection("ui_theme_presets").doc("preset_1").delete());
});


