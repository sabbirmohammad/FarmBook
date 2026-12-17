# 01 · Product Requirements & Farm-Type Research

> Working name: **FarmBook** (change freely). Platform: Android. Offline-first.
> Read this file first. Files 02–05 build on it.

## 1. Vision
One app where a farmer can see, in under 10 seconds, whether each farm project is making or losing money, and can log the day's work in under 10 seconds per entry. Every project type has its own tracking "brain" (cow, poultry, fish, crop) on top of one shared money engine.

## 2. Users
| Persona | Needs |
|---|---|
| Owner-farmer (primary) | Profit/loss, investment return, what to fix. Often one hand free, bright sun, gloves, patchy internet. |
| Farm manager | Daily logs, tasks, staff attendance, stock. |
| Worker | 3–4 big buttons: feed given, eggs collected, weight taken. |
| Investor/partner (later) | Read-only reports. |

## 3. Core concepts
- **Farm** → has many **Projects**. A Project has a **type**: `COW`, `POULTRY`, `FISH`, `CROP`.
- Each type has its own **units** (Animal / Batch / Pond / Plot) and own **measurement logs**.
- All money goes through a shared **Ledger** (investment, expense, labour, income) tagged to a Project and optionally to a unit (one cow, one pond).

## 4. Shared modules (all project types)
1. **Investment (capital)**: land/lease, construction, equipment, animals/stock purchase, loans. Straight-line depreciation.
2. **Operating cost**: feed, medicine/vet, seed, fertilizer, pesticide, electricity/fuel, water, transport, repair, misc. Custom categories allowed.
3. **Labour**: worker list, daily wage / monthly salary / piece rate, attendance, advances, payroll summary, cost allocated to project.
4. **Income**: milk, eggs, birds, fish, crop, animal sale, manure/by-products. Buyer name, qty, rate, paid/due.
5. **Inventory**: feed, medicine, seed, fertilizer. Stock-in, usage (auto-deducts from logs), low-stock alert.
6. **Tasks & reminders**: auto-generated (vaccination, weighing, water test, irrigation) + manual.
7. **Analytics**: P&L, cash flow, cost breakdown, cost per unit, ROI, payback, break-even, budget vs actual, period compare.
8. **Reports**: PDF / Excel export per project and per period.
9. **Media & notes**: photos, voice notes, free text on any record.
10. **Settings**: currency, units (kg/lb, acre/decimal/hectare, °C/°F), language, Google Drive backup/restore, app lock.

## 5. COW FARM (dairy + beef/fattening)
**Unit = Animal.** Mode per animal: `DAIRY`, `BEEF`, `BREEDING`, `CALF`.

### Animal profile
Tag ID (manual or QR/barcode), name, photo(s), breed, sex, DOB (or estimated age), source (born here / purchased + price + seller + date), dam & sire (link), color/marks, status (active, sold, dead, transferred), group/shed.

### Weight tracking (key feature)
Two input methods, both stored in the same history:
1. **Weighing scale**: type the kg reading. Method = `SCALE`.
2. **Body measurement (tape)**: heart girth (HG) + body length (BL) in cm or in. App estimates weight. Method = `TAPE`.
   - Formula (Schaeffer, metric): `weight_kg = HG_cm² × BL_cm / 10838`
   - Body length = point of shoulder to pin bone. Heart girth = circumference just behind the front legs.
   - Show "estimate, typical error ±5–10%". Let the user **calibrate**: when a scale reading and a tape reading exist for the same animal within 3 days, store a correction factor and offer to apply it.
   - Optional extra: height at withers, hip width, Body Condition Score (1–5).

Per record: date/time, method, weight, HG, BL, BCS, photo, note, recorded by.
Comparisons the app must show automatically:
- Change vs previous record (kg, %, days apart)
- **ADG** (average daily gain) = `(W_now − W_prev) / days`
- Growth curve vs breed target band (user-editable target)
- Time to target weight (projection from recent ADG)
- Herd view: ranking by ADG, animals losing weight, overdue for weighing

### Dairy (per cow)
Daily milk AM/PM (litres), fat %, SNF %, SCC (optional), lactation number, days in milk (DIM), peak yield, dry-off date, 305-day yield estimate.
### Reproduction
Heat date, AI/natural service date, bull/semen ID, pregnancy check (date, result), expected calving date (`service date + 283 days`, editable), calving date, calf record (auto-creates calf profile), calving interval, next-heat reminder (+21 days).
### Health
Vaccination (name, date, next due), deworming, treatments (disease, drug, dose, vet, cost), milk/meat **withdrawal period** warning, vet visits, mortality (cause).
### Feed
Ration by group or animal (roughage, concentrate, mineral): quantity/day, cost/kg, feed cost per animal per day, feed cost per litre of milk, FCR for beef (`feed kg / gain kg`).
### Beef / fattening extras
Entry weight & price, target weight, days on feed, cost per kg gain, dressing % at slaughter, projected sale profit.
### Cow KPIs
Milk/cow/day, feed cost per litre, cost per kg gain, ADG, conception rate, calving interval, mortality %, profit per animal.

## 6. POULTRY FARM (broiler, layer, breeder, duck/others)
**Unit = Batch (flock)** inside a **House/Shed**. Batch-based, not per-bird.

### Batch profile
Type (broiler/layer/breeder), strain (e.g., Cobb 500, Ross 308, ISA Brown, Lohmann), source hatchery, placement date, chicks placed, cost per chick, house, expected sale/cull date.
### Daily log (must take under 30 seconds)
Mortality count (+ cause), culls, feed given (kg/bags), water, house temperature (min/max), humidity, lighting hours, litter condition, remarks.
### Weekly
**Sample weighing**: weigh 50–100 random birds (enter total weight + count, or individual weights) → average weight, **uniformity** (% within ±10% of mean), CV%. Compare to strain standard curve (user can import/enter).
### Layers
Eggs/day (good, cracked, broken, double-yolk), egg weight, grade, **hen-day %** (`eggs ÷ live hens × 100`), hen-housed %, peak production week, feed per egg/dozen, trays sold, production vs standard curve.
### Health & biosecurity
Vaccination schedule template (Marek's, Newcastle, Gumboro/IBD, IB, pox, etc. — **editable, confirm with local vet**), medication, disease signs with photos, vet visit, visitor/disinfection log.
### Poultry KPIs
Livability % (`(placed − mortality) ÷ placed × 100`), FCR (`total feed kg ÷ total live weight kg`), average daily gain, **EPEF** (`livability% × live wt kg ÷ (age days × FCR) × 100`), cost per bird, cost per kg live weight, cost per egg, profit per bird, batch ROI, break-even price.

## 7. FISHERY POND FARM (fish, prawn/shrimp)
**Unit = Pond.** A pond holds one or more **Stockings (cycles)**.

### Pond profile
Name, area (decimal/acre/ha), average depth, water source, soil type, photo, aerators, pond preparation record (drying, liming, fertilizing, cost).
### Stocking
Date, species (rohu, catla, mrigal, silver carp, tilapia, pangas, shrimp, custom), count, average size/weight, source, cost, **stocking density** (per decimal or per m²), polyculture ratios.
### Water quality log (the pond's "vitals")
Dissolved oxygen (mg/L), pH, temperature, ammonia, nitrite, transparency (Secchi, cm), alkalinity, hardness, salinity (shrimp). Time of day recorded. Each parameter has an editable **safe range**; the app colors the value green/amber/red and reminds when a test is overdue. (Default ranges are general guidance, ask a local fisheries officer to confirm.)
### Growth sampling
Cast-net sample: count + total weight (or individual weights) → average weight. Gives growth, **ADG**, **SGR** (`(ln W2 − ln W1) ÷ days × 100`), estimated **biomass** (`survivors × avg weight`), size distribution.
### Feeding
Feed type, kg per feeding, times/day, **feeding rate % of biomass**, FCR (`feed kg ÷ biomass gain kg`), cost per kg gain.
### Management events
Liming, fertilization, probiotic/chemical, water exchange, aerator hours (+ electricity), disease signs, mortality counts (dead fish seen), predator issues.
### Harvest & sale
Partial/total harvest date, weight, count, size grades, price/kg, buyer, transport cost. Survival % at harvest.
### Fish KPIs
Survival %, ADG, SGR, FCR, yield per decimal/ha, cost per kg fish, profit per cycle, profit per decimal, days to market size.

## 8. CROP LAND
**Unit = Plot (field)**, with a **Season/Crop cycle** per plot.

### Plot profile
Name, area (decimal/acre/ha/bigha — user choice), location pin (optional boundary draw), soil type, irrigation source, ownership (own/leased + rent), photo.
### Crop cycle
Crop, variety, season, land prep date, sowing/transplant date, seed quantity & cost, expected harvest date, growth stage tracker (germination → vegetative → flowering → grain fill/fruiting → maturity).
### Activity log
Land preparation, sowing, **irrigation** (date, hours, method, fuel/electricity cost), **fertilizer** (product, N-P-K, qty per area, date), **pesticide/herbicide** (product, dose, target, date, **pre-harvest interval warning**), weeding, pruning, labour hours.
### Scouting
Photo + note + location: pests, disease, weeds, nutrient deficiency, severity 1–5. Reminders to re-check.
### Weather & soil
Rainfall log (mm, manual), optional weather API later. Soil test records (pH, N, P, K, organic carbon, EC, date, lab), crop rotation history.
### Harvest & sale
Date, quantity (kg/maund/bag/ton — configurable), moisture %, grade, storage location, sold qty, price, buyer, post-harvest loss.
### Crop KPIs
Yield per area, cost per area, cost per kg, gross margin, net profit, **B:C ratio** (`revenue ÷ total cost`), break-even price (`total cost ÷ yield`), input cost split, season-over-season comparison.

## 9. Money engine formulas (shared)
- Total investment = Σ capital items
- Net profit = Income − (Operating cost + Labour + Depreciation)
- ROI % = Net profit ÷ Total investment × 100
- Payback (months) = Total investment ÷ average monthly net profit
- Depreciation (straight-line, monthly) = (Cost − Salvage) ÷ (Life in months)
- Cost per unit = Total cost ÷ units produced (litre, kg, egg, kg fish, kg crop)
- Break-even price = Total cost ÷ units sold
- Budget variance = Actual − Budget

## 10. Non-functional requirements
- **Offline-first**: every feature works with no internet; sync is optional.
- Fast quick-add: Add-record sheet opens in <300 ms; common logs ≤ 3 taps.
- Large touch targets (≥ 48dp, primary actions 56dp), readable in bright sun, one-handed use.
- Data safety: local encrypted DB option, scheduled backup to the user's Google Drive, export to file, restore on a new phone.
- Localization-ready (all strings in resources, plural rules, RTL-safe), units & currency configurable.
- Accessibility: TalkBack labels, contrast ≥ 4.5:1, text scaling to 200%.
- Performance: smooth 60 fps lists with 1,000+ animals, charts with 2 years of daily data.

## 11. Release plan
- **MVP (v1)**: Farm/Project setup, shared Ledger + Labour + Inventory, Cow module with weight tracking, Poultry batch module, dashboards, Google Drive backup & restore.
- **v1.1**: Fish pond module, Crop module, PDF/Excel reports, reminders.
- **v1.2**: Cloud sync + multi-user roles, QR tags, widgets.
- **v2**: Smart insights ("feed cost per litre rose 12% this month"), weather, marketplace price notes.

## 12. Success metrics
Time to first logged record < 2 min after install; day-7 retention; % of projects with ≥ 5 logs/week; weekly report opens.

## 13. Disclaimers to show in-app
Health, vaccination, feed and water-quality values are general references; consult a qualified vet, fisheries or agriculture officer before acting.
