# 05 · Vibecoding Build Prompts

How to use: put files 01–04 in your project's `/docs` folder. Paste **Section 1** once as the project rules (e.g. `AGENTS.md` / rules file). Then paste the phase prompts **one at a time**, in order. Do not move on until the acceptance checks pass.

## 1. Project rules (paste once)
```
You are a senior Android engineer and product designer building "FarmBook", an offline-first
Android app for managing cow, poultry, fish pond and crop projects.

Source of truth: /docs/01_PRD_and_Farm_Research.md, /docs/02_Architecture_and_Data_Model.md,
/docs/03_UIUX_Design_System.md, /docs/04_Screens_and_User_Flows.md. Read the relevant file
before each task. If something conflicts, ask me.

Stack: Kotlin, Jetpack Compose (Material 3, custom theme), Hilt, Room, Coroutines/Flow,
Navigation Compose, Vico charts, Coil, WorkManager, DataStore. Min SDK 26.

Rules:
- Clean architecture: ui -> domain -> data. ViewModels expose immutable UiState via StateFlow.
- All formulas are pure functions in domain/formulas with unit tests.
- Money = Long minor units. Weight in kg, area in m2, length in cm in storage; convert at UI.
- No hardcoded colours, sizes or strings in feature code: use theme tokens and string resources.
- Every screen: loading, empty, error states, TalkBack labels, dark theme, 200% font scale.
- Never show NaN/Infinity/0 for missing data: show an em dash.
- Offline-first. The only network use in v1 is the optional Google Drive backup/restore.
- Small, reviewable commits. After each task: build, run tests, list what you changed.
- UI quality bar: world-class. Follow the design system exactly. Ask before adding libraries.
```

## 2. Phase prompts

### Phase 0 · Project setup
```
Create the Android project (package com.farmbook.app) with the module/package layout from
file 02 section 2. Add Hilt, Room, Compose, Navigation, Vico, Coil, WorkManager, DataStore
with a version catalog. Add ktlint/detekt, a CI-friendly gradle setup, and an empty
FarmBookTheme. App must build and launch to a blank Today screen.
```
Accept: builds, launches, tests run.

### Phase 1 · Design system
```
Implement core/designsystem from file 03: FarmColors (light/dark) with all tokens and
project accents, Typography (Bricolage Grotesque + Figtree via downloadable fonts, tabular
figures), shapes, spacing, elevation rules. Build components: PrimaryButton, SecondaryButton,
FarmCard, KpiTile, DeltaPill, ProjectCard (with sparkline), UnitCard, VitalStrip, ChartCard,
StepperRow, EmptyState, OfflineChip, UndoSnackbar, BottomSheet scaffold, TopBar with
collapsing accent header. Create a hidden "Design gallery" screen showing every component in
light/dark and large font. Add @Preview for each.
```
Accept: gallery screen matches file 03; contrast and touch-target checks pass.

### Phase 2 · Tape Dial
```
Build the TapeDial composable from file 03 section 6: horizontally draggable/flingable ruler,
0.1 minor ticks, 1.0 major ticks, haptic feedback on major ticks, large live number,
unit toggle, "type instead" numeric keypad fallback, ghost marker for the previous value,
min/max/step params, reduced-motion support, TalkBack increment/decrement actions.
Include a gallery demo and UI tests.
```
Accept: smooth 60fps, haptics, accessible, works with kg/lb and cm/in.

### Phase 3 · Database & domain
```
Implement Room entities, DAOs, relations and migrations for the CORE tables and
COW tables from file 02 (sections 4 and 5). Implement domain models, repositories, and all
formulas in section 10 with unit tests including edge cases (zero days, zero gain,
missing data). Add a seed-data generator (debug only) that creates a farm, 1 project of
each type, 20 animals with 12 months of weight/milk history.
```
Accept: tests green, seed data loads, DAO queries for WeightHistory, LatestTwoWeights,
AdgSeries, ProjectPnL return correct results (test against hand-calculated values).

### Phase 4 · Shell & navigation
```
Build the app shell from file 04: onboarding (A), bottom bar (Today, Projects, +, Money,
More), Quick Add sheet that is context-aware, Today screen (B) wired to real data,
Projects list and project hub (C) using the ProjectModule interface from file 02 section 3.
```
Accept: first-run flow creates farm + projects; navigation, back, state restoration work.

### Phase 5 · Finance engine
```
Implement Money: ledger (add/edit/filter/search), capital assets with depreciation,
labour (workers, attendance calendar, wages, advances), inventory with stock movements and
low-stock alerts, P&L, cost breakdown, monthly trend, ROI, payback, break-even,
budget vs actual. Screens per file 04 section H. Charts follow file 03 section 7.
```
Accept: adding an expense or attendance updates Today and project profit instantly;
formulas verified by tests.

### Phase 6 · Cow module (flagship)
```
Build the full Cow module per file 04 section D and file 01 section 5:
herd list, animal detail, Record Weight flow with Scale and Tape (guided wizard with
Schaeffer estimate and calibration), Growth tab with chart, target band, projection,
compare-two-records, ADG; milk logging; breeding events with expected calving; health
events with withdrawal countdown; feed logs and cost per litre; Cow insights.
Include the Weigh group flow. Use illustrations for the tape wizard steps.
```
Accept: user journey M1 in file 04 passes; weight delta/ADG correct; tape estimate
matches formula; calibration stored; overdue-weighing chip works.

### Phase 7 · Poultry module
```
Add POULTRY tables (file 02 section 6) and the Poultry module per file 04 section E:
batches, fast daily log, sample weighing with uniformity/CV, layer eggs with hen-day %,
health/vaccination templates (editable), batch KPIs (livability, FCR, EPEF, cost/bird),
standard curve compare, close-batch wizard and report.
```
Accept: journey M2 passes; KPIs match unit tests.

### Phase 8 · Fish module
```
Add FISH tables and the Fish module per file 04 section F: pond profile, cycles, stocking,
water quality with editable safe ranges and status colours, sampling -> ADG/SGR/biomass/
survival, feeding with feed-rate % and FCR, pond events, harvest. Out-of-range readings
create alerts and tasks with general-guidance checklist text and a disclaimer.
```
Accept: journey M3 passes; water chart shows shaded safe band.

### Phase 9 · Crop module
```
Add CROP tables and the Crop module per file 04 section G: plots, crop cycles with stage
tracker, activity log (irrigation, fertilizer NPK, pesticide with pre-harvest interval
countdown), scouting with photo and severity, rainfall, soil tests, harvest, season result
(yield/area, cost/area, B:C, break-even) and season comparison.
```
Accept: journey M4 passes.

### Phase 10 · Reports, reminders, backup
```
Implement PDF and Excel/CSV export for the report templates in file 04 section I.
Implement WorkManager reminders per section K with notification channels and deep links.
Implement Google Drive backup and restore exactly as in file 02 section 12
("Google Drive backup & restore"): BackupProvider interface, Drive appDataFolder provider,
Sign in with Google, .farmbook zip with manifest + checksum, resumable upload with progress,
WorkManager schedule (daily/weekly, Wi-Fi only default), retention (7 daily + 4 weekly),
Back up now button, restore flow with schema-version check, temp-DB validation and atomic
swap with rollback, optional passphrase encryption, "Include photos" toggle, and the
Backup screen from file 04 section J2. Also keep a manual export/import of the .farmbook
file to device storage. Read my Google Cloud client IDs from local.properties, never hardcode.
```
Accept: journey M6 passes (backup on one device, restore on another).

### Phase 11 · Polish & hardening
```
Do a full pass against file 03 and 04: motion (Delta pill, count-up, shared elements),
skeleton loaders, empty states with illustrations, High-sun mode, dark theme, TalkBack, font
scale 200%, small-screen (360dp) and tablet layouts, performance profiling with 1,000 animals
and 2 years of data, ProGuard/R8, crash-free handling of all DB migrations, localisation
extraction of every string, app lock (biometric/PIN). Fix all lint warnings.
```
Accept: macrobenchmark scroll jank < 5%, no hardcoded strings, a11y scanner clean.

## 2b. Working in Google Antigravity
- **One-time machine setup:** install Android Studio (or just the Android SDK, platform tools and an emulator image) and a JDK so the agent can run `./gradlew assembleDebug`, unit tests and the emulator. Antigravity is the editor and agent; the Android build toolchain still has to exist on your computer.
- **Docs in the repo:** copy files 01–04 into `/docs`. Put Section 1 (project rules) in the rules file your Antigravity version uses for workspace instructions (for example `AGENTS.md` at the repo root), so every agent session follows it.
- **Task size:** give the agent one phase at a time. For big phases (Cow, Finance) split into "data layer first, then UI", and ask for a short plan before it writes code.
- **Verify every phase:** end each prompt with "build the app, run the tests, and tell me what you couldn't verify". Install on the emulator and try the journeys in file 04 section M yourself.
- **Parallel agents:** you can run separate agents for independent work (for example a Poultry data layer and Design gallery polish) but never two agents on the same files, and never two agents editing the Room schema at once.
- **Commit often:** commit after every accepted phase so you can roll back a bad agent run.
- **Keep secrets out of prompts and git:** Google client IDs and keystore passwords go in `local.properties` / gradle properties (git-ignored).
- **Design check:** after each UI phase, paste a screenshot from the emulator back to the agent with "compare with file 03 and fix differences".

## 3. Handy single prompts (use any time)

**Design critique**
```
Review the [screen name] against file 03 and file 04. List specific mismatches (spacing,
type, colour, copy, states, accessibility) and fix them. Keep the Tape Dial as the one
standout visual moment; remove decoration that doesn't help.
```
**Add a field safely**
```
Add [field] to [entity]. Update entity, migration (with test), DAO, repository, UI form,
validation, display, export, and seed data. Don't break existing data.
```
**Bug fix**
```
Reproduce [bug] with a failing test first, then fix it, then explain the root cause in 2 sentences.
```
**New project type (future)**
```
Add a new ProjectModule for [type, e.g. Dairy processing / Beekeeping / Goat] following the
ProjectModule interface. Propose entities, KPIs and screens first for my approval.
```

## 4. Test checklist (run before every release)
- [ ] Formulas: tape weight, ADG, FCR, livability, EPEF, hen-day %, SGR, biomass, B:C, ROI, depreciation
- [ ] Missing data shows an em dash everywhere
- [ ] Unit conversion round-trips (kg<->lb, cm<->in, acre<->decimal<->ha)
- [ ] Undo works on save and delete
- [ ] Airplane mode: all journeys work
- [ ] Backup/restore integrity
- [ ] Dark, large font, TalkBack, 360dp width
- [ ] 1,000 animals and 2 years of logs stay smooth

## 5. Decisions you still need to make
1. App name and logo.
2. Currency and area/weight units your users prefer by default.
3. Languages for v1.
4. Whether cloud sync and multi-user are needed at launch or after v1.
5. Which breed/strain standard curves to preload (or leave user-entered).
