const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();

function requireOwner(request) {
  if (!request.auth || request.auth.token.owner !== true) {
    throw new HttpsError("permission-denied", "Faqat asosiy admin bu amalni bajarishi mumkin.");
  }
}

exports.approveAdmin = onCall(async (request) => {
  requireOwner(request);
  const uid = String(request.data?.uid || "").trim();
  if (!uid) throw new HttpsError("invalid-argument", "Foydalanuvchi IDsi kerak.");

  const auth = getAuth();
  const target = await auth.getUser(uid);
  if (!target.emailVerified) {
    throw new HttpsError("failed-precondition", "Avval foydalanuvchi emailini tasdiqlashi kerak.");
  }
  if (target.customClaims?.owner === true) {
    throw new HttpsError("failed-precondition", "Asosiy admin rolini o'zgartirib bo'lmaydi.");
  }

  await auth.setCustomUserClaims(uid, { ...(target.customClaims || {}), admin: true });
  await getFirestore().collection("adminRequests").doc(uid).set({
    uid, email: target.email || "", status: "approved",
    reviewedAt: FieldValue.serverTimestamp(), reviewedBy: request.auth.uid
  }, { merge: true });
  return { ok: true };
});

exports.revokeAdmin = onCall(async (request) => {
  requireOwner(request);
  const uid = String(request.data?.uid || "").trim();
  if (!uid) throw new HttpsError("invalid-argument", "Foydalanuvchi IDsi kerak.");

  const auth = getAuth();
  const target = await auth.getUser(uid);
  if (target.customClaims?.owner === true) {
    throw new HttpsError("failed-precondition", "Asosiy admin rolini bekor qilib bo'lmaydi.");
  }
  const claims = { ...(target.customClaims || {}) };
  delete claims.admin;
  await auth.setCustomUserClaims(uid, claims);
  await getFirestore().collection("adminRequests").doc(uid).set({
    uid, email: target.email || "", status: "revoked",
    reviewedAt: FieldValue.serverTimestamp(), reviewedBy: request.auth.uid
  }, { merge: true });
  return { ok: true };
});
