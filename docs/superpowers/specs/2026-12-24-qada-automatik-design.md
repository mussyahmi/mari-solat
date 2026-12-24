# Auto qada from the Ibadah Tracker: design

Owner request, 24 Dec 2026. Web, Android and iOS.

## Intent

Prayers missed in the Tracker should end up in Qada Solat without being entered twice. If the person ticks the prayer in the Tracker later, because they did pray it and forgot to tick, it comes off Qada again. Qada stays the one place that says "how many do I still owe".

## Decided by the owner

- **A switch on the Qada page**, off by default. People who never use the Tracker never get surprise debts.
- **From the day it is switched on, forward only.** Nothing from before is backfilled.
- **The person is told inside the app**, not by phone notification (DESIGN.md voice: no nagging):
  - when prayers are added, a quiet line the next time they open the Tracker or Qada;
  - when a tick removes one, a toast with Buat asal / Undo.

## Goals

- A prayer that was not ticked and is truly over is added to the matching Qada count once, and only once, whichever device notices first.
- Ticking that prayer later removes exactly what the app added, never a prayer the person entered by hand.
- Haid / Nifas days are never added, and adding a Haid / Nifas record later takes out any prayers already added for those days.

## Non-goals

- No push or local notifications.
- No change to how manual Qada works: +, −, the daily rate, the streak and "made up today".
- No backfill, no migration of old Tracker history.

## Anti-goals

- Shaming. Every message says what is still possible ("Dah solat? Tandakan dalam Jejak Ibadah"), never "you missed".
- Silent drift: Qada must never be removed for a prayer the app did not add, and never go below 0.

## How it works

### When a prayer counts as missed (my call)

A whole day is **settled** once the next day's Subuh time begins in the person's zone. On settling, every fard prayer of that day that is:

1. not ticked in the Solat habit's log,
2. on or after the switch-on date and on or after the Solat habit's start date,
3. not inside a Haid / Nifas record,

is added. Settling a whole day at once, rather than prayer by prayer, means a missed Asar shows up the next morning, not at Maghrib. That avoids needing past prayer times per prayer, and gives the person the evening to tick a prayer they forgot. If the next Subuh time is unknown (no cached times), the day settles at 06:30 local time the next day.

### What is stored (my call)

- `users/{uid}`: field `qadaAuto: { hidup: boolean, mula: 'YYYY-MM-DD' }`. Switching on sets `mula` to today; switching off sets `hidup: false` and keeps nothing else running.
- `users/{uid}/qada/auto`, one document holding:
  - `ditambah: { 'YYYY-MM-DD': Slot[] }`: exactly which prayers the app added, per date;
  - `diselesaikanHingga: 'YYYY-MM-DD'`: the last settled date, so a day is never settled twice;
  - `baru: { 'YYYY-MM-DD': Slot[] }`: added but not yet shown to the person (drives the notice).

All changes to `qada/counts` and `qada/auto` happen in **one Firestore transaction**, so two devices settling at the same moment add once. Firestore rules: same UID-only rule as the rest of `users/{uid}`.

### Adding

On opening the app, Tracker, Qada or Today, and when the clock passes Subuh, settle every unsettled day from `max(diselesaikanHingga + 1, mula)` up to the last day whose next Subuh has begun. Each added prayer raises its `counts[slot]` by 1 and `initialTotal` by 1, so the "20 tinggal 12" progress stays honest.

### Removing

- **A tick in the Tracker** for date D and prayer p, when `ditambah[D]` contains p: in the same write, take p off `ditambah[D]`, lower `counts[p]` by 1 (not below 0) and `initialTotal` by 1. Then show the toast: *"Asar 22 Dis dikeluarkan dari qada"* with **Buat asal**. Undo un-ticks the prayer and puts it back in Qada.
- **Un-ticking** a prayer on an already-settled date with the switch on adds it straight back, as if it had just been settled.
- **A Haid / Nifas record** that covers settled dates removes those dates' added prayers the same way.
- **When the count is already 0**, because the person logged it as made up, the tick only clears the ledger entry.

### Telling the person

- **Notice:** when `baru` is not empty, the Tracker (Today tab) and Qada page show one quiet line at the top: *"Asar semalam tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah."* For several prayers or days: *"3 solat yang tidak ditanda ditambah ke qada."* Showing it clears `baru`.
- **The switch, on the Qada page:** *"Tambah solat yang tidak ditanda ke qada secara automatik"*. Under it, one line: *"Bermula hari ini. Hari haid / nifas tidak dikira. Tandakan dalam Jejak Ibadah untuk mengeluarkannya semula."* All strings in BM and EN.

### Shared logic

The settling and removal rules are pure functions (inputs: Solat log, Haid / Nifas records, ledger, dates; output: what to add or remove), written once in `lib/` and mirrored in the apps. They are checked by shared fixtures through `scripts/fixtur-natif.ts`, as the prayer and page logic already is.

## Approaches considered

1. **Count every unticked prayer, always.** Rejected: surprise debts for people who don't use the Tracker.
2. **A switch, from that day forward.** Chosen by the owner.
3. **Ask each morning: "Prayed" or "Add to qada".** Rejected: an extra tap every day.

## Left to the builder

- The exact component placement of the switch and the notice, following DESIGN.md.
- Where the settle check runs on each platform (an app lifecycle hook, a page effect), as long as it is transactional.
