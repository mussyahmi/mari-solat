'use client';

import { useState, useEffect, useId, useRef } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useTheme } from 'next-themes';
import { Loader2Icon, MenuIcon, Moon, Sun } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from '@/components/ui/sheet';
import { Separator } from '@/components/ui/separator';
import Logo from '@/components/Logo';
import Footer from '@/components/Footer';
import InstallButton from '@/components/InstallButton';
import CariMasjid from '@/components/CariMasjid';
import NavLinks from '@/components/NavLinks';
import ScrollableNav from '@/components/ScrollableNav';
import ButangAkaun from '@/components/ButangAkaun';
import { ID_KANDUNGAN, PERISTIWA_BUKA_MENU, PERISTIWA_KEADAAN_MENU } from '@/components/BarBawah';
import { APP_VERSION } from '@/lib/version';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { KOD_BAHASA } from '@/lib/bahasa';
import { bolehKanta, KANTA_PX, petaKanta } from '@/lib/kaca';
import { cn } from '@/lib/utils';

const ms = {
  bukaMenu: 'Buka menu',
  huraian: 'MariSolat: waktu solat Malaysia',
  keCerah: 'Tukar ke tema cerah',
  keGelap: 'Tukar ke tema gelap',
  tukarBahasa: 'Switch to English',
  apaBaru: 'Apa yang baru',
};
const en: typeof ms = {
  bukaMenu: 'Open menu',
  huraian: 'MariSolat: Malaysian prayer times',
  keCerah: 'Switch to light theme',
  keGelap: 'Switch to dark theme',
  tukarBahasa: 'Tukar ke Bahasa Melayu',
  apaBaru: "What's new",
};
const TEKS = { ms, en };

/**
 * Kepala aplikasi. Terapung di atas kandungan (kandungan menatal di bawahnya). Di bahagian
 * paling atas ia lutsinar dan bercantum dengan basuhan halaman; sebaik sahaja halaman ditatal
 * ia menjadi kapsul kaca cair, bahasa yang sama dengan bar bawah: kabur, tepu, kilauan dan
 * tepi spekular, bayang lembut, serta kanta tepi di Chromium (kaca beku di Safari/Firefox).
 * Tinggi kepala diterbitkan sebagai --tinggi-kepala supaya AppShell boleh memberi ruang atas.
 */
export default function Header() {
  const { resolvedTheme, setTheme } = useTheme();
  const [mounted, setMounted] = useState(false);
  const [laciBuka, setLaciBuka] = useState(false);
  const { bahasa, tukar } = useBahasa();
  const t = useTeks(TEKS);

  useEffect(() => setMounted(true), []);

  const pathname = usePathname();
  const kepalaRef = useRef<HTMLElement>(null);
  const kacaRef = useRef<HTMLSpanElement>(null);
  const idPenapis = `kepala-${useId().replace(/:/g, '')}`;
  const [ditatal, setDitatal] = useState(false);
  const [kurangGerak, setKurangGerak] = useState(false);
  const [kanta, setKanta] = useState<{ url: string; w: number; h: number } | null>(null);

  // Kaca hanya apabila kandungan tidak di bahagian paling atas. Lantunan getah iOS (kedudukan
  // negatif) dikepit kepada 0, jadi tarikan di atas kekal tanpa kaca.
  useEffect(() => {
    const el = document.getElementById(ID_KANDUNGAN);
    if (!el) return;
    const urus = () => setDitatal(Math.max(el.scrollTop, 0) > 0);
    urus();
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

  // Tinggi kepala untuk ruang atas kandungan (AppShell), dan peta kanta mengikut saiz kapsul.
  useEffect(() => {
    const kepala = kepalaRef.current;
    const kaca = kacaRef.current;
    if (!kepala || !kaca) return;
    const kanta = bolehKanta();
    let kunciLalu = '';
    const ukur = () => {
      document.documentElement.style.setProperty('--tinggi-kepala', `${kepala.offsetHeight}px`);
      if (!kanta) return;
      const w = Math.round(kaca.offsetWidth);
      const h = Math.round(kaca.offsetHeight);
      const kunci = `${w}x${h}`;
      if (kunci === kunciLalu || w < 8 || h < 8) return;
      kunciLalu = kunci;
      const url = petaKanta(w, h);
      if (url) setKanta({ url, w, h });
    };
    ukur();
    const ro = new ResizeObserver(ukur);
    ro.observe(kepala);
    ro.observe(kaca);
    return () => ro.disconnect();
  }, []);

  // Tab "Lagi" di bar bawah membuka laci yang sama.
  useEffect(() => {
    const buka = () => setLaciBuka(true);
    window.addEventListener(PERISTIWA_BUKA_MENU, buka);
    return () => window.removeEventListener(PERISTIWA_BUKA_MENU, buka);
  }, []);

  // Beritahu tab "Lagi" sama ada laci terbuka (untuk aria-expanded).
  useEffect(() => {
    window.dispatchEvent(new CustomEvent(PERISTIWA_KEADAAN_MENU, { detail: laciBuka }));
  }, [laciBuka]);

  return (
    <header ref={kepalaRef} className="absolute inset-x-0 top-0 z-50 w-full py-4">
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
      {/* Kesan tepi tatal (seperti iOS 26): kandungan yang lalu di atas kapsul dikabur dan
          dipudar ke warna latar, jadi ia tidak kelihatan tajam di celah antara kapsul dan tepi. */}
      <span
        aria-hidden
        className="pointer-events-none absolute inset-0 bg-gradient-to-b from-background/90 via-background/40 to-transparent backdrop-blur-[6px] [mask-image:linear-gradient(to_bottom,black_55%,transparent)]"
        style={{
          opacity: ditatal ? 1 : 0,
          visibility: ditatal ? 'visible' : 'hidden',
          transition: kurangGerak ? undefined : `opacity 220ms ease-out, visibility 0s ${ditatal ? '0s' : '220ms'}`,
        }}
      />
      <div className="relative mx-auto flex w-full max-w-7xl items-center justify-between px-5 lg:px-10">
      {/* Kapsul kaca di belakang kandungan kepala: muncul bila ditatal, hilang di atas. Selepas
          pudar ia disembunyikan (visibility) supaya penapis tidak dilukis tanpa perlu. */}
      <span
        ref={kacaRef}
        aria-hidden
        className={cn(
          'pointer-events-none absolute -inset-y-2 inset-x-2 overflow-hidden rounded-full lg:inset-x-6',
          kanta ? 'bg-card/60 dark:bg-card/50' : 'bg-card/80 dark:bg-card/70',
          'backdrop-blur-[16px] backdrop-saturate-[1.7]',
          'shadow-[var(--kaca-bayang),var(--kaca-tepi)]',
        )}
        style={{
          opacity: ditatal ? 1 : 0,
          visibility: ditatal ? 'visible' : 'hidden',
          transform: ditatal ? undefined : 'scale(0.98)',
          transition: kurangGerak
            ? undefined
            : `opacity 220ms ease-out, transform 220ms ease-out, visibility 0s ${ditatal ? '0s' : '220ms'}`,
          backdropFilter: kanta ? `url(#${idPenapis})` : undefined,
        }}
      >
        {/* Kilauan spekular: cahaya dari atas kiri merentasi kaca */}
        <span className="absolute inset-0 rounded-full bg-[radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.45),transparent_60%)] dark:bg-[radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.08),transparent_60%)]" />
      </span>
      <div className="relative flex w-full items-center justify-between">
      <Link href="/" aria-label="MariSolat">
        <Logo />
      </Link>

      <div className="flex items-center gap-1">
      <Sheet open={laciBuka} onOpenChange={setLaciBuka}>
        <SheetTrigger asChild>
          {/* Pada telefon, tab "Lagi" di bawah menggantikan butang ini. */}
          <Button variant="ghost" size="sm" aria-label={t.bukaMenu} className="max-lg:hidden">
            <MenuIcon />
          </Button>
        </SheetTrigger>
        <SheetContent side="right" className="w-72">
          <SheetHeader>
            <SheetTitle asChild>
              <Link href="/" onClick={() => setLaciBuka(false)} aria-label="MariSolat" className="flex justify-center">
                <Logo tagline />
              </Link>
            </SheetTitle>
            <SheetDescription className="sr-only">{t.huraian}</SheetDescription>
          </SheetHeader>
          <ScrollableNav>
            <div className="px-4">
              <NavLinks onNavigate={() => setLaciBuka(false)} />
            </div>
          </ScrollableNav>
          <SheetFooter>
            <Separator />
            <div className="flex flex-col gap-2.5">
              <CariMasjid />
              <Footer />
              <InstallButton />
              {/* Nombor versi membuka log perubahan. */}
              <Link href="/apa-baru" onClick={() => setLaciBuka(false)} className="text-xs text-muted-foreground underline-offset-4 hover:text-foreground hover:underline">
                v{APP_VERSION} · {t.apaBaru}
              </Link>
            </div>
          </SheetFooter>
        </SheetContent>
      </Sheet>

      {/* Menunjukkan bahasa yang akan ditukar ke, bukan yang aktif — label
          ialah tindakan, sama seperti ikon tema di sebelahnya. */}
      <Button
        variant="ghost"
        size="sm"
        onClick={() => tukar(bahasa === 'ms' ? 'en' : 'ms')}
        aria-label={t.tukarBahasa}
        className="text-xs font-semibold tracking-wide"
      >
        {KOD_BAHASA[bahasa === 'ms' ? 'en' : 'ms']}
      </Button>

      {!mounted ? (
        <Button variant="ghost" size="sm" aria-hidden>
          <Loader2Icon className="animate-spin" />
        </Button>
      ) : (
        <Button
          variant="ghost"
          size="sm"
          onClick={() => setTheme(resolvedTheme === 'dark' ? 'light' : 'dark')}
          aria-label={resolvedTheme === 'dark' ? t.keCerah : t.keGelap}
        >
          {resolvedTheme === 'dark' ? <Sun /> : <Moon />}
        </Button>
      )}

      {/* Avatar di sudut, bukan di antara dua ikon monokrom: ia satu-satunya
          elemen berwarna penuh di sini, jadi menyelitkannya di tengah
          menjadikannya sauh visual kepala dan memisahkan dua ikon yang
          sepatutnya berkumpul. Togol tema juga berpindah keluar dari sudut —
          ia ditetapkan sekali sahaja seumur hidup, jadi ia tidak sepatutnya
          memiliki slot paling mudah dicapai. */}
      <span className="ml-1">
        <ButangAkaun />
      </span>
      </div>
      </div>
      </div>
    </header>
  );
}
