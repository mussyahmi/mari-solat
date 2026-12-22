'use client';

import { MessageCircleIcon } from 'lucide-react';
import { NAV_GROUPS } from '@/lib/nav';
import { IKON } from '@/components/NavLinks';
import BarisLagi from '@/components/BarisLagi';
import CariMasjid from '@/components/CariMasjid';
import Footer from '@/components/Footer';
import InstallButton from '@/components/InstallButton';
import { useBahasa, useTeks } from '@/components/BahasaProvider';

const ms = {
  tajuk: 'Lagi',
  lain: 'Pautan',
  maklumBalas: 'Beri maklum balas',
};
const en: typeof ms = {
  tajuk: 'More',
  lain: 'Links',
  maklumBalas: 'Send feedback',
};
const TEKS = { ms, en };

/** Halaman yang sudah menjadi tab di bar bawah: tidak diulang di sini (seperti aplikasi). */
const TAB = new Set(['/', '/amalan', '/qada-solat', '/arah-kiblat']);

/**
 * Tab Lagi pada telefon: kumpulan lib/nav.ts tanpa halaman yang sudah ada di bar tab, kemudian
 * kad pautan luar. Cermin LagiSkrin iOS / Android. Belanja kopi dan Install hanya ada di web.
 */
export default function LagiPage() {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();

  const kumpulan = NAV_GROUPS.map(g => ({ ...g, links: g.links.filter(l => !TAB.has(l.href)) })).filter(
    g => g.links.length > 0,
  );

  return (
    <main className="mx-auto w-full max-w-xl px-5 pb-16 pt-4 lg:px-10">
      <h1 className="paparan mb-6 text-4xl lg:text-5xl">{t.tajuk}</h1>

      <div className="flex flex-col gap-5">
        {kumpulan.map(g => (
          <section key={g.label.ms} aria-label={g.label[bahasa]}>
            <h2 className="mb-2 pl-3 text-xs font-semibold uppercase tracking-[0.1em] text-muted-foreground">
              {g.label[bahasa]}
            </h2>
            <ul className="kad p-2">
              {g.links.map(l => {
                const { ikon, w } = IKON[l.href];
                return (
                  <li key={l.href}>
                    <BarisLagi Ikon={ikon} w={w} label={l.label[bahasa]} href={l.href} />
                  </li>
                );
              })}
            </ul>
          </section>
        ))}

        <section aria-label={t.lain}>
          <ul className="kad p-2">
            <li><CariMasjid baris /></li>
            <li>
              <BarisLagi Ikon={MessageCircleIcon} w={5} label={t.maklumBalas} href="https://insigh.to/b/marisolat" luar />
            </li>
            <li><Footer baris /></li>
            <li><InstallButton baris /></li>
          </ul>
        </section>
      </div>
    </main>
  );
}
