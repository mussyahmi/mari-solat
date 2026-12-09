# Native Qada Solat Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A native Qada tab (Record + Challenge) in the Android and iPhone apps that reads and writes the same Firestore documents as the website's `/qada-solat`.

**Architecture:** The website's rules (`app/qada-solat/page.tsx`, `lib/qada.ts`) are ported as pure functions with identical names and identical test tables on both platforms: Swift in the `ios/Teras` package, Kotlin in `app.marisolat.qada`. A thin Firestore store per platform loads, applies those functions and writes full documents. SwiftUI and Compose screens render the store. Qada becomes a fifth tab.

**Tech Stack:** SwiftUI + FirebaseFirestore (iOS 17+, Teras Swift package, XCTest); Kotlin + Jetpack Compose + Firebase Firestore KTX (JUnit).

**Spec:** `docs/superpowers/specs/2026-12-09-qada-natif-design.md` (read it first; its Data contract and Behaviour sections are binding).

## Global Constraints

- Firestore documents and field names exactly as the spec's Data contract; both docs are written as a full overwrite (no merge). Never write `muteCount`/`mutedUntil`.
- Behaviour matches the website code; when the spec and `app/qada-solat/page.tsx` disagree, the website code wins and the difference is noted in the task report.
- Every user-visible string in BM and EN, copied from the website's `ms`/`en` objects in `app/qada-solat/page.tsx` unless it mentions the web. No em dash (—) in any user-visible text.
- Read `DESIGN.md` before UI work. iOS is the reference look; Android matches it. Tab and page changes are instant; no entrance animations; numbers appear without counting up.
- Tab order on both apps: `Today · Ibadah Tracker · Qada · Qibla · Settings`.
- Dates: `hariIni` is the device's local date `YYYY-MM-DD`, recomputed at every action (never cached from load). Month key for writes is the local month (`kunciBulanTempatan` / the Android equivalent); `CHALLENGE_START` is 2026-04.
- No Firestore rule changes; no server code.
- Commit after each task with a short Malay message (house style, e.g. `feat(ios): ...`), ending with the repo's `Co-Authored-By` line. Never push.

## Review Focus

1. **Logged on the website, then opened the app the same day.** The app must show the website's latest balance and today's log, so the store reloads the counts doc every time the Qada tab appears and when the signed-in uid changes (Tasks 3 and 5).
2. **Midnight passes with the app open.** The next tap must treat it as a new day (new streak step, fresh today's log), so `hariIni` comes from the clock at each action. Pinned by the `logQada` "next day" test case (Tasks 1 and 2).
3. **Month boundary.** Last log 30 Nov, first log 1 Dec: the streak restarts at 1 and the challenge's monthly fields reset. Pinned by test cases D and Ch4 (Tasks 1 and 2).
4. **Typed balance is empty, negative or not a number.** It becomes 0, never crashes or saves a negative. Pinned by the `ubahKira` clamp test (Tasks 1 and 2).
5. **Signing out, or switching to another Google account, while on the Qada tab.** The previous account's numbers must never show or be written under the new uid; the store clears its state on uid change and discards in-flight results for a stale uid (Tasks 3 and 5).

---

## Shared test table (used verbatim by Tasks 1 and 2)

Notation: counts are listed as `subuh,zohor,asar,maghrib,isyak`. Unless stated, `hariIni = "2026-12-09"`, `kini = "2026-12-09T13:00:00.000Z"`, `kadar = 1`, `jumlahAwal = 0`, `logHariIni = 0,0,0,0,0`, `sebelumLog = nil`.

**hariAntara:** `("", "2026-12-09") = 999`; `("2026-12-07", "2026-12-09") = 2`; `("2026-11-30", "2026-12-01") = 1`.

**muatRekod (load):**
- L1: `logTerakhir "2026-12-07"`, streak 3 → streak 3, `tulisSemula false`.
- L2: `logTerakhir "2026-12-06"`, streak 3 → streak 0, `tulisSemula true`.
- L3: `logTerakhir "2026-12-06"`, streak 0 → streak 0, `tulisSemula false`.
- L4: `logTerakhir "2026-11-30"`, streak 4, `hariIni "2026-12-01"` → streak 0, `tulisSemula true`.
- L5: `logTerakhir "2026-12-08"`, `logHariIni 2,0,0,0,0`, `sebelumLog 5,0,0,0,0` → both reset to zeros / nil (not today).
- L6: `logTerakhir "2026-12-09"`, `logHariIni 2,0,0,0,0`, `sebelumLog 5,0,0,0,0` → both kept.

**logQada (confirmLog):**
- A (first log today): kira `10,0,0,0,0`, streak 3, `logTerakhir "2026-12-08"`, input `1,0,0,0,0` → kira `9,0,0,0,0`, logHariIni `1,0,0,0,0`, sebelumLog `10,0,0,0,0`, streak 4, `logTerakhir "2026-12-09"`, `solatDikemaskini "subuh"`, `masaDikemaskini kini`, dikurang 1, deltaCabaran 1, patutKemaskiniCabaran true, logPertamaHariIni true.
- B (second tap, same day, from A's result): input `2,0,0,0,0` → kira `8,0,0,0,0`, logHariIni `2,0,0,0,0`, sebelumLog still `10,0,0,0,0`, streak 4, dikurang 2, deltaCabaran 1, patutKemaskiniCabaran true, logPertamaHariIni false.
- C (gap of 3 days): kira `5,0,0,0,0`, streak 5, `logTerakhir "2026-12-06"`, input `1,0,0,0,0` → streak 1.
- D (new month): kira `5,0,0,0,0`, streak 7, `logTerakhir "2026-11-30"`, `hariIni "2026-12-01"`, input `1,0,0,0,0` → streak 1.
- E (cap at balance): kira `1,0,0,0,0`, input `3,0,0,0,0` → kira `0,0,0,0,0`, dikurang 1, deltaCabaran 1.
- F (zero balance, nothing typed): kira all 0, `logTerakhir "2026-12-08"`, streak 2, input all 0 → streak 3, `logTerakhir "2026-12-09"`, dikurang 0, deltaCabaran 0, patutKemaskiniCabaran true, `solatDikemaskini` unchanged.
- G (undo one tap, from B's result): input `1,0,0,0,0` → kira `9,0,0,0,0`, deltaCabaran -1.
- H (two prayers at once): kira `3,2,0,0,0`, input `1,1,0,0,0` → `solatDikemaskini "subuh, zohor"`.
- N (next day while open, from A's result with `hariIni "2026-12-10"`): input `1,0,0,0,0` → kira `8,0,0,0,0`, sebelumLog `9,0,0,0,0`, streak 5, logPertamaHariIni true.

**qadaSatu:** from a record with kira `0,0,0,0,0` and nothing logged, `(subuh, +1)` → nil. From A's result: `(subuh, +1)` → input `2,0,0,0,0`; `(subuh, -1)` → input `0,0,0,0,0`; `(zohor, -1)` → nil. With kira `0,0,0,0,0`, logHariIni `2,0,0,0,0` today: `(subuh, +1)` → nil (max is 0 + 2).

**kemaskiniCabaran** (uid `"u1"`, alias `"Helang Sabar"`, `bulan "2026-12"`):
- Ch1: no doc, delta 1, kiraBaru `9,0,0,0,0` → streak 1, longestStreak 1, activeDays 1, totalQada 1, lastLogDate "2026-12-09", qadaDone false.
- Ch2: doc `{streak 2, longest 5, active 3, total 10, lastLogDate "2026-12-08"}`, delta 2 → streak 3, longest 5, active 4, total 12.
- Ch3: doc `{streak 3, longest 5, active 4, total 12, lastLogDate "2026-12-09"}`, delta -1 → streak 3, active 4, total 11.
- Ch4: doc `{streak 9, longest 9, active 20, total 50, lastLogDate "2026-11-30"}`, `hariIni "2026-12-01"`, delta 2 → streak 1, longest 1, active 1, total 2.
- Ch5: doc `{streak 4, longest 4, active 6, total 9, lastLogDate "2026-12-05"}`, delta 1 → streak 1, longest 4, active 7, total 10.
- Ch6: jumlahAwal 5, kiraBaru all 0 → qadaDone true; jumlahAwal 0, kiraBaru all 0 → qadaDone false.

**batalLog (undo):** kira `8,0,0,0,0`, sebelumLog `10,0,0,0,0`, streak 4, `logTerakhir "2026-12-09"`, logHariIni `2,0,0,0,0` → kira `10,0,0,0,0`, streak 3, `logTerakhir ""`, sebelumLog nil, logHariIni unchanged. Without sebelumLog: kira unchanged. Streak 0 stays 0.

**ubahKira / ubahKadar:** `ubahKira(subuh, -3)` → subuh 0, `solatDikemaskini "subuh"`, `masaDikemaskini kini`. `ubahKadar(-1)` from 1 → 1; `ubahKadar(+1)` from 1 → 2.

**anggaranSiap** (labels and units copied from `LABEL_SIAP`/`UNIT_SIAP` in `lib/qada.ts`, asserted in BM): `(0,1)` → nil; `(1,1)` → label = BM `esok`, nilai 1; `(10,1)` → nilai 10, unit = BM `hari(10)`; `(60,1)` → nilai 2, label = BM `bulan(2)`; `(65,1)` → label = BM `bulanHari(2,5)`; `(400,1)` → the years-and-months branch exactly as `estimateCompletion` computes it (13 months → 1 year 1 month); `tarikh` = kini + ceil(total/rate) days.

**pilihanBulan:** kini 2026-12-09 → `["2026-12","2026-11",…,"2026-04"]` (9 items); kini 2026-04-15 → `["2026-04"]`; kini 2029-01-01 → 24 items, first `"2029-01"`.

**jumlahBersama:** participants with activeDays `[3, 0, 2]`, totalQada `[10, 5, 4]` → peserta 2, qada 14, hari 5.

**Rekod map round trip:** `peta()` produces exactly the keys `subuh, zohor, asar, maghrib, isyak, dailyRate, initialTotal, streak, lastLogDate, lastUpdatedPrayer, lastUpdatedAt, todayLog, preLogCounts` (with `lastUpdatedPrayer` / `preLogCounts` as null values when nil); parsing an empty map gives kadar 1 and everything else 0 / "" / nil; parsing a map with a non-number count gives 0.

---

### Task 1: Qada logic in Teras (iOS)

**Files:**
- Create: `ios/Teras/Sources/Teras/Qada/Qada.swift`
- Test: `ios/Teras/Tests/TerasTests/QadaTest.swift`

**Interfaces:**
- Consumes: `kunciBulanTempatan(_:kalendar:)` from `Teras/Akaun/Samaran.swift`.
- Produces (all `public`):
  - `enum SolatQada: String, CaseIterable { case subuh, zohor, asar, maghrib, isyak }`
  - `struct KiraQada: Equatable, Sendable { var subuh, zohor, asar, maghrib, isyak: Int; subscript(SolatQada) -> Int; var jumlah: Int; static let kosong }`
  - `struct RekodQada: Equatable, Sendable { var kira: KiraQada; var kadarHarian: Int; var jumlahAwal: Int; var streak: Int; var logTerakhir: String; var solatDikemaskini: String?; var masaDikemaskini: String; var logHariIni: KiraQada; var sebelumLog: KiraQada?; init(peta: [String: Any]); func peta() -> [String: Any]; static let baharu }`
  - `struct PesertaCabaran: Equatable, Sendable { uid, alias: String; streak, longestStreak, activeDays, totalQada: Int; lastLogDate: String; qadaDone: Bool; init(peta:); func peta() -> [String: Any] }`
  - `struct HasilLog: Equatable { rekod: RekodQada; dikurang: Int; deltaCabaran: Int; patutKemaskiniCabaran: Bool; logPertamaHariIni: Bool }`
  - `struct Anggaran: Equatable { label: String; nilai: Int; unit: String; tarikh: Date }`
  - `func tarikhTempatan(_ d: Date, kalendar: Calendar = .current) -> String` (`YYYY-MM-DD`)
  - `func hariAntara(_ a: String, _ b: String) -> Int`
  - `func muatRekod(_ r: RekodQada, hariIni: String) -> (rekod: RekodQada, tulisSemula: Bool)`
  - `func logQada(_ r: RekodQada, input: KiraQada, hariIni: String, kini: String) -> HasilLog`
  - `func qadaSatu(_ r: RekodQada, solat: SolatQada, delta: Int, hariIni: String) -> KiraQada?`
  - `func kemaskiniCabaran(_ ada: PesertaCabaran?, uid: String, alias: String, delta: Int, kiraBaru: KiraQada, jumlahAwal: Int, hariIni: String, bulan: String) -> PesertaCabaran`
  - `func batalLog(_ r: RekodQada) -> RekodQada`
  - `func ubahKira(_ r: RekodQada, solat: SolatQada, nilai: Int, kini: String) -> RekodQada`
  - `func ubahKadar(_ r: RekodQada, delta: Int) -> RekodQada`
  - `func anggaranSiap(jumlah: Int, kadar: Int, bahasa: String, kini: Date) -> Anggaran?` (`bahasa` is `"ms"` or `"en"`)
  - `func pilihanBulan(kini: Date, kalendar: Calendar = .current) -> [String]`
  - `func jumlahBersama(_ p: [PesertaCabaran]) -> (peserta: Int, qada: Int, hari: Int)`

- [ ] **Step 1: Write the failing tests** in `QadaTest.swift`: one XCTest method per group of the Shared test table (`testHariAntara`, `testMuatRekod`, `testLogQada` covering A–H and N, `testQadaSatu`, `testKemaskiniCabaran` Ch1–Ch6, `testBatalLog`, `testUbahKiraKadar`, `testAnggaranSiap`, `testPilihanBulan`, `testJumlahBersama`, `testPetaRekod`), with the table's exact values.
- [ ] **Step 2: Run and confirm they fail.** `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test --filter QadaTest` → FAIL (symbols not defined).
- [ ] **Step 3: Implement** the Interfaces in `Qada.swift` as a direct port of `confirmLog`, `qadaSatu`, `undoToday`, `updateChallengeOnLog`, the load block, `estimateCompletion`, `monthOptions`, and the `bersama` reduce in `app/qada-solat/page.tsx` / `lib/qada.ts`. `sameMonth` compares `logTerakhir`'s `YYYY-MM` prefix with `hariIni`'s. `solatDikemaskini` for several prayers is the keys joined by `", "` in `SolatQada.allCases` order. `peta()` uses the exact Firestore keys.
- [ ] **Step 4: Run and confirm they pass.** Same command → all QadaTest tests pass; then `swift test` → the whole suite passes (172 existing + new).
- [ ] **Step 5: Commit.** `git add ios/Teras && git commit -m "feat(teras): logik Qada Solat (port web) dengan ujian"`

### Task 2: Qada logic in Kotlin (Android)

**Files:**
- Create: `android/app/src/main/java/app/marisolat/qada/Qada.kt`
- Test: `android/app/src/test/java/app/marisolat/qada/QadaTest.kt`

**Interfaces:**
- Consumes: nothing new (month key: `kunciBulanIni(LocalDate)` from `akaun/Samaran.kt` or an equivalent local formatter).
- Produces: the same API as Task 1 in Kotlin form, same names: `enum class SolatQada(val kunci: String)`, `data class KiraQada(subuh, zohor, asar, maghrib, isyak: Int)` with `operator fun get(SolatQada)`, `val jumlah`, `KOSONG`; `data class RekodQada(...)` with `companion fun dariPeta(Map<String, Any?>): RekodQada` and `fun peta(): Map<String, Any?>`; `data class PesertaCabaran(...)` with `dariPeta`/`peta`; `data class HasilLog(...)`; `data class Anggaran(label: String, nilai: Int, unit: String, tarikh: LocalDate)`; top-level `tarikhTempatan(LocalDate): String`, `hariAntara`, `muatRekod(r, hariIni): Pair<RekodQada, Boolean>`, `logQada`, `qadaSatu`, `kemaskiniCabaran`, `batalLog`, `ubahKira`, `ubahKadar`, `anggaranSiap(jumlah, kadar, bahasa, hariIni: LocalDate)`, `pilihanBulan(hariIni: LocalDate): List<String>`, `jumlahBersama(List<PesertaCabaran>): Triple<Int, Int, Int>`.

- [ ] **Step 1: Write the failing tests** in `QadaTest.kt`: the same groups and values as Task 1's Step 1, from the Shared test table.
- [ ] **Step 2: Run and confirm they fail.** `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest --tests 'app.marisolat.qada.*'` → compilation failure.
- [ ] **Step 3: Implement** `Qada.kt` as the same port as Task 1, Step 3.
- [ ] **Step 4: Run and confirm they pass.** Same command → pass; then `./gradlew -q testDebugUnitTest` → whole suite passes.
- [ ] **Step 5: Commit.** `git add android/app/src && git commit -m "feat(android): logik Qada Solat (port web) dengan ujian"`

### Task 3: iOS Qada store (Firestore)

**Files:**
- Create: `ios/MariSolat/Qada/StorQada.swift`

**Interfaces:**
- Consumes: Task 1's API; `Akaun` (current user, sign-in) from `ios/MariSolat/Akaun/Akaun.swift`; `bacaSamaran(db:uid:)`, `calonSamaranBebas(db:)` from `ios/MariSolat/Akaun/SimpanSamaran.swift`; `ProfilAkaun` (to refresh its Qada balance after saves).
- Produces: `@MainActor @Observable final class StorQada` with `rekod: RekodQada`, `cabaranSaya: PesertaCabaran?`, `bersama: (peserta: Int, qada: Int, hari: Int)?`, `bulanBersama: String`, `samaran: String`, `memuat: Bool`, `memuatBersama: Bool`, `menyimpan: Bool`, `ralat: String?` (a Localizable key for the toast), `berjaya: String?` (formatted success text); methods `muat(uid: String) async`, `kosongkan()`, `qadaSatu(_ s: SolatQada, delta: Int) async`, `batal() async`, `ubahKira(_ s: SolatQada, nilai: Int) async`, `ubahKadar(_ delta: Int) async`, `muatBersama(bulan: String) async`.

- [ ] **Step 1: Implement `muat(uid:)`**: ensure the alias exactly as the spec says (existing helper; write `users/{uid}` alias with merge and `aliases/{alias}` `{uid}` only when missing); `getDocument` of `users/{uid}/qada/counts` (missing → `RekodQada.baharu`, no write); `muatRekod` with `tarikhTempatan(Date())`; when `tulisSemula`, `setData(rekod.peta())` without merge; read `challenge/{kunciBulanTempatan(Date())}/participants/{uid}`. Results are dropped if the signed-in uid changed meanwhile (Review Focus 5). Errors set `ralat` to the website's load-failure string key.
- [ ] **Step 2: Implement the write paths** as the website does: `qadaSatu` ignores calls while `menyimpan`; builds input with Task 1 `qadaSatu`, runs `logQada` with the clock's `hariIni` and ISO `kini`, remembers the pre-log participant state in memory when `logPertamaHariIni` (a value that distinguishes "unknown" from "no doc"), saves the full counts doc, then when `patutKemaskiniCabaran` reads the participant doc and writes `kemaskiniCabaran(...)`; sets `berjaya` to the website's "n qada cleared" text when `dikurang > 0`. `batal()` writes `batalLog` and restores or deletes the participant doc only when the pre-log state is known, then forgets it. `ubahKira`/`ubahKadar` save the full doc. After any save, refresh `ProfilAkaun`'s balance.
- [ ] **Step 3: Implement `muatBersama(bulan:)`**: `getDocuments` of `challenge/{bulan}/participants` → `jumlahBersama`; failure sets `ralat` to the website's leaderboard-failure key.
- [ ] **Step 4: Build.** `cd ios && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' -derivedDataPath build build 2>&1 | grep -E "error:|BUILD (SUCC|FAIL)"` → `** BUILD SUCCEEDED **` (run `xcodegen` first if the project needs the new folder).
- [ ] **Step 5: Commit.** `git commit -m "feat(ios): stor Qada Solat (Firestore)"`

### Task 4: iOS Qada tab UI and navigation

**Files:**
- Create: `ios/MariSolat/Qada/QadaSkrin.swift` (signed-out card, header, balance card, Record/Challenge pill, skeleton), `ios/MariSolat/Qada/RekodQadaTab.swift`, `ios/MariSolat/Qada/CabaranQadaTab.swift`
- Modify: `ios/MariSolat/UI/Kerangka.swift` (add `TabUtama.qada` between `.jejak` and `.kiblat`, label key `tab_qada`, icon `square.grid.2x2`; account sheet `onQada` closes the sheet and selects `.qada`; own `StorQada` instance passed via environment), `ios/MariSolat/HariIni/HariIniSkrin.swift:57` (remove the `qada-solat` link), `ios/MariSolat/Resources/{ms,en}.lproj/Localizable.strings` (new `qada_*` keys and `tab_qada` = "Qada" in both)
- Test: `ios/MariSolatUITests/LawatanSkrin.swift` (add a Qada tab screenshot visit)

**Interfaces:**
- Consumes: Task 3's `StorQada`; existing `Akaun` sign-in; the existing nickname picker sheet (as opened from the account sheet); `SkrolTab`, `Kad`, the prayer colours used by Today's prayer grid; the platform toast used by Ibadah Tracker.

- [ ] **Step 1: Build the screens** section by section as the spec's Behaviour lists them, with the website's strings and DESIGN.md styling: signed-out card with the app's Google sign-in; header with the nickname pill opening the picker; balance card (total, pace stepper, streak, "done in" from `anggaranSiap`); Record tab (today's qada with progress, +1 / − rows, Undo log, balance by prayer with Edit balance / tap-to-type / Done, "Updated …" footer); Challenge tab (this month tiles or not-joined note, Together with month picker from `pilihanBulan` and three totals with loading and empty states, three info cards); skeleton matching the signed-in layout. `StorQada.muat` runs on tab appear and on uid change; `kosongkan` on sign-out. Show `ralat` / `berjaya` as toasts.
- [ ] **Step 2: Wire navigation and strings** as listed in Files. Re-tapping the Qada tab scrolls to the top (same `SkrolTab(keAtas:)` mechanism Today uses is acceptable but not required).
- [ ] **Step 3: Build and run the screenshot visit.** `xcodebuild test -scheme LawatanSkrin -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' -derivedDataPath build -only-testing:MariSolatUITests/LawatanSkrin` → passes; export the Qada screenshot (signed out on the simulator) and check it against DESIGN.md and the website's signed-out card.
- [ ] **Step 4: Commit.** `git commit -m "feat(ios): tab Qada Solat (Rekod dan Cabaran)"`

### Task 5: Android Qada store (Firestore)

**Files:**
- Create: `android/app/src/main/java/app/marisolat/qada/QadaViewModel.kt`

**Interfaces:**
- Consumes: Task 2's API; `Akaun` (`akaun/Akaun.kt`); `samaranSemasa(uid)` / `samaranBebas()` from `akaun/Samaran.kt`; `StorSamaran.muatQada()` to refresh the account sheet's balance.
- Produces: `class QadaViewModel : ViewModel` exposing `StateFlow<KeadaanQada>` where `data class KeadaanQada(rekod: RekodQada, cabaranSaya: PesertaCabaran?, bersama: Triple<Int,Int,Int>?, bulanBersama: String, samaran: String, memuat: Boolean, memuatBersama: Boolean, menyimpan: Boolean)` and a `SharedFlow<String>` of toast messages; functions `muat(uid: String)`, `kosongkan()`, `qadaSatu(s: SolatQada, delta: Int)`, `batal()`, `ubahKira(s: SolatQada, nilai: Int)`, `ubahKadar(delta: Int)`, `muatBersama(bulan: String)`.

- [ ] **Step 1–3: Implement** the same three behaviours as Task 3 Steps 1–3 (same documents, same order of writes, same stale-uid guard, same in-memory pre-log participant state, same toasts from the website's strings via `R.string`).
- [ ] **Step 4: Build.** `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest assembleDebug` → no errors.
- [ ] **Step 5: Commit.** `git commit -m "feat(android): ViewModel Qada Solat (Firestore)"`

### Task 6: Android Qada tab UI and navigation

**Files:**
- Create: `android/app/src/main/java/app/marisolat/qada/QadaSkrin.kt`, `qada/RekodQadaTab.kt`, `qada/CabaranQadaTab.kt`
- Modify: `android/app/src/main/java/app/marisolat/ui/Kerangka.kt` (enum `Tab`: add `QADA("qada", R.string.tab_qada, Icons.Outlined.GridView, Icons.Filled.GridView)` between `JEJAK` and `KIBLAT` and its `composable`; `onQada` at line ~362 closes the sheet and navigates to the Qada tab instead of opening the website), `hariini/HariIniSkrin.kt:186` (remove the `qada-solat` link), `res/values/strings.xml` and `res/values-en/strings.xml` (same keys as Task 4, BM in `values`, EN in `values-en`)

**Interfaces:**
- Consumes: Task 5's `QadaViewModel`; existing Google sign-in in `Akaun`; `LembaranSamaran` (nickname picker); the glass bar/snackbar (`LocalSnackKaca`), `LocalKeadaanKepala` scroll registration as other tabs do.

- [ ] **Step 1: Build the screens** matching Task 4's iOS screens element for element (iOS is the reference).
- [ ] **Step 2: Wire navigation and strings.** Bottom bar order `Today · Ibadah Tracker · Qada · Qibla · Settings`; tab switches stay instant (the NavHost already has no transitions).
- [ ] **Step 3: Build, install and screenshot.** `./gradlew -q assembleRelease`, `adb install -r app/build/outputs/apk/release/app-release.apk`, launch `my.marisolat/app.marisolat.MainActivity`, open the Qada tab, `adb exec-out screencap -p > <scratchpad>/qada-android.png`, compare with the iOS screenshot from Task 4. Message the KiraPoket session (`kirapoket-5f`) before and after using the phone; leave it in dark mode.
- [ ] **Step 4: Commit.** `git commit -m "feat(android): tab Qada Solat (Rekod dan Cabaran)"`

### Task 7: Cross-platform check with the owner

- [ ] **Step 1:** Install the iOS Release build on the iPhone (`xcrun devicectl device install app …`, see the project memory for the command) and the Android build on the Infinix, after messaging `kirapoket-5f`.
- [ ] **Step 2:** With the owner's account: log one qada on the iPhone → the website and Android show the same balance, today's count and streak; undo on Android → the website and iPhone agree; edit a balance on the website → both apps show it after reopening the tab; check the Challenge tab's This month tiles match the website.
- [ ] **Step 3:** Record any mismatch as a bug against the task that owns it, fix, and repeat Step 2.
