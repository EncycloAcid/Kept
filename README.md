# Kept — Android Civic Promises App

**Kept** is a native **Kotlin + Jetpack Compose** Android app (`com.kept.civic`, Android 8.0+ / API 26–35) with a TikTok-style vertical feed for tracking public promises made by cities, mayors, presidents, governors, and legislatures—where posting a promise or confirming whether a goal was completed requires a verifiable primary source URL.

## Project Structure
- `android/` — Native Kotlin + Jetpack Compose Android app (`VerticalPager` feed, Material 3 bottom sheets, Civic Seal launcher icons, Firebase Auth & Firestore `kept-db`)
- `firestore.rules` + `firebase-blueprint.json` — Firestore security rules & schema for `kept-db`
- `storage.rules` — Cloud Storage rules for the photos attached to posts
- `firebase.json` + `.firebaserc` — Firebase CLI setup for deploying the rules to project `xerotic-yen-bm2sj`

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

## Deploy the Security Rules
The app talks to Firestore and Cloud Storage directly, so changes to `firestore.rules` and `storage.rules` only take effect once they are deployed. You need [Node.js](https://nodejs.org) and an account with access to the Firebase project.

Sign in once:
```bash
npx firebase-tools login
```

Then, from the repository root, deploy the rules (only the rules; nothing else in the project changes):
```bash
npx firebase-tools deploy --only firestore:rules,storage
```

## Photos on Posts
Each post can carry a photo, picked on the phone or pasted as an `https://` image link. Posts without one fall back to a built-in background.

Pasted links work as soon as the Firestore rules are deployed. Uploading from the phone also needs **Cloud Storage** switched on once: Firebase console → **Storage** → **Get started**. New Firebase projects need the Blaze (pay-as-you-go) plan to create a Storage bucket. Then deploy `storage.rules` as above; until then the app tells people to paste a link instead.

## Map in Explore

Explore shows a real street map drawn with [MapLibre](https://maplibre.org/). Map data comes from [OpenStreetMap](https://www.openstreetmap.org/copyright) and is served free by [OpenFreeMap](https://openfreemap.org/), so there is no API key or account to set up. The dark map style lives in `android/app/src/main/assets/map/kept_dark.json` and is adapted from OpenFreeMap's dark style. The map needs an internet connection, and the attribution ("i") button on the map must stay visible.

Each place's pin sits at the coordinates in `GeoDirectory.kt` and shows how many promises were made there.
