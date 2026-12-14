# OrderPulse (Android — Frappe ERPNext Sales Orders)

Kotlin + Jetpack Compose + Room + Retrofit Android application synchronized with a Frappe ERPNext backend.

## Compiling in Android Studio

1. **Export Project**: Export this project as a ZIP or push it to GitHub from the AI Studio settings menu, then open the folder in **Android Studio** (with JDK 17+ configured for Gradle).
2. **Configure ERPNext Credentials (`.env`)**:
   Copy `.env.example` to `.env` in the project root and set your Frappe ERPNext HTTPS site and API token:
   ```properties
   ERPNEXT_BASE_URL=https://your-site.erpnext.com
   ERPNEXT_API_KEY=your_api_key
   ERPNEXT_API_SECRET=your_api_secret
   ERPNEXT_COMPANY=Your Company
   ```
   *(If `.env` is omitted, the Secrets Gradle Plugin falls back to `.env.example` so the project still compiles out of the box.)*
3. **Prepare Debug Keystore** (required once for local `debug` builds if `debug.keystore` is not already in the project root):
   - **macOS / Linux**:
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     ```
   - **Windows (PowerShell)**:
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content -Raw debug.keystore.base64)))
     ```
4. **Sync & Build**:
   Click **Sync Project with Gradle Files** in Android Studio, then run **Build > Make Project** or execute:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   To run local JVM & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
