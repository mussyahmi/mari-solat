# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Design language (read first)

**Before any UI/UX change, on web, Android or iOS, read [DESIGN.md](DESIGN.md) and follow it.** It sets the genre (warm character), colour, type, spacing, shape, glass, motion, voice and the parity rules, plus a checklist to run on every change. If a change needs to break a rule, update DESIGN.md first with the owner's agreement.

## Commands

```bash
npm run dev       # Start dev server on port 3005
npm run build     # Production build
npm run lint      # ESLint check
firebase deploy --only hosting:marisolat  # Deploy to Firebase Hosting
```

No test suite exists in this project.

## Architecture

**MariSolat** is a Malaysian prayer times PWA built on Next.js 16 (App Router) with Firebase as the backend.

### Native Android app
A native Android app lives in `android/` (Kotlin + Compose; see `docs/superpowers/specs/2026-12-02-apl-natif-design.md`). It schedules azan and reminders on the phone itself.

### Routing
All routes are under `app/` using Next.js App Router. Pages are client components (`"use client"`) except the root layout. Key pages: `/` (prayer times dashboard), `/arah-kiblat` (Qibla), `/qada-solat` (makeup prayers), `/satu-pertiga-malam` (night prayer), `/tetapan` (settings).

### Prayer Time Data
Fetched from `https://api.waktusolat.app/` on the client side. Zone codes (e.g. `WLY01`) are persisted in localStorage under `msolat_zone_code` and `msolat_zone_name`. `lib/zoneState.ts` tracks whether the user manually selected a zone (module-level flag, resets on page refresh). Geolocation silently attempts to detect the nearest zone.

### Azan Playback
`lib/azan.ts` handles client-side audio playback (only while the site is open) and per-prayer azan preferences. The website sends no push notifications; web push (FCM) and the cron routes were removed. Audio files live in `public/audio/` (`azan-subuh.mp3`, `azan-standard.mp3`).

### State
No global state library. State lives in:
- **localStorage** — zone selection, azan preferences, user UUID for analytics
- **React hooks** — page-level state, prayer countdown (updates every second)
- **Firestore** — qada prayer counts

### Firebase
`firebase.ts` initialises the client SDK (Auth + Firestore). There are no server routes: `/pantau` reads `visits` straight from the client, and `firestore.rules` allows that only for the admin UIDs (a copy of `ADMIN_UIDS` in `.env`). Firestore security rules are in `firestore.rules` — user data is strictly UID-scoped.

### UI
shadcn/ui components in `components/ui/`. TailwindCSS v4 with CSS variables. Theme via `next-themes` (follows the phone or computer by default; Settings offers Light, Dark and System). Design is **colourful and friendly** (Istiqamah-inspired): soft tinted background, white `kad` cards (rounded-3xl), a six-colour palette (`bg-w1…w6`, `text-wN`, `bg-wN-lembut`) used to give each habit/prayer/section its own colour, icon chips, pill-shaped controls, and a bottom tab bar on phones (`components/BarBawah.tsx`). Every UI colour derives from a user-selectable hue `--rona` (Tetapan → Rupa; `lib/aksen.ts`), purple by default to match the logo (`LALAI`). Prayers always use `WARNA_WAKTU` from `lib/aksen.ts`. Reference page: `app/jejak-ibadah/page.tsx`.

### Language
UI is Malay (default) and English. No i18n library: each file colocates `const ms = {…}; const en: typeof ms = {…}` and reads it with `useTeks()` from `components/BahasaProvider.tsx`; shared month/day names live in `lib/bahasa.ts`.

### Analytics
`lib/track.ts` writes visitor zone + lat/lng to the Firestore `visits` collection (public read/write). Tracked once per day per device via a localStorage flag. Historical data was seeded via `scripts/seed-visits.mjs`.

## App Identity
- App name: **MariSolat** (no space)
- UI text is in **Malay (BM)** by default, with English as an option — every string needs both
- Design principle: colourful and friendly — cards, per-item colours, pill controls (see UI above)

## Deployment Workflow
See the memory file for the "okay commit it" workflow which bumps version, commits, pushes, and deploys to Firebase Hosting automatically.
