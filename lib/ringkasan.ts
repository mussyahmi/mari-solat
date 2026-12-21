import { localDateStr } from '@/lib/qada';
import { nilai, tambahHari, tarikhKe, type Amalan, type LogTahun, type Petak } from '@/lib/amalan';
import { BULAN, BULAN_PENDEK, type Bahasa } from '@/lib/bahasa';
import type { Uzur } from '@/lib/uzur';

export type Paparan = 'minggu' | 'bulan' | 'tahun';

/** Julat tarikh bagi satu paparan, `anjakan` tempoh ke belakang dari hari ini. */
export function julat(paparan: Paparan, anjakan: number, hariIni: string) {
  const d = tarikhKe(hariIni);
  if (paparan === 'minggu') {
    // Minggu bermula Isnin.
    const isnin = tambahHari(hariIni, -((d.getDay() + 6) % 7) - anjakan * 7);
    return { dari: isnin, hingga: tambahHari(isnin, 6) };
  }
  if (paparan === 'bulan') {
    const awal = new Date(d.getFullYear(), d.getMonth() - anjakan, 1, 12);
    const akhir = new Date(awal.getFullYear(), awal.getMonth() + 1, 0, 12);
    return { dari: localDateStr(awal), hingga: localDateStr(akhir) };
  }
  const y = d.getFullYear() - anjakan;
  return { dari: `${y}-01-01`, hingga: `${y}-12-31` };
}

export function tajukJulat(paparan: Paparan, dari: string, hingga: string, bahasa: Bahasa) {
  const a = tarikhKe(dari);
  const b = tarikhKe(hingga);
  const pendek = BULAN_PENDEK[bahasa];
  if (paparan === 'tahun') return String(a.getFullYear());
  if (paparan === 'bulan') return `${BULAN[bahasa][a.getMonth()]} ${a.getFullYear()}`;
  return `${a.getDate()} ${pendek[a.getMonth()]} – ${b.getDate()} ${pendek[b.getMonth()]}`;
}

export const lengkap = (p?: Petak) => p?.k === 'penuh' || p?.k === 'qada';

/** Hari berturut-turut yang lengkap, berakhir hari ini (atau semalam jika
    hari ini belum selesai — hari yang belum berakhir tidak memutuskannya). */
export function berturut(a: Amalan, log: LogTahun, hariIni: string, uzur: Uzur[]) {
  const dari = tambahHari(hariIni, -400) < a.mula ? a.mula : tambahHari(hariIni, -400);
  const { petak } = nilai(a, log, dari, hariIni, hariIni, uzur);
  let n = 0;
  for (let s = hariIni; s >= dari; s = tambahHari(s, -1)) {
    const p = petak[s];
    if (!p || p.k === 'tiada') continue;
    if (lengkap(p)) n++;
    else if (s === hariIni) continue;
    else break;
  }
  return n;
}

/** Grid keseluruhan: purata semua amalan yang perlu pada hari itu. `petakSemua`
    ialah peta petak setiap amalan untuk julat yang sama. */
export function keseluruhan(petakSemua: Record<string, Petak>[], dari: string, hingga: string, hariIni: string) {
  const hasil: Record<string, Petak> = {};
  for (let s = dari; s <= hingga; s = tambahHari(s, 1)) {
    const hari = petakSemua.map(n => n[s]).filter(p => p && p.k !== 'tiada') as Petak[];
    if (hari.length === 0) { hasil[s] = { k: 'tiada' }; continue; }
    const skor = hari.reduce((t, p) => t + (lengkap(p) ? 1 : p.k === 'separa' ? p.kadar : 0), 0) / hari.length;
    if (skor >= 1) hasil[s] = hari.some(p => p.k === 'qada') ? { k: 'qada', dilunas: 0 } : { k: 'penuh' };
    else if (skor > 0) hasil[s] = { k: 'separa', kadar: skor };
    else hasil[s] = s < hariIni ? { k: 'terlepas' } : { k: 'kosong' };
  }
  return hasil;
}

export function kira(petak: Record<string, Petak>, hariIni: string) {
  let perlu = 0, siap = 0;
  for (const [s, p] of Object.entries(petak)) {
    if (p.k === 'tiada' || s > hariIni) continue;
    // Hari ini hanya dikira apabila sudah lengkap — ia belum berakhir.
    if (s === hariIni && !lengkap(p)) continue;
    perlu++;
    if (lengkap(p)) siap++;
  }
  return { perlu, siap };
}

/** Peratus hari yang dikekalkan: jumlah siap per jumlah perlu merentas semua baris amalan. */
export function kadarSimpan(baris: { perlu: number; siap: number }[]) {
  const jumlah = baris.reduce((acc, k) => ({ perlu: acc.perlu + k.perlu, siap: acc.siap + k.siap }), { perlu: 0, siap: 0 });
  return jumlah.perlu ? Math.round((jumlah.siap / jumlah.perlu) * 100) : 0;
}
