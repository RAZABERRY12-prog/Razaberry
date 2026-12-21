# CROPITALIZE — Agricultural Investment, Farmer Support & Research Platform

CROPITALIZE is a native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **MVVM**, **Android Navigation Compose**, **Kotlin Coroutines & Flow**, **Media3 ExoPlayer**, and **Firebase** (Authentication, Cloud Firestore, and Cloud Storage).

---

## Core Role Workspaces

1. **Investor**:
   - Portfolio summary separating verified investments from pending contributions and non-guaranteed projected cycle notes.
   - Browse agricultural projects (crop type, cultivation area, stage, funding target, cycle timeline) and submit contributions (`pending_verification`).
   - Verified harvest **Profit & Loss ledgers (70% Investors / 25% Corporation / 5% Farmer Incentives)** and full transaction history.
   - Organic produce store with automatic eligible investor discounts.

2. **Farmer**:
   - Supports **Corporate Salaried Farmers** (agreed monthly salary + resources) and **Land-Owning Partners** (land registration + shared realized profit + 5% harvest incentives).
   - Land profile & verification image attachment via zero-permission Android **Photo Picker** (`PickVisualMedia`) + Firebase Storage.
   - Agricultural input/equipment requests with live approval & delivery tracking, assigned projects, and payment history.

3. **Agricultural Student**:
   - Academic profile, research proposal & milestone tracker, laboratory/field facility access requests, and crop agronomy library.

4. **Administrator**:
   - Approval queues for Farmers, Students, Investment contributions, and Farmer Input requests.
   - Project publisher, verified harvest ledger calculator (strictly enforcing 70 / 25 / 5 net distributable profit splits), organic store manager, platform announcements, and farm camera stream configuration.

5. **Farm Monitoring & Modular Camera Integration**:
   - Displays soil moisture telemetry, crop stage, health notes, and modular stream gateway (`FarmStreamGateway`).
   - Supports live **HLS (`.m3u8`)** streaming via **AndroidX Media3 ExoPlayer** and external **WebRTC** signaling gateway endpoints.
   - Displays honest `unconfigured` or `offline` states when a field camera is not yet connected.

6. **Demo Mode**:
   - Isolated in-memory sample workspace supporting role switching (`Investor`, `Farmer`, `Student`, `Admin`) without touching production Firestore.

---

## Tech Stack & SDK Requirements

- **Language**: Kotlin (`2.4.21` via AGP 9.1.1)
- **UI**: Jetpack Compose BOM `2026.06.01`, Material 3, Edge-to-Edge + Responsive `NavigationBar` / `NavigationRail`
- **Architecture**: Clean MVVM (`CropitalizeViewModel` + `CropitalizeRepository` + `FinancialCalculator` + `PreferencesStore`)
- **Min SDK**: `24` (Android 7.0)
- **Target / Compile SDK**: `37`
- **JDK**: Java `17+` (Java `21` configured in `codemagic.yaml`)

---

## Opening & Building Outside Google AI Studio (Android Studio / GitHub / CI)

### 1. Clone & Open
```bash
git clone <your-repo-url>
cd CROPITALIZE
```
Open the project root folder in **Android Studio** (or build via terminal Gradle wrapper).

### 2. Configure Firebase (Required for Cloud Sign-In, Firestore & Storage)
Sensitive project credentials (`app/google-services.json`, `.env`, and keystores) are intentionally excluded via `.gitignore`.
Even without `app/google-services.json`, the project compiles cleanly (`MissingGoogleServicesStrategy.WARN`) and launches into **Demo Mode**. To enable live Firebase Authentication, Firestore, and Storage:

1. Create or open a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app with package name **`com.aistudio.razaberry.vkrxmw`** (defined in `app/build.gradle.kts` `defaultConfig.applicationId`), or update `applicationId` to your own unique identifier.
3. Add your SHA-1 and SHA-256 signing fingerprints in Firebase Project Settings (required for Google Sign-In via Credential Manager).
4. Download `google-services.json` from Firebase and place it at:
   ```text
   app/google-services.json
   ```
   *(See `app/google-services.json.example` for reference.)*
5. Enable **Google** under **Firebase Console → Authentication → Sign-in method**.
6. Create your **Cloud Firestore** database and deploy `firestore.rules` from the project root:
   ```bash
   firebase deploy --only firestore:rules
   ```
   - Update `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`) to `"(default)"` if using your Firebase project's default Firestore database.
7. Enable **Firebase Storage** and restrict write rules to authenticated owner folders (`farmer_docs/{uid}/...`, `verification_docs/{uid}/...`).

### 3. Debug & Release Signing
- **Debug Builds**: You do **not** need to commit a private keystore. `app/build.gradle.kts` includes `EnsureDebugKeystoreTask` (`ensureDebugKeystore`), which automatically generates `debug.keystore` via `keytool` before `:app:validateSigningDebug` if it is missing.
- **Release Builds**: Supply release keystore credentials via environment variables (never commit `.jks` or `.env`):
  ```bash
  export KEYSTORE_PATH=/secure/path/upload-key.jks
  export STORE_PASSWORD=...
  export KEY_PASSWORD=...
  ./gradlew assembleRelease
  ```

### 4. Build & Test Commands
```bash
# Build Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Run JVM Unit & Robolectric Tests
./gradlew :app:testDebugUnitTest

# Run Firestore Security Rules Emulator Tests
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — App entry point, auth/demo router, adaptive navigation scaffold
- `app/src/main/java/com/example/cropitalize/core/` — `FinancialCalculator`, `PreferencesStore`, `FirestoreError`
- `app/src/main/java/com/example/cropitalize/data/` — Models, `CropitalizeRepository`, `DemoDataSource`, `FarmStreamProvider`
- `app/src/main/java/com/example/cropitalize/ui/` — Material 3 theme, shared components, Auth, Investor, Farmer, Student, Admin, Farm Monitoring, Account/Support screens
- `firestore.rules` & `firestore.test.js` — Zero-trust Cloud Firestore rules and emulator test suite
- `firebase-blueprint.json` — Collection schema blueprint
- `codemagic.yaml` — CI workflow to assemble and archive `app-debug.apk`
