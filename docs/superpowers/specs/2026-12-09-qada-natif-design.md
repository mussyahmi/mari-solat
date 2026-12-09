# Qada Solat in the native apps: design

Date: 9 Dec 2026. Status: draft for owner approval.

## Intent

The Android and iPhone apps should do everything the website does, natively (owner's standing goal: the apps "tally with the web app version"). Qada Solat is the biggest piece still missing: today both apps open the website page (`/qada-solat`) in an in-app browser, from the account sheet's Qada row and from the Today page's "More on the website" list. Logging qada is a daily habit, so it should be one tap away and feel like the rest of the app.

Success: a signed-in user can do their daily qada logging and check the challenge entirely in the app. The numbers always match what the website shows for the same account, because both read and write the same Firestore documents.

## Goals

- A new **Qada** tab in both apps with the website's two tabs: **Record** and **Challenge** (chat was removed on 8 Dec 2026 and is not coming back).
- Behaviour identical to the website: same documents, same fields, same streak, logging, undo and estimate rules, same strings (BM and EN).
- Signed-out state: a sign-in card that uses the app's existing Google sign-in.

## Non-goals

- Chat, reports, mutes (removed everywhere).
- Changing the website's Qada behaviour or data shape. The port follows the website; any rule change is a separate decision for all three.
- A missed-prayers calculator (the website has none; users type their balance).
- Push reminders for qada.
- Offline-first sync design beyond what the Firestore SDK cache gives for free.

## Anti-goals (would be a failure even if it works)

- The app and the website disagreeing about the same account's balance, streak or today's log (for example because the app writes a field differently or merges where the website overwrites).
- The app writing fields the website does not know, or dropping fields the website relies on.
- A Qada screen that looks like a different app: it must follow DESIGN.md (warm character, cards, per-prayer colours from the prayer palette, pill controls, glass bars, iOS as the reference look).
- Any user-visible em dash.

## Constraints

- Three clients must match; iOS is the reference look; Android follows iOS (memory: mudah alih menang; DESIGN.md parity rules). Read DESIGN.md before any UI work.
- Every string in BM and EN. Reuse the website's wording from `app/qada-solat/page.tsx` (`ms`/`en` objects) verbatim unless it mentions the web.
- Page and tab changes are instant (DESIGN.md §9). No entrance animations; numbers appear, they don't count up.
- Destructive actions use an Undo rather than a confirm, except where undo is impossible (DESIGN.md).
- No server code: Firebase billing (Blaze) has lapsed, so no Cloud Functions. Clients talk to Firestore directly under the existing `firestore.rules` (no rule changes needed).
- Firestore rules: `users/{uid}/**` owner only; `challenge/{YYYY-MM}/participants/{uid}` readable by any signed-in user, writable by the owner only.

## Approaches considered

1. **Native port, shared logic, same Firestore documents (chosen).** Port the website's rules into each app's pure logic layer (iOS: `ios/Teras` Swift package; Android: plain Kotlin functions with JUnit tests), UI in SwiftUI and Compose. Same pattern as Reminders and the nickname picker. Data stays in sync with the website automatically.
2. Website page embedded in the tab (WebView). Rejected: not native, and the website's Google sign-in is separate from the app's, so users would sign in twice.
3. Server-side logic (Cloud Functions). Rejected: Blaze lapsed; the website does not use one either.

## Decided

- **Placement (owner, 9 Dec 2026):** Qada is its own tab, between Ibadah Tracker and Qibla: `Today · Ibadah Tracker · Qada · Qibla · Settings`. Icon: outline/filled pair matching the website's Qada tab icon as closely as each platform's symbol set allows.
- The account sheet's Qada row switches to the Qada tab (closing the sheet) instead of opening the website.
- `qada-solat` is removed from the Today page's "More on the website" list on both apps.
- Scope is Record + Challenge only (owner, 8 Dec 2026).

## Data contract (must match the website exactly)

Source of truth: `app/qada-solat/page.tsx` and `lib/qada.ts`. The port must reproduce these; when this document and that code disagree, the code wins and the builder notes the difference.

`users/{uid}/qada/counts`, written as a **full overwrite** (`setDoc` without merge), with exactly these fields:

| Field | Type | Notes |
|---|---|---|
| `subuh`, `zohor`, `asar`, `maghrib`, `isyak` | number | remaining balance per prayer, ≥ 0 |
| `dailyRate` | number | daily pace, ≥ 1, default 1 |
| `initialTotal` | number | never set by the website (stays 0); preserve whatever is stored |
| `streak` | number | |
| `lastLogDate` | string `YYYY-MM-DD` (device local date) or `''` | |
| `lastUpdatedPrayer` | string or null | a prayer key, or a comma-joined list of keys logged at once |
| `lastUpdatedAt` | ISO string or `''` | |
| `todayLog` | map of the 5 prayers → number | today's cumulative log |
| `preLogCounts` | map of the 5 prayers or null | balance before today's first log, for Undo |

`challenge/{monthKey}/participants/{uid}`, full overwrite: `uid, alias, streak, longestStreak, activeDays, totalQada, lastLogDate, qadaDone`. (`muteCount`/`mutedUntil` are no longer written.) Month key: the website's `monthKey()` (see `lib/qada.ts`); both apps already have the equivalent in their nickname code (`kunciBulanCabaran`). Undo may delete the participant doc (when it did not exist before today's first log).

The alias (nickname) comes from the existing native account/nickname code (`users/{uid}.alias`); if a signed-in user has none, create one exactly as the website does (random alias, up to 20 tries for a free one, write `users/{uid}` and `aliases/{alias}`). Both apps already have `cariSamaranBebas`-style helpers; reuse them.

## Behaviour (port of the website)

**Load (on sign-in or when the tab opens):** read `qada/counts`. Streak is alive only if `lastLogDate` is in the current month and at most 2 days ago; otherwise show 0, and if the stored streak was > 0, write it back as 0 (full overwrite, as the website does). `todayLog` and `preLogCounts` apply only when `lastLogDate` is today. Read this month's participant doc for the Challenge tab.

**Balance card:** total remaining (sum of 5), daily pace stepper (−/+, minimum 1, saved immediately), streak, and "done in" from `estimateCompletion(total, rate)` (days under 30, months under 365, else years and months; "Tomorrow" for 1 day; plus the finish date). Port it as a pure function with tests.

**Today's qada (Record tab), shown when total > 0 or something was logged today:** "n / pace today" with a progress bar and the "target reached" note; one row per prayer that has a balance (or was logged today) with **+1**, and **−** plus today's count when above 0. Each tap writes immediately (`qadaSatu` → `confirmLog`): today's log is cumulative and replaces earlier logs the same day; balances drop by the logged amounts capped at each balance; streak +1 on the first log of the day (continues if same month and ≤ 2 days since last, else 1); the participant doc changes by the difference from the previous log and its monthly fields reset in a new month; `qadaDone` when the remaining balance reaches 0 and `initialTotal` > 0. Show the website's success toast ("n qada cleared") on the platform's snackbar/toast.

**Undo log:** restores `preLogCounts` (or current counts), streak − 1 (min 0), clears `lastLogDate` and `preLogCounts`, and restores or deletes the participant doc **only if** the pre-log participant state is known in this session (same as the website: it is held in memory, not stored).

**Balance by prayer:** read-only list with an **Edit balance** button; editable straight away when total is 0 and nothing was logged today. Edit mode: −/+ per prayer and tap-to-type number entry; **Done** leaves edit mode. Each change saves immediately and sets `lastUpdatedPrayer`/`lastUpdatedAt`. Footer: "Updated <prayer>, <date time>".

**Challenge tab:** "This month" tiles (current streak, longest streak, qada done, active days) or the "not joined" note; "Together": a month picker from 2026-04 to now (max 24 months) and three totals (participants, total qada, total active days) over participants with `activeDays` > 0, with loading and empty states; no names, no ranking. The static info cards the website shows (Why this challenge, How it's counted, Nickname), same text.

**Signed out:** the website's sign-in card (prayer chips, title, blurb, privacy note) with the app's existing Google sign-in. Nothing else works signed out.

**Header:** title plus the nickname pill; tapping it opens the existing native nickname picker sheet.

**Errors:** load and save failures show the website's error strings in the platform's toast/snackbar; never silent.

**Loading:** a skeleton that matches the signed-in layout block for block (owner rule, 6 Dec 2026).

## Testing

- Pure-logic unit tests on both platforms for: estimate, streak-alive check, `confirmLog` arithmetic (first log, second log same day, cap at balance, zero balance), challenge update (new month reset, same day, gap ≤ 2 vs > 2, longest streak), undo (with and without known pre-challenge), month options list.
- Same test cases on both platforms (copy the table of inputs and expected outputs).
- Manual cross-check on both phones with one account: log on the phone, confirm the website shows the same balance, streak and challenge numbers, and vice versa.
- Simulator/emulator screenshots of Record, Challenge, edit mode and signed-out for a visual parity check against the website and between the apps.

## Calls made while writing this (check these)

- The pre-log challenge state for Undo is kept in memory for the app session (it survives switching tabs, not an app restart), matching the website, which loses it on a page reload.
- Creating a missing alias reuses each app's existing free-alias helper and its retry count, rather than copying the website's 20 tries.

## Left to the builder

- File layout, state holders (ViewModel / @Observable), and how listeners are wired, following each app's existing patterns (Reminders, account/nickname code).
- Exact tab icon symbols per platform.
- Whether to read with a snapshot listener or one-shot reads (the website uses one-shot reads; either is fine if writes are full overwrites as above).
- Skeleton details, within the "matches block for block" rule.
