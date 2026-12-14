# Ruta: agent instructions

Short project file. Long rules live in the owner's brain
(`~/brain`, loaded every session via the home AGENTS.md). This file
only adds what is specific to this repo. Global production loop and
evidence rules: brain/research/vibe-coder-practices.md and
brain/checklists/definition-of-done.md. Audit that defines current
work: brain/projects/ruta/audit-2026-12-14.md (decision D042).

## What must not break

- User walking data. Daily steps, workout routes, breaks, markers,
  and photos must survive upgrades, kills, and restores. No
  destructive migration fallback, ever.
- Signing identity. The release keystore and its passwords exist only
  in GitHub Secrets and the owner's Downloads/ruta-signing folder.
  Never in this repo, never printed, never pasted in chat.
- Privacy contract: data stays on device. Network egress is only
  map tiles, weather (rounded coordinates, throttled), Health Connect
  write-only steps, and opt-in BYOK AI over aggregates (never GPS).

## Commands (CI-first)

Termux has no JDK or SDK. Do not attempt a local Gradle build.

- Build and test: push to main, GitHub Actions runs
  `:app:assembleDebug :app:testDebugUnitTest`, signed
  `:app:assembleRelease` (push only, secret present), apksigner
  verify, then `:app:lintDebug`.
- Watch CI: `scripts/ci-install.sh [run-id]` polls every 20 seconds,
  never long blind sleeps. On green it downloads the signed APK to
  Downloads and root-installs it. On red it prints the failed log tail.
- Local checks available: grep/static reading, git status/log. That
  is all. If a change cannot be verified locally, say so and let CI
  plus the owner's device be the verification, recorded as such.

## Layout

- `MainActivity.kt`: being split per rescue pass. Do not grow
  RutaRoot. New logic goes to the screen ViewModel/use case of its
  pass, not into the root composable.
- `service/StepService.kt`: always-on service, sensor, GPS, TTS,
  notifications. One finish policy only: FinishWorkoutUseCase
  (Pass 6). Notification finish and UI finish must never diverge.
- `data/`: pure engines (GeoMath, CalorieEstimator, InsightsEngine,
  CumulativeStats, BreakDetection, StepDeltaCalculator) are the
  strongest, tested part. Keep them pure and Android-free.
- `data/db/`: Room v6 today. Schema changes require exportSchema,
  committed schema JSON, and migration tests with data survival.
- `ui/`: screens consume Theme.kt tokens only. No raw Color, fontSize,
  radius, or spacing literals in screens outside Theme/RutaUi.
  Canonical components live in ui/components/RutaUi.kt.
- `DESIGN.md` in this repo is the design source of truth. Token
  values there and in Theme.kt must always agree.

## Conventions

- One sentence acceptance criterion per change, written in the commit
  body. Evidence before done: CI output or device screenshot.
- Detailed commit messages: subject, what broke or was needed, what
  changed per area, risks, next step for a future session. Delete
  commit message temp files right after pushing. Never keep them.
- No em dashes in writing (chat, docs, comments). Periods instead.
- Discussing Ruta in a new session: read
  brain/projects/ruta/sessions.md and the audit report first.
  The owner's past decisions stand unless he changes them.

## Boundaries

Always:
- Read the file before editing it. Keep scope to the pass spec.
- Poll CI every about 20 seconds in a loop.
- After green CI, install via scripts/ci-install.sh, then ask the
  owner device-test questions with the question tool.

Ask first:
- Database schema change or migration.
- New dependency or permission (especially Health Connect, location,
  notification listener).
- CI workflow changes beyond the hardening checklist.
- Deleting files, data, or features.

Never:
- Commit secrets, keystore files, mapping secrets, or passwords.
- Force push, reset hard, or clean untracked files without the
  owner's approval for that exact command.
- Auto-start recording from an intent extra on the exported activity.
- Send precise coordinates to weather, or make consent text narrower
  than the payload actually sent.
- Make a test pass by deleting, skipping, or weakening it.

## Pitfalls (already paid for, do not repeat)

- Fixed dp arithmetic for layout (sheet 470dp, pill 486dp, chips
  558dp) clips nav labels and breaks landscape. Layout must derive
  positions from parents, never from screen-bottom arithmetic.
- Text without an explicit style inherits M3 bodyLarge lineHeight
  24sp and inflates fixed-height containers. Size text with the
  right theme style, lineHeight matched to fontSize.
- Coral used for links, statuses, switches, warnings, and the route
  has no meaning left. Accent marks primary action and route only.
  Text coral is CoralDeep (contrast), bright coral is graphics.
- Same decision in two places diverges: workout finish, location
  ownership, distance truths, date sources. One owner per decision.
- Root collects every flow always: per-second ticks recompose the
  whole tree. Collect in leaf screens with lifecycle awareness.
- Updating a CLAUDE-style rule only in chat does not stick. Edit this
  file or the brain once, then it is law for the next session.

## Known debt (deliberate until its pass)

- Light theme only, no dark scheme yet (Pass 7 decision).
- No baseline profile, no AAB yet, versionCode hardcoded 1 (Pass 8).
- RutaRoot god object (Pass 5), non-transactional restore and
  unrecoverable in-progress workouts (Pass 6), 11-card Settings and
  buried Stats calendar (Pass 4), no shared Scaffold chrome (Pass 3).
- Weather cache by rounded coordinates + day not yet implemented
  (Pass 1). Pace-coloured live route promised in DESIGN.md not yet
  built (Pass 4 decides build or remove the claim).
