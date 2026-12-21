# Ruta design system v5

Ruta is an Android app that counts steps and records walks with a route map. The look is **paper, ink, one coral**: a printed trail map that happens to be alive. This document is the spec. If a screen you are about to draw is not covered here, copy its nearest relative from `reference/` and change only the content.

## 0. How to use this kit

| You need | Look at |
|---|---|
| A value (colour, radius, size) | `tokens.json` (generated from `reference/proto.css`; never hard-code a value that exists there) |
| A component's exact look | `reference/kit.html` (open it; light and dark side by side) |
| A whole screen to start from | `reference/home.html`, `live.html`, `finish.html`, `history.html`, `stats.html`, `settings.html` |
| A rule | this file |

Order of authority when they disagree: `proto.css` > `tokens.json` > this file > screenshots. Fix the lower one.

The reference is HTML/CSS because that is how the design was drawn. It is **not** the shipped code. Port the look, not the markup (see section 15).

## 1. Principles

1. **One hero number per screen.** The thing the person came for (steps today, km so far, km walked, average steps, steps goal) is set in `t-hero` or `t-hero-sm`. Everything else is secondary, in mono, and smaller. Never two hero numerals.
2. **Paper, ink, coral.** Warm paper background, near-black ink for text and primary fills, coral for exactly three things: the route, the today marker, the primary start/finish action. Coral never means "error", "warning" or "selected".
3. **Data is mono, language is sans.** Labels, values, units, times and paces are JetBrains Mono, tabular. Sentences, names and buttons are Instrument Sans.
4. **The map is the page.** On Bugün, Canlı and Bitiş the map fills the top and a rounded sheet (`r-sheet`) rises over it. Anything floating on the map is glass (blurred, translucent paper).
5. **A ruler, not a progress bar.** Goal progress is a row of 51 ticks (each 2%). It echoes the map's scale bar. Do not replace it with a bar, ring or gauge.
6. **Logic first.** Numbers must agree across screens (see section 9). A prettier screen with a contradicting number is a worse screen.
7. **Calm.** No gradients except the status scrim, no emoji, no confetti, no stock illustration, no more than three text sizes in one card.

## 2. Colour

Defined as CSS variables in `reference/proto.css`; both themes share every key. Light on the left, dark on the right.

| Token | Light | Dark | Role |
|---|---|---|---|
| `paper` | #F1EEE4 | #12161C | screen background |
| `surface` | #FAF8F1 | #1A2028 | cards, sheet interiors, segmented control |
| `surface-2` | #E9E5D8 | #232B34 | empty tracks, chips, icon tiles |
| `line` | #DDD6C4 | #2B333D | hairlines between rows |
| `line-strong` | #C6BEA9 | #3C4753 | outlines, chart axes, ruler ticks |
| `ink` | #151A21 | #EDEAE0 | text, primary button fill, goal fill |
| `muted` | #5E645D | #99A093 | secondary text, units |
| `coral` | #FF8A3D | #FF9A52 | route, today marker, start/finish only |
| `coral-text` | #B33518 | #F07B5D | small coral text and the destructive row label |
| `coral-soft` | 10% coral | 14% coral | the single destructive row's tile |
| `on-coral` | #151A21 | #151A21 | text and icons on coral fills |
| `green` | #2C7A4B | #6FC08A | fastest split, good, improvement (fills, dots) |
| `green-text` | #1E6B3F | #6FC08A | small green text |
| `green-soft` | 12% green | 16% green | GPS and delta pill background |
| `amber` | #915D12 | #E0B05A | warning value text (rare) |
| `map-bg`, `heat1`, `heat2` | see tokens | | map background, calendar density |

Rules:
- Text on `coral` is `on-coral` (#151A21), never white: 7.4:1 light and 8.3:1 dark clears 4.5:1 at any size. White on coral is only 2.4:1 and fails.
- Small text in a brand colour uses `coral-text` / `green-text`, never the fill colour.
- Fills and bars that are not data highlights are `ink` with opacity (0.24-0.3), not a new grey.
- Charts have no second hue. Highlight = `ink` at full opacity, rest = reduced, today = `coral`, "good" = `green`.
- Dark theme is a re-mapping, not an inversion: surfaces get lighter than paper, shadows become inset hairlines, coral and green get lighter.
- AMOLED mode is the dark theme with `paper`, `surface` and `map-bg` at #000000, `surface-2` #0E0E0E, `line` #1C1C1C and `line-strong` #303030; accent colours are unchanged.
- Map colours are a separate palette (`map` in tokens.json); the route is coral in both themes.

Verified contrast (WCAG) is in `tokens.json -> contrast`. Re-run `tools/audit.py` after any colour change.

## 3. Typography

Two families, bundled in `reference/fonts` (OFL): **Instrument Sans** 400/500/600/700, **JetBrains Mono** 400/500/600. Never Inter, Roboto, Roboto Mono or system-ui for visible text.

| Style | Family | Weight | Size / line | Tracking | Use |
|---|---|---|---|---|---|
| `t-hero` | Instrument Sans | 700 | 64 / 58 | -2.6 | the one big number (steps, km) |
| `t-hero-sm` | Instrument Sans | 700 | 40 / 40 | -1.6 | the hero when it lives inside a card (Geçmiş month total) |
| `t-title` | Instrument Sans | 600 | 28 / 32 | -0.5 | screen title |
| `t-heading` | Instrument Sans | 600 | 20 / 24 | 0 | card or section heading (defined, not used by the six screens yet) |
| `t-body` | Instrument Sans | 400 | 15 / 22 | 0 | sentences |
| `t-small` | Instrument Sans | 400 | 13 / 18 | 0 | captions, times |
| `t-data-lg` | JetBrains Mono | 500 | 40 / 40 | -1 | big mono value in a card (defined, not used yet) |
| `t-data` | JetBrains Mono | 500 | 18 / 21 | 0 | trio values, metrics |
| `t-label` | JetBrains Mono | 500 | 11 / 14 | +0.9, UPPERCASE | labels above values |
| button | Instrument Sans | 700 | 19 | -0.2 | buttons |
| `t-suffix` | Instrument Sans | 500 | 17 | 0 | unit after a hero numeral, muted |
| `t-unit` | JetBrains Mono | 500 | 0.62 em | 0 | unit after a mono value, muted |

Rules:
- Every numeral is tabular (`font-variant-numeric: tabular-nums`, Android `fontFeatureSettings = "tnum"`).
- Units are separate muted spans next to the number, never inside it: `6,2` + `km`.
- Labels are uppercase **with Turkish casing** (`lang="tr"`, so `i` becomes `İ`). In Kotlin use `uppercase(Locale("tr"))`.
- At 200% system font size: body text doubles; hero becomes 60, title 40, heading 28, label stops at 14; the trio stacks vertically. Test with `?fs=2`.
- No text smaller than 10 px (`su` units are exactly 10). No italics. No underline except links in long text (there are none today).

## 4. Shape, elevation, spacing

Radius scale: `r-xs` 4, `r-sm` 10, `r-md` 14, `r-lg` 18, `r-xl` 22, `r-sheet` 28, pill 999.

| Thing | Radius |
|---|---|
| card, button, mode button, square button, note box | `r-lg` |
| chip (map glass), icon button, stamp mark, thumbnail, list row feedback | `r-md` |
| icon tile | `r-sm` |
| live controls (64 px) | `r-xl` |
| map sheet top corners | `r-sheet` |
| pill, badge, GPS/delta/streak, switch track | 999 |
| segmented control | 16 outer, 13 inner (outer minus the 3 px padding) |
| calendar cell | 11 |
| bar tops | 5 (16 px wide bars), 3 (hour bars) |

These are the only exceptions. A new component uses the scale; if nothing fits, discuss before adding a value.

Elevation: `shadow-card` (cards, trio), `shadow-float` (glass chips on the map), `shadow-sheet` (map sheet), `shadow-coral` (coral buttons only). In dark, shadows gain a 1 px inset highlight so edges still read. No other shadows.

Layout constants (dp):
- Screen 393 x 873; page padding 24; map-chip inset 16; status bar 24; bottom nav 72 (64 + 8).
- Sheet overlaps the map by 28 (= `r-sheet`); sheet padding 18 / 24 / 12.
- Vertical rhythm: 8, 12, 14, 18, 24. Card padding 14-16.
- Heights: button 56, live control 64, settings row min 58, walk row min 72, segmented item 44, chip 32, pills 22-28, thumbnail 52, icon tile 32.
- **Touch target >= 44 x 44** for anything tappable, even if the visual is smaller (the switch is a 54 x 44 target around a 32 px track).

## 5. Components

Class names are those in `reference/proto.css`. Anatomy and measurements are in `reference/kit.html`.

**Buttons** (`.btn`, 56 h, full width, 19/700, icon 18, gap 10)
- `.btn.coral`: primary action (Başla, Bitir). One per screen. Gets `shadow-coral`.
- `.btn` (ink): the confident secondary action (Bitti). Inverts in dark.
- `.btn.line`: tertiary (Vazgeç).
- Press: scale .97, 90 ms. Focus ring: 2 px ink, offset 2.
- Never two coral buttons in one view, except the Canlı control pair where Duraklat is the outlined sibling.

**Mode button + CTA** (`.cta` > `.modebtn` + `.btn.coral`): the Home start row. Mode button shows the current mode icon, its name and a caret; tapping opens a picker. It is the only place the mode is chosen.

**Live controls** (`.controls` > `.ctl.pause` + `.ctl.finish`, 64 h, `r-xl`, columns 1 : 1.25). Duraklat outlined (surface + 1.5 px ink border), Bitir coral. Under them, right-aligned, `.holdhint` "Bitirmek için basılı tut". Finishing requires press-and-hold (accidental taps cost a walk).

**Icon button** (`.iconbtn`, 44 x 44, glass, `r-md`, 1 px `line-strong`, `shadow-float`); `.round` for recenter; `.plain` has no chrome. Always has `aria-label`.

**Segmented control** (`.segc`): 2-4 mutually exclusive views of the same data (Hafta/Ay/Yıl). Selected = ink fill, paper text. Not for navigation between screens.

**Chip** (`.chip`, 32 h, pill, outline): a value the person can read at a glance. **Pills**: `.gps` (22 h, green-soft, dot + "GPS ±4 m"), `.delta` (28 h, green-soft, trend icon + "+%6"), `.streak` (24 h, surface-2, flame + "12 gün seri"). Green here means "good".

**Switch** (`.switch`, `.switch.off`): 54 x 44 target, 32 px track, 24 px knob, travel 22, 180 ms. On = ink track; off = surface-2 track with a muted knob. Rows containing a switch are `role="switch"` with `aria-checked`.

**Card** (`.card`): surface + 1 px `line` + `r-lg` + `shadow-card`. Do not nest cards.

**Trio** (`.trio`): three equal cells in one card, each = icon 13 + `t-label` + `t-data` value; hairline dividers. Single-word labels only (Mesafe, Süre, Tempo, Adım, En iyi, Toplam, Hedef). Stacks vertically at 200% font.

**Goal ruler** (`.ruler`, `data-ruler="84"`, built by `buildRuler()` in `proto.js`): 51 ticks, each 2%, major tick every 10% (height 18 vs 12), filled ticks ink, the leading edge tick (`.cur`, 26 h, 3 w) marks the current value, a completed goal ends with `.end`. Always followed by a caption row: "**1.588** adım kaldı" on the left, "%84" on the right.

**Week strip** (`.week7`): 7 columns, 28 px track, 16 px bars. Hit-goal day = full ink, under goal = ink .24, today = coral. Label = 3-letter Turkish day. Streak pill sits in the header row.

**Pace bars**: vertical (`.bars`, Canlı) or horizontal (`.srows`, Bitiş). **Length is proportional to speed**: faster = longer; the fastest is green; others ink at .26-.3. Value labels in mono under/right. (v4 had this inverted.)

**Charts** (`.chartwrap`, `.chartbars`): single baseline in `line-strong`; goal line dashed `muted` at .6; bars ink; under-goal bars `.under` (.28); today coral. X labels mono 10.5, only a few (1, 5, 10, 15).

**Calendar** (`.cal`, `.cell`): `l1`, `l2`, `l3` density (heat1, heat2, ink), `today` = 2 px coral inset ring, `future` = ghost number with no box (24 px high). Legend "az ... hedef".

**List rows**: Settings `.srow` (58, icon tile 32 `r-sm`, label 15/500, mono value, chevron, hairline from x = 56). Walks `.walkrow` (72, 52 px route thumbnail `r-md`, name 15/600, mono meta, steps in mono + "ADIM", chevron, hairline from x = 64). Records `.recrow`. Group rows inside a `.card` with `overflow: hidden`. The one destructive row (`.srow.danger`) is last in its group, label in `coral-text`, tile in `coral-soft`.

**Route thumbnail** (`[data-thumb="seed"]`, `data-flavor="sea|park"`): generated mini-map of the walk (self-avoiding walk on a 4 x 4 grid, route in coral on `map-bg`). In production this is the real route, simplified, rendered with the same palette. Non-route rows use `data-thumb="icon-name"`.

**Bottom nav** (`.nav`, 72 h): three tabs (Bugün, Geçmiş, İstatistik); active tab = 60 x 32 ink pill behind the icon, label always visible. Settings is not a tab: it is the icon button on Bugün's map.

**Map overlays**: `.maplabel` (glass chip with dot), `.iconbtn`, `.map-scale` ("100 m" + bar), `.map-attr` ("(c) OpenStreetMap"), `.stamp` ("KAYDEDİLDİ 14:50", 1.5 px ink outline). All glass: `--glass` background + 10 px blur + `line-strong` border + `shadow-float`. `.scrim-top` keeps the status bar legible.

**Stamp mark / badges** (`.stampmark`, 44 sq, 1 px ink outline `r-md`; locked = dashed, .45 opacity).

## 6. Screen patterns

**A. Map + sheet** (Bugün, Canlı, Bitiş). Status bar over the map. Map flexes to fill. Sheet starts under it with the hero and the trio. The route is framed with padding so its start and end markers never sit under the status bar, scrim, or sheet.

**B. Scrolling page** (Geçmiş, İstatistik). Page header (title left, controls right), then cards and groups on `paper`. Bottom nav fixed.

**C. Grouped settings** (Ayarlar). Back arrow + title, an info card, then uppercase mono section labels over inset-grouped cards.

Inventory (each has exactly one hero):

| Screen | Hero | Secondary | Primary action |
|---|---|---|---|
| Bugün | 8.412 adım | ruler, trio (Mesafe/Süre/Tempo), week strip | Başla (coral) |
| Canlı | 4,2 km | trio (Adım/Süre/Tempo), pace bars, tools, music | Bitir (coral, hold) |
| Bitiş | 4,2 km | trio, splits, note | Bitti (ink) |
| Geçmiş | 42,6 km (month) | calendar, grouped walks | tap a walk |
| İstatistik | 9.140 adım (average) | chart, trio, hourly, records, modes, badges | segmented period |
| Ayarlar | none (title only) | grouped rows | none |

A new screen picks pattern A, B or C, chooses its single hero, and reuses components. Settings-like screens have no hero by design.

## 7. Map and route drawing

- The map is a stylised OpenStreetMap-like drawing (paper, pale blocks, water, parks, street names with a paper halo), generated by `paperMap()` in `proto.js`. In production use the vector/raster map with this palette (`tokens.json -> map`).
- Route: coral line 4.2 px with round joins and a paper halo (line width + 6) underneath. Start = small ink dot (r 4) with a 2 px paper stroke; end = coral dot (r 5.4) on a paper disc (r 10) with a faint coral ring (r 13, 34% opacity). Same geometry on every screen that shows the walk.
- Street labels: small, `label` colour, paper halo, never over the route.
- Attribution "(c) OpenStreetMap" is required wherever OSM data is shown.

## 8. Icons

Lucide (ISC licence), 24 viewBox, 2 px stroke, round caps and joins, drawn at 13-22 px (13 in labels, 16 chevrons, 17 in tiles, 18-22 in controls). The full set in use is shown in `kit.html`. Add a new icon from Lucide only; never mix a second icon family; no filled icons except the play triangle on Başla.

## 9. Data and logic rules

- Numbers must reconcile across screens: Bugün steps agree with the day's walks in Geçmiş (prototype data: 5.680 + 2.732 = 8.412); Geçmiş month total = sum of its walks; İstatistik average = total / days; a goal day is the same day in the week strip, the calendar and the chart.
- Pace is min per km written `11′39″` (prime U+2032, double prime U+2033), never `11'39"`. Time is `48:12` (mm:ss) or `72 dk`.
- Distance `4,2 km` (decimal comma, one decimal). Steps `8.412` (dot thousands). Percent `%84` (symbol first, Turkish style). Delta `+%6`.
- Dates `15 Aralık`, month header `ARALIK 2026`, weekdays `Pzt Sal Çar Per Cum Cmt Paz`.
- Streak = consecutive days with at least one recorded walk. It is stated once, in the week header, as "12 gün seri".
- Hero numeral changes by screen purpose, never by decoration. Never show a number you cannot compute from real data in the app.
- Empty and zero states keep the layout: ruler at 0 %, "0 adım", no illustration.

## 10. Copy (English-first UI)

- English is the default UI language; Turkish ships as a translation in `values-tr`. Sentence case; labels uppercase by style, not by typing.
- Verbs for actions, short: Start, Pause, Resume, Finish, Done, Cancel, Share, Save.
- Labels are one word where possible; never a label that wraps to two lines.
- Say what is true now: "1.588 adım kaldı", "Hesap yok, bulut yok. Her şey bu cihazda."
- No exclamation marks, no emoji, no gamified praise. Quiet confirmation: "KAYDEDİLDİ 14:50".
- Privacy is a feature: say "bu cihazda", not "güvenli bulut".

## 11. Accessibility (non-negotiable)

- Touch targets >= 44 x 44. Contrast: text >= 4.5:1, large text (>= 19 px bold or >= 24 px) >= 3:1, UI components >= 3:1.
- Works at 200% font size with no clipped or overlapping text (`?fs=2`), in light and dark.
- Never colour alone: the fastest split also has a label, the goal day also has the ruler caption.
- `prefers-reduced-motion`: no transitions or pulses. Press feedback becomes colour only.
- Every icon-only control has a label (`aria-label` / `contentDescription`). Switches expose state.
- Map is supplementary: everything shown on it is also available as text.

## 12. Motion

Quiet and short. Press 90 ms scale .97; colour 160-180 ms ease; switch knob 180 ms; the live dot pulses opacity 1 to .55 over 2.4 s. Nothing bounces or overshoots. Everything is disabled under reduced motion. Screen-to-screen transitions are not specified yet: use the platform default cross-fade until one is designed here. (`motion.html` from the earlier prototype remains the reference for the original switch and press motion.)

## 13. Don'ts

- Coral for status, errors, selected state, links or decoration.
- A second hero numeral, or a hero on a settings screen.
- New greys, new radii, new shadows, new fonts, new icon sets, gradients, glassmorphism outside the map.
- Bars, rings or gauges for goal progress (use the ruler).
- Nested cards; cards inside the trio; borders and shadows on the same row.
- Text under 10 px; labels in sentence case; units inside the number.
- Emoji, stock art, confetti, mascots.
- Inverting pace charts (taller must mean faster).
- Hard-coded colours in components: always a token.

## 14. Recipe: drawing a new screen

1. State the screen's single job and its hero number in one line. If you cannot, it has no hero (pattern C).
2. Pick pattern A, B or C. Copy the nearest file in `reference/`.
3. Replace content only. Reuse components from `kit.html`; if one is missing, build it from tokens and add it to `proto.css` and `tools/build_kit.py`.
4. Check data logic against section 9 and the other screens.
5. Check copy against section 10.
6. Render and audit (section 16): light, dark, 200% font. Zero audit issues. Look at the PNGs yourself.
7. Update `kit.html` and this file if you added or changed a component. A component that is not in the kit does not exist.

Checklist before handing over: one hero; coral only on route/today/primary; all values from tokens; all targets >= 44; no wrapped labels at 200%; dark mode viewed; numbers reconcile; locale formatting; icons Lucide only.

## 15. Porting to Android

The reference is HTML only because it was drawn as a prototype. In the app:
- Use `tokens.json` as the source (colour roles, radii, type styles). `android/RutaTheme.kt` is a Compose starting point generated from it; it assumes Kotlin + Jetpack Compose and has **not been compiled**. If the app uses XML/Views, map the same tokens to `themes.xml`, `colors.xml` (with `values-night`), `dimens.xml`, `font/`.
- Fonts to `res/font` (lowercase + underscores). Turn on tabular figures (`tnum`).
- px in the reference = dp in the app; type px = sp (so system font scale works; test at 200%).
- Glass chips: `Modifier.blur` is not the same as backdrop blur; use a solid `glass` colour (86-90% opacity) if backdrop blur is unavailable. The look survives without blur.
- The route thumbnail and map must be drawn from real data; the generators in `proto.js` only stand in for it.
- Keep names: `RutaColors.paper`, `ink`, `coral` ... map one-to-one to the CSS variables so screenshots and code stay comparable.

## 16. Tools (`tools/`)

Needs Python 3 + Playwright (Chromium) for the first three.
- `python3 tools/shot.py REFERENCE_DIR OUT_DIR 1 home live finish~dark history~fs2 stats~full` renders screens (`~dark`, `~fs2`, `~full` modifiers) to PNG.
- `python3 tools/audit.py REFERENCE_DIR` checks contrast, tap targets, tiny text and overflow for all screens in light, dark and 200% font. Must print `TOTAL ISSUES 0`.
- `python3 tools/montage.py OUT.png COLS GAP files...` contact sheet.
- `python3 tools/gen_history.py reference/history.html` regenerates the Geçmiş screen.
- `python3 tools/build_kit.py reference/kit.html` regenerates the component gallery. `python3 tools/build_tokens.py reference tokens.json android/RutaTheme.kt` regenerates tokens and the Compose reference after editing `proto.css`.

## 17. Open decisions (ask the owner, do not guess)

- Streak definition (any recorded walk vs. reaching the step goal).
- Whether non-walk steps are shown separately on Bugün.
- Final app stack (Compose vs. Views) for the theme files.
