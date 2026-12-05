# MariSolat design language

**Read this before any UI change, on any platform.** If a change breaks a rule here, either change the design to fit or change this file first (with the owner's agreement). Never quietly drift.

Decided 5 December 2026, from a study of 19 winning apps in the category (`~/Desktop/MariSolat-pesaing/`: GAYA-REKA-PESAING.md, PERSAMAAN-KATEGORI.md).

---

## 1. Goal and genre

**Goal:** look and feel like a winner. Follow what users of prayer apps already expect, and stand out on one or two things only.

**Genre: Warm character.**
- **Colour carries meaning.** Every prayer, habit and section has its own colour, and that colour never changes.
- **Friendly, encouraging voice.** Like a kind friend, never a preacher or a salesman.
- **One piece of atmosphere:** the time-of-day sky card at the top of Hari ini. Everything else stays calm and readable.

Closest winner: Istiqamah. No Malaysian app holds this spot.

**What MariSolat is not:**
- Not calm-minimal like Pillars (it has colour).
- Not full atmosphere like Athan Pro (the whole app doesn't tint).
- Not a super-app like Muslim Pro (no feed, no shop, no ads).

### Where we stand out (keep these)
1. A colour per prayer, instead of the category's all-green.
2. A sky gradient, instead of mosque or Kaaba photos.
3. The Quran backlog, instead of guilt streaks.
4. Fully free with no ads, and official JAKIM times.

### Conventions we follow (don't break)
- The next prayer (name, time and countdown) is the top element on Hari ini.
- All the day's times are listed under it, with the current or next one highlighted.
- The Hijri date sits beside the Gregorian date, and the zone is shown near the top.
- A bottom tab bar on phones, and bottom sheets for secondary actions.
- Rounded cards, pill controls, soft shadows, a sans font for the interface.
- Light and dark themes, and 12-hour times with AM/PM.

### Conventions still missing (adopt when building in these areas)
1. Widgets and a lock-screen countdown (the iPhone widget waits for the paid Apple account).
2. A small daily progress ring ("3/5") on Hari ini.
3. Saying "Tiada iklan" / "No ads" and "Waktu rasmi JAKIM" / "Official JAKIM times" clearly, in the app, on the website and in store art.
4. A greeting by time of day on Hari ini.
5. A monthly prayer-time table.
6. A Quran reader inside the app (today it links to quran.com).

---

## 2. Platforms and parity

- Three clients: web (Next.js), Android (Compose) and iOS (SwiftUI). **They must look and behave the same.**
- **iOS is the reference.** If mobile and web differ, the web follows mobile. If Android and iOS differ, both follow iOS.
- Make every UI change on all three at the same time, in the same piece of work.
- Allowed differences, and only these:
  - Native controls where the platform has its own (date pickers, switches, share sheet).
  - Glass rendering (see section 7).
  - The web keeps 5 tabs; the apps have 4.

---

## 3. Colour

All colours are OKLCH. The source of truth is `app/globals.css`. iOS reads `ios/MariSolat/UI/Tema/`, and Android reads `android/.../ui/tema/Tema.kt`.

### Theme hue (`--rona`)
- One user-chosen hue drives every neutral and the primary colour (Tetapan → Rupa, `lib/aksen.ts`).
- Purple 295 is the default (`LALAI`), to match the logo.
- Other choices: blue 255, teal 200, green 162, pink 355, orange 55.
- **Never hard-code a hue in a neutral, background or primary colour.** Derive it from `--rona`.

### Palette (`--w1` … `--w6`)

| Token | Colour | Light | Dark |
|---|---|---|---|
| w1 | purple | oklch(0.58 0.19 295) | oklch(0.76 0.14 295) |
| w2 | teal | oklch(0.62 0.11 195) | oklch(0.80 0.10 195) |
| w3 | green | oklch(0.62 0.15 150) | oklch(0.80 0.14 150) |
| w4 | pink | oklch(0.62 0.19 350) | oklch(0.78 0.14 350) |
| w5 | orange | oklch(0.70 0.15 65) | oklch(0.83 0.13 70) |
| w6 | blue | oklch(0.58 0.16 255) | oklch(0.76 0.12 255) |

- Each colour has a `-lembut` tint for chip and row backgrounds. Use `palet(i)` / `PALET` in `lib/aksen.ts`.
- Strong colour goes on icons, small accents and the text of numbers. **Never use it as a large background.** Large areas use the `-lembut` tint or a card.

### Prayer colours (fixed, always use `WARNA_WAKTU`)

| Prayer | Colour |
|---|---|
| Subuh | w1 purple |
| Syuruk, Dhuha | w5 orange |
| Zohor | w2 teal |
| Asar | w3 green |
| Maghrib | w4 pink |
| Isyak, Imsak | w6 blue |

A prayer is always its own colour, on every screen and every platform.

### Where colour goes
- **Colour only where it carries meaning:** to name a prayer, a habit or a section.
- Everything else is neutral: white (or dark) cards on a softly tinted background.
- Jejak Ibadah uses the theme colour only (`PALET_UTAMA`), so the list looks even.
- No more than one strong-colour gradient per screen (the sky card, or the daily summary strip).

### Backgrounds
- Light background oklch(0.972 0.014 rona), card pure white.
- Dark background oklch(0.165 0.022 rona), card oklch(0.245 0.028 rona). **Cards are always lighter than the background in dark mode**, so they look raised and never sunken.
- The time-of-day wash at the top of the page (`--fasa-*`) is 32% strong in light mode and 30% in dark mode, and must never make text hard to read.

---

## 4. Type

| Role | Font | Where |
|---|---|---|
| Interface | Plus Jakarta Sans (`--font-sans`) | All body text, labels and buttons |
| Display | Fraunces, `.paparan` class (wght 600, opsz 144, SOFT 60, WONK 1) | Page titles and the large headline on a card. Nowhere else |
| Big numbers | Fraunces, `.angka-paparan` (wght 500, tabular) | The countdown and large prayer times |
| Arabic | Amiri (`--font-arab`) | Duas, dhikr and Quran text only |

- **Times and numbers always use tabular figures**, so digits don't jump as they change.
- Scale (web): text-xs 12, text-sm 14 (default body), text-base 16, text-lg 18, text-xl 20, text-2xl 24 (card titles), text-3xl to 5xl (page titles and the countdown only). The apps use the matching sizes.
- Weights: 400 for body, 500 to 700 for labels and titles. 800 only for a single hero number; never 900.
- Sentence case everywhere. No ALL CAPS, apart from tiny tag labels.

---

## 5. Spacing and layout

- 4 px grid. Common steps: 6, 8, 12, 16, 20, 24.
- Screen side margins on phones: **16 px**.
- Card inner padding: **20 px** (`p-5`), 16 px on dense rows.
- Gap between cards: **12 px** (`gap-3`). Between sections: 24 px.
- Touch targets are at least 44 × 44 px.
- One idea per card. If a card needs a scroll of its own, it's two cards.

---

## 6. Shape

| Element | Radius |
|---|---|
| Card (`kad` utility, Kad on iOS and Android) | 24 px |
| Bottom sheet top corners | 32 px |
| Inner tiles and inputs | 16 px (`--radius`) |
| Buttons, chips, tabs, segmented controls, search fields | Full pill |
| Icon chips | Circle or 12 px squircle, tinted `-lembut` with a strong-colour icon |

No sharp corners anywhere.

---

## 7. Depth and glass

- **Cards:**
  - Light mode: a soft shadow (`--bayang-kad`) plus a 1 px border at 70% of `--border` alpha.
  - Dark mode: a faint top highlight (white 7%) and a faint border (about 7%). **Never a bright white outline.**
- **Glass is for things that float over content only:** the top bar once scrolled, the bottom tab bar, pop-ups, bottom sheets and toasts.
  - iOS 26 uses `.glassEffect`. iOS 17 to 25 use materials.
  - Android uses `BarKaca.kt` and `PopKaca.kt`.
  - The web uses `kaca-pop` and `tirai-kaca`.
  - Pop-ups are about 80% opaque, so text stays readable.
- **Never put glass on a card in the page.**
- Pop-ups on phones are **bottom sheets** with a drag handle (web: `DialogContent lembaran`). They are centred dialogs only on wide screens.
- The bottom tab bar is always full size. It never shrinks on scroll.

---

## 8. Icons and imagery

- Icons:
  - Web: Lucide.
  - iOS: SF Symbols.
  - Android: Material Icons (Outlined, Filled when selected).

  Pick the closest match across the three.
- Outline icons, and filled for the selected tab.
- No mosque, Kaaba or stock photos. The sky gradient is our imagery.
- Prayer identity comes from colour first. A weather-style glyph (sunrise, sun, moon) is allowed as a secondary hint, coloured with the prayer's colour.

---

## 9. Motion

- Calm and short. Durations: 150 to 200 ms for taps and toggles, 300 ms for sheets and pages, 500 to 700 ms only for slow ambient change (the sky moving through the day).
- Ease out when things enter, ease in when they leave. On iOS, use the default spring.
- Countdowns tick without animating each digit.
- No bounce, confetti or celebratory bursts. A finished habit gets a gentle check and a soft colour fill.
- Respect Reduce Motion on every platform.

---

## 10. Voice

**Like a kind friend who prays too.** Warm, short, encouraging, and never guilt-tripping.

- **Both languages, always.** BM is the default and EN is a choice. Every string has both, written naturally in each (not translated word for word).
- **Short.** One line where one line will do. Lead with what the person needs (the time, the next step).
- **Encourage, don't shame.** Missing a day is normal. Say what's still possible, not what was lost.
  - ✓ "Masih sempat Dhuha sehingga 11:52 pagi" / "Still time for Dhuha until 11:52 AM"
  - ✗ "Anda terlepas Dhuha!" / "You missed Dhuha!"
- **Private and humble.** Worship is between the person and Allah ("Antara anda dan Allah"). No public scores or leaderboards.
- **No hype.** No "#1", "Best" or "Never miss…!". An exclamation mark is allowed only in a genuine moment of praise ("MasyaAllah, semua amalan hari ini selesai!"), never in instructions or warnings.
- **Islamic terms are used plainly** (Subuh, Dhuha, qada, zikir), without over-explaining. Arabic appears in Arabic script, with a translation.
- **No em dash (—)** in any user-visible text. Use a comma, a full stop or a colon.
- App name: **MariSolat**, one word.

---

## 11. Checklist for every UI change

1. Does it fit warm character: colour only with meaning, calm everywhere else?
2. Does it use the tokens (`--rona`, `--wN`, `WARNA_WAKTU`, `kad`), with no hard-coded colours?
3. Is it the same on web, Android and iOS, with iOS as the reference?
4. Does it work in light and dark mode, and with every theme hue?
5. Is every string in BM and EN, short and kind, with no em dash?
6. Does it keep the category conventions in section 1, and not break our four ways of standing out?
7. Fraunces only on titles and big numbers? Glass only on things that float?
