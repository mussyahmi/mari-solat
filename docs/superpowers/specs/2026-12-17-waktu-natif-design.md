# Time pages in the apps (parity phase 2B)

**Status:** approved by the owner, 17 Dec 2026. iOS and Android, plus one website fix.

## Why
The apps open Kategori Waktu (`/kategori-solat`) and Satu Pertiga Malam (`/satu-pertiga-malam`) as website pages, from the Lagi tab and from the two chips in the Today sky card. Parity with the web means native screens that show the same answers as the website at the same moment.

## What
1. **Kategori Waktu screen** (iOS, Android), matching `app/kategori-solat/page.tsx` at phone width:
   - In prayer time: the tinted current-category card (dot + "Now in {prayer} time", category icon chip, big category name, "Changes to {next} in" or "{prayer} time ends in" + live countdown); four tiles (Prayer, Begins, Ends, This category); the five-segment bar sized by real duration with the "now" knob and start/end times; the list of five categories (icon chip, name, "Now" pill on the active one, time range, description).
   - Outside prayer time: the "Now / Outside prayer time" card with "{prayer} time begins at" + time pill, then the list of five without ranges.
   - Colours and icons as the web: `WARNA_KATEGORI` fadhilat 2, ikhtiar 1, jawaz 5, karahah 4, tahrim 3; icons Sparkles, Star, CircleCheck, Hourglass, Ban (nearest SF Symbols / Material icons). Prayer colours from the existing `WARNA_WAKTU` equivalent.
2. **Satu Pertiga Malam screen** (iOS, Android), matching `app/satu-pertiga-malam/page.tsx`:
   - The night-themed countdown card (w6→w1 gradient, moon chip, "Begins in / Ends in / Has passed", the range pill, hours/minutes/seconds countdown, the status sentence, the Maghrib-to-Subuh bar with the last third filled, the now knob, and "Last third begins {time}").
   - "How it is calculated": the intro, the four worked steps with tonight's real numbers and coloured number chips (`WARNA_LANGKAH` 5, 0, 1, 3), "Why not midnight?" with tonight's true midpoint, "Why this time is mentioned", and the source note.
   - Same night selection as the web: before today's Subuh, the night is yesterday's Maghrib to today's Subuh; otherwise today's Maghrib to tomorrow's Subuh. Use the real stored day times (yesterday's Maghrib, not today's minus 24 hours).
   - *My call:* one shared `sepertigaMalam` per app with this logic, used by both this screen and the Today sky-card chip, so the two never disagree.
   - *My call:* when yesterday's or tomorrow's stored day is missing, fall back to today's times for that day, as the web does (`lib/kategori.ts`); the error card is only for no data at all. The fixture covers this case.
3. **States:** no zone chosen shows the web's guide card with a button that opens the app's Settings; no prayer data (offline with nothing stored) shows the web's error card. Both screens read prayer times already stored on the phone, as the Today screen does, and tick every second.
4. **Navigation:** the Lagi items Kategori and Satu pertiga malam, and the two Today sky-card chips, open the native screens. No "opens website" hint on them.
5. **Text:** each app keeps the strings in its own string files, BM and EN, copied from the two web pages; same key names on iOS and Android. No em dash in any user-visible text.
6. **Website fix:** when the last third has ended, the countdown shows "—". Replace it with the same hours/minutes/seconds countdown at zero, greyed out. Nothing else on the website changes.
7. **Parity tests:** `scripts/fixtur-natif.ts` writes a fixture of sample days and moments (in prayer time in each category, outside prayer time, before and after midnight, Isyak across midnight) with the web's answers: current prayer range, category, category ranges, and the last-third range. iOS Teras and Android unit tests check their logic gives the same answers.

## Approaches
- **Strings in each app, logic checked by shared fixtures (chosen).** These pages are live numbers and short labels like the Today screen, which already works this way; the fixtures keep the answers identical.
- One shared text file as in 2A: the worked steps embed live times, so it would need fill-in templates in every app for about 25 short lines.

## Non-goals
No new content, no change to the website's look beyond the dash fix, no change to how categories are calculated.

## Left to the builder
Exact SF Symbol / Material icon picks, file layout, and whether a loading placeholder is needed at all (if one is shown, it must match the finished layout, per DESIGN.md). Time format follows the app's existing time formatter, as on the Today screen.
