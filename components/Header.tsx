'use client';

import { useState, useEffect, useRef } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { MenuIcon } from 'lucide-react';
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
import { useTeks } from '@/components/BahasaProvider';
import { cn } from '@/lib/utils';

const ms = {
  bukaMenu: 'Buka menu',
  huraian: 'MariSolat: waktu solat Malaysia',
  apaBaru: 'Apa yang baru',
};
const en: typeof ms = {
  bukaMenu: 'Open menu',
  huraian: 'MariSolat: Malaysian prayer times',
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
  const [laciBuka, setLaciBuka] = useState(false);
  const t = useTeks(TEKS);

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

      {/* Bahasa dan mod cerah/gelap hanya di Tetapan (21 Dis 2026): ia ditetapkan
          sekali sahaja, jadi kepala hanya memegang logo dan avatar akaun. */}
      <span className="ml-1">
        <ButangAkaun />
      </span>
      </div>
      </div>
    </header>
  );
}
