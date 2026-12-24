import assert from 'node:assert/strict';
import { KES_QADA_AUTO as K } from './kes-qada-auto';
import { gabungDipaparkan, ialahSolatUtama, pilihSolat, rancangQadaAuto, selesaiHingga, tahunMulaLog, tapisDitambah, teksBuang, teksNotis, terapkanKiraan } from '../lib/qadaAuto';

/* eslint-disable @typescript-eslint/no-explicit-any */
for (const k of K.rancang) {
  assert.deepStrictEqual(rancangQadaAuto(k.input as any), k.jangka, k.nama);
}
for (const k of K.kiraan) {
  assert.deepStrictEqual(terapkanKiraan(k.counts as any, k.initialTotal, k.rancangan as any), k.jangka, k.nama);
}
for (const k of K.selesaiHingga) {
  assert.equal(selesaiHingga(k.hariIni, k.subuh ? new Date(k.subuh) : null, new Date(k.kini)), k.jangka, k.nama);
}
for (const k of K.teksNotis) {
  assert.equal(teksNotis(k.baru as any, k.hariIni, k.bahasa as any), k.jangka, k.nama);
}
for (const k of K.teksBuang) {
  assert.equal(teksBuang(k.tarikh, k.slot as any, k.bahasa as any), k.jangka, k.nama);
}

// Pemilih amalan Solat, tahun mula, gabung/tapis notis.
assert.equal(pilihSolat([{ id: 'z', jenis: 'zikir', susunan: -5 }, { id: 'b', jenis: 'solat', susunan: 2 }, { id: 'a', jenis: 'solat', susunan: 1 }])?.id, 'a');
assert.equal(pilihSolat([{ id: 'z', jenis: 'zikir', susunan: 0 }]), undefined);
assert.equal(tahunMulaLog('2025-03-01', '2026-12-23'), 2025);
assert.equal(tahunMulaLog('', '2026-12-23'), 2026);
assert.equal(tahunMulaLog('abcd', '2026-12-23'), 2026);
assert.deepStrictEqual(gabungDipaparkan({ '2026-12-22': ['asar'] }, { '2026-12-22': ['subuh'], '2026-12-21': ['isyak'] }),
  { '2026-12-22': ['subuh', 'asar'], '2026-12-21': ['isyak'] });
assert.deepStrictEqual(tapisDitambah({ '2026-12-22': ['subuh', 'asar'] }, { '2026-12-22': ['asar'] }), { '2026-12-22': ['asar'] });
assert.deepStrictEqual(tapisDitambah({ '2026-12-22': ['asar'] }, {}), {});
const lama = { id: 'l', jenis: 'solat', susunan: 0 };
const baruS = { id: 'n', jenis: 'solat', susunan: -1 };
assert.equal(ialahSolatUtama([], baruS), true);
assert.equal(ialahSolatUtama([lama], baruS), true);
assert.equal(ialahSolatUtama([lama, baruS], lama), false);
assert.equal(ialahSolatUtama([lama, baruS], baruS), true);
assert.equal(ialahSolatUtama([{ id: 'z', jenis: 'zikir', susunan: -9 }], { id: 'z', jenis: 'zikir', susunan: -9 }), false);
console.log('semua lulus');
