# Architecture — TH18 Dragon Balloon AI

```
TH18DragonBalloonAI/
├── app/src/main/java/com/coc/th18ai/
│   ├── data/
│   │   ├── catalog/Th18Catalog.kt       # TH18 troops, spells, 9 sieges, 6 heroes, equipment, pets, presets
│   │   ├── model/
│   │   │   ├── GameModels.kt            # Core domain enums & data classes
│   │   │   ├── AnalysisModels.kt        # Attack plan, timeline, drops, practice score
│   │   │   └── FarmingModels.kt         # Scanned structures, scoring config, wall report
│   │   ├── local/
│   │   │   ├── Entities.kt              # Room entities (v2: armies, heroes, strategies, replays, villages, sessions, walls)
│   │   │   ├── Daos.kt                  # Reactive Flow DAOs
│   │   │   └── AppDatabase.kt           # Singleton Room DB ("th18_dragon_balloon_bot.db")
│   │   ├── remote/Th18ApiService.kt     # Retrofit client for all 9+ FastAPI endpoints
│   │   └── repository/Th18Repository.kt # Single source of truth + default seeding
│   ├── domain/
│   │   ├── FarmingPlannerEngine.kt      # Exact scoring formula, stats, wall session estimator
│   │   └── AttackPlanningEngine.kt      # 8-sector scoring, Balloon/Rider drops, hero cues, weaknesses
│   ├── vision/
│   │   └── VillageScreenAnalyzer.kt     # On-device CV HSV clustering + optional TFLite wrapper + sample generator
│   ├── service/
│   │   ├── OverlayStateController.kt    # Shared HUD StateFlow
│   │   ├── FloatingHudService.kt        # Draggable TYPE_APPLICATION_OVERLAY foreground HUD
│   │   └── CompanionAccessibilityService.kt # Strictly read-only foreground detector
│   ├── ui/
│   │   ├── MainViewModel.kt             # MVVM reactive state hub
│   │   ├── theme/Theme.kt               # Dark obsidian + purple/blue/gold palette
│   │   ├── components/UiComponents.kt   # GamingCard, StatusPill, MetricBox, SectionHeader
│   │   └── screens/                     # 7 top-level screens
│   │       ├── HomeScreen.kt
│   │       ├── VillageScannerScreen.kt
│   │       ├── FarmingPlannerScreen.kt
│   │       ├── AttackStrategyScreen.kt  # Tabs: Plan, Army, Abilities, Practice
│   │       ├── WallManagerScreen.kt
│   │       ├── HeroesScreen.kt
│   │       └── HistoryScreen.kt         # Tabs: Farming Log, Replays, Saved Plans
│   ├── Th18Application.kt
│   └── MainActivity.kt
├── app/src/test/java/com/coc/th18ai/Th18EnginesTest.kt
└── backend/
    ├── app/
    │   ├── config.py                    # Configurable capacities, loot estimates, scoring params
    │   ├── database.py                  # SQLite persistence
    │   ├── vision.py                    # OpenCV contours / Pillow HSV fallback + wall analyzer
    │   ├── planner.py                   # Scoring, farming stats, wall report, attack strategy
    │   └── main.py                      # FastAPI routes
    ├── training/train_detector_pytorch.py # Optional PyTorch training scaffold
    ├── tests/test_backend.py            # pytest suite
    ├── requirements.txt
    └── README.md
```

## Compliance Boundary
- Manual play companion only — never injects gestures, reads Clash of Clans memory, modifies APKs, or bypasses game security.
- Every CV output is tagged `estimated` until explicitly verified by the player.
