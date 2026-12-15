# Ruta rebuild plan, v1 (2026-12-15)

> Visual and interaction decisions in this plan are superseded by
> `DESIGN.md` v4 and the approved faz2 package. Where they conflict,
> DESIGN.md wins. The pass order and safety gates still stand.

Owner verdict that started this: the app looks drawn on a canvas, soulless,
AI made, and some layouts and flows make no sense. The rescue passes fixed
safety and overflow bugs but did not fix the product. This plan rebuilds the
experience from the token layer up while keeping the engines, the service and
the user's data.

## Goal

A private, on device walking app that looks and behaves like a top studio
made it: one clear idea per screen, native components, honest states, no
decorative noise, and no interaction that needs an explanation.

Definition of done: every promise in `docs/complaints.md` is closed with
device evidence, CI is green, the signed release is installed by root, and
the owner can swipe through all screens at font scale 1.0, 1.3 and 2.0 in
portrait and landscape without a single clipped label or dead control.

## Non negotiables

1. Concept stays: map as home, today's route full bleed, paper, ink and
   coral, Instrument Sans and JetBrains Mono. The owner picked this
   direction twice. The failure was execution, not the idea.
2. Keep the pure engines, the step service, Room data, Health Connect,
   backup format and widget providers. Rebuild the presentation, navigation,
   state and data integrity layers around them.
3. No new feature enters the UI before its screen has an approved prototype.
4. Every phase ends with: green CI, signed APK root installed, agent run
   device sweep, findings written to `brain/projects/ruta/device-tests.md`.
5. No em dashes or en dashes in code, docs, UI strings or commits.
6. Data stays on device. No account, ads, paywall, cloud sync or analytics.

## Root causes, with evidence

1. No layout grammar. `DHomeScreen.kt` anchors a 470dp sheet, a 486dp start
   pill and a 558dp chip row at fixed offsets. Landscape and font 1.3 push
   content off screen.
2. No component kit. The same pill exists at seven heights (34, 36, 38, 40,
   44, 48, 64dp). The back chevron is duplicated in four files. Standard
   icons are hand drawn on Canvas, which reads as AI picked.
3. Token leakage. History has 31, Stats 39, Settings 48 raw fontSize values.
   `Color.White` cards, `MaterialTheme.shapes` unused, shadows drawn on
   Canvas instead of platform elevation.
4. Round buttons with square touch frames and fake shadows. `clickable` is
   not clipped to the circle, so ripple and touch area spill.
5. Coral means eight different things. Accent scarcity is gone, so nothing
   stands out.
6. No state design. Loading looks like zero steps, empty screens are plain
   text, disabled share sits at 1.42:1 contrast, GPS wait shows `0,00 km`.

## Phase 0: baseline and guardrails

- Capture current app at 720x1600 (293 dpi), font 1.0 and 1.3, portrait and
  landscape, for Home, Live, History, Detail, Stats, Settings.
- Map DT-01 to DT-24 findings to the phases below in `docs/complaints.md`.
- TalkBack pass on Home, Live, Stats. Logcat sweep for crashes and ANRs.
- Acceptance: baseline images reviewed, no finding without an owner, phase
  mapping complete.

## Phase 1: design reset, no production code

Deliverables:

1. `DESIGN.md` v4 with a closed vocabulary. Seven color roles, eight type
   steps with matched line heights, six spacing values (4, 8, 12, 16, 24,
   32, 48), five shape roles, three elevation levels, four motion specs, and
   icon rules (24dp grid, 1.75dp stroke, filled when active).
2. Eight references, each with one concrete structural move to borrow and an
   explicit do not copy list. Sources: Any Distance, Gentler Streak, Strava,
   WorkOutDoors, Nike Run Club, Apple Fitness, Stepsy, Pacer.
3. Device sized HTML prototypes at 393x873dp for Home, Live, Finish summary,
   History, Detail, Stats, Settings. Each in light and dark, font 1.0 and
   2.0, plus empty, loading and error states with consistent sample data.
4. Owner gate: five rendered images, one approval round. No screen enters
   code without approval.

Acceptance: prototypes render at true size, text does not overflow at 2.0,
sample numbers add up, owner approves the direction.

## Phase 2: foundation

- `ui/components` kit: `RutaButton`, `RutaIconButton` (48dp touch floor,
  6dp square or full round, bounded ripple), `RutaCard`, `RutaSheet`
  (modal dialogs only, 16dp), `RutaChip`, `RutaSegmented`, `RutaStat`,
  `RutaChart`, `RutaEmptyState`, `RutaSkeleton`, `RutaListRow`,
  `RutaSwitch`, `RutaRule`, `RutaScaffold`.
- Icon set: Lucide v1.91.0, 42 keys (28 UI, 14 weather), 24x24, 2dp
  stroke, one global set. Canvas stays only for route geometry, the live
  dot and charts.
- Single `Scaffold`, `enableEdgeToEdge`, `adjustResize`, `imePadding`,
  `WindowSizeClass`. Three labelled destinations: Bugun, Gecmis,
  Istatistik. Settings is a top bar control and a pushed screen. Live and
  Finish are pushed full screen, outside the nav bar.
- `FinishWorkoutUseCase`: UI, notification and calibration all call one path.
- DT-15 hardening: monotonic timestamps, per segment and total distance cap,
  calorie cap.
- Two CI gates: `scripts/design-guard.sh` (raw colors, sp, dp, font families
  or shapes inside `ui/` outside theme files fail the build) and
  `scripts/a11y-guard.sh` (clickable without semantics or label fails).
- Screenshot harness: 5 screens x 3 font scales x 2 orientations x 2 themes,
  uploaded as CI artifacts. I download and look at every run.

Acceptance: kit previews at 1.0 and 2.0, zero guard violations, CI artifact
renders, device sweep shows the new shell.

## Phase 3: Home, Live, Finish

Home:

- Map full bleed. Date and weather pill top left, streak chip, one settings
  icon top right, nothing else floating.
- Bottom panel driven by layout, not offsets: labelled mode selector, one
  progress representation (ring or bar, not both), one sentence stat line,
  week strip that opens Stats, full width Start in the thumb zone.
- The sheet drags for real or loses its handle.

Live:

- One duration as hero, distance second, pace third.
- Route colored by pace with km markers, splits row under the panel.
- 48dp labelled tool row (marker, camera, interval), music strip, pause and
  finish. Visible `waiting for GPS` and `waiting for movement` states.
- Map attribution visible below the panel, never hidden by controls.

Finish summary (new screen, closes DT-08):

- Small route map, stat row, editable title, Save and Discard with confirm.

Acceptance: no fixed dp offsets in Home, pause and finish reachable with one
thumb, summary saves exactly once, device sweep at all font scales.

## Phase 4: History, Detail, Stats, Map

History: LazyColumn grouped by month, newest first, route thumbnail per row,
empty state with Start. Cumulative map as one row entry.

Detail: numbered photo pins, six stats, pace chart, splits, markers with
notes, replay, reverse route, title editing, GPX and KML share menu. Closes
DT-04 and DT-12.

Stats: calendar hero with month paging, selected day marked visually and for
TalkBack, day detail under it, insights, records, badges and hourly chart.
AI is one calm line. One share action.

Map: cumulative route, explored cells, month filter, honest empty state.

Acceptance: every list has stable keys, selected states survive process
death, screenshots at three font scales, no clipped month labels.

## Phase 5: Settings split

Replace the eleven card dump with five pushed screens:

1. Tracking: master switch, permissions, feature toggles.
2. Goals and body: presets plus direct entry, one stride method.
3. Appearance: theme, widget, quick settings tile.
4. Data: backup, Health Connect, AI.
5. About: diagnostics, battery, version, licenses.

Every text field and dialog gets IME protection. Acceptance: no setting more
than two taps from Settings, all values round trip, back stack predictable.

## Phase 6: state and performance

- Split `RutaRoot` into per screen ViewModels and UiState.
- Collect with `collectAsStateWithLifecycle` at leaves only.
- Rotation and process death keep screen, month, mode, draft and scroll.
- Live screen does not recompose the whole tree every second. Map updates by
  diffing GeoJSON sources. Cumulative math off the main thread and SQL
  bounded. Bitmaps decoded asynchronously.
- Acceptance: no per second full recomposition trace, no jank in Macrobenchmark
  or manual swipe test, state restored after `am kill`.

## Phase 7: data integrity

- `exportSchema` on, schema JSON committed, migration tests from v1 to v6
  with no data loss.
- Workout checkpoints in Room, service restart restores or honestly closes
  the session.
- Restore is one transaction, idempotent, covers days, workouts, points,
  markers, correction flag and hourly rows.
- Every export, share and camera result returns a typed error. No silent
  catch.
- Acceptance: migration test suite green, kill and restore test on device,
  backup round trip verified with checksum.

## Phase 8: accessibility, motion, dark

- Zero touch targets under 48dp. Semantics for map, charts, calendar and
  progress. AA contrast. No overflow at font 2.0 and largest display size.
- Haptic vocabulary of four events: start, threshold, finish saved, error.
  Everything else removed.
- Directional spring transitions, pressed scale 0.97, reduced motion
  honoured everywhere.
- Dark theme born in the same token set, dark map style included.

Acceptance: TalkBack script passes, contrast report attached, reduced motion
device check.

## Phase 9: release and full sweep

- `shrinkResources`, r8-analyzer pass, versionCode automation, AAB, release
  lint, baseline profile evaluation.
- Re-test every DT item, close DT-17 with streaming and cancellation, move
  Health Connect under troubleshooting because of the ROM crash, verify QS
  tile, battery exemption, reminder mute, widget persistence, auto record
  and one real sustained walk.
- Acceptance: signed release installed by root, all promises closed or
  explicitly renegotiated with the owner, README and privacy text accurate.

## Execution machine

- Subagents run research and audits in parallel. Code is written in one
  line, file by file, to avoid conflicts.
- Every unfamiliar API is checked in official docs before it enters a build.
- Each commit body states the acceptance criterion and how it was verified.
- CI is watched in the background with short polls (about 20s). After two
  failures of the same kind I stop and research the cause.
- Device work: root install from `/data/local/tmp`, screenshots only while
  Ruta is foreground, captures deleted after findings are written, Termux
  returned to the foreground at the end.
- Tracking: `docs/complaints.md` holds every complaint, its phase, status
  and evidence link. Nothing is closed without evidence.
