# Tasbih and Nafas Istighfar in the apps (parity phase 2C)

**Status:** approved by the owner, 21 Dec 2026. iOS and Android, plus one invisible website refactor.

## Why
The apps open Tasbih (`/tasbih`) and Nafas Istighfar (`/istighfar`) as website pages from the Lagi tab, and the Today screen has no Istighfar card although the website's home page does. Parity with the web means native screens that behave like these two pages, and the same card on Today.

## What
1. **Tasbih screen** (iOS, Android), matching `app/tasbih/page.tsx` at phone width:
   - Title "Tasbih" and the lede.
   - Horizontally scrolling pill row of the 8 presets; each preset's colour is `palet(index)` (the existing six-colour palette by position); the active pill uses that colour's soft fill and text colour; others are plain cards with muted text; each pill starts with a coloured dot. "Bebas" shows as "Bebas"/"Free".
   - The Arabic phrase (Amiri, right-to-left, large) above the ring, or "Kiraan bebas"/"Free count" for the free preset.
   - The big round tap target: white card disc, faint track ring in the preset colour, progress arc (only when the preset has a target) from 12 o'clock, the count in big display numerals (smaller at 100+ and 1000+), and below it the count in Arabic-Indic digits in the preset colour (hidden at 0). Tap = +1. A small press-scale and a count pop, and a soft glow on completing a round.
   - Subtract (disabled at 0) and Reset pills. Reset needs a second tap within 2.5 s: the armed state reads "Kosongkan kiraan?"/"Reset count?" with a check icon and the warning soft colour; the confirmed reset sets count and rounds of the active preset to 0 and shows the "Kiraan dikosongkan"/"Count cleared" toast.
   - Reaching the target: count returns to 0, rounds +1, toast "Tasbih lengkap, Alhamdulillah" with "{name} · pusingan {n}".
   - Three tiles: Target, Remaining, Rounds (`-` when no target), coloured `palet(index + 0/2/4)`.
   - "Kiraan tersimpan"/"Saved counts": a card listing every preset with a count or rounds above 0; tapping one switches to it; shows count, "/ target", and "{n} pusingan".
   - State (active preset, counts, rounds per preset) is saved on the phone and restored on reopen. It is separate from the website's browser storage.
   - *My call:* haptics. A light tick on every +1 and a stronger success haptic on completing a round. Subtract and reset give no haptic.
2. **Nafas Istighfar screen** (iOS, Android), matching `app/istighfar/page.tsx`:
   - Title and lede; the Length pill toggle (30 sec / 1 min, default 1 min), which keeps its space but is hidden once a session starts.
   - Breathing circle in w2: a soft halo plus the solid gradient ball; rhythm 4 s in, 6 s out; scale `0.55 + 0.45 * (1 - cos(pi * k)) / 2` where k rises 0→1 during the in-breath and falls 1→0 during the out-breath; scale 0.72 when ready or done; the halo is `min(scale + 0.12, 1)`.
   - Inside the circle: running/paused shows "Tarik nafas" or "Hembus · Astaghfirullah", the Arabic phrase during the out-breath, and "{n} saat" remaining; done shows "Selesai. Alhamdulillah."; ready shows the Arabic phrase.
   - One dot per breath (3 for 30 s, 6 for 1 min), filled as breaths complete (all filled when done); the line under it reads the ready hint, "{n} / {j} istighfar", or the done note; the meaning line in italics while not ready.
   - Buttons: Start (ready), Pause + Stop (running), Resume + Stop (paused), Again (done). Stop returns to ready.
   - Time is measured from the real clock (elapsed before pause plus time since resume), not counted per frame.
   - *My call:* the screen stays awake while a session is running or paused, and stops doing so when it ends or the screen closes.
3. **Istighfar card on Today** (iOS, Android), matching `components/KadIstighfar.tsx` and its section on `app/page.tsx`: a section heading with the w2 Wind icon chip and "Nafas Istighfar", then the card (w2→w6 soft gradient, breathing ball on the real 4/6 rhythm, the Arabic phrase, the rhythm line and meaning) with "30 saat" (white pill, w2 text) and "1 minit" (w2 pill, white text) buttons that open the Istighfar screen with that length chosen. Shown only on today's view, in the same place and under the same condition as the web (before the Reminders section).
4. **Navigation:** the Lagi items Tasbih and Nafas Istighfar open the native screens with no "opens website" hint. Back returns to where the user came from (Lagi, or Today with the Today label, as in 2B).
5. **Shared preset list:** move the web's `PRESETS` into `lib/tasbih.ts` (id, name, arabic, target), have the page import it, and have `scripts/fixtur-natif.ts` write it as `tasbih.json` into `ios/MariSolat/Resources/` and `android/app/src/main/assets/`, checked by `--semak`, as `ilmu.json` is. Nothing visible on the website changes.
6. **Text:** every other string goes in each app's string files, BM and EN, copied from the web pages; same key names on iOS and Android. No em dash in user-visible text.
7. **Tests:** each app unit-tests its counter rules (increment, completion resets and adds a round, subtract floors at 0, reset clears only the active preset, free preset never completes, restore from saved state) and the breathing maths (phase, completed breaths, scale at sample instants), and checks that `tasbih.json` loads with 8 presets.

## Approaches
- **Shared preset list plus per-app strings (chosen).** The presets carry Arabic text and targets that must never drift, so they come from one file, as in 2A. The rest is short UI copy, kept in string files like 2B.
- Everything hard-coded in each app: simplest, but the Arabic and targets could quietly diverge from the web.

## Non-goals
No sync of counts between devices or with the website, no new presets, no sound, no change to the website's look.

## Left to the builder
Icon picks, the exact animation curves for the press and glow (short and subtle, per DESIGN.md motion rules), file layout, and the storage mechanism for Tasbih state (UserDefaults / DataStore or SharedPreferences).
