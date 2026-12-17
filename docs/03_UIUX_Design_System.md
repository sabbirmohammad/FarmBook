# 03 · UI/UX Design System — "Field Instrument"

## 1. Design idea
FarmBook should feel like a **precision field instrument that a farmer is proud to own**, not a spreadsheet and not a generic SaaS dashboard. Calm, confident, numbers-first, built for sunlight, mud and one hand.

**The one memorable element: the Tape Dial.** Entering a weight or measurement uses a horizontal measuring-tape ruler that you drag; it clicks with haptic ticks and the number scales large. The moment you release, the **change vs. previous record** animates in (e.g. `+3.4 kg · +0.62 kg/day`). Everything else stays quiet so this moment lands.

Principles:
1. **Answer first.** Every screen opens with the one number that matters (profit, weight, livability), then detail.
2. **Log in seconds.** Any daily record ≤ 3 taps; remember last values; smart defaults.
3. **Each farm type has its own colour and vocabulary**, same skeleton.
4. **Honest data.** Estimates are labelled "estimate". Missing data shows "—", never 0.
5. **Field-proof.** Big targets, high contrast, works offline, forgiving of mistakes (undo everywhere).

## 2. Colour tokens
Avoid default Material purple. Brand is a deep field-green with per-project accents.

| Token | Light | Dark | Use |
|---|---|---|---|
| `brand` Tillage | `#1F5D50` | `#5CC2A5` | Primary actions, nav selected |
| `onBrand` | `#FFFFFF` | `#06231C` | Text on brand |
| `bg` Linen | `#F4F6F2` | `#0E1512` | App background |
| `surface` | `#FFFFFF` | `#16201B` | Cards |
| `surfaceAlt` | `#E9EEE8` | `#1E2B24` | Chips, inputs, wells |
| `ink` | `#18221D` | `#E8F0EB` | Primary text |
| `inkMuted` | `#5E6B63` | `#9DB0A5` | Secondary text |
| `line` | `#D8DFD7` | `#2A382F` | Dividers |
| `gain` | `#1E8A4A` | `#4FCB84` | Profit, weight gain, in-range |
| `loss` | `#C2453B` | `#FF8A7E` | Loss, weight drop, out-of-range |
| `warn` | `#C98A12` | `#F0BE55` | Due soon, near limit |

Project accents (each has `accent`, `accentSoft` tint 12%, `accentStrong`):
- **Cow — Saddle** `#B5762E`
- **Poultry — Yolk** `#E9A91C`
- **Fish — Lagoon** `#1C84C6`
- **Crop — Sprout** `#6DA43A`

Rules: accent colours tint headers, chart series and icons of that project only. Never use colour as the only signal (add icon/sign: ▲ ▼). Contrast ≥ 4.5:1 for text, ≥ 3:1 for large numerals/graphics. Dark theme is true tonal, not inverted. Support Android dynamic colour **off by default** (brand identity first), toggle in settings.

## 3. Typography
- **Display & numerals: Bricolage Grotesque** (variable; characterful, confident) for screen titles, big KPIs, Tape Dial numbers.
- **UI & body: Figtree** for labels, lists, forms (clean, friendly, excellent at small sizes).
- Always enable **tabular figures** (`fontFeatureSettings = "tnum"`) for money and measurements so columns align.
- Load via Google Fonts downloadable fonts; bundle a fallback.
- Second-language fonts: provide fallback families; test line height for tall scripts.

| Role | Size/Line | Weight | Font |
|---|---|---|---|
| Hero number | 44/48 | 700 | Bricolage |
| KPI | 28/32 | 650 | Bricolage |
| Screen title | 24/30 | 650 | Bricolage |
| Section title | 18/24 | 600 | Figtree |
| Body | 16/24 | 400 | Figtree |
| Label | 14/20 | 500 | Figtree |
| Caption | 12/16 | 500 | Figtree |

Sentence case everywhere. No all-caps labels, no tracking tricks. Line length < 70 chars.

## 4. Shape, spacing, elevation
- 4dp grid. Spacing scale: 4, 8, 12, 16, 20, 24, 32, 40.
- Screen horizontal padding 16dp. Card padding 16dp.
- **Radius with meaning:** 12dp inputs/chips, 20dp cards, 28dp bottom sheets, full-round for the main add button. Do not give everything the same radius.
- Elevation: prefer **tonal surfaces and 1dp lines** over drop shadows. One soft shadow only on the floating add button and sheets.
- Touch targets ≥ 48dp; primary field actions 56dp tall.

## 5. Layout & navigation
Bottom bar with 5 slots:
`Today · Projects · (＋ Add) · Money · More`
- **Today**: farm-wide snapshot, due tasks, alerts.
- **Projects**: grid of project cards; opens project hub.
- **＋**: centre button opens **Quick Add sheet** (record weight, log milk, mortality, feed, expense, income, water test, activity) — context-aware: inside a project, shows that project's top actions first.
- **Money**: ledger, P&L, labour, inventory.
- **More**: reports, workers, settings, backup, help.

Inside a project: collapsing header with project accent, key numbers, then tabs (e.g. Cow: Herd · Milk · Health · Feed · Money · Insights). Tabs scroll horizontally, selected tab has an accent underline.

## 6. Signature components
1. **Tape Dial**: horizontal ruler input (drag or fling), tick every 0.1, major every 1, haptic on each major tick, large live number above, unit switch (kg/lb, cm/in), "type instead" keypad fallback. Shows last value as a ghost marker on the ruler for easy comparison.
2. **Delta pill**: `▲ +3.4 kg` (gain colour) / `▼ −1.2 kg` (loss colour) / `● no change`, with days apart in caption.
3. **Vital strip**: small row of status chips on a unit card (e.g. Pond: DO 5.8 ✓ · pH 7.9 ✓ · Temp 30° ⚠).
4. **Project card**: accent icon, name, key KPI, 14-day sparkline, status dot, profit delta this month.
5. **Unit card** (animal/batch/pond/plot): photo or glyph, identity, latest metric + delta, next due item.
6. **KPI tile**: value, label, delta vs previous period, tap → trend sheet.
7. **Chart card**: title, period chips (7d/30d/90d/1y/All), chart, one-sentence insight below ("Feed cost per litre is up 8% this month.").
8. **Quick-log row**: stepper (−/+ big buttons) with long-press repeat and numeric keypad on tap, used for mortality, eggs, litres.
9. **Guided measurement wizard** (heart girth + body length): 3 illustrated steps, each with a picture showing where to place the tape, enter HG, enter BL, show estimated weight with "estimate ±5–10%" and an option to calibrate with a scale reading.
10. **Empty state**: simple line illustration + one sentence + one button ("Add your first cow").
11. **Undo snackbar** after every save/delete.
12. **Offline chip** (subtle, top of Today) — "Offline · all saved on this phone".

## 7. Charts (Vico, Compose-native)
- Minimal chrome: light gridlines, no 3D, no gradient fills beyond a soft 10% area under lines.
- Use project accent for the main series; `gain`/`loss` only for deltas.
- Always label units on axis; tap-and-hold shows a value tooltip with date.
- Chart types per need: weight/ADG → line with target band; milk/eggs → column; cost breakdown → horizontal bars (preferred) or a single donut; income vs cost → paired columns; water quality → line with safe-range shaded band; yield comparison → grouped bars.
- Accessible alternative: every chart has a "View as table" action.

## 8. Motion
Motion answers actions; no decorative looping.
- Screen transitions: shared-element from card → detail (photo/title), 280 ms, emphasised easing.
- Save: the changed value count-ups to the new number (250 ms) and the Delta pill slides in.
- Tape Dial: haptic tick + subtle scale on the number.
- Cards: no entrance animation on scroll.
- Charts: draw-in once on first view, 400 ms.
- Respect "Remove animations" system setting.

## 9. Voice & microcopy
Plain, warm, specific. Active verbs. Same word for the same action everywhere.
- Buttons: "Save weight", "Add expense", "Log milk", "Record mortality".
- Toast: "Weight saved · +3.4 kg since 12 Nov".
- Empty: "No weights yet. Add the first one to see growth."
- Error: "Heart girth must be between 80 and 250 cm. Check the tape and try again."
- Never blame the user; say what to do next.

## 10. Accessibility & field usability
- TalkBack labels on all icons and charts (summary text).
- Text scales to 200% without clipping.
- Minimum contrast above; a **High-sun mode** toggle (max contrast, bolder weight).
- Glove-friendly: large steppers, no tiny close icons, swipe actions have button alternatives.
- Haptics can be disabled.
- Colour-blind safe: always pair colour with icon/sign.

## 11. Icons & imagery
Rounded 2dp stroke icon set (Material Symbols Rounded) plus **custom glyphs** for cow, hen, fish, plant (simple, consistent geometry). Photos of animals/ponds are first-class: circular avatar on lists, full-bleed on detail. Illustrations are flat, two-colour, using the project accent.

## 12. Screens' visual hierarchy (summary)
1. Hero number or photo
2. Delta/trend
3. Primary action button (bottom-anchored when forms are long)
4. Charts/insights
5. Lists/history

## 13. Compose implementation notes
- Theme: `FarmBookTheme` exposes `colors` (custom `FarmColors`), `typography`, `shapes`, `spacing`, `projectAccent(type)`.
- Components in `core/designsystem`; no raw hex or dp in feature code.
- Previews for light/dark/large font for every component.
- Use `LazyColumn` keys, stable models, `derivedStateOf` for chart inputs.
- Edge-to-edge, `WindowInsets` handled; predictive back gesture supported.
