import { SLOT, LABEL_SLOT, type Slot } from '@/lib/amalan';
import { BULAN_PENDEK, type Bahasa } from '@/lib/bahasa';
import type { QadaCounts } from '@/lib/qada';
import { uzurPada, type Uzur } from '@/lib/uzur';

/**
 * Qada automatik: solat yang tidak ditanda pada hari yang sudah selesai dalam
 * Jejak Ibadah masuk ke Qada dengan sendirinya, dan keluar semula bila ditanda.
 * Fungsi tulen sahaja; tiada Firestore, tiada UI. Tarikh 'YYYY-MM-DD' (waktu
 * Malaysia) dibandingkan sebagai teks. Port yang sama wujud di iOS dan Android.
 */

export type TetapanQadaAuto = { hidup: boolean; mula: string };
export type LejarQadaAuto = {
  ditambah: Record<string, Slot[]>;
  baru: Record<string, Slot[]>;
  diselesaikanHingga: string | null;
};
export const LEJAR_KOSONG: LejarQadaAuto = { ditambah: {}, baru: {}, diselesaikanHingga: null };

const MS_HARI = 86_400_000;

/** Tambah n hari pada tarikh teks, tanpa bergantung pada zon masa mesin. */
function tambahHari(s: string, n: number): string {
  const [y, m, d] = s.split('-').map(Number);
  return new Date(Date.UTC(y, m - 1, d) + n * MS_HARI).toISOString().slice(0, 10);
}

/** Hari terakhir yang sudah selesai: semalam sebaik Subuh hari ini (atau 06:30 jika tidak diketahui) bermula, jika belum kelmarin. */
export function selesaiHingga(hariIni: string, subuhHariIni: Date | null, kini: Date): string {
  const had = subuhHariIni ?? new Date(`${hariIni}T06:30:00+08:00`);
  return tambahHari(hariIni, kini.getTime() >= had.getTime() ? -1 : -2);
}

export type Rancangan = {
  tambah: Record<string, Slot[]>;
  buang: Record<string, Slot[]>;
  lejar: LejarQadaAuto;
};

const ikutSlot = (s: Iterable<Slot>): Slot[] => {
  const set = new Set(s);
  return SLOT.filter(x => set.has(x));
};
const simpan = (m: Record<string, Slot[]>, d: string, s: Slot[]) => {
  if (s.length) m[d] = s;
};

export function rancangQadaAuto(p: {
  tetapan: TetapanQadaAuto | null;
  lejar: LejarQadaAuto;
  logSolat: Record<string, Slot[]>;
  uzur: Uzur[];
  mulaSolat: string | null;
  hingga: string;
}): Rancangan {
  const { tetapan, lejar, logSolat, uzur, mulaSolat, hingga } = p;
  if (!tetapan || !tetapan.hidup || mulaSolat === null) return { tambah: {}, buang: {}, lejar };

  const mula = tetapan.mula > mulaSolat ? tetapan.mula : mulaSolat;
  const sasaran = (d: string): Slot[] => {
    if (d < mula || d > hingga || uzurPada(uzur, d)) return [];
    const ditanda = new Set(logSolat[d] ?? []);
    return SLOT.filter(s => !ditanda.has(s));
  };

  const tarikh = new Set<string>(Object.keys(lejar.ditambah));
  for (let d = mula; d <= hingga; d = tambahHari(d, 1)) tarikh.add(d);

  const tambah: Record<string, Slot[]> = {};
  const buang: Record<string, Slot[]> = {};
  const ditambah: Record<string, Slot[]> = {};
  const baru: Record<string, Slot[]> = {};
  const lama = lejar.ditambah;

  for (const d of [...tarikh].sort()) {
    if (d > hingga) {
      // Di luar tetingkap: biarkan seperti sedia ada.
      if (lama[d]) ditambah[d] = lama[d];
      continue;
    }
    const sas = sasaran(d);
    const ada = new Set(lama[d] ?? []);
    const sasSet = new Set(sas);
    simpan(tambah, d, sas.filter(s => !ada.has(s)));
    simpan(buang, d, ikutSlot([...ada].filter(s => !sasSet.has(s))));
    simpan(ditambah, d, sas);
  }

  const gabung = new Set(Object.keys(lejar.baru).concat(Object.keys(tambah)));
  for (const d of [...gabung].sort()) {
    const keluar = new Set(buang[d] ?? []);
    simpan(baru, d, ikutSlot([...(lejar.baru[d] ?? []), ...(tambah[d] ?? [])].filter(s => !keluar.has(s))));
  }

  return { tambah, buang, lejar: { ditambah, baru, diselesaikanHingga: hingga } };
}

const kira = (m: Record<string, Slot[]>) => Object.values(m).reduce((a, s) => a + s.length, 0);

export function terapkanKiraan(
  counts: QadaCounts,
  initialTotal: number,
  r: Rancangan,
): { counts: QadaCounts; initialTotal: number } {
  const hasil: QadaCounts = { ...counts };
  for (const s of SLOT) {
    let delta = 0;
    for (const sl of Object.values(r.tambah)) if (sl.includes(s)) delta++;
    for (const sl of Object.values(r.buang)) if (sl.includes(s)) delta--;
    hasil[s] = Math.max(0, counts[s] + delta);
  }
  // initialTotal bergerak ikut perubahan sebenar kiraan (kiraan tidak turun bawah 0).
  const jumlah = (c: QadaCounts) => SLOT.reduce((a, s) => a + c[s], 0);
  return { counts: hasil, initialTotal: Math.max(0, initialTotal + jumlah(hasil) - jumlah(counts)) };
}

const TEKS = {
  ms: {
    semalam: 'semalam',
    pada: (t: string) => `pada ${t}`,
    satu: (w: string, bila: string) => `${w} ${bila} tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah.`,
    banyak: (n: number) => `${n} solat yang tidak ditanda ditambah ke qada.`,
    buang: (w: string, t: string) => `${w} ${t} dikeluarkan dari qada`,
  },
  en: {
    semalam: 'yesterday',
    pada: (t: string) => `on ${t}`,
    satu: (w: string, bila: string) => `${w} ${bila} wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker.`,
    banyak: (n: number) => `${n} unticked prayers were added to qada.`,
    buang: (w: string, t: string) => `${w} on ${t} removed from qada`,
  },
};

function tarikhPendek(d: string, bahasa: Bahasa): string {
  const [, m, h] = d.split('-').map(Number);
  return `${h} ${BULAN_PENDEK[bahasa][m - 1]}`;
}

export function teksNotis(baru: Record<string, Slot[]>, hariIni: string, bahasa: Bahasa): string | null {
  const n = kira(baru);
  if (n === 0) return null;
  const t = TEKS[bahasa];
  if (n > 1) return t.banyak(n);
  const [d, [slot]] = Object.entries(baru).filter(([, s]) => s.length)[0];
  const bila = d === tambahHari(hariIni, -1) ? t.semalam : t.pada(tarikhPendek(d, bahasa));
  return t.satu(LABEL_SLOT[slot], bila);
}

export function teksBuang(tarikh: string, slot: Slot, bahasa: Bahasa): string {
  return TEKS[bahasa].buang(LABEL_SLOT[slot], tarikhPendek(tarikh, bahasa));
}

/** Amalan Solat yang dipakai qada automatik: `susunan` terkecil (seri ikut urutan senarai). Satu-satunya pemilih. */
export function pilihSolat<T extends { jenis: string; susunan: number }>(senarai: T[]): T | undefined {
  return senarai.filter(a => a.jenis === 'solat').sort((a, b) => a.susunan - b.susunan)[0];
}

/** Benar jika [a] ialah amalan Solat yang dipakai qada automatik; [a] yang baru dicipta (belum dalam [senarai]) turut dikira. */
export function ialahSolatUtama<T extends { id: string; jenis: string; susunan: number }>(senarai: T[], a: T): boolean {
  return pilihSolat(senarai.some(x => x.id === a.id) ? senarai : [...senarai, a])?.id === a.id;
}

/** Tahun mula gelung log: tahun `mula` amalan; jika tidak boleh dibaca, tahun `hingga` (tidak pernah 0). */
export function tahunMulaLog(mula: string, hingga: string): number {
  const y = Number(mula.slice(0, 4));
  return Number.isFinite(y) && /^\d{4}/.test(mula) ? y : Number(hingga.slice(0, 4));
}

/** Gabung entri baharu dari lejar ke apa yang sudah dipaparkan (susunan waktu), tanpa menggantikan teks sedia ada. */
export function gabungDipaparkan(tunjuk: Record<string, Slot[]>, baru: Record<string, Slot[]>): Record<string, Slot[]> {
  const hasil: Record<string, Slot[]> = { ...tunjuk };
  for (const [tarikh, slot] of Object.entries(baru)) hasil[tarikh] = ikutSlot([...(hasil[tarikh] ?? []), ...slot]);
  return hasil;
}

/** Sembunyikan waktu yang sudah tiada dalam `ditambah` (cth. ditanda kemudian). */
export function tapisDitambah(tunjuk: Record<string, Slot[]>, ditambah: Record<string, Slot[]>): Record<string, Slot[]> {
  const kekal: Record<string, Slot[]> = {};
  for (const [tarikh, slot] of Object.entries(tunjuk)) {
    const s = slot.filter(x => (ditambah[tarikh] ?? []).includes(x));
    if (s.length) kekal[tarikh] = s;
  }
  return kekal;
}

