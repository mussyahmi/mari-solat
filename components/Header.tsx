'use client';

import { useState, useEffect, useRef } from 'react';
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
 * Kepala aplikasi: bar selebar skrin di bahagian atas, seperti KiraPoket. Kandungan menatal di
 * bawahnya. Di bahagian paling atas ia hanyalah halaman (lutsinar, jadi basuhan kelihatan, tanpa
 * garis); sebaik sahaja ada kandungan di bawahnya ia menjadi kaca: latar separa lutsinar, kabur
 * dan tepu, dengan garis halus di bawah. Tinggi kepala diterbitkan sebagai --tinggi-kepala supaya
 * AppShell boleh memberi ruang atas yang tepat.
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
  const [ditatal, setDitatal] = useState(false);

  // Kandungan menatal di dalam ID_KANDUNGAN, bukan tetingkap. Lantunan getah iOS (kedudukan
  // negatif, atau melebihi hujung) dikepit, jadi tarikan di atas kekal sebagai bahagian atas.
  useEffect(() => {
    const el = document.getElementById(ID_KANDUNGAN);
    if (!el) return;
    const urus = () => {
      const maks = Math.max(0, el.scrollHeight - el.clientHeight);
      setDitatal(Math.min(Math.max(el.scrollTop, 0), maks) > 0);
    };
    urus();
    el.addEventListener('scroll', urus, { passive: true });
    return () => el.removeEventListener('scroll', urus);
  }, [pathname]);

  // Tinggi kepala untuk ruang atas kandungan (AppShell).
  useEffect(() => {
    const kepala = kepalaRef.current;
    if (!kepala) return;
    const ukur = () =>
      document.documentElement.style.setProperty('--tinggi-kepala', `${kepala.offsetHeight}px`);
    ukur();
    const ro = new ResizeObserver(ukur);
    ro.observe(kepala);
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
    <header
      ref={kepalaRef}
      className={cn(
        'absolute inset-x-0 top-0 z-50 w-full border-b py-3',
        'transition-[background-color,border-color,backdrop-filter] duration-300 motion-reduce:transition-none',
        ditatal
          ? 'bg-background/60 backdrop-blur-xl backdrop-saturate-[1.8] border-border/60'
          : 'bg-transparent border-transparent',
      )}
    >
      <div className="mx-auto flex w-full max-w-7xl items-center justify-between px-5 lg:px-10">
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
        className="sentuh text-xs font-semibold tracking-wide"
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
          className="sentuh"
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
    </header>
  );
}
