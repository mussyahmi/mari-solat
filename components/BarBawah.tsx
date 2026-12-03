'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { CalendarCheck2, Clock3, Compass, LayoutGrid, Sprout } from 'lucide-react';
import { useTeks } from '@/components/BahasaProvider';
import { isActivePath } from '@/lib/nav';
import { cn } from '@/lib/utils';

export const PERISTIWA_BUKA_MENU = 'msolat-buka-menu';

/** id bekas kandungan yang menatal (dalam AppShell); bar mendengar tatalnya. */
export const ID_KANDUNGAN = 'kandungan-utama';

const ms = { waktu: 'Waktu', amalan: 'Amalan', qada: 'Qada', kiblat: 'Kiblat', lagi: 'Lagi', navigasi: 'Navigasi utama' };
const en: typeof ms = { waktu: 'Times', amalan: 'Ibadah', qada: 'Qada', kiblat: 'Qibla', lagi: 'More', navigasi: 'Main navigation' };
const TEKS = { ms, en };

const TAB = [
  { href: '/', kunci: 'waktu', Ikon: Clock3 },
  { href: '/amalan', kunci: 'amalan', Ikon: Sprout },
  { href: '/qada-solat', kunci: 'qada', Ikon: CalendarCheck2 },
  { href: '/arah-kiblat', kunci: 'kiblat', Ikon: Compass },
] as const;

/** Indeks "Lagi" dalam pillRefs, selepas empat tab. */
const INDEKS_LAGI = TAB.length;

const PEGAS = 'cubic-bezier(0.34,1.4,0.5,1)';

/**
 * Bar tab bawah untuk telefon, kaca terapung seperti KiraPoket. Empat halaman
 * yang paling kerap dibuka berada satu ketikan dari ibu jari; "Lagi" membuka
 * laci penuh di kepala. Bar mengecil ketika menatal ke bawah dan kembali
 * apabila menatal ke atas, dan sebuah kanta meluncur ke tab yang aktif.
 */
export default function BarBawah() {
  const pathname = usePathname();
  const t = useTeks(TEKS);
  const lagiAktif = !TAB.some(tab => isActivePath(pathname, tab.href));
  const indeksAktif = lagiAktif ? INDEKS_LAGI : TAB.findIndex(tab => isActivePath(pathname, tab.href));

  const navRef = useRef<HTMLElement>(null);
  const pillRefs = useRef<(HTMLSpanElement | null)[]>([]);
  const [kanta, setKanta] = useState({ x: 0, top: 0, w: 0, h: 0, show: false });
  const [kantaSedia, setKantaSedia] = useState(false);
  // Picit sementara ke arah gerakan ketika kanta berpindah tab.
  const [regang, setRegang] = useState({ aktif: false, keKanan: true });
  // Hanya pertukaran tab sebenar yang beranimasi; ukuran semula semasa bar
  // mengecil mesti melekat terus, atau kanta bergoyang mengejar bar.
  const [kantaBergerak, setKantaBergerak] = useState(false);
  const [kurangGerak, setKurangGerak] = useState(false);
  const indeksLalu = useRef<number | null>(null);
  const pemasaRegang = useRef<ReturnType<typeof setTimeout> | null>(null);

  const [penuh, setPenuh] = useState(true);
  const tatalLalu = useRef(0);
  // Halaman baharu bermula dengan bar penuh (dilaras semasa render, bukan kesan).
  const [laluanLalu, setLaluanLalu] = useState(pathname);
  if (laluanLalu !== pathname) {
    setLaluanLalu(pathname);
    setPenuh(true);
  }

  // Kandungan menatal dalam bekasnya sendiri, bukan tetingkap.
  useEffect(() => {
    const el = document.getElementById(ID_KANDUNGAN);
    if (!el) return;
    tatalLalu.current = el.scrollTop;
    const urus = () => {
      // Lantunan getah iOS melaporkan kedudukan di luar julat dan arah yang
      // berbalik-balik; dikepit supaya bar tidak bertukar berulang kali.
      const maks = Math.max(0, el.scrollHeight - el.clientHeight);
      const kini = Math.min(Math.max(el.scrollTop, 0), maks);
      const beza = kini - tatalLalu.current;
      if (Math.abs(beza) < 4) return;
      setPenuh(beza < 0 || kini < 50);
      tatalLalu.current = kini;
    };
    el.addEventListener('scroll', urus, { passive: true });
    return () => el.removeEventListener('scroll', urus);
  }, [pathname]);

  useEffect(() => {
    const mq = window.matchMedia?.('(prefers-reduced-motion: reduce)');
    if (!mq) return;
    const segerak = () => setKurangGerak(mq.matches);
    segerak();
    mq.addEventListener('change', segerak);
    return () => mq.removeEventListener('change', segerak);
  }, []);

  // Letak kanta di atas tab aktif; ia meluncur antara tab melalui CSS.
  useEffect(() => {
    const nav = navRef.current;
    const ukur = () => {
      const pill = pillRefs.current[indeksAktif];
      if (!nav || !pill) {
        setKanta(k => ({ ...k, show: false }));
        return;
      }
      const nr = nav.getBoundingClientRect();
      const pr = pill.getBoundingClientRect();
      const lalu = indeksLalu.current;
      const tukarTab = lalu != null && lalu !== indeksAktif;
      setKantaBergerak(tukarTab && !kurangGerak);
      if (tukarTab && !kurangGerak) {
        setRegang({ aktif: true, keKanan: indeksAktif > lalu });
        if (pemasaRegang.current) clearTimeout(pemasaRegang.current);
        pemasaRegang.current = setTimeout(() => setRegang(r => ({ ...r, aktif: false })), 230);
      }
      indeksLalu.current = indeksAktif;
      setKanta({ x: pr.left - nr.left, top: pr.top - nr.top, w: pr.width, h: pr.height, show: true });
      setKantaSedia(true);
    };
    const raf = requestAnimationFrame(ukur);
    const ro = new ResizeObserver(() => requestAnimationFrame(ukur));
    if (nav) ro.observe(nav);
    return () => {
      cancelAnimationFrame(raf);
      ro.disconnect();
      if (pemasaRegang.current) clearTimeout(pemasaRegang.current);
    };
  }, [indeksAktif, kurangGerak]);

  const pil = (i: number, aktif: boolean, Ikon: typeof Clock3) => (
    <span
      ref={el => {
        pillRefs.current[i] = el;
      }}
      className={cn(
        // Kecut ketika ditekan: satu-satunya pengakuan ketikan (tiada getaran).
        'relative z-10 flex items-center justify-center rounded-full transition-all duration-300 active:scale-95',
        penuh ? 'h-9 w-12' : 'h-7 w-9',
      )}
    >
      <Ikon
        className={cn(
          'transition-all duration-300',
          penuh ? 'size-6' : 'size-5',
          aktif ? 'text-primary' : 'text-muted-foreground',
        )}
        strokeWidth={aktif ? 2.2 : 1.8}
      />
    </span>
  );

  return (
    <nav
      ref={navRef}
      aria-label={t.navigasi}
      style={{
        // Bawah dinaikkan separuh daripada kejatuhan tinggi, supaya bar mengecil ke tengahnya.
        bottom: penuh
          ? 'max(1.25rem, calc(env(safe-area-inset-bottom) + 0.5rem))'
          : 'calc(max(1.25rem, calc(env(safe-area-inset-bottom) + 0.5rem)) + 0.375rem)',
        width: penuh ? 'calc(100vw - 5rem)' : '17rem',
        height: penuh ? '4rem' : '3.25rem',
        transition: `width 350ms ${PEGAS}, height 350ms ${PEGAS}, bottom 350ms ${PEGAS}`,
      }}
      className={cn(
        'fixed left-1/2 z-40 flex -translate-x-1/2 items-center justify-around rounded-3xl px-2 lg:hidden',
        // Isian minimum: bar mengambil warna kandungan yang menatal di belakangnya.
        'bg-white/20 dark:bg-white/[0.04]',
        'border border-black/[0.06] dark:border-white/[0.06]',
        'backdrop-blur-sm backdrop-saturate-[2.2]',
        'shadow-[var(--shadow-e4),var(--shadow-lit)]',
      )}
    >
      {/* Kilauan atas ke bawah merentasi permukaan kaca */}
      <span
        aria-hidden
        className="pointer-events-none absolute inset-0 rounded-3xl bg-gradient-to-b from-white/30 via-transparent to-white/[0.06] dark:from-white/[0.12] dark:to-white/[0.02]"
      />
      {kanta.show && (
        <span
          aria-hidden
          style={{
            left: kanta.x,
            top: kanta.top,
            width: kanta.w,
            height: kanta.h,
            transformOrigin: regang.keKanan ? 'left center' : 'right center',
            transform: `scaleX(${regang.aktif ? 1.28 : 1})`,
            transition:
              kantaSedia && kantaBergerak
                ? `left 450ms ${PEGAS}, top 450ms ${PEGAS}, width 450ms ${PEGAS}, height 450ms ${PEGAS}, transform 300ms cubic-bezier(0.5,0,0.2,1)`
                : undefined,
          }}
          className="pointer-events-none absolute z-0 rounded-full bg-primary/20 ring-1 ring-primary/30 dark:bg-primary/25 dark:ring-primary/25"
        />
      )}
      {TAB.map(({ href, kunci, Ikon }, i) => {
        const aktif = i === indeksAktif;
        return (
          <Link
            key={href}
            href={href}
            aria-label={t[kunci]}
            aria-current={aktif ? 'page' : undefined}
            className="flex flex-1 items-center justify-center self-stretch"
          >
            {pil(i, aktif, Ikon)}
          </Link>
        );
      })}
      <button
        type="button"
        aria-label={t.lagi}
        onClick={() => window.dispatchEvent(new Event(PERISTIWA_BUKA_MENU))}
        className="flex flex-1 items-center justify-center self-stretch"
      >
        {pil(INDEKS_LAGI, lagiAktif, LayoutGrid)}
      </button>
    </nav>
  );
}
