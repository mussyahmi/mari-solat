# Haid / Nifas Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One "Haid / Nifas" button in Jejak Ibadah marks a date range during which Solat is excused (grey, untickable, skipped by streaks), on the website, iOS and Android.

**Architecture:** A new pure module `uzur` (same names on all three clients) holds the range type and its rules. The existing scheduling rule `dijadualkan` gains an optional uzur list: a `solat` practice is *not scheduled* on an uzur day, so `nilai` yields `tiada` and every streak, percentage and grey style that already respects `tiada` follows for free. Records live in `users/{uid}/uzur/{autoId}` with a live listener per client. Parity is pinned by the existing web-generated fixture (`scripts/fixtur-natif.ts`), extended with uzur cases.

**Tech Stack:** Next.js 16 + Firestore web SDK; Swift (Teras package + SwiftUI app, Firebase iOS SDK); Kotlin + Compose (Firebase Android SDK).

**Spec:** `docs/superpowers/specs/2026-12-16-haid-nifas-design.md`

## Global Constraints

- Button label exactly **"Haid / Nifas"** (same in BM and EN). Shown only to signed-in users.
- Default lengths, inclusive: Haid **7 days** (`tamat = mula + 6`), Nifas **40 days** (`tamat = mula + 39`).
- Start date defaults to today and may only be today or earlier. End date ≥ start. Maximum length 60 days inclusive (my call, the longest nifas in the Shafi'i school; blocks year typos).
- Firestore doc: `users/{uid}/uzur/{autoId}` = `{ jenis: 'haid' | 'nifas', mula: 'YYYY-MM-DD', tamat: 'YYYY-MM-DD', dicipta: Timestamp }`. Local Gregorian dates (`Locale.ROOT` / `en_US_POSIX`). Ranges inclusive.
- Overlap: saving a range that overlaps others deletes those others (in the same batch). A record never overlaps itself (exclude its own id).
- "Tamat awal" makes today a normal, tickable day: it sets `tamat` to yesterday (`min(tamat, hariIni - 1)`); if that is before `mula`, the record is deleted. (Ruling 17 Dec: setting it to today left today grey, so prayers performed after the period ended could not be ticked.)
- Only practices with `jenis === 'solat'` are affected. Zikir, Quran and all others stay active.
- Never touch Qada data.
- Copy (BM / EN), no em dash anywhere:
  - Active button: `Haid hingga 22 Dis` / `Haid until 22 Dec` (Nifas likewise), followed by a separate pill `Tamat awal` / `End early`.
  - Sheet: title `Haid / Nifas`; options `Haid · 7 hari` / `Haid · 7 days`, `Nifas · 40 hari` / `Nifas · 40 days`; fields `Mula` / `Start`, `Tamat` / `End`; buttons `Simpan` / `Save`, `Padam rekod` / `Delete record` (editing only; my call, so a mistaken entry can be removed), `Batal` / `Cancel`.
  - Grey Solat label: `Uzur (haid)` / `Excused (haid)`; `Uzur (nifas)` / `Excused (nifas)`.
  - After-period note, shown on the first day after `tamat` (the first clean day): `Jika uzur anda tamat dalam waktu sesuatu solat, solat itu masih perlu ditunaikan.` / `If your period ended within a prayer's time, that prayer is still due.` followed by a link `Qada Solat`.
- Follow DESIGN.md: pill controls, the grey state reuses the existing "not scheduled today" dimmed style (`opacity-55` on web, its counterpart natively).
- Every new string in BM and EN on every client, following that client's existing string pattern.
- Branch `feat/haid-nifas`, cut from `feat/tab-lagi` (holds the spec commit; Lagi is unmerged). Stage paths explicitly with `git add <paths>`.

## Review Focus

1. **A range crossing the new year** (`2026-12-28` → `2027-01-03`): every day greys, including Jan days that live in a different `tahun` log doc. Pinned by fixture case `solat-uzur-rentas-tahun`.
2. **Editing a record so it still overlaps its old self:** must not delete itself. Pinned by fixture case `bertindih-diri-sendiri`.
3. **"Tamat awal" on a record that starts today or later** (started today by mistake, or edited dates): deletes rather than writing `tamat < mula`. Pinned by fixture case `tamat-awal-sebelum-mula`.
4. **A signed-in user with no Solat practice yet** (fresh account): the Solat section still shows grey with the label and the "create Solat" path is not offered on uzur days. Checked by hand in Tasks 2, 4, 6.
5. **Sign out while a listener runs:** uzur state clears with the rest of the user's data; no grey state for a signed-out visitor. Checked by hand in Tasks 2, 4, 6.

---

### Task 1: Web core, rules, and parity fixtures

**Files:**
- Create: `lib/uzur.ts`
- Modify: `lib/amalan.ts` (`dijadualkan`, `nilai`)
- Modify: `scripts/fixtur-natif.ts`
- Generated: `android/app/src/test/resources/fixtur/amalan.json`, `ios/Teras/Tests/TerasTests/Resources/fixtur/amalan.json`, and new `…/fixtur/uzur.json` in both places
- Modify: `firestore.rules`
- Modify: `lib/padamAkaun.ts`

**Interfaces:**
- Produces (`lib/uzur.ts`):
  - `type JenisUzur = 'haid' | 'nifas'`
  - `type Uzur = { id: string; jenis: JenisUzur; mula: string; tamat: string }`
  - `const PANJANG_LALAI: Record<JenisUzur, number> = { haid: 7, nifas: 40 }`
  - `const PANJANG_MAKS = 60`
  - `uzurPada(senarai: Uzur[], s: string): Uzur | undefined`
  - `tamatLalai(jenis: JenisUzur, mula: string): string`
  - `sahUzur(u: Pick<Uzur,'jenis'|'mula'|'tamat'>, hariIni: string): boolean` (mula ≤ hariIni, mula ≤ tamat, length ≤ 60, valid jenis)
  - `bertindih(senarai: Uzur[], baru: Uzur): string[]` (ids of other records with `a.mula <= baru.tamat && baru.mula <= a.tamat`, excluding `baru.id`)
  - `tamatAwal(u: Uzur, hariIni: string): Uzur | null` (null means delete)
  - `hariSelepasUzur(senarai: Uzur[], s: string): Uzur | undefined` (record whose `tamat` is the day before `s`)
- Produces (`lib/amalan.ts`): `dijadualkan(a, s, uzur: Uzur[] = [])` returns false when `a.jenis === 'solat' && uzurPada(uzur, s)`; `nilai(a, log, dari, hingga, hariIni, uzur: Uzur[] = [])` passes it through. Existing callers keep working unchanged.
- Fixture `uzur.json`: `{ hariIni, tamatLalai: [{jenis, mula, jangka}], sah: [{u, jangka}], bertindih: [{nama, sedia, baru, jangka}], tamatAwal: [{nama, u, jangka}] }` (`jangka` for `tamatAwal` is a Uzur or `null`).
- Fixture `amalan.json`: each case gains `uzur: Uzur[]` (empty for existing cases).

- [ ] **Step 1:** Write `lib/uzur.ts` with the interfaces above. Dates via `tambahHari` / string comparison, like `lib/amalan.ts`.
- [ ] **Step 2:** Add the `uzur` parameter to `dijadualkan` and `nilai` in `lib/amalan.ts`.
- [ ] **Step 3:** Extend `scripts/fixtur-natif.ts`:
  - Every `Kes` carries `uzur`. `bina` takes an optional `uzur` and passes it to `nilai`.
  - New amalan cases: `solat-uzur` (solat practice, log with some ticks, uzur `2026-11-25`→`2026-11-30`, window Nov; uzur days must come out `tiada` even where the log has ticks), `solat-uzur-rentas-tahun` (uzur `2026-12-28`→`2027-01-03`, window `2026-12-20`→`2027-01-10`, `HARI_INI` unchanged so January is future), `zikir-tak-terjejas` (zikir practice, same uzur as `solat-uzur`, petak unchanged from no-uzur).
  - Write `uzur.json` to both fixture folders with at least these cases: `tamatLalai` haid `2026-12-16`→`2026-12-22`, nifas `2026-12-16`→`2027-01-24`; `sah`: tamat < mula false, mula after hariIni false, 61 days false, 60 days true; `bertindih`: `tiada-tindih`, `tindih-separa`, `bertindih-diri-sendiri` (baru has same id as the only sedia, jangka `[]`), `dua-ditindih`; `tamatAwal`: `tamat-awal-biasa` (cuts tamat to hariIni - 1), `tamat-awal-sebelum-mula` (mula = hariIni, null), `tamat-awal-sudah-tamat` (tamat before hariIni stays as is).
- [ ] **Step 4:** Run `npx tsx scripts/fixtur-natif.ts`. Expected: it prints the case counts for both files, and `git diff --stat` shows the four fixture files.
- [ ] **Step 5:** `firestore.rules`: replace the `users/{userId}/{document=**}` match with `match /users/{userId}/{koleksi}/{document=**}` allowing owner read/write when `koleksi != 'uzur'`, and add `match /users/{userId}/uzur/{id}`: owner read and delete; owner create/update only if `keys().hasOnly(['jenis','mula','tamat','dicipta'])`, `jenis in ['haid','nifas']`, `mula` and `tamat` are strings matching `^[0-9]{4}-[0-9]{2}-[0-9]{2}$`, `tamat >= mula`, `dicipta is timestamp`. Comment in BM like the rest of the file.
- [ ] **Step 6:** `lib/padamAkaun.ts`: add `${u}/uzur/{id}` for every uzur doc, before the qada paths; update the order comment.
- [ ] **Step 7:** `npm run lint` (no new errors in touched files; 11 pre-existing errors elsewhere are known) and `npm run build` pass.
- [ ] **Step 8:** Commit: `git add lib/uzur.ts lib/amalan.ts lib/padamAkaun.ts scripts/fixtur-natif.ts firestore.rules android/app/src/test/resources/fixtur ios/Teras/Tests/TerasTests/Resources/fixtur` then `git commit -m "feat(web): teras uzur, peraturan dan fixtur pariti"`.

### Task 2: Web UI

**Files:**
- Create: `components/useUzur.ts` (live listener + save/end/delete)
- Create: `components/ButangUzur.tsx` (pill + sheet using the existing shadcn `Dialog`)
- Modify: `app/amalan/page.tsx`, `components/SenaraiSolat.tsx`, `components/StatusHariIni.tsx`

**Interfaces:**
- Consumes: Task 1 `lib/uzur.ts`, `dijadualkan(..., uzur)`, `nilai(..., uzur)`.
- Produces: `useUzur(): { senarai: Uzur[]; simpan(u: Omit<Uzur,'id'> & { id?: string }): Promise<void>; tamatkan(u: Uzur): Promise<void>; padam(id: string): Promise<void> }`. `simpan` writes the record and deletes `bertindih(...)` ids in one `writeBatch`, setting `dicipta: serverTimestamp()` on create only. Empty list when signed out.

- [ ] **Step 1:** `useUzur` with `onSnapshot(collection(db,'users',uid,'uzur'))`, same shape as `useAmalanHariIni`.
- [ ] **Step 2:** `ButangUzur`: when no active record today (`uzurPada(senarai, hariIni)`), one pill "Haid / Nifas" opening the sheet for a new record (jenis haid, mula today, tamat `tamatLalai`). Switching jenis resets tamat to `tamatLalai` unless the user edited it. Date inputs: `<input type="date">` with `max` = today for mula. Simpan disabled unless `sahUzur`. When active: pill with `Haid hingga 22 Dis` (opens the sheet in edit mode, with Padam rekod) and a second pill `Tamat awal` (calls `tamatkan`). Date format uses `lib/bahasa.ts` short month names.
- [ ] **Step 3:** `app/amalan/page.tsx`: call `useUzur`; pass `uzur` into every `dijadualkan` and `nilai` call (so the Overview streaks, percentages and day strip skip uzur days). Place `ButangUzur` beside the Solat section heading on the Hari ini tab (signed-in only). On an uzur `dipilih` day, find the solat practice from `senarai` (not `perluHariIni`), and render the Solat section dimmed (`opacity-55`) with `SenaraiSolat` in a new `uzur` mode; never pass `ciptaSolat` on an uzur day. When `hariSelepasUzur(senarai, dipilih)` exists, show the after-period note under the Solat section with a `Link` to `/qada-solat`.
- [ ] **Step 4:** `SenaraiSolat`: new optional prop `uzur?: JenisUzur`. When set, rows can't be ticked (buttons disabled, `aria-disabled`) and the header shows the grey label `Uzur (haid)` / `Excused (haid)`.
- [ ] **Step 5:** `StatusHariIni`: use `useUzur`; on an uzur day the five prayer badges render grey (no done state, no "current prayer" highlight) with the same label.
- [ ] **Step 6:** Run `npm run dev`, sign in, and check by hand: create Haid today (Solat greys, Zikir still tickable, home status greys); Tamat awal (Solat back and tickable today, after-period note shows); a fresh account with no Solat practice (Review Focus 4); sign out (Review Focus 5). `npm run lint` and `npm run build` pass.
- [ ] **Step 7:** Commit: `git add components/useUzur.ts components/ButangUzur.tsx app/amalan/page.tsx components/SenaraiSolat.tsx components/StatusHariIni.tsx` then `git commit -m "feat(web): butang Haid / Nifas di Jejak Ibadah"`.

### Task 3: iOS core (Teras)

**Files:**
- Create: `ios/Teras/Sources/Teras/Amalan/Uzur.swift`
- Modify: `ios/Teras/Sources/Teras/Amalan/Nilai.swift`
- Create: `ios/Teras/Tests/TerasTests/UzurTest.swift`
- Modify: `ios/Teras/Tests/TerasTests/NilaiParitiTest.swift`
- Modify: `ios/Teras/Sources/Teras/Akaun/LaluanPadam.swift`, `ios/Teras/Tests/TerasTests/LaluanPadamTest.swift`

**Interfaces:**
- Produces: `public struct Uzur: Equatable, Sendable { id, jenis: String, mula: String, tamat: String }` and public funcs with the Task 1 names and semantics: `uzurPada(_:_:)`, `tamatLalai(_:_:)`, `sahUzur(_:hariIni:)`, `bertindih(_:_:)`, `tamatAwal(_:hariIni:) -> Uzur?`, `hariSelepasUzur(_:_:)`, constants `PANJANG_LALAI`, `PANJANG_MAKS`. `dijadualkan(_ a:, _ s:, _ hijri:, uzur: [Uzur] = [])`, `nilai(..., hijri:, uzur: [Uzur] = [])`. `laluanPadam` gains `uzurIds: [String]`, placed before `qada/counts`.

- [ ] **Step 1:** `UzurTest.testSemuaKesFixturSamaDenganWeb` reads `uzur.json` via `Fixtur.data` and asserts every case. `NilaiParitiTest` reads each case's `uzur` and passes it to `nilai`. `LaluanPadamTest` expects the uzur paths before `qada/counts`.
- [ ] **Step 2:** Run `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test`. Expected: FAIL (Uzur not defined).
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Same command. Expected: all tests PASS.
- [ ] **Step 5:** Commit `ios/Teras` paths: `feat(ios): teras uzur`.

### Task 4: iOS UI

**Files:**
- Create: `ios/MariSolat/Amalan/RepoUzur.swift`, `ios/MariSolat/Amalan/ButangUzur.swift`
- Modify: `ios/MariSolat/Amalan/JejakSkrin.swift` (and `KadAmalan.swift` if the Solat card lives there), `ios/MariSolat/HariIni/HariIniModel.swift` + its status view, `ios/MariSolat/Akaun/PadamAkaun.swift`, the app's BM/EN string table

**Interfaces:**
- Consumes: Task 3.
- Produces: `RepoUzur.senarai(uid:) -> AsyncThrowingStream<[Uzur], Error>` (snapshot listener, like `RepoAmalan.amalan`), `simpan`, `tamatkan`, `padam` with the same batch rule as web `useUzur`.

- [ ] **Step 1:** Behaviour identical to Task 2 Steps 2 to 5: sheet with a segmented Haid / Nifas picker, two `DatePicker`s (mula capped at today), Simpan disabled unless `sahUzur`; active state shows two pills; the Solat card dims with the label and can't be ticked; the last-day note links to the Qada tab; the Hari ini status badges grey. Pass `uzur` to every `dijadualkan` / `nilai` call.
- [ ] **Step 2:** `PadamAkaun.swift` lists uzur doc ids and passes them to `laluanPadam`.
- [ ] **Step 3:** Build: `cd ios && xcodegen && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' build`. Expected: BUILD SUCCEEDED. Run on the simulator and check Review Focus 4 and 5.
- [ ] **Step 4:** Commit iOS app paths: `feat(ios): butang Haid / Nifas`.

### Task 5: Android core

**Files:**
- Create: `android/app/src/main/java/app/marisolat/amalan/Uzur.kt`
- Modify: `android/app/src/main/java/app/marisolat/amalan/Nilai.kt`
- Create: `android/app/src/test/java/app/marisolat/amalan/UzurTest.kt`
- Modify: `android/app/src/test/java/app/marisolat/amalan/NilaiParitiTest.kt`
- Modify: `android/app/src/main/java/app/marisolat/akaun/PadamAkaun.kt`, `android/app/src/test/java/app/marisolat/akaun/PadamAkaunTest.kt`

**Interfaces:**
- Produces: `data class Uzur(val id: String, val jenis: String, val mula: String, val tamat: String)` and top-level funcs with the Task 1 names and semantics (`tamatAwal` returns `Uzur?`). `dijadualkan(a, s, hijri, uzur: List<Uzur> = emptyList())`, `nilai(..., hijri, uzur = emptyList())`. The delete path builder gains `uzurIds`, placed before `qada/counts`.

- [ ] **Step 1:** Tests mirror Task 3 Step 1, reading the same fixtures.
- [ ] **Step 2:** `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest`. Expected: FAIL (unresolved Uzur).
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Same command. Expected: PASS.
- [ ] **Step 5:** Commit android core paths: `feat(android): teras uzur`.

### Task 6: Android UI

**Files:**
- Modify: `android/app/src/main/java/app/marisolat/amalan/RepoAmalan.kt` (or create `RepoUzur.kt` beside it), `JejakViewModel.kt`, `JejakSkrin.kt`, `KadAmalan.kt`
- Create: `android/app/src/main/java/app/marisolat/amalan/ButangUzur.kt`
- Modify: `android/app/src/main/java/app/marisolat/hariini/HariIniViewModel.kt`, `HariIniSkrin.kt`, the delete-account caller of `PadamAkaun.kt`, `res/values/strings.xml` and `res/values-en` (or the app's existing BM/EN pattern)

**Interfaces:**
- Consumes: Task 5.
- Produces: a `Flow<List<Uzur>>` from a snapshot listener, plus `simpan`, `tamatkan`, `padam` with the web batch rule.

- [ ] **Step 1:** Behaviour identical to Task 4 Step 1 (Material 3 date pickers, mula capped at today). Pass `uzur` to every `dijadualkan` / `nilai` call.
- [ ] **Step 2:** The delete-account flow lists uzur ids.
- [ ] **Step 3:** `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest assembleRelease`. Expected: success. Install on the emulator and check Review Focus 4 and 5.
- [ ] **Step 4:** Commit android app paths: `feat(android): butang Haid / Nifas`.

### Task 7: Cross-device check (controller)

- [ ] **Step 1:** With one test account: create Haid on the web, see it appear live on iOS and Android; Tamat awal on Android, see the web update. Confirm Firestore rules reject a write with `tamat < mula` (deploy rules only when the owner says "ship").
- [ ] **Step 2:** Hand over to the owner for testing on both phones.
