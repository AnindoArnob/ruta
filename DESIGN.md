# Ruta design — locked D ("Map Today")

The map is the home screen. Today's walked route is drawn on a full-bleed
map; a bottom sheet carries the day's steps. No stat-box grid, no ring
around a big number as the only idea.

## Signature moves (keep these in code)

1. Today's route on the home map with a pulsing now-dot.
2. The date+weather pill floats on the map (top-left); settings button
   (sliders icon) top-right; start-walk pill floats on the map.
3. Live tracking: full-bleed map, route colored by pace
   (green → amber → coral) with on-route km markers and a splits row.
4. Stats in the sheet read as one inline sentence
   ("6,2 km · 1 sa 12 dk · 312 kcal"), never three stat boxes.

## Tokens

- Ink `#17202A`, coral `#E8502F` (today's route, live-now segment, accent),
  pace fast `#2FA84F`, pace slow `#E9A13B`, muted `#7C8288`, hairline `#ECECE6`.
- Light map style: base `#E9E7DE`, water `#AFCEDD`, park `#C9DDB4`,
  blocks `#D8D5C8`, roads `#FFFFFF` edge `#CFCABD`. Dark style: TBD.
- Type: Instrument Sans (600/700 numbers+headlines, 500 body),
  JetBrains Mono labels. Tabular numbers where available.
- Shape: sheet top radius 28, floating live panel radius 24 (16dp inset),
  chips/pills full-round, pause = circle, screen margin 24.
- Bottom nav: icon + label; active is coral with a dot above the icon.

## Weather pill

The top pill shows date + temperature (sample: `12 Aralık Cumartesi · 9°`).
Real weather needs a data-source decision (candidate: Open-Meteo, no API
key). It must degrade silently offline or without location permission —
the pill then shows the date alone. Never block step counting on weather.

## Data honesty in mockups

Sample data always adds up: 8.412 steps ≈ 6,2 km (0,74 m stride);
live walk 4,2 km in 48:12 = 11'28"/km, ~5.680 steps; km splits
10'48" + 11'15" + 11'42" + 12'05" + 2'22" = 48:12.
