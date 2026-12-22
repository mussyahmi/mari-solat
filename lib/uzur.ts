import { localDateStr } from '@/lib/qada';

/**
 * Uzur syar'i (haid / nifas): julat tarikh di mana amalan Solat tidak dinilai.
 * Tarikh ialah 'YYYY-MM-DD' tempatan, julat inklusif. Port yang sama wujud di
 * iOS dan Android; fixtur pariti (scripts/fixtur-natif.ts) menjaga ketiganya selari.
 */

export type JenisUzur = 'haid' | 'nifas';
export type Uzur = { id: string; jenis: JenisUzur; mula: string; tamat: string };

/** Panjang lalai, inklusif: tamat = mula + panjang - 1. */
export const PANJANG_LALAI: Record<JenisUzur, number> = { haid: 7, nifas: 40 };
/** Had paling panjang (nifas terpanjang dalam mazhab Syafi'i); menghalang salah taip tahun. */
export const PANJANG_MAKS = 60;

/* Tidak guna tambahHari dari lib/amalan supaya tiada import bulat. */
function tambah(s: string, n: number) {
  const d = new Date(s + 'T12:00:00');
  d.setDate(d.getDate() + n);
  return localDateStr(d);
}

/** Rekod uzur yang meliputi tarikh ini, jika ada. */
export function uzurPada(senarai: Uzur[], s: string): Uzur | undefined {
  return senarai.find(u => u.mula <= s && s <= u.tamat);
}

export function tamatLalai(jenis: JenisUzur, mula: string): string {
  return tambah(mula, PANJANG_LALAI[jenis] - 1);
}

export function sahUzur(u: Pick<Uzur, 'jenis' | 'mula' | 'tamat'>, hariIni: string): boolean {
  if (u.jenis !== 'haid' && u.jenis !== 'nifas') return false;
  if (u.mula > hariIni || u.mula > u.tamat) return false;
  return u.tamat <= tambah(u.mula, PANJANG_MAKS - 1);
}

/** Id rekod lain yang bertindih dengan `baru` (rekod itu sendiri dikecualikan). */
export function bertindih(senarai: Uzur[], baru: Uzur): string[] {
  return senarai
    .filter(a => a.id !== baru.id && a.mula <= baru.tamat && baru.mula <= a.tamat)
    .map(a => a.id);
}

/** "Tamat awal": uzur berakhir semalam, jadi hari ini kembali bersih. null bermakna rekod dipadam (bermula hari ini atau kemudian). */
export function tamatAwal(u: Uzur, hariIni: string): Uzur | null {
  const semalam = tambah(hariIni, -1);
  const tamat = u.tamat < semalam ? u.tamat : semalam;
  if (tamat < u.mula) return null;
  return { ...u, tamat };
}

/** Rekod yang berakhir semalam: hari ini hari pertama bersih (untuk nota solat yang masih wajib). */
export function hariSelepasUzur(senarai: Uzur[], s: string): Uzur | undefined {
  const semalam = tambah(s, -1);
  return senarai.find(u => u.tamat === semalam);
}

/** Medan pada dokumen Firestore users/{uid}: true bermakna butang Haid / Nifas disembunyikan. */
export const MEDAN_SEMBUNYI_UZUR = 'sembunyiUzur';

/**
 * Patutkah butang Haid / Nifas dipaparkan? Hari dalam satu rekod sentiasa
 * memaparkannya supaya rekod itu boleh diurus walau butang disembunyikan.
 * `sembunyi` belum dimuat (undefined) dikira dipaparkan.
 */
export function tunjukButangUzur(sembunyi: boolean | undefined, hariDalamRekod: boolean): boolean {
  return !sembunyi || hariDalamRekod;
}
