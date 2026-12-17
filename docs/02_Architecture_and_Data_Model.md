# 02 · Architecture & Data Model

## 1. Tech stack (Android native)
| Layer | Choice |
|---|---|
| Language | Kotlin 2.x |
| UI | Jetpack Compose + Material 3 (custom theme from file 03) |
| Architecture | MVVM + Clean (ui → domain → data), unidirectional data flow, `StateFlow` |
| DI | Hilt |
| Local DB | Room (SQLite), optional SQLCipher later |
| Async | Coroutines + Flow |
| Navigation | Navigation Compose (type-safe routes) |
| Charts | Vico (Compose-native) |
| Images | Coil, CameraX for capture |
| Background | WorkManager (reminders, backups) |
| Prefs | DataStore |
| Export | PDF via `PdfDocument`, Excel/CSV via Apache POI-lite or CSV writer |
| Backup (v1) | Google Drive `appDataFolder` via Drive API v3, Google sign-in (Credential Manager + Authorization API), behind a `BackupProvider` interface |
| Sync (v1.2) | Firebase Auth + Firestore **or** Supabase, behind a `SyncRepository` interface |
| Testing | JUnit5, Turbine, Compose UI tests, Room in-memory tests |
| Min SDK | 26, target latest |

## 2. Module / package layout
```
app/
 core/        design system, theme, common components, utils, units, money
 data/        room (entities, daos, db), repositories impl, backup, sync
 domain/      models, use cases, formulas (pure Kotlin, 100% unit-tested)
 feature/
   onboarding/ home/ projects/ finance/ labour/ inventory/ tasks/
   cow/ poultry/ fish/ crop/ reports/ settings/
```
Rule: **all formulas live in `domain/formulas`** as pure functions with unit tests (see file 05).

## 3. Strategy for per-project "personalization"
Use **shared core tables + type-specific tables**. Do NOT store everything in one generic JSON blob; charts and queries need real columns.

Each project type implements a `ProjectModule` interface:
```kotlin
interface ProjectModule {
  val type: ProjectType
  val unitLabel: StringRes            // "Animal", "Batch", "Pond", "Plot"
  val quickActions: List<QuickAction> // e.g. Record weight, Log milk
  val dashboardWidgets: List<DashboardWidget>
  val kpis: List<KpiDefinition>
  val reminderRules: List<ReminderRule>
  fun navGraph(builder: NavGraphBuilder)
}
```
Adding a new project type later = add a module, no core changes.

## 4. Core entities (Room)
All tables: `id` (UUID string), `createdAt`, `updatedAt`, `deletedAt?` (soft delete), `syncState`.

**Farm**(name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, logoUri)
**Project**(farmId, type[COW|POULTRY|FISH|CROP], name, status[ACTIVE|PAUSED|CLOSED], startDate, endDate?, colorKey, budgetTotal?, notes)
**LedgerEntry**(projectId, unitRef?{unitType,unitId}, kind[INVESTMENT|EXPENSE|LABOUR|INCOME], category, amount, date, qty?, unitName?, ratePerUnit?, partyName?, paidAmount, paymentMethod, receiptUri?, note)
**Category**(farmId?, kind, name, iconKey, isCustom)
**CapitalAsset**(projectId, name, cost, purchaseDate, salvageValue, lifeMonths, assetClass)
**Worker**(farmId, name, phone?, payType[DAILY|MONTHLY|PIECE], rate, photoUri?, active)
**Attendance**(workerId, projectId, date, status[PRESENT|HALF|ABSENT], hours?, overtimeHours?)
**WagePayment**(workerId, amount, date, type[SALARY|ADVANCE|BONUS], note)
**InventoryItem**(farmId, name, category[FEED|MEDICINE|SEED|FERTILIZER|PESTICIDE|OTHER], unit, minStock)
**StockMovement**(itemId, projectId?, qtyDelta, unitCost, date, reason[PURCHASE|USAGE|ADJUST|WASTE], linkedLogId?)
**Task**(projectId?, unitRef?, title, dueAt, repeatRule?, status, source[MANUAL|AUTO], ruleKey?)
**Attachment**(ownerType, ownerId, uri, kind[PHOTO|VOICE|FILE], caption)
**Note**(ownerType, ownerId, text, date)

## 5. COW tables
**Animal**(projectId, tag, name?, photoUri?, breed, sex, dob?, dobEstimated, mode[DAIRY|BEEF|BREEDING|CALF], source[BORN|PURCHASED], purchaseDate?, purchasePrice?, damId?, sireId?, groupName?, status[ACTIVE|SOLD|DEAD|TRANSFERRED], statusDate?)
**AnimalWeight**(animalId, date, method[SCALE|TAPE], weightKg, heartGirthCm?, bodyLengthCm?, heightCm?, bcs?, estimatedWeightKg?, calibrationFactor?, photoUri?, note)
**MilkRecord**(animalId, date, amLitres, pmLitres, fatPct?, snfPct?, scc?)
**BreedingEvent**(animalId, date, type[HEAT|AI|NATURAL|PREG_CHECK|CALVING|ABORTION|DRY_OFF], bullOrSemenId?, result?, expectedCalvingDate?, calfAnimalId?, note)
**HealthEvent**(animalId, date, type[VACCINE|DEWORM|TREATMENT|VET_VISIT|DEATH], name, dose?, vet?, cost?, nextDueDate?, withdrawalMilkDays?, withdrawalMeatDays?, note)
**FeedLog**(projectId, animalId?|groupName?, date, itemId, qtyKg, cost)
**TargetCurve**(projectId, breed/mode, ageMonths, targetKg) — user editable

## 6. POULTRY tables
**House**(projectId, name, capacity, areaSqm?)
**Batch**(projectId, houseId?, type[BROILER|LAYER|BREEDER|OTHER], strain, hatchery?, placedDate, birdsPlaced, costPerChick, expectedEndDate?, status, closedDate?)
**BatchDaily**(batchId, date, mortality, culls, feedKg, waterL?, tempMin?, tempMax?, humidity?, lightHours?, litterScore?, note)
**BatchWeighing**(batchId, date, sampleCount, totalSampleKg, minKg?, maxKg?, uniformityPct?, cvPct?)
**EggRecord**(batchId, date, good, cracked, broken, avgEggWeightG?, traysSold?)
**BatchHealthEvent**(batchId, date, type[VACCINE|MEDICATION|DISEASE|VET], name, dose?, route?, cost?, note)
**StandardCurve**(strain, dayOrWeek, targetWeightG?, targetFeedG?, targetProductionPct?)

## 7. FISH tables
**Pond**(projectId, name, areaValue, areaUnit, avgDepthM, waterSource?, soilType?, photoUri?)
**Cycle**(pondId, startDate, endDate?, status, notes)
**Stocking**(cycleId, date, species, count, avgWeightG, costTotal, source?)
**WaterQuality**(pondId, dateTime, doMgL?, ph?, tempC?, ammonia?, nitrite?, secchiCm?, alkalinity?, hardness?, salinity?, note)
**SafeRange**(pondId?, parameter, min, max) — editable
**FishSampling**(cycleId, species, date, sampleCount, totalWeightG)
**FishFeedLog**(cycleId, date, itemId, qtyKg, timesPerDay?)
**PondEvent**(pondId, date, type[LIMING|FERTILIZER|PROBIOTIC|CHEMICAL|WATER_EXCHANGE|AERATOR|DISEASE|MORTALITY|PREDATOR], detail, qty?, unit?, cost?, hours?)
**FishHarvest**(cycleId, date, type[PARTIAL|TOTAL], species, count?, weightKg, pricePerKg?, buyer?, grade?)

## 8. CROP tables
**Plot**(projectId, name, areaValue, areaUnit, soilType?, irrigationSource?, ownership[OWN|LEASED], leaseCost?, lat?, lng?, boundaryJson?)
**CropCycle**(plotId, crop, variety?, season, sowDate?, expectedHarvestDate?, seedQty?, seedCost?, stage, status)
**CropActivity**(cycleId, date, type[LAND_PREP|SOWING|IRRIGATION|FERTILIZER|PESTICIDE|HERBICIDE|WEEDING|PRUNING|OTHER], product?, dose?, qty?, unit?, nPct?, pPct?, kPct?, hours?, cost?, phiDays?, note)
**Scouting**(cycleId, date, kind[PEST|DISEASE|WEED|NUTRIENT|OTHER], severity1to5, lat?, lng?, photoUri?, note)
**Rainfall**(plotId?|projectId, date, mm)
**SoilTest**(plotId, date, ph, n?, p?, k?, organicCarbon?, ec?, lab?)
**CropHarvest**(cycleId, date, qty, unit, moisturePct?, grade?, storage?, soldQty?, pricePerUnit?, buyer?, lossQty?)

## 9. Key derived queries (implement as DAO queries / use cases)
- `ProjectPnL(projectId, from, to)`: income, expense, labour, depreciation, net, ROI.
- `CostBreakdown(projectId, period)`: by category (donut/bar).
- `MonthlyTrend(projectId, 12 months)`: income vs cost (line/bar).
- `UnitProfit(unitRef)`: cost & income for one cow / batch / pond / plot.
- Cow: `WeightHistory(animalId)`, `LatestTwoWeights`, `AdgSeries`, `HerdAdgRanking`, `OverdueWeighing(days)`.
- Poultry: `BatchSummary` (livability, FCR, EPEF, cost/bird), `ProductionCurveVsStandard`.
- Fish: `PondSummary` (biomass, survival, FCR, SGR), `WaterTrend(parameter)`.
- Crop: `CycleSummary` (yield/area, cost/area, B:C, break-even).

## 10. Formula contracts (`domain/formulas`)
```kotlin
fun tapeWeightKg(hgCm: Double, blCm: Double) = hgCm * hgCm * blCm / 10838.0
fun adg(wPrev: Double, wNow: Double, days: Int) = if (days > 0) (wNow - wPrev) / days else 0.0
fun fcr(feedKg: Double, gainKg: Double) = if (gainKg > 0) feedKg / gainKg else null
fun livabilityPct(placed: Int, mortalityTotal: Int) = (placed - mortalityTotal) * 100.0 / placed
fun epef(livabilityPct: Double, liveWtKg: Double, ageDays: Int, fcr: Double) =
    livabilityPct * liveWtKg / (ageDays * fcr) * 100.0
fun henDayPct(eggs: Int, hensAlive: Int) = eggs * 100.0 / hensAlive
fun sgrPctPerDay(w1: Double, w2: Double, days: Int) = (ln(w2) - ln(w1)) / days * 100.0
fun biomassKg(survivors: Int, avgWeightG: Double) = survivors * avgWeightG / 1000.0
fun benefitCost(revenue: Double, totalCost: Double) = revenue / totalCost
fun breakEvenPrice(totalCost: Double, units: Double) = totalCost / units
fun roiPct(net: Double, invested: Double) = net / invested * 100.0
fun monthlyDepreciation(cost: Double, salvage: Double, lifeMonths: Int) = (cost - salvage) / lifeMonths
fun expectedCalving(serviceDate: LocalDate) = serviceDate.plusDays(283)
```
Guard every division; return `null` (shown as "—") instead of NaN/∞.

## 11. Money & units
- Store money as `Long` minor units (or `BigDecimal` → string). Never `Double`.
- Store weights in **kg**, areas in **m²**, lengths in **cm**; convert only at the UI edge using the user's unit settings.
- Dates: `LocalDate` / `Instant`, stored as epoch days/millis.

## 12. Offline, backup, sync
- Room is the source of truth. The phone always works fully offline; Google Drive is only the backup copy.

### Google Drive backup & restore
**What is backed up:** one `.farmbook` zip = Room DB snapshot (use `wal_checkpoint(TRUNCATE)` first, or SQLite backup API) + `manifest.json` (app version, DB schema version, created at, device name, record counts, checksum) + attachments (photos/voice, optional toggle "Include photos").

**Where it goes:** the app's hidden **`appDataFolder`** in the user's Google Drive (scope `https://www.googleapis.com/auth/drive.appdata`). It needs no sensitive-scope review, doesn't clutter the user's Drive, and survives phone changes. Optional later: a visible "FarmBook" folder with scope `drive.file` so users can see/download backups.

**How:**
- Sign-in: Credential Manager + Google Identity Services (Sign in with Google), then the Authorization API to request the Drive scope. Never ask for full Drive access.
- Drive calls: Drive REST API v3 through the Google API client or Retrofit/Ktor with the access token. Use **resumable upload** for large files.
- Interface (keep Drive behind it so another provider could be added):
```kotlin
interface BackupProvider {
  suspend fun signIn(): Result<BackupAccount>
  suspend fun upload(file: File, onProgress: (Float) -> Unit): Result<BackupInfo>
  suspend fun list(): Result<List<BackupInfo>>
  suspend fun download(id: String, to: File, onProgress: (Float) -> Unit): Result<Unit>
  suspend fun delete(id: String): Result<Unit>
  suspend fun signOut()
}
```
- Scheduling: WorkManager periodic job (daily or weekly, user choice) with constraints: network connected (option: **Wi-Fi only**, default on), battery not low. Plus a manual **Back up now** button. Exponential backoff on failure; notify only after 3 consecutive failures.
- Retention: keep the latest 7 daily and 4 weekly backups, delete older ones.
- Size control: compress images to ~1600 px before archiving, skip unchanged media using a hash list, show estimated size before upload.
- Optional passphrase: encrypt the zip with AES-GCM (key from passphrase via PBKDF2/Argon2). Warn clearly that a lost passphrase cannot be recovered.

**Restore:**
1. Sign in with the same Google account → list backups (date, device, size, farms, record counts).
2. Download → verify checksum → read manifest.
3. If backup schema version > app schema version: ask the user to update the app. If older: run Room migrations on the restored DB.
4. Restore into a temp DB first, validate, then swap atomically; keep the previous DB as a rollback until the user confirms.
5. Offer **Replace this phone's data** (default for a fresh install) vs **Cancel**. Do not attempt merge in v1.

**Status UI:** "Last backup: today 9:14 pm · 18 MB · Google Drive", progress bar, error messages with next step ("Drive is full. Free some space or turn off photos in backups.").

**Google Cloud setup (one-time, needed before this works):**
1. Create a Google Cloud project, enable **Google Drive API**.
2. Configure the OAuth consent screen (add `drive.appdata` scope, add test users while in testing).
3. Create an **Android OAuth client** with the app's package name and SHA-1 fingerprint (debug **and** release/Play signing key).
4. Create a **Web client ID** if Credential Manager needs a server client ID.
5. Never commit secrets; keep client IDs in `local.properties`/build config.
Also add Android **Auto Backup** rules (`allowBackup` with include/exclude rules) as a second safety net, but treat the Drive `.farmbook` backup as the official one.
- Sync (v1.2): change-log table + last-write-wins per record, soft deletes, conflict log. Keep behind `SyncRepository`.

## 13. Security
App lock (biometric/PIN), no analytics PII, attachments in app-private storage, optional DB encryption, runtime permission requests only at point of use (camera, mic, notifications, location).
