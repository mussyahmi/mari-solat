# Tasbih and Nafas Istighfar in the apps (phase 2C) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Native Tasbih and Nafas Istighfar screens and a Today Istighfar card on iOS and Android that behave like the web pages.

**Architecture:** The web pages `app/tasbih/page.tsx`, `app/istighfar/page.tsx` and `components/KadIstighfar.tsx` are the reference. The preset list moves to `lib/tasbih.ts` and is generated as `tasbih.json` into both apps (like `ilmu.json`). Counter rules and breathing maths live in testable pure code per app (iOS Teras package, Android plain Kotlin); screens are native with strings in each app's string files.

**Tech Stack:** Next.js/TS (web, tsx script), SwiftUI + Teras Swift package (iOS), Kotlin + Compose (Android).

**Spec:** docs/superpowers/specs/2026-12-21-tasbih-istighfar-natif-design.md

## Global Constraints
- Read DESIGN.md before any UI work; follow it. Read the web reference files named above before building; copy wording verbatim.
- Every new string in BM and EN; same key names on iOS and Android (prefixes `tasbih_*`, `istighfar_*`); no em dash (U+2014) in user-visible text. The middle dot `·` stays as on the web.
- Preset colour = palette index by position (`palet(i)`, the app's existing six-colour palette, wrapping); tiles use `i + 0`, `i + 2`, `i + 4`. Istighfar colour w2; card gradient w2 soft → w6 soft.
- Breathing: 4000 ms in, 6000 ms out, 10000 ms per breath; lengths 30000 and 60000 ms (default 60000); scale formula exactly as in the spec item 2.
- Reset arm timeout 2.5 s. Arabic text uses the bundled Amiri font, right-to-left.
- Never commit `.superpowers/`, `GoogleService-Info.plist`, untracked `ios/MariSolat.xcodeproj`, `android/keystore.properties`. Stage with explicit paths. Commit trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus
- Completing a round on the exact target tap (e.g. 33rd tap of Subhanallah): count shows 0, rounds +1, one toast, one success haptic; no off-by-one, no double toast.
- App killed and reopened mid-count: active preset, counts and rounds restored; corrupt or missing saved state falls back to Selawat with zeros, no crash.
- Istighfar paused for a long time, or the app backgrounded mid-session: on return, time continues from where it paused (paused) or from the real clock (running), never jumps past the end without showing Done; the screen-awake flag is cleared when leaving the screen.
- Free preset: no progress arc, tiles show `-` for Target and Remaining, never completes.
- Today card 30 sec button opens the screen with 30 sec selected (3 dots), 1 min with 1 min (6 dots).

---

### Task 1: Web: shared preset list and `tasbih.json`

**Files:**
- Create: `lib/tasbih.ts`
- Modify: `app/tasbih/page.tsx`, `scripts/fixtur-natif.ts`
- Create (generated): `ios/MariSolat/Resources/tasbih.json`, `android/app/src/main/assets/tasbih.json`

**Interfaces:**
- Produces: `export type Preset = { id: string; name: string; arabic?: string; target: number }` and `export const PRESETS: Preset[]` (the current 8, same order and values) in `lib/tasbih.ts`.
- Produces `tasbih.json`: `{ "presets": [ { "id": "selawat", "name": "Selawat", "arabic": "…", "target": 100 }, …, { "id": "bebas", "name": "Bebas", "target": 0 } ] }` (`arabic` omitted for bebas), 2-space JSON plus trailing newline.

- [ ] **Step 1:** Move `Preset` and `PRESETS` to `lib/tasbih.ts`; the page imports them. No visible change.
- [ ] **Step 2:** In `scripts/fixtur-natif.ts` write `tasbih.json` to both paths through the same write/`--semak` helper as `ilmu.json`.
- [ ] **Step 3:** `npx tsx scripts/fixtur-natif.ts && npx tsx scripts/fixtur-natif.ts --semak` → exits 0; `npm run lint` → no new errors; `npm run build` → passes.
- [ ] **Step 4:** Commit `feat: senarai tasbih dikongsi untuk aplikasi` with the three web files and both `tasbih.json`.

### Task 2: iOS: logic, screens, Today card, navigation

**Files:**
- Create: `ios/Teras/Sources/Teras/Tasbih/Tasbih.swift`, `ios/Teras/Sources/Teras/Tasbih/Nafas.swift`, `ios/Teras/Tests/TerasTests/TasbihTest.swift`, `ios/Teras/Tests/TerasTests/NafasTest.swift`, `ios/MariSolat/Tasbih/TasbihSkrin.swift`, `ios/MariSolat/Tasbih/IstighfarSkrin.swift`, `ios/MariSolat/Tasbih/KadIstighfar.swift`
- Modify: `ios/MariSolat/Lagi/LagiSkrin.swift`, `ios/MariSolat/HariIni/HariIniSkrin.swift`, both `Localizable.strings`

**Interfaces:**
- Consumes: `ios/MariSolat/Resources/tasbih.json` (Task 1).
- Produces (Teras, public, Sendable):
  - `struct PresetTasbih: Codable, Equatable { id, name: String; arabic: String?; target: Int }`; `func muatPreset(_ data: Data) throws -> [PresetTasbih]`.
  - `struct KeadaanTasbih: Codable, Equatable { var aktif: String = "selawat"; var kiraan: [String: Int]; var pusingan: [String: Int] }` with `mutating func tambah(presets:) -> Bool` (true when a round completed), `mutating func tolak()`, `mutating func kosongkan()` (active only), `static func pulih(_ data: Data?) -> KeadaanTasbih` (default on nil/corrupt; keys `active`, `counts`, `cycles` like the web's stored shape).
  - `enum FasaNafas { case masuk, keluar }`; `struct Nafas { static let masuk = 4.0, keluar = 6.0, satu = 10.0; static func fasa(_ berlalu: Double) -> FasaNafas; static func selesai(_ berlalu: Double, jumlah: Int) -> Int; static func skala(_ berlalu: Double) -> Double }` (seconds).

- [ ] **Step 1: Failing tests.** `TasbihTest`: loads the bundled-format JSON (copy `tasbih.json` into `ios/Teras/Tests/TerasTests/Resources/` via the fixture script if Teras tests need it, else an inline sample) → 8 presets, last `bebas` target 0; 33 taps on subhanallah → count 0, rounds 1, 33rd `tambah` returns true; `tolak` at 0 stays 0; `kosongkan` clears only active; bebas 500 taps never completes; `pulih(nil)` and `pulih(garbage)` → default. `NafasTest`: fasa(0)=masuk, fasa(3.99)=masuk, fasa(4)=keluar, fasa(10)=masuk; selesai(59.9, 6)=5, selesai(60, 6)=6, selesai(70, 6)=6; skala(0)=0.55, skala(4)=1.0, skala(2)≈0.775, skala(7)≈0.775, skala(10)=0.55. Run `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test --filter "TasbihTest|NafasTest"` → FAIL.
- [ ] **Step 2:** Implement until green; full `swift test` green.
- [ ] **Step 3: Screens** per spec items 1–3. Tasbih state saved to UserDefaults on each change; haptics via `UIImpactFeedbackGenerator(.light)` / `UINotificationFeedbackGenerator().notificationOccurred(.success)`; toasts via the app's existing `.tost` modifier. Istighfar ticks with `TimelineView(.animation)` or a display-link, measures from real time, sets `UIApplication.shared.isIdleTimerDisabled` while running/paused and clears it on end/disappear; accepts an initial length.
- [ ] **Step 4: Navigation.** `HalamanLagi` gains `tasbih`, `istighfar`; Lagi items become `.asli(...)`. Today: `HalamanHariIni` gains `istighfar(Double)` (or equivalent) pushed by the card buttons with back label "tab_hari_ini"; the card section sits where the web has it (before Reminders, today only).
- [ ] **Step 5:** `cd ios && xcodegen && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' build` → BUILD SUCCEEDED. Commit `feat(ios): Tasbih dan Nafas Istighfar asli`.

### Task 3: Android: logic, screens, Today card, navigation

**Files:**
- Create: `android/app/src/main/java/app/marisolat/tasbih/Tasbih.kt`, `tasbih/Nafas.kt`, `tasbih/TasbihSkrin.kt`, `tasbih/IstighfarSkrin.kt`, `tasbih/KadIstighfar.kt`, `android/app/src/test/java/app/marisolat/tasbih/TasbihTest.kt`, `.../tasbih/NafasTest.kt`
- Modify: `lagi/LagiSkrin.kt`, `ui/Kerangka.kt`, `hariini/HariIniSkrin.kt`, `res/values/strings.xml`, `res/values-en/strings.xml`

**Interfaces:**
- Consumes: `android/app/src/main/assets/tasbih.json` (Task 1).
- Produces: `data class PresetTasbih(id, name, arabic: String?, target: Int)`; `fun muatPreset(json: String): List<PresetTasbih>`; `data class KeadaanTasbih(aktif = "selawat", kiraan: Map<String, Int>, pusingan: Map<String, Int>)` with pure `tambah(presets): Pair<KeadaanTasbih, Boolean>`, `tolak()`, `kosongkan()`, `companion pulih(json: String?)`, `keJson()`; `object Nafas { MASUK = 4000L; KELUAR = 6000L; SATU = 10000L; fun fasa(ms: Long); fun selesai(ms: Long, jumlah: Int); fun skala(ms: Long): Float }`.

- [ ] **Step 1: Failing tests** `TasbihTest`, `NafasTest`, same cases as iOS Step 1 (test reads `src/main/assets/tasbih.json` from the file system). Run `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest` → FAIL.
- [ ] **Step 2:** Implement until green.
- [ ] **Step 3: Screens** per spec items 1–3; state persisted (SharedPreferences or the app's existing store); haptics via `HapticFeedbackType` / `View.performHapticFeedback` (light on tap, confirm on round); toasts via the app's snackbar host; Istighfar uses `withFrameMillis` on real elapsed time, `FLAG_KEEP_SCREEN_ON` (or `view.keepScreenOn`) while running/paused, cleared on end/dispose; dark mode correct.
- [ ] **Step 4: Navigation.** Routes `lagi/tasbih`, `lagi/istighfar?t={ms}` from Lagi; `hari-ini/istighfar?t={ms}` from the Today card with back label "Today", as the 2B `hari-ini/...` routes do. Card placed before the Reminders section, today only.
- [ ] **Step 5:** `./gradlew -q testDebugUnitTest assembleRelease` → passes. Commit `feat(android): Tasbih dan Nafas Istighfar natif`.

Tasks 2 and 3 run in parallel after Task 1 (separate folders).
