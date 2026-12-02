const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_a_uid";
const STUDENT_B = "student_b_uid";
const EMPLOYEE_A = "employee_a_uid";
const EMPLOYEE_B = "employee_b_uid";
const ADMIN_UID = "admin_uid_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function studentCtx(uid, extra = {}) {
  return testEnv.authenticatedContext(uid, { role: "student", status: "Active", ...extra }).firestore();
}

function employeeCtx(uid, extra = {}) {
  return testEnv.authenticatedContext(uid, { role: "employee", status: "Active", ...extra }).firestore();
}

function adminCtx(uid = ADMIN_UID, extra = {}) {
  return testEnv.authenticatedContext(uid, { role: "admin", status: "Active", ...extra }).firestore();
}

async function seedAssignedStudentAndEmployee() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection("employees").doc(EMPLOYEE_A).set({
      employeeId: EMPLOYEE_A,
      fullName: "Counsellor Priya",
      email: "priya@studybridz.com",
      status: "Active",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("employees").doc(EMPLOYEE_B).set({
      employeeId: EMPLOYEE_B,
      fullName: "Counsellor Kiran",
      email: "kiran@studybridz.com",
      status: "Active",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      studentName: "Ananya Rao",
      email: "ananya@example.com",
      assignedEmployeeId: EMPLOYEE_A,
      assignedEmployeeName: "Counsellor Priya",
      accountStatus: "Active",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(STUDENT_B).set({
      userId: STUDENT_B,
      studentName: "Rahul Verma",
      email: "rahul@example.com",
      assignedEmployeeId: EMPLOYEE_B,
      assignedEmployeeName: "Counsellor Kiran",
      accountStatus: "Active",
      createdAt: past,
      updatedAt: past,
    });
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

// --- TEST 8: Unauthenticated rejection ---
test("8. Unauthenticated access is rejected across all Study Bridz collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(STUDENT_A).get());
  await assertFails(
    unauthDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      studentName: "Alice",
      email: "alice@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).collection("messages").get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).collection("shortlist").get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).collection("roadmap_stages").get());
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).collection("leads").get());
  await assertFails(unauthDb.collection("employees").doc(EMPLOYEE_A).get());
  await assertFails(unauthDb.collection("applications").get());
  await assertFails(unauthDb.collection("documents").get());
  await assertFails(unauthDb.collection("system_settings").doc("global").get());
  await assertFails(unauthDb.collection("audit_logs").get());
});

// --- TEST 1 & 9: Student profile ownership, role immutability, ghost fields ---
test("1 & 9. Student A cannot read Student B profile, cannot change role/assignedEmployeeId/accountStatus", async () => {
  const aliceDb = studentCtx(STUDENT_A);
  const bobDb = studentCtx(STUDENT_B);
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      studentName: "Ananya Rao",
      email: "ananya@example.com",
      preferredCountry: "Germany",
      scholarshipInterest: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).update({
      cgpaOrPercentage: "8.4 CGPA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 1. Student A cannot read or update Student B's profile
  await assertSucceeds(
    bobDb.collection("users").doc(STUDENT_B).set({
      userId: STUDENT_B,
      studentName: "Rahul Verma",
      email: "rahul@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(aliceDb.collection("users").doc(STUDENT_B).get());
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_B).update({
      studentName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 9. Student cannot inject role/isAdmin or tamper with accountStatus/assignedEmployeeId
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      accountStatus: "Suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      assignedEmployeeId: EMPLOYEE_A,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- TEST 2: Roadmap isolation & ownership ---
test("2. Student A cannot update Student B roadmap; shortlist & roadmap owner CRUD works", async () => {
  await seedAssignedStudentAndEmployee();
  const aliceDb = studentCtx(STUDENT_A);
  const bobDb = studentCtx(STUDENT_B);
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("shortlist").doc("uni_1").set({
      userId: STUDENT_A,
      universityName: "Technical University of Munich",
      countryCity: "Germany, Munich",
      courseName: "M.Sc. Informatics",
      category: "Ambitious",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(STUDENT_B).collection("roadmap_stages").doc("stage_1").set({
      userId: STUDENT_B,
      stageNumber: 1,
      title: "Profile Evaluation",
      summary: "Review CGPA and budget",
      timeline: "12 months before intake",
      tasks: ["Check CGPA conversion", "Confirm budget"],
      completedTasks: [],
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Student A cannot read or update Student B's roadmap
  await assertFails(aliceDb.collection("users").doc(STUDENT_B).collection("roadmap_stages").doc("stage_1").get());
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_B).collection("roadmap_stages").doc("stage_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- TEST 3: Document isolation & review integrity ---
test("3. Student A cannot access Student B documents or self-verify documents", async () => {
  await seedAssignedStudentAndEmployee();
  const aliceDb = studentCtx(STUDENT_A);
  const bobDb = studentCtx(STUDENT_B);
  const empADb = employeeCtx(EMPLOYEE_A);
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("documents").doc("doc_b1").set({
      studentId: STUDENT_B,
      studentName: "Rahul Verma",
      assignedEmployeeId: EMPLOYEE_B,
      category: "Passport",
      fileName: "passport.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 250000,
      storagePath: `student_documents/${STUDENT_B}/doc_b1/passport.pdf`,
      downloadUrl: "https://example.invalid/passport.pdf",
      status: "Pending",
      rejectionReason: "",
      reviewedBy: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Student A cannot read Student B's document
  await assertFails(aliceDb.collection("documents").doc("doc_b1").get());

  // Student A cannot create a pre-Verified document
  await assertFails(
    aliceDb.collection("documents").doc("doc_a_fake").set({
      studentId: STUDENT_A,
      studentName: "Ananya Rao",
      assignedEmployeeId: EMPLOYEE_A,
      category: "Passport",
      fileName: "passport.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 120000,
      status: "Verified",
      reviewedBy: EMPLOYEE_A,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Student A uploads Pending doc, then assigned Employee A reviews & verifies it
  await assertSucceeds(
    aliceDb.collection("documents").doc("doc_a1").set({
      studentId: STUDENT_A,
      studentName: "Ananya Rao",
      assignedEmployeeId: EMPLOYEE_A,
      category: "Academic transcripts",
      fileName: "transcripts.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 300000,
      status: "Pending",
      reviewedBy: "",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    empADb.collection("documents").doc("doc_a1").update({
      status: "Verified",
      rejectionReason: "",
      reviewedBy: EMPLOYEE_A,
      reviewedByName: "Counsellor Priya",
      reviewedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- TEST 4: Employee A cannot access Student B assigned to Employee B ---
test("4. Employee A cannot access students, notes, leads, or applications assigned to Employee B", async () => {
  await seedAssignedStudentAndEmployee();
  const empADb = employeeCtx(EMPLOYEE_A);
  const empBDb = employeeCtx(EMPLOYEE_B);
  const past = new Date(Date.now() - 2000);

  // Employee A CAN read Student A and create internal notes for Student A
  await assertSucceeds(empADb.collection("users").doc(STUDENT_A).get());
  await assertSucceeds(
    empADb.collection("users").doc(STUDENT_A).collection("internal_notes").doc("note_1").set({
      studentId: STUDENT_A,
      authorId: EMPLOYEE_A,
      authorName: "Counsellor Priya",
      content: "Strong CGPA, needs IELTS 6.5+",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Student A CANNOT read Employee internal notes
  const aliceDb = studentCtx(STUDENT_A);
  await assertFails(aliceDb.collection("users").doc(STUDENT_A).collection("internal_notes").doc("note_1").get());

  // Employee A CANNOT read Student B, Student B's internal notes, or Student B's applications
  await assertFails(empADb.collection("users").doc(STUDENT_B).get());
  await assertFails(empADb.collection("users").doc(STUDENT_B).collection("internal_notes").get());

  await assertSucceeds(
    empBDb.collection("applications").doc("app_b1").set({
      studentId: STUDENT_B,
      studentName: "Rahul Verma",
      assignedEmployeeId: EMPLOYEE_B,
      universityName: "University of Melbourne",
      courseName: "Master of IT",
      country: "Australia",
      status: "Preparing",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(empADb.collection("applications").doc("app_b1").get());
  await assertFails(
    empADb.collection("applications").doc("app_b1").update({
      status: "Submitted",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- TEST 5, 6, 10: Employee cannot self-promote, create employees, or edit admin settings ---
test("5, 6 & 10. Employee cannot self-assign Admin, create employees, or modify admin settings/audit logs", async () => {
  await seedAssignedStudentAndEmployee();
  const empADb = employeeCtx(EMPLOYEE_A);
  const past = new Date(Date.now() - 2000);

  // 5. Cannot write /admins or reassign student
  await assertFails(
    empADb.collection("admins").doc(EMPLOYEE_A).set({
      adminId: EMPLOYEE_A,
      email: "priya@studybridz.com",
      createdAt: past,
    })
  );
  await assertFails(
    empADb.collection("users").doc(STUDENT_A).update({
      assignedEmployeeId: EMPLOYEE_B,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 6. Employee cannot create another employee account
  await assertFails(
    empADb.collection("employees").doc("new_emp_uid").set({
      employeeId: "new_emp_uid",
      fullName: "Rogue Employee",
      email: "rogue@studybridz.com",
      status: "Active",
      createdAt: past,
      updatedAt: past,
    })
  );

  // 10. Employee cannot modify system_settings, catalogue, or audit_logs
  await assertFails(
    empADb.collection("system_settings").doc("global").set({
      consultancyName: "Hacked Bridz",
      updatedAt: past,
    })
  );
  await assertFails(
    empADb.collection("catalogue_countries").doc("usa").set({
      name: "USA",
      active: true,
    })
  );
  await assertFails(
    empADb.collection("audit_logs").doc("log_fake").set({
      actorUid: EMPLOYEE_A,
      action: "FAKE",
      createdAt: past,
    })
  );
});

// --- TEST 7: Admin authorized organization-wide access ---
test("7. Admin can access org-wide records, assign students/leads, update settings, and log immutable audits", async () => {
  await seedAssignedStudentAndEmployee();
  const adminDb = adminCtx();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("employees").get());
  await assertSucceeds(
    adminDb.collection("users").doc(STUDENT_A).update({
      assignedEmployeeId: EMPLOYEE_B,
      assignedEmployeeName: "Counsellor Kiran",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("system_settings").doc("global").set({
      consultancyName: "Study Bridz",
      supportPhone: "+91 9609123456",
      allowStudentSelfRegistration: true,
      updatedBy: ADMIN_UID,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("audit_1").set({
      actorUid: ADMIN_UID,
      actorRole: "admin",
      action: "ASSIGN_STUDENT",
      targetId: STUDENT_A,
      createdAt: past,
    })
  );
  // Audit logs are immutable even to Admins
  await assertFails(adminDb.collection("audit_logs").doc("audit_1").delete());
});

// --- SUSPENDED USER CHECK ---
test("Suspended student or employee is denied protected reads and writes", async () => {
  await seedAssignedStudentAndEmployee();
  const suspendedStudentDb = studentCtx(STUDENT_A, { status: "Suspended" });
  const suspendedEmployeeDb = employeeCtx(EMPLOYEE_A, { status: "Suspended" });

  await assertFails(suspendedStudentDb.collection("users").doc(STUDENT_A).get());
  await assertFails(suspendedEmployeeDb.collection("users").doc(STUDENT_A).get());
});

// --- PRESERVED LEGACY TESTS ---
test("Preserved: Chat messages & CounsellingLead validation work for active student", async () => {
  const aliceDb = studentCtx(STUDENT_A);
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("messages").doc("msg_1").set({
      userId: STUDENT_A,
      role: "model",
      text: "Hello! Welcome to Study Bridz!",
      timestampMs: 1700000000000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).collection("messages").doc("msg_bad").set({
      id: "msg_bad",
      userId: STUDENT_A,
      role: "user",
      text: "Should fail because @DocumentId id key is forbidden",
      timestampMs: 1700000001000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("leads").doc("lead_1").set({
      userId: STUDENT_A,
      studentName: "Ananya Rao",
      phone: "+91 9876543210",
      email: "ananya@example.com",
      preferredCourse: "M.Sc. Computer Science",
      preferredCountry: "Germany",
      counsellingInterest: "SOP & Admission guidance",
      leadStatus: "New",
      consentGiven: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).collection("leads").doc("lead_2").set({
      userId: STUDENT_A,
      studentName: "Ananya Rao",
      phone: "+91 9876543210",
      email: "ananya@example.com",
      preferredCourse: "M.Sc. CS",
      preferredCountry: "Germany",
      counsellingInterest: "SOP",
      leadStatus: "New",
      consentGiven: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});
