'use client';

import PageShell from '@/components/PageShell';
import { SenaraiSkrol, ItemSkrol } from '@/components/SenaraiSkrol';
import { useTeks } from '@/components/BahasaProvider';
import { paletSeksyen } from '@/lib/aksen';
import { ILMU } from '@/lib/ilmu';


export default function SyaratSahSolatPage() {
  const t = useTeks(ILMU.syaratSah);
  const senarai = t.senarai;

  return (
    <PageShell
      tajuk={t.tajuk}
      lede={t.lede}
    >
      {/* Setiap syarat membawa huraian dan dalil, jadi setiap satu mendapat
          kadnya sendiri; dalil duduk dalam blok berwarna lembut sepadan. */}
      <SenaraiSkrol className="max-w-3xl">
      <ul className="space-y-4">
        {senarai.map((item, i) => {
          const p = paletSeksyen('/syarat-sah-solat');
          return (
            <ItemSkrol key={item.name} className="kad flex items-start gap-4 p-4 sm:p-5">
              <span className={`angka-paparan flex size-10 shrink-0 items-center justify-center rounded-2xl text-lg ${p.lembut} ${p.teks}`}>
                {i + 1}
              </span>
              <div className="min-w-0 pt-1.5">
                <p className="text-lg font-medium leading-snug lg:text-xl">{item.name}</p>
                <p className="mt-1.5 max-w-[58ch] leading-relaxed text-muted-foreground">{item.desc}</p>
                {item.quote && (
                  <blockquote className={`mt-4 rounded-2xl px-4 py-3 ${p.lembut}`}>
                    <p className="max-w-[54ch] text-sm italic leading-relaxed text-foreground/80">
                      {item.quote.text}
                    </p>
                    <cite className={`mt-1.5 block text-xs font-medium not-italic ${p.teks}`}>{item.quote.source}</cite>
                  </blockquote>
                )}
              </div>
            </ItemSkrol>
          );
        })}
      </ul>
      </SenaraiSkrol>

      <section className="mt-10 max-w-3xl rounded-3xl bg-amaran-lembut p-5 sm:p-6">
        <h2 className="paparan text-2xl text-amaran">{t.selepasTajuk}</h2>
        <p className="mt-3 max-w-[68ch] leading-relaxed text-foreground/80">
          {t.selepasIsi}
        </p>
      </section>
    </PageShell>
  );
}
