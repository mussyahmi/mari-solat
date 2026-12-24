# Auto qada from the Ibadah Tracker: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Unticked prayers from settled days go into Qada Solat by themselves (behind a switch), and come out again when ticked, on web, iOS and Android.

**Architecture:** One pure **reconcile** function compares "what should be in Qada" (settled, on/after the switch-on date, unticked, not Haid/Nifas) with "what the app has added" (a ledger), and returns what to add and what to remove. Every platform runs it inside one Firestore transaction on load and after any Solat log or Haid/Nifas change. The web version is the source of truth; `scripts/fixtur-natif.ts` writes its answers as fixtures that the iOS and Android ports must reproduce.

**Tech Stack:** Next.js 16 + Firebase JS SDK (web); SwiftUI + Teras Swift package (iOS); Kotlin + Compose (Android); Firestore.

**Spec:** `docs/superpowers/specs/2026-12-24-qada-automatik-design.md`

## Global Constraints

- Switch off by default; when off, nothing is added or removed.
- Forward only from the switch-on date `mula`; never backfill before it, nor before the Solat habit's own `mula`.
- A day D is settled once the next day's Subuh time has begun; if that time is unknown, at 06:30 local (MYT) on D+1.
- Haid / Nifas days are never added; a record covering an already-added day removes it.
- Never remove a prayer the app did not add; never let a count or `initialTotal` go below 0.
- All writes to `users/{uid}/qada/counts` and `users/{uid}/qada/auto` happen in one Firestore transaction.
- No push or local notifications. In-app notice and toast only.
- Every string in BM and EN, no em dash, DESIGN.md voice (encourage, never shame).
- Exact copy (BM / EN):
  - Switch: "Tambah solat yang tidak ditanda ke qada secara automatik" / "Add unticked prayers to qada automatically"
  - Under it: "Bermula hari ini. Hari haid / nifas tidak dikira. Tandakan dalam Jejak Ibadah untuk mengeluarkannya semula." / "Starts today. Haid / nifas days are not counted. Tick it in the Ibadah Tracker to take it out again."
  - Notice, one prayer: "{Waktu} {hari} tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah." / "{Prayer} {day} wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker." where {hari} is "semalam" / "yesterday" for yesterday, else "pada {d} {Bul}" / "on {d} {Mon}".
  - Notice, several: "{n} solat yang tidak ditanda ditambah ke qada." / "{n} unticked prayers were added to qada."
  - Toast on removal: "{Waktu} {d} {Bul} dikeluarkan dari qada" / "{Prayer} on {d} {Mon} removed from qada", action "Buat asal" / "Undo".

## Data (fixed by this plan)

- `users/{uid}` field `qadaAuto: { hidup: boolean, mula: 'YYYY-MM-DD' }` (absent = off).
- `users/{uid}/qada/auto`: `{ ditambah: { [date]: Slot[] }, baru: { [date]: Slot[] }, diselesaikanHingga: string | null }`.
  - `ditambah`: exactly what the app added and has not taken back.
  - `baru`: added but not yet shown in the notice.
  - `diselesaikanHingga`: the last settled date at the last reconcile (informational; reconcile itself is idempotent and re-evaluates every date from `mula`).
- Firestore rules already allow both (`users/{userId}/{koleksi}/{document=**}` and `users/{userId}`): no rules change.
- `Slot` = `'subuh' | 'zohor' | 'asar' | 'maghrib' | 'isyak'`, always stored in that order.

## Review Focus

1. **Two devices reconciling at the same time** must add a prayer once: covered by the transaction (Tasks 5–7). Each integration task re-reads both documents inside the transaction.
2. **A prayer made up in Qada, then ticked late in the Tracker**, when the count is already 0: the ledger entry clears, the count stays 0 (Task 1 test `buang_kiraan_sifar`).
3. **The switch turned off and on again**: `mula` resets to that day; the old ledger is dropped, and its prayers stay in Qada as ordinary owed prayers (Task 1 test `hidup_semula`).
4. **The Solat habit deleted or recreated with a later `mula`**: nothing before the habit's `mula` is added; ledger entries before it are removed (Task 1 test `mula_solat_lewat`).
5. **The year boundary**: logs for a range spanning 31 Dec → 1 Jan come from two `tahun` documents (Task 1 test `lintas_tahun`; Tasks 5–7 load both years).

---

### Task 1: Web pure logic `lib/qadaAuto.ts`

**Files:**
- Create: `lib/qadaAuto.ts`
- Test: `scripts/uji-qada-auto.ts` (node `assert`, run with `npx tsx`; the web has no test framework)

**Interfaces:**
- Consumes: `SLOT`, `Slot` from `lib/amalan.ts`; `Uzur`, `uzurPada` from `lib/uzur.ts`; `QadaCounts` from `lib/qada.ts`.
- Produces:
  ```ts
  export type TetapanQadaAuto = { hidup: boolean; mula: string };
  export type LejarQadaAuto = { ditambah: Record<string, Slot[]>; baru: Record<string, Slot[]>; diselesaikanHingga: string | null };
  export const LEJAR_KOSONG: LejarQadaAuto;
  /** Last settled date: yesterday once today's Subuh (or 06:30 if unknown) has begun, else the day before yesterday. */
  export function selesaiHingga(hariIni: string, subuhHariIni: Date | null, kini: Date): string;
  export type Rancangan = { tambah: Record<string, Slot[]>; buang: Record<string, Slot[]>; lejar: LejarQadaAuto };
  export function rancangQadaAuto(p: {
    tetapan: TetapanQadaAuto | null; lejar: LejarQadaAuto; logSolat: Record<string, Slot[]>;
    uzur: Uzur[]; mulaSolat: string | null; hingga: string;
  }): Rancangan;
  export function terapkanKiraan(counts: QadaCounts, initialTotal: number, r: Rancangan): { counts: QadaCounts; initialTotal: number };
  export function teksNotis(baru: Record<string, Slot[]>, hariIni: string, bahasa: Bahasa): string | null;
  export function teksBuang(tarikh: string, slot: Slot, bahasa: Bahasa): string;
  ```
- Rules of `rancangQadaAuto`: off or `tetapan` null → empty plan, ledger unchanged. Otherwise for each date d from `max(tetapan.mula, mulaSolat)` to `hingga` inclusive, `sasaran(d)` = slots not in `logSolat[d]`, or `[]` if `uzurPada(uzur, d)`. Ledger dates before that start get `sasaran = []`. `tambah[d] = sasaran − ditambah[d]`, `buang[d] = ditambah[d] − sasaran`; new `ditambah[d] = sasaran` (empty dates dropped); new `baru` = old `baru` ∪ `tambah` minus `buang` (empty dropped); `diselesaikanHingga = hingga`. `mulaSolat` null (no Solat habit) → empty plan.
- `terapkanKiraan`: `counts[s] += added − removed`, floored at 0 per slot; `initialTotal` likewise floored at 0.

- [ ] **Step 1: Write the failing tests** in `scripts/uji-qada-auto.ts`, one `assert.deepStrictEqual` block each:
  - `tambah_asas`: mula `2026-12-20`, hingga `2026-12-21`, log `{ '2026-12-20': SLOT, '2026-12-21': ['subuh','zohor','maghrib','isyak'] }` → `tambah = { '2026-12-21': ['asar'] }`, `buang = {}`.
  - `tiada_ulang`: feed the ledger from `tambah_asas` back in with the same inputs → `tambah = {}`, `buang = {}`.
  - `tanda_lewat`: ledger `{ '2026-12-21': ['asar'] }`, log now all five → `buang = { '2026-12-21': ['asar'] }`, ledger `ditambah = {}`, and `baru` loses that date.
  - `uzur`: uzur `{ mula: '2026-12-21', tamat: '2026-12-27' }`, ledger `{ '2026-12-21': ['asar'] }` → `buang = { '2026-12-21': ['asar'] }`, nothing added for 21–27.
  - `belum_mula`: mula `2026-12-22`, hingga `2026-12-21` → empty plan.
  - `mati`: `tetapan.hidup = false` with an unticked day → empty plan, ledger unchanged.
  - `mula_solat_lewat`: tetapan.mula `2026-12-01`, mulaSolat `2026-12-10`, ledger `{ '2026-12-05': ['subuh'] }`, hingga `2026-12-10`, log empty → `buang = { '2026-12-05': ['subuh'] }`, `tambah = { '2026-12-10': SLOT }`.
  - `hidup_semula`: switching on again resets the ledger to `LEJAR_KOSONG` (Task 5 Step 3), so with tetapan.mula `2026-12-24`, hingga `2026-12-23` and an empty ledger → empty plan: prayers added before stay in Qada untouched.
  - `lintas_tahun`: mula `2026-12-31`, hingga `2027-01-01`, both days missing Isyak → `tambah` has both dates.
  - `buang_kiraan_sifar`: `terapkanKiraan({…subuh:0}, 0, { tambah: {}, buang: { d: ['subuh'] }, … })` → subuh 0, initialTotal 0.
  - `selesai_hingga`: hariIni `2026-12-24`, subuh 06:02 MYT; kini 05:59 → `2026-12-22`; kini 06:02 → `2026-12-23`; subuh null and kini 06:29 → `2026-12-22`, 06:30 → `2026-12-23`.
  - `teks`: one prayer yesterday → BM "Asar semalam tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah."; three prayers → "3 solat yang tidak ditanda ditambah ke qada."; `teksBuang('2026-12-22','asar','ms')` → "Asar 22 Dis dikeluarkan dari qada"; plus the EN forms from Global Constraints.

- [ ] **Step 2: Run** `npx tsx scripts/uji-qada-auto.ts`. Expected: fails (module not found).
- [ ] **Step 3: Implement** `lib/qadaAuto.ts` to the signatures and rules above. Dates are `YYYY-MM-DD` strings compared lexically; iterate with the date helpers already in `lib/qada.ts` / `lib/uzur.ts` (`tambah`). Month names from `lib/bahasa.ts`.
- [ ] **Step 4: Run** `npx tsx scripts/uji-qada-auto.ts` → prints "semua lulus"; `npx tsc --noEmit` and `npx eslint lib/qadaAuto.ts scripts/uji-qada-auto.ts` clean.
- [ ] **Step 5: Commit** `git commit -m "feat(web): logik tulen qada automatik" -- lib/qadaAuto.ts scripts/uji-qada-auto.ts`

### Task 2: Shared fixtures

**Files:**
- Modify: `scripts/fixtur-natif.ts` (add a `qada-auto.json` block next to `nama-papar.json`)

**Interfaces:**
- Consumes: everything Task 1 exports.
- Produces: `qada-auto.json` in both fixture folders, shape `{ rancang: [{ nama, masuk: {tetapan, lejar, logSolat, uzur, mulaSolat, hingga}, keluar: Rancangan }], selesai: [{ hariIni, subuh: string|null (ISO), kini: ISO, jawapan }], notis: [{ baru, hariIni, bahasa, jawapan }], buang: [{ tarikh, slot, bahasa, jawapan }], kiraan: [{ counts, initialTotal, r, jawapan }] }`.

- [ ] **Step 1:** Reuse the Task 1 test inputs as the fixture cases (import them from a shared `KES_QADA_AUTO` array exported by `scripts/uji-qada-auto.ts`, or move the array to `scripts/kes-qada-auto.ts` and import it in both), and compute every `keluar` / `jawapan` by calling the web functions.
- [ ] **Step 2: Run** `npx tsx scripts/fixtur-natif.ts && npx tsx scripts/fixtur-natif.ts --semak` → "Semua fixtur terkini." and `qada-auto.json` exists under `android/app/src/test/resources/fixtur/` and `ios/Teras/Tests/TerasTests/Resources/fixtur/`.
- [ ] **Step 3: Commit** the script and both JSON files.

### Task 3: iOS pure port (Teras)

**Files:**
- Create: `ios/Teras/Sources/Teras/Qada/QadaAuto.swift`
- Test: `ios/Teras/Tests/TerasTests/QadaAutoTest.swift`

**Interfaces:**
- Consumes: Teras's existing `Waktu` (prayer slots, raw values `subuh…isyak`), `Uzur`, `uzurPada`, date helpers.
- Produces (public): `struct TetapanQadaAuto { hidup: Bool; mula: String }`, `struct LejarQadaAuto: Codable { ditambah: [String: [String]]; baru: [String: [String]]; diselesaikanHingga: String? }`, `struct Rancangan { tambah, buang: [String: [String]]; lejar: LejarQadaAuto }`, `func selesaiHingga(hariIni: String, subuhHariIni: Date?, kini: Date) -> String`, `func rancangQadaAuto(tetapan: TetapanQadaAuto?, lejar: LejarQadaAuto, logSolat: [String: [String]], uzur: [Uzur], mulaSolat: String?, hingga: String) -> Rancangan`, `func terapkanKiraan(_ counts: [String: Int], _ initialTotal: Int, _ r: Rancangan) -> (counts: [String: Int], initialTotal: Int)`, `func teksNotis(baru:hariIni:bahasa:) -> String?`, `func teksBuang(tarikh:slot:bahasa:) -> String`. Slots are the raw strings, kept in SLOT order.

- [ ] **Step 1:** Write `QadaAutoTest` that loads `qada-auto.json` (same loader the MukaSurat/NamaPapar tests use) and asserts every case equals `keluar` / `jawapan`.
- [ ] **Step 2:** Run the Teras tests; expect compile failure.
- [ ] **Step 3:** Implement `QadaAuto.swift`. Strings via the Teras string table the other Teras text uses, or pass month names in, matching how `NamaPapar` does it.
- [ ] **Step 4:** Teras tests all pass (271 existing + new).
- [ ] **Step 5:** Commit `ios/Teras/...` paths only.

### Task 4: Android pure port

**Files:**
- Create: `android/app/src/main/java/app/marisolat/qada/QadaAuto.kt`
- Test: `android/app/src/test/java/app/marisolat/qada/QadaAutoTest.kt`

**Interfaces:**
- Produces: the same functions and data classes as Task 3 with Kotlin names (`TetapanQadaAuto`, `LejarQadaAuto`, `Rancangan`, `selesaiHingga`, `rancangQadaAuto`, `terapkanKiraan`, `teksNotis`, `teksBuang`), slots as `String`, maps as `Map<String, List<String>>`.

- [ ] **Step 1:** Write `QadaAutoTest` loading `qada-auto.json` like `MukaSuratTest` and asserting every case.
- [ ] **Step 2:** `./gradlew -q testDebugUnitTest` fails to compile.
- [ ] **Step 3:** Implement `QadaAuto.kt`.
- [ ] **Step 4:** `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest` passes.
- [ ] **Step 5:** Commit `android/...` paths only.

### Task 5: Web integration

**Files:**
- Create: `components/useQadaAuto.ts` (hook: settings, reconcile, notice)
- Create: `components/NotisQadaAuto.tsx` (the quiet notice line)
- Modify: `app/qada-solat/page.tsx` (switch + notice), `app/amalan/page.tsx` (notice; reconcile + toast after Solat writes), `components/useAmalanHariIni.ts` (reconcile after Solat writes from Home), `components/useUzur.ts` (reconcile after save / end-early / delete)

**Interfaces:**
- Consumes: Task 1.
- Produces: `useQadaAuto(): { tetapan: TetapanQadaAuto | null; tukar(hidup: boolean): Promise<void>; selaraskan(): Promise<Rancangan | null>; baru: Record<string, Slot[]>; lihat(): Promise<void> }`.

- [ ] **Step 1: `selaraskan()`** runs `runTransaction`: read `users/{uid}` (`qadaAuto`), `qada/auto`, `qada/counts`, the Solat habit (`jenis === 'solat'`) and its `tahun` docs for every year from `mula` to `hingga`, and `uzur` (already in memory from `useUzur`; pass in). Compute `hingga = selesaiHingga(todayStr(), subuh from bacaCacheWaktu(), new Date())`, call `rancangQadaAuto`, and if `tambah` or `buang` is non-empty, write `qada/auto` = `lejar` and `qada/counts` with `terapkanKiraan` applied (preserve every other field of the counts doc exactly). Returns the plan.
- [ ] **Step 2: When it runs:** on mount of Home, Tracker and Qada (once per mount, signed in, switch on), after every Solat log write on Tracker and Home, and after every Haid/Nifas change. After a Tracker/Home write, if the returned plan's `buang` is non-empty, show `toast(teksBuang(…), { action: { label: Buat asal / Undo, onClick: untick that prayer } })` (the untick write triggers reconcile again, which re-adds it).
- [ ] **Step 3: `tukar(true)`** writes `qadaAuto = { hidup: true, mula: todayStr() }` and resets `qada/auto` to `LEJAR_KOSONG` (prayers already added stay in counts as ordinary owed prayers). `tukar(false)` writes `hidup: false` only.
- [ ] **Step 4: Switch UI** on `app/qada-solat/page.tsx`: a card (DESIGN.md `kad`) under the counts with a Switch, the label and the helper line from Global Constraints. Signed-in only. Skeleton updated to include it.
- [ ] **Step 5: Notice** `NotisQadaAuto`: when `baru` is non-empty, a quiet muted line in a `-lembut` tinted row at the top of the Tracker Today tab and the Qada page, text `teksNotis(baru, …)`; rendering calls `lihat()` once, which clears `baru` in `qada/auto`.
- [ ] **Step 6: Verify** `npx tsc --noEmit`, eslint on changed files, then in the signed-in test Chrome (CDP port 9333, localhost:3005): switch on; with a Firestore admin script set yesterday's Solat log to four prayers and set `qadaAuto.mula` to yesterday; reload Tracker → notice appears and Qada count for the missing prayer +1; tick that prayer for yesterday in the Tracker → toast appears and the count returns; Undo → count +1 again. Restore the test account's data afterwards.
- [ ] **Step 7: Commit** web paths only.

### Task 6: iOS integration

**Files:**
- Create: `ios/MariSolat/Qada/StorQadaAuto.swift`
- Modify: `ios/MariSolat/Qada/QadaSkrin.swift` (switch + notice), `ios/MariSolat/Amalan/JejakModel.swift` (reconcile after Solat `ubah`; toast with Buat asal), the Home model that ticks prayers (find where `togolSolat` is used outside Jejak), `ios/MariSolat/Amalan/StorUzur.swift` (reconcile after changes), `Localizable.strings` (ms, en).

**Interfaces:**
- Consumes: Task 3, and Task 5's behaviour as the reference (same triggers, same transaction contents, same copy).

- [ ] Steps mirror Task 5 Steps 1–5 with Firestore iOS `runTransaction`; Step 6: Teras tests pass and the Release build succeeds (`generic/platform=iOS`); Step 7: commit `ios/` paths only. Device check is done by the controller.

### Task 7: Android integration

**Files:**
- Create: `android/app/src/main/java/app/marisolat/qada/RepoQadaAuto.kt`
- Modify: `qada/QadaViewModel.kt` + its screen (switch + notice), `amalan/JejakViewModel.kt` (reconcile after Solat `ubah`; snackbar/toast with Buat asal), the Home view model that ticks prayers, the Uzur store, `res/values/strings.xml` and `res/values-en/strings.xml` (or the project's existing BM/EN resource layout).

**Interfaces:**
- Consumes: Task 4, and Task 5's behaviour as the reference.

- [ ] Steps mirror Task 5 Steps 1–5 with Firestore Android `runTransaction`; Step 6: `testDebugUnitTest assembleRelease` passes; Step 7: commit `android/` paths only. Device check is done by the controller.
