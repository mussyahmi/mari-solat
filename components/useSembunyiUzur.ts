'use client';

import { useEffect, useState } from 'react';
import { doc, onSnapshot, setDoc } from 'firebase/firestore';
import { db } from '@/firebase';
import { useAkaun } from '@/components/AkaunProvider';
import { MEDAN_SEMBUNYI_UZUR } from '@/lib/uzur';

/**
 * Sama ada butang Haid / Nifas disembunyikan, disimpan pada akaun
 * (users/{uid}.sembunyiUzur) supaya terpakai pada setiap peranti. Dipantau
 * secara langsung. Selagi belum dimuat, `sembunyi` ialah false (dipaparkan).
 */
export function useSembunyiUzur() {
  const { user } = useAkaun();
  const [data, setData] = useState<{ uid: string; nilai: boolean } | null>(null);
  const sembunyi = !!user && data?.uid === user.uid && data.nilai;

  useEffect(() => {
    if (!user) return;
    const uid = user.uid;
    return onSnapshot(
      doc(db, 'users', uid),
      snap => setData({ uid, nilai: snap.data()?.[MEDAN_SEMBUNYI_UZUR] === true }),
      () => setData({ uid, nilai: false }),
    );
  }, [user]);

  const tetapkan = async (nilai: boolean) => {
    if (!user) return;
    await setDoc(doc(db, 'users', user.uid), { [MEDAN_SEMBUNYI_UZUR]: nilai }, { merge: true });
  };

  return { sembunyi, tetapkan };
}
