---
name: ruta-design
description: Use whenever you design, draw, change, review or port any Ruta app UI (screens, components, icons, empty states, dialogs, store assets) so it matches the Ruta design system: paper, ink, one coral, mono data, one hero number.
---

# Ruta design system

Ruta is an Android step and walk tracker with route maps. Its UI is a printed trail map brought to life: warm paper, near-black ink, one coral, mono data. Use this skill for **any** Ruta UI work, including small changes, so the app stays one coherent product. The design kit folder is `design/` in the repo (paths below are relative to it; run its tools from inside it).

## Before you touch UI

1. Read `DESIGN.md` (spec) in this kit.
2. Open `reference/kit.html` (components, light + dark) and the nearest screen in `reference/`.
3. Take values from `tokens.json` or `reference/proto.css`. Never invent a value.

## Hard rules

- One hero number per screen (`t-hero`: Instrument Sans 700, 64/58, tabular). Settings-like screens have none.
- Coral (#FF8A3D light, #FF9A52 dark) is ONLY for the route, the today marker and the primary start/finish action. Never error/warning/selected/link. Text on coral is on-coral (#151A21), never white.
- Instrument Sans for language and big numerals; JetBrains Mono for labels, values, units, times, paces. Labels UPPERCASE mono 11/14 +0.9 (Turkish casing). All numerals tabular. Units are separate muted spans.
- Radii 4/10/14/18/22/28/pill; cards and buttons 18; map sheet 28 overlapping the map by 28. Shadows: card, float, sheet, coral only.
- Goal progress = 51-tick ruler (+ "N adım kaldı" and "%NN"). No bars, rings or gauges.
- Speed charts: longer = faster; fastest green. Charts have no second hue.
- >= 44 x 44 touch targets; text contrast >= 4.5:1 (>= 3:1 for text >= 19 px bold); works at 200% font and in dark; reduced motion respected; icon-only controls labelled.
- Turkish UI. Formats: `8.412` steps, `4,2 km`, `11′39″` pace, `48:12` time, `%84`, `+%6`, `15 Aralık`, `Pzt Sal Çar Per Cum Cmt Paz`. Short verbs (Başla, Duraklat, Bitir, Bitti). No emoji, no exclamation marks.
- Lucide icons only (2 px stroke, round). "(c) OpenStreetMap" wherever the map shows.
- Numbers must reconcile across screens (steps = walks, month total = sum of walks, same goal days everywhere).

## Screen patterns

- **A. Map + sheet** (Bugün, Canlı, Bitiş): map fills the top, glass chips on it, rounded sheet with hero + trio of metrics + action.
- **B. Scrolling page** (Geçmiş, İstatistik): header, then cards (surface, 1 px line, radius 18, soft shadow).
- **C. Grouped settings** (Ayarlar): title, info card, uppercase mono section labels, inset-grouped rows with 32 px icon tiles.

## Workflow for a new screen

1. One line: the screen's job and its hero number.
2. Choose pattern A/B/C; copy the nearest reference screen; replace content only.
3. Reuse kit components; add a missing component to `proto.css`, `tools/build_kit.py` and `DESIGN.md` first.
4. Port to the real stack from `tokens.json` (`android/RutaTheme.kt` for Compose; unverified starting point).
5. Verify: render light, dark and `~fs2` with `tools/shot.py`; `tools/audit.py` must report `TOTAL ISSUES 0`; look at the images.
6. Report what you built, which components you reused, and any rule you could not satisfy.

## Checklist

One hero. Coral only on route/today/primary. All values from tokens. Targets >= 44. No wrapped labels at 200%. Dark mode viewed. Numbers reconcile. Turkish formatting. Lucide only. No new radii/greys/shadows/fonts.
