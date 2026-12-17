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

/** "Tamat awal": tamat jadi hari ini. null bermakna rekod dipadam (belum bermula). */
export function tamatAwal(u: Uzur, hariIni: string): Uzur | null {
  if (hariIni < u.mula) return null;
  if (u.tamat < hariIni) return u;
  return { ...u, tamat: hariIni };
}

/** Rekod yang hari terakhirnya ialah tarikh ini (untuk nota solat yang masih wajib). */
export function hariTerakhir(senarai: Uzur[], s: string): Uzur | undefined {
  return senarai.find(u => u.tamat === s);
}
