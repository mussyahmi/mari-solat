# Time pages in the apps (phase 2B) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Native Kategori Waktu and Satu Pertiga Malam screens on iOS and Android that give the web's answers, plus the web dash fix.

**Architecture:** The web's time logic (`lib/kategori.ts`) is the reference. A fixture generated from it (`waktu.json`) is checked by iOS Teras and Android unit tests against their own logic. Screens are native per platform with strings in each app's string files.

**Tech Stack:** Next.js/TS (web, tsx script), SwiftUI + Teras Swift package (iOS), Kotlin + Compose (Android).

**Spec:** docs/superpowers/specs/2026-12-17-waktu-natif-design.md

## Global Constraints
- Read DESIGN.md before any UI work; follow it.
- Every new string in BM and EN; same key names on iOS and Android; no em dash (U+2014) in user-visible text. The en dash in time ranges ("5:52 AM – 6:07 AM") stays as on the web.
- Category colours: fadhilat 2, ikhtiar 1, jawaz 5, karahah 4, tahrim 3. Step chip colours: 5, 0, 1, 3. Night card gradient w6 lembut → w1 lembut, accent w1, now-knob ring w6.
- Boundaries 15 | 15 | rest | 20 | 5 minutes (existing logic; do not change).
- Night: before today's Subuh, yesterday's Maghrib → today's Subuh; otherwise today's Maghrib → tomorrow's Subuh. Missing neighbour day: use today's times on that date.
- Time format: the app's existing formatter, as on Today.
- Never commit `.superpowers/`, `GoogleService-Info.plist`, untracked `ios/MariSolat.xcodeproj`, `android/keystore.properties`. Stage with explicit paths. Commit trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus
- Page open across a boundary (category change, Subuh, Maghrib): the screen moves to the new state within a second, no stale card.
- After midnight before Subuh: Kategori shows Isyak (from yesterday's Isyak), Satu Pertiga Malam shows the night that started yesterday. Covered by fixture cases `isyak-selepas-tengah-malam` and `malam-selepas-tengah-malam`.
- Syuruk to Zohor: "Outside prayer time" with Zohor's start. Fixture case `di-luar-waktu`.
- Neighbour day not stored (first launch, month edge): fallback times, not a crash or blank. Fixture case `tiada-jiran`.
- Last third ended while the page is open (between Subuh and the moment the page reloads): greyed zero countdown, no dash, on all three.

---

### Task 1: Web: shared night function, dash fix, parity fixture

**Files:**
- Modify: `lib/kategori.ts`, `app/satu-pertiga-malam/page.tsx`, `scripts/fixtur-natif.ts`
- Create (generated): `ios/Teras/Tests/TerasTests/Resources/fixtur/waktu.json`, `android/app/src/test/resources/fixtur/waktu.json`

**Interfaces:**
- Produces: `sepertigaMalam(waktu: WaktuSolat, kini: Date, jiran?: { semalam?: WaktuSolat; esok?: WaktuSolat }): { maghrib: Date; subuh: Date; dari: Date }` in `lib/kategori.ts` (`dari` = subuh − (subuh − maghrib)/3).
- Produces fixture `waktu.json`:
  ```json
  { "kes": [ {
      "nama": "fadhilat-zohor",
      "kini": 1765950000,
      "semalam": { "subuh": 0, "syuruk": 0, "zohor": 0, "asar": 0, "maghrib": 0, "isyak": 0 } | null,
      "hariIni": { ...same keys... },
      "esok": { ...same keys... } | null,
      "jangka": {
        "semasa": { "nama": "zohor", "mula": 0, "tamat": 0 } | null,
        "kategori": "fadhilat" | null,
        "julat": { "fadhilat": { "dari": 0, "ke": 0 }, ...five... } | null,
        "seterusnya": { "nama": "zohor", "mula": 0 } | null,
        "sepertiga": { "maghrib": 0, "subuh": 0, "dari": 0 }
  } } ] }
  ```
  All instants are epoch seconds; prayer names lowercase; timezone Asia/Kuala_Lumpur.

- [ ] **Step 1:** Add `sepertigaMalam` to `lib/kategori.ts` (same neighbour fallback as `senaraiJulat`). Make the Satu Pertiga Malam page compute maghrib/subuh/start from it; labels and layout unchanged.
- [ ] **Step 2: Dash fix.** In the `tamat` state render `<KiraTurun ms={0} aktif={false} />` greyed (`text-muted-foreground`) instead of `&mdash;`. Run `grep -n "mdash\|—" app/satu-pertiga-malam/page.tsx app/kategori-solat/page.tsx` → no user-visible hit.
- [ ] **Step 3: Fixture.** In `scripts/fixtur-natif.ts` build cases from real-looking days (three consecutive dates, distinct times per day) with `jangka` computed by `senaraiJulat`, `julatKategori`, `kategoriPada`, `sepertigaMalam`, and `seterusnya` = first range with `mula > kini`. Cases, at least: `fadhilat-zohor`, `ikhtiar-asar`, `jawaz-maghrib`, `karahah-subuh`, `tahrim-isyak`, `isyak-selepas-tengah-malam`, `di-luar-waktu` (between syuruk and zohor), `malam-sebelum` (evening before the last third), `malam-berlangsung`, `malam-selepas-tengah-malam`, `tiada-jiran` (semalam and esok null). `--semak` covers the new file.
- [ ] **Step 4:** `npx tsx scripts/fixtur-natif.ts && npx tsx scripts/fixtur-natif.ts --semak` → exits 0; `npm run lint` → no new errors; `npm run build` → passes.
- [ ] **Step 5:** Commit `feat: fungsi malam dikongsi, fixtur waktu, buang sengkang` with the web files and both `waktu.json`.

### Task 2: iOS: logic, screens, navigation

**Files:**
- Modify: `ios/Teras/Sources/Teras/Solat/Kategori.swift`, `ios/MariSolat/HariIni/HariIniSkrin.swift`, `ios/MariSolat/Lagi/LagiSkrin.swift`, both `Localizable.strings`
- Create: `ios/Teras/Tests/TerasTests/WaktuFixturTest.swift`, `ios/MariSolat/Waktu/KategoriSkrin.swift`, `ios/MariSolat/Waktu/SepertigaSkrin.swift`

**Interfaces:**
- Consumes: `waktu.json` (Task 1).
- Produces: `public struct Malam: Equatable, Sendable { maghrib, subuh, dari: Date }`; `public func sepertigaMalam(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> Malam` (replaces the old signature; Today chip uses `dari...subuh`); `public func julatSeterusnya(_ hari: WaktuHari, kini: Date, semalam: WaktuHari?, esok: WaktuHari?) -> (waktu: Waktu, mula: Date)?`. `julatSemasa` must report which prayer (add `waktu` to its result or a sibling function) and fall back like the web when neighbours are nil.

- [ ] **Step 1: Failing test** `WaktuFixturTest.testSemuaKes`: for every case, build `WaktuHari`s from the epoch fields and assert semasa (waktu, mula, tamat), kategori, all five julat, seterusnya and sepertiga equal `jangka` to the second. Run `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test --filter WaktuFixturTest` → FAIL.
- [ ] **Step 2:** Update the logic until it passes; full `swift test` green.
- [ ] **Step 3: Screens** per spec items 1–3, reading stored days the way `HariIniSkrin` does, ticking each second; guide card button opens native Settings.
- [ ] **Step 4: Navigation:** Lagi items `lagi_kategori`, `lagi_sepertiga` become `.asli(...)`; the two Today chips push the native screens.
- [ ] **Step 5:** `cd ios && xcodegen && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' build` → BUILD SUCCEEDED. Commit `feat(ios): halaman Kategori Waktu dan Satu Pertiga Malam asli`.

### Task 3: Android: logic, screens, navigation

**Files:**
- Modify: `android/app/src/main/java/app/marisolat/solat/Kategori.kt`, `hariini/HariIniSkrin.kt`, `lagi/LagiSkrin.kt`, `ui/Kerangka.kt`, `res/values/strings.xml`, `res/values-en/strings.xml`, `src/test/java/app/marisolat/solat/KategoriTest.kt` (update for new signature)
- Create: `src/test/java/app/marisolat/solat/WaktuFixturTest.kt`, `waktu/KategoriSkrin.kt`, `waktu/SepertigaSkrin.kt`

**Interfaces:**
- Consumes: `waktu.json` (Task 1).
- Produces: `data class Malam(val maghrib: Instant, val subuh: Instant, val dari: Instant)`; `fun sepertigaMalam(hari: WaktuHari, kini: Instant, semalam: WaktuHari?, esok: WaktuHari?): Malam`; `fun julatSeterusnya(hari, kini, semalam, esok): Pair<Waktu, Instant>?`; `julatSemasa` reports the prayer and falls back like the web.

- [ ] **Step 1: Failing test** `WaktuFixturTest.semuaKes`, same assertions as iOS. Run `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest` → FAIL.
- [ ] **Step 2:** Update logic until green.
- [ ] **Step 3: Screens** per spec items 1–3; dark mode correct; guide button opens native Settings.
- [ ] **Step 4: Navigation:** `lagi/waktu-kategori` and `lagi/waktu-sepertiga` routes (under the Lagi tab) from Lagi and from the two Today chips (replacing `onLaman("kategori-solat")` / `onLaman("satu-pertiga-malam")`).
- [ ] **Step 5:** `./gradlew -q testDebugUnitTest assembleRelease` → passes. Commit `feat(android): halaman Kategori Waktu dan Satu Pertiga Malam natif`.

Tasks 2 and 3 run in parallel after Task 1 (separate folders).
