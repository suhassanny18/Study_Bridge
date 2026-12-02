/**
 * One-time Admin SDK bootstrap script for Study Bridz.
 * Run OUTSIDE the Android app on a trusted administrator workstation.
 *
 * Usage (promote existing Auth user):
 *   GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccount.json \
 *   node scripts/bootstrap-admin.js --email=admin@studybridz.com
 *
 * Or create the first Admin user via env variable (never commit passwords):
 *   GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccount.json \
 *   ADMIN_INITIAL_PASSWORD="StrongTemporaryPassword!" \
 *   node scripts/bootstrap-admin.js --create --email=admin@studybridz.com --name="Visalakshi Medaboyina"
 */

const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

const DATABASE_ID = "ai-studio-android-studybri-4a84ed63-28ed-4859-8713-0d87154042d6";

function parseArgs(argv) {
  const args = {};
  for (const item of argv.slice(2)) {
    if (item === "--create") {
      args.create = true;
    } else if (item.startsWith("--")) {
      const [key, ...rest] = item.slice(2).split("=");
      args[key] = rest.join("=");
    }
  }
  return args;
}

async function main() {
  const args = parseArgs(process.argv);
  const email = (args.email || "").trim().toLowerCase();
  const displayName = (args.name || "Study Bridz Admin").trim();

  if (!email && !args.uid) {
    console.error("Error: Provide --email=<admin-email> or --uid=<firebase-uid>.");
    process.exit(1);
  }

  initializeApp({ credential: applicationDefault() });
  const auth = getAuth();
  const db = getFirestore(DATABASE_ID);

  let userRecord;
  if (args.create) {
    const initialPassword = process.env.ADMIN_INITIAL_PASSWORD;
    if (!initialPassword || initialPassword.length < 10) {
      console.error("Error: Set ADMIN_INITIAL_PASSWORD (>= 10 chars) in environment when using --create.");
      process.exit(1);
    }
    userRecord = await auth.createUser({
      email,
      password: initialPassword,
      displayName,
      emailVerified: true,
      disabled: false,
    });
    console.log(`Created Admin Auth user: ${userRecord.uid}`);
  } else if (args.uid) {
    userRecord = await auth.getUser(args.uid);
  } else {
    userRecord = await auth.getUserByEmail(email);
  }

  await auth.setCustomUserClaims(userRecord.uid, {
    role: "admin",
    status: "Active",
  });
  await auth.revokeRefreshTokens(userRecord.uid);

  await db.collection("admins").doc(userRecord.uid).set(
    {
      adminId: userRecord.uid,
      fullName: userRecord.displayName || displayName,
      email: userRecord.email || email,
      status: "Active",
      bootstrappedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    },
    { merge: true }
  );

  await db.collection("audit_logs").add({
    actorUid: "BOOTSTRAP_CLI",
    actorRole: "system",
    actorEmail: userRecord.email || email,
    action: "BOOTSTRAP_ADMIN",
    targetType: "admins",
    targetId: userRecord.uid,
    details: `Provisioned admin custom claim for ${userRecord.email || userRecord.uid}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  console.log(`Success! Assigned { role: "admin", status: "Active" } to UID=${userRecord.uid} (${userRecord.email}).`);
}

main().catch((err) => {
  console.error("Bootstrap failed:", err);
  process.exit(1);
});
