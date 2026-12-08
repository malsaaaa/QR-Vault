# QR Vault

A private, offline QR-code vault for Android. Keep the QR codes you use every day (bank transfers, DuitNow, e-wallets, membership cards) in one place, label them, link each one to its banking app, and open them in a tap. Everything stays on the device, with no account, analytics, ads or network access.

Built with Kotlin, Jetpack Compose, Room and CameraX.

<p>
  <img src="docs/screenshots/home.jpg" width="23%" alt="Home screen with a grid of saved QR codes" />
  <img src="docs/screenshots/add-qr.jpg" width="23%" alt="Add QR screen with gallery and camera options" />
  <img src="docs/screenshots/settings.jpg" width="23%" alt="Settings with theme, app lock and auto-lock" />
  <img src="docs/screenshots/lock.jpg" width="23%" alt="Lock screen with biometric unlock" />
</p>

> QR Vault is an independent project. It is **not affiliated with, endorsed by or sponsored by any bank or payment provider**, and it never makes, confirms or automates a payment. Bank and payment app names are trademarks of their respective owners and are used only to identify the app a QR code belongs to.

## Features

**Store and organise**
- Add QR codes from the **gallery** or directly with the **camera** (preview, capture, retake)
- Metadata per item: provider, friendly name, optional description and color label
- **Grid / list** views and **search** across name, provider and description
- **Sort** by recently added, recently updated, name (A–Z / Z–A) or provider
- Item **details** with created/updated timestamps, fullscreen **viewer** and native **share**
- **Edit** and **delete** (with an optional confirmation dialog)

**Banking and payment app launcher**
- Link a QR to a banking or payment app
- **Open Banking App** jumps straight to the linked app from the item
- **Pay** opens the linked app and shows a hint on where its QR scanner is
- Supported apps: Maybank / MAE, CIMB OCTO, RHB, Public Bank / MyPB, Hong Leong, AmBank, BSN, Touch 'n Go eWallet and PayPal
- If the app is not installed or is disabled, QR Vault says so and points to its Play Store listing or App info
- QR Vault only *opens* the app. It never starts, confirms or automates a payment, never reads anything from the bank app and never stores credentials

**Privacy and security**
- **App lock** with a numeric PIN or **biometric** unlock (fingerprint / face / device credential)
- **Auto-lock** when the app goes to the background (Immediately / 1 minute / 5 minutes / Never) and a manual "Lock now"
- **Themes**: OLED dark by default (true black), or light, or follow the system
- Fully offline: works without a network and never phones home

## Security

- **No `INTERNET` permission**, so data cannot be transmitted off the device
- QR images are stored in private app storage and exposed only through a narrow `FileProvider` path
- The PIN is encrypted with AES/GCM using a key held in the Android Keystore; the raw PIN is never persisted
- Brute-force protection: 5 failed attempts trigger a 30-second lockout that persists across restarts
- Backups are fully excluded on all Android versions (`allowBackup=false`, `fullBackupContent`, `dataExtractionRules`)
- The only permission requested is `CAMERA` (optional hardware feature). The manifest `<queries>` block lists the supported banking packages so the launcher can detect them on Android 11+; it grants no access to their data

## Tech stack

- Kotlin 2.1, JVM target 17, Android Gradle Plugin 8.9
- Jetpack Compose (Material 3, BOM 2024.12.01), Navigation Compose, Coil
- Room 2.7 (Kapt), DataStore Preferences, CameraX 1.4, AndroidX Biometric
- Tests: JUnit 4, Robolectric
- `minSdk 26` / `targetSdk 36` / `compileSdk 36`

## Requirements

- JDK 17
- Android SDK (compileSdk 36). Set the SDK path in `local.properties` if it is not already configured
- A physical device or emulator running Android 8.0+

## Build

```bash
# Debug build + install
./gradlew :app:assembleDebug
./gradlew :app:installDebug

# Unit tests
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug

# Release build (see signing below)
./gradlew :app:assembleRelease
```

On Windows use `.\gradlew.bat` instead of `./gradlew`. Debug builds install as `com.qrvault.debug`, so they can sit next to a release build.

Unit tests cover the Room schema migration, the repository, PIN security, form validation, QR processing, and the bank app registry and launcher.

## Release signing

The release build is signed with a keystore kept **outside** the repository. Gradle reads the signing credentials from `keystore.properties` in the project root, which is git-ignored.

1. Create `keystore.properties` from the template:

   ```bash
   cp keystore.properties.example keystore.properties
   ```

2. Fill in the real values: the path to your keystore and the two passwords you chose when creating it with `keytool`.

   ```properties
   storeFile=<absolute path to your .jks file>
   storePassword=<your store password>
   keyAlias=qrvault
   keyPassword=<your key password>
   ```

3. Build:

   ```bash
   ./gradlew :app:assembleRelease
   ```

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`.

Keep `keystore.properties` and `.jks` files private and never commit them. If `keystore.properties` is missing or incomplete, the release build still completes but produces an **unsigned** APK (`app-release-unsigned.apk`) that cannot be installed.

## Project structure

```
app/src/main/java/com/qrvault/
├── MainActivity.kt
├── QrVaultApplication.kt
├── data/          # Room database, repository, DataStore settings, image storage
├── security/      # PIN encryption (Keystore), throttling, biometrics, app lock
├── ui/            # Compose UI
│   ├── components/  # shared composables (QR card, bank icon, PIN pad, dialogs)
│   ├── navigation/  # navigation graph and routes
│   ├── screens/     # home, add, camera, details, viewer, lock, PIN setup, settings
│   └── theme/       # colors, typography, dimensions, motion
└── util/          # QR processing, form validation, bank app registry and launch logic
```

## Adding a banking app

1. Add an entry to `BankApp` in `util/BankApp.kt` with a **stable `key`** (it is persisted, so never rename it) and the package id from the app's official Google Play listing.
2. Add the package to the `<queries>` block in `AndroidManifest.xml`.
3. Optionally add a per-app launch strategy in `util/SmartBankLaunch.kt`. A direct-to-scanner deep link may only be added when the bank itself documents it; record the source next to it. Otherwise Pay falls back to opening the app and showing a hint.

Do not add brand logos to the repository. They are trademarks of their owners and are not covered by this project's license.

## License

[MIT](LICENSE) © 2026 malsaaaa. The license covers this project's code and assets only, not the names or trademarks of any bank or payment provider.
