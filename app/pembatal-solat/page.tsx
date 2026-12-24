'use client';

import { X } from 'lucide-react';
import PageShell from '@/components/PageShell';
import { SenaraiSkrol, ItemSkrol } from '@/components/SenaraiSkrol';
import { useTeks } from '@/components/BahasaProvider';
import { paletSeksyen } from '@/lib/aksen';
import { ILMU } from '@/lib/ilmu';


export default function PembatalSolatPage() {
  const t = useTeks(ILMU.pembatal);
  const senarai = t.senarai;

  return (
    <PageShell
      tajuk={t.tajuk}
      lede={t.lede}
    >
      {/* Ini satu senarai perkara, bukan urutan langkah — jadi nombor tidak
          sesuai. Tanda silang menyampaikan maksudnya terus; cipnya berputar
          warna supaya baris bersebelahan mudah dibezakan. */}
      <SenaraiSkrol className="max-w-3xl">
        <ul className="kad divide-y divide-border/50 px-4 sm:px-5">
          {senarai.map(item => {
            const p = paletSeksyen('/pembatal-solat');
            return (
              <ItemSkrol key={item} className="flex items-start gap-4 py-4 sm:py-5">
                <span className={`flex size-10 shrink-0 items-center justify-center rounded-2xl ${p.lembut} ${p.teks}`}>
                  <X className="size-5" strokeWidth={2.25} aria-hidden />
                </span>
                <p className="max-w-[62ch] pt-1.5 text-lg leading-snug lg:text-xl">{item}</p>
              </ItemSkrol>
            );
          })}
        </ul>
      </SenaraiSkrol>
    </PageShell>
  );
}
