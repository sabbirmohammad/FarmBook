# FarmBook Upgrade Audit (Doc 06 §8 Step 1)

Audit date: 2026-12-17  
Spec: `/06_Upgrade_Bangla_Currency_Popups.md` (takes priority over `/docs/01`–`05` where they conflict).  
Baseline scanned: `147` Kotlin files in `app/src/main/java`, `SeedDataGenerator.kt` in `app/src/debug`, `Room` schema `v4` (`43` entities), and `app/src/main/res/`.

---

## 0. CRITICAL FINDINGS REQUIRING OWNER DECISION BEFORE STEP 2

1. **Base Currency Mismatch (`USD` vs `BDT`) — Doc 06 §3 STOP Trigger**
   - Doc 06 §3 specifies:
     > *"Base currency (what amounts are stored in) = Taka, in poisha (`Long`). ... Existing data is treated as Taka. If the current app used a different currency symbol or unit for stored money, STOP and tell the owner before migrating."*
   - Observed in current codebase:
     - `UserPreferences.currencyCode` (`DataStoreUserPreferencesRepository.kt:77`, `UserPreferencesRepository.kt:43`) defaults to **`"USD"`**.
     - `Farm.currency` (`CoreModels.kt:13`), `OnboardingUiState.currency` (`OnboardingViewModel.kt:35`), and hub ViewModel defaults (`ProjectsViewModel.kt:36`, `ProjectHubViewModel.kt:46`, `PoultryHubViewModel.kt:64`) all default to **`"USD"`**.
     - `SeedDataGenerator.kt:61` creates the seeded demo farm with `currency = "USD"` and USD-scaled minor amounts (e.g., `budgetTotalMinor = 450_000L` = `$4,500.00`, mastitis `costMinor = 2_400L` = `$24.00`, `Milk sale` = `95_000L` = `$950.00`, `Milking parlour & shed` = `240_000L` = `$2,400.00`).
     - `OnboardingScreen.kt:270` and `SettingsScreen.kt:206` offered 5 currency chips (`"USD"`, `"BDT"`, `"INR"`, `"EUR"`, `"GBP"`) that switched the formatting symbol directly without converting stored `Long` minor amounts (`MoneyFormatter.format(amountMinor, prefs.currencyCode)`). Thus existing stored rows were **not guaranteed to be in a single base currency (`BDT`)**.
   - **Decision needed before Step 2 Room migration (`v4 -> v5`)**:
     - How to handle existing stored money values when upgrading existing installs (`USD` default / multi-currency) and whether to update `SeedDataGenerator` amounts to realistic Taka (`BDT`) poisha amounts.
2. **Gradle Library Addition (`AGENTS.md`: "Ask before adding libraries")**
   - Doc 06 §2 specifies `AppCompatDelegate.setApplicationLocales` + `locales_config.xml` for live in-app language switching.
   - `gradle/libs.versions.toml` and `app/build.gradle.kts` do **not** currently include `androidx.appcompat:appcompat`.
   - **Approval needed before Step 2**: Add `androidx.appcompat:appcompat` (`libs.androidx.appcompat`) and update `MainActivity` to `AppCompatActivity` (plus AppCompat-compatible parent theme).

---

## 1. Strings & Localization Inventory

- **Current XML resources**:
  - `app/src/main/res/values/strings.xml`: `730` `<string>` entries, `0` `<plurals>`, `0` `<string-array>`.
  - `app/src/main/res/values-bn/`: **does not exist yet**.
  - `MissingTranslation` lint check: **not configured as Error** yet in `app/build.gradle.kts`.
  - `locales_config.xml` & `android:localeConfig`: **not present** in `AndroidManifest.xml`.
  - Preloaded domain lists (`Cobb 500`, `Ross 308`, `ISA Brown`, `Lohmann`, `Khaki Campbell`, `Pekin`, `Holstein Cross`, `Tilapia`, `Floating 30% pellet`, ledger categories `"Milk sale"`, `"Broiler / egg sale"`, `"Fish harvest"`, `"Grain sale"`, `"Fertilizer"`, `"Feed"`, `"Chicks"`, `"Egg sales"`, `"Veterinary"`, `"Land lease"`, `"Seed"`, `"Fingerlings"`, `"Pond treatment"`, `"Crop harvest"`, asset class `"Equipment"`) are currently raw English literals inserted into forms/DB/ledger entries instead of stable keys resolved via `strings.xml` + `values-bn/strings.xml`.
- **Hardcoded user-visible strings outside XML**: `657` source lines across `24` module groups (filtering out SQL, routes, and pure IDs):
  - `domain/formulas` (`100` lines across `CowFormulas.kt`, `FishFormulas.kt`, `PoultryFormulas.kt`, `ReminderEvaluator.kt`, `ReportBuilder.kt`): report headers/summaries (`ReportBuilder.kt`), notification/reminder titles & bodies (`ReminderEvaluator.kt`), vaccine names & water parameter labels (`PoultryFormulas.kt`, `FishFormulas.kt`).
  - `core/designsystem` (`84` lines across `10` files): preview/sample text (`DesignGalleryScreen.kt`, `ChartAndInputComponents.kt`, `FarmButtons.kt`, `FarmCards.kt`, `ProjectAndUnitCards.kt`, `FeedbackAndChrome.kt`) + `%` formatting in `FarmCharts.kt`.
  - `data/seed` (`29` lines in `SeedDataGenerator.kt`): farm/project/cow/feed/worker/task/category names and `"USD"`.
  - `data/worker` (`5` lines in `BackupWorker.kt`): status `"OK (... records)"` and notification `"Backup needs attention"`.
  - `core/common` (`8` lines in `UnitConversions.kt`): English unit symbols `"lb"`, `"in"`, `"dec"`, `"acre"`, `"ha"`, `"bigha"`, `"°C"`, `"°F"`.
  - `feature/*`:
    - `feature/fish` (`74` lines across `7` files)
    - `feature/cow` (`71` lines across `9` files)
    - `feature/poultry` (`71` lines across `5` files)
    - `feature/crop` (`58` lines across `7` files)
    - `feature/home` (`20` lines across `4` files, incl. `"Sale"`, `"Feed"`, `"Pond"`, `TodayScreen` preview strings)
    - `feature/projects` (`16` lines across `2` files)
    - `feature/backup` (`10` lines across `2` files)
    - `feature/finance` (`10` lines across `3` files)
    - `feature/labour` (`6` lines across `2` files)
    - `feature/onboarding` (`6` lines across `2` files, incl. `"My Farm"`, `"Owner"`, `"বাংলা (preview)"`)
    - `feature/inventory` (`4` lines across `2` files)
    - `feature/settings` (`3` lines in `SettingsScreen.kt`)
    - `feature/reports` (`1` line in `ReportsViewModel.kt`: `"All farm"`)
  - **Plurals**: Count strings like `"$openDue farm task(s) due today"`, `"$days d"`, `"$cnt animals overdue..."`, `"${list.sumOf { it.totalCount }} eggs"`, `"${info.recordCount} records"` use string interpolation instead of Android `<plurals>`.

---

## 2. Pop-ups Inventory (`126` code references, excluding imports)

| Raw API / Pattern | Count | Locations & Target Replacement |
|---|---:|---|
| `AlertDialog` | 5 | `ChartAndInputComponents.kt:263` (Stepper numeric entry), `TapeDial.kt:668` (TapeDial numeric keypad), `BackupScreen.kt:155` (Restore confirm), `CowRecordWeightSheet.kt:380` (>20% weight jump confirm), `BatchDetailScreen.kt:248` (Close poultry batch confirm) -> replace with **`FarmDialog`** (or **`PickerSheet`** for numeric keypad per §7) |
| `ModalBottomSheet` | 1 | `core/designsystem/component/FeedbackAndChrome.kt:217` (inside legacy `FarmBottomSheet`) -> refactor into **`FarmSheet`** (Compact / Half / Expanded detents, sticky 56dp button + check morph, dirty discard guard) |
| `FarmBottomSheet` (legacy wrapper) | 38 | `feature/cow` (7), `feature/crop` (7), `feature/fish` (7), `feature/poultry` (5), `feature/finance` (2), `feature/inventory` (2), `feature/labour` (2), `feature/home` (`QuickAddSheet`), `feature/projects` (`ProjectsScreen`), `core/designsystem` (`FarmCharts`, `DesignGalleryScreen`) -> migrate to **`FarmSheet`** / **`PickerSheet`** / **`ChoiceSheet`** / **`ActionSheet`** |
| `DropdownMenu` / `DropdownMenuItem` / `ExposedDropdownMenuBox` | 0 | None present |
| `Toast` | 0 | None present |
| `DatePickerDialog` / `TimePickerDialog` | 0 | None present (date input uses text or presets -> migrate date selection to **`PickerSheet`**) |
| `Snackbar` / `SnackbarHost` / `SnackbarHostState` / `showSnackbar` / `showUndoSnackbar` | 82 refs (22 `SnackbarHostState`, 48 `showSnackbar`, 5 `showUndoSnackbar`, 3 `FarmUndoSnackbarHost`, 2 `SnackbarHost`, 1 `Snackbar`) | `MainActivity.kt` (`L224, L236, L394`), `ProjectHubScreen.kt` (uses raw `SnackbarHost` at `L375` + 27 `showSnackbar` calls!), `AnimalDetailScreen.kt`, `PlotDetailScreen.kt`, `PondDetailScreen.kt`, `BatchDetailScreen.kt`, `TodayScreen.kt`, `BackupScreen.kt`, `LedgerAndPnlTabs.kt`, `MoneyScreen.kt`, `LabourTab.kt`, `MoreScreen.kt`, `ReportsScreen.kt`, `SettingsScreen.kt` -> replace with single central **`FarmSnackbar`** controller + host (4s / 6s with action, max 1 visible, TalkBack announced) |

---

## 3. Manual Money, Number, Date & Unit Formatting / Parsing

- `core/common/money/MoneyFormatter.kt`: Uses `NumberFormat.getCurrencyInstance(locale)`, defaults to `"USD"`, uses `RoundingMode.HALF_UP` (spec requires `HALF_EVEN`), lacks lakh/crore grouping (`12,34,567` / `১২,৩৪,৫৬৭`), lacks Bangla compact (`১.২৫ লাখ`, `২.৫ কোটি`), lacks FX conversion / manual USD rate support, lacks Bengali digit (`০–৯`) output & input normalization.
- `feature/cow/CowFormatters.kt`: Uses `DateTimeFormatter.ofPattern("d MMM", Locale.US)` and `"d MMM yyyy"`, `String.format(Locale.US, "%.1f %s", ...)`. Also reused outside `cow` by `poultry`, `fish`, `crop`, `home`!
- **Raw `String.format`, `%.xf`, `DateTimeFormatter`, `UnitConversions`, `toDoubleOrNull`/`toIntOrNull`/`toLongOrNull`**: **`43` Kotlin files, `410` lines**:
  - `domain/formulas`: `ReportBuilder.kt` (30 calls), `FishFormulas.kt` (5 calls), `CropFormulas.kt` (2 calls)
  - `core/designsystem/component`: `TapeDial.kt` (12 calls incl. `Double.toDoubleOrNull()` parsing without Bengali digit normalization), `ChartAndInputComponents.kt`, `DesignGalleryScreen.kt`, `FarmCharts.kt`
  - `feature/*`: every screen (`AnimalDetailScreen` 48 lines, `CowHubTabs` 49 lines, `CropHubTabs` 45 lines, `FishHubTabs` 31 lines, `PoultryHubTabs` 30 lines, `CropActionSheets` 32 lines, `PoultryActionSheets` 20 lines, `CowActionSheets` 20 lines, `LedgerAndPnlTabs` 21 lines, `FishActionSheets` 19 lines, `ProjectHubViewModel` 15 lines, `TodayScreen`/`TodayViewModel` 14 lines, `BatchDetailScreen` 11 lines, `CowGrowthCharts` 11 lines, `PondDetailScreen` 10 lines, `LabourTab` 10 lines, `SettingsScreen` 4 lines, `BackupScreen` 5 lines, `AssetsTab` 5 lines, `ReportsScreen` 2 lines, etc.).
  - All numeric text inputs currently call `.toDoubleOrNull()`, `.toIntOrNull()`, or `.filter { it.isDigit() }` which do not normalize Bengali numerals (`০`–`৯`) cleanly through one parser.
- **Reports & Exports (`FarmReportExporter.kt`, `ReportBuilder.kt`)**:
  - `FarmReportExporter.kt` uses Android `Paint()` with default system font and `isFakeBoldText = true` (explicitly forbidden for Bangla in Doc 06 §5!), truncates cells via `.take(18)` (unsafe for Bangla vowel signs/conjuncts!), lacks embedded Bangla TTF font, lacks `"Rate: ৳__ · updated on <date>"` subtitle when viewing USD, and CSV export (`csvRow` in `FarmReportExporter.kt`) needs UTF-8 BOM/verified UTF-8 encoding + localized headers.

---

## 4. Typography, Fonts & Units Audit

- **Fonts (`core/designsystem/theme/FarmTypography.kt`)**:
  - Currently uses Google Fonts provider (`Bricolage Grotesque`, `Figtree`) via GMS downloadable fonts — **no Hind Siliguri, no Anek Bangla, no Noto Sans Bengali fallback, and no offline bundled `.ttf` resources** in `app/src/main/res/font/`.
  - No `LineHeightStyle(alignment = Center, trim = Trim.None)` set on styles; body `lineHeight` is `24sp / 16sp = 1.5x`, caption `12sp` (spec requires min `14sp` for Bangla text, no `letterSpacing`, no italics, no faux bold), `label` is `14sp / 18sp` (`1.28x` — must increase to >= `1.4x–1.5x` for Bangla).
- **Local Units (`UnitConversions.kt`, `UserPreferencesRepository.kt`)**:
  - Canonical storage (`kg`, `m²`, `cm`) already matches Doc 06 §4.
  - Missing configurable conversions / units required by Doc 06 §4:
    - Editable `মণ / maund` weight in kg (default `40.0` kg) + `গ্রাম / g` + `বস্তা / feed bag` (configurable `25` or `50` kg).
    - Editable `বিঘা / bigha` size in `শতাংশ / decimal` (default `33.0`, currently hardcoded `1337.803776` m²!).
    - Configurable `ট্রে / tray` egg count (default `30`).
    - Milk volume unit `লিটার / L`.

---

## 5. Room Schema v4 Entities Storing Money (`26` columns across `21` tables)

Inspected `app/schemas/com.farmbook.app.data.local.db.FarmBookDatabase/4.json` (`43` total entities):

| Table | Money / Currency Column(s) | SQLite Type / Nullability | Migration Action (`v4 -> v5`) |
|---|---|---|---|
| `farms` | `currency` | `TEXT NOT NULL` | Normalize base currency to `"BDT"` (pending owner decision on conversion of legacy non-BDT rows) |
| `projects` | `budgetTotalMinor` | `INTEGER NULL` | Keep `Long` poisha |
| `ledger_entries` | `amountMinor`, `ratePerUnitMinor`, `paidAmountMinor` | `INTEGER NOT NULL` / `NULL` / `NOT NULL` | Add `enteredCurrency TEXT`, `enteredAmountMinor INTEGER`, `fxRateUsed REAL` |
| `capital_assets` | `costMinor`, `salvageValueMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `workers` | `rateMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `wage_payments` | `amountMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `stock_movements` | `unitCostMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `animals` | `purchasePriceMinor` | `INTEGER NULL` | Add entry audit columns |
| `health_events` | `costMinor` | `INTEGER NULL` | Add entry audit columns |
| `feed_logs` | `costMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `batches` | `chickCostMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `egg_records` | `saleAmountMinor` | `INTEGER NULL` | Add entry audit columns |
| `batch_health_events` | `costMinor` | `INTEGER NULL` | Add entry audit columns |
| `stockings` | `costMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `fish_feed_logs` | `costMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `pond_events` | `costMinor` | `INTEGER NULL` | Add entry audit columns |
| `fish_harvests` | `pricePerKgMinor`, `totalAmountMinor` | `INTEGER NOT NULL` | Add entry audit columns |
| `plots` | `leaseCostMinor` | `INTEGER NULL` | Add entry audit columns |
| `crop_cycles` | `seedCostMinor` | `INTEGER NULL` | Add entry audit columns |
| `crop_activities` | `costMinor` | `INTEGER NULL` | Add entry audit columns |
| `crop_harvests` | `pricePerKgMinor`, `totalRevenueMinor` | `INTEGER NULL` / `NOT NULL` | Add entry audit columns |
