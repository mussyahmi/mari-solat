// Menjana fixtur pariti untuk aplikasi Android daripada logik web (lib/amalan.ts).
// Jalankan: npx tsx scripts/fixtur-natif.ts
// Semak (tulis tiada apa-apa; keluar 1 jika ada fail lapuk): npx tsx scripts/fixtur-natif.ts --semak
process.env.TZ = 'Asia/Kuala_Lumpur';

import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import {
  nilai, namaPapar, bakiSebelum, tambahHari, teksJadual, TEKS_JADUAL, SASARAN_SYAWAL,
  type Amalan, type Jadual, type LogTahun, type Nilaian, type Petak, type Slot,
} from '@/lib/amalan';
import { HARI } from '@/lib/bahasa';
import {
  berturut, julat, kadarSimpan, keseluruhan, kira, tajukJulat, type Paparan,
} from '@/lib/ringkasan';
import { ILMU } from '@/lib/ilmu';
import { NAMA_ZON } from '@/lib/namaZon';
import { PRESETS } from '@/lib/tasbih';
import { CHANGELOG } from '@/lib/changelog';
import { AKHIR_MUKA, JUMLAH_MUKA, mukaBagi, tambahMuka, tolakMuka } from '@/lib/mukaSurat';
import { SURAH } from '@/lib/surah';
import { DASAR_PRIVASI, EMEL_PRIVASI, PRIVASI_BERKUAT } from '@/lib/privasi';
import { parseTime, type WaktuSolat } from '@/lib/solat';
import { julatKategori, kategoriPada, KATEGORI, sepertigaMalam, senaraiJulat } from '@/lib/kategori';
import { KES_QADA_AUTO } from './kes-qada-auto';
import { rancangQadaAuto, selesaiHingga, teksBuang, teksNotis, terapkanKiraan } from '@/lib/qadaAuto';
import {
  tamatLalai, sahUzur, bertindih, tamatAwal, hariSelepasUzur, type Uzur,
} from '@/lib/uzur';

const HARI_INI = '2026-12-02';
const FOLDER = [
  'android/app/src/test/resources/fixtur',
  'ios/Teras/Tests/TerasTests/Resources/fixtur',
];

type Kes = {
  nama: string;
  amalan: Amalan;
  log: LogTahun;
  uzur: Uzur[];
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

function bina(nama: string, amalan: Amalan, log: LogTahun, dari: string, hingga: string, uzur: Uzur[] = []): Kes {
  const h = nilai(amalan, log, dari, hingga, HARI_INI, uzur);
  return {
    nama, amalan, log, uzur, dari, hingga,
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

/* 9. Solat dengan uzur: hari uzur tiada walaupun log ada tanda */
const solatUzurAmalan: Amalan = {
  id: 'so2', nama: 'Solat 5 waktu', jenis: 'solat', warna: 2, mula: '2026-11-01', susunan: 0,
};
const logSolatUzur = gabung({
  '2026-11-24': { solat: ['subuh', 'zohor'] },
  '2026-11-26': { solat: ['subuh', 'zohor', 'asar'] },
  '2026-11-28': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
  '2026-11-29': { solat: ['isyak'] },
  '2026-12-01': { solat: ['subuh', 'zohor', 'asar', 'maghrib'] },
});
const uzurNov: Uzur[] = [{ id: 'u1', jenis: 'haid', mula: '2026-11-25', tamat: '2026-11-30' }];
const solatUzur = bina('solat-uzur', solatUzurAmalan, logSolatUzur, '2026-11-01', '2026-11-30', uzurNov);

/* 10. Uzur merentas tahun: Januari ialah masa depan, log tahun lain */
const solatUzurRentas = bina('solat-uzur-rentas-tahun', solatUzurAmalan, gabung(
  { '2026-12-27': { solat: ['subuh'] }, '2026-12-29': { solat: ['subuh', 'zohor'] } },
  { '2027-01-02': { solat: ['isyak'] } },
), '2026-12-20', '2027-01-10', [{ id: 'u2', jenis: 'nifas', mula: '2026-12-28', tamat: '2027-01-03' }]);

/* 11. Zikir tidak terjejas oleh uzur: petak sama seperti tanpa uzur */
const zikirAmalan: Amalan = {
  id: 'z2', nama: 'Zikir selepas solat', jenis: 'zikir', item: item4,
  warna: 1, mula: '2026-11-01', susunan: 1,
};
const logZikir = gabung({
  '2026-11-26': { slot: { subuh: slotPenuh(4), zohor: slotPenuh(4), asar: slotPenuh(4), maghrib: slotPenuh(4), isyak: slotPenuh(4) } },
  '2026-11-28': { slot: { subuh: slotPenuh(2) } },
});
const zikirUzur = bina('zikir-tak-terjejas', zikirAmalan, logZikir, '2026-11-01', '2026-11-30', uzurNov);

const kes = [quranBaki, quranRentas, sedekah, zikir, solat, jadualHari, jadualHijri, masaDepan, solatUzur, solatUzurRentas, zikirUzur];

/* ── uzur.json ─────────────────────────────────────────────────────── */
const U = (id: string, jenis: 'haid' | 'nifas', mula: string, tamat: string): Uzur => ({ id, jenis, mula, tamat });
const hariUzur = '2026-12-16';
const hariTerus = (mula: string, n: number) => tambahHari(mula, n - 1);

const fixturUzur = {
  hariIni: hariUzur,
  tamatLalai: [
    { jenis: 'haid', mula: '2026-12-16', jangka: tamatLalai('haid', '2026-12-16') },
    { jenis: 'nifas', mula: '2026-12-16', jangka: tamatLalai('nifas', '2026-12-16') },
  ],
  sah: [
    { u: { jenis: 'haid', mula: '2026-12-10', tamat: '2026-12-05' } },
    { u: { jenis: 'haid', mula: '2026-12-17', tamat: '2026-12-20' } },
    { u: { jenis: 'nifas', mula: '2026-10-01', tamat: hariTerus('2026-10-01', 61) } },
    { u: { jenis: 'nifas', mula: '2026-10-01', tamat: hariTerus('2026-10-01', 60) } },
    { u: { jenis: 'haid', mula: '2026-12-16', tamat: '2026-12-16' } },
  ].map(k => ({ ...k, jangka: sahUzur(k.u as Pick<Uzur, 'jenis' | 'mula' | 'tamat'>, hariUzur) })),
  bertindih: [
    { nama: 'tiada-tindih', sedia: [U('a', 'haid', '2026-11-01', '2026-11-07')], baru: U('b', 'haid', '2026-11-08', '2026-11-14') },
    { nama: 'tindih-separa', sedia: [U('a', 'haid', '2026-11-01', '2026-11-07')], baru: U('b', 'haid', '2026-11-07', '2026-11-13') },
    { nama: 'bertindih-diri-sendiri', sedia: [U('a', 'haid', '2026-11-01', '2026-11-07')], baru: U('a', 'haid', '2026-11-03', '2026-11-10') },
    {
      nama: 'dua-ditindih',
      sedia: [U('a', 'haid', '2026-11-01', '2026-11-07'), U('b', 'haid', '2026-11-15', '2026-11-20'), U('c', 'nifas', '2026-12-01', '2026-12-10')],
      baru: U('d', 'nifas', '2026-11-05', '2026-11-16'),
    },
  ].map(k => ({ ...k, jangka: bertindih(k.sedia, k.baru) })),
  tamatAwal: [
    { nama: 'tamat-awal-biasa', u: U('a', 'haid', '2026-12-12', '2026-12-18') },
    { nama: 'tamat-awal-sebelum-mula', u: U('a', 'haid', '2026-12-16', '2026-12-22') },
    { nama: 'tamat-awal-sudah-tamat', u: U('a', 'haid', '2026-12-05', '2026-12-11') },
  ].map(k => ({ ...k, jangka: tamatAwal(k.u, hariUzur) })),
  hariSelepasUzur: [
    { nama: 'hari-selepas-uzur-hari-pertama', senarai: [U('a', 'haid', '2026-11-25', '2026-12-01')], s: '2026-12-02' },
    { nama: 'hari-selepas-uzur-hari-terakhir', senarai: [U('a', 'haid', '2026-11-25', '2026-12-01')], s: '2026-12-01' },
  ].map(k => ({ ...k, jangka: hariSelepasUzur(k.senarai, k.s)?.id ?? null })),
};

/* ── waktu.json ────────────────────────────────────────────────────── */
// Empat hari berturut-turut dengan waktu yang berbeza setiap hari, supaya
// pilihan hari yang salah membawa jawapan yang salah. Zon waktu: Asia/Kuala_Lumpur.
const NAMA_WAKTU = ['subuh', 'syuruk', 'zohor', 'asar', 'maghrib', 'isyak'] as const;
type NamaWaktu = (typeof NAMA_WAKTU)[number];
const HARI_WAKTU: Record<string, Record<NamaWaktu, string>> = {
  '2026-12-15': { subuh: '5:50 AM', syuruk: '7:05 AM', zohor: '1:11 PM', asar: '4:34 PM', maghrib: '7:13 PM', isyak: '8:27 PM' },
  '2026-12-16': { subuh: '5:51 AM', syuruk: '7:06 AM', zohor: '1:12 PM', asar: '4:35 PM', maghrib: '7:14 PM', isyak: '8:28 PM' },
  '2026-12-17': { subuh: '5:53 AM', syuruk: '7:07 AM', zohor: '1:13 PM', asar: '4:37 PM', maghrib: '7:16 PM', isyak: '8:30 PM' },
  '2026-12-18': { subuh: '5:54 AM', syuruk: '7:08 AM', zohor: '1:14 PM', asar: '4:38 PM', maghrib: '7:17 PM', isyak: '8:31 PM' },
};
const waktuHari = (tarikh: string): WaktuSolat =>
  ({ ...HARI_WAKTU[tarikh], imsak: '', dhuha: '', gregorianDate: tarikh, hijriDate: '' }) as unknown as WaktuSolat;
const saat = (d: Date) => Math.round(d.getTime() / 1000);
/** `masa` ("7:14 PM") pada `tarikh` (YYYY-MM-DD), waktu Kuala Lumpur. */
const pada = (tarikh: string, masa: string) => parseTime(masa, new Date(`${tarikh}T12:00:00+08:00`));
const epochHari = (tarikh: string | null) =>
  tarikh === null ? null : Object.fromEntries(NAMA_WAKTU.map(n => [n, saat(pada(tarikh, HARI_WAKTU[tarikh][n]))]));

function binaKesWaktu(nama: string, hariIni: string, masa: string | ((j: { semalam: WaktuSolat; esok: WaktuSolat }) => Date), jiran = true) {
  const jk = { semalam: waktuHari(tambahHari(hariIni, -1)), esok: waktuHari(tambahHari(hariIni, 1)) };
  // `masa` boleh fungsi supaya sempadan yang dikira (cth. mula satu pertiga) tepat.
  const kini = typeof masa === 'string' ? pada(hariIni, masa) : masa(jk);
  const semalam = tambahHari(hariIni, -1);
  const esok = tambahHari(hariIni, 1);
  const j = jiran ? { semalam: waktuHari(semalam), esok: waktuHari(esok) } : undefined;
  const senarai = senaraiJulat(waktuHari(hariIni), kini, j);
  const sem = senarai.find(w => kini >= w.mula && kini < w.tamat) ?? null;
  const julat = sem ? julatKategori(sem.mula, sem.tamat) : null;
  const ke = senarai.find(w => w.mula > kini) ?? null;
  const m = sepertigaMalam(waktuHari(hariIni), kini, j);
  return {
    nama,
    kini: saat(kini),
    semalam: jiran ? epochHari(semalam) : null,
    hariIni: epochHari(hariIni),
    esok: jiran ? epochHari(esok) : null,
    jangka: {
      semasa: sem ? { nama: sem.nama.toLowerCase(), mula: saat(sem.mula), tamat: saat(sem.tamat) } : null,
      kategori: julat ? kategoriPada(julat, kini) : null,
      julat: julat
        ? Object.fromEntries(KATEGORI.map(k => [k.id, { dari: saat(julat[k.id].dari), ke: saat(julat[k.id].ke) }]))
        : null,
      seterusnya: ke ? { nama: ke.nama.toLowerCase(), mula: saat(ke.mula) } : null,
      sepertiga: { maghrib: saat(m.maghrib), subuh: saat(m.subuh), dari: saat(m.dari) },
    },
  };
}

const fixturWaktu = {
  kes: [
    binaKesWaktu('fadhilat-zohor', '2026-12-16', '1:20 PM'),
    binaKesWaktu('ikhtiar-asar', '2026-12-16', '4:55 PM'),
    binaKesWaktu('jawaz-maghrib', '2026-12-16', '7:50 PM'),
    binaKesWaktu('karahah-subuh', '2026-12-16', '6:55 AM'),
    binaKesWaktu('tahrim-isyak', '2026-12-17', '5:50 AM'),
    binaKesWaktu('isyak-selepas-tengah-malam', '2026-12-17', '1:10 AM'),
    binaKesWaktu('di-luar-waktu', '2026-12-16', '10:00 AM'),
    binaKesWaktu('malam-sebelum', '2026-12-16', '8:00 PM'),
    binaKesWaktu('malam-berlangsung', '2026-12-17', '3:30 AM'),
    binaKesWaktu('malam-selepas-tengah-malam', '2026-12-17', '12:20 AM'),
    // Sempadan tepat: perbandingan >= dan < mesti sama di semua klien.
    binaKesWaktu('tepat-subuh', '2026-12-17', '5:53 AM'),
    binaKesWaktu('tepat-maghrib', '2026-12-16', '7:14 PM'),
    binaKesWaktu('tepat-ikhtiar', '2026-12-16', '1:27 PM'),
    binaKesWaktu('tepat-syuruk', '2026-12-16', '7:06 AM'),
    binaKesWaktu('tepat-mula-satu-pertiga', '2026-12-17', (j) => new Date(sepertigaMalam(waktuHari('2026-12-17'), pada('2026-12-17', '1:00 AM'), j).dari.getTime())),
    binaKesWaktu('tiada-jiran', '2026-12-17', '1:00 AM', false),
    binaKesWaktu('tiada-jiran-petang', '2026-12-16', '9:00 PM', false),
  ],
};

// teksJadual: kata setiap bahasa (supaya port diuji tanpa sumber rentetan aplikasi) dan kes
// dengan keluaran sebenar web. Aplikasi pula disemak terhadap kata ini daripada fail rentetannya.
const kataJadual = Object.fromEntries((['ms', 'en'] as const).map((b) => [b, {
  setiapHari: TEKS_JADUAL[b].setiapHari,
  hari: HARI[b],
  hijri: TEKS_JADUAL[b].hijri('{}'),
  syawal: TEKS_JADUAL[b].syawal(SASARAN_SYAWAL).replace(String(SASARAN_SYAWAL), '{}'),
}]));
const inputJadual: [string, Jadual | undefined][] = [
  ['tiada-jadual', undefined],
  ['harian', { jenis: 'harian' }],
  ['hari-tak-tersusun', { jenis: 'hari', hari: [0, 3, 1, 6, 5] }],
  ['hari-satu', { jenis: 'hari', hari: [4] }],
  ['hari-satu-ahad', { jenis: 'hari', hari: [0] }],
  ['hari-semua-tujuh', { jenis: 'hari', hari: [6, 5, 4, 3, 2, 1, 0] }],
  ['hari-kosong', { jenis: 'hari', hari: [] }],
  ['hijri-tak-tersusun', { jenis: 'hijri', tarikh: [15, 13, 14] }],
  ['hijri-sepuluh-dan-dua', { jenis: 'hijri', tarikh: [10, 2, 1] }],
  ['hijri-satu', { jenis: 'hijri', tarikh: [1] }],
  ['syawal', { jenis: 'syawal' }],
];
const fixturJadual = {
  kata: kataJadual,
  kes: inputJadual.flatMap(([nama, jadual]) => (['ms', 'en'] as const).map((bahasa) => ({
    nama: `${nama}-${bahasa}`, bahasa, ...(jadual ? { jadual } : {}), jangka: teksJadual(jadual, bahasa),
  }))),
};

/* ── ringkasan.json ────────────────────────────────────────────────── */
// Pembantu Pencapaian (lib/ringkasan.ts). Kes keseluruhan dan berturut bermula
// dari data mentah (amalan, log, uzur) dan menjalankan `nilai` dahulu, jadi
// Hijri (ofset 0, seperti amalan.json), uzur dan jadual semuanya diuji.
const RINGKASAN_JULAT: [Paparan, number, string][] = [
  ['minggu', 0, HARI_INI], // Isn 30 Nov - Ahd 6 Dis: merentas bulan
  ['minggu', 1, HARI_INI],
  ['minggu', 5, HARI_INI],
  ['minggu', 0, '2027-01-02'], // Isn 28 Dis - Ahd 3 Jan: merentas tahun
  ['minggu', 1, '2027-01-02'],
  ['minggu', 0, '2026-12-06'], // hari ini Ahad: minggu berakhir hari ini
  ['bulan', 0, HARI_INI],
  ['bulan', 1, HARI_INI],
  ['bulan', 10, HARI_INI], // Februari 2026
  ['bulan', 0, '2027-01-02'],
  ['bulan', 1, '2027-03-31'], // Februari 2027
  ['tahun', 0, HARI_INI],
  ['tahun', 1, HARI_INI],
  ['tahun', 0, '2027-01-02'],
];
const RINGKASAN_TAJUK: [Paparan, string, string][] = [
  ['minggu', '2026-11-30', '2026-12-06'],
  ['minggu', '2026-12-28', '2027-01-03'],
  ['bulan', '2026-12-01', '2026-12-31'],
  ['bulan', '2026-02-01', '2026-02-28'],
  ['tahun', '2026-01-01', '2026-12-31'],
  ['tahun', '2025-01-01', '2025-12-31'],
];

const LOG_SEDEKAH = (nama: string, mula: string, sasaran: number): Amalan =>
  ({ id: nama, nama: 'Sedekah', jenis: 'sasaran', sasaran, unit: 'kali', warna: 3, mula, susunan: 3 });
const S = (id: string, jenis: Uzur['jenis'], mula: string, tamat: string): Uzur => ({ id, jenis, mula, tamat });

type KesBerturut = { nama: string; amalan: Amalan; log: LogTahun; uzur: Uzur[]; hariIni: string };
const kesBerturut: KesBerturut[] = [
  {
    // hari ini baru separuh: dikira dari semalam (3 hari)
    nama: 'hari-ini-belum-lengkap',
    amalan: LOG_SEDEKAH('b1', '2026-11-20', 2),
    log: gabung({ '2026-11-28': jumlah(0), '2026-11-29': jumlah(2), '2026-11-30': jumlah(3), '2026-12-01': jumlah(2), '2026-12-02': jumlah(1) }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // hari ini kosong langsung: tetap tidak memutuskan
    nama: 'hari-ini-tiada-log',
    amalan: LOG_SEDEKAH('b2', '2026-11-20', 2),
    log: gabung({ '2026-11-29': jumlah(2), '2026-11-30': jumlah(2), '2026-12-01': jumlah(2) }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // 28 Nov tiada log memutuskan: hanya 4 hari terakhir (hari ini lengkap)
    nama: 'jurang-memutuskan',
    amalan: LOG_SEDEKAH('b3', '2026-11-20', 2),
    log: gabung({ '2026-11-25': jumlah(2), '2026-11-26': jumlah(2), '2026-11-27': jumlah(2), '2026-11-29': jumlah(2), '2026-11-30': jumlah(2), '2026-12-01': jumlah(2), '2026-12-02': jumlah(2) }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // sebahagian (separa) semalam memutuskan
    nama: 'separa-memutuskan',
    amalan: LOG_SEDEKAH('b4', '2026-11-20', 2),
    log: gabung({ '2026-11-29': jumlah(2), '2026-11-30': jumlah(1), '2026-12-01': jumlah(2), '2026-12-02': jumlah(2) }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // Isnin dan Khamis: hari lain tiada dan dilangkau; Isnin 16 Nov terlepas memutuskan
    nama: 'jadual-hari-langkau-tiada',
    amalan: { id: 'b5', nama: 'Puasa Isnin Khamis', jenis: 'jadual', jadual: { jenis: 'hari', hari: [1, 4] }, warna: 4, mula: '2026-11-10', susunan: 4 },
    log: gabung({ '2026-11-19': { selesai: true }, '2026-11-23': { selesai: true }, '2026-11-26': { selesai: true }, '2026-11-30': { selesai: true } }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // jadual Hijri: hari lain tiada. Hari ini (25 Nov) ialah hari jadual dan lengkap.
    nama: 'jadual-hijri',
    amalan: { id: 'b6', nama: 'Puasa Ayyamul Bidh', jenis: 'jadual', jadual: { jenis: 'hijri', tarikh: [13, 14, 15] }, warna: 5, mula: '2026-10-01', susunan: 5 },
    log: gabung({ '2026-11-23': { selesai: true }, '2026-11-24': { selesai: true }, '2026-11-25': { selesai: true } }),
    uzur: [], hariIni: '2026-11-25',
  },
  {
    // Quran: hari melunaskan baki (qada) dikira lengkap
    nama: 'hari-qada-dikira',
    amalan: { id: 'b7', nama: 'Membaca Al-Quran', jenis: 'sasaran', sasaran: 2, unit: 'muka surat', quran: true, warna: 0, mula: '2026-11-20', susunan: 2 },
    log: gabung({ '2026-11-20': jumlah(1), '2026-11-21': jumlah(2), '2026-11-22': jumlah(2), '2026-11-23': jumlah(4), '2026-11-24': jumlah(2), '2026-11-25': jumlah(3) }),
    uzur: [], hariIni: '2026-11-25',
  },
  {
    // mula 28 Nov di dalam tetingkap 400 hari: tidak mengira sebelum mula
    nama: 'mula-dalam-tetingkap',
    amalan: LOG_SEDEKAH('b8', '2026-11-28', 1),
    log: gabung({ '2026-11-26': jumlah(5), '2026-11-27': jumlah(5), '2026-11-28': jumlah(1), '2026-11-29': jumlah(1), '2026-11-30': jumlah(1), '2026-12-01': jumlah(1), '2026-12-02': jumlah(1) }),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // mula lebih 400 hari ke belakang: tetingkap dihadkan 400 hari
    nama: 'tetingkap-400-hari',
    amalan: LOG_SEDEKAH('b9', '2025-01-01', 1),
    log: gabung(
      Object.fromEntries(Array.from({ length: 450 }, (_, i) => [tambahHari(HARI_INI, -i), jumlah(1)])),
    ),
    uzur: [], hariIni: HARI_INI,
  },
  {
    // Solat dengan uzur 25-30 Nov (tiada) dilangkau: 2 Dis, 1 Dis dan 24 Nov
    nama: 'uzur-dilangkau',
    amalan: { id: 'b10', nama: 'Solat 5 waktu', jenis: 'solat', warna: 2, mula: '2026-11-22', susunan: 0 },
    log: gabung({
      '2026-11-22': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
      '2026-11-23': { solat: ['subuh'] },
      '2026-11-24': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
      '2026-11-27': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
      '2026-12-01': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
      '2026-12-02': { solat: ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'] },
    }),
    uzur: [S('u1', 'haid', '2026-11-25', '2026-11-30')], hariIni: HARI_INI,
  },
  { nama: 'tiada-rekod', amalan: LOG_SEDEKAH('b11', HARI_INI, 2), log: {}, uzur: [], hariIni: HARI_INI },
].map(k => k as KesBerturut);

type KesKeseluruhan = {
  nama: string; amalan: Amalan[]; log: Record<string, LogTahun>; uzur: Uzur[];
  dari: string; hingga: string; hariIni: string;
};
const aSedekah: Amalan = { id: 'k1', nama: 'Sedekah', jenis: 'sasaran', sasaran: 2, unit: 'kali', warna: 3, mula: '2026-11-20', susunan: 3 };
const aSolat: Amalan = { id: 'k2', nama: 'Solat 5 waktu', jenis: 'solat', warna: 2, mula: '2026-11-20', susunan: 0 };
const aZikir: Amalan = { id: 'k3', nama: 'Zikir selepas solat', jenis: 'zikir', item: item4, warna: 1, mula: '2026-11-20', susunan: 1 };
const aQuran: Amalan = { id: 'k4', nama: 'Membaca Al-Quran', jenis: 'sasaran', sasaran: 2, unit: 'muka surat', quran: true, warna: 0, mula: '2026-11-20', susunan: 2 };
const aIsnKhamis: Amalan = { id: 'k5', nama: 'Puasa Isnin Khamis', jenis: 'jadual', jadual: { jenis: 'hari', hari: [1, 4] }, warna: 4, mula: '2026-11-20', susunan: 4 };
const aHijri: Amalan = { id: 'k6', nama: 'Puasa Ayyamul Bidh', jenis: 'jadual', jadual: { jenis: 'hijri', tarikh: [13, 14, 15] }, warna: 5, mula: '2026-11-20', susunan: 5 };
const semuaSolat: Slot[] = ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'];
const zikirPenuh = { slot: { subuh: slotPenuh(4), zohor: slotPenuh(4), asar: slotPenuh(4), maghrib: slotPenuh(4), isyak: slotPenuh(4) } };
const kesKeseluruhan: KesKeseluruhan[] = [
  {
    // sasaran + solat + zikir: penuh, separa pelbagai kadar, terlepas, hari ini separa, masa depan kosong
    nama: 'campuran-sasaran-solat-zikir',
    amalan: [aSedekah, aSolat, aZikir],
    log: {
      k1: gabung({ '2026-11-28': jumlah(2), '2026-11-29': jumlah(1), '2026-11-30': jumlah(2), '2026-12-01': jumlah(2), '2026-12-02': jumlah(1) }),
      k2: gabung({
        '2026-11-28': { solat: semuaSolat }, '2026-11-29': { solat: ['subuh', 'zohor'] },
        '2026-11-30': { solat: semuaSolat }, '2026-12-01': { solat: ['subuh', 'zohor', 'asar', 'maghrib'] },
      }),
      k3: gabung({ '2026-11-28': zikirPenuh, '2026-11-30': zikirPenuh, '2026-12-02': { slot: { subuh: slotPenuh(4) } } }),
    },
    uzur: [], dari: '2026-11-26', hingga: '2026-12-05', hariIni: HARI_INI,
  },
  {
    // hari melunaskan baki Quran menjadikan baris keseluruhan qada
    nama: 'hari-qada',
    amalan: [aQuran, aSedekah],
    log: {
      k4: gabung({ '2026-11-20': jumlah(1), '2026-11-21': jumlah(2), '2026-11-22': jumlah(2), '2026-11-23': jumlah(4), '2026-11-24': jumlah(2) }),
      k1: gabung({ '2026-11-20': jumlah(2), '2026-11-21': jumlah(2), '2026-11-22': jumlah(2), '2026-11-23': jumlah(2), '2026-11-24': jumlah(1) }),
    },
    uzur: [], dari: '2026-11-20', hingga: '2026-11-26', hariIni: HARI_INI,
  },
  {
    // uzur 25-30 Nov: Solat tiada; dengan Sedekah, hari itu ikut Sedekah sahaja
    nama: 'uzur-bersama-sedekah',
    amalan: [aSolat, aSedekah],
    log: {
      k2: gabung({ '2026-11-24': { solat: semuaSolat }, '2026-11-26': { solat: ['subuh'] }, '2026-12-01': { solat: semuaSolat } }),
      k1: gabung({ '2026-11-24': jumlah(2), '2026-11-27': jumlah(2), '2026-11-28': jumlah(1) }),
    },
    uzur: [S('u1', 'haid', '2026-11-25', '2026-11-30')], dari: '2026-11-22', hingga: '2026-12-02', hariIni: HARI_INI,
  },
  {
    // Solat sahaja semasa uzur: tiada penuh, bukan terlepas
    nama: 'uzur-solat-sahaja',
    amalan: [aSolat],
    log: { k2: gabung({ '2026-11-24': { solat: semuaSolat }, '2026-11-26': { solat: ['subuh'] } }) },
    uzur: [S('u1', 'haid', '2026-11-25', '2026-11-30')], dari: '2026-11-22', hingga: '2026-12-02', hariIni: HARI_INI,
  },
  {
    // jadual Isnin/Khamis dan Hijri sahaja: hari yang tiada kedua-duanya menjadi tiada
    nama: 'jadual-sahaja-hari-lain-tiada',
    amalan: [aIsnKhamis, aHijri],
    log: {
      k5: gabung({ '2026-11-23': { selesai: true }, '2026-11-26': { selesai: true } }),
      k6: gabung({ '2026-11-24': { selesai: true } }),
    },
    uzur: [], dari: '2026-11-20', hingga: '2026-12-02', hariIni: HARI_INI,
  },
  {
    // semua tiada hari ini dan masa depan; hari lepas yang belum ditanda ialah terlepas
    nama: 'masa-depan-kosong',
    amalan: [aSedekah, aSolat],
    log: { k1: gabung({ '2026-12-01': jumlah(2) }), k2: gabung({ '2026-12-01': { solat: semuaSolat } }) },
    uzur: [], dari: '2026-11-29', hingga: '2026-12-08', hariIni: HARI_INI,
  },
  { nama: 'tiada-amalan', amalan: [], log: {}, uzur: [], dari: '2026-11-30', hingga: '2026-12-06', hariIni: HARI_INI },
];

const PETAK_KIRA: { nama: string; petak: Record<string, Petak>; hariIni: string }[] = [
  {
    nama: 'hari-ini-lengkap-dikira',
    petak: { '2026-11-30': { k: 'penuh' }, '2026-12-01': { k: 'terlepas' }, '2026-12-02': { k: 'penuh' }, '2026-12-03': { k: 'kosong' } },
    hariIni: HARI_INI,
  },
  {
    nama: 'hari-ini-separa-dilangkau',
    petak: { '2026-11-30': { k: 'penuh' }, '2026-12-01': { k: 'separa', kadar: 0.5 }, '2026-12-02': { k: 'separa', kadar: 0.5 } },
    hariIni: HARI_INI,
  },
  {
    nama: 'hari-ini-kosong-dan-qada-dan-tiada',
    petak: {
      '2026-11-29': { k: 'tiada' }, '2026-11-30': { k: 'qada', dilunas: 3 }, '2026-12-01': { k: 'terlepas' },
      '2026-12-02': { k: 'kosong' }, '2026-12-03': { k: 'penuh' }, '2026-12-04': { k: 'tiada' },
    },
    hariIni: HARI_INI,
  },
  { nama: 'hari-ini-qada-dikira', petak: { '2026-12-02': { k: 'qada', dilunas: 1 } }, hariIni: HARI_INI },
  { nama: 'peta-kosong', petak: {}, hariIni: HARI_INI },
];

const fixturRingkasan = {
  hariIni: HARI_INI,
  julat: RINGKASAN_JULAT.map(([paparan, anjakan, hariIni]) => ({ paparan, anjakan, hariIni, ...julat(paparan, anjakan, hariIni) })),
  tajuk: RINGKASAN_TAJUK.flatMap(([paparan, dari, hingga]) =>
    (['ms', 'en'] as const).map(bahasa => ({ paparan, dari, hingga, bahasa, teks: tajukJulat(paparan, dari, hingga, bahasa) }))),
  berturut: kesBerturut.map(k => ({ ...k, jangka: berturut(k.amalan, k.log, k.hariIni, k.uzur) })),
  keseluruhan: kesKeseluruhan.map(k => ({
    ...k,
    jangka: susunKunci(keseluruhan(
      k.amalan.map(a => nilai(a, k.log[a.id] ?? {}, k.dari, k.hingga, k.hariIni, k.uzur).petak),
      k.dari, k.hingga, k.hariIni,
    )),
  })),
  kira: PETAK_KIRA.map(k => ({ ...k, jangka: kira(k.petak, k.hariIni) })),
  kadarSimpan: ([
    ['kosong', []],
    ['perlu-sifar', [{ perlu: 0, siap: 0 }, { perlu: 0, siap: 0 }]],
    ['satu-baris', [{ perlu: 10, siap: 7 }]],
    ['bulat-naik', [{ perlu: 3, siap: 2 }, { perlu: 4, siap: 2 }]],
    ['separuh-naik', [{ perlu: 8, siap: 1 }]],
    ['semua-siap', [{ perlu: 5, siap: 5 }, { perlu: 2, siap: 2 }]],
    ['tiada-siap', [{ perlu: 5, siap: 0 }]],
  ] as [string, { perlu: number; siap: number }[]][]).map(([nama, baris]) => ({ nama, baris, jangka: kadarSimpan(baris) })),
};

const SEMAK = process.argv.includes('--semak');
const lapuk: string[] = [];

/** Tulis fail, atau (dengan --semak) bandingkan dengan yang sedia ada dan catat bezanya. */
function tulis(fail: string, isi: string) {
  if (SEMAK) {
    if (!existsSync(fail) || readFileSync(fail, 'utf8') !== isi) lapuk.push(fail);
    return;
  }
  mkdirSync(fail.slice(0, fail.lastIndexOf('/')), { recursive: true });
  writeFileSync(fail, isi);
  console.log(`Ditulis ${fail}`);
}

const isi = JSON.stringify({ hariIni: HARI_INI, kes }, null, 2) + '\n';
const isiWaktu = JSON.stringify(fixturWaktu, null, 2) + '\n';
const isiJadual = JSON.stringify(fixturJadual, null, 2) + '\n';
const isiRingkasan = JSON.stringify(fixturRingkasan, null, 2) + '\n';
const isiUzur = JSON.stringify(fixturUzur, null, 2) + '\n';
for (const folder of FOLDER) {
  tulis(`${folder}/amalan.json`, isi);
  tulis(`${folder}/uzur.json`, isiUzur);
  tulis(`${folder}/jadual.json`, isiJadual);
  tulis(`${folder}/waktu.json`, isiWaktu);
  tulis(`${folder}/ringkasan.json`, isiRingkasan);
}

// Kandungan ilmu: satu fail JSON dikongsi untuk iOS dan Android (bentuk di lib/ilmu.ts).
const isiIlmu = JSON.stringify(ILMU, null, 2) + '\n';
for (const fail of [
  'ios/MariSolat/Resources/ilmu.json',
  'android/app/src/main/assets/ilmu.json',
]) tulis(fail, isiIlmu);

// Senarai zikir Tasbih (lib/tasbih.ts) untuk kedua-dua aplikasi.
const isiTasbih = JSON.stringify({ presets: PRESETS }, null, 2) + '\n';
for (const fail of [
  'ios/MariSolat/Resources/tasbih.json',
  'android/app/src/main/assets/tasbih.json',
]) tulis(fail, isiTasbih);

// Nama rasmi zon (lib/namaZon.ts) untuk kedua-dua aplikasi: satu nama bagi setiap zon.
const isiZon = JSON.stringify(NAMA_ZON, null, 2) + '\n';
for (const fail of [
  'ios/MariSolat/Resources/zon.json',
  'android/app/src/main/assets/zon.json',
]) tulis(fail, isiZon);

// Apa yang baru (salinan terbina; aplikasi memuat yang terkini dari /changelog.json) dan
// kandungan Dasar privasi, untuk kedua-dua aplikasi. Fungsi (kemaskini) tidak disiri.
const isiApaBaru = JSON.stringify({ entri: CHANGELOG }, null, 2) + '\n';
const isiPrivasi = JSON.stringify({ berkuat: PRIVASI_BERKUAT, emel: EMEL_PRIVASI, ...DASAR_PRIVASI }, null, 2) + '\n';
for (const folder of ['ios/MariSolat/Resources', 'android/app/src/main/assets']) {
  tulis(`${folder}/changelog.json`, isiApaBaru);
  tulis(`${folder}/privasi.json`, isiPrivasi);
}

// Nama amalan permulaan dalam bahasa semasa (namaPapar, lib/amalan.ts).
const NAMA_UJI = ['Membaca Al-Quran', 'Reading the Quran', 'Zikir selepas solat', 'Zikir after prayer', 'Solat 5 waktu', 'Five daily prayers', 'Baca Yasin', 'Membaca Al-Quran setiap malam', ' Membaca Al-Quran '];
const kesNama = NAMA_UJI.flatMap(nama => (['ms', 'en'] as const).map(bahasa => ({ nama, bahasa, papar: namaPapar({ nama }, bahasa) })));
for (const folder of FOLDER) tulis(`${folder}/nama-papar.json`, JSON.stringify({ kes: kesNama }, null, 2) + '\n');

// Qada automatik (lib/qadaAuto.ts): kes dari scripts/kes-qada-auto.ts, jawapan dikira oleh fungsi web.
/* eslint-disable @typescript-eslint/no-explicit-any */
const KQ = KES_QADA_AUTO;
const kesQadaAuto = {
  rancang: KQ.rancang.map(k => ({ nama: k.nama, masuk: k.input, keluar: rancangQadaAuto(k.input as any) })),
  selesai: KQ.selesaiHingga.map(k => ({
    hariIni: k.hariIni, subuh: k.subuh, kini: k.kini,
    jawapan: selesaiHingga(k.hariIni, k.subuh ? new Date(k.subuh) : null, new Date(k.kini)),
  })),
  notis: KQ.teksNotis.map(k => ({ baru: k.baru, hariIni: k.hariIni, bahasa: k.bahasa, jawapan: teksNotis(k.baru as any, k.hariIni, k.bahasa as any) })),
  buang: KQ.teksBuang.map(k => ({ tarikh: k.tarikh, slot: k.slot, bahasa: k.bahasa, jawapan: teksBuang(k.tarikh, k.slot as any, k.bahasa as any) })),
  kiraan: KQ.kiraan.map(k => ({ counts: k.counts, initialTotal: k.initialTotal, r: k.rancangan, jawapan: terapkanKiraan(k.counts as any, k.initialTotal, k.rancangan as any) })),
};
for (const folder of FOLDER) tulis(`${folder}/qada-auto.json`, JSON.stringify(kesQadaAuto, null, 2) + '\n');
/* eslint-enable @typescript-eslint/no-explicit-any */

// Muka surat Al-Quran (lib/mukaSurat.ts): jadual 604 muka sebagai kod untuk kedua-dua
// aplikasi, dan kes ujian (ayat pertama dan terakhir setiap muka) dengan jawapan web.
const ayatSelepas = ([surah, ayat]: readonly [number, number]) =>
  ayat < SURAH[surah - 1][1] ? { surah, ayat: ayat + 1 } : { surah: surah + 1, ayat: 1 };
const kesMuka = AKHIR_MUKA.flatMap((hujung, i) => {
  const mula = i === 0 ? { surah: 1, ayat: 1 } : ayatSelepas(AKHIR_MUKA[i - 1]);
  return [mula, { surah: hujung[0], ayat: hujung[1] }];
}).map(penanda => ({ penanda, muka: mukaBagi(penanda), tambah: tambahMuka(penanda), tolak: tolakMuka(penanda) }));
const isiMuka = JSON.stringify({ jumlah: JUMLAH_MUKA, kes: kesMuka }) + '\n';
for (const folder of FOLDER) tulis(`${folder}/muka-surat.json`, isiMuka);

const barisMuka = (f: (s: number, a: number) => string) => {
  const baris: string[] = [];
  for (let i = 0; i < AKHIR_MUKA.length; i += 10) {
    baris.push('    ' + AKHIR_MUKA.slice(i, i + 10).map(([s, a]) => f(s, a)).join(', ') + ',');
  }
  return baris.join('\n');
};
const AMARAN_JANA = 'Dijana oleh scripts/fixtur-natif.ts daripada lib/mukaSurat.ts. Jangan ubah dengan tangan.';
tulis('ios/Teras/Sources/Teras/Amalan/MukaSuratData.swift', `// ${AMARAN_JANA}

/// Ayat terakhir setiap muka surat mushaf Madinah (604 muka). Indeks 0 = muka 1.
let AKHIR_MUKA: [(surah: Int, ayat: Int)] = [
${barisMuka((s, a) => `(${s}, ${a})`)}
]
`);
tulis('android/app/src/main/java/app/marisolat/amalan/MukaSuratData.kt', `// ${AMARAN_JANA}
package app.marisolat.amalan

/** Ayat terakhir setiap muka surat mushaf Madinah (604 muka), rata: surah, ayat, surah, ayat... Indeks 0 = muka 1. */
internal val AKHIR_MUKA_RATA: IntArray = intArrayOf(
${barisMuka((s, a) => `${s}, ${a}`)}
)
`);

if (SEMAK) {
  if (lapuk.length) {
    console.error(`Fixtur lapuk, jalankan semula tanpa --semak:\n${lapuk.map((f) => `  ${f}`).join('\n')}`);
    process.exit(1);
  }
  console.log('Semua fixtur terkini.');
}
