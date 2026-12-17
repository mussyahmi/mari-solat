# Haid / Nifas in Jejak Ibadah

**Status:** for owner approval, 16 Dec 2026. Applies to the website, iOS and Android together, following the parity rule.

## Why
Women don't pray during haid or nifas. Without a way to record this, Jejak Ibadah treats those days as missed prayers: Solat shows as not done and streaks break. The owner wants one button that marks the period, so the Solat practice goes grey and doesn't need updating.

## What
1. **Button** in Jejak Ibadah, next to the Solat card (Hari ini view): **"Haid / Nifas"**. It is shown only to signed-in users, because the data lives in their account.
2. **Tapping it opens a small sheet:**
   - Choose **Haid** (default 7 days) or **Nifas** (default 40 days, since nifas is commonly up to 40 days).
   - Start date: default today; can be set back to an earlier day.
   - End date: default start plus the default length; editable.
   - **Simpan / Save.** Strings come in BM and EN, with no em dash.
3. **While a period is active:**
   - The button reads **"Haid hingga 22 Dis · Tamat awal"** (or Nifas). Tapping it lets the user end the period today or edit the dates.
   - On every day inside the range, on all three clients:
     - The **Solat card** turns grey with the label "Uzur (haid)" / "Uzur (nifas)" and can't be ticked.
     - The prayer badges in **Status hari ini** on Hari ini turn grey the same way.
     - Those days are **excused, not missed**: Solat streaks and percentages, including Overview where it exists, skip them.
   - Zikir, Quran and other practices stay active (**my call**: many women keep doing them).
4. **After-period note:** on the first day after the range, a quiet line: "If your period ended within a prayer's time, that prayer is still due." It links to Qada Solat. The app does not work out qada automatically (owner-agreed: the fiqh edge cases are too detailed to get right).
5. **Never adds to the Qada balance.**
6. **Privacy:** stored only under the user's own account, never shared, and deleted with the account (add it to the delete-account lists on all three clients).

## Data (Firestore)
- `users/{uid}/uzur/{autoId}`: `{ jenis: 'haid' | 'nifas', mula: 'YYYY-MM-DD', tamat: 'YYYY-MM-DD', dicipta: Timestamp }`, using local dates (Gregorian, `Locale.ROOT`).
- Ranges are inclusive. "Tamat awal" sets `tamat` to yesterday, so today is a normal day and prayers performed after the period ends can be ticked (changed 17 Dec during build). Overlapping ranges are not allowed: saving one that overlaps replaces the overlapping one.
- Rules: owner read/write only, same as `users/{uid}/amalan`. Fields are validated.
- Live updates use the same listener style as the rest of Jejak, so a change on one device shows on the others.

## Non-goals
- Azan and reminders keep ringing during uzur (**my call**: not asked for, and some women still want the time).
- Cycle prediction, symptoms, or anything beyond the date range.
- Automatic qada for the edge cases.

## Approaches
- **One button with a Haid / Nifas choice (chosen).** One place to tap, with the right default length for each.
- **Two separate buttons.** More clutter for a choice made rarely.
- **A practice of its own.** It would look like something to tick, which is the opposite of the goal.

## Left to the builder
- The look follows DESIGN.md: a pill button, and the grey state reuses the existing "not scheduled today" dimmed style where it exists.
- Where streak and percentage code lives on each client. Excuse the range everywhere Solat is scored.
