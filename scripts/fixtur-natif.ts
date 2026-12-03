// Menjana fixtur pariti untuk aplikasi Android daripada logik web (lib/amalan.ts).
// Jalankan: npx tsx scripts/fixtur-natif.ts
process.env.TZ = 'Asia/Kuala_Lumpur';

import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import {
  nilai, bakiSebelum, tambahHari,
  type Amalan, type LogTahun, type Nilaian,
} from '@/lib/amalan';

const HARI_INI = '2026-12-02';
const KELUAR = [
  'android/app/src/test/resources/fixtur/amalan.json',
  'ios/Teras/Tests/TerasTests/Resources/fixtur/amalan.json',
];

type Kes = {
  nama: string;
  amalan: Amalan;
  log: LogTahun;
  dari: string;
  hingga: string;
  jangka: Nilaian & { bakiSebelumHariIni: number };
};

/** Gabung dokumen setiap tahun menjadi satu peta mengikut tarikh. */
function gabung(...tahun: LogTahun[]): LogTahun {
  const hasil: LogTahun = Object.assign({}, ...tahun);
  return Object.fromEntries(Object.entries(hasil).sort(([a], [b]) => (a < b ? -1 : 1)));
}

function susunKunci<T>(o: Record<string, T>): Record<string, T> {
  return Object.fromEntries(Object.entries(o).sort(([a], [b]) => (a < b ? -1 : 1)));
}

function bina(nama: string, amalan: Amalan, log: LogTahun, dari: string, hingga: string): Kes {
  const h = nilai(amalan, log, dari, hingga, HARI_INI);
  return {
    nama, amalan, log, dari, hingga,
    jangka: {
      petak: susunKunci(h.petak),
      bakiMasuk: susunKunci(h.bakiMasuk),
      bakiSebelumHariIni: bakiSebelum(amalan, log, HARI_INI, HARI_INI),
    },
  };
}

const jumlah = (n: number) => ({ jumlah: n });
const slotPenuh = (bil: number) => Array.from({ length: bil }, (_, i) => `z${i + 1}`);

/* 1. Quran dengan baki dan satu hari melunaskan (qada) */
const quranBaki = bina('quran-baki', {
  id: 'q1', nama: 'Membaca Al-Quran', jenis: 'sasaran', sasaran: 2, unit: 'muka surat',
  quran: true, warna: 0, mula: '2026-11-20', susunan: 2,
}, gabung({
  '2026-11-20': jumlah(1),
  '2026-11-22': jumlah(2),
  '2026-11-23': jumlah(1),
  '2026-11-24': jumlah(5),
  '2026-11-26': jumlah(2),
  '2026-11-27': jumlah(1),
  '2026-11-29': jumlah(1),
  '2026-12-01': jumlah(1),
}), '2026-11-20', HARI_INI);

/* 2. Quran merentas tahun: baki dibawa dari Disember 2025 */
const quranRentas = bina('quran-rentas-tahun', {
  id: 'q2', nama: 'Quran', jenis: 'sasaran', sasaran: 2, unit: 'muka surat',
  quran: true, warna: 0, mula: '2025-12-28', susunan: 2,
}, gabung(
  { '2025-12-29': jumlah(1) },
  { '2026-01-02': jumlah(3) },
), '2026-11-03', HARI_INI);

/* 3. Sedekah: sasaran bukan Quran, tiada baki */
const sedekah = bina('sedekah-tanpa-baki', {
  id: 's1', nama: 'Sedekah', jenis: 'sasaran', sasaran: 3, unit: 'kali',
  warna: 3, mula: '2026-11-20', susunan: 3,
}, gabung({
  '2026-11-20': jumlah(1),
  '2026-11-21': jumlah(0),
  '2026-11-22': jumlah(3),
  '2026-11-24': jumlah(2),
  '2026-11-25': jumlah(7),
  '2026-12-01': jumlah(1),
}), '2026-11-20', HARI_INI);

/* 4. Zikir: senarai kini 4 item, sebahagian hari direkod dengan n: 6 */
const item4 = ['Subhanallah 33x', 'Alhamdulillah 33x', 'Allahu Akbar 33x', 'Ayatul Kursi']
  .map((nama, i) => ({ id: `z${i + 1}`, nama }));
const zikir = bina('zikir-n-lama', {
  id: 'z1', nama: 'Zikir selepas solat', jenis: 'zikir', item: item4,
  warna: 1, mula: '2026-11-20', susunan: 1,
}, gabung({
  // n: 6 dengan 5 item setiap slot: 25/30 = 0.833, tetapi dengan n semasa (4) = penuh
  '2026-11-24': {
    n: 6,
    slot: { subuh: slotPenuh(5), zohor: slotPenuh(5), asar: slotPenuh(5), maghrib: slotPenuh(5), isyak: slotPenuh(5) },
  },
  // n: 6 penuh
  '2026-11-25': {
    n: 6,
    slot: { subuh: slotPenuh(6), zohor: slotPenuh(6), asar: slotPenuh(6), maghrib: slotPenuh(6), isyak: slotPenuh(6) },
  },
  // tanpa n: guna 4 semasa
  '2026-11-26': {
    slot: { subuh: slotPenuh(4), zohor: slotPenuh(4), asar: slotPenuh(4), maghrib: slotPenuh(4), isyak: slotPenuh(4) },
  },
  '2026-11-27': { slot: { subuh: slotPenuh(4), zohor: slotPenuh(2) } },
  // n: 3 dengan 4 ditanda dihadkan kepada 3
  '2026-11-28': { n: 3, slot: { subuh: slotPenuh(4), zohor: slotPenuh(3) } },
}), '2026-11-20', HARI_INI);

/* 5. Solat: 0, 3 dan 5 waktu */
const solat = bina('solat-separa', {
  id: 'so1', nama: 'Solat 5 waktu', jenis: 'solat', warna: 2, mula: '2026-11-25', susunan: 0,
}, gabung({
  '2026-11-26': { solat: [] },
  '2026-11-27': { solat: ['subuh', 'zohor', 'asar'] },
  '2026-11-28': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
  '2026-11-30': { solat: ['isyak'] },
  '2026-12-01': { solat: ['subuh', 'zohor', 'asar', 'maghrib'] },
}), '2026-11-22', HARI_INI);

/* 6. Jadual hari: Isnin dan Khamis */
const jadualHari = bina('jadual-hari', {
  id: 'j1', nama: 'Puasa Isnin Khamis', jenis: 'jadual', jadual: { jenis: 'hari', hari: [1, 4] },
  warna: 4, mula: '2026-11-10', susunan: 4,
}, gabung({
  '2026-11-12': { selesai: true },
  '2026-11-16': { selesai: true },
  '2026-11-26': { selesai: true },
  '2026-11-30': { selesai: false },
}), '2026-11-08', HARI_INI);

/* 7. Jadual Hijri: 13, 14, 15 setiap bulan Hijri */
const jadualHijri = bina('jadual-hijri', {
  id: 'j2', nama: 'Puasa Ayyamul Bidh', jenis: 'jadual', jadual: { jenis: 'hijri', tarikh: [13, 14, 15] },
  warna: 5, mula: '2026-10-01', susunan: 5,
}, gabung({
  '2026-11-24': { selesai: true },
  '2026-11-25': { selesai: true },
  '2026-12-04': { selesai: true },
}), '2026-10-25', HARI_INI);

/* 8. Masa depan: julat melepasi hari ini hingga 2026-12-05 */
const masaDepan = bina('masa-depan', {
  id: 'm1', nama: 'Membaca Al-Quran', jenis: 'sasaran', sasaran: 2, unit: 'muka surat',
  quran: true, warna: 0, mula: '2026-11-28', susunan: 2,
}, gabung({
  '2026-11-28': jumlah(1),
  '2026-11-29': jumlah(2),
  '2026-12-01': jumlah(1),
  '2026-12-02': jumlah(1),
}), '2026-11-28', tambahHari(HARI_INI, 3));

const kes = [quranBaki, quranRentas, sedekah, zikir, solat, jadualHari, jadualHijri, masaDepan];

const isi = JSON.stringify({ hariIni: HARI_INI, kes }, null, 2) + '\n';
for (const fail of KELUAR) {
  mkdirSync(dirname(fail), { recursive: true });
  writeFileSync(fail, isi);
  console.log(`Ditulis ${kes.length} kes ke ${fail}`);
}
