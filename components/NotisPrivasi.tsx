'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { ShieldCheckIcon, XIcon } from 'lucide-react';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { PRIVASI_BERKUAT, RINGKASAN_PRIVASI, privasiDilihat, tandaPrivasiDilihat } from '@/lib/privasi';

const ms = { tajuk: 'Dasar privasi dikemas kini', baca: 'Baca', tutup: 'Tutup' };
const en: typeof ms = { tajuk: 'Privacy policy updated', baca: 'Read it', tutup: 'Dismiss' };
const TEKS = { ms, en };

/**
 * Memberitahu bahawa dasar privasi berubah sejak kali terakhir peranti ini
 * melihatnya. Bukan pintu dan tiada butang Setuju: ia hanya berkata sesuatu
 * berubah dan menunjukkan jalannya. Sama corak dengan notis dasar KiraPoket.
 *
 * Keadaan dilihat disimpan pada peranti, bukan Firestore, kerana kebanyakan
 * pengguna tidak log masuk. Pelawat kali pertama (tiada tanda dilihat dan
 * tiada zon tersimpan) terus ditandakan tanpa notis, kerana mereka melihat
 * dasar semasa sejak mula.
 */
export default function NotisPrivasi({ onBuka }: { onBuka?: (buka: boolean) => void } = {}) {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const router = useRouter();
  const [buka, setBuka] = useState(false);

  // Diputuskan selepas mount supaya HTML pelayan dan klien sepadan.
  useEffect(() => {
    const dilihat = privasiDilihat();
    if (dilihat === PRIVASI_BERKUAT) return;
    let adaZon = false;
    try { adaZon = !!localStorage.getItem('msolat_zone_code'); } catch { /* storan disekat */ }
    if (dilihat === null && !adaZon) {
      tandaPrivasiDilihat();
      return;
    }
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setBuka(true);
  }, []);

  // Hari ini memaparkan paling banyak satu kad yang meminta sesuatu; halaman
  // perlu tahu bila notis ini terbuka supaya kad log masuk disembunyikan.
  useEffect(() => { onBuka?.(buka); }, [buka, onBuka]);

  if (!buka) return null;

  const p = palet(0);
  const tutup = () => {
    tandaPrivasiDilihat();
    setBuka(false);
  };

  return (
    <section className="kad relative p-5">
      <button
        type="button"
        onClick={tutup}
        aria-label={t.tutup}
        className="absolute right-3 top-3 flex size-8 pointer-coarse:size-11 items-center justify-center rounded-full text-muted-foreground transition-colors hover:bg-muted"
      >
        <XIcon className="size-4" />
      </button>
      <div className="flex gap-3 pr-8">
        <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
          <ShieldCheckIcon className="size-5" />
        </span>
        <div className="min-w-0 space-y-3">
          <div>
            <p className="font-semibold">{t.tajuk}</p>
            <p className="mt-0.5 text-sm leading-relaxed text-muted-foreground">{RINGKASAN_PRIVASI[bahasa]}</p>
          </div>
          <button
            type="button"
            onClick={() => {
              tutup();
              router.push('/privasi');
            }}
            className="inline-flex h-9 items-center rounded-full border border-border px-4 text-sm font-medium text-foreground transition-colors hover:bg-muted pointer-coarse:h-11"
          >
            {t.baca}
          </button>
        </div>
      </div>
    </section>
  );
}
