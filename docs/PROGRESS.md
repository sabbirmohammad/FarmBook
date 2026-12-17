# FarmBook progress

| Phase | Status | Verified | Notes |
|---|---|---|---|
| 0 Setup | done | assembleDebug, testDebugUnitTest (1/1), connectedDebugAndroidTest (1/1), ktlintCheck, detekt | Package `com.farmbook.app`, Gradle 9.6.0, AGP 9.5.3, Hilt, Room, Compose, Navigation, Vico, Coil, WorkManager, DataStore |
| 1 Design system | done | assembleDebug, testDebugUnitTest (4/4), connectedDebugAndroidTest (2/2), ktlintCheck, detekt | `FarmColors` (light/dark/high-sun), `FarmTypography`, `FarmShapes`/`FarmSpacing`, `ProjectGlyph`, core components + `DesignGalleryScreen` |
| 2 Tape Dial | done | assembleDebug, testDebugUnitTest (9/9), connectedDebugAndroidTest (4/4), ktlintCheck, detekt | `TapeDial` (0.1/1.0 ticks, fling/snap, haptics hook, unit toggle kg/lb & cm/in, keypad fallback, ghost marker, reduced motion, TalkBack actions) + `UnitConversions`; physical vibration & macrobenchmark scheduled Phase 11 |
| 3 Database & domain | done | assembleDebug, testDebugUnitTest (16/16), connectedDebugAndroidTest (7/7), ktlintCheck, detekt | Room v1 schema (`1.json`) for 13 CORE + 7 COW tables, DAOs, derived queries, `FarmFormulas`, `MoneyFormatter`, DataStore prefs, debug `SeedDataGenerator` |
| 4 Shell & navigation | done | assembleDebug, testDebugUnitTest (17/17), connectedDebugAndroidTest (7/7), ktlintCheck, detekt | `ProjectModule` + `ProjectModuleRegistry`, 4-step Onboarding, 5-slot bottom bar, context-aware `QuickAddModalSheet`, `TodayScreen`, `ProjectsScreen`, `ProjectHubScreen`, `MoreRoute` |
| 5 Finance engine | done | assembleDebug, testDebugUnitTest (20/20 incl. `FinanceEngineFormulasTest`), connectedDebugAndroidTest (8/8 incl. Journey M5 `Phase5FinanceJourneyTest`), ktlintCheck, detekt | Ledger (add/edit/delete+undo/filter/search/receipt), P&L statement + Vico `PairedColumnChart` + "View as table" + top 5 cost drivers + budget vs actual, Capital assets + depreciation, Labour (workers, attendance, wages, Pay -> ledger), Inventory (stock bars, movements, low-stock alerts) |
| 6 Cow module | done | assembleDebug, testDebugUnitTest (27/27 incl. `CowFormulasTest`), connectedDebugAndroidTest (9/9 incl. Journey M1 `Phase6CowJourneyTest`), ktlintCheck, detekt | Herd list/search/filter/sort + overdue chips, sequential `WeighGroup`, `RecordWeight` Scale `TapeDial` & 3-step illustrated `Tape` wizard (`±5–10%` badge, calibration factor, `±15%` big-change confirmation), AM/PM bulk Milk log, Breeding board + calving auto-calf, Health + milk/meat withdrawal safe dates, Feed inventory deduction + FCR/cost-per-L, `AnimalDetail` (`CattleGrowthChart` Scale vs Tape markers + shaded TargetCurve band + projection, Compare two records, delete+undo, Family tree, photo notes); context Quick Add wired for Cow |
| 7 Poultry module | done | assembleDebug, testDebugUnitTest (30/30 incl. `PoultryFormulasTest`), connectedDebugAndroidTest (11/11 incl. `RoomMigration1To2Test`, Journey M2 `Phase7PoultryJourneyTest`), ktlintCheck, detekt | Room v2 schema (`2.json`) + `MIGRATION_1_2` + 7 Poultry tables (`houses`, `batches`, `batch_dailies`, `batch_weighings`, `egg_records`, `batch_health_events`, `standard_curves`), Cobb 500/Ross 308/ISA Brown/Lohmann standard curves, Fast Daily Log (yesterday prefill + duplicate-day merge + feed inventory deduction), Sample Weighing (bulk & individual CV%/uniformity%), Layer Eggs & Hen-day %, Vaccination schedule + disclaimer, `BatchDetailScreen` + Close batch report, context Quick Add wired for Poultry |
| 8 Fish module | in_progress | | Next step |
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
