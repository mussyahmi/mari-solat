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
import InstallButton from '@/components/InstallButton';
import NavLinks from '@/components/NavLinks';
import ScrollableNav from '@/components/ScrollableNav';
import ButangAkaun from '@/components/ButangAkaun';
import ButangMod from '@/components/ButangMod';
import { ID_KANDUNGAN } from '@/components/BarBawah';
import { useTeks } from '@/components/BahasaProvider';
import { cn } from '@/lib/utils';

const ms = {
  bukaMenu: 'Buka menu',
  huraian: 'MariSolat: waktu solat Malaysia',
};
const en: typeof ms = {
  bukaMenu: 'Open menu',
  huraian: 'MariSolat: Malaysian prayer times',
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

      {/* Tiga butang sama saiz (size-9) dengan jarak sama, supaya seimbang. */}
      <div className="flex items-center gap-1.5">
      {/* Avatar dahulu, ☰ paling kanan (pilihan pemilik 22 Dis): laci terbuka dari kanan,
          betul-betul di sebelah butangnya. Suis cerah / gelap di kiri avatar; bahasa hanya di Tetapan. */}
      <ButangMod />
      <ButangAkaun />
      <Sheet open={laciBuka} onOpenChange={setLaciBuka}>
        <SheetTrigger asChild>
          {/* Pada telefon, tab "Lagi" di bawah (halaman /lagi) menggantikan butang ini. */}
          <Button variant="ghost" size="icon" aria-label={t.bukaMenu} className="sentuh rounded-full max-lg:hidden">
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
          {/* Hanya Pasang kekal di kaki: yang lain kini dalam lembaran akaun dan Hari ini.
              Kaki hilang sepenuhnya bila tiada apa untuk dipasang. */}
          <SheetFooter className="[&:not(:has(button))]:hidden">
            <Separator />
            <InstallButton />
          </SheetFooter>
        </SheetContent>
      </Sheet>

      </div>
      </div>
    </header>
  );
}
