// Run only in a trusted environment after the owner email has been verified.
// Requires Firebase Application Default Credentials with Firebase Auth admin access.
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

const OWNER_EMAIL = "bayramsagatovj@gmail.com";

async function main() {
  initializeApp();
  const auth = getAuth();
  const user = await auth.getUserByEmail(OWNER_EMAIL);
  if (!user.emailVerified) {
    throw new Error("Owner email must be verified before assigning owner access.");
  }
  await auth.setCustomUserClaims(user.uid, {
    ...(user.customClaims || {}),
    owner: true,
    admin: true
  });
  console.log("Owner role assigned to verified account:", OWNER_EMAIL);
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
