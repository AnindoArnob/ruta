# Complaint inventory and promise ledger

Every complaint the owner made about Ruta, where it is handled, and what
evidence closes it. A line moves to CLOSED only with device proof. The plan
that carries these items is `docs/rebuild-plan.md`.

Status values: OPEN, IN PROGRESS, CLOSED, RENEGOTIATED (owner agreed to a
different answer).

## Design and feel

| # | Date | Complaint (owner words, shortened) | Phase | Status | Evidence |
|---|------|-----------------------------------|-------|--------|----------|
| C1 | 12-13 | "Create me new UI designs, I did not like the previous ones" | 1 | OPEN | Prototypes pending |
| C2 | 12-14 | "Looks drawn on a canvas, soulless and artificial" | 1, 2 | OPEN | DESIGN v4, kit previews |
| C3 | 12-14 | "Navbar is soulless, cramped, icons small, AI pick" | 2 | OPEN | New nav bar at 3 font scales |
| C4 | 12-14 | "Polish UI and UX, add motions, haptics" | 2, 8 | IN PROGRESS | Motion and haptic vocabulary |
| C5 | 12-15 | "Still looks AI made" | 1 to 5 | OPEN | Owner approval gate |
| C6 | 12-14 | Wheelchair labels incomplete in Turkish | 5 | CLOSED | Commit with full labels |
| C7 | 12-14 | Sheet top hairline looked wrong | 2 | CLOSED | Commit, device screenshot |
| C8 | 12-14 | Sunday letter broke nav labels | 2 | CLOSED | Layout driven panel, test at 1.3 |

## Logic and layout

| # | Date | Complaint | Phase | Status | Evidence |
|---|------|-----------|-------|--------|----------|
| L1 | 12-13 | Settings button both in bottom nav and top bar | 2 | OPEN | Settings moved to pushed screen |
| L2 | 12-14 | "Layouts and placements completely illogical, no real logic" | 2 to 5 | OPEN | Prototype gate per screen |
| L3 | 12-14 | Bottom bar still clipped | 2 | OPEN | Nav at font 1.0, 1.3, 2.0 |
| L4 | 12-14 | Music pill should slide the KAYIT chip aside | 3 | IN PROGRESS | Live screen rebuild |
| L5 | 12-13 | Auto resume when the user forgets to unpause | 3 | IN PROGRESS | Auto resume exists, verify on real walk |
| L6 | 12-15 | Pacer post workout statistics missing | 4 | OPEN | Finish summary and Detail rebuild |
| L7 | 12-15 | No widgets at all | 9 | CLOSED | Picker, three styles, live content |
| L8 | 12-15 | Widgets blank | 9 | CLOSED | Root cause fixes, live render verified |
| L9 | 12-15 | Models should load after API key entry | 5 | CLOSED | Model list fetched, dropdown shipped |
| L10 | 12-14 | Notification layout looks wrong | 2, 8 | OPEN | New notification layout |

## Process

| # | Date | Request | Status | Evidence |
|---|------|---------|--------|----------|
| P1 | 12-14 | Do not delete unfinished work, complete it | CLOSED | Rescue passes completed |
| P2 | 12-14 | Test the app yourself on the rooted device | IN PROGRESS | DT-01 to DT-24 in brain |
| P3 | 12-14 | Watch CI in short polls, never long sleeps | CLOSED | Background watcher, 20s polls |
| P4 | 12-14 | No em dashes, they read as AI | CLOSED | Writing rules enforced |
| P5 | 12-14 | Detailed commit messages for future sessions | CLOSED | Commit bodies include acceptance |
| P6 | 12-14 | Delete commit message temp files after push | CLOSED | Files removed after push |
| P7 | 12-14 | Return Termux to the foreground after device tests | CLOSED | Verified in handoffs |
| P8 | 12-14 | Skills and research without being asked | IN PROGRESS | Six research agents this phase |

## Device findings still open

| ID | Finding | Phase | Status |
|----|---------|-------|--------|
| DT-04 | Workout detail, replay and GPX need a real walk over 100m | 4, 9 | OPEN |
| DT-15 | Fake GPS produced 1019 km and 77108 kcal | 2, 7 | OPEN, hardening planned |
| DT-17 | BYOK chat times out past 45s | 9 | OPEN |
| DT-18 | Health Connect opens a crash looping ROM dialog | 9 | RENEGOTIATED, moved to troubleshooting |
| DT-19 | QS tile tap not visually verified | 9 | OPEN |
| DT-20 | Battery exemption dialog outcome not verified | 9 | OPEN |
| DT-21 | Reminder mute action not verified | 9 | OPEN |
| DT-22 | Widget placement persistence across reboot | 9 | OPEN |
| DT-23 | Auto record trigger needs a real sustained walk | 3, 9 | OPEN |
| DT-24 | Background counting over a full day | 9 | OPEN |

## Rules for closing

1. A UI complaint closes with a screenshot at font 1.0 and 2.0, portrait,
   plus a TalkBack note for interactive elements.
2. A logic complaint closes with a written flow, a device run and a logcat
   line showing the expected path.
3. A data complaint closes with a migration or round trip test and an
   attached checksum or row count.
4. If the owner changes his mind, the row moves to RENEGOTIATED with his
   words quoted and the date.
