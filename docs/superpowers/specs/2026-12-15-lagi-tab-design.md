# Lagi tab and small parity gaps (apps follow the website)

**Status:** for owner approval, 15 Dec 2026. Phase 1 of the parity work before store launch. Phase 2 = the 10 pages built natively; phase 3 = Ibadah Tracker parity (own design).

## Why
The owner wants the iOS and Android apps to have everything the website has before the store launch. The parity audit (15 Dec) found the apps have no way to reach most website pages: their fifth tab is Settings and there is no menu. The website already solves this with a "Lagi" tab that opens the full grouped menu. **Owner decision (15 Dec): on navigation the apps follow the website** (an exception to "iOS is the reference"; recorded in DESIGN.md).

## Goals
1. **Lagi tab in both apps.** The fifth tab becomes **Lagi / More**, replacing **Tetapan**. Tab order: `Hari ini · Ibadah · Qada · Kiblat · Lagi`, the same as the website's phone bar.
2. **The Lagi screen mirrors the website drawer.** It uses the same groups, order and labels as `lib/nav.ts` (Waktu, Amalan, Ilmu Solat, Lain-lain), skipping entries that are already tabs (Waktu Solat, Qada Solat, Arah Kiblat, Jejak Ibadah). Below the groups, as on the website drawer footer, come: **Cari masjid berdekatan**, **Beri maklum balas** and the version line, which opens Apa yang baru.
   - **Native entries:** Tetapan (the existing Settings screen, pushed) and Peringatan (the existing Reminders screen).
   - **Entries that still open the website** (Kategori, Satu Pertiga Malam, Tasbih, Istighfar, the 4 Ilmu Solat pages, Apa yang baru, Privasi) keep opening it in the in-app browser, as they do today, until phase 2 replaces them one by one. Each row shows a small "opens website" mark until then.
3. **Cari masjid berdekatan** in the apps opens Google Maps searching "masjid" at the phone's current location, the same URL as the website (`https://www.google.com/maps/search/masjid/@lat,lng,15z`). It uses the existing location permission flow. If location is unavailable, it shows the website's error text.
4. **Beri maklum balas** opens `https://insigh.to/b/marisolat`, as the website does.
5. **Delete account wording.** The apps use the website's confirmation text, which mentions Qada records and the nickname.
6. **First open.** When no zone is saved, the apps ask for location once and detect the zone, as the website does, instead of waiting for a tap on "Detect".
7. **Zone picked or detected in Settings:** go back to Hari ini and show a short confirmation, as the website does.
8. **Hari ini loading skeleton** includes the "Today's status" block, matching the website.
9. **Keep the screen awake** while the app is open, as the installed website does (`components/WakeLock.tsx`). **My call:** apply it only while the app is in the foreground; the system still sleeps on lock.
10. **Website:** no navigation change is needed, since it already has Lagi. **Beri maklum balas** moves next to Cari masjid in the drawer footer so all three clients list the two together. "Buy me a coffee" stays website-only (**owner decision**).

## Non-goals
- Building the 10 pages natively (phase 2).
- Ibadah Tracker Overview and habit management (phase 3).
- Any donation link in the apps.

## Approaches considered
- **Apps follow the website: Lagi tab (chosen).** It scales to every page and matches what web users already know.
- **Cards on Today plus Settings.** No tab change, but Today grows long, and the website and apps would keep different navigation.
- **A sixth tab.** Too crowded at 360dp; the website has five.

## Left to the builder
- How the native list looks follows DESIGN.md: `kad` groups and per-item colour chips, matching the website drawer's order and labels. Icons use each platform's symbol set, matching the website's meaning.
- Strings come from the website, in BM and EN, with no em dash.
- The tab icon is the platform's "more / ellipsis" symbol, matching the website's Lagi icon.
