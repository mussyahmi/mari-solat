'use client';

import { useEffect, useState } from 'react';
import { MotionConfig } from 'motion/react';
import Header from '@/components/Header';
import BarBawah, { ID_KANDUNGAN } from '@/components/BarBawah';
import AkaunProvider from '@/components/AkaunProvider';
import BahasaProvider from '@/components/BahasaProvider';
import { bacaCacheWaktu, fasaPada, type Fasa } from '@/lib/solat';

/**
 * Rangka aplikasi.
 *
 * Sebelum ini setiap satu daripada 12 halaman mengimport bar sisinya sendiri.
 * Kini hanya ada satu kepala, dan kandungan memiliki selebihnya skrin.
 */
export default function AppShell({ children }: { children: React.ReactNode }) {
  // Basuhan dipacu oleh waktu solat sebenar, tetapi hanya halaman utama yang
  // mengambilnya — jadi ia dibaca daripada cache. Tiada cache bermakna fasa
  // lalai, bukan halaman tanpa latar.
  const [fasa, setFasa] = useState<Fasa>('siang');
  useEffect(() => {
    const kemas = () => {
      const waktu = bacaCacheWaktu();
      if (waktu) setFasa(fasaPada(waktu, new Date()).fasa);
    };
    kemas();
    const jam = setInterval(kemas, 60_000);
    return () => clearInterval(jam);
  }, []);

  return (
    // Blok CSS prefers-reduced-motion hanya menghentikan animasi CSS; spring
    // motion dipacu JavaScript dan perlu diberitahu secara berasingan.
    <MotionConfig reducedMotion="user">
      <BahasaProvider>
      <AkaunProvider>
      <div className="relative flex h-dvh flex-col">
        <Header />
        {/* Kepala ialah bar di atas kandungan, jadi kandungan bermula di bawahnya (--tinggi-kepala,
            diukur oleh Header) dan menatal di belakangnya. Ruang bawah cukup untuk kandungan
            menatal melepasi bar kaca yang terapung. */}
        <div
          id={ID_KANDUNGAN}
          className="relative min-h-0 min-w-0 flex-1 scroll-pt-[var(--tinggi-kepala,4.5rem)] overflow-y-auto pt-[var(--tinggi-kepala,4.5rem)] pb-[calc(7rem+env(safe-area-inset-bottom))] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring lg:pb-0"
          tabIndex={0}
        >
          <div
            aria-hidden
            className="pointer-events-none absolute inset-x-0 top-0 -z-10 h-screen transition-colors duration-1000"
            style={{
              // Basuhan di bahagian atas halaman, dalam kawasan tatal: ia menatal pergi bersama
              // kandungan supaya kad tidak kelihatan berubah warna bila melintasinya.
              // Warna fasa dicampur dengan warna tema pilihan, supaya basuhan
              // berubah mengikut waktu tetapi kekal sekeluarga dengan tema.
              backgroundImage: `radial-gradient(ellipse 130% 95% at 50% -10%, color-mix(in oklab, color-mix(in oklab, var(--fasa-${fasa}) 45%, var(--primary)) var(--kuat-basuh), transparent) 0%, transparent 78%)`,
            }}
          />
          {children}
        </div>
        <BarBawah />
      </div>
      </AkaunProvider>
      </BahasaProvider>
    </MotionConfig>
  );
}
