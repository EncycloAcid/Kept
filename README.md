# Kept — Civic Promises, Verified by Sources

**Kept** is a TikTok-style vertical feed for tracking public promises made by cities, mayors, presidents, governors, and legislatures—where posting a promise or confirming whether a goal was completed requires a verifiable primary source URL.

## Project Structure
- `android/` — Native **Kotlin + Jetpack Compose** Android app (`com.kept.civic`, minSdk 26 / targetSdk 35)
- `src/` + `server.js` — Web & Cloud Run backend (`https://kept-1002673700437.us-east1.run.app`)
- `firestore.rules` + `firebase-blueprint.json` — Firestore security rules & schema for `kept-db`

## Open & Run in Android Studio
1. Open **Android Studio** → **Open** → select the `android/` folder inside this repository.
2. Let Gradle sync (the repo includes the Gradle Wrapper configured for Gradle 8.8).
3. Connect your Android phone with **USB Debugging** enabled (or start an Android Emulator) and click **Run ▶**.

## Build or Install via CLI (`adb`)
```bash
cd android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
