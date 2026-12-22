# AniFlix

AniFlix is an Android anime-catalog starter built with Kotlin and Jetpack Compose.

## Included in v1 foundation
- Dark neon-inspired interface
- Home screen and sample anime catalog
- Search and genre filters
- Favorites
- Anime detail screen
- Profile and music preference toggle
- Admin entry placeholder
- GitHub Actions workflow that builds a debug APK

## Build
Open this project in Android Studio with JDK 17 and Android SDK 35, then run:

```bash
gradle assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Important production work still required
- Secure admin authentication and a backend API
- Database and cloud storage for anime metadata and licensed media
- Real video playback integration
- Actual background audio service and pause/resume coordination
- Real posters, release schedule and news feed
- Privacy policy, testing and release signing

Only distribute video and music that you own or are licensed to use.
