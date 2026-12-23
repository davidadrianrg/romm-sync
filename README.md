<div align="center">

<img src="docs/screenshots/icon.png" width="116" alt="Atril icon">

# Atril

**Your RomM library and your save files, on every screen you play on.**

Android handhelds, Steam Deck and desktop Linux — one library, one set of saves, no manual copying.

[![Latest release](https://img.shields.io/github/v/release/davidadrianrg/atril?style=flat-square&label=latest%20release)](https://github.com/davidadrianrg/atril/releases/latest)
![Platforms](https://img.shields.io/badge/platforms-Android%208%2B%20%7C%20Linux%20x86__64%20%2B%20aarch64-2ea44f?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin%20multiplatform-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)

[English](README.md) · [Español](README.es.md)

</div>

---

**Atril** is a free, open-source client for [RomM](https://github.com/rommapp/romm) that does three jobs properly:

- **Download your ROMs** straight into the folder structure your emulators and frontends expect — with a queue, resume, hash checks and Wi‑Fi-only mode.
- **Keep your saves in sync** (opt-in, off by default) between your handheld, your PC and your RomM server using RomM's Device Sync Protocol — with real conflict handling, versioned backups and one-tap restore.
- **Tidy up your frontend** (optional) by exporting ES-DE gamelists and media from the same library.

It runs natively on **Android** (phone or handheld) and on **Linux** (x86_64 and aarch64 AppImage with the Java runtime bundled). Both apps share the same Kotlin core, so library, downloads and save sync behave identically everywhere.

<p align="center">
  <img src="docs/screenshots/desktop-platforms.png" alt="Atril for Linux — platforms dashboard" width="860">
</p>

<p align="center">
  <img src="docs/screenshots/android-library.png" alt="Android library with covers" width="190">
  &nbsp;
  <img src="docs/screenshots/android-sync.png" alt="Android save sync screen" width="190">
  &nbsp;
  <img src="docs/screenshots/android-qr-login.png" alt="Sign in with QR" width="190">
  &nbsp;
  <img src="docs/screenshots/android-settings.png" alt="Server configured" width="190">
</p>

<p align="center"><sub>Linux platforms dashboard · Android: library, save sync, QR sign-in, connected server</sub></p>

## What it does

### Library & downloads

- Browse every platform on your RomM server with cover art, IGDB details and screenshots. Search the whole platform and filter **All / Missing / Downloaded**.
- **Download queue** with 1–5 parallel downloads, cancel/retry, automatic resume after a dropped connection, streaming unzip for `.zip` ROMs, hash verification and a free-space check.
- **Wi‑Fi only** downloads so mobile data is never touched.
- **Scan library** finds games you already have on disk (for example copied from your PC) and marks them as downloaded.
- **Upload a ROM you own** from your device to RomM.
- **Shelf** view with your downloaded games, multi-disc titles grouped into a single entry. Covers keep their real aspect ratio (square, 4:3, portrait…) and the shelf follows the app's light/dark Material 3 theme; the shelf behavior is inspired by Jump's layout, with no code or assets reused.

### Save sync that doesn't lose saves

- Powered by RomM's [Device Sync Protocol](https://docs.romm.app/latest/developers/device-sync-protocol/): the server tells each device what to upload or download instead of blind file copying.
- Works with the emulators people actually use — RetroArch, melonDS, PPSSPP, AetherSX2/NetherSX2, ARMSX2, ARMSX3, Dolphin, Azahar, Cemu, Eden, hakuX and native Android games — with per-platform overrides.
- **Conflict policies**: ask every time, always keep local, always keep server, or **newest wins** (compares the local file's modification time with the server's timestamp; if the server date is unknown it falls back to asking).
- **Backups before overwrite**: when a save is replaced, the previous copy is kept, and the app remembers whether it came from this device or from the server. The last 10 copies per file are kept by default (configurable: 3 / 5 / 10 / 20) and can be restored from the game's details — restoring also uploads the copy to RomM so your other devices get it.
- **Automatic sync**: periodic background sync (with Wi‑Fi/charging constraints) and optional instant upload when a save changes, through a foreground watcher service.
- Correct `content_hash` (MD5 of the uploaded blob) on every upload, so RomM and the app always agree on what changed.

| Conflict policy | What happens |
|---|---|
| **Ask** (default) | Shows the conflict with both dates; you choose local or server |
| **Always local** | Uploads this device's save; the server copy is backed up first |
| **Always server** | Downloads the server save; the local copy is backed up first |
| **Newest wins** | Keeps the most recently modified copy; asks if the server date is unknown |

### Frontends & metadata

- **ES-DE** (optional, off by default): generates `gamelist.xml` files with a non-destructive merge, so your manual edits survive. Turn on **Use ES-DE** in Settings to reveal the data folder and enable the export of gamelists and downloaded media.
- Platform names, folder layouts and extensions follow the conventions of ES-DE and the emulators, so downloads land where your frontend already looks.

### Desktop app

- Platforms dashboard with ROM counts, visibility toggles and per-platform settings.
- Library, Shelf, Downloads, Saves and Settings — same engine as Android, including conflict resolution, backups and ES-DE export.
- Update check against GitHub Releases.

### Gamepad & keyboard control

On Android you can drive the whole app with a gamepad or keyboard (no extra libraries — native `KeyEvent` handling) and always see where the focus is: the focused element gets a **2.5 dp `primary` border, a tint and a slight scale-up**, both in light and dark themes. There is only one focused element at a time, each screen and bottom sheet receives initial focus, closing a sheet returns focus to the card that opened it, lists scroll to keep the focused item visible, and touching with a finger syncs focus with what you tapped.

| Gamepad / keyboard | Action |
|---|---|
| D-pad / stick / arrow keys (`KEYCODE_DPAD_*`) | Move focus up / down / left / right |
| A, Enter, D-pad center | Activate the focused element |
| B, Esc, Back | Go back / close the sheet or dialog |
| LB / RB (L1 / R1) | Previous / next tab |
| Start | Open Settings (or return to Shelf if already in Settings) |

Works on Shelf/grid, Library, Platforms, Downloads, Sync, Settings, the game detail sheet and dialogs (including folder pickers and menus).

On desktop, keyboard navigation (Tab / arrow keys / Enter / Esc) uses the same visible focus ring on the rail, lists, cards and detail actions; **Esc** closes the game detail. Compose Desktop does not expose gamepad input without native dependencies, so desktop gamepad support is intentionally out of scope — no gamepad libraries were added, and Android remains the primary gamepad target.

Both platforms share the same focus language in light and dark themes. You can reproduce the Android key flow with [`scripts/gamepad-smoke.sh`](scripts/gamepad-smoke.sh) (`adb shell input keyevent KEYCODE_*`).

### Sign-in, privacy & updates

- **QR sign-in** using RomM's device authorization: enter your server URL, scan the QR with your phone (or open the approval page in a browser where you're already signed in to RomM), approve the device — done. No password and no API token to copy, and it keeps working behind Authentik/Authelia-style OAuth proxies. The token is bound to the device and can be revoked from RomM's connected devices; on Android it is stored in encrypted storage.
- **No telemetry, no analytics, no third-party accounts.** Your data goes between your device and your server.
- In-app update check from GitHub Releases: on Android the app downloads the APK and launches the installer; on Linux it points you to the AppImage.
- English and Spanish UI.

### Emulators supported for save sync

| Platform | Default emulator | Alternatives |
|---|---|---|
| Retro (NES–N64, GBA, PSX, arcade…) | RetroArch | |
| Nintendo DS | melonDS | RetroArch |
| PSP | PPSSPP | RetroArch |
| PS2 | ARMSX2 / AetherSX2 / NetherSX2 | RetroArch |
| PS3 | ARMSX3 | RetroArch |
| GameCube / Wii | Dolphin | RetroArch |
| Nintendo 3DS | Azahar | RetroArch |
| Wii U | Cemu | |
| Switch | Eden | |
| Xbox | hakuX | |
| Native Android games | per-game folder | |

> PS2 needs **Folder Memory Card** enabled in the emulator to sync per game.

## Get started

### 1. Install

| Platform | Download from [Releases](https://github.com/davidadrianrg/atril/releases/latest) | Notes |
|---|---|---|
| **Android** | `Atril-vX.Y.Z-android.apk` | Android 8.0 or newer. Allow "Install unknown apps" once if you want in-app updates. |
| **Linux x86_64** | `Atril-vX.Y.Z-linux-x86_64.AppImage` | SteamOS, Steam Deck, most PCs |
| **Linux aarch64** | `Atril-vX.Y.Z-linux-aarch64.AppImage` | Raspberry Pi 5, ARM handhelds |

```bash
chmod +x Atril-v*-linux-x86_64.AppImage
./Atril-v*-linux-x86_64.AppImage
```

The AppImage bundles the Java runtime (~70 MB), so there is nothing else to install. If FUSE is not available on your system, run it with `APPIMAGE_EXTRACT_AND_RUN=1 ./Atril-...AppImage`.


> **Upgrading from RomM Sync?** The Android package id changed from `es.davidrg.rommsync` to `es.davidadrianrg.atril`, so Android treats Atril as a new app and it will not install over the old RomM Sync build. Uninstall RomM Sync, install Atril and connect your server again (QR sign-in takes a few seconds). Data stored inside the old app (settings, download history, local backup metadata) starts fresh; your ROMs and saves on disk and on the RomM server are untouched.

### 2. Connect your server

1. Open **Settings → RomM server** and enter your server URL (`https://romm.example.com`).
2. Tap **Connect with QR**. Scan the code with another device, or tap **Open approval page in the browser** on the device where you are signed in to RomM.
3. Approve the device in RomM. The app receives its token and shows **Server configured**.
4. Pick your ROMs folder (for example `/storage/emulated/0/ROMs` on Android) and grant **All files access** so the app can write where your emulators read.

**Requirements**: Android 8.0+, or Linux x86_64/aarch64. RomM **4.9+** for save sync, and a server with **device authorization** for QR sign-in (the app tells you clearly if the server is too old). On Android the app also asks for notification access (download progress and background sync) and, optionally, to be excluded from battery optimisation so periodic sync is not killed.

<details>
<summary><b>Why QR sign-in instead of a password or API token?</b></summary>

Atril uses RomM's device authorization flow: you approve the device from an already signed-in RomM web session. The app never sees your password and no token has to be copied by hand, so it keeps working behind OAuth/OIDC proxies (Authentik, Authelia…) where non-web clients usually break on redirects and CSRF tokens. The issued token is bound to a device and can be revoked from RomM's connected devices.
</details>

<details>
<summary><b>Permissions it uses and why</b></summary>

| Permission | Reason |
|---|---|
| All files access | Write ROMs and metadata into the folders emulators read |
| Install unknown apps | Only for in-app updates: installs the APK it downloads itself |
| Notifications | Download progress and background sync |
| Ignore battery optimization | Keeps the periodic sync alive |
| Internet | Talk to your RomM server and check GitHub for updates |
</details>

## Build from source

```bash
git clone https://github.com/davidadrianrg/atril.git
cd atril
./gradlew :app:assembleDebug                              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :desktop:packageReleaseUberJarForCurrentOS     # desktop/build/compose/jars/
```

Requirements: JDK 17 and Android SDK (API 35) for the Android app; JDK 17 is enough for the desktop app. To sign your own release, create `keystore.properties` at the root (it is in `.gitignore`):

```properties
storeFile=/path/to/your.keystore
storePassword=***
keyAlias=***
keyPassword=***
```

Run the test suite with:

```bash
./gradlew :core:test :desktop:test testDebugUnitTest
```

### Architecture

Monorepo with three Gradle modules; all business logic lives in `core` and is shared by Android and desktop:

```
core/src/main/kotlin/es/davidadrianrg/atril/core/   # Pure JVM — shared Android + desktop
├── auth/          # RomM device authorization + QR encoding (ZXing)
├── remote/        # Retrofit + OkHttp: RomM API, Device Sync Protocol, ROM browsing
├── sync/          # SyncEngine, conflict policies, per-emulator save handlers, backups
├── download/      # Streaming download, resume, zip extraction, hash verification
├── library/       # Multi-disc grouping and ROM matching helpers
├── upload/        # Game upload to RomM
├── i18n/          # English / Spanish strings
└── util/

app/src/main/java/es/davidadrianrg/atril/           # Android — Jetpack Compose (Material 3)
├── data/          # Room, DataStore + encrypted preferences, repositories, workers
├── download/      # WorkManager download orchestration
├── ui/            # Screens, dialogs, view models
└── util/

desktop/src/main/kotlin/es/davidadrianrg/atril/desktop/   # Linux — Compose Desktop
├── DesktopUi.kt, GameDetail.kt, QrLoginDialog.kt      # UI
├── DesktopAppState.kt, DesktopSyncCoordinator.kt      # State + sync adapter
├── DownloadEngine.kt, DesktopLibrary.kt, DesktopConfig.kt
└── ...
```

- **Common stack**: Kotlin · Coroutines · Retrofit/OkHttp · Moshi · Compose (Material 3 on Android, Compose Desktop on Linux)
- **Android**: Room · WorkManager · DataStore · EncryptedSharedPreferences · Coil
- **Desktop**: AppImage with jlinked Java runtime
- **Tests**: unit tests in `core/src/test`, `desktop/src/test` and `app/src/test`

### Releases

Every push to `master` runs two GitHub Actions workflows: one builds the signed APK (R8), the other builds the x86_64 and aarch64 AppImages. Both attach their files to the GitHub Release whose tag matches `versionName` in `app/build.gradle.kts` (for example `0.9.2` → `v0.9.2`); the internal `versionCode` uses the workflow run number, which always increases. Publishing the same version again replaces its release. The release APK is signed with a fixed key so updates install over the previous version — keep a backup of that keystore.

## Contributing

1. Fork and create a branch (`feat/my-thing`).
2. Make sure `./gradlew :core:test :desktop:test testDebugUnitTest` is green.
3. Open a PR to `master` — CI must pass.

Bugs, ideas and PRs are welcome in [Issues](https://github.com/davidadrianrg/atril/issues).

## License

MIT. Atril is an unofficial client and is not affiliated with the RomM project.
