# Ruta

A private-by-default step counter and walking tracker for Android:
no account, no ads, no paywall, no cloud sync. Daily steps come from the
hardware step-counter sensor (never GPS); GPS is only used during an active
walk. All data stays on the device, with backup via the user's own
Telegram bot and CSV/GPX/JSON export.

Turkish-first UI (English included), km/mi choice.

## Status

Skeleton: Compose app shell + D-direction theme tokens + CI build.
Next: step foreground service + Room data layer, then the D home screen
(full-bleed map) and live walk tracking with MapLibre.

## Build

CI-first (the dev machine has no JDK/Android SDK): every push builds a
debug APK and runs unit tests via GitHub Actions
(`.github/workflows/build.yml`). The Gradle wrapper (9.9.4) is generated
in CI; generate it locally once if you have a JDK:
`gradle wrapper --gradle-version 9.9.4`.

## Design

Direction D ("Map Today") is locked — see `DESIGN.md`.
