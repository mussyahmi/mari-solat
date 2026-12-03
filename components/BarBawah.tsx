'use client';

import { useEffect, useId, useRef, useState, type ReactElement } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useTeks } from '@/components/BahasaProvider';
import { isActivePath } from '@/lib/nav';
import { cn } from '@/lib/utils';

export const PERISTIWA_BUKA_MENU = 'msolat-buka-menu';
/** Dihantar oleh Header apabila laci dibuka/ditutup (detail: boolean), untuk aria-expanded. */
export const PERISTIWA_KEADAAN_MENU = 'msolat-keadaan-menu';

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

type Ikon = (p: { className?: string }) => ReactElement;

/*
 * Ikon penuh seperti SF Symbols di bar tab iOS (dan ikon Material penuh di Android): jam,
 * daun, kalendar bertanda, kompas dan grid. lucide tiada set penuh, jadi dilukis di sini.
 */
const IkonWaktu: Ikon = ({ className }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className={className}>
    <path d="M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zm3.3 14.71L11 12.41V7h2v4.59l3.71 3.71-1.42 1.41z" />
  </svg>
);
const IkonAmalan: Ikon = ({ className }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className={className}>
    <path d="M6.05 8.05c-2.73 2.73-2.73 7.15-.02 9.88 1.47-3.4 4.09-6.24 7.36-7.93-2.77 2.34-4.71 5.61-5.39 9.32 2.6 1.23 5.8.78 7.95-1.37C19.43 14.47 20 4 20 4S9.53 4.57 6.05 8.05z" />
  </svg>
);
const IkonQada: Ikon = ({ className }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className={className}>
    <path
      fillRule="evenodd"
      d="M7 2h2v2h6V2h2v2h1a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3h1V2zm.4 12.4 1.06-1.06L11 15.88l4.54-4.54 1.06 1.06L11 18l-3.6-3.6z"
    />
  </svg>
);
const IkonKiblat: Ikon = ({ className }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className={className}>
    <path
      fillRule="evenodd"
      d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm2.19 12.19L6 18l3.81-8.19L18 6l-3.81 8.19zM12 10.9a1.1 1.1 0 1 0 0 2.2 1.1 1.1 0 0 0 0-2.2z"
    />
  </svg>
);
const IkonLagi: Ikon = ({ className }) => (
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className={className}>
    <rect x="3" y="3" width="8" height="8" rx="2.2" />
    <rect x="13" y="3" width="8" height="8" rx="2.2" />
    <rect x="3" y="13" width="8" height="8" rx="2.2" />
    <rect x="13" y="13" width="8" height="8" rx="2.2" />
  </svg>
);

const TAB = [
  { href: '/', kunci: 'waktu', Ikon: IkonWaktu },
  { href: '/amalan', kunci: 'amalan', Ikon: IkonAmalan },
  { href: '/qada-solat', kunci: 'qada', Ikon: IkonQada },
  { href: '/arah-kiblat', kunci: 'kiblat', Ikon: IkonKiblat },
] as const;

const BILANGAN = TAB.length + 1;
const INDEKS_LAGI = TAB.length;

/** Lengkung pegas: melepasi sasaran sedikit, kemudian mendap. */
const PEGAS = 'cubic-bezier(0.34,1.45,0.55,1)';

/** Jarak bar dari tepi skrin, seperti bar tab iOS 26 (kira-kira 21pt). */
const SISI = '1.25rem';
const SISI_REM = 1.25;
const TINGGI_PENUH_REM = 3.875;
const SAIZ_KECIL_REM = 3.375;
const BAWAH = 'max(1.25rem, calc(env(safe-area-inset-bottom) + 0.25rem))';

/** Jarak tatal ke bawah (px) selepas ketik kapsul sebelum bar boleh mengecil semula. */
const AMBANG_SELEPAS_KETIK = 80;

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
  const IkonAktif = lagiAktif ? IkonLagi : TAB[indeksAktif].Ikon;

  const idPenapis = `kaca-${useId().replace(/:/g, '')}`;
  const navRef = useRef<HTMLElement>(null);
  const barisRef = useRef<HTMLDivElement>(null);
  const kecilRef = useRef<HTMLButtonElement>(null);
  const fokusIkut = useRef(false);
  type Peta = { url: string; w: number; h: number };
  const [kanta, setKanta] = useState<{ penuh: Peta; kecil: Peta } | null>(null);
  const [laciBuka, setLaciBuka] = useState(false);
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
  /**
   * Selepas ketik pada kapsul: baki momentum tatal diabaikan. Pengawal dilepaskan apabila gerak
   * isyarat baharu bermula (wheel/touchstart/pointerdown) atau tatal senyap lebih 500ms; selepas
   * itu bar hanya mengecil bila tatal ke bawah melepasi ambang daripada garis dasar.
   */
  const jaga = useRef<{ segar: boolean; dasar: number; akhir: number } | null>(null);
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
    const kedudukan = () => Math.min(Math.max(el.scrollTop, 0), Math.max(0, el.scrollHeight - el.clientHeight));
    const urus = () => {
      // Lantunan getah iOS melaporkan kedudukan di luar julat; dikepit supaya
      // bar tidak bertukar berulang kali.
      const kini = kedudukan();
      const j = jaga.current;
      if (j) {
        const sekarang = performance.now();
        // Tatal senyap lama: momentum sudah tamat, ini tatal baharu.
        if (!j.segar && sekarang - j.akhir > 500) {
          j.segar = true;
          j.dasar = tatalLalu.current;
        }
        j.akhir = sekarang;
        if (!j.segar) {
          tatalLalu.current = kini;
          return;
        }
        if (kini < j.dasar) j.dasar = kini;
        if (kini - j.dasar < AMBANG_SELEPAS_KETIK) {
          tatalLalu.current = kini;
          return;
        }
        jaga.current = null;
      }
      const beza = kini - tatalLalu.current;
      if (Math.abs(beza) < 4) return;
      const jadiPenuh = beza < 0 || kini < 50;
      // Jika fokus papan kekunci berada dalam lapisan yang akan disembunyikan, ia dipindahkan
      // ke lapisan yang kelihatan selepas bertukar (bukan jatuh ke <body>).
      if (!jadiPenuh && barisRef.current?.contains(document.activeElement)) fokusIkut.current = true;
      if (jadiPenuh && document.activeElement === kecilRef.current) fokusIkut.current = true;
      setPenuh(jadiPenuh);
      tatalLalu.current = kini;
    };
    // Gerak isyarat baharu menamatkan momentum: garis dasar ialah kedudukan semasa.
    const segar = () => {
      const j = jaga.current;
      if (!j || j.segar) return;
      j.segar = true;
      j.dasar = kedudukan();
      tatalLalu.current = j.dasar;
    };
    el.addEventListener('scroll', urus, { passive: true });
    el.addEventListener('wheel', segar, { passive: true });
    el.addEventListener('touchstart', segar, { passive: true });
    el.addEventListener('pointerdown', segar, { passive: true });
    return () => {
      el.removeEventListener('scroll', urus);
      el.removeEventListener('wheel', segar);
      el.removeEventListener('touchstart', segar);
      el.removeEventListener('pointerdown', segar);
      jaga.current = null;
    };
  }, [pathname]);

  useEffect(() => {
    const mq = window.matchMedia?.('(prefers-reduced-motion: reduce)');
    if (!mq) return;
    const segerak = () => setKurangGerak(mq.matches);
    segerak();
    mq.addEventListener('change', segerak);
    return () => mq.removeEventListener('change', segerak);
  }, []);

  useEffect(() => {
    if (!fokusIkut.current) return;
    fokusIkut.current = false;
    if (penuh) barisRef.current?.querySelector<HTMLElement>('[aria-current="page"], button')?.focus();
    else kecilRef.current?.focus();
  }, [penuh]);

  // Peta kanta kecil hanya dipakai selepas bar selesai mengecil. Kawasan penapis kecil tetap
  // 54x54, jadi jika dipakai semasa bar masih lebar, bahagian kanan bar hilang kaburnya.
  // Kembang terus memakai peta penuh (kawasannya meliputi bar yang sedang membesar).
  const [kecilSedia, setKecilSedia] = useState(false);
  if (penuh && kecilSedia) setKecilSedia(false);
  useEffect(() => {
    if (penuh) return;
    const nav = navRef.current;
    const siap = () => {
      clearTimeout(pemasa);
      setKecilSedia(true);
    };
    const tamat = (e: TransitionEvent) => {
      if (e.target === nav && e.propertyName === 'width') siap();
    };
    nav?.addEventListener('transitionend', tamat);
    const pemasa = setTimeout(siap, 520); // sandaran jika transitionend tidak tiba
    return () => {
      clearTimeout(pemasa);
      nav?.removeEventListener('transitionend', tamat);
    };
  }, [penuh]);

  // aria-expanded pada tab "Lagi" mengikut laci di Header.
  useEffect(() => {
    const ikut = (e: Event) => setLaciBuka(!!(e as CustomEvent<boolean>).detail);
    window.addEventListener(PERISTIWA_KEADAAN_MENU, ikut);
    return () => window.removeEventListener(PERISTIWA_KEADAAN_MENU, ikut);
  }, []);

  // Dua peta kanta (penuh dan kecil) dibina daripada saiz SASARAN, bukan saiz semasa, jadi
  // kaca tidak bertukar rupa semasa bar mengecil/kembang. Dibina semula apabila lebar tetingkap
  // berubah (putaran) atau saiz fon akar berubah.
  useEffect(() => {
    if (!bolehKanta()) return;
    let pemasa: ReturnType<typeof setTimeout> | undefined;
    let kunciLalu = '';
    const bina = () => {
      const rem = parseFloat(getComputedStyle(document.documentElement).fontSize) || 16;
      const w = Math.round(window.innerWidth - 2 * SISI_REM * rem);
      const h = Math.round(TINGGI_PENUH_REM * rem);
      const k = Math.round(SAIZ_KECIL_REM * rem);
      const kunci = `${w}x${h}x${k}`;
      if (kunci === kunciLalu || w < 8) return;
      kunciLalu = kunci;
      const urlPenuh = petaKanta(w, h);
      const urlKecil = petaKanta(k, k);
      if (urlPenuh && urlKecil) setKanta({ penuh: { url: urlPenuh, w, h }, kecil: { url: urlKecil, w: k, h: k } });
    };
    const tunda = () => {
      clearTimeout(pemasa);
      pemasa = setTimeout(bina, 120);
    };
    bina();
    window.addEventListener('resize', tunda);
    return () => {
      clearTimeout(pemasa);
      window.removeEventListener('resize', tunda);
    };
  }, []);

  const peralihan = (nilai: string) => (kurangGerak ? undefined : nilai);
  const jenisPeta = penuh || !(kecilSedia || kurangGerak) ? 'penuh' : 'kecil';

  return (
    <>
      {kanta && (
        <svg aria-hidden width="0" height="0" className="pointer-events-none absolute">
          {(['penuh', 'kecil'] as const).map(jenis => {
            const { url, w, h } = kanta[jenis];
            return (
              <filter
                key={jenis}
                id={`${idPenapis}-${jenis}`}
                x="0"
                y="0"
                width={w}
                height={h}
                filterUnits="userSpaceOnUse"
                colorInterpolationFilters="sRGB"
              >
                <feImage href={url} x="0" y="0" width={w} height={h} preserveAspectRatio="none" result="peta" />
                <feGaussianBlur in="SourceGraphic" stdDeviation="2.5" result="kabur" />
                <feDisplacementMap in="kabur" in2="peta" scale={KANTA_PX * 2} xChannelSelector="R" yChannelSelector="G" result="biasan" />
                <feColorMatrix in="biasan" type="saturate" values="1.7" />
              </filter>
            );
          })}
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
          backdropFilter: kanta ? `url(#${idPenapis}-${jenisPeta})` : undefined,
        }}
        className={cn(
          'fixed z-40 overflow-hidden rounded-full lg:hidden',
          // Kaca: isian warna kad, dikaburkan dan ditepu. Dengan kanta (Chromium)
          // isian lebih nipis kerana penapis SVG membiaskan kandungan; tanpa kanta
          // (Safari, Firefox) kaca beku lebih tebal supaya teks di belakang tidak
          // bersaing dengan label tab. Pilihan ini tetap dalam kedua-dua saiz.
          kanta ? 'bg-card/60 dark:bg-card/50' : 'bg-card/80 dark:bg-card/70',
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
          ref={barisRef}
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
            aria-haspopup="dialog"
            aria-expanded={laciBuka}
            onClick={() => window.dispatchEvent(new Event(PERISTIWA_BUKA_MENU))}
            className="relative z-10 flex-1 rounded-full"
          >
            <Isi Ikon={IkonLagi} label={t.lagi} aktif={lagiAktif} />
          </button>
        </div>

        {/* Kapsul kecil: hanya ikon tab terpilih. Ketik untuk kembangkan. */}
        <button
          ref={kecilRef}
          type="button"
          aria-label={t.kembang}
          inert={penuh}
          onClick={() => {
            fokusIkut.current = true;
            const el = document.getElementById(ID_KANDUNGAN);
            if (el) {
              const kini = Math.min(Math.max(el.scrollTop, 0), Math.max(0, el.scrollHeight - el.clientHeight));
              tatalLalu.current = kini;
              jaga.current = { segar: false, dasar: kini, akhir: performance.now() };
            }
            setPenuh(true);
          }}
          className="absolute inset-y-0 left-0 flex w-[3.375rem] items-center justify-center rounded-full text-primary active:scale-90"
          style={{
            opacity: penuh ? 0 : 1,
            transition: peralihan(`opacity ${penuh ? '120ms' : '260ms 140ms'} ease-out, transform 200ms ease-out`),
          }}
        >
          <IkonAktif className="size-6" />
        </button>
      </nav>
    </>
  );
}

function Isi({ Ikon, label, aktif }: { Ikon: Ikon; label: string; aktif: boolean }) {
  return (
    <span
      className={cn(
        // Kecut sedikit ketika ditekan: satu-satunya pengakuan ketikan (tiada getaran).
        'flex size-full flex-col items-center justify-center gap-0.5 transition-transform duration-200 active:scale-95',
        aktif ? 'text-primary' : 'text-foreground',
      )}
    >
      <Ikon className="size-[1.375rem]" />
      <span className={cn('text-[0.625rem] leading-none tracking-tight', aktif ? 'font-semibold' : 'font-medium')}>
        {label}
      </span>
    </span>
  );
}
