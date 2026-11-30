'use client';

import { Suspense, useEffect } from 'react';
import { useSearchParams } from 'next/navigation';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import PageShell from '@/components/PageShell';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { CHANGELOG } from '@/lib/changelog';
import { BULAN } from '@/lib/bahasa';
import { APP_VERSION } from '@/lib/version';
import { cn } from '@/lib/utils';

const ms = {
  tajuk: 'Apa yang baru',
  lede: 'Perubahan dalam setiap versi MariSolat, yang terbaru dahulu.',
  terkini: 'Terkini',
  semasa: 'Versi anda',
  baharu: 'Baharu',
  baiki: 'Pembaikan',
  lebihBaharu: 'Lebih baharu',
  lebihLama: 'Lebih lama',
  halaman: (p: number, n: number) => `Halaman ${p} daripada ${n}`,
  navigasi: 'Halaman Apa yang baru',
};
const en: typeof ms = {
  tajuk: "What's new",
  lede: 'Changes in every version of MariSolat, newest first.',
  terkini: 'Latest',
  semasa: 'Your version',
  baharu: 'New',
  baiki: 'Fixes',
  lebihBaharu: 'Newer',
  lebihLama: 'Older',
  halaman: (p: number, n: number) => `Page ${p} of ${n}`,
  navigasi: "What's new pages",
};
const TEKS = { ms, en };

/**
 * Sama bentuk dengan /changelog KiraPoket: garis masa, terbaru di atas, satu
 * kad bagi setiap versi dengan Baharu kemudian Pembaikan, lima versi satu
 * halaman dengan nombor halaman dalam URL. Ubah satu, ubah kedua-duanya.
 */
const SEHALAMAN = 5;

export default function ApaBaruPage() {
  // useSearchParams memerlukan sempadan Suspense pada halaman statik.
  return (
    <Suspense>
      <ApaBaru />
    </Suspense>
  );
}

function ApaBaru() {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const params = useSearchParams();

  const jumlah = Math.ceil(CHANGELOG.length / SEHALAMAN);
  const mentah = Number(params.get('page') ?? '1');
  const halaman = Number.isInteger(mentah) ? Math.min(Math.max(mentah, 1), jumlah) : 1;
  const papar = CHANGELOG.slice((halaman - 1) * SEHALAMAN, halaman * SEHALAMAN);

  // Halaman baharu bermula di atas, bukan di tempat halaman lepas ditatal.
  useEffect(() => {
    window.scrollTo({ top: 0 });
  }, [halaman]);

  // replaceState, bukan router.push: halaman ini dibina sekali untuk semua
  // query string, jadi dalam produksi Next anggap "/apa-baru" dari
  // "/apa-baru?page=2" sebagai halaman yang sama dan tidak berbuat apa-apa.
  // Ganti, bukan tambah: menyelak halaman bukan navigasi, jadi Undur (butang
  // atau gerak isyarat telefon) keluar dari Apa yang baru terus, bukan undur
  // satu demi satu halaman. Nombor halaman kekal dalam URL.
  const pergi = (p: number) =>
    window.history.replaceState(null, '', p === 1 ? '/apa-baru' : `/apa-baru?page=${p}`);

  const tarikh = (s: string) => {
    const [y, m, d] = s.split('-').map(Number);
    return `${d} ${BULAN[bahasa][m - 1]} ${y}`;
  };

  return (
    <PageShell tajuk={t.tajuk} lede={t.lede}>
      <div className="max-w-2xl space-y-8">
        <ol className="relative space-y-8 border-l-2 border-border/70 pl-6">
          {papar.map(e => {
            const pertama = e === CHANGELOG[0];
            const kini = !pertama && e.versi === APP_VERSION;
            const kumpulan = [
              { kunci: 'baharu', label: t.baharu, item: e.perubahan[bahasa], titik: 'bg-primary' },
              { kunci: 'baiki', label: t.baiki, item: e.baiki?.[bahasa] ?? [], titik: 'bg-muted-foreground/50' },
            ].filter(k => k.item.length > 0);
            return (
              <li key={e.versi} className="relative">
                <span
                  className={cn(
                    'absolute -left-[33px] top-1 size-4 rounded-full border-[3px] border-background',
                    pertama ? 'bg-primary' : 'bg-muted-foreground/40'
                  )}
                  aria-hidden
                />
                <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                  <h2 className="paparan text-2xl">v{e.versi}</h2>
                  {e.tajuk && <span className="text-sm font-semibold text-primary">{e.tajuk[bahasa]}</span>}
                  {pertama && (
                    <span className="rounded-full bg-accent px-2 py-0.5 text-xs font-semibold text-accent-foreground">
                      {t.terkini}
                    </span>
                  )}
                  {kini && (
                    <span className="rounded-full bg-muted px-2 py-0.5 text-xs font-semibold text-muted-foreground">
                      {t.semasa}
                    </span>
                  )}
                </div>
                <p className="mt-1 text-sm text-muted-foreground">{tarikh(e.tarikh)}</p>
                <div className="kad mt-3 space-y-4 p-4">
                  {kumpulan.map(k => (
                    <div key={k.kunci} className="space-y-2">
                      <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">{k.label}</p>
                      <ul className="space-y-2">
                        {k.item.map(p => (
                          <li key={p} className="flex gap-3 text-sm leading-relaxed">
                            <span className={cn('mt-2 size-1.5 shrink-0 rounded-full', k.titik)} aria-hidden />
                            {p}
                          </li>
                        ))}
                      </ul>
                    </div>
                  ))}
                </div>
              </li>
            );
          })}
        </ol>

        {jumlah > 1 && (
          <nav aria-label={t.navigasi} className="flex items-center justify-between gap-2 border-t border-border pt-4">
            <button
              type="button"
              onClick={() => pergi(halaman - 1)}
              disabled={halaman === 1}
              className="inline-flex h-10 items-center gap-1 rounded-full px-4 text-sm font-medium transition-colors hover:bg-muted disabled:pointer-events-none disabled:opacity-30"
            >
              <ChevronLeft className="size-4" />
              {t.lebihBaharu}
            </button>
            <span className="text-sm tabular-nums text-muted-foreground">{t.halaman(halaman, jumlah)}</span>
            <button
              type="button"
              onClick={() => pergi(halaman + 1)}
              disabled={halaman === jumlah}
              className="inline-flex h-10 items-center gap-1 rounded-full px-4 text-sm font-medium transition-colors hover:bg-muted disabled:pointer-events-none disabled:opacity-30"
            >
              {t.lebihLama}
              <ChevronRight className="size-4" />
            </button>
          </nav>
        )}
      </div>
    </PageShell>
  );
}
