'use client';

import Link from 'next/link';
import { ChevronRightIcon, ExternalLinkIcon, Loader2Icon, type LucideIcon } from 'lucide-react';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';

type Hujung = 'anak-panah' | 'luar' | 'tiada';

type Sama = {
  Ikon: LucideIcon;
  /** Indeks palet (0 = w1 ... 5 = w6). */
  w: number;
  label: string;
  hujung?: Hujung;
  sibuk?: boolean;
  onNavigate?: () => void;
};

type Props = Sama &
  (
    | { href: string; luar?: boolean; onClick?: undefined }
    | { onClick: () => void; href?: undefined; luar?: undefined }
  );

const KELAS =
  'flex min-h-11 w-full items-center gap-3 rounded-2xl p-2 text-left text-base font-semibold text-foreground transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-60';

/**
 * Satu baris halaman Lagi (dan kad pautan luar): cip ikon berwarna, label dan anak panah,
 * seperti BarisLagi iOS / Android. Sekurang-kurangnya 44px tinggi.
 */
export default function BarisLagi(p: Props) {
  const { Ikon, w, label, sibuk } = p;
  const hujung: Hujung = p.hujung ?? (p.href && !p.luar ? 'anak-panah' : p.luar ? 'luar' : 'tiada');
  const warna = palet(w);
  const isi = (
    <>
      {/* Disembunyikan bila sangat sempit (zum 200%): label lebih penting daripada cip. */}
      <span className={cn('flex size-9 shrink-0 items-center justify-center rounded-xl max-[14rem]:hidden', warna.lembut, warna.teks)}>
        <Ikon className="size-[18px]" strokeWidth={2} aria-hidden />
      </span>
      {/* Patah perkataan hanya bila ia masih tidak muat, supaya tidak menimpa ikon hujung. */}
      <span className="min-w-0 flex-1 break-words hyphens-auto">{label}</span>
      {sibuk ? (
        <Loader2Icon className="size-4 animate-spin text-muted-foreground" aria-hidden />
      ) : hujung === 'anak-panah' ? (
        <ChevronRightIcon className="size-4 shrink-0 text-muted-foreground" aria-hidden />
      ) : hujung === 'luar' ? (
        <ExternalLinkIcon className="size-4 shrink-0 text-muted-foreground" aria-hidden />
      ) : null}
    </>
  );

  if (p.href === undefined) {
    return (
      <button type="button" onClick={p.onClick} disabled={sibuk} className={KELAS}>
        {isi}
      </button>
    );
  }
  if (p.luar) {
    return (
      <a href={p.href} target="_blank" rel="noopener noreferrer" className={KELAS}>
        {isi}
      </a>
    );
  }
  return (
    <Link href={p.href} onClick={p.onNavigate} className={KELAS}>
      {isi}
    </Link>
  );
}
