# AniFlix Firebase setup

The Android app is registered in Firebase project `aniflix-b36e4` with package name `com.aniflix.app`. Its Android configuration is already at `app/google-services.json`.

## One-time Firebase Console setup

1. Open the existing Firebase project `aniflix-b36e4`.
2. In Authentication > Sign-in method, enable Email/Password.
3. Create the Cloud Firestore database.
4. Enable Firebase Storage.
5. Keep the Android app package name as `com.aniflix.app`.

## Deploy rules and Cloud Functions

From the repository root, use Firebase CLI signed in to the correct project:

```bash
firebase deploy --only firestore:rules,storage,functions
```

The project alias is already set in `.firebaserc`. Cloud Functions deployment may ask for a billing-enabled Firebase plan; do not enable paid billing unless the account owner/guardian approves it.

## Main admin account

1. In the app, open Profile > Admin panel.
2. Register the main account using `rdja1717@gmail.com`.
3. Open the verification email and verify the address.
4. Sign in again with that account. The app calls the deployed `claimOwner` function.
5. The server checks the verified email and atomically locks the owner role to that Firebase Auth UID in `system/adminBootstrap`.

Do not delete `system/adminBootstrap` or change the owner email in `functions/index.js` casually. The owner password is never stored in the source code.

Other users can register, verify their email, and request admin access. Only the owner can approve or revoke admin roles through the callable backend functions.

## Current app features

The Android app includes the dark AniFlix interface, empty admin-managed catalog, search and genre filters, anime details, Firebase-backed anime catalog, registration/sign-in, admin access requests, anime add/delete, poster, video, and background music upload to Firebase Storage, episode entry (with anime ID selection), Media3 video playback, looping background music that pauses on anime detail/video pages, a Firestore-backed news feed with admin publishing, and local favorites/viewing history.

## Still to finish and test

- Sync favorites and viewing history across accounts and devices (currently stored locally on this device).
- End-to-end Firebase testing, CI build verification, and a tested APK.

## Security and content

- Never put account passwords or Firebase service-account private keys in this repository.
- Firebase Android client configuration is not a substitute for Firestore and Storage security rules.
- Upload and stream only video, poster, and music files that you own or are licensed to distribute.
