# Requirements — TH18 Dragon Balloon AI

## Android App Requirements
- **Android OS:** Android 10 (API 29) or higher (tested target: API 35)
- **Permissions (optional companion features):**
  - `Display over other apps` (`SYSTEM_ALERT_WINDOW`) — for Floating Companion HUD
  - `Read-only Accessibility Observer` — optional foreground detection only (zero gesture injection)
  - `Internet` — only needed if connecting to the optional Python FastAPI backend
- **To build the APK locally:**
  - Android Studio Ladybug+ (or JDK 17 + Android SDK Platform 35 + Build-Tools 35.0.0 + Gradle 8.10.2)
- **To build the APK in the cloud (recommended, zero local setup):**
  - Push to GitHub → **Actions → Build TH18 Dragon Balloon AI APK → Download artifact `TH18-Dragon-Balloon-AI-APK`**

## Python Backend Requirements (Optional)
- **Python:** 3.12+
- **Core packages:** `fastapi`, `uvicorn`, `pydantic`, `pillow`, `python-multipart`
- **Optional CV / ML packages:** `opencv-python-headless`, `numpy`, `torch`, `torchvision`
- **Testing:** `pytest`, `httpx`
- Install with: `pip install -r backend/requirements.txt`

## Fair-Play & Disclaimer
- This project is a **manual-play companion tool** only.
- It does not read Clash of Clans memory, inject code, bypass security, or automate gameplay taps/gestures.
- All computer-vision detections and loot values are clearly labeled `estimated` until manually verified by the player.
- Clash of Clans is a trademark of Supercell; this project is unofficial and not affiliated with or endorsed by Supercell.
