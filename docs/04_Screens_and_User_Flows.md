# 04 · Screens & User Flows

Use the tokens and components from file 03. Data fields come from file 02. KPI definitions come from file 01.

## A. Onboarding & setup
1. **Welcome** (1 screen): app name, one line ("Know what every animal, pond and field earns."), `Get started`.
2. **Farm setup**: farm name, currency, units (weight, area), language. Defaults pre-filled.
3. **Pick your projects**: four large cards (Cow, Poultry, Fish, Crop), multi-select, each with a small illustration + one-line promise. Selecting creates empty projects.
4. **Optional starter data**: "Add your first cow / batch / pond / plot now" or `Skip, I'll do it later`.
5. Lands on **Today** with a friendly empty state and a checklist ("Add first record", "Add a worker", "Add an expense").

## B. Today (home)
- Header: farm name, date, offline chip.
- **Farm profit card**: this month net profit (hero number), delta vs last month, mini income-vs-cost columns.
- **Project strip**: horizontal project cards (key KPI + sparkline).
- **Due today**: tasks (vaccination, weighing, water test, irrigation, payments due), swipe to complete, tap to open.
- **Alerts**: low stock, high mortality, water out of range, overdue weighing, milk withdrawal active.
- **Insight of the week**: one sentence generated from data.

## C. Projects list & project hub
- Grid/list toggle. `＋ New project` (choose type).
- Hub (common): accent header with project name, status, **4 KPI tiles** (type specific), tab row, floating `＋`.
- Common tabs: `Overview · Units · Logs · Money · Insights`; each type renames/reorders (below).

## D. COW module

### D1. Cow hub
KPI tiles: Animals · Milk today (L) · Avg ADG (kg/day) · Profit this month.
Tabs: `Herd · Milk · Breeding · Health · Feed · Money · Insights`.

### D2. Herd list
Search, filters (mode, group, status), sort (tag, ADG, last weighed). Animal card: photo, tag + name, age, latest weight with Delta pill, next due chip. **Overdue weighing** appears as an amber chip. Bulk action: "Weigh group" (go through animals one by one with Tape Dial, next/prev).

### D3. Animal detail
Header: photo, tag, name, breed, age, status. Quick actions: `Record weight`, `Log milk`, `Add event`, `Add expense`.
Sections (scroll or tabs): **Growth**, Milk, Breeding, Health, Money, Family tree (dam/sire/calves), Notes & photos.

### D4. Growth tab (flagship)
- Hero: latest weight (44sp), Delta pill vs previous, ADG, days since last weighing.
- **Weight chart**: line of all records, points shaped differently for Scale vs Tape (legend), shaded target band, projection dotted line to target weight with "Reaches 350 kg around 14 Mar".
- **Compare**: choose any two records (or "vs previous / vs 30 days ago / vs birth") → side-by-side: weight, HG, BL, BCS, photo.
- History list: date, method chip, weight, delta, tap to edit; swipe to delete with undo.
- Insight sentence: "Gaining 0.62 kg/day, 12% above herd average."

### D5. Record weight flow
Bottom sheet, 2 steps max:
1. **Method toggle**: `Scale` | `Tape`.
2. **Scale**: Tape Dial (kg), ghost marker at last weight, optional BCS stepper, optional photo, `Save weight`.
   **Tape**: wizard Step 1 "Heart girth" (illustration, cm/in input), Step 2 "Body length" (illustration), Step 3 result: **Estimated weight** big, labelled "estimate ±5–10%", shows Delta pill vs previous, buttons `Save estimate` and `I have a scale reading too` (saves both and stores calibration factor).
Validation: plausible ranges by mode/age, warn if change > ±15% since last record ("That's a big change. Save anyway?").
After save: sheet closes, Delta pill animates, snackbar with `Undo`.

### D6. Milk tab
Today summary (AM/PM per cow or herd total), quick-log list: each lactating cow row with stepper for litres, `Save all`. Charts: daily total (columns), per-cow lactation curve, fat/SNF trend, cost per litre. 

### D7. Breeding tab
Timeline per cow; board view "Heat → Served → Pregnant → Dry → Calving soon" (columns/swipeable tabs). Add-event sheet adapts per type; expected calving date auto-fills; calving creates calf profile.

### D8. Health tab
Upcoming vaccinations, active treatments with withdrawal countdown ("Milk safe from 21 Dec"), history, cost per animal.

### D9. Feed tab
Ration per group, daily feed log, cost per animal/day, feed cost per litre, FCR for beef groups.

### D10. Cow Insights
Charts: herd ADG ranking (bar), milk per cow, feed cost per litre trend, profit per animal, calving interval, mortality.

## E. POULTRY module

### E1. Poultry hub
KPI tiles: Live birds · Livability % · FCR · Profit (batch).
Tabs: `Batches · Daily log · Weights · Eggs (layers) · Health · Money · Insights`.

### E2. Batch list
Card: batch name, type, age (days), birds alive, livability, FCR, status chip (`Growing`, `Ready to sell in 4 days`, `Closed`). Closed batches show profit.

### E3. Batch detail
Hero: age in days, alive birds, today's mortality. Tiles: Livability, FCR, Avg weight vs standard, EPEF, Cost/bird, Projected profit. Charts: mortality (columns, with spike highlight), feed per day vs standard, weight vs standard curve, cumulative cost.

### E4. Daily log (fast path)
One sheet: stepper rows `Mortality`, `Culls`, `Feed (kg)`, optional `Water`, `Temp min/max`. Defaults to yesterday's feed. `Save today`. Duplicate-day protection.

### E5. Sample weighing
Enter count + total kg (or individual weights keypad with running average); shows average, uniformity %, vs standard (Delta pill).

### E6. Eggs (layer)
Stepper for good/cracked/broken, egg weight, auto hen-day %, trays; chart production % vs standard curve with peak marker.

### E7. Close batch
Wizard: final sale (birds, kg, price) → summary of P&L, FCR, EPEF, livability → save as report and archive.

## F. FISH module

### F1. Fish hub
KPI tiles: Ponds · Biomass (kg) · Survival % · Profit (cycle).
Tabs: `Ponds · Water · Growth · Feeding · Events · Money · Insights`.

### F2. Pond list
Pond card: name, area, species, day of cycle, **Vital strip** (DO, pH, temp with status colours), last water test age, next action.

### F3. Pond detail
Hero: day of cycle, estimated biomass, average weight. Tabs/sections: Water, Growth, Feeding, Events, Harvest, Money.
- **Water**: latest readings as gauge tiles with safe range; trend chart with shaded safe band; `Add water test` (stepper/dial per parameter, only fill what you measured). Out-of-range creates an alert with a suggested checklist (e.g., "Check aeration; consider reducing feed") labelled as general guidance.
- **Growth**: sampling entries, avg weight chart, ADG, SGR, projected harvest date.
- **Feeding**: log, feed rate % biomass (suggested vs actual), FCR.
- **Events**: timeline (liming, fertilizer, aerator hours, mortality).
- **Harvest**: partial/total entries, price, yield per decimal/ha.

### F4. New cycle wizard
Pond prep cost → stocking (species, count, avg weight, cost) → density shown live → done.

## G. CROP module

### G1. Crop hub
KPI tiles: Active plots · Total area · Cost to date · Expected margin.
Tabs: `Plots · Activities · Scouting · Weather & soil · Harvest · Money · Insights`.

### G2. Plot list/map
List with crop, stage progress bar (stage steps), days since sowing, cost to date. Optional map view with pins.

### G3. Plot detail
Hero: crop + stage, days after sowing, next activity. Timeline of activities (icons per type). `Add activity` sheet with type chips; fertilizer shows NPK summary; pesticide shows **pre-harvest interval countdown**. Scouting gallery with severity. Soil tests list with pH/NPK mini chart. Rainfall chart.

### G4. Harvest & result
Enter qty, moisture, sold qty, price. Result card: yield per area, cost per area, cost per kg, **B:C ratio**, break-even price, gross margin, with comparison to previous season.

## H. Money (shared)
- **Ledger**: filter by project, kind, category, period; search; totals bar (Income / Cost / Net). `Add entry` with kind switch. Receipt photo.
- **P&L**: statement with period chips, per project and all-farm; export.
- **Investment**: capital items, total invested, ROI, payback, depreciation schedule.
- **Cost analysis**: category bars, cost per unit trend, budget vs actual (progress bars with warn/loss colours), top 5 cost drivers.
- **Labour**: workers list, attendance calendar (tap day: present/half/absent), wage due, advances, `Pay` action, monthly labour cost per project.
- **Inventory**: items with stock level bar, low-stock badge, add stock, usage history.

## I. Reports
Pick project + period → preview → `Export PDF` / `Export Excel` / `Share`. Templates: Project P&L, Animal growth sheet, Batch closing report, Pond cycle report, Crop season report, Labour sheet.

## J. Settings
Farm profile, units, currency, language, theme (system/light/dark, high-sun mode), notifications schedule, app lock, backup & restore (see J2), export all data, about & disclaimers.

### J2. Backup & restore (Google Drive)
- **Not connected:** empty state with one sentence ("Keep your farm records safe. Back up to your Google Drive."), button `Connect Google Drive`. Small note: "Only FarmBook can see these backups."
- **Connected:** account chip (email, `Switch account`), **status card** (last backup time, size, result), big `Back up now` button with progress bar and cancel.
- **Settings:** schedule (Off / Daily / Weekly), `Wi-Fi only` switch (on by default), `Include photos` switch with estimated size, `Protect with passphrase` switch (with the "cannot be recovered" warning).
- **Backups list:** date, device name, size, records count; tap → `Restore` or `Delete`.
- **Restore flow:** pick backup → summary of what will be replaced → confirm (`Replace data on this phone`) → progress → success screen with record counts. If the backup is from a newer app version: "Update FarmBook to restore this backup."
- **Fresh install shortcut:** onboarding shows `Restore from Google Drive` next to `Get started`.
- **Errors in plain words:** no network, Drive full, sign-in cancelled, wrong passphrase, damaged backup. Each says what to do next.
- Backup failure after 3 tries creates a gentle alert on Today ("Last backup was 6 days ago. Back up now.").

## K. Notifications (WorkManager)
Vaccination due, weighing overdue (per-project interval), expected calving in 7 days, withdrawal ends, batch ready, water test overdue, irrigation due, payments due, low stock, daily log reminder (evening). Each opens the right screen.

## L. Cross-screen interaction rules
- Every list has search + empty state + loading skeleton.
- All forms: inline validation, keep input on error, numeric keyboards, unit shown inside the field.
- Edit/delete always undoable.
- Back from a sheet never loses data silently (confirm discard only if changed).
- Long forms save drafts.
- Every metric tap-through leads to its explanation ("How is FCR calculated?").

## M. Primary user journeys to test end-to-end
1. Install → create a cow farm → add 3 cows → weigh one by tape, one by scale → see Delta + ADG.
2. Add poultry batch → 7 days of daily logs → sample weigh → see FCR and livability.
3. Add pond → stocking → water tests with one red value → alert.
4. Add plot → sowing → irrigation, fertilizer → harvest → B:C ratio.
5. Add expense + worker attendance → see farm P&L update on Today.
6. Turn off network → all of the above still works → go online, back up to Google Drive → install on another phone, sign in with the same Google account, restore, and check all records match.
