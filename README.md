<div align="center">

<img src="docs/assets/folio-icon.png" alt="Folio App Icon" width="112" height="112" />

# Folio

**Private, offline-first file vault and organiser for Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-34C759?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-007AFF?style=flat-square)](#tech-stack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0A6CFF?style=flat-square)](#tech-stack)
[![License](https://img.shields.io/badge/License-Non--Commercial-FF9500?style=flat-square)](LICENSE)

<br />

<img src="docs/assets/folio-demo.gif" alt="Folio App Demo" width="300" />

</div>

---

## Overview

**Folio** (`com.folio.vault`) stores every imported file and folder exclusively inside the app's private internal sandbox using opaque UUID filenames (`vault_<uuid>.bin`). Your files stay completely hidden from standard Android file managers and gallery apps.

Built with **Kotlin**, **Jetpack Compose**, and a custom **Apple Files-inspired** light & dark design system — no ads, no telemetry, no storage permissions, and no `INTERNET` permission in the offline build.

---

## Features

| Area | Highlights |
| --- | --- |
| **Private Sandbox** | Files streamed into `filesDir/folio_vault/` (`8192`-byte buffer, atomic rename, temp cleanup). Zero `MediaStore`, `READ/WRITE_EXTERNAL_STORAGE`, or `INTERNET` permissions. `allowBackup="false"` with explicit backup exclusions. |
| **Folder & File CRUD** | Unlimited nested folders with breadcrumbs, colour tags, duplicate collision checks, Quick Notes (`.txt`), Grid/List toggle, sort menu, real-time search (current folder or all vault), and multi-select batch actions. |
| **Safe Hierarchy & Trash** | Circular move/copy protection, physical byte duplication on copy, soft-delete **Recently Deleted** preserving `originalParentId`, recursive restore, and permanent deletion removing both Room rows and disk bytes/thumbnails. |
| **Built-in Previews** | Pinch/double-tap zoom image viewer, mutex-guarded `PdfRenderer` PDF viewer, text/code/JSON reader with line-wrap & copy, Media3 ExoPlayer audio/video playback, and explicit `FileProvider` sharing (`FLAG_GRANT_READ_URI_PERMISSION`). |
| **Privacy & Appearance** | System / Light / Dark themes synced with system bars, **Hide Content in App Switcher** (`FLAG_SECURE`), **Biometric / PIN App Lock**, live vault size indicator, and one-tap thumbnail cache clearing. |
| **Encrypted Backup Pipeline** | Streaming **AES-256-GCM** envelope encryptor (`VaultBackupEncryptor`) with an interactive local dry-run test inside **Settings → Google Drive Sync**. |

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (custom light/dark design tokens)
- **Architecture:** MVVM with unidirectional `StateFlow`, Repository pattern, manual `AppContainer` DI
- **Database:** Room with KSP (`2.8.4`)
- **Preferences:** Jetpack DataStore Preferences (`1.2.1`)
- **Navigation:** Navigation Compose (`2.10.2`) with slide + fade transitions
- **Media & Images:** Coil Compose (`2.7.0`), Media3 ExoPlayer & UI (`1.11.2`)
- **Security:** AndroidX Biometric (`1.4.0`), `javax.crypto` AES-256-GCM + PBKDF2-HMAC-SHA256
- **SDK:** `minSdk = 26`, `compileSdk / targetSdk = 37`

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── drawable/            # Adaptive launcher foreground, background, monochrome
│   ├── mipmap-anydpi-v26/   # Adaptive icon definitions
│   ├── values/              # Light base theme, strings, colors
│   ├── values-night/        # Dark base theme
│   └── xml/                 # file_paths.xml, backup_rules.xml, data_extraction_rules.xml
└── java/com/folio/vault/
    ├── AppContainer.kt
    ├── FolioApplication.kt
    ├── MainActivity.kt
    ├── data/
    │   ├── local/           # Room entity/DAO/DB, FileVaultStorageManager, ThumbnailGenerator
    │   ├── repository/      # FolioRepository, SettingsDataStore
    │   └── sync/            # CloudSyncProvider, GoogleDriveSyncStub, VaultBackupEncryptor
    └── ui/
        ├── components/      # FolioTopBar, FolioBottomBar, VaultItemViews, VaultSheets
        ├── navigation/      # FolioNavGraph
        ├── screens/         # Browse, Favourites, Trash, Preview, Settings, DrivePreview, Lock
        ├── theme/           # Colors, Typography, Shapes, Motion
        ├── util/            # Formatters, ShareHelper
        └── viewmodel/       # VaultViewModels
```

---

## Build & Run

```bash
# Run unit tests (repository CRUD, circular move checks, AES-256-GCM encryptor)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## How to Set Up Real Google Drive Encrypted Backup

Folio currently runs **100% offline** with `GoogleDriveSyncStub` wired behind `CloudSyncProvider` and a real local encryption dry-run powered by `VaultBackupEncryptor`. To connect live encrypted backups to Google Drive:

### 1. Create a Google Cloud Project & Enable Drive API
1. Open the [Google Cloud Console](https://console.cloud.google.com/) and create a project (e.g., `Folio Vault Backup`).
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.

### 2. Configure the OAuth Consent Screen
1. Open **Google Auth Platform / OAuth consent screen**.
2. Choose **External** (or **Internal** for Workspace) and enter the app name (`Folio`) and contact email.
3. Add the least-privilege **App Data** scope so Folio only accesses its own hidden app folder:
   - `https://www.googleapis.com/auth/drive.appdata`
   - *(Optional alternative if you want `.folioenc` files visible in Drive UI: `https://www.googleapis.com/auth/drive.file`)*
4. While in **Testing** mode, add your Google account(s) under **Test users**.

### 3. Register an Android OAuth 2.0 Client ID
1. Get your app's SHA-1 signing fingerprint:
   ```bash
   ./gradlew signingReport
   ```
   Copy the `SHA1` value for `debug` (and later your `release` keystore).
2. In Cloud Console, go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**.
3. Choose **Android** and enter:
   - **Package name:** `com.folio.vault`
   - **SHA-1 certificate fingerprint:** the value from `signingReport`

*(Never commit release keystores or OAuth secrets to git.)*

### 4. Add Network Permission & Dependencies
In `app/src/main/AndroidManifest.xml`, add `INTERNET` only for builds with cloud sync enabled:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Add Play Services Auth / Credential Manager (`AuthorizationClient`) and an HTTP client (such as OkHttp) to `gradle/libs.versions.toml` and `app/build.gradle.kts` — ideally inside a separate `cloud` product flavor so the default build stays completely offline.

### 5. Implement `CloudSyncProvider` Using `VaultBackupEncryptor`
Create `GoogleDriveSyncProvider : CloudSyncProvider` in `app/src/main/java/com/folio/vault/data/sync/`:

1. **Authenticate** via `Identity.getAuthorizationClient(context)` requesting `https://www.googleapis.com/auth/drive.appdata` to receive a short-lived OAuth bearer token.
2. **Encrypt before upload** (never upload plaintext or raw filenames):
   - Stream each vault file from `storageManager.resolveVaultFile(storageKey)` through `VaultBackupEncryptor.encryptStream(input, output, passphrase)` into a temp file in `cacheDir/`.
   - Encrypt the Room metadata index (folder tree, names, MIME types, sizes, `storageKey` mappings) into `manifest.folioenc` via `VaultBackupEncryptor.encrypt(...)`.
3. **Upload via Drive REST API v3** (`POST https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart` or `resumable` for large files):
   ```json
   {
     "name": "vault_<uuid>.bin.folioenc",
     "parents": ["appDataFolder"]
   }
   ```
   Include `Authorization: Bearer <access_token>` and delete temporary `.folioenc` files inside a `finally` block.
4. **Restore flow:**
   - List blobs via `GET https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,name,size,modifiedTime)`.
   - Download & decrypt `manifest.folioenc` with `VaultBackupEncryptor.decrypt(...)`.
   - Stream-decrypt each file with `VaultBackupEncryptor.decryptStream(...)` into `filesDir/folio_vault/tmp_*.part`, atomically rename to `vault_<uuid>.bin`, and insert Room records.
5. **Swap in `AppContainer.kt`:** replace `GoogleDriveSyncStub()` with `GoogleDriveSyncProvider(...)`.

### 6. Production Safeguards
- **Wi-Fi Only & Retries:** Schedule syncs with `WorkManager` using `NetworkType.UNMETERED` when Wi-Fi-only is enabled.
- **Passphrase Recovery:** Losing the passphrase makes end-to-end encrypted Drive backups permanently unrecoverable.
- **Delta Sync:** Compare SHA-256 hashes or `updatedAt` timestamps to avoid re-uploading unchanged files.

---

## License

This project is open source for **non-commercial use only**. See [LICENSE](LICENSE) for full terms.
