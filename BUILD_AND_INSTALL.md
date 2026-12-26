# Build & Installation Instructions — TH18 Dragon Balloon AI

## Current Environment Note
This workstation has **Python 3.12.10** (`pytest`, `fastapi`, `uvicorn`, `Pillow`, `httpx`), but does **not** currently have **JDK 17**, **Android Studio**, or the **Android SDK** installed. The complete Android Studio project is ready to open and build as soon as those tools are installed.

## 1. Build the APK in Android Studio (Recommended)
1. Install **Android Studio** (Ladybug or newer) — includes JDK 17 and Android SDK manager.
2. Open `D:\TH18DragonBalloonAI` in Android Studio (**File → Open**).
3. Wait for Gradle sync to download dependencies and auto-generate `gradle-wrapper.jar` (uses Gradle 8.10.2, AGP 8.7.3, Kotlin 2.0.21, `compileSdk = 35`, `minSdk = 29` / Android 10+).
4. Connect an Android 10+ phone (USB debugging enabled) or start an emulator.
5. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Generated debug APK path:
   `app\build\outputs\apk\debug\app-debug.apk`

## 2. Build & Run Unit Tests via CLI (after JDK 17 + Android SDK)
```powershell
cd D:\TH18DragonBalloonAI
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```
Install via ADB:
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 3. Enable Optional Floating HUD & Companion Observer
- **Floating HUD Overlay:** In the app **Home** screen, tap **Start HUD**. Grant **Display over other apps** when prompted, then return and tap **Start HUD** again.
- **Read-Only Accessibility Observer (optional):** **Settings → Accessibility → TH18 AI Companion Observer** (strictly read-only; detects foreground app only, zero touch injection).

## 4. Optional Python AI Backend
```powershell
cd D:\TH18DragonBalloonAI\backend
python -m pip install -r requirements.txt
# Optional for native OpenCV contours & multipart uploads:
python -m pip install opencv-python-headless numpy python-multipart
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```
- **Emulator URL:** `http://10.0.2.2:8000`
- **Real phone (same Wi-Fi):** `http://<YOUR_PC_LAN_IP>:8000`
- Toggle **Use Python FastAPI Backend** inside the **Village Scanner** screen and tap **Ping** to verify.
- Run backend tests anytime:
```powershell
cd D:\TH18DragonBalloonAI\backend
pytest -v
```

## 5. Optional On-Device TensorFlow Lite & Native OpenCV Upgrades
- Place your own trained model at `app/src/main/assets/models/th18_defenses.tflite` (loaded automatically by `TfliteDefenseDetector.kt`).
- To link native Android OpenCV SDK, import it as `:opencv` module and uncomment `// implementation(project(":opencv"))` in `app/build.gradle.kts`.
