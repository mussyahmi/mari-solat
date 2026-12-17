import { BULAN_PENDEK, type Bahasa } from '@/lib/bahasa';

/**
 * Jenis, pemalar dan pengiraan tulen untuk Qada Solat.
 *
 * Semuanya sebelum ini berada dalam app/qada-solat/page.tsx, fail 1,508 baris
 * yang menggabungkan pengiraan, panggilan Firestore dan susun atur dalam satu
 * komponen. Bahagian tulen dipindahkan ke sini supaya ia boleh dibaca dan
 * diuji tanpa memuatkan keseluruhan halaman.
 */

export const PRAYERS = ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] as const;
export type Prayer = typeof PRAYERS[number];
export type QadaCounts = Record<Prayer, number>;

export const DEFAULT: QadaCounts = { subuh: 0, zohor: 0, asar: 0, maghrib: 0, isyak: 0 };

// ─── Helpers ──────────────────────────────────────────────────────────────────

export function localDateStr(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function todayStr() { return localDateStr(new Date()); }

export function monthKey(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

export function daysBetween(a: string, b: string): number {
  if (!a || !b) return 999;
  const dateA = new Date(a + 'T00:00:00');
  const dateB = new Date(b + 'T00:00:00');
  return Math.round((dateB.getTime() - dateA.getTime()) / 86400000);
}

export function formatMalayDateTime(iso: string, bahasa: Bahasa = 'ms') {
  const d = new Date(iso);
  const h = d.getHours();
  const m = String(d.getMinutes()).padStart(2, '0');
  const period = h < 12 ? 'AM' : 'PM';
  return `${d.getDate()} ${BULAN_PENDEK[bahasa][d.getMonth()]}, ${h % 12 || 12}:${m} ${period}`;
}

export function formatMalayDate(date: Date, bahasa: Bahasa = 'ms') {
  return `${date.getDate()} ${BULAN_PENDEK[bahasa][date.getMonth()]} ${date.getFullYear()}`;
}

const ms = {
  esok: 'Esok',
  hari: (n: number) => `${n} hari lagi`,
  bulanHari: (mo: number, d: number) => `${mo} bulan ${d} hari lagi`,
  bulan: (mo: number) => `${mo} bulan lagi`,
  tahunBulan: (yr: number, mo: number) => `${yr} tahun ${mo} bulan lagi`,
  tahun: (yr: number) => `${yr} tahun lagi`,
};
const en: typeof ms = {
  esok: 'Tomorrow',
  hari: (n: number) => `${n} ${n === 1 ? 'day' : 'days'} to go`,
  bulanHari: (mo: number, d: number) => `${mo} ${mo === 1 ? 'month' : 'months'} ${d} ${d === 1 ? 'day' : 'days'} to go`,
  bulan: (mo: number) => `${mo} ${mo === 1 ? 'month' : 'months'} to go`,
  tahunBulan: (yr: number, mo: number) => `${yr} ${yr === 1 ? 'year' : 'years'} ${mo} ${mo === 1 ? 'month' : 'months'} to go`,
  tahun: (yr: number) => `${yr} ${yr === 1 ? 'year' : 'years'} to go`,
};
const LABEL_SIAP = { ms, en };

/** Unit untuk nombor besar anggaran (sama corak dengan kadar harian dan streak: nombor + unit). */
const UNIT_SIAP = {
  ms: { hari: () => 'hari', bulan: () => 'bulan', tahun: () => 'tahun' },
  en: {
    hari: (n: number) => (n === 1 ? 'day' : 'days'),
    bulan: (n: number) => (n === 1 ? 'month' : 'months'),
    tahun: (n: number) => (n === 1 ? 'year' : 'years'),
  },
};

export type Anggaran = {
  /** Ayat penuh, cth. "11 tahun 3 bulan lagi": untuk pembaca skrin. */
  label: string;
  /** Nombor besar dalam unit terbesar yang penuh, cth. 11. */
  nilai: number;
  /** Unit bagi `nilai`, cth. "tahun". */
  unit: string;
  date: string;
};

export function estimateCompletion(total: number, rate: number, bahasa: Bahasa = 'ms'): Anggaran | null {
  if (total <= 0 || rate <= 0) return null;
  const t = LABEL_SIAP[bahasa];
  const u = UNIT_SIAP[bahasa];
  const days = Math.ceil(total / rate);
  const date = new Date();
  date.setDate(date.getDate() + days);
  let label: string, nilai: number, unit: string;
  if (days < 30) {
    label = days === 1 ? t.esok : t.hari(days);
    nilai = days; unit = u.hari(days);
  } else if (days < 365) {
    const mo = Math.floor(days / 30), rem = days % 30;
    label = rem > 0 ? t.bulanHari(mo, rem) : t.bulan(mo);
    nilai = mo; unit = u.bulan(mo);
  } else {
    // Pada skala tahun, baki hari ialah ketepatan palsu — kadar harian itu
    // sendiri berubah jauh lebih kerap daripada itu. Dua unit sudah memadai.
    // Dikira daripada jumlah bulan supaya baki tidak pernah menjadi "12 bulan"
    // (365 hari ÷ 30 boleh memberi 12); 12 bulan digulung ke tahun berikutnya.
    const bulan = Math.round(days / 30.44);
    const yr = Math.floor(bulan / 12), mo = bulan % 12;
    label = mo > 0 ? t.tahunBulan(yr, mo) : t.tahun(yr);
    nilai = yr; unit = u.tahun(yr);
  }
  return { label, nilai, unit, date: formatMalayDate(date, bahasa) };
}

// ─── Segerak langsung ─────────────────────────────────────────────────────────
// Keputusan tulen untuk pendengar `onSnapshot` pada `users/{uid}/qada/counts`. Sama dengan SegerakQada.swift (Teras iOS)
// dan SegerakQada.kt (Android).

/**
 * Apa yang dibuat dengan satu snapshot dokumen yang tiba:
 * - `abai`: gema tulisan sendiri, atau "tiada dokumen" daripada cache sahaja;
 * - `sandaran`: daripada cache sebelum pelayan menjawab (mungkin lapuk), disimpan
 *   jika pelayan tidak menjawab;
 * - `tahan`: simpanan sedang berjalan, atau baki sedang ditaip; yang terkini
 *   digunakan selepas itu;
 * - `guna`: gunakan sekarang (seperti muat).
 */
export type TindakanSnapshot = 'abai' | 'sandaran' | 'tahan' | 'guna';

export function tindakanSnapshot(o: {
  wujud: boolean; tulisanTempatan: boolean; dariCache: boolean; cacheDiterima: boolean;
  menyimpan: boolean; menaip: boolean;
}): TindakanSnapshot {
  if (o.tulisanTempatan) return 'abai';
  if (o.dariCache && !o.wujud) return 'abai';
  if (o.dariCache && !o.cacheDiterima) return 'sandaran';
  if (o.menyimpan || o.menaip) return 'tahan';
  return 'guna';
}

/**
 * Streak mati ditulis semula sebagai 0 hanya daripada data pelayan (cache lapuk
 * akan menimpa log peranti lain), dan sekali sahaja bagi setiap dokumen mentah.
 */
export function patutTulisSemula(tulisSemula: boolean, dariCache: boolean, mentah: string, terakhir: string | null): boolean {
  return tulisSemula && !dariCache && mentah !== terakhir;
}

/**
 * Masa menunggu pelayan selepas pendengar dipasang, sebelum cache digunakan. Sama
 * dengan masa SDK Firestore memutuskan ia luar talian (kira-kira 10 saat).
 */
export const MS_TUNGGU_PELAYAN = 10_000;

/**
 * Pelayan tidak menjawab dalam masa menunggu (biasanya luar talian):
 * - `gunaSandaran`: guna dokumen daripada cache;
 * - `gagal`: belum pernah dimuat dan tiada cache ("Cuba lagi"); pendengar terus menunggu;
 * - `tunggu`: data yang dimuat kekal dipaparkan, tetapi kawalan kekal dimatikan
 *   sehingga pelayan menjawab (dokumen tiada ketika terakhir dilihat).
 */
export function tamatSegerak(adaSandaran: boolean, rekodDimuat: boolean): 'gunaSandaran' | 'gagal' | 'tunggu' {
  if (adaSandaran) return 'gunaSandaran';
  return rekodDimuat ? 'tunggu' : 'gagal';
}

/** Hari baharu semasa halaman terbuka: pasang semula pendengar (tidak semasa simpanan atau menaip). */
export function patutPasangSemula(hariPasang: string, hariIni: string, menyimpan: boolean, menaip: boolean): boolean {
  return hariPasang !== hariIni && !menyimpan && !menaip;
}

export type RekodQadaWeb = {
  counts: QadaCounts;
  dailyRate: number;
  initialTotal: number;
  streak: number;
  lastLogDate: string;
  lastUpdatedPrayer: string | null;
  lastUpdatedAt: string;
  todayLog: QadaCounts;
  preLogCounts: QadaCounts | null;
};

/**
 * Blok muat: dokumen `qada/counts` mentah kepada keadaan halaman untuk [today].
 * Streak mati jika terputus (bulan lain atau jarak > 2 hari); log hari ini dibuang
 * jika bukan hari ini. `tulisSemula` bila streak perlu ditulis semula sebagai 0.
 * Tiada dokumen (`null`): nilai lalai, tiada tulisan.
 */
export function muatRekodWeb(data: Record<string, unknown> | null, today: string): { rekod: RekodQadaWeb; tulisSemula: boolean } {
  if (!data) {
    return {
      rekod: {
        counts: DEFAULT, dailyRate: 1, initialTotal: 0, streak: 0, lastLogDate: '',
        lastUpdatedPrayer: null, lastUpdatedAt: '', todayLog: DEFAULT, preLogCounts: null,
      },
      tulisSemula: false,
    };
  }
  const storedLastLog = typeof data.lastLogDate === 'string' ? data.lastLogDate : '';
  const storedStreak = typeof data.streak === 'number' ? data.streak : 0;
  const diff = daysBetween(storedLastLog, today);
  const sameMonth = storedLastLog.startsWith(today.slice(0, 7));
  const streakAlive = sameMonth && diff <= 2;
  const hariIni = storedLastLog === today && !!data.todayLog && typeof data.todayLog === 'object';
  return {
    rekod: {
      counts: { ...DEFAULT, ...(data as QadaCounts) },
      dailyRate: typeof data.dailyRate === 'number' ? data.dailyRate : 1,
      initialTotal: typeof data.initialTotal === 'number' ? data.initialTotal : 0,
      streak: streakAlive ? storedStreak : 0,
      lastLogDate: storedLastLog,
      lastUpdatedPrayer: typeof data.lastUpdatedPrayer === 'string' ? data.lastUpdatedPrayer : null,
      lastUpdatedAt: typeof data.lastUpdatedAt === 'string' ? data.lastUpdatedAt : '',
      todayLog: hariIni ? { ...DEFAULT, ...(data.todayLog as QadaCounts) } : DEFAULT,
      preLogCounts: hariIni && data.preLogCounts && typeof data.preLogCounts === 'object'
        ? { ...DEFAULT, ...(data.preLogCounts as QadaCounts) }
        : null,
    },
    tulisSemula: !streakAlive && storedStreak > 0,
  };
}
