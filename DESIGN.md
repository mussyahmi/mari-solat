# MariSolat design language

**Read this before any UI change, on any platform.** It says what MariSolat should feel like and the rules that follow from that.

Decided 5 December 2026, from a study of 19 winning apps in the category (`~/Desktop/MariSolat-pesaing/`: GAYA-REKA-PESAING.md, PERSAMAAN-KATEGORI.md).

### Where things live

| Question | Where |
|---|---|
| Which feel, which rule | this file |
| Which exact value (colour, radius, shadow, font settings) | web: `app/globals.css` and `lib/aksen.ts`; Android: `android/app/src/main/java/app/marisolat/ui/tema/` (Tema.kt, Taip.kt); iOS: `ios/MariSolat/UI/Tema/Tema.swift` |

This file names tokens, not values, so it never goes out of date with them. If a number quoted here ever disagrees with the source files, the source files win.

**Where this file and a screen disagree, the screen is wrong.** Where this file is wrong, change it in the same commit, on purpose, with the owner's agreement. Never quietly drift.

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

### Each screen answers one question first
The answer is the largest, first thing on the screen; everything else supports it.

| Screen | Its question |
|---|---|
| Hari ini | When is the next prayer, and how long until it? |
| Arah Kiblat | Which way do I face? |
| Jejak Ibadah | What is left to do today? |
| Qada Solat | How many do I still owe? |
| Satu Pertiga Malam | When does the last third of the night start? |

A new screen states its question before it is designed.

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
- **Navigation: the apps follow the website.** Phone tab bar Utama · Ibadah · Qada · Kiblat · Lagi (EN: Home · Tracker · Qada · Qibla · More; Utama has a house icon, owner decision 24 Dec 2026) on all three; Lagi lists the `lib/nav.ts` groups in order, then Cari masjid, Beri maklum balas, What's new. (Owner decision, 15 Dec 2026; exception to iOS-as-reference.)
- **Top bar: logo on the left; on the right a light/dark toggle, then the account avatar, nothing else** on all three (desktop web adds the ☰ menu after the avatar). The toggle is a round icon button (moon in light mode, sun in dark) that switches light ↔ dark in one tap; Settings keeps Light / Dark / System. Language lives only in Settings. (Toggle moved from the account sheet to the top bar: owner decision, 24 Dec 2026.) The apps' Lagi footer shows "What's new" with no version number (the website keeps its version, which is the list's own). (Owner decision, 21 Dec 2026.)
- Allowed differences, and only these:
  - Native controls where the platform has its own (date pickers, switches, share sheet).
  - Glass rendering (see section 7).

---

## 3. Colour

All colours are OKLCH. Values live in the source files listed under "Where things live"; this section gives the rules.

### Theme hue (`--rona`)
- One user-chosen hue drives every neutral and the primary colour (Tetapan → Rupa, `lib/aksen.ts`).
- Purple 295 is the default (`LALAI`), to match the logo.
- Other choices: blue 255, teal 200, green 162, pink 355, orange 55.
- **Never hard-code a hue in a neutral, background or primary colour.** Derive it from `--rona`.

### Palette (`--w1` … `--w6`)

w1 purple, w2 teal, w3 green, w4 pink, w5 orange, w6 blue. Each has a light-mode and a dark-mode value (dark is lighter and softer).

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

### Section colours (fixed, always use `WARNA_SEKSYEN`)

Every section has one colour. The menu chip, the page's header chips, its numbered items, stat tiles and tips, and its heading on Utama all use it, on every platform. Sections next to each other in the menu never share a colour. Agreed with the owner on 24 Dec 2026.

| Section | Colour | Section | Colour |
|---|---|---|---|
| Waktu Solat | w1 purple | Peringatan | w1 purple |
| Kategori Waktu | w5 orange | Tasbih | w5 orange |
| Satu Pertiga Malam | w6 blue (night) | Nafas Istighfar | w6 blue |
| Arah Kiblat | w3 green | Rukun Solat | w1 purple |
| Qada Solat | w4 pink | Syarat Wajib Solat | w2 teal |
| Jejak Ibadah | w2 teal (menu; the page uses `PALET_UTAMA`) | Syarat Sah Solat | w3 green |
| | | Pembatal Solat | w4 pink |

- Web: `WARNA_SEKSYEN` / `paletSeksyen(href)` in `lib/aksen.ts`. iOS and Android keep the same table under the same name.
- **No colour by position.** Never pick a colour from an item's index in a list (`palet(i)`, rotations). A list inside a section takes the section colour; a thing with its own meaning keeps its own colour (a prayer, a habit, a Peringatan topic, a Kategori Waktu category, Quran vs hadith).
- A habit's colour is saved when it is created, so reordering never changes it.
- A qada notice uses the Qada colour wherever it shows.
- The Azan header in Tetapan is w1 purple.
- Account menu rows, on every platform: Settings w6 blue, What's new w4 pink, Give feedback w2 teal, Buy me a coffee (web only) w5 orange.

### Where colour goes
- **Colour only where it carries meaning:** to name a prayer, a habit or a section.
- Everything else is neutral: white (or dark) cards on a softly tinted background.
- Jejak Ibadah uses the theme colour only (`PALET_UTAMA`), so the list looks even.
- No more than one strong-colour gradient per screen (the sky card, or the daily summary strip).
- **Colour never works alone.** A prayer's colour always comes with its name, and a status colour comes with a word, a tick or an icon, so the screen still reads for colour-blind users and in bright sunlight.
- **No grey text on a coloured background.** On a `-lembut` tint, the sky card or any coloured surface, use a deeper shade of that colour (or white on a strong colour), never `muted-foreground`.

### Backgrounds
- Page: a softly tinted background derived from `--rona`. Cards: white in light mode.
- **Cards are always lighter than the background in dark mode**, so they look raised and never sunken.
- The time-of-day wash at the top of the page (`--fasa-*`, strength `--kuat-basuh`) must never make text hard to read.
- The wash belongs to the top of the page and scrolls away with the content. It is never pinned to the screen, so a card looks the same wherever it sits (owner decision, 6 Dec 2026).

---

## 4. Type

| Role | Font | Where |
|---|---|---|
| Interface | Plus Jakarta Sans (`--font-sans`) | All body text, labels and buttons |
| Display | Fraunces, `.paparan` class | Page titles and the large headline on a card. Nowhere else |
| Big numbers | Fraunces, `.angka-paparan` (tabular) | The countdown and large prayer times |
| Arabic | Amiri (`--font-arab`) | Duas, dhikr and Quran text only |

- **Times and numbers always use tabular figures**, so digits don't jump as they change.
- **Hierarchy comes from weight and colour before size.** Three text colours (foreground, muted, faint) and two weights (normal, semibold) do most of the work; reach for a bigger size last.
- **Sizes come from the scale only, no one-off sizes.** Web: text-xs 12, text-sm 14 (default body), text-base 16, text-lg 18, text-xl 20, text-2xl 24 (card titles), text-3xl to 5xl (page titles and the countdown only). The apps use the matching sizes in Taip.kt and Tema.swift.
  - **Micro, 11:** only for tiny labels where space is tight (status pills, sun-path labels, weekday letters, tab-bar labels). Never for sentences. Nothing smaller than 11.
  - **Hero sizes, allowed only here:** 28 for the sky card headline, 88 for the Kiblat bearing (that screen's one answer).
- Weights: 400 for body, 500 to 700 for labels and titles. 800 only for the one hero line on a screen (today: the sky card headline and Jejak Ibadah's "3/5", the same on all three apps); never 900.
- Sentence case everywhere. No ALL CAPS, apart from tiny tag labels, and those get extra letter spacing (about 0.05em).

---

## 5. Spacing and layout

- 4 px grid. Common steps: 6, 8, 12, 16, 20, 24.
- Screen side margins on phones: **16 px**.
- Card inner padding: **20 px** (`p-5`), 16 px on dense rows and on the sky card on phones.
- Gap between cards: **16 px** (`gap-4`). Between sections: 24 px.
- **A card is a group.** One idea per card; if something isn't a group, it doesn't need a card. If a card needs a scroll of its own, it's two cards.
- **Prefer space or a background change over a border** to separate things. Add a line only when space can't do it.

### Touch and actions
- Touch targets: at least 44pt on iOS, 48dp on Android, 44px on the web under touch.
- **One main action per screen.** Everything else is secondary (outline or plain).
- **Delete is secondary until the confirm step**, where it becomes the red main button. Red is for delete and errors only.

---

## 6. Shape

| Element | Radius |
|---|---|
| Card (`kad` utility, Kad on iOS and Android) | 24 px |
| Sky card and coloured highlight panels (Jejak summary strip, Kiblat tiles and "Jika ragu" card), and centred dialogs | 28 px |
| Bottom sheet top corners | 32 px |
| Inner tiles and inputs | 16 px (`--radius`) |
| Buttons, chips, tabs, segmented controls, search fields | Full pill |
| Icon chips | Circle or 12 px squircle, tinted `-lembut` with a strong-colour icon |

No sharp corners anywhere, and never mix square and rounded on one screen.

---

## 7. Depth and glass

- **Depth comes from where a thing sits, never from looks.** A card in the page gets the card shadow; something floating gets glass. Never add a stronger shadow just to make something stand out: use position, size or colour instead.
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
- **Exception: a short yes/no confirm** (delete account, delete a habit) uses the platform's centred alert, as iOS does with `.alert`. Sheets are for content; alerts are for one decision.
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
- **No entrance animations.** Content is simply there when a page opens or scrolls into view: nothing fades, slides or staggers in (owner decision, 6 Dec 2026). Motion only answers something the user did.
- **Page and tab changes are instant** on web, Android and iOS: switching tabs or opening a page (such as Reminders) has no fade, slide or push (owner decision, 8 Dec 2026). Sheets and dialogs keep their system motion.
- Countdowns tick without animating each digit.
- **Numbers appear; they don't count up or roll** (qada counts, the "3/5" summary, any future stats).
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
- **Private and humble.** Worship is between the person and Allah ("Antara anda dan Allah"). No public scores or leaderboards: a shared challenge shows your own progress and group totals only, never a ranking of people.
- **Streaks never punish.** If a streak exists, word it around what's still possible ("Teruskan esok untuk mula semula" / "Pick it up tomorrow to start again"), never "back to zero".
- **No hype.** No "#1", "Best" or "Never miss…!". An exclamation mark is allowed only in a genuine moment of praise ("MasyaAllah, semua amalan hari ini selesai!"), never in instructions or warnings.
- **Errors say what happened and whether anything changed,** then the next step. ✓ "Tiada apa yang dipadam. Semak sambungan dan cuba lagi." / "Nothing was deleted. Check your connection and try again." ✗ "Ralat berlaku." / "An error occurred."
- **Islamic terms are used plainly** (Subuh, Dhuha, qada, zikir), without over-explaining. Arabic appears in Arabic script, with a translation.
- **No em dash (—)** in any user-visible text. Use a comma, a full stop or a colon.
- **No emoji in the wording.** A designed mark such as ✓ or ✦ is fine; a smiley or 🙏 in a sentence is not.
- App name: **MariSolat**, one word.

---

## 11. Patterns

The tokens say which value; these say which arrangement. Two screens can use only valid tokens and still look like different apps.

### Buttons

| Role | Look | How many |
|---|---|---|
| Main | Solid (theme colour) | One per screen or sheet |
| Secondary | Outline | Any |
| Tertiary | Plain text | Any |
| Delete, in a list or sheet | Red text, not solid | One |
| Delete, inside its own confirm | Solid red | One |

- Delete, Reset and Archive are always **labelled with words**, never a bare icon.
- Only something permanent uses red. A reversible action (archive, hide) never borrows it.
- **The delete red must never look like the theme colour.** Today it sits about 32° from the pink theme (`--rona` 355) at a similar lightness: check a delete button against a normal button in the pink theme, in light and dark, whenever buttons change. Never move `--destructive` or a theme hue toward the other.

### Confirm dialogs
- **Confirm only what can't be undone.** Removing an item from a list (a zikir, a list entry) happens straight away and shows a toast naming it, with **Buat asal / Undo** for about 5 seconds; no confirm step. A confirm dialog is for things that delete records or an account (delete a habit with its history, delete account). Owner decided 7 Dec 2026.
- **The title names the thing:** "Padam penanda?" / "Delete bookmark?", never "Anda pasti?" / "Are you sure?".
- **The body says what changes, then what doesn't change.** The second line (smaller, muted) is what makes a safe action feel safe: "Kiraan qada anda tidak terjejas." / "Your qada counts are not affected."
- Footer: Batal / Cancel as outline, the action solid (solid red if it deletes).

### Asking for something on Hari ini
- **At most one card that asks the user for something** (sign in, turn on azan, allow location, rate the app). Two stacked feels like a survey and the second gets ignored. Decide the order, first match wins.
- A quiet permanent signpost (like a footer link) is not an asking card.

### Empty states
- **Every list that can be empty gets a line saying why it's empty and what to do next**, in both languages. Example: "Belum ada qada direkodkan. Tambah apabila anda teringat." / "No qada recorded yet. Add one when you remember."
- Include the empty states you create yourself (everything filtered out, a search with no match).

---

## 12. Checklist for every UI change

- [ ] The screen answers its one question first.
- [ ] It fits warm character: colour only with meaning, and no colour works alone.
- [ ] It uses the tokens (`--rona`, `--wN`, `WARNA_WAKTU`, `WARNA_SEKSYEN`, `kad`), never a colour picked by position, and the type scale, with no hard-coded colours or one-off sizes.
- [ ] It is the same on web, Android and iOS, with iOS as the reference.
- [ ] It works with every theme hue, and in light and dark mode. Light mode is designed and screenshotted first (that is what the store shows); dark must pass the same check.
- [ ] Every string is in BM and EN, short and kind, with no em dash; errors say whether anything changed.
- [ ] It keeps the category conventions in section 1, and does not break our four ways of standing out.
- [ ] Fraunces only on titles and big numbers; glass only on things that float; one main action.
- [ ] Buttons, confirms, asking cards and empty states follow section 11; delete still looks different from the theme colour in the pink theme.
- [ ] Screenshotted and audited against the `refactoring-ui` skill.
- [ ] Reviewed with `/unslop-anything review` (the changed screen); fix what it finds or note why not.
