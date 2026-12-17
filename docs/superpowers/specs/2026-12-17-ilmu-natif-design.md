# Learning pages in the apps (parity phase 2A)

**Status:** approved by the owner, 17 Dec 2026. Website, iOS and Android.

## Why
The apps open Rukun Solat, Syarat Wajib Solat, Syarat Sah Solat and Pembatal Solat as website pages. Parity with the web means native screens, and the content must never drift between the three clients.

## What
1. **One content source:** `lib/ilmu.ts` holds the four pages' content in BM and EN: titles, ledes, list items (Rukun: name, type fi'li/qauli/qalbi, optional note; Syarat Wajib: name, optional note; Syarat Sah: name, desc, optional quote {text, source}; Pembatal: plain strings), and page-level notes (Rukun tama'ninah footnote). The four web pages read from it with no visible change.
2. **Generator:** `scripts/fixtur-natif.ts` (or a sibling script it calls) also writes `ilmu.json` to the iOS app bundle resources and Android assets. The same run as the existing fixtures.
3. **Native screens:** four screens on iOS and Android matching the web layout, following DESIGN.md: Rukun with filter pills (All / Fi'li / Qauli / Qalbi) and a type badge per item plus the footnote; Syarat Sah as one card per condition with the dalil in a tinted block; Syarat Wajib and Pembatal as numbered lists (notes shown as on the web).
4. **Lagi tab:** the four items open the native screens instead of the website (no "opens website" hint for them).
5. **Tests:** each app loads `ilmu.json` and checks all four pages exist with non-empty BM and EN content, same item counts in both languages.

## Approaches
- **Shared content source (chosen).** Edit once, three clients stay identical.
- Copying text into each app by hand: faster now, drifts on the first edit.

## Non-goals
No new content, no change to the website's look.
