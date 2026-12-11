const { test, describe, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const crypto = require("node:crypto");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require(require.resolve("@firebase/rules-unit-testing", {
  paths: [process.cwd(), "/usr/local/lib/node_modules"],
}));
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  query,
  where,
  serverTimestamp,
  increment,
  writeBatch,
} = require(require.resolve("firebase/firestore", {
  paths: [
    process.cwd(),
    "/usr/local/lib/node_modules",
    "/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules",
  ],
}));

const PROJECT_ID = "krishak-sathi-forum-test";
const DATABASE_ID = "ai-studio-android-krishaks-f9a2a619-ec4e-4def-80a4-85ff2b225a77";
const ADMIN_EMAIL = "sarkarsuman94473@gmail.com";

let testEnv;

before(async () => {
  const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host,
      port: Number(portStr),
      databaseId: DATABASE_ID,
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function farmerDb(uid = "farmer_alice") {
  return testEnv.authenticatedContext(uid, { email: `${uid}@example.com`, email_verified: true }).firestore();
}

function adminDb() {
  return testEnv.authenticatedContext("admin_suman", { email: ADMIN_EMAIL, email_verified: true }).firestore();
}

function validPostPayload(authorId = "farmer_alice") {
  return {
    authorId,
    authorName: "Ramesh Mandal",
    authorRole: "FARMER",
    title: "Early blight management on Tomato leaves",
    content: "Noticing concentric dark rings on lower tomato leaves after morning fog. Should I use copper oxychloride or neem oil first?",
    topic: "PEST_DISEASE",
    cropId: "tomato",
    cropName: "Tomato",
    likesCount: 0,
    commentsCount: 0,
    reportCount: 0,
    moderationStatus: "APPROVED",
    pinned: false,
    moderationReason: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

describe("Krishak Sathi Community Forum Security Rules", () => {
  test("Unauthenticated users are denied all read/write on forum collections", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDocs(collection(anon, "forum_posts")));
    await assertFails(setDoc(doc(anon, "forum_posts", "post_1"), validPostPayload("anon")));
    await assertFails(getDoc(doc(anon, "forum_user_moderation", "farmer_alice")));
  });

  test("Signed-in farmer can create, query visible posts, like, comment, and edit own post", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_1"), validPostPayload("farmer_alice")));

    // Aligned query matching rules (APPROVED + FLAGGED)
    await assertSucceeds(
      getDocs(query(collection(bob, "forum_posts"), where("moderationStatus", "in", ["APPROVED", "FLAGGED"])))
    );

    // Bob likes Alice's post and increments likesCount by +1
    await assertSucceeds(
      setDoc(doc(bob, "forum_posts/post_1/likes", "farmer_bob"), {
        userId: "farmer_bob",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(bob, "forum_posts", "post_1"), {
        likesCount: increment(1),
        updatedAt: serverTimestamp(),
      })
    );

    // Bob comments on Alice's post
    await assertSucceeds(
      setDoc(doc(bob, "forum_posts/post_1/comments", "cmt_1"), {
        postId: "post_1",
        authorId: "farmer_bob",
        authorName: "Bikash Roy",
        authorRole: "FARMER",
        content: "Remove lower infected leaves and spray copper oxychloride 3g/L.",
        moderationStatus: "APPROVED",
        reportCount: 0,
        moderationReason: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(bob, "forum_posts", "post_1"), {
        commentsCount: increment(1),
        updatedAt: serverTimestamp(),
      })
    );

    // Alice can edit her own post title/content/topic/crop
    await assertSucceeds(
      updateDoc(doc(alice, "forum_posts", "post_1"), {
        title: "Updated: Early blight management on Tomato",
        updatedAt: serverTimestamp(),
      })
    );
  });

  test("Cross-user edit/delete and arbitrary counter/pin tampering are rejected", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_1"), validPostPayload("farmer_alice")));

    // Bob cannot edit Alice's title/content or pin the post or delete Alice's post
    await assertFails(updateDoc(doc(bob, "forum_posts", "post_1"), { title: "Hacked", updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(bob, "forum_posts", "post_1"), { pinned: true, updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(bob, "forum_posts", "post_1"), { likesCount: 999, updatedAt: serverTimestamp() }));
    await assertFails(deleteDoc(doc(bob, "forum_posts", "post_1")));
  });

  test("Email spoofing (unverified admin email token) is rejected from admin actions", async () => {
    const spoofed = testEnv.authenticatedContext("attacker", { email: ADMIN_EMAIL, email_verified: false }).firestore();
    const alice = farmerDb("farmer_alice");
    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_1"), validPostPayload("farmer_alice")));

    await assertFails(
      updateDoc(doc(spoofed, "forum_posts", "post_1"), {
        pinned: true,
        moderationStatus: "HIDDEN",
        moderationReason: "Spoofed",
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(
      setDoc(doc(spoofed, "forum_user_moderation", "farmer_alice"), {
        userId: "farmer_alice",
        userName: "Ramesh Mandal",
        status: "BANNED",
        warningCount: 3,
        moderationReason: "Spoofed",
        mutedUntilMillis: 0,
        updatedByAdmin: "attacker",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
  });

  test("Reports and Admin moderation (hide post, warn/mute/ban user, enforce mute block)", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();

    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_1"), validPostPayload("farmer_alice")));

    // Bob reports Alice's post
    await assertSucceeds(
      setDoc(doc(bob, "forum_reports", "rep_1"), {
        targetType: "POST",
        postId: "post_1",
        commentId: "",
        targetAuthorId: "farmer_alice",
        targetAuthorName: "Ramesh Mandal",
        targetPreview: "Early blight management...",
        reporterId: "farmer_bob",
        reporterName: "Bikash Roy",
        reason: "SPAM",
        details: "Promotional link inside",
        status: "PENDING",
        adminActionNote: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Bob cannot self-resolve reports
    await assertFails(updateDoc(doc(bob, "forum_reports", "rep_1"), { status: "RESOLVED", updatedAt: serverTimestamp() }));

    // Verified Admin hides the post, resolves the report, and mutes Alice
    await assertSucceeds(
      updateDoc(doc(admin, "forum_posts", "post_1"), {
        moderationStatus: "HIDDEN",
        moderationReason: "Removed promotional content",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(admin, "forum_reports", "rep_1"), {
        status: "RESOLVED",
        adminActionNote: "Post hidden and author muted 7 days",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(admin, "forum_user_moderation", "farmer_alice"), {
        userId: "farmer_alice",
        userName: "Ramesh Mandal",
        status: "MUTED",
        warningCount: 1,
        moderationReason: "Repeated promotional links",
        mutedUntilMillis: Date.now() + 7 * 86400000,
        updatedByAdmin: "admin_suman",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Bob cannot read Alice's hidden post directly
    await assertFails(getDoc(doc(bob, "forum_posts", "post_1")));

    // Muted Alice cannot create a new post or comment!
    await assertFails(setDoc(doc(alice, "forum_posts", "post_2"), validPostPayload("farmer_alice")));
    await assertFails(
      setDoc(doc(alice, "forum_posts/post_1/comments", "cmt_muted"), {
        postId: "post_1",
        authorId: "farmer_alice",
        authorName: "Ramesh Mandal",
        authorRole: "FARMER",
        content: "Trying to bypass mute",
        moderationStatus: "APPROVED",
        reportCount: 0,
        moderationReason: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Alice can read her own moderation notice, Bob cannot read Alice's moderation doc
    await assertSucceeds(getDoc(doc(alice, "forum_user_moderation", "farmer_alice")));
    await assertFails(getDoc(doc(bob, "forum_user_moderation", "farmer_alice")));

    // Admin restores Alice to ACTIVE -> Alice can post again
    await assertSucceeds(
      updateDoc(doc(admin, "forum_user_moderation", "farmer_alice"), {
        status: "ACTIVE",
        mutedUntilMillis: 0,
        moderationReason: "Appeal accepted",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_2"), validPostPayload("farmer_alice")));
  });
});

function validSchemePayload(overrides = {}) {
  return {
    govLevel: "WEST_BENGAL",
    category: "WEST_BENGAL_SCHEMES",
    extraCategories: ["FINANCIAL_ASSISTANCE"],
    farmerTypes: ["SMALL_MARGINAL", "TENANT_FARMER"],
    activityFocus: "FIELD_CROPS",
    northBengalPriority: 98,
    discontinued: false,
    applicationStatus: "OPEN",
    officialUrl: "https://krishakbandhu.wb.gov.in/",
    officialSourceUrl: "https://wb.gov.in/government-schemes.aspx",
    lastVerifiedDate: "2026-11-17",
    nameEn: "Krishak Bandhu (Natun)",
    nameBn: "কৃষকবন্ধু (নতুন) প্রকল্প",
    nameHi: "कृषक बंधु (नया) योजना",
    departmentEn: "Department of Agriculture, Govt of West Bengal",
    departmentBn: "কৃষি দপ্তর, পশ্চিমবঙ্গ সরকার",
    departmentHi: "कृषि विभाग, पश्चिम बंगाल सरकार",
    shortDescEn: "Annual financial assistance and life cover support for West Bengal farmers.",
    shortDescBn: "পশ্চিমবঙ্গের কৃষকদের বার্ষিক আর্থিক সহায়তা ও জীবন বিমা সুবিধা।",
    shortDescHi: "पश्चिम बंगाल के किसानों के लिए वार्षिक वित्तीय सहायता एवं बीमा।",
    updatedByAdmin: "admin_suman",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

describe("Krishak Sathi Government Schemes Security Rules", () => {
  test("Unauthenticated users cannot read or write government_schemes", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDocs(collection(anon, "government_schemes")));
    await assertFails(setDoc(doc(anon, "government_schemes", "kb_wb"), validSchemePayload()));
  });

  test("Signed-in farmers can read schemes but cannot create, update, or delete", async () => {
    const admin = adminDb();
    const farmer = farmerDb("farmer_alice");

    await assertSucceeds(setDoc(doc(admin, "government_schemes", "kb_wb"), validSchemePayload()));

    await assertSucceeds(getDoc(doc(farmer, "government_schemes", "kb_wb")));
    await assertSucceeds(getDocs(collection(farmer, "government_schemes")));

    await assertFails(setDoc(doc(farmer, "government_schemes", "farmer_fake"), validSchemePayload()));
    await assertFails(updateDoc(doc(farmer, "government_schemes", "kb_wb"), {
      officialUrl: "https://example.org/phish",
      updatedAt: serverTimestamp(),
    }));
    await assertFails(deleteDoc(doc(farmer, "government_schemes", "kb_wb")));
  });

  test("Spoofed unverified admin token cannot manage government_schemes", async () => {
    const spoofed = testEnv.authenticatedContext("attacker", { email: ADMIN_EMAIL, email_verified: false }).firestore();
    await assertFails(setDoc(doc(spoofed, "government_schemes", "spoof_scheme"), validSchemePayload()));
  });

  test("Admin must provide valid HTTPS URLs and valid category; can update status and delete", async () => {
    const admin = adminDb();

    // Non-HTTPS URL rejected
    await assertFails(setDoc(doc(admin, "government_schemes", "bad_url"), validSchemePayload({
      officialUrl: "http://krishakbandhu.wb.gov.in/",
    })));

    // Unknown category rejected
    await assertFails(setDoc(doc(admin, "government_schemes", "bad_cat"), validSchemePayload({
      category: "INVALID_CATEGORY",
    })));

    // Valid create, update, and delete succeed
    await assertSucceeds(setDoc(doc(admin, "government_schemes", "kb_wb"), validSchemePayload()));
    await assertSucceeds(updateDoc(doc(admin, "government_schemes", "kb_wb"), {
      applicationStatus: "DISCONTINUED",
      discontinued: true,
      lastVerifiedDate: "2026-11-18",
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(deleteDoc(doc(admin, "government_schemes", "kb_wb")));
  });
});

function validAiConfigPayload(overrides = {}) {
  return {
    primaryProvider: "GEMINI",
    backupProviderEnabled: true,
    geminiModelName: "gemini-3.8-flash",
    openAiModelName: "gpt-4o-mini",
    openAiProxyUrl: "https://us-central1-krishaksathi.cloudfunctions.net/openaiProxy",
    timeoutMs: 35000,
    maxRetriesPerProvider: 1,
    rateLimitPerMinute: 8,
    dailyQuotaPerUser: 80,
    enableRagCitations: true,
    enableWeatherContext: true,
    updatedByAdmin: ADMIN_EMAIL,
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validKnowledgeDocPayload(overrides = {}) {
  return {
    titleEn: "ICAR Potato Late Blight Advisory",
    titleBn: "আলু নাবি ধসা পরামর্শ",
    titleHi: "आलू झुलसा सलाह",
    institution: "ICAR-CPRI",
    sourceUrl: "https://cpri.icar.gov.in/",
    publicationDate: "2026-11-17",
    verifiedDate: "2026-11-17",
    category: "CROP_PROTECTION",
    applicableCropIdsCsv: "potato",
    regionTag: "West Bengal",
    keywordsCsv: "potato,blight",
    summaryEn: "Use disease-free seed tubers and preventive field sanitation before chemical control.",
    summaryBn: "রোগমুক্ত বীজ ও পরিষ্কার ক্ষেত বজায় রাখুন।",
    summaryHi: "रोगमुक्त बीज कंद का उपयोग करें।",
    isActive: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

describe("Krishak Sathi AI Intelligence Security Rules", () => {
  test("Only verified admin can configure AI providers, HTTPS proxy, and zero secrets allowed in config", async () => {
    const admin = adminDb();
    const farmer = farmerDb("farmer_alice");
    const anon = testEnv.unauthenticatedContext().firestore();

    // Unauthenticated cannot read or write
    await assertFails(getDoc(doc(anon, "ai_admin_config", "active")));
    await assertFails(setDoc(doc(anon, "ai_admin_config", "active"), validAiConfigPayload()));

    // Non-admin farmer cannot write AI config
    await assertFails(setDoc(doc(farmer, "ai_admin_config", "active"), validAiConfigPayload()));

    // Admin cannot accidentally store raw API key fields or non-HTTPS URLs
    await assertFails(setDoc(doc(admin, "ai_admin_config", "active"), validAiConfigPayload({
      openAiApiKey: "sk-proj-forbidden",
    })));
    await assertFails(setDoc(doc(admin, "ai_admin_config", "active"), validAiConfigPayload({
      openAiProxyUrl: "http://insecure.example.com/proxy",
    })));

    // Reject invalid budget or alert percentage bounds
    await assertFails(setDoc(doc(admin, "ai_admin_config", "active"), validAiConfigPayload({
      budgetAlertPercent: 5,
    })));
    await assertFails(setDoc(doc(admin, "ai_admin_config", "active"), validAiConfigPayload({
      monthlyBudgetUsd: -1,
    })));

    // Valid Admin write with free-first fallback, budget, and cache config succeeds
    await assertSucceeds(setDoc(doc(admin, "ai_admin_config", "active"), validAiConfigPayload({
      fallbackGeminiModelName: "gemini-3.5-flash-lite",
      fallbackTimeoutMs: 35000,
      monthlyBudgetUsd: 5.0,
      budgetAlertPercent: 80,
      enableResponseCache: true,
    })));
    await assertSucceeds(getDoc(doc(farmer, "ai_admin_config", "active")));
  });

  test("Only verified admin can manage ai_knowledge_docs and must use HTTPS links", async () => {
    const admin = adminDb();
    const farmer = farmerDb("farmer_alice");

    await assertFails(setDoc(doc(farmer, "ai_knowledge_docs", "doc_1"), validKnowledgeDocPayload()));
    await assertFails(setDoc(doc(admin, "ai_knowledge_docs", "doc_bad"), validKnowledgeDocPayload({
      sourceUrl: "http://cpri.icar.gov.in/",
    })));

    await assertSucceeds(setDoc(doc(admin, "ai_knowledge_docs", "doc_1"), validKnowledgeDocPayload()));
    await assertSucceeds(getDoc(doc(farmer, "ai_knowledge_docs", "doc_1")));
    await assertSucceeds(deleteDoc(doc(admin, "ai_knowledge_docs", "doc_1")));
  });

  test("Telemetry logs enforce per-user isolation, immutability, and forbid storing raw user prompts", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();

    const validTelemetry = {
      userId: "farmer_alice",
      assistantMode: "FARMER_AI",
      cropId: "rice_paddy",
      providerUsed: "GEMINI",
      modelUsed: "gemini-3.8-flash",
      fallbackUsed: false,
      success: true,
      errorCode: "NONE",
      errorSummary: "",
      latencyMs: 620,
      estimatedTokens: 310,
      estimatedCostUsd: 0.0001,
      createdAt: serverTimestamp(),
    };

    // Reject telemetry with raw prompt field
    await assertFails(setDoc(doc(alice, "ai_telemetry_logs", "t_leak"), {
      ...validTelemetry,
      prompt: "private farmer question",
    }));

    // Cannot spoof another userId
    await assertFails(setDoc(doc(bob, "ai_telemetry_logs", "t_spoof"), validTelemetry));

    // Owner writes valid metric; Bob cannot read Alice's telemetry; Admin can read
    await assertSucceeds(setDoc(doc(alice, "ai_telemetry_logs", "t_1"), validTelemetry));
    await assertSucceeds(getDoc(doc(alice, "ai_telemetry_logs", "t_1")));
    await assertFails(getDoc(doc(bob, "ai_telemetry_logs", "t_1")));
    await assertSucceeds(getDoc(doc(admin, "ai_telemetry_logs", "t_1")));

    // Telemetry is immutable for farmers
    await assertFails(updateDoc(doc(alice, "ai_telemetry_logs", "t_1"), { success: false }));
  });

  test("AI helpfulness feedback enforces user ownership and admin-only review transitions", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();

    const validFeedback = {
      userId: "farmer_alice",
      assistantMode: "PLANT_PROBLEM",
      cropId: "potato",
      providerUsed: "OPENAI",
      helpful: true,
      messagePreview: "Safe early preventive actions for blight.",
      farmerNote: "",
      reviewStatus: "OPEN",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertSucceeds(setDoc(doc(alice, "ai_feedback", "fb_1"), validFeedback));
    await assertFails(getDoc(doc(bob, "ai_feedback", "fb_1")));
    await assertFails(updateDoc(doc(alice, "ai_feedback", "fb_1"), {
      reviewStatus: "REVIEWED",
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(admin, "ai_feedback", "fb_1"), {
      reviewStatus: "REVIEWED",
      updatedAt: serverTimestamp(),
    }));
  });

  test("users/{userId}/soilReports enforces owner isolation, nullable optional lab params, bounds, and immutable createdAt", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const validSoilReport = {
      plotName: "Matigara Tea Block A",
      cropId: "tea",
      soilType: "Acidic Alluvial",
      ph: 5.0,
      ecDsM: 0.42,
      organicCarbonPct: 0.85,
      nitrogenKgHa: null,
      phosphorusKgHa: null,
      potassiumKgHa: null,
      sulphurPpm: null,
      zincPpm: null,
      boronPpm: null,
      ironPpm: null,
      labName: "Siliguri Soil Lab",
      reportDate: "2026-12-08",
      interpretationSummary: "pH 5.0 [OPTIMAL] — Nitrogen/P/K marked NOT_TESTED.",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "users", "farmer_alice", "soilReports", "soil_1"), validSoilReport));
    await assertFails(setDoc(doc(bob, "users", "farmer_alice", "soilReports", "soil_1"), validSoilReport));
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_bad_ph"), {
      ...validSoilReport,
      ph: 20.0,
    }));
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_ghost_id"), {
      ...validSoilReport,
      id: "soil_ghost_id",
    }));

    await assertSucceeds(setDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_1"), validSoilReport));
    await assertSucceeds(getDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_1")));
    await assertSucceeds(getDocs(collection(alice, "users", "farmer_alice", "soilReports")));
    await assertFails(getDoc(doc(bob, "users", "farmer_alice", "soilReports", "soil_1")));

    await assertSucceeds(updateDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_1"), {
      nitrogenKgHa: 240.0,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_1"), {
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(deleteDoc(doc(bob, "users", "farmer_alice", "soilReports", "soil_1")));
    await assertSucceeds(deleteDoc(doc(alice, "users", "farmer_alice", "soilReports", "soil_1")));
  });
});

describe("Krishak Sathi SEO & Discovery Security Rules", () => {
  test("Public/farmers can read PUBLISHED seo_articles, while AI_DRAFT_PENDING_REVIEW and writes are admin-only", async () => {
    const admin = adminDb();
    const alice = farmerDb("farmer_alice");
    const anon = testEnv.unauthenticatedContext().firestore();

    const baseArticle = {
      slug: "rice",
      category: "CROP_GUIDE",
      cropId: "rice",
      status: "PUBLISHED",
      titleEn: "Rice Cultivation Guide",
      titleBn: "ধান চাষ গাইড",
      titleHi: "धान की खेती गाइड",
      summaryEn: "ICAR & BCKV verified paddy cultivation & IPM guide.",
      summaryBn: "ধান চাষের নির্ভরযোগ্য গাইড।",
      summaryHi: "धान खेती की गाइड।",
      sourceName: "ICAR - NRRI",
      sourceUrl: "https://icar-nrri.in/",
      canonicalUrl: "https://ais-pre-2x4wg44pdpamhvdlijirfv-948907126237.asia-southeast1.run.app/crops/rice.html",
      lastUpdatedDate: "2026-11-18",
      isAiAssisted: false,
      reviewedBy: "agri_editorial",
      updatedAt: serverTimestamp(),
    };

    // Farmers cannot write SEO articles
    await assertFails(setDoc(doc(alice, "seo_articles", "art_rice"), baseArticle));

    // Admin can write PUBLISHED & AI_DRAFT_PENDING_REVIEW articles
    await assertSucceeds(setDoc(doc(admin, "seo_articles", "art_rice"), baseArticle));
    await assertSucceeds(setDoc(doc(admin, "seo_articles", "art_draft"), {
      ...baseArticle,
      slug: "draft-guide",
      status: "AI_DRAFT_PENDING_REVIEW",
      isAiAssisted: true,
    }));

    // Unauthenticated & signed-in farmers can read PUBLISHED, but NOT unpublished drafts
    await assertSucceeds(getDoc(doc(anon, "seo_articles", "art_rice")));
    await assertSucceeds(getDoc(doc(alice, "seo_articles", "art_rice")));
    await assertFails(getDoc(doc(anon, "seo_articles", "art_draft")));
    await assertFails(getDoc(doc(alice, "seo_articles", "art_draft")));
    await assertSucceeds(getDoc(doc(admin, "seo_articles", "art_draft")));
  });

  test("seo_config blocks secrets and restricts writes to admin", async () => {
    const admin = adminDb();
    const alice = farmerDb("farmer_alice");

    const validConfig = {
      baseWebUrl: "https://ais-pre-2x4wg44pdpamhvdlijirfv-948907126237.asia-southeast1.run.app",
      googleSearchConsoleToken: "gsc-verify-sample-123",
      allowGooglebot: true,
      allowOaiSearchBot: true,
      allowGptBot: true,
      playStoreStatus: "Coming Soon",
      updatedBy: "admin",
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(alice, "seo_config", "default"), validConfig));
    await assertFails(setDoc(doc(admin, "seo_config", "default"), {
      ...validConfig,
      privateKey: "secret-should-fail",
    }));
    await assertSucceeds(setDoc(doc(admin, "seo_config", "default"), validConfig));
    await assertSucceeds(getDoc(doc(alice, "seo_config", "default")));
  });

  test("seo_analytics enforces zero-PII and admin-only reads", async () => {
    const admin = adminDb();
    const alice = farmerDb("farmer_alice");

    const validEvent = {
      sourceBucket: "google_search",
      targetSlug: "rice",
      languageCode: "bn",
      createdAt: serverTimestamp(),
    };

    // Reject PII fields
    await assertFails(setDoc(doc(alice, "seo_analytics", "ev_pii"), {
      ...validEvent,
      email: "farmer@example.com",
    }));
    await assertFails(setDoc(doc(alice, "seo_analytics", "ev_uid"), {
      ...validEvent,
      userId: "farmer_alice",
    }));

    // Valid event accepted; farmer cannot read analytics, admin can read
    await assertSucceeds(setDoc(doc(alice, "seo_analytics", "ev_ok"), validEvent));
    await assertFails(getDoc(doc(alice, "seo_analytics", "ev_ok")));
    await assertSucceeds(getDoc(doc(admin, "seo_analytics", "ev_ok")));
  });
});

describe("Krishak Sathi Plant Kingdom & WB Nursery Directory Security Rules", () => {
  function validPlantPayload(plantId = "himalayan_blue_poppy") {
    return {
      plantId,
      nameEn: "Himalayan Blue Poppy",
      nameBn: "হিমালয়ান নীল পপি",
      nameHi: "हिमालयन ब्लू पॉपी",
      scientificName: "Meconopsis betonicifolia",
      primaryGroup: "HIMALAYAN_HILL_FLOWERS",
      secondaryGroupsCsv: "SEASONAL_FLOWERS",
      filterTagsCsv: "FLOWERING,HILL_FLOWER,RARE",
      seasonalTagsCsv: "MONSOON,SHADE_LOVING",
      descriptionEn: "Iconic sky-blue Eastern Himalayan alpine wildflower.",
      descriptionBn: "পূর্ব হিমালয়ের বিখ্যাত আকাশী-নীল আল্পাইন ফুল।",
      descriptionHi: "पूर्वी हिमालय का प्रसिद्ध आसमानी-नीला अल्पाइन फूल।",
      visualAssetKey: `plant_art_${plantId}`,
      customPhotoUri: "",
      climate: "Cool humid Himalayan temperate",
      temperatureRange: "4°C - 18°C",
      soilRequirements: "Humus-rich leaf mould acidic soil",
      sunlight: "Dappled morning light, cool afternoon shade",
      wateringFrequency: "Consistent misting and moist roots",
      fertilizerGuidance: "Well-rotted leaf compost",
      propagationMethod: "Fresh seed sowing in cold frames",
      floweringOrFruitingSeason: "June - August",
      growthSize: "2 - 3.5 ft",
      indoorOutdoorSuitability: "Outdoor cool hill garden",
      plainsHillSuitability: "High Hills (2,200 - 3,800 m)",
      commonPestsDiseases: "Slugs, crown rot in heat",
      careInstructionsEn: "Keep roots cool and well drained.",
      careInstructionsBn: "শিকড় ঠান্ডা ও জলনিকাশি যুক্ত রাখুন।",
      careInstructionsHi: "जड़ों को ठंडा और जल-निकास युक्त रखें।",
      verifiedNurseryIdsCsv: "",
      isRare: true,
      isVerifiedEntry: true,
      sourceReference: "BSI / UBKV Eastern Himalayan Flora",
      lastVerifiedDate: "2026-11-18",
      updatedAt: serverTimestamp(),
    };
  }

  function validWbNurseryPayload(nurseryId = "wb_siliguri_muddy_hands") {
    return {
      nurseryId,
      businessName: "Muddy Hands Siliguri",
      businessNameBn: "মাডি হ্যান্ডস শিলিগুড়ি",
      businessNameHi: "मडी हैंड्स सिलीगुड़ी",
      ownerName: null,
      fullAddress: null,
      districtCode: "SILIGURI",
      locality: "Siliguri",
      state: "West Bengal",
      phone: null,
      whatsapp: null,
      latitude: null,
      longitude: null,
      websiteOrSocial: null,
      openingHours: null,
      availablePlantCategoriesCsv: "",
      availablePlantIdsCsv: "",
      supportsWholesale: null,
      supportsRetail: null,
      deliveryAvailable: null,
      verificationStatus: "PENDING_VERIFICATION",
      isVerified: false,
      sourceReference: "Supplied Public Nursery Name List (Pending Owner/Admin Verification)",
      lastVerifiedDate: "2026-11-18",
      updatedAt: serverTimestamp(),
    };
  }

  test("plant_kingdom allows signed-in reads and admin-only schema-validated writes", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const spoofAdmin = testEnv
      .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
      .firestore();
    const admin = adminDb();

    const payload = validPlantPayload("himalayan_blue_poppy");

    // Unauthenticated & farmers & unverified admin cannot write
    await assertFails(setDoc(doc(anon, "plant_kingdom", "himalayan_blue_poppy"), payload));
    await assertFails(setDoc(doc(alice, "plant_kingdom", "himalayan_blue_poppy"), payload));
    await assertFails(setDoc(doc(spoofAdmin, "plant_kingdom", "himalayan_blue_poppy"), payload));

    // Admin cannot write mismatched plantId, extra @DocumentId 'id', or invalid primaryGroup
    await assertFails(
      setDoc(doc(admin, "plant_kingdom", "himalayan_blue_poppy"), {
        ...payload,
        plantId: "wrong_id",
      })
    );
    await assertFails(
      setDoc(doc(admin, "plant_kingdom", "himalayan_blue_poppy"), {
        ...payload,
        id: "himalayan_blue_poppy",
      })
    );
    await assertFails(
      setDoc(doc(admin, "plant_kingdom", "himalayan_blue_poppy"), {
        ...payload,
        primaryGroup: "INVALID_GROUP",
      })
    );

    // Verified admin succeeds; signed-in farmers can read; unauthenticated cannot read; farmers cannot delete
    await assertSucceeds(setDoc(doc(admin, "plant_kingdom", "himalayan_blue_poppy"), payload));
    await assertSucceeds(getDoc(doc(alice, "plant_kingdom", "himalayan_blue_poppy")));
    await assertSucceeds(getDocs(collection(alice, "plant_kingdom")));
    await assertFails(getDoc(doc(anon, "plant_kingdom", "himalayan_blue_poppy")));
    await assertFails(deleteDoc(doc(alice, "plant_kingdom", "himalayan_blue_poppy")));
    await assertSucceeds(deleteDoc(doc(admin, "plant_kingdom", "himalayan_blue_poppy")));
  });

  test("wb_nurseries accepts null contacts on PENDING_VERIFICATION and verifies admin transitions", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const pendingPayload = validWbNurseryPayload("wb_siliguri_muddy_hands");

    // Non-admins and unauthenticated cannot create/update wb_nurseries
    await assertFails(setDoc(doc(anon, "wb_nurseries", "wb_siliguri_muddy_hands"), pendingPayload));
    await assertFails(setDoc(doc(alice, "wb_nurseries", "wb_siliguri_muddy_hands"), pendingPayload));

    // Invalid verificationStatus rejected even for admin
    await assertFails(
      setDoc(doc(admin, "wb_nurseries", "wb_siliguri_muddy_hands"), {
        ...pendingPayload,
        verificationStatus: "FAKE_STATUS",
      })
    );

    // Out-of-bounds coordinates rejected
    await assertFails(
      setDoc(doc(admin, "wb_nurseries", "wb_siliguri_muddy_hands"), {
        ...pendingPayload,
        latitude: 145.0,
      })
    );

    // Admin creates valid PENDING_VERIFICATION record with null unverified contact fields
    await assertSucceeds(setDoc(doc(admin, "wb_nurseries", "wb_siliguri_muddy_hands"), pendingPayload));

    // Signed-in farmer can read, anon cannot
    await assertSucceeds(getDoc(doc(alice, "wb_nurseries", "wb_siliguri_muddy_hands")));
    await assertFails(getDoc(doc(anon, "wb_nurseries", "wb_siliguri_muddy_hands")));

    // Admin verifies nursery with real phone, address & coordinates
    await assertSucceeds(
      setDoc(doc(admin, "wb_nurseries", "wb_siliguri_muddy_hands"), {
        ...pendingPayload,
        fullAddress: "Sevoke Road, Siliguri",
        phone: "+919800000001",
        latitude: 26.742,
        longitude: 88.431,
        verificationStatus: "ADMIN_VERIFIED",
        ownerConsentStatus: "CONFIRMED",
        notes: "Verified via admin check",
        isVerified: true,
        updatedAt: serverTimestamp(),
      })
    );

    // Admin can upload CSV plant draft with publicationStatus
    await assertSucceeds(
      setDoc(doc(admin, "plant_kingdom", "KS-PL-0001"), {
        ...validPlantPayload("KS-PL-0001"),
        publicationStatus: "DRAFT_REVIEW_REQUIRED",
        isVerifiedEntry: false,
      })
    );
  });
});

describe("Krishak Sathi Promo Banners & Machinery Hub Security Rules", () => {
  test("promo_banners enforces language isolation codes and admin-only HTTPS/content URI writes", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const validBanner = {
      languageCode: "hi",
      orderIndex: 0,
      isActive: true,
      title: "कृषक साथी: स्मार्ट खेती समाधान",
      subtitle: "AI सलाह व नर्सरी",
      badgeText: "हिन्दी",
      ctaLabel: "खोलें",
      drawableResName: "img_banner_hi_1",
      imageUrl: "https://example.org/banner_hi_1.jpg",
      targetCardId: "",
      isPoster: true,
      hideTextOverlay: true,
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "promo_banners", "hi_poster_1"), validBanner));
    await assertFails(setDoc(doc(alice, "promo_banners", "hi_poster_1"), validBanner));
    await assertFails(
      setDoc(doc(admin, "promo_banners", "bad_lang"), {
        ...validBanner,
        languageCode: "fr",
      })
    );
    await assertFails(
      setDoc(doc(admin, "promo_banners", "bad_url"), {
        ...validBanner,
        imageUrl: "http://insecure.example.org/banner.jpg",
      })
    );

    await assertSucceeds(setDoc(doc(admin, "promo_banners", "hi_poster_1"), validBanner));
    await assertSucceeds(getDoc(doc(alice, "promo_banners", "hi_poster_1")));
  });

  test("machinery_products prevents seller self-approval and hides unapproved listings from other farmers", async () => {
    const seller = farmerDb("seller_ram");
    const otherFarmer = farmerDb("farmer_bob");
    const admin = adminDb();

    const sellerSubmission = {
      sellerUserId: "seller_ram",
      dealerId: "",
      sellerBusinessName: "North Bengal Tractor House",
      sellerLocation: "Siliguri",
      sellerLocalityCode: "SILIGURI",
      sellerPhone: null,
      sellerWhatsapp: null,
      nameEn: "Compact 28HP Mini Tractor",
      nameBn: "কম্প্যাক্ট ২৮এইচপি মিনি ট্রাক্টর",
      nameHi: "कॉम्पैक्ट 28HP मिनी ट्रैक्टर",
      categoryCode: "TRACTORS_LAND_PREP",
      subcategory: "Mini Tractor",
      brand: "Kubota",
      modelNumber: "B2741",
      condition: "NEW",
      forSale: true,
      forRent: false,
      salePriceInr: null,
      listingOrigin: "SELLER_LISTING",
      approvalStatus: "PENDING_APPROVAL",
      requiresDgcaCompliance: false,
      requiresEarthmovingSafety: false,
      updatedAt: serverTimestamp(),
    };

    // Seller cannot self-approve upon creation
    await assertFails(
      setDoc(doc(seller, "machinery_products", "m_self_approve"), {
        ...sellerSubmission,
        approvalStatus: "APPROVED",
      })
    );

    // Valid seller submission starts PENDING_APPROVAL
    await assertSucceeds(setDoc(doc(seller, "machinery_products", "m_1"), sellerSubmission));
    await assertSucceeds(getDoc(doc(seller, "machinery_products", "m_1")));
    await assertFails(getDoc(doc(otherFarmer, "machinery_products", "m_1")));

    // Seller cannot flip PENDING_APPROVAL to APPROVED on update
    await assertFails(
      updateDoc(doc(seller, "machinery_products", "m_1"), {
        approvalStatus: "APPROVED",
        updatedAt: serverTimestamp(),
      })
    );

    // Admin approves -> other farmer can now read
    await assertSucceeds(
      updateDoc(doc(admin, "machinery_products", "m_1"), {
        approvalStatus: "APPROVED",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(getDoc(doc(otherFarmer, "machinery_products", "m_1")));
  });

  test("machinery_dealers, rentals, inquiries, service requests, verification claims & admin logs enforce strict roles", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const seller = farmerDb("seller_ram");
    const admin = adminDb();

    // Only admin can write machinery_dealers
    await assertFails(
      setDoc(doc(alice, "machinery_dealers", "KS-MC-0001"), {
        dealerId: "KS-MC-0001",
        businessName: "M/s Sarkar Enterprise (Matigara)",
        localityCode: "MATIGARA",
        district: "Siliguri / Darjeeling",
        state: "West Bengal",
        fullAddress: null,
        pinCode: null,
        ownerName: null,
        phone: null,
        whatsapp: null,
        verificationStatus: "PENDING_VERIFICATION",
        ownerConsentStatus: "NOT_CONFIRMED",
        isVerified: false,
        isAuthorisedDealerVerified: false,
        updatedAt: serverTimestamp(),
      })
    );

    await assertSucceeds(
      setDoc(doc(admin, "machinery_dealers", "KS-MC-0001"), {
        dealerId: "KS-MC-0001",
        businessName: "M/s Sarkar Enterprise (Matigara)",
        localityCode: "MATIGARA",
        district: "Siliguri / Darjeeling",
        state: "West Bengal",
        fullAddress: null,
        pinCode: null,
        ownerName: null,
        phone: null,
        whatsapp: null,
        verificationStatus: "PENDING_VERIFICATION",
        ownerConsentStatus: "NOT_CONFIRMED",
        isVerified: false,
        isAuthorisedDealerVerified: false,
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(getDoc(doc(alice, "machinery_dealers", "KS-MC-0001")));

    // Business claim requires explicit ownerConsentConfirmed == true
    await assertFails(
      setDoc(doc(seller, "machinery_verification", "claim_KS-MC-0001_seller_ram"), {
        dealerId: "KS-MC-0001",
        userId: "seller_ram",
        claimNote: "Owner claim without consent",
        status: "PENDING_VERIFICATION",
        ownerConsentConfirmed: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(seller, "machinery_verification", "claim_KS-MC-0001_seller_ram"), {
        dealerId: "KS-MC-0001",
        userId: "seller_ram",
        claimNote: "Owner claim with consent",
        status: "PENDING_VERIFICATION",
        ownerConsentConfirmed: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Rental request isolates farmer/seller from unrelated Bob, and blocks skipping confirmation on create
    const rentalPayload = {
      userId: "farmer_alice",
      farmerName: "Alice Mondal",
      farmerPhone: "9800001234",
      machineId: "KS-M-01",
      machineName: "Power Tiller 12HP",
      sellerUserId: "seller_ram",
      locality: "Phansidewa",
      rentalUnit: "DAILY",
      durationUnits: 2,
      withOperator: true,
      deliveryRequired: false,
      notes: "Paddy field puddling",
      status: "REQUESTED_AWAITING_CONFIRMATION",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    await assertFails(
      setDoc(doc(alice, "machinery_rentals", "r_bad"), {
        ...rentalPayload,
        status: "CONFIRMED",
      })
    );
    await assertSucceeds(setDoc(doc(alice, "machinery_rentals", "r_1"), rentalPayload));
    await assertFails(getDoc(doc(bob, "machinery_rentals", "r_1")));
    await assertSucceeds(
      updateDoc(doc(seller, "machinery_rentals", "r_1"), {
        status: "CONFIRMED",
        updatedAt: serverTimestamp(),
      })
    );

    // Admin audit log is immutable
    await assertSucceeds(
      setDoc(doc(admin, "machinery_admin_logs", "log_1"), {
        adminEmail: ADMIN_EMAIL,
        action: "VERIFY_DEALER",
        targetId: "KS-MC-0001",
        summary: "Test audit entry",
        createdAt: serverTimestamp(),
      })
    );
    await assertFails(
      updateDoc(doc(admin, "machinery_admin_logs", "log_1"), {
        action: "TAMPERED",
      })
    );

    // Rental cancellation by requester and service confirmation by provider
    await assertSucceeds(
      updateDoc(doc(alice, "machinery_rentals", "r_1"), {
        status: "CANCELLED",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(alice, "machinery_inquiries", "inq_1"), {
        userId: "farmer_alice",
        farmerName: "Alice Mondal",
        farmerPhone: "9800001234",
        machineId: "KS-M-01",
        machineName: "Power Tiller 12HP",
        sellerUserId: "seller_ram",
        inquiryType: "QUOTATION",
        message: "Please share GST quotation",
        status: "REQUESTED_AWAITING_CONFIRMATION",
        sellerReply: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(seller, "machinery_inquiries", "inq_1"), {
        status: "RESPONDED",
        sellerReply: "Quotation shared via Siliguri desk.",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      setDoc(doc(alice, "machinery_service_requests", "srv_1"), {
        userId: "farmer_alice",
        farmerName: "Alice Mondal",
        farmerPhone: "9800001234",
        serviceTypeCode: "ROTAVATOR_LAND_PREP",
        locality: "Matigara",
        landSizeText: "2 Acres",
        cropName: "Paddy",
        preferredDate: "2026-11-28",
        notes: "Morning slot",
        providerUserId: "seller_ram",
        status: "REQUESTED_AWAITING_CONFIRMATION",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(seller, "machinery_service_requests", "srv_1"), {
        status: "CONFIRMED",
        updatedAt: serverTimestamp(),
      })
    );
  });

  test("machinery_manufacturers, machinery_dealer_offers, machinery_reviews & machinery_research_queue enforce RBAC & validation", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();
    const anon = testEnv.unauthenticatedContext().firestore();

    // 1. Manufacturers: admin-only HTTPS portal writes, signed-in reads
    const validOem = {
      nameEn: "Mahindra Farm Equipment",
      nameBn: "মাহিন্দ্রা ফার্ম ইকুইপমেন্ট",
      nameHi: "महिंद्रा फार्म इक्विपमेंट",
      countryOrOrigin: "India",
      focusSummaryEn: "Tractors & Rotavators",
      officialPortalUrl: "https://www.mahindratractor.com/",
      dealerLocatorUrl: "https://www.mahindratractor.com/find-a-dealer",
      servicePortalUrl: "",
      customerCareHelpline: "1800-425-6576",
      supportedCategoriesCsv: "TRACTORS_LAND_PREP",
      isVerifiedOfficialLink: true,
      verificationStatus: "OFFICIAL_INFO_LINK_ONLY",
      updatedAt: serverTimestamp(),
    };
    await assertFails(setDoc(doc(alice, "machinery_manufacturers", "oem_mahindra"), validOem));
    await assertFails(
      setDoc(doc(admin, "machinery_manufacturers", "oem_bad"), {
        ...validOem,
        officialPortalUrl: "http://insecure.example.com/",
      })
    );
    await assertSucceeds(setDoc(doc(admin, "machinery_manufacturers", "oem_mahindra"), validOem));
    await assertSucceeds(getDoc(doc(alice, "machinery_manufacturers", "oem_mahindra")));
    await assertFails(getDoc(doc(anon, "machinery_manufacturers", "oem_mahindra")));

    // 2. Dealer offers: admin-only write, signed-in read
    const validOffer = {
      machineId: "ref_mahindra_mahavator_rotavator",
      dealerId: "KS-MC-0001",
      dealerName: "Hindustan Sales Agency",
      localityCode: "SILIGURI",
      modelNumber: "MAHAVATOR-HD",
      condition: "NEW",
      offersSale: true,
      offersRent: false,
      mrpInr: null,
      dealerPriceInr: null,
      indicativePriceInr: null,
      rentalHourlyInr: null,
      rentalDailyInr: null,
      rentalPerAcreInr: null,
      stockStatus: "Availability Not Confirmed",
      verificationStatus: "CATALOG_SUPPORTED_PENDING_CONFIRMATION",
      isOutdatedPrice: false,
      updatedAt: serverTimestamp(),
    };
    await assertFails(setDoc(doc(alice, "machinery_dealer_offers", "offer_1"), validOffer));
    await assertSucceeds(setDoc(doc(admin, "machinery_dealer_offers", "offer_1"), validOffer));
    await assertSucceeds(getDoc(doc(alice, "machinery_dealer_offers", "offer_1")));

    // 3. Farmer reviews: owner-scoped create, bounded rating 1..5, owner or admin delete
    const validReview = {
      machineId: "ref_mahindra_mahavator_rotavator",
      userId: "farmer_alice",
      userName: "Alice Mondal",
      rating: 5,
      title: "Strong puddling",
      comment: "Worked cleanly in Siliguri clay loam.",
      verifiedFarmerFlag: false,
      createdAt: serverTimestamp(),
    };
    await assertFails(
      setDoc(doc(bob, "machinery_reviews", "rev_spoof"), {
        ...validReview,
        userId: "farmer_alice",
      })
    );
    await assertFails(
      setDoc(doc(alice, "machinery_reviews", "rev_bad_rating"), {
        ...validReview,
        rating: 6,
      })
    );
    await assertSucceeds(setDoc(doc(alice, "machinery_reviews", "rev_1"), validReview));
    await assertSucceeds(getDoc(doc(bob, "machinery_reviews", "rev_1")));
    await assertFails(deleteDoc(doc(bob, "machinery_reviews", "rev_1")));
    await assertSucceeds(deleteDoc(doc(admin, "machinery_reviews", "rev_1")));

    // 4. Research queue: user can only submit PENDING_RESEARCH for self; only admin can approve/update
    const researchItem = {
      machineId: "ref_track_paddy_combine_harvester",
      equipmentName: "Rubber-Track Paddy Combine Harvester",
      categoryCode: "HARVESTING_MACHINERY",
      missingFieldsNote: "Verify real dealer photo",
      status: "PENDING_RESEARCH",
      submittedBy: "farmer_alice",
      updatedAt: serverTimestamp(),
    };
    await assertFails(
      setDoc(doc(alice, "machinery_research_queue", "rq_bad"), {
        ...researchItem,
        status: "APPROVED",
      })
    );
    await assertSucceeds(setDoc(doc(alice, "machinery_research_queue", "rq_1"), researchItem));
    await assertFails(
      updateDoc(doc(alice, "machinery_research_queue", "rq_1"), {
        status: "APPROVED",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(admin, "machinery_research_queue", "rq_1"), {
        status: "APPROVED",
        updatedAt: serverTimestamp(),
      })
    );
  });
});

describe("Krishak Sathi Trust, Anti-Fraud, Suspensions & Grievance Security Rules", () => {
  test("fraud_reports enforces reporter ownership, initial OPEN status, and admin-only moderation", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();

    const validReport = {
      targetType: "SELLER",
      targetId: "seller_shady_01",
      targetName: "Shady Agrotech",
      sellerUserId: "seller_shady_01",
      reasonCode: "ADVANCE_PAYMENT_SCAM",
      description: "Demanded UPI advance before delivering pump.",
      reporterUserId: "farmer_alice",
      reporterName: "Alice Mondal",
      status: "OPEN",
      adminNote: "",
      resolutionAction: "NONE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "fraud_reports", "fr_1"), validReport));
    await assertFails(setDoc(doc(bob, "fraud_reports", "fr_spoof"), validReport));
    await assertFails(setDoc(doc(alice, "fraud_reports", "fr_resolved"), {
      ...validReport,
      status: "ACTION_TAKEN",
    }));

    await assertSucceeds(setDoc(doc(alice, "fraud_reports", "fr_1"), validReport));
    await assertSucceeds(getDoc(doc(alice, "fraud_reports", "fr_1")));
    await assertFails(getDoc(doc(bob, "fraud_reports", "fr_1")));
    await assertFails(updateDoc(doc(alice, "fraud_reports", "fr_1"), {
      status: "ACTION_TAKEN",
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(getDoc(doc(admin, "fraud_reports", "fr_1")));
    await assertSucceeds(updateDoc(doc(admin, "fraud_reports", "fr_1"), {
      status: "ACTION_TAKEN",
      resolutionAction: "SELLER_SUSPENDED",
      adminNote: "Confirmed advance fee scam; seller suspended.",
      updatedAt: serverTimestamp(),
    }));
  });

  test("grievance_tickets protects user privacy and enforces admin-only responses", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();

    const ticket = {
      userId: "farmer_alice",
      userName: "Alice Mondal",
      category: "MARKETPLACE",
      subject: "Wrong delivery details",
      description: "Need support resolving dealer address mismatch.",
      relatedEntityId: "inq_101",
      status: "SUBMITTED",
      adminResponse: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(bob, "grievance_tickets", "grv_spoof"), ticket));
    await assertSucceeds(setDoc(doc(alice, "grievance_tickets", "grv_1"), ticket));
    await assertSucceeds(getDoc(doc(alice, "grievance_tickets", "grv_1")));
    await assertFails(getDoc(doc(bob, "grievance_tickets", "grv_1")));
    await assertFails(updateDoc(doc(alice, "grievance_tickets", "grv_1"), {
      status: "RESOLVED",
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(admin, "grievance_tickets", "grv_1"), {
      status: "RESOLVED",
      adminResponse: "Updated dealer verified address and issued advisory.",
      updatedAt: serverTimestamp(),
    }));
  });

  test("seller_suspensions & trust_audit_logs enforce strict admin authority and log immutability", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const suspension = {
      sellerUserId: "seller_shady_01",
      businessName: "Shady Agrotech",
      isSuspended: true,
      reason: "Advance fee scam confirmed",
      suspendedByAdmin: ADMIN_EMAIL,
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(alice, "seller_suspensions", "seller_shady_01"), suspension));
    await assertSucceeds(setDoc(doc(admin, "seller_suspensions", "seller_shady_01"), suspension));
    await assertSucceeds(getDoc(doc(alice, "seller_suspensions", "seller_shady_01")));
    await assertFails(getDoc(doc(anon, "seller_suspensions", "seller_shady_01")));

    const auditLog = {
      adminEmail: ADMIN_EMAIL,
      action: "SUSPEND_SELLER",
      targetType: "SELLER",
      targetId: "seller_shady_01",
      summary: "Suspended seller_shady_01",
      createdAt: serverTimestamp(),
    };
    await assertFails(setDoc(doc(alice, "trust_audit_logs", "taudit_1"), auditLog));
    await assertSucceeds(setDoc(doc(admin, "trust_audit_logs", "taudit_1"), auditLog));
    await assertFails(getDoc(doc(alice, "trust_audit_logs", "taudit_1")));
    await assertFails(updateDoc(doc(admin, "trust_audit_logs", "taudit_1"), { action: "TAMPERED" }));
    await assertFails(deleteDoc(doc(admin, "trust_audit_logs", "taudit_1")));
  });
});

describe("Krishak Sathi Private Farm Weather Locations Security Rules", () => {
  test("farm_locations strictly isolates user GPS coordinates and validates lat/lon bounds", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const validLoc = {
      userId: "farmer_alice",
      label: "Matigara Paddy Plot",
      state: "West Bengal",
      district: "Darjeeling",
      locality: "Siliguri",
      pinCode: "734010",
      latitude: 26.7100,
      longitude: 88.4285,
      isDefault: true,
      soilType: "LOAM",
      irrigationMethod: "DRIP",
      alertsOptIn: true,
      sourceType: "GPS",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "farm_locations", "loc_1"), validLoc));
    await assertFails(setDoc(doc(bob, "farm_locations", "loc_spoof"), validLoc));
    await assertFails(setDoc(doc(alice, "farm_locations", "loc_bad_lat"), {
      ...validLoc,
      latitude: 120.0,
    }));

    await assertSucceeds(setDoc(doc(alice, "farm_locations", "loc_1"), validLoc));
    await assertSucceeds(getDoc(doc(alice, "farm_locations", "loc_1")));
    await assertFails(getDoc(doc(bob, "farm_locations", "loc_1")));
    await assertFails(updateDoc(doc(bob, "farm_locations", "loc_1"), {
      label: "Hacked Plot",
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(alice, "farm_locations", "loc_1"), {
      alertsOptIn: false,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(deleteDoc(doc(bob, "farm_locations", "loc_1")));
    await assertSucceeds(deleteDoc(doc(alice, "farm_locations", "loc_1")));
  });
});

function sha256Hex(value) {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

describe("Krishak Sathi Complete Nursery Buy, Sell, Order, OTP & Live Delivery Security Rules", () => {
  test("nursery_applications prevents self-approval, id injection, and post-approval tampering", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const seller = farmerDb("nursery_seller_1");
    const other = farmerDb("farmer_bob");
    const admin = adminDb();

    const appDoc = {
      userId: "nursery_seller_1",
      applicantName: "Sajal Roy",
      nurseryNameBn: "সবুজ সাথী নার্সারি",
      nurseryNameEn: "Sabuj Sathi Nursery",
      phone: "9800112233",
      district: "Darjeeling",
      status: "PENDING",
      appliedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "nursery_applications", "napp_1"), appDoc));
    await assertFails(setDoc(doc(seller, "nursery_applications", "napp_bad_id"), { ...appDoc, id: "napp_bad_id" }));
    await assertFails(setDoc(doc(seller, "nursery_applications", "napp_self_ok"), { ...appDoc, status: "APPROVED" }));
    await assertSucceeds(setDoc(doc(seller, "nursery_applications", "napp_1"), appDoc));

    await assertFails(getDoc(doc(other, "nursery_applications", "napp_1")));
    await assertFails(updateDoc(doc(other, "nursery_applications", "napp_1"), { status: "APPROVED" }));
    await assertFails(updateDoc(doc(seller, "nursery_applications", "napp_1"), { status: "APPROVED" }));

    await assertSucceeds(updateDoc(doc(admin, "nursery_applications", "napp_1"), {
      status: "APPROVED",
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(getDoc(doc(other, "nursery_applications", "napp_1")));
    await assertFails(updateDoc(doc(seller, "nursery_applications", "napp_1"), { nurseryNameEn: "Tampered" }));
  });

  test("nursery_products allows only approved non-suspended sellers to create/edit products and protects stock against arbitrary edits", async () => {
    const customer = farmerDb("farmer_alice");
    const seller = farmerDb("nursery_seller_1");
    const otherSeller = farmerDb("nursery_seller_2");
    const admin = adminDb();

    const productPayload = {
      nurseryId: "napp_1",
      sellerUserId: "nursery_seller_1",
      nurseryName: "Sabuj Sathi Nursery",
      productName: "Alphonso Mango Grafted Sapling",
      category: "FRUIT_PLANTS",
      variety: "Alphonso",
      plantAge: "1 Year",
      regularPrice: 240,
      discountPrice: 199,
      availableStock: 10,
      reservedStock: 0,
      deliveryCharge: 40,
      deliveryAvailable: true,
      deliveryRadiusKm: 25,
      serviceAreasCsv: "Siliguri, Matigara",
      isApproved: true,
      status: "ACTIVE",
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(customer, "nursery_products", "prod_unauth"), {
      ...productPayload,
      sellerUserId: "farmer_alice",
    }));
    await assertFails(setDoc(doc(seller, "nursery_products", "prod_1"), productPayload));

    await assertSucceeds(setDoc(doc(admin, "nursery_applications", "napp_1"), {
      userId: "nursery_seller_1",
      applicantName: "Sajal Roy",
      nurseryNameBn: "সবুজ সাথী নার্সারি",
      nurseryNameEn: "Sabuj Sathi Nursery",
      status: "APPROVED",
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(setDoc(doc(seller, "nursery_products", "prod_1"), productPayload));
    await assertSucceeds(updateDoc(doc(seller, "nursery_products", "prod_1"), {
      regularPrice: 250,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertFails(updateDoc(doc(otherSeller, "nursery_products", "prod_1"), {
      regularPrice: 10,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(customer, "nursery_products", "prod_1"), {
      availableStock: 2,
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(setDoc(doc(admin, "seller_suspensions", "nursery_seller_1"), {
      sellerUserId: "nursery_seller_1",
      businessName: "Sabuj Sathi Nursery",
      isSuspended: true,
      reason: "Quality violation",
      suspendedByAdmin: ADMIN_EMAIL,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(setDoc(doc(seller, "nursery_products", "prod_2"), productPayload));
  });

  test("End-to-end atomic order placement, stock deduction/restoration, OTP privacy, delivery partner GPS tracking, cart, and notifications", async () => {
    const customer = farmerDb("farmer_alice");
    const stranger = farmerDb("farmer_bob");
    const seller = farmerDb("nursery_seller_1");
    const driver = farmerDb("delivery_driver_1");
    const admin = adminDb();

    await assertSucceeds(setDoc(doc(admin, "nursery_applications", "napp_1"), {
      userId: "nursery_seller_1",
      applicantName: "Sajal Roy",
      nurseryNameBn: "সবুজ সাথী নার্সারি",
      nurseryNameEn: "Sabuj Sathi Nursery",
      status: "APPROVED",
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(seller, "nursery_products", "prod_1"), {
      nurseryId: "napp_1",
      sellerUserId: "nursery_seller_1",
      nurseryName: "Sabuj Sathi Nursery",
      productName: "Darjeeling Mandarin Orange Sapling",
      category: "FRUIT_PLANTS",
      variety: "Darjeeling Loose Jacket",
      plantAge: "1.5 Years",
      regularPrice: 180,
      availableStock: 5,
      reservedStock: 0,
      deliveryCharge: 50,
      deliveryAvailable: true,
      deliveryRadiusKm: 30,
      serviceAreasCsv: "Siliguri, Kurseong",
      isApproved: true,
      status: "ACTIVE",
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    const cartPayload = {
      userId: "farmer_alice",
      productId: "prod_1",
      nurseryId: "napp_1",
      sellerUserId: "nursery_seller_1",
      productName: "Darjeeling Mandarin Orange Sapling",
      quantity: 2,
      unitPrice: 180,
    };
    await assertFails(setDoc(doc(stranger, "users", "farmer_alice", "nursery_cart", "prod_1"), cartPayload));
    await assertSucceeds(setDoc(doc(customer, "users", "farmer_alice", "nursery_cart", "prod_1"), cartPayload));
    await assertSucceeds(setDoc(doc(customer, "user_notification_tokens", "farmer_alice"), {
      userId: "farmer_alice",
      fcmToken: "fcm_token_sample_alice",
      notificationsEnabled: true,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(stranger, "user_notification_tokens", "farmer_alice")));

    const dpPayload = {
      userId: "delivery_driver_1",
      fullName: "Bikash Das",
      phone: "9876500112",
      vehicleType: "Motorbike",
      vehicleNumber: "WB-74-AB-1234",
      licenseDocumentName: "DL_WB74_2026.pdf",
      serviceArea: "Siliguri & Matigara",
      district: "Darjeeling",
      status: "PENDING",
      isApproved: false,
      isAvailable: false,
      locationSharingConsent: false,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    };
    await assertFails(setDoc(doc(driver, "delivery_partners", "delivery_driver_1"), {
      ...dpPayload,
      status: "APPROVED",
      isApproved: true,
    }));
    await assertSucceeds(setDoc(doc(driver, "delivery_partners", "delivery_driver_1"), dpPayload));
    await assertFails(updateDoc(doc(driver, "delivery_partners", "delivery_driver_1"), {
      status: "APPROVED",
      isApproved: true,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(admin, "delivery_partners", "delivery_driver_1"), {
      status: "APPROVED",
      isApproved: true,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(driver, "delivery_partners", "delivery_driver_1"), {
      isAvailable: true,
      locationSharingConsent: true,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    const orderId = "ord_atomic_01";
    const otpCode = "482913";
    const otpHash = sha256Hex(`${orderId}:${otpCode}`);
    const orderPayload = {
      orderNumber: "KSN-20261128-0001",
      customerId: "farmer_alice",
      sellerUserId: "nursery_seller_1",
      nurseryId: "napp_1",
      nurseryName: "Sabuj Sathi Nursery",
      customerName: "Alice Mondal",
      customerPhone: "9800001111",
      deliveryAddress: "Matigara Bazar, Siliguri",
      fulfillmentMode: "HOME_DELIVERY",
      items: [{ productId: "prod_1", productName: "Darjeeling Mandarin Orange Sapling", quantity: 2, unitPrice: 180 }],
      subtotalAmount: 360,
      deliveryCharge: 50,
      totalAmount: 410,
      status: "ORDER_PLACED",
      paymentMethod: "CASH_ON_DELIVERY",
      paymentStatus: "COD_PENDING",
      deliveryPartnerId: "",
      deliveryPartnerName: "",
      deliveryPartnerPhone: "",
      deliveryAssignmentStatus: "UNASSIGNED",
      deliveryOtpHash: otpHash,
      createdDateMillis: Date.now(),
      updatedDateMillis: Date.now(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(customer, "nursery_orders", "ord_bad_status"), {
      ...orderPayload,
      status: "SELLER_ACCEPTED",
    }));

    const placeBatch = writeBatch(customer);
    placeBatch.update(doc(customer, "nursery_products", "prod_1"), {
      availableStock: 3,
      reservedStock: 0,
      status: "ACTIVE",
      lastOrderId: orderId,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    });
    placeBatch.set(doc(customer, "nursery_orders", orderId), orderPayload);
    placeBatch.set(doc(customer, "nursery_orders", orderId, "verification", "otp"), {
      customerId: "farmer_alice",
      otpCode,
      otpHash,
      createdAt: serverTimestamp(),
    });
    placeBatch.set(doc(customer, "nursery_order_notifications", `${orderId}_ORDER_PLACED_seller`), {
      orderId,
      recipientUserId: "nursery_seller_1",
      eventType: "ORDER_PLACED",
      title: "New Nursery Order",
      body: "Order KSN-20261128-0001 placed.",
      isRead: false,
      createdAt: serverTimestamp(),
    });
    await assertSucceeds(placeBatch.commit());

    await assertSucceeds(getDoc(doc(customer, "nursery_orders", orderId, "verification", "otp")));
    await assertFails(getDoc(doc(stranger, "nursery_orders", orderId, "verification", "otp")));
    await assertFails(getDoc(doc(seller, "nursery_orders", orderId, "verification", "otp")));
    await assertFails(getDoc(doc(driver, "nursery_orders", orderId, "verification", "otp")));
    await assertFails(getDoc(doc(stranger, "nursery_orders", orderId)));

    await assertFails(updateDoc(doc(customer, "nursery_orders", orderId), {
      status: "SELLER_ACCEPTED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(customer, "nursery_orders", orderId), {
      status: "DELIVERED",
      paymentStatus: "COLLECTED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(seller, "nursery_orders", orderId), {
      status: "SELLER_ACCEPTED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(seller, "nursery_orders", orderId), {
      status: "PACKING",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(seller, "nursery_orders", orderId), {
      status: "READY_FOR_DISPATCH",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertFails(updateDoc(doc(seller, "nursery_orders", orderId), {
      deliveryPartnerId: "delivery_driver_unapproved",
      deliveryPartnerName: "Unapproved",
      deliveryPartnerPhone: "9000000000",
      deliveryAssignmentStatus: "ASSIGNED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(seller, "nursery_orders", orderId), {
      deliveryPartnerId: "delivery_driver_1",
      deliveryPartnerName: "Bikash Das",
      deliveryPartnerPhone: "9876500112",
      deliveryAssignmentStatus: "ASSIGNED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(driver, "nursery_orders", orderId), {
      deliveryAssignmentStatus: "ACCEPTED",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(setDoc(doc(driver, "nursery_delivery_tracking", orderId), {
      orderId,
      deliveryPartnerId: "delivery_driver_1",
      latitude: 26.7271,
      longitude: 88.3953,
      isTrackingActive: true,
      statusSummary: "ACTIVE",
      lastLocationTimestampMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(driver, "nursery_orders", orderId), {
      status: "PICKED_UP",
      pickedUpAtMillis: Date.now(),
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(driver, "nursery_delivery_tracking", orderId), {
      orderId,
      deliveryPartnerId: "delivery_driver_1",
      latitude: 26.7271,
      longitude: 88.3953,
      isTrackingActive: true,
      statusSummary: "ACTIVE",
      lastLocationTimestampMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(getDoc(doc(customer, "nursery_delivery_tracking", orderId)));
    await assertFails(getDoc(doc(stranger, "nursery_delivery_tracking", orderId)));

    await assertSucceeds(updateDoc(doc(driver, "nursery_orders", orderId), {
      status: "OUT_FOR_DELIVERY",
      outForDeliveryAtMillis: Date.now(),
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertFails(updateDoc(doc(driver, "nursery_orders", orderId), {
      status: "DELIVERED",
      paymentStatus: "COLLECTED",
      verifiedOtpHash: sha256Hex(`${orderId}:000000`),
      deliveredAtMillis: Date.now(),
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(driver, "nursery_orders", orderId), {
      status: "DELIVERED",
      paymentStatus: "COLLECTED",
      verifiedOtpHash: otpHash,
      deliveredAtMillis: Date.now(),
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));

    await assertFails(updateDoc(doc(driver, "nursery_delivery_tracking", orderId), {
      latitude: 26.7300,
      longitude: 88.4000,
      isTrackingActive: true,
      lastLocationTimestampMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(driver, "nursery_delivery_tracking", orderId), {
      isTrackingActive: false,
      statusSummary: "STOPPED_DELIVERED",
      updatedAt: serverTimestamp(),
    }));

    const cancelOrderId = "ord_cancel_02";
    const cancelOtpHash = sha256Hex(`${cancelOrderId}:112233`);
    const createCancelBatch = writeBatch(customer);
    createCancelBatch.update(doc(customer, "nursery_products", "prod_1"), {
      availableStock: 2,
      reservedStock: 0,
      status: "ACTIVE",
      lastOrderId: cancelOrderId,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    });
    createCancelBatch.set(doc(customer, "nursery_orders", cancelOrderId), {
      ...orderPayload,
      orderNumber: "KSN-20261128-0002",
      items: [{ productId: "prod_1", productName: "Darjeeling Mandarin Orange Sapling", quantity: 1, unitPrice: 180 }],
      subtotalAmount: 180,
      totalAmount: 230,
      deliveryOtpHash: cancelOtpHash,
    });
    await assertSucceeds(createCancelBatch.commit());

    const restoreBatch = writeBatch(customer);
    restoreBatch.update(doc(customer, "nursery_orders", cancelOrderId), {
      status: "CANCELLED_BY_CUSTOMER",
      cancellationReason: "Changed delivery plan",
      updatedDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    });
    restoreBatch.update(doc(customer, "nursery_products", "prod_1"), {
      availableStock: 3,
      reservedStock: 0,
      status: "ACTIVE",
      lastOrderId: cancelOrderId,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(restoreBatch.commit());

    await assertFails(updateDoc(doc(customer, "nursery_products", "prod_1"), {
      availableStock: 4,
      reservedStock: 0,
      status: "ACTIVE",
      lastOrderId: cancelOrderId,
      updatedAtMillis: Date.now(),
      updatedAt: serverTimestamp(),
    }));
  });
});

describe("Connect Everyone Ecosystem & Role Privacy Rules", () => {
  test("Partner registrations remain private, reject ADMINISTRATOR escalation, and Admin approval/suspension syncs public_partners", async () => {
    const alice = farmerDb("partner_alice");
    const bob = farmerDb("farmer_bob");
    const admin = adminDb();
    const now = Date.now();

    const baseReg = {
      userId: "partner_alice",
      applicantName: "Alice Sarkar",
      businessName: "Teesta Agri Solutions",
      contactPhone: "9832001122",
      whatsappPhone: "9832001122",
      contactEmail: "alice@teestaagri.in",
      businessLocation: "Sevoke Road, Siliguri",
      district: "Darjeeling",
      state: "West Bengal",
      cityOrTown: "Siliguri",
      pinCode: "734001",
      serviceCategories: [
        "NURSERY_SELLER",
        "MACHINERY_DEALER",
        "MACHINERY_RENTAL_OWNER",
        "CROP_BUYER",
        "AGRI_PRODUCT_DEALER",
        "AGRICULTURAL_EXPERT",
      ],
      serviceArea: "Siliguri & Jalpaiguri",
      serviceRadiusKm: 40,
      expertiseSummary: "Horticulture & tea garden equipment",
      qualifications: "B.Sc Agri",
      languagesCsv: "bn,hi,en",
      documentType: "Trade License",
      licenseNumber: "SLG-2026-881",
      gstNumber: "19AABCT1234A1Z5",
      documentNotes: "Verified shop registration",
      verificationDocumentNames: ["trade_license.pdf"],
      status: "PENDING",
      platformVerified: false,
      approvedRoles: [],
      adminNotes: "",
      rejectionReason: "",
      reviewedByAdminEmail: "",
      submittedAtMillis: now,
      reviewedAtMillis: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    // Self-escalation to ADMINISTRATOR or APPROVED must fail
    await assertFails(setDoc(doc(alice, "partner_registrations", "reg_admin"), {
      ...baseReg,
      serviceCategories: ["ADMINISTRATOR"],
    }));
    await assertFails(setDoc(doc(alice, "partner_registrations", "reg_self_ok"), {
      ...baseReg,
      status: "APPROVED",
      platformVerified: true,
      approvedRoles: ["NURSERY_SELLER"],
    }));

    // Legitimate pending registration succeeds and stays invisible to other non-admin users
    await assertSucceeds(setDoc(doc(alice, "partner_registrations", "reg_alice"), baseReg));
    await assertFails(getDoc(doc(bob, "partner_registrations", "reg_alice")));

    // Admin approves & publishes sanitized public partner profile
    await assertSucceeds(updateDoc(doc(admin, "partner_registrations", "reg_alice"), {
      status: "APPROVED",
      platformVerified: true,
      approvedRoles: ["NURSERY_SELLER", "AGRICULTURAL_EXPERT"],
      reviewedByAdminEmail: ADMIN_EMAIL,
      reviewedAtMillis: now + 1000,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(admin, "user_roles", "partner_alice"), {
      userId: "partner_alice",
      approvedRoles: ["FARMER_CUSTOMER", "NURSERY_SELLER", "AGRICULTURAL_EXPERT"],
      platformVerified: true,
      verifiedBusinessName: "Teesta Agri Solutions",
      activeDashboardMode: "FARMER_DASHBOARD",
      updatedByAdminEmail: ADMIN_EMAIL,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(admin, "public_partners", "partner_alice"), {
      userId: "partner_alice",
      businessName: "Teesta Agri Solutions",
      roles: ["NURSERY_SELLER", "AGRICULTURAL_EXPERT"],
      district: "Darjeeling",
      state: "West Bengal",
      cityOrTown: "Siliguri",
      serviceArea: "Siliguri & Jalpaiguri",
      serviceRadiusKm: 40,
      platformVerified: true,
      active: true,
      suspended: false,
      ratingAverage: 0.0,
      ratingCount: 0,
      updatedAtMillis: now,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    // Bob can read approved partner via sanitized public_partners, still CANNOT read partner_registrations
    await assertSucceeds(getDoc(doc(bob, "public_partners", "partner_alice")));
    await assertFails(getDoc(doc(bob, "partner_registrations", "reg_alice")));

    // Admin suspends partner -> partner_registrations accepts SUSPENDED & public_partners hides profile
    await assertSucceeds(updateDoc(doc(admin, "partner_registrations", "reg_alice"), {
      status: "SUSPENDED",
      platformVerified: false,
      rejectionReason: "Policy audit pending",
      reviewedByAdminEmail: ADMIN_EMAIL,
      reviewedAtMillis: now + 2000,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(admin, "public_partners", "partner_alice"), {
      userId: "partner_alice",
      roles: ["NURSERY_SELLER"],
      platformVerified: false,
      active: false,
      suspended: true,
      updatedAtMillis: now + 2000,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(bob, "public_partners", "partner_alice")));
  });

  test("Conversations, real-time messages, user blocks, and quotation requests enforce strict participant isolation", async () => {
    const alice = farmerDb("farmer_alice");
    const partner = farmerDb("partner_siliguri");
    const stranger = farmerDb("stranger_charlie");
    const now = Date.now();
    const convId = "farmer_alice_partner_siliguri_MACHINERY_m1";

    // Self-conversation must fail
    await assertFails(setDoc(doc(alice, "conversations", "self_conv"), {
      participantIds: ["farmer_alice", "farmer_alice"],
      contextType: "DIRECTORY",
      status: "ACTIVE",
      blockedByUserIds: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    // Participant creates conversation and exchanges messages
    await assertSucceeds(setDoc(doc(alice, "conversations", convId), {
      participantIds: ["farmer_alice", "partner_siliguri"],
      participantNames: { farmer_alice: "Alice", partner_siliguri: "Siliguri Tractors" },
      participantRoles: { farmer_alice: "Farmer", partner_siliguri: "Machinery Dealer" },
      contextType: "MACHINERY",
      contextId: "m1",
      contextTitle: "Power Tiller 12HP",
      lastMessageText: "",
      lastMessageSenderId: "",
      lastMessageAtMillis: now,
      unreadCount: { farmer_alice: 0, partner_siliguri: 0 },
      blockedByUserIds: [],
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(setDoc(doc(alice, "conversations", convId, "messages", "msg_1"), {
      conversationId: convId,
      senderId: "farmer_alice",
      senderName: "Alice",
      text: "Is seasonal rental available in Matigara?",
      attachmentName: "",
      attachmentDownloadUrl: "",
      attachmentMimeType: "",
      clientCreatedAtMillis: now,
      createdAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(stranger, "conversations", convId)));
    await assertFails(setDoc(doc(stranger, "conversations", convId, "messages", "msg_bad"), {
      conversationId: convId,
      senderId: "stranger_charlie",
      senderName: "Charlie",
      text: "Intrusion",
      attachmentName: "",
      attachmentDownloadUrl: "",
      attachmentMimeType: "",
      clientCreatedAtMillis: now,
      createdAt: serverTimestamp(),
    }));

    // Blocking stops further messages
    await assertSucceeds(setDoc(doc(partner, "user_blocks", "partner_siliguri_farmer_alice"), {
      blockerUserId: "partner_siliguri",
      blockedUserId: "farmer_alice",
      blockedUserName: "Alice",
      reason: "Spam",
      createdAtMillis: now,
      createdAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(partner, "conversations", convId), {
      blockedByUserIds: ["partner_siliguri"],
      status: "BLOCKED",
      updatedAt: serverTimestamp(),
    }));
    await assertFails(setDoc(doc(alice, "conversations", convId, "messages", "msg_blocked"), {
      conversationId: convId,
      senderId: "farmer_alice",
      senderName: "Alice",
      text: "Still sending",
      attachmentName: "",
      attachmentDownloadUrl: "",
      attachmentMimeType: "",
      clientCreatedAtMillis: now + 50,
      createdAt: serverTimestamp(),
    }));

    // Quotation request participant boundaries
    await assertSucceeds(setDoc(doc(alice, "quotation_requests", "qt_01"), {
      requesterId: "farmer_alice",
      requesterName: "Alice",
      requesterPhone: "9800001111",
      partnerId: "partner_siliguri",
      partnerName: "Siliguri Tractors",
      contextType: "NURSERY",
      contextId: "prod_1",
      itemTitle: "Darjeeling Mandarin Saplings",
      requestedQty: "200",
      unit: "plants",
      targetPrice: 150,
      location: "Matigara",
      notes: "Bulk farm planting",
      status: "OPEN",
      partnerQuotedPrice: 0,
      partnerResponseNote: "",
      conversationId: convId,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(stranger, "quotation_requests", "qt_01")));
    await assertSucceeds(updateDoc(doc(partner, "quotation_requests", "qt_01"), {
      status: "QUOTED",
      partnerQuotedPrice: 145,
      partnerResponseNote: "Confirmed ₹145 per sapling with delivery",
      updatedAtMillis: now + 200,
      updatedAt: serverTimestamp(),
    }));
  });

  test("Expert consultations allow only approved Agricultural Experts or Admins to submit official advice, and partner reviews enforce transaction verification", async () => {
    const farmer = farmerDb("farmer_alice");
    const nonExpert = farmerDb("farmer_bob");
    const expert = farmerDb("expert_sen");
    const admin = adminDb();
    const now = Date.now();

    // Admin sets up verified Agricultural Expert role + public profile
    await assertSucceeds(setDoc(doc(admin, "user_roles", "expert_sen"), {
      userId: "expert_sen",
      approvedRoles: ["FARMER_CUSTOMER", "AGRICULTURAL_EXPERT"],
      platformVerified: true,
      verifiedBusinessName: "Dr. A. Sen Agronomy Clinic",
      activeDashboardMode: "PARTNER_DASHBOARD",
      updatedByAdminEmail: ADMIN_EMAIL,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(admin, "public_partners", "expert_sen"), {
      userId: "expert_sen",
      businessName: "Dr. A. Sen Agronomy Clinic",
      roles: ["AGRICULTURAL_EXPERT"],
      district: "Jalpaiguri",
      state: "West Bengal",
      platformVerified: true,
      active: true,
      suspended: false,
      ratingAverage: 0.0,
      ratingCount: 0,
      updatedAtMillis: now,
      updatedAt: serverTimestamp(),
    }));

    // Farmer submits OPEN consultation; cannot fabricate expertReply on create
    await assertFails(setDoc(doc(farmer, "expert_consultations", "cons_fake"), {
      farmerId: "farmer_alice",
      cropName: "Boro Paddy",
      symptomDescription: "Yellow leaf curl noticed in 2 bigha plot",
      status: "OPEN",
      expertReply: "Synthetic reply",
      respondedByExpertId: "expert_sen",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(farmer, "expert_consultations", "cons_01"), {
      farmerId: "farmer_alice",
      farmerName: "Alice",
      expertUserId: "expert_sen",
      expertName: "Dr. A. Sen Agronomy Clinic",
      cropName: "Boro Paddy",
      district: "Jalpaiguri",
      symptomDescription: "Yellow leaf streaks and stunted tillers in 2 bigha plot",
      photoName: "",
      photoDownloadUrl: "",
      status: "OPEN",
      expertReply: "",
      respondedByExpertId: "",
      respondedByExpertName: "",
      conversationId: "",
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    // Unapproved user cannot read consultation desk or post expert reply
    await assertFails(getDoc(doc(nonExpert, "expert_consultations", "cons_01")));
    await assertFails(updateDoc(doc(nonExpert, "expert_consultations", "cons_01"), {
      status: "ANSWERED",
      expertReply: "Fake unofficial advice that must fail.",
      respondedByExpertId: "farmer_bob",
      respondedByExpertName: "Bob",
      updatedAtMillis: now + 100,
      updatedAt: serverTimestamp(),
    }));

    // Approved AGRICULTURAL_EXPERT can read & publish verified answer
    await assertSucceeds(getDoc(doc(expert, "expert_consultations", "cons_01")));
    await assertSucceeds(updateDoc(doc(expert, "expert_consultations", "cons_01"), {
      status: "ANSWERED",
      expertReply: "Check potassium levels and apply recommended Tricyclazole foliar spray after rain clears.",
      respondedByExpertId: "expert_sen",
      respondedByExpertName: "Dr. A. Sen Agronomy Clinic",
      updatedAtMillis: now + 500,
      updatedAt: serverTimestamp(),
    }));

    // Transaction-verified review: self-review & missing transactionId rejected; genuine review accepted
    await assertFails(setDoc(doc(expert, "partner_reviews", "rev_self"), {
      partnerId: "expert_sen",
      reviewerUserId: "expert_sen",
      reviewerName: "Dr Sen",
      transactionType: "EXPERT_CONSULTATION",
      transactionId: "cons_01",
      rating: 5,
      comment: "Self five stars",
      verifiedTransaction: true,
      createdAtMillis: now,
      createdAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(farmer, "partner_reviews", "rev_01"), {
      partnerId: "expert_sen",
      reviewerUserId: "farmer_alice",
      reviewerName: "Alice",
      transactionType: "EXPERT_CONSULTATION",
      transactionId: "cons_01",
      rating: 5,
      comment: "Accurate diagnosis saved our paddy nursery.",
      verifiedTransaction: true,
      createdAtMillis: now + 600,
      createdAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(farmer, "public_partners", "expert_sen"), {
      ratingAverage: 5.0,
      ratingCount: 1,
      updatedAtMillis: now + 600,
      updatedAt: serverTimestamp(),
    }));
  });

  test("Crop buyer offers (lastActionByUid), crop orders (disputeReason), and notification preferences sync succeed", async () => {
    const farmer = farmerDb("farmer_alice");
    const buyer = farmerDb("crop_buyer_rahim");

    await assertSucceeds(setDoc(doc(farmer, "produce_listings", "crop_list_01"), {
      farmerId: "farmer_alice",
      farmerName: "Alice",
      product: "Aman Paddy",
      quantity: 15,
      unit: "Quintal",
      expectedPricePerUnit: 2300,
      location: "Matigara, Darjeeling",
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(setDoc(doc(buyer, "buyer_offers", "offer_01"), {
      listingId: "crop_list_01",
      farmerId: "farmer_alice",
      buyerId: "crop_buyer_rahim",
      buyerName: "Rahim Traders",
      buyerType: "Wholesaler",
      buyerPhone: "9830001122",
      offeredPricePerUnit: 2200,
      status: "PENDING",
      lastActionByUid: "crop_buyer_rahim",
      notes: "Pickup within 2 days",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(farmer, "buyer_offers", "offer_01"), {
      status: "COUNTERED",
      counterPricePerUnit: 2260,
      lastActionByUid: "farmer_alice",
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(setDoc(doc(buyer, "orders", "crop_ord_01"), {
      listingId: "crop_list_01",
      farmerId: "farmer_alice",
      farmerName: "Alice",
      buyerId: "crop_buyer_rahim",
      buyerName: "Rahim Traders",
      product: "Aman Paddy",
      quantity: 15,
      unit: "Quintal",
      agreedPricePerUnit: 2260,
      totalAmount: 33900,
      status: "CONFIRMED",
      paymentMethod: "CASH_ON_DELIVERY",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    await assertSucceeds(updateDoc(doc(buyer, "orders", "crop_ord_01"), {
      status: "DISPUTED",
      disputeReason: "Moisture weight variance during mandi check",
      updatedAt: serverTimestamp(),
    }));

    // Preferences-only merge create without pre-existing fcmToken succeeds
    await assertSucceeds(setDoc(doc(farmer, "user_notification_tokens", "farmer_alice"), {
      userId: "farmer_alice",
      notificationsEnabled: true,
      preferences: {
        chatMessages: true,
        cropOffers: true,
        machineryInquiries: true,
        nurseryOrders: true,
        expertReplies: true,
        partnerUpdates: true,
      },
      updatedAt: serverTimestamp(),
    }));
  });
});

describe("Phase 3 Super App Security Rules (Diary, Calendar, Plant Passports, Market Watch, Expert Forum)", () => {
  test("farms, farm_activity_logs, farm_income_logs, and farming_calendar_tasks isolate private user data", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const farmDoc = {
      userId: "farmer_alice",
      name: "Teesta North Plot",
      state: "West Bengal",
      district: "Jalpaiguri",
      areaValue: 2.5,
      areaUnit: "bigha",
      soilType: "LOAM",
      irrigationType: "DRIP",
      latitude: 26.54,
      longitude: 88.72,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(bob, "farms", "farm_spoof"), farmDoc));
    await assertSucceeds(setDoc(doc(alice, "farms", "farm_1"), farmDoc));
    await assertFails(getDoc(doc(bob, "farms", "farm_1")));
    await assertSucceeds(getDoc(doc(alice, "farms", "farm_1")));

    // Backward-compatible crop creation with optional farmId
    await assertSucceeds(setDoc(doc(alice, "farmer_crops", "crop_phase3_1"), {
      farmerId: "farmer_alice",
      farmId: "farm_1",
      cropName: "Tomato",
      plantingDate: "2026-11-20",
      landArea: 2.5,
      landUnit: "bigha",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    const incomeDoc = {
      userId: "farmer_alice",
      farmId: "farm_1",
      cropId: "tomato",
      cropName: "Tomato",
      sourceType: "HARVEST_SALE",
      amount: 14500,
      incomeDateMillis: Date.now(),
      updatedAt: serverTimestamp(),
    };
    await assertSucceeds(setDoc(doc(alice, "farm_income_logs", "inc_1"), incomeDoc));
    await assertFails(getDoc(doc(bob, "farm_income_logs", "inc_1")));

    const taskDoc = {
      userId: "farmer_alice",
      farmId: "farm_1",
      cropId: "tomato",
      title: "Check lower leaves for early blight",
      status: "PENDING",
      scheduledDateMillis: Date.now() + 86400000,
      updatedAt: serverTimestamp(),
    };
    await assertSucceeds(setDoc(doc(alice, "farming_calendar_tasks", "task_1"), taskDoc));
    await assertFails(getDoc(doc(bob, "farming_calendar_tasks", "task_1")));
  });

  test("public_passport_cards strips all customer PII while plant_passports stays private", async () => {
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    await assertSucceeds(setDoc(doc(alice, "plant_passports", "pp_1"), {
      ownerUserId: "farmer_alice",
      publicToken: "pub_tok_9988776655",
      speciesName: "Darjeeling Mandarin Orange",
      varietyName: "Loose Jacket",
      nurseryName: "Sabuj Sathi Nursery",
      wateringIntervalDays: 3,
      verifiedOrigin: true,
      updatedAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(bob, "plant_passports", "pp_1")));

    // Reject public passport card containing PII like customerPhone or deliveryAddress
    await assertFails(setDoc(doc(alice, "public_passport_cards", "pub_tok_9988776655"), {
      ownerUserId: "farmer_alice",
      publicToken: "pub_tok_9988776655",
      speciesName: "Darjeeling Mandarin Orange",
      wateringIntervalDays: 3,
      customerPhone: "9800001111",
      updatedAt: serverTimestamp(),
    }));

    // Accept clean sanitized public passport card and allow signed-in scan
    await assertSucceeds(setDoc(doc(alice, "public_passport_cards", "pub_tok_9988776655"), {
      ownerUserId: "farmer_alice",
      publicToken: "pub_tok_9988776655",
      speciesName: "Darjeeling Mandarin Orange",
      varietyName: "Loose Jacket",
      nurseryName: "Sabuj Sathi Nursery",
      wateringIntervalDays: 3,
      sunlightGuide: "Full Morning Sun",
      verifiedOrigin: true,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(getDoc(doc(bob, "public_passport_cards", "pub_tok_9988776655")));
  });

  test("forum expert answer badge cannot be spoofed and buyer_demand_requests requires verified CROP_BUYER role", async () => {
    const alice = farmerDb("farmer_alice");
    const expert = farmerDb("expert_sen");
    const buyer = farmerDb("buyer_rahim");
    const admin = adminDb();

    await assertSucceeds(setDoc(doc(admin, "user_roles", "expert_sen"), {
      userId: "expert_sen",
      approvedRoles: ["FARMER_CUSTOMER", "AGRICULTURAL_EXPERT"],
      platformVerified: true,
      verifiedBusinessName: "Dr. Anirban Sen Agri Advisory",
      activeDashboardMode: "PARTNER_DASHBOARD",
      updatedByAdminEmail: ADMIN_EMAIL,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(admin, "user_roles", "buyer_rahim"), {
      userId: "buyer_rahim",
      approvedRoles: ["FARMER_CUSTOMER", "CROP_BUYER"],
      platformVerified: true,
      verifiedBusinessName: "Rahim Traders",
      activeDashboardMode: "PARTNER_DASHBOARD",
      updatedByAdminEmail: ADMIN_EMAIL,
      updatedAt: serverTimestamp(),
    }));

    // Farmer post succeeds with optional https imageUrl
    await assertSucceeds(setDoc(doc(alice, "forum_posts", "post_img_1"), {
      ...validPostPayload("farmer_alice"),
      imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/leaf.jpg",
    }));

    // Non-expert spoofing isExpertAnswer == true fails
    await assertFails(setDoc(doc(alice, "forum_posts/post_img_1/comments", "cmt_spoof"), {
      postId: "post_img_1",
      authorId: "farmer_alice",
      authorName: "Alice",
      authorRole: "FARMER",
      content: "Trust me I am an expert",
      moderationStatus: "APPROVED",
      reportCount: 0,
      moderationReason: "",
      isExpertAnswer: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));

    // Approved AGRICULTURAL_EXPERT sets isExpertAnswer == true and marks verifiedExpertCommentId
    await assertSucceeds(setDoc(doc(expert, "forum_posts/post_img_1/comments", "cmt_expert"), {
      postId: "post_img_1",
      authorId: "expert_sen",
      authorName: "Dr. Anirban Sen",
      authorRole: "EXPERT",
      content: "Check underside of lower leaves for pale lesions before choosing biological spray.",
      moderationStatus: "APPROVED",
      reportCount: 0,
      moderationReason: "",
      isExpertAnswer: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(updateDoc(doc(expert, "forum_posts", "post_img_1"), {
      verifiedExpertCommentId: "cmt_expert",
      updatedAt: serverTimestamp(),
    }));

    // Unapproved farmer cannot post buyer_demand_requests; approved CROP_BUYER can
    const demandPayload = {
      buyerId: "farmer_alice",
      buyerName: "Alice",
      cropName: "Tomato",
      quantityText: "20 Quintal",
      targetPricePerUnit: 2400,
      district: "Darjeeling",
      status: "OPEN",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    await assertFails(setDoc(doc(alice, "buyer_demand_requests", "dem_unauth"), demandPayload));
    await assertSucceeds(setDoc(doc(buyer, "buyer_demand_requests", "dem_1"), {
      ...demandPayload,
      buyerId: "buyer_rahim",
      buyerName: "Rahim Traders",
    }));
  });

  test("Agriculture Events: Admin-only creation/moderation & user eventTopics notification sync", async () => {
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const validEvent = {
      titleBn: "উত্তরবঙ্গ কৃষি মেলা",
      titleHi: "उत्तर बंगाल कृषि मेला",
      titleEn: "North Bengal Kisan Mela",
      categoryCode: "EXHIBITION_MELA",
      regionFocusCode: "NORTH_BENGAL",
      dateStatusWire: "DATE_NOT_CONFIRMED",
      confirmedDateIso: "",
      lifecycleStatusWire: "PUBLISHED",
      downloadAllowed: true,
      isFeatured: true,
      officialSourceUrl: "https://matirkatha.net",
      customPhotoUrl: "",
      updatedAt: serverTimestamp(),
    };

    // Unprivileged farmer cannot create or modify agri_events or event_media_assets
    await assertFails(setDoc(doc(alice, "agri_events", "evt_nb_custom_1"), validEvent));

    // Admin can publish valid event
    await assertSucceeds(setDoc(doc(admin, "agri_events", "evt_nb_custom_1"), validEvent));

    // Signed-in farmer can read PUBLISHED event
    await assertSucceeds(getDoc(doc(alice, "agri_events", "evt_nb_custom_1")));

    // Admin creating a DRAFT event is hidden from non-admin read
    await assertSucceeds(setDoc(doc(admin, "agri_events", "evt_nb_draft_1"), {
      ...validEvent,
      lifecycleStatusWire: "DRAFT",
    }));
    await assertFails(getDoc(doc(alice, "agri_events", "evt_nb_draft_1")));

    // Unconfirmed date event with non-empty confirmedDateIso fails validation
    await assertFails(setDoc(doc(admin, "agri_events", "evt_invalid_date"), {
      ...validEvent,
      confirmedDateIso: "2026-11-12",
    }));

    // Gallery photo asset: non-admin fails; admin succeeds; RESTRICTED hidden from farmer
    await assertFails(setDoc(doc(alice, "event_media_assets", "ph_1"), {
      categoryCode: "FARMERS",
      titleEn: "Siliguri Farmers",
      mediaStatusWire: "APPROVED",
      downloadAllowed: true,
      remoteImageUrl: "",
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(setDoc(doc(admin, "event_media_assets", "ph_1"), {
      categoryCode: "FARMERS",
      titleEn: "Siliguri Farmers",
      mediaStatusWire: "RESTRICTED",
      downloadAllowed: false,
      remoteImageUrl: "",
      updatedAt: serverTimestamp(),
    }));
    await assertFails(getDoc(doc(alice, "event_media_assets", "ph_1")));

    // User can save eventTopics map inside user_notification_tokens/{uid}
    await assertSucceeds(setDoc(doc(alice, "user_notification_tokens", "farmer_alice"), {
      userId: "farmer_alice",
      notificationsEnabled: true,
      eventTopics: { awareness_days: true, harvest_festivals: false },
      updatedAt: serverTimestamp(),
    }));
  });
});

describe("Krishak Sathi Administrative Locations & User Favourite Farms Security Rules", () => {
  test("administrativeLocations allows signed-in reads and blocks non-admin writes", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const stateDoc = {
      code: "WB",
      name: "West Bengal",
      nameBn: "পশ্চিমবঙ্গ",
      nameHi: "पश्चिम बंगाल",
      updatedAt: serverTimestamp(),
    };
    const districtDoc = {
      code: "WB_DJ",
      stateCode: "WB",
      name: "Darjeeling",
      latitude: 26.71,
      longitude: 88.4285,
      samplePinPrefix: "734",
      updatedAt: serverTimestamp(),
    };
    const blockDoc = {
      code: "WB_DJ_MATIGARA",
      stateCode: "WB",
      districtCode: "WB_DJ",
      name: "Matigara",
      latitude: 26.7165,
      longitude: 88.3852,
      updatedAt: serverTimestamp(),
    };
    const villageDoc = {
      code: "WB_DJ_MATIGARA_PATHARGHATA",
      stateCode: "WB",
      districtCode: "WB_DJ",
      blockCode: "WB_DJ_MATIGARA",
      name: "Patharghata",
      pinCode: "734010",
      latitude: 26.734,
      longitude: 88.368,
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(alice, "administrativeLocations", "india", "states", "WB"), stateDoc));
    await assertSucceeds(setDoc(doc(admin, "administrativeLocations", "india", "states", "WB"), stateDoc));
    await assertSucceeds(setDoc(doc(admin, "administrativeLocations", "india", "districts", "WB_DJ"), districtDoc));
    await assertSucceeds(setDoc(doc(admin, "administrativeLocations", "india", "blocks", "WB_DJ_MATIGARA"), blockDoc));
    await assertSucceeds(setDoc(doc(admin, "administrativeLocations", "india", "villages", "WB_DJ_MATIGARA_PATHARGHATA"), villageDoc));

    await assertFails(getDocs(collection(anon, "administrativeLocations", "india", "states")));
    await assertSucceeds(getDocs(collection(alice, "administrativeLocations", "india", "states")));
    await assertSucceeds(getDocs(query(collection(alice, "administrativeLocations", "india", "districts"), where("stateCode", "==", "WB"))));
    await assertSucceeds(getDocs(query(collection(alice, "administrativeLocations", "india", "blocks"), where("districtCode", "==", "WB_DJ"))));
    await assertSucceeds(getDocs(query(collection(alice, "administrativeLocations", "india", "villages"), where("blockCode", "==", "WB_DJ_MATIGARA"))));
  });

  test("users/{userId}/favouriteFarms strictly enforces owner isolation, coordinate bounds, and createdAt immutability", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const validFarm = {
      farmName: "Matigara Tea Plot",
      state: "West Bengal",
      district: "Darjeeling",
      block: "Matigara",
      village: "Patharghata",
      stateCode: "WB",
      districtCode: "WB_DJ",
      blockCode: "WB_DJ_MATIGARA",
      villageCode: "WB_DJ_MATIGARA_PATHARGHATA",
      latitude: 26.734,
      longitude: 88.368,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    // Unauthenticated and cross-user writes fail
    await assertFails(setDoc(doc(anon, "users", "farmer_alice", "favouriteFarms", "farm_1"), validFarm));
    await assertFails(setDoc(doc(bob, "users", "farmer_alice", "favouriteFarms", "farm_1"), validFarm));

    // Invalid lat/lon and ghost id field fail
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_bad_lat"), {
      ...validFarm,
      latitude: 110.0,
    }));
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_ghost"), {
      ...validFarm,
      id: "farm_ghost",
      isVerified: true,
    }));

    // Owner create, list, get, partial update, and delete succeed; cross-user reads/updates/deletes fail
    await assertSucceeds(setDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_1"), validFarm));
    await assertSucceeds(getDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_1")));
    await assertSucceeds(getDocs(collection(alice, "users", "farmer_alice", "favouriteFarms")));
    await assertFails(getDoc(doc(bob, "users", "farmer_alice", "favouriteFarms", "farm_1")));
    await assertFails(getDocs(collection(bob, "users", "farmer_alice", "favouriteFarms")));

    await assertSucceeds(updateDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_1"), {
      farmName: "Matigara North Plot",
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_1"), {
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(deleteDoc(doc(bob, "users", "farmer_alice", "favouriteFarms", "farm_1")));
    await assertSucceeds(deleteDoc(doc(alice, "users", "farmer_alice", "favouriteFarms", "farm_1")));
  });
});

describe("Weather Reader Subcollections, Alerts & Cache Security Rules", () => {
  test("users/{userId}/savedLocations enforces owner-only access, bounds, and immutable createdAt", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const validLoc = {
      label: "Siliguri Primary Farm",
      state: "West Bengal",
      district: "Darjeeling",
      locality: "Matigara",
      pinCode: "734010",
      latitude: 26.7271,
      longitude: 88.3953,
      isDefault: true,
      sourceType: "MANUAL_CATALOG",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "users", "farmer_alice", "savedLocations", "loc_siliguri"), validLoc));
    await assertFails(setDoc(doc(bob, "users", "farmer_alice", "savedLocations", "loc_siliguri"), validLoc));
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_bad_coords"), {
      ...validLoc,
      latitude: 95.0,
    }));
    await assertFails(setDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_ghost_id"), {
      ...validLoc,
      id: "loc_ghost_id",
    }));

    await assertSucceeds(setDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_siliguri"), validLoc));
    await assertSucceeds(getDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_siliguri")));
    await assertSucceeds(getDocs(collection(alice, "users", "farmer_alice", "savedLocations")));
    await assertFails(getDoc(doc(bob, "users", "farmer_alice", "savedLocations", "loc_siliguri")));

    await assertSucceeds(updateDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_siliguri"), {
      label: "Siliguri Tea Block",
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_siliguri"), {
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }));
    await assertFails(deleteDoc(doc(bob, "users", "farmer_alice", "savedLocations", "loc_siliguri")));
    await assertSucceeds(deleteDoc(doc(alice, "users", "farmer_alice", "savedLocations", "loc_siliguri")));
  });

  test("users/{userId}/weatherHistory allows owner create/read/delete but blocks updates and cross-user access", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const bob = farmerDb("farmer_bob");

    const validHistory = {
      locationLabel: "Siliguri",
      latitude: 26.7271,
      longitude: 88.3953,
      sourceName: "MET Norway Locationforecast 2.0 (CC BY 4.0)",
      providerTimestampIso: "2026-12-07T18:00:00Z",
      tempC: 24.5,
      precipitationMm: 0.4,
      windSpeedKmh: 7.2,
      fetchedAtMillis: 1765130400000,
      createdAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(anon, "users", "farmer_alice", "weatherHistory", "hist_1"), validHistory));
    await assertFails(setDoc(doc(bob, "users", "farmer_alice", "weatherHistory", "hist_1"), validHistory));
    await assertSucceeds(setDoc(doc(alice, "users", "farmer_alice", "weatherHistory", "hist_1"), validHistory));
    await assertSucceeds(getDoc(doc(alice, "users", "farmer_alice", "weatherHistory", "hist_1")));
    await assertFails(getDoc(doc(bob, "users", "farmer_alice", "weatherHistory", "hist_1")));
    await assertFails(updateDoc(doc(alice, "users", "farmer_alice", "weatherHistory", "hist_1"), {
      tempC: 29.0,
    }));
    await assertSucceeds(deleteDoc(doc(alice, "users", "farmer_alice", "weatherHistory", "hist_1")));
  });

  test("weatherAlerts and weather_cache restrict writes to admin while allowing signed-in reads", async () => {
    const anon = testEnv.unauthenticatedContext().firestore();
    const alice = farmerDb("farmer_alice");
    const admin = adminDb();

    const validAlert = {
      title: "Darjeeling District Thunderstorms Advisory",
      severity: "YELLOW",
      district: "Darjeeling",
      state: "West Bengal",
      sourceName: "India Meteorological Department (IMD)",
      description: "Localized gusty wind bulletin from IMD.",
      validUntilIso: "2026-12-08T18:00:00Z",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(alice, "weatherAlerts", "alert_darj_1"), validAlert));
    await assertFails(setDoc(doc(admin, "weatherAlerts", "alert_bad_sev"), {
      ...validAlert,
      severity: "CRITICAL",
    }));
    await assertSucceeds(setDoc(doc(admin, "weatherAlerts", "alert_darj_1"), validAlert));
    await assertSucceeds(getDoc(doc(alice, "weatherAlerts", "alert_darj_1")));
    await assertFails(getDoc(doc(anon, "weatherAlerts", "alert_darj_1")));
    await assertFails(deleteDoc(doc(alice, "weatherAlerts", "alert_darj_1")));
    await assertSucceeds(deleteDoc(doc(admin, "weatherAlerts", "alert_darj_1")));

    const validCache = {
      coordinateKey: "26.7271,88.3953",
      provider: "MET_NORWAY",
      expiresAtMillis: 1765141200000,
      fetchedAtMillis: 1765130400000,
      etag: "W/\"metno-etag\"",
      lastModified: "Mon, 07 Dec 2026 18:00:00 GMT",
      payloadJson: "{\"properties\":{}}",
      updatedAt: serverTimestamp(),
    };

    await assertFails(setDoc(doc(alice, "weather_cache", "met_no_siliguri"), validCache));
    await assertSucceeds(setDoc(doc(admin, "weather_cache", "met_no_siliguri"), validCache));
    await assertSucceeds(getDoc(doc(alice, "weather_cache", "met_no_siliguri")));
    await assertFails(getDoc(doc(anon, "weather_cache", "met_no_siliguri")));
    await assertSucceeds(updateDoc(doc(admin, "weather_cache", "met_no_siliguri"), {
      expiresAtMillis: 1765152000000,
      updatedAt: serverTimestamp(),
    }));
    await assertSucceeds(deleteDoc(doc(admin, "weather_cache", "met_no_siliguri")));
  });
});









