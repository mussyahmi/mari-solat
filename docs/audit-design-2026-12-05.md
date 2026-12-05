# DESIGN.md check, 5 December 2026

The web, Android and iOS apps, checked against DESIGN.md. **H** means users clearly see it; **L** means minor.

## A. Decisions for the owner
1. **Qada Cabaran leaderboard** (web only): `app/qada-solat/page.tsx` has "Tangga peserta" / "Leaderboard", which ranks qada counts, streaks and active days. DESIGN.md §10 says there are no public scores or leaderboards.
2. **Qada streak reset wording** (web): "Terlepas dua hari berturut-turut, streak semasa kembali ke sifar" ("Miss two days in a row and your current streak goes back to zero"). This goes against "encourage, don't shame".
3. **Text smaller than 12** (10/11 px labels on all three apps: status pills, sun-path labels, weekday letters, tab labels). Either raise them to 12, or add one documented "micro" size.
4. **Off-scale hero sizes:** the sky card headline is 28 on all three apps, and the Kiblat bearing is 88. Either move them onto the scale, or list them as allowed hero sizes.

## B. Same problem on all three apps (fix in parallel)
| # | Rule | Problem | Where |
|---|---|---|---|
| 1 | §7, §11 | The privacy notice card on Hari ini uses **glass on an in-page card**, has a **solid "Baca" button**, and can **stack with the sign-in card** | web `components/NotisPrivasi.tsx:54,78`, `app/page.tsx:335`; Android `hariini/HariIniSkrin.kt:249-329`; iOS `HariIni/HariIniSkrin.swift:83-179` |
| 2 | §3 grey on colour | Jejak summary line at 70% on the gradient | web `app/amalan/page.tsx:630`; Android `JejakSkrin.kt:340`; iOS `JejakSkrin.swift:275` |
| 3 | §3 grey on colour | Kiblat: tile labels, the "Jika ragu" body, and the facing card's text stays grey on primaryContainer | Android `KiblatSkrin.kt:166,245,251,309,328`; iOS `KiblatSkrin.swift:208,268,277,297` |
| 4 | §3 grey on colour | Grey Dhuha info icon on the prayer tint; web prayer times muted on the tint; web habit subtitle muted on the done tint | iOS `HariIniSkrin.swift:589`; Android `HariIniSkrin.kt:695`; web `SenaraiSolat.tsx:163`, `app/amalan/page.tsx:1040` |
| 5 | §3 colour alone | 30-day strip dots (full/partial/none) differ by colour only | web `app/amalan/page.tsx:944`; Android `JejakSkrin.kt:378-405`; iOS `JejakSkrin.swift:326-338` |
| 6 | §3 colour alone | Prayed prayer pills have no tick (web hides ✓ on phones) | web `StatusHariIni.tsx:127`, `SenaraiSolat.tsx:157`; Android `HariIniSkrin.kt:820-845`; iOS `HariIniSkrin.swift:756-767` |
| 7 | §11 empty states | `jejak_kosong`, `jejak_tiada_jadual` and zone search with no match give no next step | all three |
| 8 | §10 errors | `jejak_gagal_simpan` / `jejak_gagal_muat` don't say whether anything changed | Android, iOS (web `gagal*` in amalan and qada too) |
| 9 | §11 confirm | The delete-account body doesn't say what stays; Cancel isn't an outline button | Android `TetapanSkrin.kt:436`; iOS `TetapanSkrin.swift:57`; web n/a |
| 10 | §5 touch | `ButangPil` is 40 high, `CipTogol` 34, sky-card chips and the "Tukar" link about 20-28, plus small text links | Android (needs 48dp), iOS (44pt), web check same |
| 11 | §5 one main action | Tetapan: zone, sign-in and re-detect all solid or tonal | Android `TetapanSkrin.kt:216-360`; iOS `TetapanSkrin.swift:90,249` |
| 12 | §6 shape, §5 spacing (Android) | 28dp corners on cards (should be 24 / 16 for tiles); 16dp between cards (should be 12); sky card padding 16 (should be 20) | Android only, compare with iOS first |

## C. Web only
- **H** Bare-icon delete/remove in Jejak Ibadah: `app/amalan/page.tsx:777,841,976,1348`, `GridAmalan.tsx:135`.
- **H** Tasbih reset says "Pasti?" / "Sure?": `app/tasbih/page.tsx:41,61,379`.
- **H** The amalan delete confirm and the qada chat delete confirm have no "what doesn't change" line, and Cancel isn't outline.
- **M** BorangAmalan delete shows muted text, then solid red beside solid Simpan.
- **M** One-off sizes: `HeroLangit.tsx:138` `text-[1.75rem]`, `KadPeringatan.tsx:107` 15px/17px.
- **M** Qada errors: "Gagal menyimpan." etc.

## Clean on all three
- No em dash, no emoji, and no "!" outside the praise lines.
- No missing translations.
- Extra-bold only on the two allowed lines.
- No count-up numbers, and no strong colour as a large background.
- Red only for delete and errors.

## Owner decisions (5 Dec)
- A1 Leaderboard: **make it private.** Keep the challenge; show only your own progress plus group totals (number of participants, total qada together). No ranking of people.
- A2 Streak: **reword kindly.** Keep the streak, no "kembali ke sifar"; word it around starting again.
- A3 Tiny text: **micro size 11** for tiny labels only (DESIGN.md §4); 10px goes up to 11.
- A4 Hero sizes: **allowed** (28 sky headline, 88 Kiblat bearing; DESIGN.md §4). No change.
- My call: a short yes/no confirm uses the platform's centred alert (iOS `.alert`), so Android `AlertKaca` stays centred (DESIGN.md §7 exception).
- Item B12 (Android corners/spacing): match iOS exactly; only change where Android differs from iOS.
