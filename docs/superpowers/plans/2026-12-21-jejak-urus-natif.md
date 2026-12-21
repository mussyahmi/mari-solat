# Jejak Ibadah in the apps, part A (phase 3A) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Manage habits, edit zikir, and reach every past day inside the apps, matching `/amalan`, with Today | Ringkasan tabs.

**Architecture:** The web (`app/amalan/page.tsx`, `app/amalan/BorangAmalan.tsx`, `components/SenaraiSolat.tsx`, `lib/amalan.ts`) is the reference. Pure rules go in testable code (iOS Teras `Amalan/`, Android `amalan/` plain Kotlin); screens in the existing Jejak files; writes through the existing repos to the same Firestore paths.

**Tech Stack:** SwiftUI + Teras, Kotlin + Compose, Firestore SDKs.

**Spec:** docs/superpowers/specs/2026-12-21-jejak-urus-natif-design.md (including "Answers to the builder check").

## Global Constraints
- Read DESIGN.md first. Copy wording verbatim from the web files; BM and EN; same keys on iOS and Android (`jejak_*`, `borang_*`); no em dash (U+2014).
- Firestore: `users/{uid}/amalan/{id}` (habit), `users/{uid}/amalan/{id}/tahun/{yyyy}` (logs, keyed by `YYYY-MM-DD`). Document fields exactly as `lib/amalan.ts` `Amalan`.
- Pinned rows: up disabled for index ≤ 2; delete only when `!adalahLalai(a)`.
- iOS and Android must behave identically; when unsure, the web decides.
- Never commit `.superpowers/`, `GoogleService-Info.plist`, untracked `ios/MariSolat.xcodeproj`, `android/keystore.properties`. Stage explicit paths. Trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus
- A habit created or edited in the app opens correctly on the website (every type, Hijri and Syawal schedules, start date), and vice versa.
- Deleting a habit removes all its years' logs; Solat/Zikir/Quran defaults can't be deleted.
- Removing a zikir then Undo restores the list order and today's ticks exactly; leaving the screen keeps the removal.
- Ticking Isyak before Isyak time today is refused with the message; on past days it is allowed.
- Arrows reach the earliest habit start (e.g. a habit started in 2025) and stop there.

---

### Task A (per platform): Tabs, Amalan saya, form, delete, reorder
- [ ] Failing tests for: draft → habit map for each type (defaults and validation as `BorangAmalan.tsx`), reorder swap with pinned rows and equal-`susunan` fix, delete allowed only for non-defaults.
- [ ] Implement logic, green.
- [ ] Repo: `cipta`, `kemas`, `padam` (all `tahun` docs then habit), `tukarSusunan` (batch).
- [ ] UI: Hari ini | Ringkasan switch and "+ Amalan" as on the web; Ringkasan = "Amalan saya" list; form sheet; delete confirm; remove "Urus" and its web link.
- [ ] Build passes. Commit `feat(<ios|android>): urus amalan dalam aplikasi`.

### Task B (per platform): Zikir editing, undo, mark all, segment bar
- [ ] Failing tests: list add/rename/move/remove; removal snapshot and undo restore of list + today's ticks; mark all / clear for a prayer.
- [ ] Implement and wire into the zikir card on Today, with the app's toast plus an Undo action; five-segment bar, "n / 5 waktu", "now" tag.
- [ ] Build passes. Commit `feat(<ios|android>): sunting zikir dalam aplikasi`.

### Task C (per platform): Today details
- [ ] Failing tests: earliest navigable date = min habit `mula`; prayer-not-yet guard (today only); scheduled-or-dimmed decision; "Perlu n" amount; Syawal count line.
- [ ] Implement: arrows to earliest start; Solat card times, "now" highlight, Imsak/Syuruk/Dhuha note, guard message; dimmed unscheduled habits with "Tiada jadual hari ini"; target progress bar and "Perlu n {unit} · "; Syawal "n / 6" line.
- [ ] Build passes. Commit `feat(<ios|android>): butiran Hari ini Jejak Ibadah`.

Verification commands: iOS `cd ios/Teras && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer swift test` and `cd ios && xcodegen && DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -scheme MariSolat -destination 'id=B4535C37-4458-4DF8-8031-0D92B18CADD1' build`; Android `cd android && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew -q testDebugUnitTest assembleRelease`.

iOS and Android run in parallel; within each platform, A → B → C in order (same files).
