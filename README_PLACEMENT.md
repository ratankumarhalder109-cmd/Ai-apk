# AI Yesmin AI — Complete Android Studio Setup & Release Build Guide

## 1. Branding & Design System
- **App Name**: AI Yesmin AI
- **Taglines**: "Your Smart AI Assistant" (Splash) · "Chat • Create • Edit • Explore"
- **Palette**: Deep Navy (#050917), Neon Purple (#A855F7), Electric Blue (#38BDF8), Gold (#F59E0B)
- **Languages**: English (`values/strings.xml`) & Bengali (`values-bn/strings.xml`)

## 2. File Placement
Extract this archive into a folder named `AIYesminAI/` and open it in **Android Studio Ladybug (or newer)** with JDK 17.
Or push the extracted folder to GitHub to trigger `.github/workflows/build-apk.yml` and download the compiled `app-debug.apk` directly from GitHub Actions Artifacts without installing Android Studio.

## 3. Backend Security (No Secrets Inside APK)
- Never put `GEMINI_API_KEY` or `ELEVENLABS_API_KEY` into `BuildConfig` or Android source files.
- Deploy `server.ts` over HTTPS (e.g., Cloud Run) and set `YESMIN_BACKEND_URL` in `app/build.gradle.kts` to your HTTPS backend domain.
- `YesminBackendService.kt` communicates exclusively with your HTTPS backend using `network_security_config.xml` (`cleartextTrafficPermitted="false"`).

## 4. Generating a Signed Release APK & Android App Bundle (AAB)
1. **Create an upload keystore** (keep `yesmin-release.jks` private, never commit to git):
   ```bash
   keytool -genkey -v -keystore yesmin-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias yesmin_key
   ```
2. **Create `keystore.properties`** in the project root:
   ```properties
   storeFile=../yesmin-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=yesmin_key
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. **Build Signed Release APK**:
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`
4. **Build Signed Android App Bundle (AAB) for Google Play**:
   ```bash
   ./gradlew bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`

## 5. Android 13+ Real-Device Testing Checklist
- Enable USB Debugging on an Android 13+ device and install: `adb install app/build/outputs/apk/release/app-release.apk`
- Verify runtime permissions are requested **only when needed**:
  - `RECORD_AUDIO` when tapping Voice Assistant microphone
  - `CAMERA` when launching Camera Vision
  - `READ_MEDIA_IMAGES` (Android 13+) when opening Photo Editor
  - `POST_NOTIFICATIONS` (Android 13+) only if notifications are enabled
- Test Bengali (`bn`) and English (`en`) system locales and in-app switcher.
