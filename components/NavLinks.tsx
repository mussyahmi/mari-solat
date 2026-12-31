'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  BanIcon, BookHeartIcon, BookOpenIcon, ClockIcon, CompassIcon, LayersIcon, ListChecksIcon,
  MoonStarIcon, RotateCcwIcon, ScrollTextIcon, ShieldCheckIcon,
  SparklesIcon, CircleDashedIcon, WindIcon, type LucideIcon,
} from 'lucide-react';
import { NAV_GROUPS, isActivePath } from '@/lib/nav';
import { palet, WARNA_SEKSYEN } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { useBahasa } from '@/components/BahasaProvider';

/**
 * Ikon dan warna palet bagi setiap pautan. Disimpan di sini, bukan dalam
 * lib/nav.ts, kerana ia hal paparan laci sahaja. Warna datang dari
 * WARNA_SEKSYEN, supaya menu, kepala halaman dan Utama sentiasa sama.
 */
export const IKON: Record<string, { ikon: LucideIcon; w: number }> = {
  '/': { ikon: ClockIcon, w: WARNA_SEKSYEN['/'] },
  '/kategori-solat': { ikon: LayersIcon, w: WARNA_SEKSYEN['/kategori-solat'] },
  '/satu-pertiga-malam': { ikon: MoonStarIcon, w: WARNA_SEKSYEN['/satu-pertiga-malam'] },
  '/arah-kiblat': { ikon: CompassIcon, w: WARNA_SEKSYEN['/arah-kiblat'] },
  '/qada-solat': { ikon: RotateCcwIcon, w: WARNA_SEKSYEN['/qada-solat'] },
  '/jejak-ibadah': { ikon: ListChecksIcon, w: WARNA_SEKSYEN['/jejak-ibadah'] },
  '/peringatan': { ikon: BookHeartIcon, w: WARNA_SEKSYEN['/peringatan'] },
  // Gelang manik tasbih, bukan bintang kilau (kilau kini bermaksud ciri AI).
  '/tasbih': { ikon: CircleDashedIcon, w: WARNA_SEKSYEN['/tasbih'] },
  '/istighfar': { ikon: WindIcon, w: WARNA_SEKSYEN['/istighfar'] },
  '/rukun-solat': { ikon: BookOpenIcon, w: WARNA_SEKSYEN['/rukun-solat'] },
  '/syarat-wajib-solat': { ikon: ScrollTextIcon, w: WARNA_SEKSYEN['/syarat-wajib-solat'] },
  '/syarat-sah-solat': { ikon: ShieldCheckIcon, w: WARNA_SEKSYEN['/syarat-sah-solat'] },
  '/pembatal-solat': { ikon: BanIcon, w: WARNA_SEKSYEN['/pembatal-solat'] },
};

/**
 * Senarai navigasi yang dikongsi oleh bar sisi (desktop) dan laci (mudah alih).
 * Halaman semasa ditandakan dengan latar aksen lembut.
 */
export default function NavLinks({ onNavigate }: { onNavigate?: () => void }) {
  const pathname = usePathname();
  const { bahasa } = useBahasa();

  return (
    <nav className="flex flex-col gap-5">
      {NAV_GROUPS.map(group => (
        <div key={group.label.ms}>
          <p className="mb-1.5 pl-2 text-xs uppercase tracking-widest text-muted-foreground/60">
            {group.label[bahasa]}
          </p>
          <ul className="flex flex-col gap-0.5">
            {group.links.map(link => {
              const aktif = isActivePath(pathname, link.href);
              const { ikon: Ikon, w } = IKON[link.href] ?? { ikon: SparklesIcon, w: 0 };
              const p = palet(w);
              return (
                <li key={link.href}>
                  <Link
                    href={link.href}
                    onClick={onNavigate}
                    aria-current={aktif ? 'page' : undefined}
                    className={cn(
                      'flex items-center gap-3 rounded-2xl px-2 py-1.5 text-sm transition-colors',
                      aktif
                        ? 'bg-accent font-semibold text-accent-foreground'
                        : 'text-foreground/80 hover:bg-muted hover:text-foreground'
                    )}
                  >
                    <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-xl', p.lembut, p.teks)}>
                      <Ikon className="size-4" strokeWidth={2} />
                    </span>
                    <span className="min-w-0 truncate">{link.label[bahasa]}</span>
                  </Link>
                </li>
              );
            })}
          </ul>
        </div>
      ))}
    </nav>
  );
}
