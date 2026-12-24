'use client';

import { useEffect, useRef, useState } from 'react';
import { collection, deleteDoc, doc, onSnapshot, serverTimestamp, writeBatch } from 'firebase/firestore';
import type { Timestamp } from 'firebase/firestore';
import { db } from '@/firebase';
import { useAkaun } from '@/components/AkaunProvider';
import { bertindih, tamatAwal, type JenisUzur, type Uzur } from '@/lib/uzur';
import { todayStr } from '@/lib/qada';
import { selaraskanQada } from '@/components/useQadaAuto';

/**
 * Rekod uzur (haid / nifas) pengguna: users/{uid}/uzur/{id}. Senarai kosong
 * apabila belum log masuk. Peraturan Firestore mewajibkan `dicipta` pada
 * setiap tulisan, jadi cap masa asal disimpan dan dihantar semula semasa ubah.
 */
export function useUzur() {
  const { user } = useAkaun();
  // Senarai disimpan bersama uid pemiliknya: selepas tukar akaun, rekod akaun lama tidak
  // dipaparkan walau sekejap (setState terus dalam effect dilarang oleh lint).
  const [data, setData] = useState<{ uid: string; senarai: Uzur[] } | null>(null);
  const senarai = user && data?.uid === user.uid ? data.senarai : [];
  const dicipta = useRef<Record<string, Timestamp | undefined>>({});

  useEffect(() => {
    // Tukar akaun: cap masa akaun lama tidak boleh dihantar semula untuk akaun baharu.
    dicipta.current = {};
    if (!user) return;
    const uid = user.uid;
    return onSnapshot(
      collection(db, 'users', user.uid, 'uzur'),
      snap => {
        const baru: Record<string, Timestamp | undefined> = {};
        const semua = snap.docs.map(d => {
          const x = d.data({ serverTimestamps: 'estimate' });
          baru[d.id] = x.dicipta;
          return { id: d.id, jenis: x.jenis as JenisUzur, mula: x.mula as string, tamat: x.tamat as string } satisfies Uzur;
        }).sort((a, b) => a.mula.localeCompare(b.mula));
        dicipta.current = baru;
        setData({ uid, senarai: semua });
      },
      () => setData({ uid, senarai: [] }),
    );
  }, [user]);

  const simpan = async (u: Omit<Uzur, 'id'> & { id?: string }) => {
    if (!user) return;
    const lajur = collection(db, 'users', user.uid, 'uzur');
    const ref = u.id ? doc(lajur, u.id) : doc(lajur);
    const rekod: Uzur = { id: ref.id, jenis: u.jenis, mula: u.mula, tamat: u.tamat };
    const b = writeBatch(db);
    b.set(ref, {
      jenis: rekod.jenis, mula: rekod.mula, tamat: rekod.tamat,
      dicipta: (u.id && dicipta.current[u.id]) || serverTimestamp(),
    });
    for (const id of bertindih(senarai, rekod)) b.delete(doc(lajur, id));
    await b.commit();
    // Haid / nifas mengubah hari yang dikira: selaraskan qada automatik.
    void selaraskanQada(user.uid).catch(() => {});
  };

  /** "Tamat awal": tamat jadi hari ini; rekod yang belum bermula dipadam. */
  const tamatkan = async (u: Uzur) => {
    if (!user) return;
    const baru = tamatAwal(u, todayStr());
    if (!baru) {
      await deleteDoc(doc(db, 'users', user.uid, 'uzur', u.id));
      void selaraskanQada(user.uid).catch(() => {});
      return;
    }
    if (baru.tamat !== u.tamat) await simpan(baru);
  };

  const padam = async (id: string) => {
    if (!user) return;
    await deleteDoc(doc(db, 'users', user.uid, 'uzur', id));
    void selaraskanQada(user.uid).catch(() => {});
  };

  return { senarai, simpan, tamatkan, padam };
}
