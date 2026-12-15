# Ruta design system v4 (2026-12-15)

Supersedes v3. The concept is unchanged: the map is home, today's route is
drawn on it, paper and ink and coral. What changes is the execution. v3
looked like a generic app wearing custom colors: white cards, pills
everywhere, pastel badges, hand drawn icons, coral doing eight jobs. v4 is a
walking logbook: one page, one primary number, ink rules instead of cards,
mono data, one coral mark. Read this before any UI work.

## 1. Idea

Ruta is a field journal that happens to know where you walked. It is printed,
not decorated. The map is the photograph on the page. The panel is the ruled
area under it. Numbers are set in mono like a tide table. Coral is the pencil
mark the owner makes on today.

Three words to test every screen against: printed, calm, exact.

## 2. Color roles (closed list)

Seven roles. A screen may use all seven, no other color may appear in a
composable. Data green and amber are the two chart inks inside the data role.

| Role | Light | Dark | Job |
|------|-------|------|-----|
| ink | #151A21 | #EDEAE0 | Text, rules, icons, primary fill |
| paper | #F1EEE4 | #12161C | Page background |
| surface | #FAF8F0 | #1A2028 | Sheets, dialogs, raised overlays only |
| line | #D9D2C0 | #2D353F | Hairlines, borders, dividers |
| muted | #5E645D | #99A093 | Secondary text, labels |
| coral | #D9482A | #E8603F | Today, live route, primary action, recording dot |
| data | #2C7A4B fast, #9A6516 slow | #6FC08A, #E0B05A | Pace, chart values, positive and caution |

Coral rules:

- Coral text on paper uses `coralText` #B33518 (AA at 13sp and up). Bright
  coral is for fills and graphics, never small text.
- Coral never marks navigation selection, switches, links, warnings or
  section titles. Selection is ink plus a 2dp rule.
- If a screen has two coral elements, one of them is wrong. The only allowed
  pair is route plus live dot, or route plus today cell.

## 3. Type (eight steps, no ad hoc sizes)

Two families, fixed jobs. Instrument Sans sets words. JetBrains Mono sets
data, labels, dates and anything that must not jitter. Tabular figures on
every number.

| Token | Size / line | Weight | Job |
|-------|-------------|--------|-----|
| hero | 56 / 52, tracking -1.5 | Sans Bold | The one number on Home |
| title | 28 / 32, tracking -0.4 | Sans SemiBold | Screen title, month title |
| heading | 20 / 24 | Sans SemiBold | Section header, sheet title |
| body | 15 / 22 | Sans Regular | Sentences, row labels |
| small | 13 / 18 | Sans Regular | Secondary rows, captions |
| dataLg | 40 / 40 | Mono Medium | Live hero, summary numbers |
| data | 18 / 21 | Mono Medium | Stats, distances, times |
| label | 11 / 14, tracking 0.9, uppercase | Mono Medium | Eyebrows, table headers |

Rules:

- Never inherit a line height into a fixed height box. Every text call names
  a token.
- Hero scales with font scale but caps at 1.3x container width with
  `autoSize` down to 40sp. Labels wrap before they truncate.
- At font scale 2.0 numbers stop at 1.35x and labels at 14, so the Home
  metric columns stay three across. Nav labels stay on one line, stop at
  13sp, and the bar grows taller.
- No third family, no italic, no letter spacing below -1.5.

## 4. Space and layout

Scale: 4, 8, 12, 16, 24, 32, 48. Hairlines are 1dp, rules are 2dp, hero
rules 4dp. Page margin 24. List row minimum 56, touch target minimum 48.
Content aligns to one left edge. Nothing is centered except empty state
illustrations and dialog bodies.

Layout grammar:

1. A screen is a page, not a stack of cards. Sections are separated by a
   1dp line and 24 space, never by a shadow.
2. One primary number per screen, at least 4x the next size.
3. One anchored panel can sit on the map. Everything else is in flow.
4. Maps get labels with a 1dp ink border and 6dp radius. No pills floating
   over content.
5. Density varies on purpose: a tight mono cluster beside a quiet area.

## 5. Shape (five roles)

| Token | Radius | Use |
|-------|--------|-----|
| none | 0 | Panels, map surfaces, list sections, nav, page rules |
| xs | 3 | Dense calendar cells, tiny tags |
| sm | 6 | Map labels, chips, segmented controls, icon buttons |
| md | 8 | Primary actions, badges, note boxes, fields, popovers |
| dialog | 16 | Dialogs and modal sheets only |
| full | 50% | Round icon buttons, switches, live dot, avatars |

No 12, 20, 28, 32 radii. The old sheet and card radii are gone. A button
is a rectangle, not a pill; that single change removes most of the AI
look. Small surfaces stay between 3 and 8; only switches and round
controls are fully round.

## 6. Depth and borders

Three levels only:

- flat: no shadow. Panels, lists, nav, calendar.
- chip: 1dp shadow plus 1dp ink border. Map labels and the recording tag.
- overlay: 8dp shadow plus scrim. Dialogs only.

Separation at rest is a line, not a shadow. The bottom panel has a 1dp ink
top rule and no corner radius at the top. A map label has a 1dp border.
Never draw a shadow on Canvas.

## 7. Motion

Seven motions, one easing curve `cubic-bezier(0.2, 0, 0, 1)`,
all interruptible. Physical and calm: short, small, no bounce, no
overshoot, no decoration.

- press: scale 0.97 over 90ms, release 160ms. Buttons only.
- switch: 160ms, thumb travels 22dp. Toggles only.
- screen: 220ms fade plus 8dp rise. Back is 160ms. The old screen
  stays in place, no dim layer.
- route: 320ms one-shot draw. The endpoint dot appears when the line
  finishes. Never loops.
- stamp: 120ms, scale 1.12 to 1, opacity 0 to 1. Finish save only.
- chart: 240ms bars grow from the baseline, no stagger. Charts only.
- tick: seconds digit rises 2dp with opacity 0.35 to 1 over 120ms,
  every 1000ms. Live duration only. The live dot breathes over
  2400ms, opacity 1 to 0.55.

Under reduced motion: fades only, no scale, no route draw, no camera
ease, no tick rise. Haptics stay unchanged. No motion on scroll, tab
changes, or every step.

Haptics, three patterns only, no UI sounds:

- light tick: start, pause, switch, tab change.
- double tick: goal reached, auto-pause, record start.
- heavy thud: finish and save.
- optional quiet finish sound, default off.

Reference: v4 faz2 motion sheet (`~/ruta-design/v4/motion.html`),
sections 01 timing, 02 motions, 03 haptics, 04 icons.

## 8. Icons

One global set: Lucide v1.91.0, 24dp grid, 2dp stroke, round caps and
joins, currentColor. 42 keys total: 28 UI plus 14 weather. Active nav
uses 2.4dp stroke, not a fill. Dense rows may use 20dp optical size.
No hand drawn Canvas glyphs for interface icons. Canvas is allowed only
for route geometry, the live dot and charts.

## 9. Screen structures

### Home, the ledger

Map 52% of the height, full bleed, muted. Date and weather label top left,
settings control top right. Panel below, square, paper, 1dp ink top rule, no
shadow:

1. Row: label BUGUN left, streak right.
2. Hero steps 56 left, "adim" 15 muted baseline, goal 10.000 mono right.
3. 2dp goal rule, ink fill, 2dp ink tick at goal.
4. Three mono columns: mesafe, sure, tempo, separated by 1dp lines.
5. Rolling 7 GUN strip, seven thin bars, today coral, no circles.
6. Mode row: MOD label left, current mode and chevron right. One row, not
   floating chips.
7. Full width 56dp coral button, white 18sp bold label.
8. Bottom nav, three destinations: Bugun, Gecmis, Istatistik. Settings is
   the map control, not a nav item.

No floating mode chips. No second progress representation. No white cards.

### Live, the cockpit

Map 52%, panel 48%. One recording tag on the map with a breathing dot and
elapsed time, recenter control top right. Panel: distance hero 44 mono with
"km", last kilometre secondary, three mono columns (adim, sure, tempo),
four split bars with the best split in green, tools row (Isaret, Fotograf,
Aralik), music strip only when playing, then a symmetric two column
control grid: pause circle and finish circle. Finish is a 600ms hold with
a coral ring; TalkBack gets a standard action, not a long press gesture.
Waiting states say "Konum bekleniyor" or "Hareket bekleniyor", never 0,00.
Finish writes the workout immediately, then opens the summary.

### Finish summary

Route map top, coral KAYDEDILDI stamp with the save time, title with edit
control, four numbers in a 2x2 ruled grid, four kilometre splits plus a
"Son 0,2 km" tail note, one note box, share square and "Bitti". The walk
is already saved; the screen says so. Never a discard that loses data.
At font scale 2 the KM BASINA label hides and the note box stays 88dp.

### History, the archive

Title with month chevrons, summary row: 42,6 km total, 14 walks, 5/15 goal
days, map button. Step density calendar, all elapsed days filled, goal days
in ink. Then day grouped walk rows: date header, route thumbnail, title,
time, distance and duration. Today carries a coral left rule. Empty state
is a composition with a Start button, not gray text.

Detail is not prototyped yet: map, six stat cells separated by lines, pace
bars, splits, markers with notes, replay, reverse, GPX and KML. No cards.
It cannot enter code before its own approval.

### Stats, the month

Month title with chevrons. One sentence average, 15 day step chart with a
1dp goal line at 10.000 and today coral. Records: best day 16.408, total
137.100, 5/15 goal days. Hourly distribution with the peak hour named.
Mode distribution bars and a square stamp badge row (earned ink, locked
dotted). No calendar here; the calendar is History.

### Settings, the index

Pushed screen with back. A privacy promise row with a lock icon, then four
line separated groups, no cards: Yuruyus, Bildirim, Veri, Uygulama. Rows
56dp, label left, value mono muted right, chevron or inline switch.
Switches are ink when on. Destructive actions are coral text with a
confirm. Sub screens per group.

## 10. States

Every screen designs four states before code: loading, empty, error,
content. Loading uses skeleton lines on paper, no spinner under 400ms.
Empty uses one sentence and the action that fixes it. Error names the
problem and the retry. Permission states explain the benefit in one line
and offer the system action. Disabled controls keep 4.5:1 contrast.

## 11. Copy

Factual, short, no exclamation, no emoji, no praise. "Bugün 6.240 adım" not
"Harika gidiyorsun!". Buttons are verbs. Units are separate from numbers in
mono. Turkish labels are complete, including wheelchair mode.

## 12. Maps

Muted paper style, roads white, blocks beige, water blue gray, parks
desaturated green. Route coral 4dp with a 3dp paper halo on each side. One
live dot with a paper ring. Attribution visible above the nav, never
covered. Controls on paper labels with 1dp border. Camera eases, never
jumps.

## 13. Hard bans

- No `Color.White` cards, no white on white.
- No pill shaped buttons except round icon buttons.
- No card grid on Home or Settings.
- No pastel badge circles, no gradients, no glassmorphism, no 3D.
- No dependent clauses in labels, no ALL CAPS sentences (labels only).
- No accent color outside its four jobs.
- No raw color, size, radius or font family in a screen file. Theme only.
- No screen ships without loading, empty and error states.
- No fixed dp offsets for panel, button or chip placement. Layout derives.
- No em dashes or en dashes anywhere.

## 14. Sample data (must add up)

Home: 8.412 steps, goal 10.000, 0,74m stride, 6,2 km, 1 sa 12 dk.
Live: 4,2 km in 48:12, 11'29"/km, 5.680 steps, splits 10'12" + 11'30" +
11'57" + 12'15" + 2'18" = 48:12.
Stats: 15 days, 137.100 steps, average 9.140, best day 16.408, 5/15
goal days, 14 walks, 42,6 km.
History: 14 walks, 42,6 km, 5/15 goal days, 137.100 steps.
