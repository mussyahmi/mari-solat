import assert from 'node:assert/strict';
import { KES_QADA_AUTO as K } from './kes-qada-auto';
import { rancangQadaAuto, selesaiHingga, teksBuang, teksNotis, terapkanKiraan } from '../lib/qadaAuto';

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
console.log('semua lulus');
