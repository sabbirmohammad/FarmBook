# FarmBook progress

| Phase | Status | Verified | Notes |
|---|---|---|---|
| 0 Setup | done | assembleDebug, testDebugUnitTest (1/1), connectedDebugAndroidTest (1/1), ktlintCheck, detekt | Package `com.farmbook.app`, Gradle 9.6.0, AGP 9.5.3, Hilt, Room, Compose, Navigation, Vico, Coil, WorkManager, DataStore |
| 1 Design system | done | assembleDebug, testDebugUnitTest (4/4 incl. WCAG contrast checks), connectedDebugAndroidTest (2/2 incl. touch targets, dark, high-sun, 200% font scale), ktlintCheck, detekt | `FarmColors` (light/dark/high-sun), `FarmTypography` (Bricolage + Figtree + `tnum`), `FarmShapes`/`FarmSpacing`, custom `ProjectGlyph`, all core components + `DesignGalleryScreen` |
| 2 Tape Dial | in_progress | | Next step |
| 3 Database & domain | todo | | |
| 4 Shell & navigation | todo | | |
| 5 Finance engine | todo | | |
| 6 Cow module | todo | | |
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
