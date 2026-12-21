# Phase 3B: Jejak Ibadah "Ringkasan" in the native apps

Date: 21 Dec 2026. Status: approved by owner ("go, copy the website").

## Intent
The owner wants the iOS and Android apps to do everything the web app does before the store launch. After 3A the apps' Ringkasan tab holds only "Amalan saya". 3B adds the "Pencapaian" section that sits above it on the web, so a user can see their progress over a week, month or year, and tap any past day to fix it. Before 3B the apps cannot reach records older than 30 days.

## Goals
Copy the web's Ringkasan section (app/amalan/page.tsx, roughly lines 727-850, and app/amalan/GridAmalan.tsx) into both apps, in behaviour, wording and look:

1. **Heading and period switch.**
   - The heading is "Pencapaian" / its EN text.
   - A pill switch offers Minggu / Bulan / Tahun (`t.paparan`). The default is **Bulan**.
   - Switching period resets the offset to 0.
2. **Period navigation.**
   - ‹ and › buttons sit around the range title.
   - ‹ is disabled once `dari <= awalRekod`, the earliest `mula` of any habit.
   - › is disabled at offset 0.
   - The title comes from `tajukJulat`:
     - year: "2026";
     - month: "Disember 2026";
     - week: "15 Dis – 21 Dis", using the short month names and an en dash between the dates. This en dash is a range, not an em dash; keep it exactly as the web has it.
   - Weeks start on Monday (`julat`).
3. **Stat tiles** (`dl` grid). There are 2 tiles, or 3 when there is a Quran habit:
   - complete days, shown as `siap / perlu` with the "/ perlu" part at 50% opacity, colour w0;
   - % kept, colour w1. This is **not** the Overall row. It is `round(Σsiap / Σperlu × 100)`, summed over every habit row's `kira` (web `jumlah`, page.tsx ~762), or 0 when Σperlu is 0;
   - Quran baki (`bakiSebelum(quran, log, tomorrow, today)`) with `t.statBaki(unit)`, colour w4.

   Tiles use the soft palette background and palette text, as on the web.
4. **Overall row ("Keseluruhan")**, computed per day across all habits that are due that day:
   - Score = average of 1 for a complete day (penuh or qada), `kadar` for separa, and 0 otherwise.
   - A score ≥ 1 gives qada if any of the day's cells is qada, else penuh.
   - A score > 0 gives separa with that rate.
   - Otherwise the day is terlepas if it is before today, or kosong.
   - A day where no habit is due is tiada.
5. **Week and Month view.** This is one matrix (`MatriksAmalan`):
   - **Name column:**
     - a separate column to the left of the scrolling area. It is not a sticky overlay, so it needs no solid background;
     - width 128 pt/dp, the web's phone width (w-32);
     - holds the name, the colour dot for habit rows, and the bold "Keseluruhan" row;
     - each name has its small summary line under it.
   - **Day columns:**
     - scroll sideways;
     - have a header with the 1-letter weekday and the date number;
     - today's date is in primary, bold;
     - the selected day is a filled circle;
     - there is an extra gap before each Monday.
   - **Cells:** 28 px rounded squares.
   - **Opening position:** on first show and on each period change the matrix scrolls so that today sits near the right edge.
   - **Left fade:** the left edge has a 20 px fade.
   - **Tapping names:** tapping a habit name opens the habit form (edit). Non-default habits show a small "Padam" that opens the delete confirm.
6. **Year view.** Each row, Overall first, is its own block:
   - the title, which is tappable to edit, plus "Padam" for non-default habits;
   - the summary line on the right;
   - a GitHub-style year grid (the `tahun` branch of `GridAmalan` in GridAmalan.tsx, ~lines 265-285). Copy it as it is:
     - week columns, each a full Mon-Sun week, padded at the start and end;
     - 12-unit cells with 3-unit gaps;
     - a weekday label column showing Isn/Rab/Jum/Ahd only;
     - **no month labels**;
     - the selected day gets a 2-unit outline in the foreground colour, offset 2;
     - horizontal scroll.
7. **Summary line per row.**
   - It reads `t.ringkas(siap, perlu)`, or `t.belumRekod` when perlu is 0.
   - For habit rows, add " · " + `t.ringkasStreak(n)` in primary when the streak is greater than 1.
   - The streak is `berturut`:
     - it counts complete days backwards from today;
     - today does not break it;
     - days marked tiada are skipped;
     - days with no cell at all are also skipped;
     - it looks back at most 400 days, clamped to `mula`.
   - `kira` counts days up to today. Today is counted only once it is complete.
8. **Cell colours** (`kelasPetak` / `gayaPetak`). These are uniform for all rows and match the legend. Neither the matrix nor the year grid passes a habit colour, so **every row's cells use primary**, Overall included. The habit colour appears only as the dot beside its name:
   - **penuh:** primary.
   - **separa:** three tones of primary at alpha 0.3, 0.52 and 0.75, for rates below 0.34, below 0.67, and above.
   - **qada:** amaran.
   - **terlepas:** batu-300 in light mode, batu-600 in dark mode.
   - **kosong:** muted with a thin inset border.
   - **tiada:** a dashed border.
9. **Legend.** It sits under the matrix in Week and Month view only. It shows six items: lengkap, sebahagian, qada, terlepas, belum, tiada.
10. **Tap a day.**
    - Tapping a cell on or before today selects that date and switches to the Hari ini tab, scrolled to the top.
    - The Hari ini day arrows already reach back to the earliest start (3A). The 30-day strip should show or centre the selected day if it is in range. If the day is older than the strip, the strip simply has nothing selected, which is what the web does.
11. **Shared logic, fixture-tested.**
    - Move the web-only helpers into `lib/ringkasan.ts`: `julat`, `tajukJulat`, `lengkap`, `berturut`, the Overall computation (as a function), and `kira`.
    - page.tsx and GridAmalan.tsx import them from there, with no behaviour change on the web.
    - `scripts/fixtur-natif.ts` emits `ringkasan.json` cases. Ports in Teras and Android Kotlin must pass every case. Cover:
      - week across a month or year boundary;
      - month offsets including February;
      - year;
      - a streak with today incomplete;
      - a streak broken by a missed day;
      - a streak spanning tiada days;
      - Overall with mixed habits, qada and uzur;
      - `kira` with today complete and with today incomplete.

## Calls made after the builder check (not owner decisions)
- **Hijri in fixtures.** Use the same pinned Hijri (offset 0) as the existing `amalan.json` fixtures. Start the Overall, streak and kira cases from raw habit, log and uzur data, and run `nilai` first, so that uzur and a Hijri-scheduled jadual habit are both covered. On screen, use whatever Hijri the Today tab already uses. No extra loading state.
- **% kept** gets its own helper, `kadarSimpan(rows)`, in `lib/ringkasan.ts`, with fixture cases.
- **Touch targets in the matrix.** Rows stay 40 high, as on the web. The name area is 128 wide by 40 high, and its hit area extends to the 44/48 minimum vertically without changing the layout. "Padam" also gets a 44/48 minimum hit area. Cells stay 28, as the web has them.
- **Selected day** is one shared state across both tabs, as on the web. Going back to Ringkasan shows it selected in the matrix (filled circle on the date) and in the year grid (outline).
- **30-day strip.** When the selected day is inside the strip, scroll it into view. Otherwise leave the strip as it is.

## Constraints
- Every string must exist in BM and EN, with wording copied from the web's `ms`/`en`. Never use an em dash (—) in user-visible text. The en dash in a week range copies the web.
- Follow DESIGN.md, including dark mode, touch targets (cells may stay 28 px, as on the web, but row titles and buttons must be ≥44pt or ≥48dp), and the glass/card treatment.
- Data stays read-only in 3B. Nothing new is written to Firestore.
- Both apps already load every log year from each habit's `mula` up to the current year (JejakModel / JejakViewModel). That covers the year view back to `awalRekod` and the streak. Do not add a second loader.
- Both apps are built in parallel, one agent per platform. iOS is the reference if the two apps disagree, and the web is the source for content and behaviour.

## Approaches
- **Copy the web exactly (chosen).** Parity is the whole point, and the web layout already works at phone width, because the matrix scrolls sideways.
- **A phone-specific layout,** for example one card per habit with a mini calendar. Rejected: it breaks the all-three-match rule and would need the web changed to follow.

## Non-goals
- Changing the website's look or behaviour. The only web change is moving helpers into `lib/ringkasan.ts`.
- Charts beyond the web's grids, sharing or export, notifications.
- The parked 3A minors: rapid-tap staleness and the second Undo.

## Left to the builder
- Internal structure and file names, following the existing Amalan/ and amalan/ folders.
- How to scroll today into view (ScrollViewReader or LazyRow state).
- The exact cell size on very narrow screens, as long as it is no smaller than the web's.
