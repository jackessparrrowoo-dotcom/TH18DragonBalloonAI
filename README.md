# TH18 Dragon Balloon AI Bot

A complete, modular **Android (Kotlin + Jetpack Compose + Room + Retrofit + TFLite)** and optional **Python 3.12 (FastAPI + SQLite + OpenCV/Pillow)** companion application for Clash of Clans Town Hall 18.

> **Fair-Play & Compliance:** Strictly a manual-play tactical companion. Zero memory reading, zero code injection, zero gesture automation, zero anti-cheat bypass. The optional AccessibilityService has `canPerformGestures="false"` and `canRetrieveWindowContent="false"`.

## Modules Included
1. **Village Screen Analyzer** — Screenshot import + CV detection of Town Hall, Gold/Elixir Storages, Collectors/Mines, Defenses, Walls & Resource Buildings, entry points, `ESTIMATED` vs `VERIFIED` tags, and full **manual correction** editor.
2. **AI Farming Planner** — Stores analyzed villages, ranks them live using the configurable formula:
   `Village Score = (Estimated Gold + Estimated Elixir) - Estimated Army Replacement Cost - Estimated Spell Replacement Cost - Risk Penalty`
   and recommends `CONSIDER` or `SKIP`.
3. **Balloon + Dragon Rider Attack Planner** — Tactical canvas visualization, 8-sector compass ranking, funnel zones, Balloon wave drops, Dragon Rider lines, spell/hero ability timing, weakness prediction, full TH18 Army/CC/Spell/Siege configurator (352 camps, 11 spells, 55 CC + 4 spells + 2 sieges, all 9 Sieges incl. Sky Wagon & Troop Launcher).
4. **Hero Management** — All 6 TH18 heroes (**Grand Warden, Minion Prince, Dragon Duke, Royal Champion, Archer Queen, Barbarian King**), levels, equipment slots & levels (Common 1–18 / Epic 1–27), pets, 4-hero battle squad, **availability & upgrade status**.
5. **Farming Resource Tracker** — Before/after Gold, Elixir, Dark Elixir logging, replacement costs, net profit, totals, averages & trend bar chart.
6. **Wall Manager** — Connected directly to your Farming Resource Tracker (325 TH18 walls, maxed count, remaining, required resources, estimated sessions based on your real avg loot, quick ±1/±5/±10 buttons, CV estimate option).
7. **Floating HUD Companion** — Draggable overlay foreground service with Start Analysis, Stop, Pause, Resume & tabs for Strategy / Army / Heroes / Spells.
8. **Practice Mode & Replay Analysis** — Interactive TH18 drop simulator + replay history analytics.
9. **Optional Python FastAPI Backend** — Full REST API (`/analyze-village`, `/analyze-wall`, `/farming/record`, `/farming/recommend`, `/farming/statistics`, `/attack/strategy`, `/wall-progress`, `/resource-estimate`, `/health`).

## Quick Links
- Requirements & fair-play scope: [REQUIREMENTS.md](REQUIREMENTS.md)
- Build & install APK: [BUILD_AND_INSTALL.md](BUILD_AND_INSTALL.md)
- Architecture overview: [ARCHITECTURE.md](ARCHITECTURE.md)
- Python backend docs: [backend/README.md](backend/README.md)
- License: [MIT License](LICENSE)

## Cloud APK Build (GitHub Actions)
Push this repository to GitHub (public or private) — `.github/workflows/build-apk.yml` automatically runs backend + Kotlin tests and uploads the signed `app-debug.apk` as a downloadable artifact (**Actions → Build TH18 Dragon Balloon AI APK → Artifacts**).

## Verified Locally
- Python backend test suite (`pytest -v` in `backend/`): **7 passed** (CV analysis, wall estimation, resource overrides, exact scoring formula, attack strategy, SQLite persistence, and FastAPI endpoints).
- Android Kotlin APK build & JUnit execution require installing **JDK 17 + Android SDK / Android Studio** (see [BUILD_AND_INSTALL.md](BUILD_AND_INSTALL.md)).
