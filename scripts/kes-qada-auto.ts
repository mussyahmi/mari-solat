/**
 * Kes ujian qada automatik: data biasa (JSON) supaya fixtur iOS dan Android
 * boleh dijana daripadanya. Tarikh sebagai teks; masa sebagai ISO dengan +08:00.
 */
const SEMUA = ['subuh', 'zohor', 'asar', 'maghrib', 'isyak'];
const TANPA_ASAR = ['subuh', 'zohor', 'maghrib', 'isyak'];
const KOSONG = { ditambah: {}, baru: {}, diselesaikanHingga: null };
const hidup = (mula: string) => ({ hidup: true, mula });

export const KES_QADA_AUTO = {
  rancang: [
    {
      nama: 'tambah_asas',
      input: { tetapan: hidup('2026-12-20'), lejar: KOSONG, logSolat: { '2026-12-20': SEMUA, '2026-12-21': TANPA_ASAR }, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-21' },
      jangka: {
        tambah: { '2026-12-21': ['asar'] }, buang: {},
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: { '2026-12-21': ['asar'] }, diselesaikanHingga: '2026-12-21' },
      },
    },
    {
      nama: 'tiada_ulang',
      input: {
        tetapan: hidup('2026-12-20'),
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: { '2026-12-21': ['asar'] }, diselesaikanHingga: '2026-12-21' },
        logSolat: { '2026-12-20': SEMUA, '2026-12-21': TANPA_ASAR }, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-21',
      },
      jangka: {
        tambah: {}, buang: {},
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: { '2026-12-21': ['asar'] }, diselesaikanHingga: '2026-12-21' },
      },
    },
    {
      nama: 'tanda_lewat',
      input: {
        tetapan: hidup('2026-12-20'),
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: { '2026-12-21': ['asar'] }, diselesaikanHingga: '2026-12-21' },
        logSolat: { '2026-12-20': SEMUA, '2026-12-21': SEMUA }, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-21',
      },
      jangka: {
        tambah: {}, buang: { '2026-12-21': ['asar'] },
        lejar: { ditambah: {}, baru: {}, diselesaikanHingga: '2026-12-21' },
      },
    },
    {
      nama: 'uzur',
      input: {
        tetapan: hidup('2026-12-20'),
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: { '2026-12-21': ['asar'] }, diselesaikanHingga: '2026-12-21' },
        logSolat: {}, uzur: [{ id: 'u1', jenis: 'haid', mula: '2026-12-20', tamat: '2026-12-27' }],
        mulaSolat: '2026-12-01', hingga: '2026-12-24',
      },
      jangka: {
        tambah: {}, buang: { '2026-12-21': ['asar'] },
        lejar: { ditambah: {}, baru: {}, diselesaikanHingga: '2026-12-24' },
      },
    },
    {
      nama: 'belum_mula',
      input: { tetapan: hidup('2026-12-22'), lejar: KOSONG, logSolat: {}, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-21' },
      jangka: { tambah: {}, buang: {}, lejar: { ditambah: {}, baru: {}, diselesaikanHingga: '2026-12-21' } },
    },
    {
      nama: 'mati',
      input: {
        tetapan: { hidup: false, mula: '2026-12-20' },
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: {}, diselesaikanHingga: '2026-12-21' },
        logSolat: { '2026-12-21': TANPA_ASAR }, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-22',
      },
      jangka: {
        tambah: {}, buang: {},
        lejar: { ditambah: { '2026-12-21': ['asar'] }, baru: {}, diselesaikanHingga: '2026-12-21' },
      },
    },
    {
      nama: 'mula_solat_lewat',
      input: {
        tetapan: hidup('2026-12-01'),
        lejar: { ditambah: { '2026-12-05': ['subuh'] }, baru: {}, diselesaikanHingga: '2026-12-09' },
        logSolat: {}, uzur: [], mulaSolat: '2026-12-10', hingga: '2026-12-10',
      },
      jangka: {
        tambah: { '2026-12-10': SEMUA }, buang: { '2026-12-05': ['subuh'] },
        lejar: { ditambah: { '2026-12-10': SEMUA }, baru: { '2026-12-10': SEMUA }, diselesaikanHingga: '2026-12-10' },
      },
    },
    {
      nama: 'hidup_semula',
      input: { tetapan: hidup('2026-12-24'), lejar: KOSONG, logSolat: {}, uzur: [], mulaSolat: '2026-12-01', hingga: '2026-12-23' },
      jangka: { tambah: {}, buang: {}, lejar: { ditambah: {}, baru: {}, diselesaikanHingga: '2026-12-23' } },
    },
    {
      nama: 'lintas_tahun',
      input: {
        tetapan: hidup('2026-12-31'), lejar: KOSONG,
        logSolat: { '2026-12-31': ['subuh', 'zohor', 'asar', 'maghrib'], '2027-01-01': ['subuh', 'zohor', 'asar', 'maghrib'] },
        uzur: [], mulaSolat: '2026-12-01', hingga: '2027-01-01',
      },
      jangka: {
        tambah: { '2026-12-31': ['isyak'], '2027-01-01': ['isyak'] }, buang: {},
        lejar: { ditambah: { '2026-12-31': ['isyak'], '2027-01-01': ['isyak'] }, baru: { '2026-12-31': ['isyak'], '2027-01-01': ['isyak'] }, diselesaikanHingga: '2027-01-01' },
      },
    },
  ],
  kiraan: [
    {
      nama: 'buang_kiraan_sifar',
      counts: { subuh: 0, zohor: 2, asar: 0, maghrib: 0, isyak: 0 }, initialTotal: 0,
      rancangan: { tambah: {}, buang: { '2026-12-21': ['subuh', 'zohor'] }, lejar: KOSONG },
      jangka: { counts: { subuh: 0, zohor: 1, asar: 0, maghrib: 0, isyak: 0 }, initialTotal: 0 },
    },
    {
      nama: 'buang_slot_sifar_jumlah_kekal',
      counts: { subuh: 0, zohor: 2, asar: 0, maghrib: 0, isyak: 0 }, initialTotal: 5,
      rancangan: { tambah: {}, buang: { '2026-12-21': ['subuh', 'zohor'] }, lejar: KOSONG },
      jangka: { counts: { subuh: 0, zohor: 1, asar: 0, maghrib: 0, isyak: 0 }, initialTotal: 4 },
    },
    {
      nama: 'tambah_kiraan',
      counts: { subuh: 1, zohor: 0, asar: 0, maghrib: 0, isyak: 0 }, initialTotal: 5,
      rancangan: { tambah: { '2026-12-21': ['subuh', 'asar'], '2026-12-22': ['asar'] }, buang: {}, lejar: KOSONG },
      jangka: { counts: { subuh: 2, zohor: 0, asar: 2, maghrib: 0, isyak: 0 }, initialTotal: 8 },
    },
  ],
  selesaiHingga: [
    { nama: 'sebelum_subuh', hariIni: '2026-12-24', subuh: '2026-12-24T06:02:00+08:00', kini: '2026-12-24T05:59:00+08:00', jangka: '2026-12-22' },
    { nama: 'tepat_subuh', hariIni: '2026-12-24', subuh: '2026-12-24T06:02:00+08:00', kini: '2026-12-24T06:02:00+08:00', jangka: '2026-12-23' },
    { nama: 'tanpa_subuh_sebelum', hariIni: '2026-12-24', subuh: null, kini: '2026-12-24T06:29:00+08:00', jangka: '2026-12-22' },
    { nama: 'tanpa_subuh_selepas', hariIni: '2026-12-24', subuh: null, kini: '2026-12-24T06:30:00+08:00', jangka: '2026-12-23' },
  ],
  teksNotis: [
    { nama: 'satu_semalam_ms', baru: { '2026-12-23': ['asar'] }, hariIni: '2026-12-24', bahasa: 'ms', jangka: 'Asar semalam tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah.' },
    { nama: 'satu_semalam_en', baru: { '2026-12-23': ['asar'] }, hariIni: '2026-12-24', bahasa: 'en', jangka: "Asar yesterday wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker." },
    { nama: 'satu_lama_ms', baru: { '2026-12-22': ['isyak'] }, hariIni: '2026-12-24', bahasa: 'ms', jangka: 'Isyak pada 22 Dis tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah.' },
    { nama: 'satu_lama_en', baru: { '2026-12-22': ['isyak'] }, hariIni: '2026-12-24', bahasa: 'en', jangka: "Isyak on 22 Dec wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker." },
    { nama: 'tiga_ms', baru: { '2026-12-22': ['subuh', 'zohor'], '2026-12-23': ['asar'] }, hariIni: '2026-12-24', bahasa: 'ms', jangka: '3 solat yang tidak ditanda ditambah ke qada.' },
    { nama: 'tiga_en', baru: { '2026-12-22': ['subuh', 'zohor'], '2026-12-23': ['asar'] }, hariIni: '2026-12-24', bahasa: 'en', jangka: '3 unticked prayers were added to qada.' },
    { nama: 'kosong', baru: {}, hariIni: '2026-12-24', bahasa: 'ms', jangka: null },
  ],
  teksBuang: [
    { nama: 'buang_ms', tarikh: '2026-12-22', slot: 'asar', bahasa: 'ms', jangka: 'Asar 22 Dis dikeluarkan dari qada' },
    { nama: 'buang_en', tarikh: '2026-12-22', slot: 'asar', bahasa: 'en', jangka: 'Asar on 22 Dec removed from qada' },
  ],
};
