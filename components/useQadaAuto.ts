'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import {
  arrayRemove, collection, doc, getDoc, getDocs, onSnapshot, runTransaction, setDoc, writeBatch,
} from 'firebase/firestore';
import { toast } from 'sonner';
import { db } from '@/firebase';
import { useAkaun } from '@/components/AkaunProvider';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { type Amalan, type LogTahun, type Slot } from '@/lib/amalan';
import { DEFAULT, PRAYERS, todayStr, type QadaCounts } from '@/lib/qada';
import { bacaCacheWaktu, parseTime } from '@/lib/solat';
import type { JenisUzur, Uzur } from '@/lib/uzur';
import {
  LEJAR_KOSONG, pilihSolat, rancangQadaAuto, selesaiHingga, tahunMulaLog, teksBuang, terapkanKiraan,
  type LejarQadaAuto, type Rancangan, type TetapanQadaAuto,
} from '@/lib/qadaAuto';

const ms = { buatAsal: 'Buat asal' };
const en: typeof ms = { buatAsal: 'Undo' };
const TEKS = { ms, en };

const adaIsi = (m: Record<string, Slot[]>) => Object.values(m).some(s => s.length > 0);

function bacaLejar(d: Record<string, unknown> | undefined): LejarQadaAuto {
  if (!d) return LEJAR_KOSONG;
  return {
    ditambah: (d.ditambah as Record<string, Slot[]>) ?? {},
    baru: (d.baru as Record<string, Slot[]>) ?? {},
    diselesaikanHingga: typeof d.diselesaikanHingga === 'string' ? d.diselesaikanHingga : null,
  };
}

/**
 * Qada automatik: satu transaksi membaca tetapan, lejar, kiraan qada, log Solat
 * dan rekod uzur, lalu menulis lejar dan kiraan bersama supaya dua peranti tidak
 * menambah dua kali. Tidak membuat apa-apa jika suis mati atau tiada amalan Solat.
 */
export async function selaraskanQada(uid: string): Promise<Rancangan | null> {
  const refPengguna = doc(db, 'users', uid);
  const tetapan = (await getDoc(refPengguna)).data()?.qadaAuto as TetapanQadaAuto | undefined;
  if (!tetapan?.hidup) return null;

  // Transaksi tidak boleh membuat pertanyaan: senarai amalan dan uzur dibaca di luar.
  const [snapAmalan, snapUzur] = await Promise.all([
    getDocs(collection(db, 'users', uid, 'amalan')),
    getDocs(collection(db, 'users', uid, 'uzur')),
  ]);
  const solat = pilihSolat(snapAmalan.docs.map(d => ({ id: d.id, ...d.data() }) as Amalan));
  if (!solat) return null;
  const uzur: Uzur[] = snapUzur.docs.map(d => {
    const x = d.data();
    return { id: d.id, jenis: x.jenis as JenisUzur, mula: x.mula as string, tamat: x.tamat as string };
  });

  const kini = new Date();
  const waktu = bacaCacheWaktu();
  const hariIni = todayStr();
  const hingga = selesaiHingga(hariIni, waktu ? parseTime(waktu.subuh, kini) : null, kini);

  const tahun: string[] = [];
  for (let y = tahunMulaLog(solat.mula, hingga); y <= Number(hingga.slice(0, 4)); y++) tahun.push(String(y));

  const refLejar = doc(db, 'users', uid, 'qada', 'auto');
  const refKiraan = doc(db, 'users', uid, 'qada', 'counts');

  return runTransaction(db, async tx => {
    // Semua bacaan dahulu, kemudian tulisan.
    const [sp, sl, sk, ...st] = await Promise.all([
      tx.get(refPengguna), tx.get(refLejar), tx.get(refKiraan),
      ...tahun.map(y => tx.get(doc(db, 'users', uid, 'amalan', solat.id, 'tahun', y))),
    ]);
    const tetapanKini = sp.data()?.qadaAuto as TetapanQadaAuto | undefined;
    if (!tetapanKini?.hidup) return null;

    const logSolat: Record<string, Slot[]> = {};
    for (const s of st) {
      for (const [tarikh, hari] of Object.entries((s.data() ?? {}) as LogTahun)) logSolat[tarikh] = hari.solat ?? [];
    }

    const lejar = bacaLejar(sl.data());
    const rancangan = rancangQadaAuto({ tetapan: tetapanKini, lejar, logSolat, uzur, mulaSolat: solat.mula, hingga });
    if (!adaIsi(rancangan.tambah) && !adaIsi(rancangan.buang)) return rancangan;

    const data = sk.data();
    const asal = { ...DEFAULT, ...(data ?? {}) } as QadaCounts;
    const baharu = terapkanKiraan(asal, typeof data?.initialTotal === 'number' ? data.initialTotal : 0, rancangan);

    tx.set(refLejar, rancangan.lejar);
    const lima = Object.fromEntries(PRAYERS.map(p => [p, baharu.counts[p]]));
    if (sk.exists()) {
      tx.update(refKiraan, { ...lima, initialTotal: baharu.initialTotal });
    } else {
      tx.set(refKiraan, {
        ...lima, dailyRate: 1, initialTotal: baharu.initialTotal, streak: 0, lastLogDate: '',
        lastUpdatedPrayer: null, lastUpdatedAt: '', todayLog: DEFAULT, preLogCounts: null,
      });
    }
    // Hanya waktu yang benar-benar menurunkan kiraan (belum 0) dilaporkan sebagai dikeluarkan.
    const baki = { ...baharu.counts };
    for (const s of PRAYERS) baki[s] = asal[s] + Object.values(rancangan.tambah).filter(sl => sl.includes(s)).length;
    const buang: Record<string, Slot[]> = {};
    for (const [tarikh, slot] of Object.entries(rancangan.buang)) {
      for (const s of slot) {
        if (baki[s] > 0) { baki[s]--; (buang[tarikh] ??= []).push(s); }
      }
    }
    return { ...rancangan, buang };
  });
}

export function useQadaAuto({ autoMuat = false }: { autoMuat?: boolean } = {}) {
  const { user } = useAkaun();
  const { bahasa } = useBahasa();
  const t = useTeks(TEKS);
  const uid = user?.uid ?? null;

  // Keadaan disimpan bersama uid pemiliknya supaya data akaun lama tidak bocor.
  const [tetapanData, setTetapanData] = useState<{ uid: string; v: TetapanQadaAuto | null } | null>(null);
  const [baruData, setBaruData] = useState<{ uid: string; v: Record<string, Slot[]>; ditambah: Record<string, Slot[]> } | null>(null);

  useEffect(() => {
    if (!uid) return;
    return onSnapshot(
      doc(db, 'users', uid),
      s => setTetapanData({ uid, v: (s.data()?.qadaAuto as TetapanQadaAuto | undefined) ?? null }),
      () => setTetapanData({ uid, v: null }),
    );
  }, [uid]);

  useEffect(() => {
    if (!uid) return;
    return onSnapshot(
      doc(db, 'users', uid, 'qada', 'auto'),
      s => { const l = bacaLejar(s.data()); setBaruData({ uid, v: l.baru, ditambah: l.ditambah }); },
      () => setBaruData({ uid, v: {}, ditambah: {} }),
    );
  }, [uid]);

  const dimuat = !!uid && tetapanData?.uid === uid;
  const tetapan = dimuat ? tetapanData.v : null;
  const baru = uid && baruData?.uid === uid ? baruData.v : EMPTY;
  const ditambah = uid && baruData?.uid === uid ? baruData.ditambah : EMPTY;
  const hidup = !!tetapan?.hidup;

  const selaraskan = useCallback(async (): Promise<Rancangan | null> => {
    if (!uid || !hidup) return null;
    try {
      return await selaraskanQada(uid);
    } catch (e) {
      console.error(e);
      return null;
    }
  }, [uid, hidup]);

  // Sekali setiap lekapan (dan setiap akaun) apabila suis hidup.
  const sudahRef = useRef<string | null>(null);
  useEffect(() => {
    if (!autoMuat || !uid || !hidup || sudahRef.current === uid) return;
    sudahRef.current = uid;
    void selaraskan();
  }, [autoMuat, uid, hidup, selaraskan]);

  const tukar = useCallback(async (hidupBaru: boolean) => {
    if (!uid) return;
    if (hidupBaru) {
      // Solat yang sudah ditambah kekal sebagai qada biasa; lejar bermula kosong.
      // Satu kelompok: lejar kosong dan suis hidup berlaku bersama, atau tidak langsung.
      const b = writeBatch(db);
      b.set(doc(db, 'users', uid, 'qada', 'auto'), LEJAR_KOSONG);
      b.set(doc(db, 'users', uid), { qadaAuto: { hidup: true, mula: todayStr() } }, { merge: true });
      await b.commit();
    } else {
      await setDoc(doc(db, 'users', uid), { qadaAuto: { hidup: false } }, { merge: true });
    }
  }, [uid]);

  /** Buang daripada `baru` hanya waktu yang sudah dipaparkan; yang tiba kemudian kekal. */
  const lihat = useCallback(async (dilihat: Record<string, Slot[]>) => {
    if (!uid) return;
    const ref = doc(db, 'users', uid, 'qada', 'auto');
    await runTransaction(db, async tx => {
      const s = await tx.get(ref);
      if (!s.exists()) return;
      const semasa = bacaLejar(s.data()).baru;
      const sisa: Record<string, Slot[]> = {};
      for (const [tarikh, slot] of Object.entries(semasa)) {
        const kekal = slot.filter(x => !(dilihat[tarikh] ?? []).includes(x));
        if (kekal.length) sisa[tarikh] = kekal;
      }
      tx.update(ref, { baru: sisa });
    });
  }, [uid]);

  /** Selepas tulis log Solat: selaraskan, dan beritahu (dengan Buat asal) jika ada yang dikeluarkan. */
  const selepasTulisSolat = useCallback(async (habitId: string) => {
    if (!uid) return;
    // Terus ke transaksi (ia menyemak suis semula) supaya ketikan sebelum tetapan dimuat tidak terlepas.
    let r: Rancangan | null = null;
    try {
      r = await selaraskanQada(uid);
    } catch (e) {
      console.error(e);
    }
    if (!r) return;
    for (const [tarikh, slot] of Object.entries(r.buang)) {
      for (const s of slot) {
        toast(teksBuang(tarikh, s, bahasa), {
          action: {
            label: t.buatAsal,
            onClick: () => {
              // Nyahtanda waktu itu pada tarikh itu; selaraskan menambahnya semula.
              void setDoc(
                doc(db, 'users', uid, 'amalan', habitId, 'tahun', tarikh.slice(0, 4)),
                { [tarikh]: { solat: arrayRemove(s) } },
                { merge: true },
              ).then(() => selaraskanQada(uid)).catch(console.error);
            },
          },
        });
      }
    }
  }, [uid, bahasa, t.buatAsal]);

  return { tetapan, dimuat, tukar, selaraskan, selepasTulisSolat, baru, ditambah, lihat };
}

const EMPTY: Record<string, Slot[]> = {};
