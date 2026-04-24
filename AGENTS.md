# AGENTS.md

## Project Snapshot
- Single-module Android app (`:app`) named `Timer` (`settings.gradle.kts`).
- Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Firebase FCM.
- Dependency versions centralized in `gradle/libs.versions.toml`; KSP used for Room code-gen.
- `google-services.json` required in `app/` for FCM to work (see `FIREBASE_SETUP.md`).

## Architecture

### Package layout
```
com.jumi46.timer/
├── alarm/          AlarmScheduler, AlarmReceiver, BootReceiver, TimerForegroundService
│   └── ui/         AlarmRingingActivity (full-screen lockscreen alarm)
├── data/
│   ├── db/         Room — TimerEntity, NonceEntity, TimerDao, NonceDao, AppDatabase
│   └── prefs/      SettingsDataStore (DataStore<Preferences>)
│   └── repository/ TimerRepository (single source of truth for timer CRUD + scheduling)
├── notification/   NotificationChannels, NotificationHelper
├── settings/
│   ├── model/      AppSettings
│   └── ui/         SettingsScreen (full-screen, opened from main-screen button)
├── timer/
│   ├── model/      TimerItem, TimerState
│   ├── ui/         MainScreen, TimerCard, TimerEditorSheet, WheelPicker
│   └── TimerViewModel
├── settings/       SettingsViewModel
├── ui/theme/       TimerTheme, Color, Type
├── webhook/        WebhookPayload, SignatureVerifier, TimerFirebaseMessagingService
├── MainActivity.kt (thin nav host — NavHost with "main" + "settings" destinations)
└── TimerApplication.kt (creates notification channels on startup)
```

### Key data flows
- **Timer creation**: UI → `TimerViewModel` → `TimerRepository.createTimer()` → Room insert + `AlarmScheduler.schedule()` + `TimerForegroundService.startOrUpdate()`.
- **Timer fires**: `AlarmManager` → `AlarmReceiver.onReceive()` → `repo.markRinging()` + `NotificationHelper.postRinging()` + launches `AlarmRingingActivity`.
- **Dismiss**: `AlarmRingingActivity.dismiss()` → `repo.dismissTimer()` → `NotificationHelper.cancelRinging()`.
- **Webhook (FCM)**: `TimerFirebaseMessagingService.onMessageReceived()` → signature/replay guard → `repo.upsertByTimerId()` or `repo.deleteByTimerId()`.
- **Reboot**: `BootReceiver` reschedules all `RUNNING` timers via `AlarmScheduler`.

### Webhook rules
- **Completion time**: `completeTimeInMs` > `completeTime` (ISO-8601) > `now + length*1000`.
- **Create/Update**: upsert by `timerId`; if `timerId` is null → always create new.
- **Delete**: requires `timerId`; missing `timerId` → silently ignored.
- **Security**: HMAC-SHA256 over `"{ts}.{nonce}.{action}.{timerId}.{completeTimeInMs}.{length}.{message}.{link}"`. Signature check toggleable via Settings (off by default for first-run).
- **Replay protection**: 5-minute window; nonces persisted in Room `nonces` table with TTL cleanup.

## Agent Working Rules
- Keep `MainActivity` thin — only NavHost and permission requests.
- Put new features under the relevant sub-package; do **not** add business logic to Activities.
- Route styling via `TimerTheme`; never hardcode colors.
- Add dependencies via `gradle/libs.versions.toml` then reference `libs.*` aliases; Room code-gen uses KSP (`ksp(libs.androidx.room.compiler)`).
- Respect `RepositoriesMode.FAIL_ON_PROJECT_REPOS` — no per-module repository blocks.

## Build/Test/Debug Workflows
- Build debug APK: `./gradlew :app:assembleDebug`
- Run JVM unit tests: `./gradlew :app:testDebugUnitTest`
- Run instrumented tests (device required): `./gradlew :app:connectedDebugAndroidTest`
- Lint: `./gradlew :app:lintDebug`

## Key Integration Points
- Manifest: `app/src/main/AndroidManifest.xml` — all receivers/services/activities declared.
- SDK: `compileSdk 36`, `minSdk 31`, `targetSdk 36`, Java 11.
- Compose BOM: `implementation(platform(libs.androidx.compose.bom))`.
- Firebase: requires `app/google-services.json` (see `FIREBASE_SETUP.md`).
- Alarm reliability: `AlarmManager.setExactAndAllowWhileIdle()`; rescheduled on boot via `BootReceiver`.
- Lockscreen alarm: `AlarmRingingActivity` with `showWhenLocked`/`turnScreenOn` manifest attributes + `USE_FULL_SCREEN_INTENT` permission.
- Settings defaults: auto-stop 10 min, +/- step 30 s, signature verification **off**, replay window 5 min.
