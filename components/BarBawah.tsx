'use client';

import { useEffect, useId, useRef, useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { CalendarCheck2, Clock3, Compass, LayoutGrid, Sprout } from 'lucide-react';
import { useTeks } from '@/components/BahasaProvider';
import { isActivePath } from '@/lib/nav';
import { cn } from '@/lib/utils';

export const PERISTIWA_BUKA_MENU = 'msolat-buka-menu';

/** id bekas kandungan yang menatal (dalam AppShell); bar mendengar tatalnya. */
export const ID_KANDUNGAN = 'kandungan-utama';

const ms = {
  waktu: 'Waktu',
  amalan: 'Amalan',
  qada: 'Qada',
  kiblat: 'Kiblat',
  lagi: 'Lagi',
  navigasi: 'Navigasi utama',
  kembang: 'Tunjuk semua tab',
};
const en: typeof ms = {
  waktu: 'Times',
  amalan: 'Ibadah',
  qada: 'Qada',
  kiblat: 'Qibla',
  lagi: 'More',
  navigasi: 'Main navigation',
  kembang: 'Show all tabs',
};
const TEKS = { ms, en };

const TAB = [
  { href: '/', kunci: 'waktu', Ikon: Clock3 },
  { href: '/amalan', kunci: 'amalan', Ikon: Sprout },
  { href: '/qada-solat', kunci: 'qada', Ikon: CalendarCheck2 },
  { href: '/arah-kiblat', kunci: 'kiblat', Ikon: Compass },
] as const;

const BILANGAN = TAB.length + 1;
const INDEKS_LAGI = TAB.length;

/** Lengkung pegas: melepasi sasaran sedikit, kemudian mendap. */
const PEGAS = 'cubic-bezier(0.34,1.45,0.55,1)';

/** Jarak bar dari tepi skrin, seperti bar tab iOS 26 (kira-kira 21pt). */
const SISI = '1.25rem';
const BAWAH = 'max(1.25rem, calc(env(safe-area-inset-bottom) + 0.25rem))';

/** Anjakan maksimum kanta di tepi kaca, dalam piksel. */
const KANTA_PX = 9;
/** Lebar jalur tepi yang membiaskan, dalam piksel. */
const JALUR_PX = 16;

/**
 * Peta anjakan untuk feDisplacementMap: di dalam jalur tepi kapsul, setiap
 * piksel menunjuk ke dalam (merah = x, hijau = y, 128 = tiada anjakan), jadi
 * kandungan di tepi kelihatan dibesarkan dan dibengkokkan seperti kanta.
 */
function petaKanta(w: number, h: number): string | null {
  const kanvas = document.createElement('canvas');
  kanvas.width = w;
  kanvas.height = h;
  const ktx = kanvas.getContext('2d');
  if (!ktx) return null;
  const img = ktx.createImageData(w, h);
  const r = h / 2;
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const pusatX = Math.min(Math.max(x + 0.5, r), w - r);
      const vx = x + 0.5 - pusatX;
      const vy = y + 0.5 - r;
      const jarak = Math.hypot(vx, vy) || 1;
      const dalam = r - jarak; // jarak ke tepi, positif di dalam
      let dx = 0;
      let dy = 0;
      if (dalam > 0 && dalam < JALUR_PX) {
        const k = (1 - dalam / JALUR_PX) ** 2;
        dx = (-vx / jarak) * k;
        dy = (-vy / jarak) * k;
      }
      const i = (y * w + x) * 4;
      img.data[i] = Math.round(128 + 127 * dx);
      img.data[i + 1] = Math.round(128 + 127 * dy);
      img.data[i + 2] = 128;
      img.data[i + 3] = 255;
    }
  }
  ktx.putImageData(img, 0, 0);
  return kanvas.toDataURL();
}

/**
 * Hanya Chromium melaksanakan url(#penapis-svg) dalam backdrop-filter.
 * Safari menerima sintaksnya tetapi tidak melukisnya, jadi CSS.supports tidak
 * boleh dipercayai; userAgentData hanya wujud dalam Chromium (termasuk
 * Chrome Android), bukan dalam WebKit (termasuk Chrome di iOS).
 */
function bolehKanta(): boolean {
  const uad = (navigator as Navigator & { userAgentData?: { brands?: { brand: string }[] } }).userAgentData;
  return !!uad?.brands?.some(b => b.brand === 'Chromium');
}

/**
 * Bar tab bawah untuk telefon, meniru bar tab kaca cair iOS 26: kapsul
 * terapung dengan ikon dan label kecil, pil kaca lebih cerah di belakang tab
 * terpilih (ikon dan label berwarna tema), dan kaca yang membiaskan kandungan
 * di tepinya (Chromium) atau kaca beku (Safari, Firefox). Menatal ke bawah
 * mengecilkannya kepada satu kapsul kecil berisi ikon tab terpilih di sebelah
 * kiri; menatal ke atas atau tiba di atas mengembangkannya semula.
 */
export default function BarBawah() {
  const pathname = usePathname();
  const t = useTeks(TEKS);
  const lagiAktif = !TAB.some(tab => isActivePath(pathname, tab.href));
  const indeksAktif = lagiAktif ? INDEKS_LAGI : TAB.findIndex(tab => isActivePath(pathname, tab.href));
  const IkonAktif = lagiAktif ? LayoutGrid : TAB[indeksAktif].Ikon;

  const idPenapis = `kaca-${useId().replace(/:/g, '')}`;
  const navRef = useRef<HTMLElement>(null);
  const [kanta, setKanta] = useState<{ url: string; w: number; h: number } | null>(null);
  const [kurangGerak, setKurangGerak] = useState(false);

  // Pil meregang hanya apabila tab benar-benar bertukar (bukan pada muat pertama).
  const [indeksLalu, setIndeksLalu] = useState(indeksAktif);
  const [regang, setRegang] = useState<{ kiraan: number; keKanan: boolean }>({ kiraan: 0, keKanan: true });
  if (indeksLalu !== indeksAktif) {
    setIndeksLalu(indeksAktif);
    setRegang(r => ({ kiraan: r.kiraan + 1, keKanan: indeksAktif > indeksLalu }));
  }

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
      // Lantunan getah iOS melaporkan kedudukan di luar julat; dikepit supaya
      // bar tidak bertukar berulang kali.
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

  // Peta kanta dibina semula apabila saiz bar mendap (selepas animasi).
  useEffect(() => {
    const nav = navRef.current;
    if (!nav || !bolehKanta()) return;
    let pemasa: ReturnType<typeof setTimeout> | undefined;
    const bina = () => {
      const w = Math.round(nav.offsetWidth);
      const h = Math.round(nav.offsetHeight);
      if (w < 8 || h < 8) return;
      const url = petaKanta(w, h);
      if (url) setKanta({ url, w, h });
    };
    const ro = new ResizeObserver(() => {
      clearTimeout(pemasa);
      pemasa = setTimeout(bina, 120);
    });
    ro.observe(nav);
    bina();
    return () => {
      clearTimeout(pemasa);
      ro.disconnect();
    };
  }, []);

  const peralihan = (nilai: string) => (kurangGerak ? undefined : nilai);
  // Kanta hanya digunakan apabila petanya sepadan dengan saiz semasa.
  const kantaSah = kanta && penuh === (kanta.h > 56);

  return (
    <>
      {kanta && (
        <svg aria-hidden width="0" height="0" className="pointer-events-none absolute">
          <filter
            id={idPenapis}
            x="0"
            y="0"
            width={kanta.w}
            height={kanta.h}
            filterUnits="userSpaceOnUse"
            colorInterpolationFilters="sRGB"
          >
            <feImage href={kanta.url} x="0" y="0" width={kanta.w} height={kanta.h} preserveAspectRatio="none" result="peta" />
            <feGaussianBlur in="SourceGraphic" stdDeviation="2.5" result="kabur" />
            <feDisplacementMap in="kabur" in2="peta" scale={KANTA_PX * 2} xChannelSelector="R" yChannelSelector="G" result="biasan" />
            <feColorMatrix in="biasan" type="saturate" values="1.7" />
          </filter>
        </svg>
      )}
      <nav
        ref={navRef}
        aria-label={t.navigasi}
        data-penuh={penuh ? '' : undefined}
        style={{
          left: SISI,
          bottom: BAWAH,
          width: penuh ? `calc(100vw - 2 * ${SISI})` : '3.375rem',
          height: penuh ? '3.875rem' : '3.375rem',
          transition: peralihan(`width 480ms ${PEGAS}, height 480ms ${PEGAS}`),
          backdropFilter: kantaSah ? `url(#${idPenapis})` : undefined,
        }}
        className={cn(
          'fixed z-40 overflow-hidden rounded-full lg:hidden',
          // Kaca: isian warna kad, dikaburkan dan ditepu. Dengan kanta (Chromium)
          // isian lebih nipis kerana penapis SVG membiaskan kandungan; tanpa kanta
          // (Safari, Firefox) kaca beku lebih tebal supaya teks di belakang tidak
          // bersaing dengan label tab.
          kantaSah ? 'bg-card/60 dark:bg-card/50' : 'bg-card/80 dark:bg-card/70',
          'backdrop-blur-[16px] backdrop-saturate-[1.7]',
          'shadow-[var(--kaca-bayang),var(--kaca-tepi)]',
        )}
      >
        {/* Kilauan spekular: cahaya dari atas kiri merentasi kaca */}
        <span
          aria-hidden
          className="pointer-events-none absolute inset-0 rounded-full bg-[radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.45),transparent_60%)] dark:bg-[radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.08),transparent_60%)]"
        />

        {/* Baris tab penuh. Lebarnya tetap supaya bar yang mengecil memotongnya
            dari kanan, bukan memicitnya. */}
        <div
          inert={!penuh}
          className="absolute inset-y-0 left-0 flex px-1 py-1"
          style={{
            width: `calc(100vw - 2 * ${SISI})`,
            opacity: penuh ? 1 : 0,
            transition: peralihan(`opacity ${penuh ? '260ms 120ms' : '160ms'} ease-out`),
          }}
        >
          {/* Pil pilihan: lebar satu tab, meluncur dengan pegas dan meregang */}
          <span
            aria-hidden
            className="pointer-events-none absolute inset-y-1 left-1"
            style={{
              width: `calc((100% - 0.5rem) / ${BILANGAN})`,
              transform: `translateX(${indeksAktif * 100}%)`,
              transition: peralihan(`transform 520ms ${PEGAS}`),
            }}
          >
            <span
              key={regang.kiraan}
              className="block size-full rounded-full bg-black/[0.07] shadow-[inset_0_1px_0_rgb(255_255_255/0.6)] dark:bg-white/[0.12] dark:shadow-[inset_0_1px_0_rgb(255_255_255/0.08)]"
              style={{
                transformOrigin: regang.keKanan ? 'left center' : 'right center',
                animation: regang.kiraan > 0 && !kurangGerak ? `kaca-regang 520ms ${PEGAS}` : undefined,
              }}
            />
          </span>

          {TAB.map(({ href, kunci, Ikon }, i) => (
            <Link
              key={href}
              href={href}
              aria-current={i === indeksAktif ? 'page' : undefined}
              className="relative z-10 flex-1 rounded-full"
            >
              <Isi Ikon={Ikon} label={t[kunci]} aktif={i === indeksAktif} />
            </Link>
          ))}
          <button
            type="button"
            onClick={() => window.dispatchEvent(new Event(PERISTIWA_BUKA_MENU))}
            className="relative z-10 flex-1 rounded-full"
          >
            <Isi Ikon={LayoutGrid} label={t.lagi} aktif={lagiAktif} />
          </button>
        </div>

        {/* Kapsul kecil: hanya ikon tab terpilih. Ketik untuk kembangkan. */}
        <button
          type="button"
          aria-label={t.kembang}
          inert={penuh}
          onClick={() => setPenuh(true)}
          className="absolute inset-y-0 left-0 flex w-[3.375rem] items-center justify-center rounded-full text-primary active:scale-90"
          style={{
            opacity: penuh ? 0 : 1,
            transition: peralihan(`opacity ${penuh ? '120ms' : '260ms 140ms'} ease-out, transform 200ms ease-out`),
          }}
        >
          <IkonAktif className="size-6" strokeWidth={2.2} />
        </button>
      </nav>
    </>
  );
}

function Isi({ Ikon, label, aktif }: { Ikon: typeof Clock3; label: string; aktif: boolean }) {
  return (
    <span
      className={cn(
        // Kecut sedikit ketika ditekan: satu-satunya pengakuan ketikan (tiada getaran).
        'flex size-full flex-col items-center justify-center gap-0.5 transition-transform duration-200 active:scale-95',
        aktif ? 'text-primary' : 'text-foreground',
      )}
    >
      <Ikon className="size-[1.375rem]" strokeWidth={aktif ? 2.3 : 1.9} />
      <span className={cn('text-[0.625rem] leading-none tracking-tight', aktif ? 'font-semibold' : 'font-medium')}>
        {label}
      </span>
    </span>
  );
}
