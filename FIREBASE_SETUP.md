# AniFlix Firebase setup

The Android project now includes Firebase authentication, Firestore catalog access, Storage upload helpers, and a callable Cloud Functions admin-approval backend. Cloud features are not live until a Firebase project is configured and deployed.

## Firebase project

1. Create a Firebase project in the Firebase Console.
2. Register an Android app with package name `com.aniflix.app`.
3. Download `google-services.json` and place it at `app/google-services.json`. Never commit service-account JSON keys.
4. Enable Email/Password Authentication, Firestore Database, and Storage.
5. Publish the repository's `firestore.rules` and `storage.rules`.
6. In Firebase Authentication, create the owner account for `bayramsagatovj@gmail.com`, verify that email, then sign in to the app once.

## Securely initialize the main owner

The repository contains `functions/bootstrap-owner.js`. Run it only in a trusted computer or Cloud Shell that has Firebase Admin SDK Application Default Credentials for this Firebase project:

```bash
cd functions
npm install
cd ..
node functions/bootstrap-owner.js
```

The script assigns the `owner: true` and `admin: true` custom claims only to the fixed, verified owner email. It contains no password or service-account key. Do not run it on an untrusted machine.

## Deploy admin approval functions

From the project root, select your Firebase project with the Firebase CLI, then deploy:

```bash
firebase use YOUR_FIREBASE_PROJECT_ID
firebase deploy --only functions
```

The callable functions `approveAdmin` and `revokeAdmin` check the owner's server-issued custom claim. The Android app never assigns admin claims itself. Only the owner can approve or revoke admin access. Approved users must verify their email first.

## Admin panel

After Firebase is configured, the app supports account registration/sign-in, admin access requests, adding and deleting anime catalog entries, and owner approval of pending admin requests. Anime records are stored in Firestore. Episode/media upload and playback still require the actual licensed media URLs and the remaining player integration.

## Media and copyright

Upload only anime videos, posters, and music that you own or have explicit permission to distribute. A third-party streaming/CDN service may be needed for large video files and reliable playback.

## Build

Add the Firebase Android config, then run the GitHub Actions workflow or build with Android Studio/JDK 17. A successful CI build is not a substitute for testing sign-in, rules, uploads, and playback on a real Android device.
