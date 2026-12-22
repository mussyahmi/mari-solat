'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { ShieldCheckIcon, XIcon } from 'lucide-react';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { useAkaun } from '@/components/AkaunProvider';
import { db } from '@/firebase';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import {
  MEDAN_PRIVASI_DILIHAT, PRIVASI_BERKUAT, RINGKASAN_PRIVASI, keputusanPrivasi, privasiDilihat, tandaPrivasiDilihat,
} from '@/lib/privasi';

const ms = { tajuk: 'Dasar privasi dikemas kini', baca: 'Baca', tutup: 'Tutup' };
const en: typeof ms = { tajuk: 'Privacy policy updated', baca: 'Read it', tutup: 'Dismiss' };
const TEKS = { ms, en };

/**
 * Memberitahu bahawa dasar privasi berubah sejak kali terakhir peranti ini
 * melihatnya. Bukan pintu dan tiada butang Setuju: ia hanya berkata sesuatu
 * berubah dan menunjukkan jalannya. Sama corak dengan notis dasar KiraPoket.
 *
 * Hanya untuk pengguna yang log masuk. Keadaan dilihat disimpan pada akaun
 * (Firestore users/{uid}, medan privasiDilihat) supaya tidak muncul lagi pada
 * peranti lain. Tanda pada peranti ini hanya membantu memindahkan nilai lama
 * ke akaun, dan akaun yang dicipta selepas tarikh berkuat kuasa ditanda senyap.
 */
export default function NotisPrivasi({ onBuka }: { onBuka?: (buka: boolean) => void } = {}) {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const router = useRouter();
  const { user } = useAkaun();
  const [buka, setBuka] = useState(false);

  // Nilai pada akaun dimuat dahulu; selagi belum siap, tiada apa dipaparkan.
  useEffect(() => {
    if (!user) return;
    let batal = false;
    const rujuk = doc(db, 'users', user.uid);
    getDoc(rujuk).then(snap => {
      if (batal) return;
      const nilai = snap.data()?.[MEDAN_PRIVASI_DILIHAT];
      const akaun = typeof nilai === 'string' ? nilai : null;
      const ct = user.metadata.creationTime;
      const k = keputusanPrivasi(true, akaun, privasiDilihat(), ct ? new Date(ct) : null);
      if (k === 'tanda') {
        tandaPrivasiDilihat();
        setDoc(rujuk, { [MEDAN_PRIVASI_DILIHAT]: PRIVASI_BERKUAT }, { merge: true }).catch(() => {});
      } else if (k === 'tunjuk') {
        setBuka(true);
      }
    }).catch(() => { /* luar talian: jangan paparkan */ });
    return () => { batal = true; };
  }, [user]);

  // Hari ini memaparkan paling banyak satu kad yang meminta sesuatu; halaman
  // perlu tahu bila notis ini terbuka supaya kad log masuk disembunyikan.
  const tampil = buka && !!user;
  useEffect(() => { onBuka?.(tampil); }, [tampil, onBuka]);

  if (!tampil) return null;

  const p = palet(0);
  const tutup = () => {
    tandaPrivasiDilihat();
    if (user) setDoc(doc(db, 'users', user.uid), { [MEDAN_PRIVASI_DILIHAT]: PRIVASI_BERKUAT }, { merge: true }).catch(() => {});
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
