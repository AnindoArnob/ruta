# Ruta design — D "Map Today", v3 polish (2026-12-14, D035)

The map is the home screen. Today's walked route is drawn on a full-bleed
map; a bottom sheet carries the day's steps. No stat-box grid, no ring
around a big number as the only idea.

**Hard rule (user had to repeat this — never again):** before any UI edit,
read this file + `brain/quality-and-design.md`, look at the screen (preview
or screenshot), and use Theme tokens. No hardcoded `Color.White`/`12.dp`
scattered in composables, no `FontFamily.Monospace` (use JetBrains Mono
token), no fake data in the UI (weather pill shows date only until fetched),
no color that appears exactly once (the lime play glyph is gone).

## Signature moves (keep these in code)

1. Today's route on the home map with a pulsing now-dot.
2. The date+weather pill floats on the map (top-left); settings button
   (sliders icon) top-right; start-walk pill floats on the map.
3. Live tracking: full-bleed map, route colored by pace
   (green → amber → coral) with on-route km markers and a splits row.
4. Stats in the sheet read as one inline sentence
   ("6,2 km · 1 sa 12 dk · 312 kcal"), never three stat boxes.

## v3 tokens (Theme.kt is the source — screens consume, never redefine)

- Ink `#171D26`, coral `#E8502F` (route/live-now/primary action only —
  accent earns attention by scarcity), coral-deep `#C73E22` (gradient end),
  pace fast `#2E9E5B`, pace slow `#E9A13B`, muted `#6E7680` (passes on paper),
  hairline `#E3DDCE` on paper / `#ECECE6` on sheet.
- Paper `#F4F1EA` (page background), sheet `#FFFEF9`, tonal steps:
  surfaceContainerLow `#FBF8F1` → container `#F1ECE0` → high `#E7E0CE`.
  White cards only on paper, never white-on-white.
- Light map style (liberty): base `#E9E7DE`, water `#AFCEDD`,
  park `#C9DDB4`, blocks `#D8D5C8`, roads `#FFFFFF` edge `#CFCABD`.
- Type: Instrument Sans; **hero numbers 52sp display, tight leading,
  tnum**; headlines 26–32sp; eyebrows JetBrains Mono 10sp tracked 1.4sp.
  Hierarchy must be obvious at a glance (≥1.4× jumps), not 2sp steps.
- Shape by role: sheet 32 top, live panel 28, cards 20, chips 12,
  pills full-round, icon buttons 44–48dp circles (never 36dp).
- Depth: frosted chips on the map (sheet colour at ~92% + hairline +
  tinted shadow), sheet casts shadow over the map with a scrim strip,
  panels shadow ≥8dp. Flat = wireframe.
- Motion: springs for expand/collapse, animated counters for changing
  numbers, fixed-height nav (indicator pill behind icon, no layout shift).
- Rhythm: spacing scale 4/8/12/16/24/32/48; one focal point per screen
  gets the size, everything else supports it quietly.

## Weather pill

Date + temperature from Open-Meteo (no API key), fetched for the current
map center, cached per rounded coordinate + day. Offline/no-location:
date alone, silently. Never block step counting on weather.

## Data honesty in mockups

Sample data always adds up: 8.412 steps ≈ 6,2 km (0,74 m stride);
live walk 4,2 km in 48:12 = 11'28"/km, ~5.680 steps; km splits
10'48" + 11'15" + 11'42" + 12'05" + 2'22" = 48:12.
