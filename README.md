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

## Filling In From a Link
Paste a news article or official page into any source field (a new promise, a timeline event, a record, a verification) and Kept reads the page on the phone to fill in the headline, a short summary, the publish date, the site name and, for new promises, a photo. It reads the page's own tags (Open Graph, JSON-LD) and falls back to the article's first paragraph. Nothing is sent to any other service. People should check what it fills in before saving. Some sites block automatic reading. Then Kept says so and the fields stay open to type in.

Reading the people, amounts and dates *inside* an article (to build a timeline or money record automatically) would need an AI service or a small server. That is not built yet.

## Built-in Story Sources
The people, timelines, statements, laws and money in the eight built-in stories live in `SeedStoryCatalog.kt` and `SeedPoliticianCatalog.kt`. Every entry links to a real page, official records first and then news reports, and every number shown appears on the linked page. They were checked in December 2026. Where sources disagree, the entry says so. The promise documents themselves (headline, status) are stored in Firestore. The app shows a checked main source for each built-in promise in place of whatever link the document holds.

## Source Ratings, Kept Perspective and Blindspots
Tapping any source in a story opens it in a sheet with two separate panels:

- **Source identity**: the outlet's perspective (Left, Center, Right, Official record, Independent or Not rated) and its type (government, wire service, local news, public radio and so on). These labels come from a fixed, documented list in `OutletDirectory.kt`:
  1. *Official record*: government and public-agency sites (.gov, .mil, gov.xx, gouv.xx, and listed public bodies).
  2. *Left / Center / Right*: only when AllSides publishes a rating for the outlet's online news. Lean Left counts as Left and Lean Right as Right. The ratings were checked in December 2026. A network's rating covers its own news site, not stations it owns.
  3. *Independent*: a nonprofit or member-supported newsroom (public radio and TV, nonprofit news) with no published rating in the list.
  4. *Not rated*: everything else. Kept doesn't guess.
- **Community assessment**: people rate *Relevance*, *Context* and *Accuracy* separately, one rating per person per source, and can change or clear it any time. Ratings are stored in the `source_ratings` collection without names.

Perspective labels describe the outlet, never one article, and they play no part in the ratings. The ratings never change the labels.

Every story has a **Sources** tab. **Kept Perspective** ("Explore how different sources report the same promise") counts the story's sources by perspective and lists coverage observations worked out by fixed rules. **Blindspots** shows which perspectives cover the story and which don't, disputed facts (challenges, corrections and sources whose accuracy raters question), sources that trace back to the same original report (people can name the report a source is based on), and missing information. It says plainly that low coverage doesn't mean a story was suppressed.

The counts only include sources people have added. Finding coverage automatically across outlets would need a news search service (for example GDELT or a paid news API) and a small server to call it. That is not built yet.

Update the list in `OutletDirectory.kt` when an outlet's published rating changes; `CoverageAnalysisTest` checks that every built-in source is listed.

## Politician Profiles
Every person or organization has a profile that connects everything Kept knows about them, on seven tabs:

- **Overview**: a short biography, how many of their promises are kept, in progress, broken or pending (counts only, never a score), the latest three things that happened, their most recent statement or response, who they're connected to, and the perspective mix of every source behind the profile.
- **Promises**: the promises they made, filtered by status, and the stories they're otherwise involved in.
- **Timeline**: one dated history, newest first, of their promises, every development and status check on them, their statements and responses, votes and offices. Each line links to its source and to the promise it's about. Dates are read from the entries themselves ("Dec 2021", "2017").
- **Statements**: their **responses** (answers to a question, a challenge or a status check) and their statements and videos. A statement from a story counts only if they made it; an organization that made a promise also speaks through its officials.
- **Record**, **Connections** and **About**: votes and laws, the connections web, and offices and positions.

When someone adds a statement, response or vote to a profile, they can link it to one of that person's promises. A link is set once and can't be changed later. The rules only accept a link to a public promise. Linked statements and responses also show on the promise's story page under **What was said**. If the promise is later removed, the entry keeps its link; the Kept Archive shows both. All of this is built in the app from data Kept already has (`ProfileHub.kt`).

## Kept Archive
Nothing published on Kept is deleted from the app. The **Archive** tab keeps every promise and everything documented about it: original statements, developments, status changes, statements and responses, records and corrections. Removed items stay, marked as removed. It's built from data the app already loads (`KeptArchive.kt`).

- **Search** matches every word you type across titles, text, people, places, source names and years, so "Wu 2021" or "council funding" both work. Filter by kind (promises, statements, developments, status changes, records, corrections) and by year.
- **By year**: one column per year shows how many entries it holds. Tap a year to see just that year. Entries are dated by when they happened ("Dec 2021"). Items with no date of their own say when they were added ("Added Jan 2026").
- **Archive record**: open any promise (from the archive, or from **Archive record** on its story) to see what was promised and said at the time, every development since (oldest first, removed ones included), and where it stands today: the current status, how many sources back it, and the latest evidence.

What the rules now enforce:

- **Remove, never delete.** "Remove" adds `removedAt`, `removedBy` and `removalReason` and changes nothing else. It can't be undone. The item leaves the feed and stories but stays readable in the archive. A removed promise can't get new evidence, endorsements or ratings.
- **What was published stays as published.** A promise's text, status and source can't be edited after posting (the owner can still change its photo). Other contributions can't be edited either.
- **Revisions keep every version.** Revising a piece of community research must copy the text it replaces into `previousVersions`, exactly. The archive shows each earlier version.
- **Moderators** can remove anyone's contribution from the review sheet, with a written public reason (10+ characters). The archive then shows only that it was removed, when, and why, not what it said.

Saves (endorsements) and source ratings can still be taken back; they're reactions, not records. To erase something for legal or privacy reasons, delete the document in the Firebase console; the app can't.

## Kept Points and Moderation
People earn **Kept Points** only when a moderator accepts their work. Each contribution (a status check, a person or organization, a timeline event, a record, a piece of community research) gets one decision, stored in the `reviews` collection:

| Outcome | Points |
| --- | --- |
| Accepted source | +10 |
| Useful supporting evidence | +15 |
| Verified completion evidence (status checks only) | +25 |
| Substantiated correction | +15 |
| Missing context | +10 |
| Duplicate source | 0 |
| Not accepted | 0 |

Votes, saves and source ratings never add or remove points. Every decision needs a written reason (10 to 500 characters), and it is public. Moderators can't review their own work. Inaccurate work can't be accepted. A decision can be revised, but never deleted: each revision adds a dated line to its history. The security rules enforce all of this, including that the stored points match the outcome.

Each person also has a **reputation** in four separate scores from 0 to 100, worked out from the decisions alone (`Reputation` in `Moderation.kt`):

- **Research**: how deep their accepted work is.
- **Accuracy**: how often their work checks out. Duplicates don't count against it.
- **Integrity**: whether they represent sources honestly. It drops sharply with any misconduct finding.
- **Consistency**: how steady their accepted work is, month after month.

Each score is an average of quality, scaled by how much evidence there is, and the scale levels off quickly, so careful work on 30 contributions outranks thin work on 500. Scores show as *Building* until five contributions have been reviewed.

People see their points, scores and every decision behind them under **You → Kept Points**.

### Adding a moderator
Moderators can only be added in the Firebase console, never from the app:

1. Find the person's UID under **Authentication → Users**.
2. In **Firestore Database** (the `kept-db` database), create a collection named `moderators` if it doesn't exist.
3. Add a document whose ID is that UID. It can be empty; you might add a `name` field for your own records.

**You → Review queue** then appears for them while they are signed in. To remove a moderator, delete their document. Their past decisions stay.
