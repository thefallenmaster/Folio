# Folio

**Folio** (`com.folio.vault`) is a private, offline-first Android file vault and organiser built with Kotlin, Jetpack Compose, and Material 3 (styled with a calm, Apple Files-inspired interface).

Every imported file is stored exclusively inside the app's private internal sandbox using opaque UUID filenames, keeping files hidden from standard Android file managers and gallery apps.

---

## Features

- **Private Internal Sandbox Storage**
  - Stores imported files in `context.filesDir/folio_vault/` as `vault_<uuid>.bin` (buffered `8192`-byte streaming on `Dispatchers.IO`, atomic rename, temp file cleanup on failure/cancellation).
  - Keeps display names, extensions, MIME types, sizes, tags, favourites, and folder hierarchy strictly inside Room.
  - Zero storage permissions (`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`), zero `MediaStore`/`MediaScannerConnection` exposure, and no `INTERNET` permission in the offline build.
  - Hardened backups: `android:allowBackup="false"` plus explicit exclusions in `backup_rules.xml` and `data_extraction_rules.xml`.
  - Uses Android's Storage Access Framework (`OpenMultipleDocuments`) for imports and `FileProvider` (`FLAG_GRANT_READ_URI_PERMISSION`) only when the user explicitly taps **Share** or **Open with Another App**.
- **Complete Folder & File CRUD**
  - Unlimited nested folders with scrollable breadcrumbs, duplicate collision handling, and illegal-character validation.
  - Grid (3-column) and List (inset grouped) views with sorting by Name, Date Modified, Date Added, Size, and Kind (Ascending/Descending).
  - Real-time search scoped to either the current folder or the entire vault.
  - Multi-select batch Favourite, Move, Copy, and Delete.
  - Circular hierarchy guardrail blocking moving or copying a folder into itself or its subfolders.
  - Soft-delete **Recently Deleted** (Trash) preserving `originalParentId`, recursive restore (falling back to root if the original parent was deleted), and permanent deletion removing both Room rows and physical bytes/thumbnails.
- **Built-in Private Previews**
  - **Images:** Pinch-to-zoom, double-tap zoom, and pan.
  - **PDFs:** Mutex-guarded lazy page rendering with `android.graphics.pdf.PdfRenderer`.
  - **Text / Code / Markdown / JSON:** Scrollable reader with line-wrap toggle and copy button.
  - **Audio / Video:** Inline playback powered by Media3 ExoPlayer.
  - **Other formats:** Metadata card with explicit **Open with Another App** / **Share** actions.
- **Privacy & Appearance Settings**
  - Theme selector (**System / Light / Dark**) synced dynamically with Android status/navigation bars.
  - **Hide Content in App Switcher** (`WindowManager.LayoutParams.FLAG_SECURE`).
  - **App Lock (Biometric / Device PIN)** via `androidx.biometric:biometric`.
  - Live vault storage usage, thumbnail cache size, and one-tap **Clear Thumbnail Cache**.
- **Encrypted Backup Pipeline (Local Dry-Run Ready)**
  - Includes `VaultBackupEncryptor`, a streaming **AES-256-GCM** envelope encryptor (`FOLIOE2E` header, random 16-byte salt, PBKDF2-HMAC-SHA256 100k iterations, random 12-byte IV, 128-bit auth tag).
  - Run an interactive dry-run from **Settings → Google Drive Sync → Test Encrypted Upload (Dry-Run)** to encrypt vault files, confirm SHA-256 round-trip decryption, verify wrong-passphrase rejection, and wipe temp files immediately.

---

## Tech Stack

- **Language / UI:** Kotlin, Jetpack Compose, Material 3 (custom Apple-inspired design tokens)
- **Architecture:** MVVM with unidirectional `StateFlow` UI state, Repository pattern, manual `AppContainer` DI
- **Database:** Room with KSP (`2.8.4`)
- **Preferences:** Jetpack DataStore Preferences (`1.2.1`)
- **Navigation:** Navigation Compose (`2.10.2`) with slide + fade transitions
- **Media / Images:** Coil Compose (`2.7.0`), Media3 ExoPlayer & UI (`1.11.2`)
- **Security:** AndroidX Biometric (`1.4.0`), `javax.crypto` AES-256-GCM + PBKDF2-HMAC-SHA256
- **SDK:** `minSdk = 26`, `compileSdk / targetSdk = 37`

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── drawable/          # Adaptive launcher foreground, background, monochrome
│   ├── mipmap-anydpi-v26/ # Adaptive icon definitions
│   ├── values/            # Light base theme, strings, colors
│   ├── values-night/      # Dark base theme
│   └── xml/               # file_paths.xml, backup_rules.xml, data_extraction_rules.xml
└── java/com/folio/vault/
    ├── AppContainer.kt
    ├── FolioApplication.kt
    ├── MainActivity.kt
    ├── data/
    │   ├── local/         # Room entity/DAO/DB, FileVaultStorageManager, ThumbnailGenerator
    │   ├── repository/    # FolioRepository, SettingsDataStore
    │   └── sync/          # CloudSyncProvider, GoogleDriveSyncStub, VaultBackupEncryptor
    └── ui/
        ├── components/    # FolioTopBar, FolioBottomBar, VaultItemViews, VaultSheets
        ├── navigation/    # FolioNavGraph
        ├── screens/       # Browse, Favourites, Trash, Preview, Settings, DrivePreview, Lock
        ├── theme/         # Colors, Typography, Shapes, Motion
        ├── util/          # Formatters, ShareHelper
        └── viewmodel/     # VaultViewModels
```

---

## Build & Run

```bash
# Run unit tests (repository CRUD, circular move checks, AES-256-GCM encryptor)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output APK location: `app/build/outputs/apk/debug/app-debug.apk`.

---

## How to Set Up Real Google Drive Encrypted Backup

Right now, Folio ships **100% offline** with `GoogleDriveSyncStub` wired behind `CloudSyncProvider` and a real local encryption dry-run powered by `VaultBackupEncryptor`. To connect live uploads to Google Drive:

### 1. Create a Google Cloud Project & Enable Drive API
1. Open the [Google Cloud Console](https://console.cloud.google.com/) and create a new project (e.g., `Folio Vault Backup`).
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.

### 2. Configure the OAuth Consent Screen
1. Navigate to **Google Auth Platform / OAuth consent screen**.
2. Choose **External** (or **Internal** if using Workspace only) and fill in the app name (`Folio`) and developer contact email.
3. Add the minimal **App Data** scope so Folio only sees its own hidden app folder in Drive (never the user's personal Drive files):
   - `https://www.googleapis.com/auth/drive.appdata`
   - *(Optional alternative if you want users to see encrypted `.folioenc` files in Drive UI: `https://www.googleapis.com/auth/drive.file`)*
4. While in **Testing** mode, add your Google account(s) under **Test users**.

### 3. Register an Android OAuth 2.0 Client ID
1. Get your app's SHA-1 signing certificate fingerprint:
   ```bash
   ./gradlew signingReport
   ```
   Copy the `SHA1` value for the `debug` variant (and later your `release` keystore).
2. In Cloud Console, go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**.
3. Select **Android**, enter:
   - **Package name:** `com.folio.vault`
   - **SHA-1 certificate fingerprint:** the value from `signingReport`
4. Save the client ID. *(Note: Do not commit release keystores or OAuth secrets to git.)*

### 4. Add Permissions & Dependencies
In `app/src/main/AndroidManifest.xml`, add network permission only if you want cloud sync enabled:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Add Play Services Auth / Credential Manager (`AuthorizationClient`) and an HTTP client (e.g., OkHttp) to `gradle/libs.versions.toml` and `app/build.gradle.kts` (or add a separate `cloud` product flavor so the base build remains strictly offline with no `INTERNET` permission).

### 5. Implement `CloudSyncProvider` Using `VaultBackupEncryptor`
Create `GoogleDriveSyncProvider : CloudSyncProvider` in `app/src/main/java/com/folio/vault/data/sync/`:

1. **Authenticate** via `Identity.getAuthorizationClient(context)` requesting scope `https://www.googleapis.com/auth/drive.appdata` to obtain a short-lived OAuth bearer access token.
2. **Encrypt before upload** (never send plaintext or raw filenames):
   - Stream each vault file from `storageManager.resolveVaultFile(storageKey)` through `VaultBackupEncryptor.encryptStream(input, output, passphrase)` into a temporary file in `cacheDir/`.
   - Encrypt the Room metadata index (folder tree, display names, MIME types, sizes, `storageKey` mappings) into a separate `manifest.folioenc` using `VaultBackupEncryptor.encrypt(...)`.
3. **Upload via Google Drive REST API v3** (`POST https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart` or `resumable` for large files):
   - Set metadata JSON:
     ```json
     {
       "name": "vault_<uuid>.bin.folioenc",
       "parents": ["appDataFolder"]
     }
     ```
   - Send header `Authorization: Bearer <access_token>`.
   - Delete temporary `.folioenc` files from `cacheDir/` immediately inside a `finally` block.
4. **Restore flow:**
   - List files in `appDataFolder` via `GET https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,name,size,modifiedTime)`.
   - Download `manifest.folioenc` and decrypt with the user's passphrase via `VaultBackupEncryptor.decrypt(...)`.
   - Download each encrypted blob, stream-decrypt via `VaultBackupEncryptor.decryptStream(...)` directly into `filesDir/folio_vault/tmp_*.part`, atomically rename to `vault_<uuid>.bin`, and insert Room rows.
5. **Wire it in `AppContainer.kt`:**
   Replace `GoogleDriveSyncStub()` with `GoogleDriveSyncProvider(...)`.

### 6. Recommended Production Safeguards
- **Wi-Fi Only & Retries:** Schedule background syncs with Android `WorkManager` using `NetworkType.UNMETERED` when the user enables Wi-Fi-only backup.
- **Passphrase Warning:** Because encryption is end-to-end with PBKDF2 + AES-256-GCM, losing the backup passphrase makes Drive backups permanently unrecoverable.
- **Selective Sync & Delta Hashing:** Track SHA-256 hashes or `updatedAt` timestamps so unchanged files aren't re-uploaded.

---

## License

This project is open source for **non-commercial use only**. See [LICENSE](LICENSE) for full terms.
