# FarmBook progress

| Phase | Status | Verified | Notes |
|---|---|---|---|
| 0 Setup | done | assembleDebug, testDebugUnitTest (1/1), connectedDebugAndroidTest (1/1), ktlintCheck, detekt | Package `com.farmbook.app`, Gradle 9.6.0, AGP 9.5.3, Hilt, Room, Compose, Navigation, Vico, Coil, WorkManager, DataStore |
| 1 Design system | done | assembleDebug, testDebugUnitTest (4/4), connectedDebugAndroidTest (2/2), ktlintCheck, detekt | `FarmColors` (light/dark/high-sun), `FarmTypography`, `FarmShapes`/`FarmSpacing`, `ProjectGlyph`, core components + `DesignGalleryScreen` |
| 2 Tape Dial | done | assembleDebug, testDebugUnitTest (9/9), connectedDebugAndroidTest (4/4), ktlintCheck, detekt | `TapeDial` (0.1/1.0 ticks, fling/snap, haptics hook, unit toggle kg/lb & cm/in, keypad fallback, ghost marker, reduced motion, TalkBack actions) + `UnitConversions`; physical vibration & macrobenchmark scheduled Phase 11 |
| 3 Database & domain | done | assembleDebug, testDebugUnitTest (16/16), connectedDebugAndroidTest (7/7), ktlintCheck, detekt | Room v1 schema (`1.json`) for 13 CORE + 7 COW tables, DAOs, derived queries, `FarmFormulas`, `MoneyFormatter`, DataStore prefs, debug `SeedDataGenerator` |
| 4 Shell & navigation | done | assembleDebug, testDebugUnitTest (17/17), connectedDebugAndroidTest (7/7), ktlintCheck, detekt | `ProjectModule` + `ProjectModuleRegistry`, 4-step Onboarding, 5-slot bottom bar, context-aware `QuickAddModalSheet`, `TodayScreen`, `ProjectsScreen`, `ProjectHubScreen`, `MoreRoute` |
| 5 Finance engine | done | assembleDebug, testDebugUnitTest (20/20 incl. `FinanceEngineFormulasTest`), connectedDebugAndroidTest (8/8 incl. Journey M5 `Phase5FinanceJourneyTest`), ktlintCheck, detekt | Ledger (add/edit/delete+undo/filter/search/receipt), P&L statement + Vico `PairedColumnChart` + "View as table" + top 5 cost drivers + budget vs actual, Capital assets + depreciation, Labour (workers, attendance, wages, Pay -> ledger), Inventory (stock bars, movements, low-stock alerts) |
| 6 Cow module | in_progress | | Next step |
| 7 Poultry module | todo | | |
| 8 Fish module | todo | | |
| 9 Crop module | todo | | |
| 10 Reports, reminders, Drive backup | todo | | |
| 11 Polish & hardening | todo | | |

## Working defaults (until owner overrides)
- App name & ID: `FarmBook` (`com.farmbook.app`), adaptive geometric vector icon.
- Default units & currency: `USD ($)` (configurable to `BDT (৳)` and others), `kg`, `decimal` / `acre` / `hectare`, `°C`.
- Languages: English (`en`) in `strings.xml` (localization-ready, RTL-safe).
- Standard curves: Preload editable defaults for Cobb 500, Ross 308, ISA Brown, Lohmann, and standard dairy/beef growth curves.

## Open questions / needs from the owner
- Google Cloud Android + Web OAuth client IDs and signing key SHA-1 in `local.properties` (needed before Phase 10 Drive backup verification).
