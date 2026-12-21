# What's new and Privacy in the apps (phase 2D) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Native What's new and Privacy screens on iOS and Android, from content shared with the website.

**Architecture:** `lib/changelog.ts` and `lib/privasi.ts` are the sources. The website serves `/changelog.json`; the fixture script bundles `changelog.json` and `privasi.json` into both apps. Apps render natively, fetch the live changelog with cache and bundled fallback.

**Tech Stack:** Next.js/TS, SwiftUI + Teras, Kotlin + Compose.

**Spec:** docs/superpowers/specs/2026-12-21-apa-baru-privasi-natif-design.md

## Global Constraints
- Read DESIGN.md before UI work. Copy wording verbatim from `app/apa-baru/page.tsx` and `app/privasi/page.tsx`.
- BM and EN for every string; same key names on iOS and Android; no em dash (U+2014) in user-visible text.
- 5 entries per page. Section colours `palet(i)`; contact chip `palet(0)`.
- Live list URL: `https://marisolat.web.app/changelog.json`. Shape: `{ "entri": [ { "versi", "tarikh": "YYYY-MM-DD", "tajuk"?: {ms,en}, "perubahan": {ms:[],en:[]}, "baiki"?: {ms:[],en:[]} } ] }`.
- `privasi.json` shape: `{ "berkuat": "2026-12-03", "emel": "...", "ms": { "tajuk", "lede", "pengenalan", "bahagian": [ { "tajuk", "titik": [] } x6 ], "hubungi", "hubungiIsi" }, "en": { same } }`. The "Updated {date}" line is built in-app from `berkuat` with the app's month names.
- Never commit `.superpowers/`, `GoogleService-Info.plist`, untracked `ios/MariSolat.xcodeproj`, `android/keystore.properties`. Stage explicit paths. Trailer `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus
- Offline first open: bundled list shows, no error, no endless spinner; online later: fetched list replaces it and is cached.
- Fetched JSON malformed or missing fields (e.g. no `baiki`, no `tajuk`): entry still renders; whole-file parse failure falls back to cache/bundled.
- Entry with only fixes (empty `perubahan`, like 2.6.1): shows only the Fixes group.
- Page 1 to last page and back: correct slice, buttons disabled at the ends, scroll to top.
- Opening Privacy from the Today notice marks the notice seen (existing behaviour) and back returns to Today.

---

### Task 1: Web: shared privacy text, `/changelog.json`, bundled JSON

**Files:** Modify `lib/privasi.ts`, `app/privasi/page.tsx`, `scripts/fixtur-natif.ts`. Create `app/changelog.json/route.ts`. Generated: `ios/MariSolat/Resources/{changelog,privasi}.json`, `android/app/src/main/assets/{changelog,privasi}.json`.

- [ ] Move the page's `ms`/`en` content and `EMEL` into `lib/privasi.ts` as `DASAR_PRIVASI` and `EMEL_PRIVASI`; page imports them; no visible change.
- [ ] Route `GET` returns `Response.json({ entri: CHANGELOG })` with `export const dynamic = 'force-static'`.
- [ ] Script writes both JSON files to both apps; `--semak` exits 0; lint and build pass; `out/changelog.json` exists in a static export.
- [ ] Commit `feat: senarai perubahan dan dasar privasi dikongsi untuk aplikasi`.

### Task 2: iOS

**Files:** Create `ios/Teras/Sources/Teras/Kandungan/ApaBaru.swift` (Codable model + `muatApaBaru(Data) throws`), `ios/Teras/Sources/Teras/Kandungan/DasarPrivasi.swift`, tests `ApaBaruTest`, `DasarPrivasiTest` (bundled files load; 2.6.1-like entry with empty `perubahan` decodes; missing `baiki`/`tajuk` decode; `PRIVASI_BERKUAT == privasi.json berkuat`; pagination helper `halaman(entri, ke:, saiz: 5)`), `ios/MariSolat/Kandungan/ApaBaruSkrin.swift`, `ios/MariSolat/Kandungan/PrivasiSkrin.swift`. Modify Lagi, Tetapan, HariIni (notice "Read"), both `Localizable.strings`.

- [ ] Failing tests, then logic, `swift test` green.
- [ ] Screens per spec 1, 2, 4; live fetch with cache (Caches or Application Support file) and bundled fallback; mail link via `mailto:`.
- [ ] Navigation per spec 6; Settings subtitle and More footer per spec 4.
- [ ] `xcodegen` + simulator build succeeds. Commit `feat(ios): Apa yang baru dan Dasar privasi asli`.

### Task 3: Android

**Files:** Create `app/marisolat/kandungan/ApaBaru.kt`, `DasarPrivasi.kt`, `ApaBaruSkrin.kt`, `PrivasiSkrin.kt`, tests `ApaBaruTest`, `DasarPrivasiTest` (same cases as iOS, reading `src/main/assets`). Modify `lagi/LagiSkrin.kt`, `ui/Kerangka.kt` (routes `lagi/apa-baru`, `lagi/privasi`, `hari-ini/privasi`), `tetapan/TetapanSkrin.kt`, `hariini/HariIniSkrin.kt`, both `strings.xml`.

- [ ] Failing tests, then logic; green.
- [ ] Screens per spec 1, 2, 4; fetch on IO dispatcher with a short timeout, cache to filesDir, bundled fallback; mail via `ACTION_SENDTO mailto:`; dark mode correct.
- [ ] Navigation per spec 6.
- [ ] `./gradlew -q testDebugUnitTest assembleRelease` passes. Commit `feat(android): Apa yang baru dan Dasar privasi natif`.

Tasks 2 and 3 run in parallel after Task 1.
