# Phase 3B: Jejak Ibadah Ringkasan (native) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the web's "Pencapaian" section (period switch, navigation, stat tiles, matrix or year grids, legend, streaks, tap-to-open-day) to the Ringkasan tab of the iOS and Android apps.

**Architecture:**
1. The web-only helpers move into `lib/ringkasan.ts`, and the fixture script emits `ringkasan.json` from them.
2. Each app ports those helpers into its pure-logic layer (iOS `Teras`, Android `amalan/`) and checks them against the fixture.
3. Each app then builds the UI on the data its Jejak model already loads.
4. Task 1 runs first. After it, iOS (Tasks 2→3) and Android (Tasks 4→5) run in parallel.

**Tech Stack:** TypeScript (Next.js 16), Swift/SwiftUI (Teras SwiftPM package plus app target), Kotlin/Jetpack Compose.

**Spec:** `docs/superpowers/specs/2026-12-21-jejak-ringkasan-natif-design.md`

## Global Constraints

- Copy the web's behaviour and wording from `app/amalan/page.tsx` (~727-850) and `app/amalan/GridAmalan.tsx`. Strings come verbatim from the web's `ms`/`en` (`pencapaian`, `paparan`, `sebelum`, `selepas`, `statHariLengkap`, `statKadar`, `statBaki`, `keseluruhan`, `ringkas`, `belumRekod`, `ringkasStreak`, `legenda.*`, `padam`).
- Every string must be in BM and EN. No em dash (—) in user-visible text. The week range uses an en dash, copied from the web.
- **Default period is Bulan.** Switching period resets the offset to 0. Weeks start on Monday.
- **Stat tiles:**
  - Complete days come from the Overall row's `kira`, shown as `siap / perlu` with the "/ perlu" part at 50% opacity, in palette w0.
  - "% kept" is `kadarSimpan`, the sum over habit rows, in w1.
  - The Quran baki tile appears only when there is a Quran habit, in w4.
- **Every cell uses primary.** The habit colour appears only as the dot beside the name.
- **Cell tones:**
  - separa alpha: 0.3 when kadar < 0.34, 0.52 when kadar < 0.67, otherwise 0.75;
  - qada: amaran;
  - terlepas: batu-300 in light, batu-600 in dark;
  - kosong: muted with an inset border;
  - tiada: dashed border.
- **Matrix layout:**
  - name column 128 wide, outside the scroll area;
  - rows 40 high; cells 28;
  - 4 gap between cells, plus 8 more before each Monday;
  - header shows a 1-letter weekday and the date;
  - today's date in primary, bold; the selected day as a filled circle;
  - opens scrolled so today sits near the right edge;
  - 20 left fade.
- **Year grid:**
  - one full Mon-Sun column per week;
  - cells 12 with a 3 gap;
  - day labels Isn/Rab/Jum/Ahd only (EN Mon/Wed/Fri/Sun);
  - no month labels;
  - the selected day gets a 2 outline, offset 2.
- **Touch targets:** the name area and Padam reach ≥44pt / ≥48dp by extending the hit area, without changing the layout.
- **Read-only:** no Firestore writes in 3B.
- **Data loading:** do not add a second loader. JejakModel / JejakViewModel already load every log year from each habit's `mula`.
- **Tapping a cell on or before today** sets the shared selected day and switches to Hari ini. If that day is in the 30-day strip, the strip scrolls it into view.
- Follow DESIGN.md, including dark mode.

## Review Focus

1. **A period switch or a ‹ › press while scrolled sideways:** the matrix must re-scroll so today, or the period's end, is visible, not keep an old offset that lands on blank space. Pinned by: a UI check in Tasks 3 and 5. The `julat` fixtures cover the ranges.
2. **No habits yet, or every habit started today:** the tiles show 0 / 0 and 0%, rows say "belumRekod", and ‹ is disabled. Nothing may crash on empty arrays. Pinned by: `kadarSimpan([])` = 0 and `kira` on an empty map in Task 1, ported in 2 and 4.
3. **A user on a day of uzur (haid):** Solat on those days is tiada, so the Overall row must not show them as missed. Pinned by: the `keseluruhan` uzur case in Task 1.
4. **The year view in January or December:** padding weeks must not count, and cells outside the year render blank and untappable. Pinned by: the `julat('tahun')` fixture in Task 1, plus a check in the UI tasks that cells outside `dari...hingga` are blank.
5. **Phone timezone not MYT:** `hariIni` and every range must use MYT dates, as the rest of Jejak does. Pinned by: the ports reuse the existing MYT `hariIni`. The reviewer checks that no `Date()` / `LocalDate.now()` call without a zone is added.

---

### Task 1: Shared helpers and fixtures (web)

**Files:**
- Create: `lib/ringkasan.ts`
- Modify:
  - `app/amalan/page.tsx`: delete the local `tajukJulat`, `lengkap`, `berturut`, the inline Overall loop, `kira` and the `jumlah` reduce; import them instead.
  - `app/amalan/GridAmalan.tsx`: move `julat` and the `Paparan` type to `lib/ringkasan.ts`, and re-export them from GridAmalan for existing imports.
  - `scripts/fixtur-natif.ts`: emit `ringkasan.json` into both FOLDERs.
- Test: `npx tsx scripts/fixtur-natif.ts --semak` and `npm run build`.

**Interfaces (Produces), all exported from `lib/ringkasan.ts`:**
- `type Paparan = 'minggu' | 'bulan' | 'tahun'`
- `julat(paparan: Paparan, anjakan: number, hariIni: string): { dari: string; hingga: string }`
- `tajukJulat(paparan: Paparan, dari: string, hingga: string, bahasa: Bahasa): string`
- `lengkap(p?: Petak): boolean`
- `berturut(a: Amalan, log: LogTahun, hariIni: string, uzur: Uzur[]): number`
- `keseluruhan(petakSemua: Record<string, Petak>[], dari: string, hingga: string, hariIni: string): Record<string, Petak>`
  - The input is the `petak` maps of every habit.
  - The body is the web's loop, unchanged.
- `kira(petak: Record<string, Petak>, hariIni: string): { perlu: number; siap: number }`
- `kadarSimpan(baris: { perlu: number; siap: number }[]): number`
  - Returns `Math.round(Σsiap / Σperlu * 100)`, or 0 when Σperlu is 0.

**Steps:**
- [ ] **Step 1: Create `lib/ringkasan.ts`.** Move each helper's body there verbatim, so behaviour is identical. `tajukJulat` uses `BULAN` and `BULAN_PENDEK` from `lib/bahasa`.
- [ ] **Step 2: Rewire `page.tsx` and `GridAmalan.tsx`** to import the helpers. Run `npm run build`. It must succeed, and lint must add no new errors in these files.
- [ ] **Step 3: Add `ringkasan.json` to `fixtur-natif.ts`.** Use `HARI_INI` = '2026-12-02' as the existing cases do. The file has this shape:
  - `julat`: `[{paparan, anjakan, hariIni, dari, hingga}]`, covering:
    - minggu 0, 1 and 5, including a week that crosses a month boundary and one that crosses a year boundary (`hariIni` '2027-01-02');
    - bulan 0, 1 and 10, where one lands on February 2026;
    - tahun 0 and 1.
  - `tajuk`: `[{paparan, dari, hingga, bahasa, teks}]`, covering each period in ms and en.
  - `berturut`: `[{nama, amalan, log, uzur, hariIni, jangka}]`, covering:
    - today incomplete with yesterday complete, so the streak counts from yesterday;
    - a gap breaks the streak;
    - a jadual weekday habit, where non-scheduled days are skipped;
    - qada days count;
    - `mula` falls inside the window.
  - `keseluruhan`: `[{nama, amalan: Amalan[], log: Record<id, LogTahun>, uzur, dari, hingga, hariIni, jangka: Record<string, Petak>}]`. Each case starts from raw data and runs `nilai` per habit, then `keseluruhan`. Cover:
    - mixed sasaran + solat + zikir;
    - a qada day;
    - uzur days, with Solat tiada;
    - a day where nothing is due, giving tiada;
    - future days, giving kosong.
  - `kira`: `[{petak, hariIni, jangka}]`, covering:
    - today complete, which counts;
    - today partial, which is skipped;
    - an empty map, which gives 0/0.
  - `kadarSimpan`: `[{baris, jangka}]`, covering an empty list giving 0, and a rounding case.
  
  Write it into both FOLDERs next to `amalan.json`.
- [ ] **Step 4: Run the fixture script.** Run `npx tsx scripts/fixtur-natif.ts`, then `npx tsx scripts/fixtur-natif.ts --semak`. Expected: "Semua fixtur terkini.", exit 0.
- [ ] **Step 5: Commit.** Message: `feat: pembantu ringkasan dikongsi dan fixtur`.

### Task 2: iOS logic port (Teras)

**Files:**
- Create:
  - `ios/Teras/Sources/Teras/Amalan/Ringkasan.swift`
  - `ios/Teras/Tests/TerasTests/RingkasanTest.swift`
- Read: `NilaiParitiTest.swift` and `Fixtur.swift`, for how fixtures and the Hijri object are loaded. Use the same Hijri as `NilaiParitiTest`.

**Interfaces (Produces), all `public`:**
- `enum Paparan: String { case minggu, bulan, tahun }`
- `func julat(_ p: Paparan, anjakan: Int, hariIni: String) -> (dari: String, hingga: String)`
- `func tajukJulat(_ p: Paparan, dari: String, hingga: String, bahasa: String) -> String`
  - `bahasa` is "ms" or "en".
  - Month names must equal the web's `BULAN` and `BULAN_PENDEK`. Reuse an existing Teras table if one exists.
- `func lengkap(_ p: Petak?) -> Bool`
- `func berturut(_ a: Amalan, _ log: LogTahun, hariIni: String, hijri: Hijri, uzur: [Uzur]) -> Int`
- `func keseluruhan(_ petak: [[String: Petak]], dari: String, hingga: String, hariIni: String) -> [String: Petak]`
- `func kira(_ petak: [String: Petak], hariIni: String) -> (perlu: Int, siap: Int)`
- `func kadarSimpan(_ baris: [(perlu: Int, siap: Int)]) -> Int`

**Steps:**
- [ ] **Step 1: Write the failing tests.** Write `RingkasanTest` with one test per fixture section (`testJulat`, `testTajuk`, `testBerturut`, `testKeseluruhan`, `testKira`, `testKadarSimpan`). Each test asserts every case in `ringkasan.json` equals its `jangka`.
- [ ] **Step 2: Watch them fail.** Run `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test --filter RingkasanTest`. Expected: FAIL, because the symbols don't exist yet.
- [ ] **Step 3: Implement `Ringkasan.swift`.** Use MYT date arithmetic through the existing Teras date helpers (`tambahHari` or its equivalent).
- [ ] **Step 4: Run the full suite.** Run `swift test`. Expected: all tests pass.
- [ ] **Step 5: Commit.** Message: `feat(ios): logik ringkasan dalam Teras`.

### Task 3: iOS Pencapaian UI

**Files:**
- Create:
  - `ios/MariSolat/Amalan/Pencapaian.swift`: the section, holding the switch, navigation, tiles, legend and the year blocks.
  - `ios/MariSolat/Amalan/MatriksAmalan.swift`: the matrix.
  - `ios/MariSolat/Amalan/GridTahun.swift`: the year grid and the cell style (`warnaPetak`).
- Modify:
  - `ios/MariSolat/Amalan/JejakSkrin.swift`: insert Pencapaian above Amalan saya in the Ringkasan tab; tapping a cell sets `dipilih` and switches to Hari ini; scroll the strip to the selected day when it is in range.
  - `JejakModel.swift`, only if `dipilih` setting needs a public entry.
  - `en.lproj/Localizable.strings` and `ms.lproj/Localizable.strings`: add the keys `jejak_pencapaian`, `jejak_paparan_minggu|bulan|tahun`, `jejak_sebelum`, `jejak_selepas`, `jejak_stat_hari_lengkap`, `jejak_stat_kadar`, `jejak_stat_baki`, `jejak_keseluruhan`, `jejak_ringkas`, `jejak_belum_rekod`, `jejak_ringkas_streak` and `jejak_legenda_*`. Reuse existing keys where the same text already exists.

**Interfaces:**
- Consumes everything from Task 2, plus the model's existing `amalan`, `log`, `uzur`, `hijri`, `hariIni` and `dipilih`.

**Steps:**
- [ ] **Step 1: Build the section** so it matches the spec's Goals 1-10 and the Global Constraints. Name taps open the existing BorangAmalan in edit mode. Padam opens the existing delete confirm.
- [ ] **Step 2: Check the build.** Run `cd ios && xcodegen -q && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'generic/platform=iOS Simulator' -derivedDataPath /private/tmp/claude-501/s/394811277544/scratchpad/dd-3b build -quiet`. Expected: success. Also run `swift test`, which must still pass.
- [ ] **Step 3: Self-check against the Review Focus list.**
  - Re-scroll on a period change.
  - The empty state.
  - Blank cells outside `dari...hingga` in the year view.
  - No zone-less `Date()`.
- [ ] **Step 4: Commit.** Message: `feat(ios): Pencapaian dalam Ringkasan`. Do not commit `ios/MariSolat.xcodeproj`.

### Task 4: Android logic port

**Files:**
- Create:
  - `android/app/src/main/java/app/marisolat/amalan/Ringkasan.kt`
  - `android/app/src/test/java/app/marisolat/amalan/RingkasanTest.kt`
- Read: `NilaiParitiTest.kt`, for fixture loading and the Hijri object.

**Interfaces (Produces):**
- `enum class Paparan { MINGGU, BULAN, TAHUN }`
- `fun julat(p: Paparan, anjakan: Int, hariIni: String): Pair<String, String>`
- `fun tajukJulat(p: Paparan, dari: String, hingga: String, bahasa: String): String`
- `fun lengkap(p: Petak?): Boolean`
- `fun berturut(a: Amalan, log: LogTahun, hariIni: String, hijri: Hijri, uzur: List<Uzur>): Int`
- `fun keseluruhan(petak: List<Map<String, Petak>>, dari: String, hingga: String, hariIni: String): Map<String, Petak>`
- `data class Kiraan(val perlu: Int, val siap: Int)`
- `fun kira(petak: Map<String, Petak>, hariIni: String): Kiraan`
- `fun kadarSimpan(baris: List<Kiraan>): Int`

**Steps:**
- [ ] **Step 1: Write the failing tests.** Write `RingkasanTest` with one test per fixture section, asserting every case.
- [ ] **Step 2: Watch them fail.** Run `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest --tests '*RingkasanTest*'`. Expected: FAIL, because the code doesn't compile yet.
- [ ] **Step 3: Implement `Ringkasan.kt`.** Use `java.time.LocalDate` on ISO strings. No zone-less `now()`.
- [ ] **Step 4: Run all tests and the release build.** Run `./gradlew -q testDebugUnitTest assembleRelease`. Expected: everything passes.
- [ ] **Step 5: Commit.** Message: `feat(android): logik ringkasan`.

### Task 5: Android Pencapaian UI

**Files:**
- Create:
  - `android/app/src/main/java/app/marisolat/amalan/Pencapaian.kt`
  - `android/app/src/main/java/app/marisolat/amalan/MatriksAmalan.kt`
  - `android/app/src/main/java/app/marisolat/amalan/GridTahun.kt`
- Modify:
  - `JejakSkrin.kt`: section placement, tap-to-day, strip scroll.
  - `values/strings.xml` and `values-en/strings.xml`: use the same key names as Task 3. If `/private/tmp/claude-501/s/394811277544/scratchpad/3b-ios-ui-report.md` exists, read its key list.

**Interfaces:** consumes Task 4 and the existing JejakViewModel state.

**Steps:**
- [ ] **Step 1: Build the section** to match the spec's Goals 1-10 and the Global Constraints. Name taps open the existing habit form in edit mode. Padam opens the existing delete confirm. Use `LazyRow` or `horizontalScroll` with state, and scroll on each period change.
- [ ] **Step 2: Verify.** Run `./gradlew -q testDebugUnitTest assembleRelease`. Expected: everything passes.
- [ ] **Step 3: Self-check against the Review Focus list.** Re-scroll, empty state, blank out-of-range cells, MYT dates.
- [ ] **Step 4: Commit.** Message: `feat(android): Pencapaian dalam Ringkasan`.
