# Ruta: instructions for coding agents

This project has a design system. **Every screen, component or asset you draw for Ruta must follow it.** Read this file fully, then open `DESIGN.md` (spec) and `reference/kit.html` (components) before you change any UI.

The kit folder is `design/` in the repo; every path below is relative to it, and commands are run from inside it.

## Files

- `DESIGN.md`: the spec (principles, colour, type, components, copy, accessibility, don'ts, recipe).
- `tokens.json`: every colour/radius/size/type value. Source for theme code. Generated; do not hand-edit.
- `reference/`: HTML reference implementation. `kit.html` = component gallery; six screens; `proto.css` is the source of truth for values.
- `android/RutaTheme.kt`: Compose theme starting point (assumes Compose; not compiled).
- `tools/`: render + audit scripts.

## The ten rules (memorise these)

1. **One hero number per screen** (`t-hero` Instrument Sans 700 64/58). Everything else is smaller and mono. Settings-style screens have none.
2. **Colours come from tokens, in light and dark.** Never write a hex value in a component. Palette: paper, surface, ink, muted, coral, green (see `tokens.json`).
3. **Coral only for: the route, the today marker, the primary start/finish action.** Never for errors, warnings, selection, links or decoration. Destructive rows use `coral-text` on `coral-soft`.
4. **Fonts: Instrument Sans for language and big numerals, JetBrains Mono for labels, values, units, times and paces.** No other typeface. All numerals tabular. Labels are UPPERCASE mono 11/14 (+0.9), Turkish casing (İ).
5. **Use the shape scale:** radius 4 / 10 / 14 / 18 / 22 / 28 / pill. Cards and buttons 18. No new radii, shadows or greys.
6. **Goal progress is the 51-tick ruler**, not a bar/ring/gauge. Caption "N adım kaldı" + "%NN" always under it.
7. **Pace/speed charts: longer = faster.** Fastest split is green.
8. **Touch targets >= 44 x 44; contrast text >= 4.5:1 (large text >= 3:1); must work at 200% font size and in dark mode; honour reduced motion.**
9. **Numbers must reconcile across screens** and use Turkish formats: `8.412`, `4,2 km`, `11′39″`, `%84`, `15 Aralık`. UI copy is Turkish, short, calm, no emoji, no exclamation marks.
10. **Icons: Lucide only**, 2 px stroke, round caps. Map attribution "(c) OpenStreetMap" wherever the map shows.

## When asked to create or change a screen

1. State the screen's job and its single hero number in one line.
2. Pick a pattern: **A** map + rounded sheet, **B** scrolling page of cards, **C** grouped settings. Start from the nearest file in `reference/`.
3. Reuse components from `kit.html`. If you need a new one: build it from tokens, document it in `DESIGN.md`, add it to `tools/build_kit.py`.
4. Port to the app's real stack using `tokens.json` (and `android/RutaTheme.kt` if the app uses Compose). Keep token names identical to the CSS variables.
5. Verify, then show the result:
   - render light, dark, 200% font: `python3 tools/shot.py reference out 1 yourscreen yourscreen~dark yourscreen~fs2`
   - `python3 tools/audit.py reference yourscreen` must print `TOTAL ISSUES 0`
   - look at the PNGs yourself; fix before reporting.
6. Do not report done if any rule above is violated. If a rule blocks the request, say which rule and propose the closest compliant design.

## Never do

New fonts, new colours, extra radii/shadows, gradients (except the map status scrim), glassmorphism outside the map, nested cards, a second hero numeral, coral as status colour, bars/rings for goal progress, wrapped one-word labels, text under 10 px, emoji, stock illustrations, hard-coded values that exist as tokens.

## Ask the owner instead of guessing

Streak definition; how non-walk steps show on Bugün; final UI stack (Compose vs Views).
