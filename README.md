# 🚗 Car Trip Logger v3.0

Purpose-built Android app for car head units. Logs trips, tracks fuel & vehicle expenses, syncs to Google Sheets, and auto-updates from GitHub Releases.

---

## What's new in v3.0

- **Inline fuel logging** — collapsible "Just filled up?" section on the New Trip screen
- **Vehicle expenses** — Fuel, Service, Tyres, Other with year-to-date summary
- **Service reminders** — due by KM and/or date, warning banners on the home screen
- **Auto-update checker** — checks GitHub Releases on launch, banner + one-tap install
- **Manual update check** — Settings → tap "Check for updates"
- **Three purpose buttons** — Personal, Kandu, Zenith side by side (fully customisable)
- **Begin Trip flow** — KM closes previous trip, opens current one

---

## Auto-update setup (GitHub Releases)

### 1. Create your GitHub repo

```bash
git init
git remote add origin https://github.com/KanduWorkshop/CarTripLogger.git
git add .
git commit -m "Initial commit"
git push -u origin main
```

### 2. Configure the app

Already set — `UpdateChecker.java` is pre-configured with:

```java
public static final String GITHUB_USER = "KanduWorkshop";
public static final String GITHUB_REPO = "CarTripLogger";
```

### 3. Build & publish a release

```bash
# Build signed APK
./gradlew assembleRelease

# Then on GitHub:
# 1. Go to your repo → Releases → Draft a new release
# 2. Tag: v3.1  (must match versionName in build.gradle)
# 3. Upload: app/build/outputs/apk/release/app-release.apk
# 4. Publish release
```

### 4. How the update flow works

```
App launches
    └─ UpdateChecker hits api.github.com/repos/USER/REPO/releases/latest
        └─ Compares tag (e.g. "v3.1") with installed versionName
            ├─ Newer? → Green banner on home screen
            │     └─ Tap "Install update" → DownloadManager downloads APK
            │           └─ System installer launches automatically
            └─ Same/older? → Silent, no UI shown
```

- Users can tap **Skip** to dismiss a specific version (won't show again until a newer one)
- Network errors are silent — no error shown, just nothing happens
- Settings → "Check for updates" lets you manually trigger a check

---

## Building

### Prerequisites
- Android Studio Hedgehog+
- JDK 11+
- Google Cloud project with Sheets API enabled

### Google Cloud (for Sheets sync)
1. [console.cloud.google.com](https://console.cloud.google.com) → new project
2. Enable **Google Sheets API**
3. Credentials → OAuth 2.0 → Android
   - Package: `com.cartrip.logger`
   - SHA-1: `keytool -keystore ~/.android/debug.keystore -list -v -storepass android`
4. Download `google-services.json` → place in `app/`
5. Add Google Services plugin to build.gradle files (see previous README)

### Build & sideload

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Tasker auto-launch

**On car Bluetooth connect:**
1. Tasker → Profiles → + → State → Net → BT Connected → [your car]
2. Task → Send Intent:
   - Action: `com.cartrip.logger.NEW_TRIP`
   - Package: `com.cartrip.logger`
   - Class: `com.cartrip.logger.ui.MainActivity`
   - Target: Activity

---

## Default purposes (Personal, Kandu, Zenith)

Set in `CarTripApp.java` seed data. To change defaults before first install, edit the seed array. After install, manage via **Settings → Trip purposes**.

---

## Sync behaviour

| Trigger | Default | Notes |
|---|---|---|
| After save | On | Immediate push |
| Network connect | On | Retries unsynced |
| Background timer | 5 min | Configurable |
| Manual | Tap sync dot | Always available |
| Failure | Silent | Retries next cycle |
| Success | Snackbar | "3 trips synced ✓" |
| Stale | 7-day banner | Configurable |

---

## ATO logbook fields

Date · Time · Start odometer · Distance · Purpose · Category (Business/Personal/Medical) · Notes

Business km (Kandu + Zenith) tracked separately in History stats.

---

## Project structure

```
model/      Trip, VehicleRecord, TripPurpose
data/       TripDao, VehicleRecordDao, TripPurposeDao, TripDatabase, TripRepository
util/       SyncManager, SheetsHelper, CsvExporter, UpdateChecker, NetworkReceiver, BootReceiver
ui/         MainActivity, HistoryActivity, RecordsActivity, SettingsActivity
            TripAdapter, RecordAdapter, PurposeAdapter, RecordEditBottomSheet
CarTripApp  Seeds default purposes (Personal, Kandu, Zenith), starts sync timer
```
