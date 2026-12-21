# Jejak Ibadah in the apps, part A: managing habits (parity phase 3A)

**Status:** approved by the owner, 21 Dec 2026 ("go with 3A first", "go with the two tabs now"). iOS and Android; no website change.

## Why
The apps' Jejak Ibadah only logs days. To add, change, reorder or delete a habit, edit the zikir list, or fix a record older than 30 days, the "Urus" button sends people to the website. Phase 3 brings the apps to parity with `/amalan`; 3A removes every reason to leave the app. 3B (later) adds the Ringkasan grids, stats and streaks.

## What
1. **Two tabs, as on the web.** The Jejak Ibadah screen gets the web's "Hari ini | Ringkasan" switch and the "+ Amalan" button, in the web's positions (`app/amalan/page.tsx` ~490-560). "Hari ini" is today's existing native content. The "Urus" button and its website link go.
2. **Ringkasan tab, 3A content:** only the "Amalan saya" section (`page.tsx` ~843-880): each habit with its colour dot, name and subtitle, move up / move down (Solat and Zikir stay pinned at the top, as on the web: up disabled for i ≤ 2), edit (opens the form), and for non-default habits delete. Above it, a short muted line saying the summary grids are coming is **not** added; the tab simply starts with the list. (3B puts the grids above.)
3. **Habit form** (`app/amalan/BorangAmalan.tsx`), as a bottom sheet: title "Amalan baru" / "Ubah amalan"; name; colour (six); type (four, with descriptions; type is fixed when editing, as on the web); per type: *sasaran* per-day amount and unit, *zikir* the ordered item list (add, rename, move, remove), *jadual* the "When" options (weekdays, Hijri dates, Six days of Syawal, every day) with their chips; "Start tracking from" date with its note; Save / Cancel; Delete for existing non-default habits with the web's confirm text. Validation and defaults exactly as the web form.
4. **Delete:** confirm, then delete every `tahun` log document of the habit, then the habit document, as the web does (`page.tsx` ~428-436).
5. **Reorder:** swap `susunan` of the two habits in one batch, with the web's equal-`susunan` fix (`page.tsx` ~443-455).
6. **Zikir card on Today:** inline list editing as on the web (`page.tsx` ~1291-1510): add, rename, reorder, remove; removing shows the Undo toast that restores the list and today's ticks; per-prayer "mark all / clear" control; the five-segment progress bar with "n / 5 waktu" and the "now" tag. The apps keep their current chip layout for ticking (visual differences are a later, separate decision).
7. **Past days:** the day arrows go back to the earliest habit start date, as on the web, not only 30 days. The 30-day strip stays as it is.
8. **Today details from the web:** Solat cards show each prayer's time and the "now" highlight, plus the Imsak/Syuruk/Dhuha note; ticking a prayer that hasn't started yet today shows the web's "Waktu {prayer} belum masuk" message and does not tick. Habits not scheduled on the chosen day show dimmed with "Tiada jadual hari ini" instead of being hidden. Target cards show the progress bar and the "Perlu n {unit} · " line; Syawal habits show the "n / 6 hari Syawal ini" line.
9. **Writes and data:** the same Firestore paths and document shapes as the web (`users/{uid}/amalan/{id}`, `.../tahun/{yyyy}`), so a habit made in the app appears on the website and back. No rules change.
10. **Text:** every string copied from the web files, BM and EN, same keys on iOS and Android (`jejak_*`, `borang_*`). No em dash.
11. **Tests:** each app unit-tests the new pure logic: form draft → habit document (each type, defaults, validation), reorder swap (pinned rows, equal susunan), earliest navigable date, prayer-not-yet guard, zikir list edits and undo restore, scheduled-or-dimmed decision. Where the web has a function for it in `lib/amalan.ts`, the shared fixture (`scripts/fixtur-natif.ts`) gains cases so all three agree.

## Approaches
- **Tabs now, Ringkasan grows in 3B (chosen).** Navigation matches the web from day one and nothing is built twice.
- A separate "Urus amalan" screen now: quicker, but thrown away when Ringkasan arrives.

## Non-goals
Ringkasan grids, heatmap, stats, streaks, period navigation (3B). Changing the website. Visual differences between web and apps (per-prayer colours, zikir chip layout, Haid/Nifas pill position): noted, decided separately. Starter suggestions (dead web strings).

## Left to the builder
Sheet vs full-screen form on very small phones, icons, date picker style (native), how Undo is presented (the app's toast with an action), file layout.

## Answers to the builder check (my calls, 21 Dec)
- **Writes:** the apps write straight to Firestore through the existing repos (`RepoAmalan.swift`, `RepoAmalan.kt`), exactly as the web does; the Firestore SDK's offline cache applies as it does for logging today. Delete follows the web's order (logs, then habit) with no extra retry: an interrupted delete leaves the same orphan logs the web would, harmless because nothing reads logs without the habit.
- **Hijri:** both apps already have the shared Hijri maths (`ios/Teras/Sources/Teras/Amalan/Hijri.swift`, `android/.../amalan/Hijri.kt`), fixture-tested against `lib/amalan.ts`. Use those; add fixture cases only for new functions.
- **Prayer times:** read the stored day for the zone from the existing waktu store (as `JejakModel` already does for Hijri, `Bekas.kongsi.waktu.hari`). Times and the "now" tag show for any chosen day whose times are stored, else the card shows without times. The "belum masuk" guard applies only on today, as on the web.
- **Zikir undo:** mirror the web (`page.tsx` ~1335-1345): the list lives on the habit document (`item`), ticks live per day in the logs; removal snapshots the list and today's ticks for that item and Undo restores exactly those. When the toast ends or the screen closes, the removal stands.
- **Defaults:** `adalahLalai` already exists on both apps (Teras `Nilai.swift`, Android `Nilai.kt`), matching the web. Use it for the delete rule; pinning is by position (i ≤ 2 up disabled), as on the web.
- **Strings:** the web files are the source of truth; check for clashes with existing `jejak_*` keys and reuse where the text is identical.
- **Fixtures:** extend `scripts/fixtur-natif.ts` as for `amalan.json`; native tests read the JSON from their test resources as the existing fixture tests do.
