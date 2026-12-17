# Kept — Android Civic Promises App

**Kept** is a native **Kotlin + Jetpack Compose** Android app (`com.kept.civic`, Android 8.0+ / API 26–35) with a TikTok-style vertical feed for tracking public promises made by cities, mayors, presidents, governors, and legislatures—where posting a promise or confirming whether a goal was completed requires a verifiable primary source URL.

## Project Structure
- `android/` — Native Kotlin + Jetpack Compose Android app (`VerticalPager` feed, Material 3 bottom sheets, Civic Seal launcher icons, Firebase Auth & Firestore `kept-db`)
- `firestore.rules` + `firebase-blueprint.json` — Firestore security rules & schema for `kept-db`

## Open & Run in Android Studio
1. Open **Android Studio** → **Open** → select the `android/` folder inside this repository.
2. Let Gradle sync (Gradle 8.8 Wrapper is included).
3. Connect your Android phone with **USB Debugging** enabled (or start an Android Emulator) and press **Run ▶**.

## Build & Install via CLI (`adb`)
```bash
cd android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
