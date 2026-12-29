# Sweep

Clean, minimal, dark-theme Native Android photo cleaner built with Kotlin and Jetpack Compose.

## Features

- Swipe left to queue a photo in the Recycle Bin and swipe right to keep it
- Instant undo button to return the last swiped photo to the top of the deck
- Resolution badge in the top-left corner and file size in MB in the top-right corner of every photo card
- Confetti animation on keep and shatter particle animation on delete
- Direct permanent deletion from device storage when confirming Delete All in the Recycle Bin (uses All Files Access to bypass Android's 30-day system trash)
- Kept Albums automatically grouped by device folder (All Kept, Camera, Screenshots, etc.) with a full-screen viewer
- Folder filtering and Newest / Largest sorting
- Persistent local SQLite state and lifetime cleanup stats (deleted count, MB freed, file type breakdown)
- Built-in GitHub Releases updater with live download progress and installer handoff

## Permissions

- **All Files Access (`MANAGE_EXTERNAL_STORAGE`)**: Allows Sweep to load device photos and permanently delete Recycle Bin items straight from storage without extra Android confirmation popups.
- **Read Media Images / Read External Storage**: Fallback photo access if you choose not to grant All Files Access (deletes then fall back to Android's system delete prompt).
- **Internet & Request Install Packages**: Used by the in-app updater to check GitHub Releases, download new APKs, and hand them to Android's installer.

## Building Locally

1. Ensure JDK 17/21 and Android SDK (API 37) are installed.
2. Run unit tests:
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest
   ```
3. Build a signed release APK (reads `keystore.properties` in the project root):
   ```powershell
   .\gradlew.bat :app:assembleRelease
   ```
4. Never commit `keystore.properties`, `*.jks`, or `*.keystore` files. They are ignored in `.gitignore`.

## Signed Releases & In-App Updates

The in-app updater checks `https://api.github.com/repos/Jeysi2405/Sweep/releases/latest` and downloads the attached `Sweep-v<version>.apk` asset.

Keep the same release keystore across versions so installed devices can upgrade directly without signature mismatch errors.

To trigger a signed release via GitHub Actions (`.github/workflows/release.yml`), add these repository secrets:

- `KEYSTORE_BASE64`: Base64-encoded contents of your release `.jks` keystore
- `KEYSTORE_PASSWORD`: Keystore password
- `KEY_ALIAS`: Signing key alias
- `KEY_PASSWORD`: Signing key password
