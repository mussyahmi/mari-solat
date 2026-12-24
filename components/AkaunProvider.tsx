'use client';

import { createContext, useContext, useEffect, useState } from 'react';
import {
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth';
import { toast } from 'sonner';
import { auth } from '@/firebase';
import { isInAppBrowser } from '@/lib/utils';
import { trackVisitSenyap } from '@/lib/track';
import { teksSemasa } from '@/lib/bahasa';

const ms = {
  pelayarDalaman: 'Log masuk Google tidak berfungsi dalam pelayar ini. Buka MariSolat dalam Safari atau Chrome.',
  gagal: 'Log masuk gagal.',
};
const en: typeof ms = {
  pelayarDalaman: "Google sign-in doesn't work in this browser. Open MariSolat in Safari or Chrome.",
  gagal: 'Sign-in failed.',
};
const TEKS = { ms, en };

type Akaun = {
  user: User | null;
  memuat: boolean;
  masuk: () => Promise<void>;
  keluar: () => Promise<void>;
};

const KonteksAkaun = createContext<Akaun | null>(null);

export function useAkaun() {
  const nilai = useContext(KonteksAkaun);
  if (!nilai) throw new Error('useAkaun mesti berada dalam <AkaunProvider>');
  return nilai;
}

/**
 * Satu pendengar auth untuk seluruh aplikasi.
 *
 * Log masuk dahulunya hidup di dalam /qada-solat sahaja, yang menjadikan akaun
 * itu ciri satu halaman dan bukan ciri aplikasi — tiada cara untuk mengetahui
 * sama ada anda sudah log masuk tanpa pergi ke sana. Kepala dan papan pemuka
 * kini membaca dari sini.
 */
export default function AkaunProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [memuat, setMemuat] = useState(true);

  useEffect(() => {
    return onAuthStateChanged(auth, u => {
      setUser(u);
      setMemuat(false);
      // Dijejak di sini dan bukan pada lekapan rangka: pada ketika itu auth
      // belum selesai, jadi setiap lawatan akan direkod sebagai tanpa nama.
      trackVisitSenyap();
    });
  }, []);

  const masuk = async () => {
    // Log masuk Google disekat dalam pelayar dalaman Instagram/Facebook, dan
    // popup itu gagal secara senyap. Katakan sebabnya.
    if (isInAppBrowser()) {
      toast.error(teksSemasa(TEKS).pelayarDalaman);
      return;
    }
    try {
      await signInWithPopup(auth, new GoogleAuthProvider());
    } catch {
      toast.error(teksSemasa(TEKS).gagal);
    }
  };

  const keluar = async () => {
    await signOut(auth);
  };

  return (
    <KonteksAkaun.Provider value={{ user, memuat, masuk, keluar }}>
      {children}
    </KonteksAkaun.Provider>
  );
}
