# AniFlix Firebase setup

The app now has Firebase dependencies, a data layer, and restrictive Firestore/Storage rules. Live cloud features remain inactive until a Firebase project is configured.

## One-time project setup
1. Create a Firebase project in the Firebase Console.
2. Register an Android app with package name `com.aniflix.app`.
3. Download `google-services.json` and place it in `app/google-services.json`. Do not publish private service-account keys.
4. Enable Email/Password Authentication, Firestore Database, and Storage.
5. Publish `firestore.rules` and `storage.rules` from this repository to the Firebase project.
6. Create the administrator user in Firebase Authentication.
7. Assign the Firebase custom claim `admin: true` to that user using a trusted Admin SDK environment. Never let the Android client assign its own admin role.

## Admin security
The app checks the signed-in user's Firebase ID token for the `admin` custom claim. Firestore and Storage rules independently enforce that claim, so hiding the admin screen is not the security boundary.

## Media and copyright
Upload only anime videos, posters, and music that you own or have explicit permission to distribute. Large video libraries may need a dedicated streaming/CDN service and bandwidth budget.

## Build
After adding the Firebase Android config, run the GitHub Actions workflow or build with Android Studio/JDK 17. The APK should only be considered ready after a successful build and device testing.
