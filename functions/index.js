const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();

const DATABASE_ID = "ai-studio-android-studybri-4a84ed63-28ed-4859-8713-0d87154042d6";
const db = getFirestore(DATABASE_ID);
const auth = getAuth();

const VALID_ROLES = new Set(["student", "employee", "admin"]);
const VALID_STATUSES = new Set(["Active", "Inactive", "Suspended"]);

function requireActiveAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  const token = request.auth.token || {};
  if (token.role !== "admin") {
    throw new HttpsError("permission-denied", "Only verified Admins can perform this action.");
  }
  if (token.status === "Suspended" || token.status === "Inactive") {
    throw new HttpsError("permission-denied", "Your Admin account is not active.");
  }
  return request.auth;
}

async function writeAuditLog({ actorUid, actorRole, actorEmail, action, targetType, targetId, details }) {
  await db.collection("audit_logs").add({
    actorUid: actorUid || "",
    actorRole: actorRole || "",
    actorEmail: actorEmail || "",
    action,
    targetType,
    targetId,
    details,
    createdAt: FieldValue.serverTimestamp(),
  });
}

/**
 * Trusted server-side provisioning for newly registered Student accounts.
 * Assigns canonical custom claim { role: "student", status: "Active" }
 * and creates initial /users/{uid} record in the named Firestore database.
 */
exports.provisionStudentAccount = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in before provisioning a student profile.");
  }

  const uid = request.auth.uid;
  const userRecord = await auth.getUser(uid);
  const existingClaims = userRecord.customClaims || {};

  if (existingClaims.role === "employee" || existingClaims.role === "admin") {
    throw new HttpsError(
      "failed-precondition",
      "Privileged accounts cannot be reprovisioned as student accounts."
    );
  }

  const fullName = String(request.data?.fullName || userRecord.displayName || "Study Bridz Student")
    .trim()
    .slice(0, 100);
  const email = String(userRecord.email || request.data?.email || "")
    .trim()
    .slice(0, 150);

  await auth.setCustomUserClaims(uid, {
    role: "student",
    status: existingClaims.status || "Active",
  });

  const userRef = db.collection("users").doc(uid);
  const existingDoc = await userRef.get();

  if (!existingDoc.exists) {
    await userRef.set({
      userId: uid,
      studentName: fullName || "Study Bridz Student",
      email,
      accountStatus: "Active",
      assignedEmployeeId: "",
      assignedEmployeeName: "",
      counsellingStage: "Initial",
      sharedCounsellorSummary: "",
      scholarshipInterest: true,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else {
    await userRef.update({
      studentName: fullName || existingDoc.get("studentName") || "Study Bridz Student",
      email: email || existingDoc.get("email") || "",
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  await writeAuditLog({
    actorUid: uid,
    actorRole: "student",
    actorEmail: email,
    action: "PROVISION_STUDENT",
    targetType: "users",
    targetId: uid,
    details: `Assigned student role claim for ${email}`,
  });

  return { uid, role: "student", status: "Active" };
});

/**
 * Admin-only callable to create an Employee Auth user, assign custom claim
 * { role: "employee", status: "Active" }, and create /employees/{uid}.
 * Passwords are NEVER stored in Firestore.
 */
exports.createEmployeeAccount = onCall(async (request) => {
  const caller = requireActiveAdmin(request);

  const fullName = String(request.data?.fullName || "").trim().slice(0, 100);
  const email = String(request.data?.email || "").trim().toLowerCase().slice(0, 150);
  const password = String(request.data?.password || "");
  const phone = String(request.data?.phone || "").trim().slice(0, 30);
  const designation = String(request.data?.designation || "Overseas Education Counsellor")
    .trim()
    .slice(0, 100);
  const department = String(request.data?.department || "Counselling")
    .trim()
    .slice(0, 80);

  if (fullName.length < 2) {
    throw new HttpsError("invalid-argument", "Employee full name is required.");
  }
  if (!email.includes("@")) {
    throw new HttpsError("invalid-argument", "A valid employee email address is required.");
  }
  if (password.length < 8) {
    throw new HttpsError("invalid-argument", "Initial password must be at least 8 characters.");
  }

  let newUser;
  try {
    newUser = await auth.createUser({
      email,
      password,
      displayName: fullName,
      emailVerified: true,
      disabled: false,
    });
  } catch (err) {
    throw new HttpsError("already-exists", err.message || "Unable to create employee Auth user.");
  }

  await auth.setCustomUserClaims(newUser.uid, {
    role: "employee",
    status: "Active",
  });

  await db.collection("employees").doc(newUser.uid).set({
    employeeId: newUser.uid,
    fullName,
    email,
    phone,
    designation,
    department,
    status: "Active",
    createdBy: caller.uid,
    assignedStudentCount: 0,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  await writeAuditLog({
    actorUid: caller.uid,
    actorRole: "admin",
    actorEmail: caller.token.email || "",
    action: "CREATE_EMPLOYEE",
    targetType: "employees",
    targetId: newUser.uid,
    details: `Created employee ${fullName} (${email}) - ${designation}`,
  });

  return {
    uid: newUser.uid,
    email,
    fullName,
    designation,
    status: "Active",
  };
});

/**
 * Admin-only callable to activate, deactivate, or suspend a Student or Employee account.
 */
exports.updateUserAccountStatus = onCall(async (request) => {
  const caller = requireActiveAdmin(request);

  const targetUid = String(request.data?.targetUid || "").trim();
  const targetRole = String(request.data?.targetRole || "").trim();
  const newStatus = String(request.data?.newStatus || "").trim();

  if (!targetUid || !VALID_ROLES.has(targetRole) || !VALID_STATUSES.has(newStatus)) {
    throw new HttpsError("invalid-argument", "Invalid targetUid, targetRole, or newStatus.");
  }
  if (targetUid === caller.uid && newStatus !== "Active") {
    throw new HttpsError("failed-precondition", "Admins cannot suspend or deactivate themselves.");
  }

  const targetUser = await auth.getUser(targetUid);
  const existingClaims = targetUser.customClaims || {};
  const preservedRole = existingClaims.role || targetRole;

  await auth.updateUser(targetUid, { disabled: newStatus !== "Active" });
  await auth.setCustomUserClaims(targetUid, {
    role: preservedRole,
    status: newStatus,
  });
  await auth.revokeRefreshTokens(targetUid);

  if (preservedRole === "student") {
    await db.collection("users").doc(targetUid).set(
      {
        accountStatus: newStatus,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else if (preservedRole === "employee") {
    await db.collection("employees").doc(targetUid).set(
      {
        status: newStatus,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorRole: "admin",
    actorEmail: caller.token.email || "",
    action: "UPDATE_ACCOUNT_STATUS",
    targetType: preservedRole,
    targetId: targetUid,
    details: `Changed ${preservedRole} ${targetUid} status to ${newStatus}`,
  });

  return { targetUid, status: newStatus };
});

/**
 * Admin-only callable for authorized role promotion/demotion.
 */
exports.manageUserRole = onCall(async (request) => {
  const caller = requireActiveAdmin(request);

  const targetUid = String(request.data?.targetUid || "").trim();
  const newRole = String(request.data?.newRole || "").trim();

  if (!targetUid || !VALID_ROLES.has(newRole)) {
    throw new HttpsError("invalid-argument", "Valid targetUid and newRole are required.");
  }
  if (targetUid === caller.uid && newRole !== "admin") {
    throw new HttpsError("failed-precondition", "Admins cannot demote their own active Admin role.");
  }

  const targetUser = await auth.getUser(targetUid);
  const existingClaims = targetUser.customClaims || {};
  const status = existingClaims.status || "Active";

  await auth.setCustomUserClaims(targetUid, { role: newRole, status });
  await auth.revokeRefreshTokens(targetUid);

  if (newRole === "employee") {
    const empRef = db.collection("employees").doc(targetUid);
    const snap = await empRef.get();
    if (!snap.exists) {
      await empRef.set({
        employeeId: targetUid,
        fullName: targetUser.displayName || "Study Bridz Counsellor",
        email: targetUser.email || "",
        phone: "",
        designation: "Overseas Education Counsellor",
        department: "Counselling",
        status,
        createdBy: caller.uid,
        assignedStudentCount: 0,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
  }

  await writeAuditLog({
    actorUid: caller.uid,
    actorRole: "admin",
    actorEmail: caller.token.email || "",
    action: "CHANGE_ROLE",
    targetType: "auth",
    targetId: targetUid,
    details: `Updated custom claim role for ${targetUser.email || targetUid} to ${newRole}`,
  });

  return { targetUid, role: newRole, status };
});
