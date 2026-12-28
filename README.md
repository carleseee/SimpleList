# Simple List

<p>
  <img src="site/logo.png" width="96" alt="Simple List icon" />
</p>

> Lists, to-dos and notes — private or shared.

<p align="center">
  <img src="site/screenshots/lists.png" width="250" alt="Simple List — Lists screen" />
  <img src="site/screenshots/todos.png" width="250" alt="Simple List — To-Do screen" />
  <img src="site/screenshots/notes.png" width="250" alt="Simple List — Notes screen" />
</p>

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20%28API%2024%2B%29-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](https://kotlinlang.org)
[![Material 3](https://img.shields.io/badge/UI-Material%203%20Expressive-6750A4.svg)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28.svg?logo=firebase&logoColor=black)](https://firebase.google.com)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-Buy%20me%20a%20coffee-FF5E5B.svg?logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

**Simple List** is an open-source Android app for lists, to-dos and notes, built with Jetpack Compose and Material 3. Lists are just names with a check mark, to-dos support due dates, reminders and subtasks, and notes can hold text plus encrypted images and file attachments. Everything is private by default, encrypted on the device and synced with Cloud Firestore when you sign in with Google; guest mode works locally without an account.

---

## Features

- **Lists**: multiple lists, items with name and check mark, drag to reorder, completed section, bulk actions, undo, share via link or text.
- **To-Do**: multiple lists, due date and time, priorities, notes, subtasks, recurring tasks (daily/weekly/monthly), snooze and local reminders, calendar month view.
- **Notes**: adaptive grid, search, private/shared filters, pinned notes, drag to reorder, multi-select, full-height editor with conflict handling.
- **Images and attachments in notes**: up to 10 attachments per note (images compressed to JPEG, max 10 MB each, automatically split into encrypted chunks in Firestore), encrypted end-to-end and stored in Firestore; in-app image viewer and system viewer for files.
- **Google Calendar sync**: optional; tasks with a due date become events in the primary Google Calendar (all-day or 30-minute events) and stay updated or are removed automatically.
- **Sharing**: send any list, to-do list or note as an invite link (`https://simplelist-app-2026.firebaseapp.com/import.html#…`) to add the recipient as a live participant, or as a plain text copy. Participants can add, edit and remove content; the owner manages or removes participants from the avatars or the item menu, and a participant can leave at any time.
- **End-to-end encryption**: AES-256-GCM for all content, per-device RSA keys in the Android Keystore, per-object AES keys and a personal recovery phrase.
- **Google Drive backup**: the recovery phrase is stored in the app's private Drive App Data folder and restored automatically.
- **Guest mode**: local-only data, no account required.
- **Material 3 Expressive UI**: light, dark and AMOLED themes, accent palette with extra colours, floating bottom dock with a single “+” action.
- **9 languages**: Italian, English, French, German, Spanish, Russian, Chinese, Japanese and Polish.
- **In-app updates**: checks GitHub releases when a public repository and release are available.

---

## Tech stack

- Kotlin, Jetpack Compose, Material 3 Expressive
- Firebase Authentication (Google Sign-In), Cloud Firestore, Firebase App Check (optional)
- Google Drive App Data API, Google Calendar API
- Android Keystore (RSA device keys, AES-GCM local key cache), AES-256-GCM content encryption
- Gradle 9 / Android Gradle Plugin 9.5, `compileSdk` / `targetSdk` 37, `minSdk` 24

---

## Build

### Requirements

- Android Studio compatible with Android Gradle Plugin 9.5.x
- JDK 17+ (`JAVA_HOME` set)
- Android SDK with API 37

### Commands

```bash
# Debug APK
./gradlew assembleDebug

# Unit tests
./gradlew testDebugUnitTest

# Android Lint
./gradlew lintDebug

# Release APK (signed when env vars are provided)
./gradlew assembleRelease
```

Debug output: `app/build/outputs/apk/debug/app-debug.apk`.

Release output: `app/release/SimpleList-1.0.0.apk` (R8 minified and resource-shrunk). Release signing is read from environment variables: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

The in-app updater repository defaults to `carleseee/SimpleList` and can be overridden at build time:

```bash
./gradlew assembleDebug -PsimpleListUpdateRepo=owner/repository
```

Without `app/google-services.json` the build generates a placeholder Firebase configuration so the project compiles and works in guest mode.

---

## Firebase setup (for your own backend)

1. Create a Firebase project and Android app `com.carlese.simplelist.app`; add your debug/release SHA-1 fingerprints and place `google-services.json` in `app/`.
2. Enable **Google Sign-In** in Firebase Authentication.
3. Create a **Cloud Firestore** database and publish [`firestore.rules`](firestore.rules).
4. Enable the **Google Drive API** and add the `https://www.googleapis.com/auth/drive.appdata` scope (automatic backup).
5. Enable the **Google Calendar API** and add the `https://www.googleapis.com/auth/calendar.events` scope (Calendar sync).
6. Configure the OAuth consent screen with your homepage, privacy policy URL and authorized domain; App Check is optional.

The hosted website, privacy policy and import landing page live in [`site/`](site/) and are deployed with Firebase Hosting (`firebase.json`).

---

## Security and privacy

- **No analytics, ads or tracking.**
- List items, to-dos, subtasks, dates, priorities, notes, attachment metadata and attachment content are encrypted on-device with AES-256-GCM before being sent to Firestore.
- Object keys are wrapped per member device with RSA keys held in the Android Keystore; the owner's key is also wrapped with a personal vault key protected by a recovery phrase (backed up to Drive App Data).
- Firestore security rules restrict every document and subcollection to its owner and members.
- Invite links carry the object encryption key only in the URL fragment, so the hosting server never receives it; anyone who gets the link can join until the owner removes them.
- Guest data never leaves the device.
- Local app data is excluded from Android system backups; `google-services.json`, keystores and `local.properties` are git-ignored.

Website: https://simplelist-app-2026.firebaseapp.com/ · Privacy policy: https://simplelist-app-2026.firebaseapp.com/privacy.html

> The recovery phrase in Drive is protected by your Google account, not by a separate password. People you share an item with can read it by design; removing access does not erase data they already downloaded.

---

## Project structure

```text
app/src/main/java/com/carlese/simplelist/app/
├── MainActivity.kt              # App shell, pager, bottom dock, consent/import handling
├── data/
│   ├── model/                   # Data classes, import payload codec, attachments
│   ├── repository/              # Firestore/Guest repository, auth, preferences
│   ├── security/                # E2EE, object keys, vault and recovery
│   ├── backup/                  # Google Drive App Data backup/restore
│   ├── calendar/                # Google Calendar sync and event mapping
│   └── firebase/                # App Check and Firestore error handling
├── ui/
│   ├── components/              # Dock, sheets, headers, state cards, shared widgets
│   ├── screens/                 # Lists, To-Do, Notes, Settings, Auth, update dialog
│   ├── theme/                   # Colour palette, container colours, typography
│   └── viewmodel/               # State and coordination
└── util/                        # Dates, ordering, reminders, attachment picker
app/src/test/                    # Unit tests
site/                            # Website, privacy policy, import landing page
firestore.rules                  # Firestore security rules
```

---

## Support

If you find **Simple List** useful, you can support development on Ko-fi:

[![Donate on Ko-fi](https://img.shields.io/badge/Donate%20on%20Ko--fi-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/carlese)

---

## License

Released under the **MIT** license. See [LICENSE](LICENSE).

---

## Feedback

Found a bug or have a feature request? Open an issue or a pull request on [GitHub](https://github.com/carleseee/SimpleList).
