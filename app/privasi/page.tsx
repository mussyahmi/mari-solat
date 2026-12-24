'use client';

import {
  BanIcon, DatabaseIcon, MailIcon, MapPinIcon, TrashIcon, UsersIcon, type LucideIcon,
} from 'lucide-react';
import PageShell from '@/components/PageShell';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { BULAN } from '@/lib/bahasa';
import { DASAR_PRIVASI, EMEL_PRIVASI as EMEL, PRIVASI_BERKUAT } from '@/lib/privasi';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';

const TEKS = DASAR_PRIVASI;

const IKON: LucideIcon[] = [UsersIcon, DatabaseIcon, MapPinIcon, DatabaseIcon, BanIcon, TrashIcon];

export default function PrivasiPage() {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const [y, m, d] = PRIVASI_BERKUAT.split('-').map(Number);
  const tarikh = `${d} ${BULAN[bahasa][m - 1]} ${y}`;

  return (
    <PageShell tajuk={t.tajuk} lede={t.lede}>
      <div className="max-w-2xl space-y-4">
        <p className="text-sm text-muted-foreground">{t.kemaskini(tarikh)}</p>
        <p className="leading-relaxed">{t.pengenalan}</p>

        {t.bahagian.map((b, i) => {
          const p = palet(0);
          const Ikon = IKON[i];
          return (
            <section key={b.tajuk} className="kad space-y-3 p-5">
              <h2 className="flex items-center gap-3 font-semibold">
                <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
                  <Ikon className="size-5" />
                </span>
                {b.tajuk}
              </h2>
              <ul className="space-y-2">
                {b.titik.map(x => (
                  <li key={x} className="flex gap-3 text-sm leading-relaxed">
                    <span className={cn('mt-2 size-1.5 shrink-0 rounded-full', p.pekat)} aria-hidden />
                    {x}
                  </li>
                ))}
              </ul>
            </section>
          );
        })}

        <section className="kad flex items-center gap-3 p-5">
          <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', palet(0).lembut, palet(0).teks)}>
            <MailIcon className="size-5" />
          </span>
          <div className="min-w-0">
            <h2 className="font-semibold">{t.hubungi}</h2>
            <p className="text-sm text-muted-foreground">
              {t.hubungiIsi}{' '}
              <a href={`mailto:${EMEL}`} className="font-medium text-primary underline-offset-4 hover:underline">
                {EMEL}
              </a>
            </p>
          </div>
        </section>
      </div>
    </PageShell>
  );
}
