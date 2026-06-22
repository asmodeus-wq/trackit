# Trackit

Trackit is a native Android rebuild of the personal tracking web app. It is intentionally privacy-first: data stays local by default, optional Google Drive sync uploads only an encrypted backup, and the UI is rebuilt with Kotlin, Jetpack Compose, Material 3, Room, Hilt, WorkManager, and Glance widgets.

## What is included

- Kotlin + Jetpack Compose + Material 3 app shell named exactly `Trackit`
- Dynamic Material You color support with light and dark themes
- SQLCipher-encrypted Room database
- Android Keystore-backed encrypted preferences and Drive backup encryption
- Optional Google Drive appData backup and restore flow
- Biometric app lock hook
- WorkManager notification reminder worker and notification channels
- Four Glance widget receivers: quick add, today summary, streak, recent activity
- Clean Architecture-inspired package split: data, domain, sync, security, widgets, UI
- Legacy web JSON migration parser
- R8/ProGuard release configuration and backup exclusion rules

## Build a debug APK

1. Open this folder in Android Studio: `outputs/Trackit`.
2. Let Gradle sync.
3. Select the `app` run configuration.
4. Build from Android Studio, or run:

```bash
./gradlew :app:assembleDebug
```

The debug APK will be at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Generate a signed release APK/AAB

Create a keystore locally and keep it outside source control:

```bash
keytool -genkeypair -v -keystore trackit-release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias trackit
```

Add these values to `~/.gradle/gradle.properties` or CI secrets:

```properties
TRACKIT_STORE_FILE=/absolute/path/trackit-release.jks
TRACKIT_STORE_PASSWORD=...
TRACKIT_KEY_ALIAS=trackit
TRACKIT_KEY_PASSWORD=...
```

Build:

```bash
./gradlew :app:bundleRelease
./gradlew :app:assembleRelease
```

## Google Cloud Console setup

1. Create or choose a Google Cloud project.
2. Enable the Google Drive API.
3. Configure the OAuth consent screen.
4. Add an Android OAuth client:
   - Package name: `com.trackit.app`
   - Debug SHA-1: run `./gradlew signingReport`
   - Release SHA-1: use your release keystore fingerprint
5. The app requests only `https://www.googleapis.com/auth/drive.appdata`.
6. Test with a Google account added to the OAuth test users list while the consent screen is in testing mode.

## Test Drive sync

1. Install a debug build on a device with Google Play services.
2. Open Settings in Trackit.
3. Tap `Authorize` to grant Drive appData access.
4. Enter the same Gmail address in the settings field.
5. Tap `Backup`.
6. Clear local data or install on another device.
7. Authorize the same account and tap `Restore`.

Backups are written to the Drive `appDataFolder` as `trackit-backup.enc`; users do not see the file in normal Drive folders.

## Security notes

- No secrets are hardcoded.
- Local database data is encrypted with SQLCipher.
- Database and preference material are excluded from Android Auto Backup/device transfer.
- Drive payloads are encrypted before upload using an Android Keystore key.
- Release builds enable minification and resource shrinking.
- Sync is optional and transparent.

## Production follow-ups before Play Store release

- Connect widget text to repository-backed widget state.
- Persist Google sign-in result in `MainActivity` and pass the selected account email into `DriveSyncManager`.
- Add instrumentation tests for SQLCipher database creation, backup restore, and migration import.
- Add custom adaptive icon densities or generated launcher assets for every density bucket.
- Add PDF/CSV export implementation in Settings.
