'use client';

import PageShell from '@/components/PageShell';
import { SenaraiSkrol, ItemSkrol } from '@/components/SenaraiSkrol';
import { useTeks } from '@/components/BahasaProvider';
import { paletSeksyen } from '@/lib/aksen';
import { ILMU } from '@/lib/ilmu';


export default function SyaratWajibSolatPage() {
  const t = useTeks(ILMU.syaratWajib);
  const senarai = t.senarai;

  return (
    <PageShell
      tajuk={t.tajuk}
      lede={t.lede}
    >
      {/* Satu kad, satu baris bagi setiap syarat; nombor berwarna memberi
          setiap syarat identitinya sendiri. */}
      <SenaraiSkrol className="max-w-3xl">
      <ul className="kad divide-y divide-border/50 px-4 sm:px-5">
        {senarai.map((syarat, i) => {
          const p = paletSeksyen('/syarat-wajib-solat');
          return (
            <ItemSkrol key={syarat.name} className="flex items-start gap-4 py-4 sm:py-5">
              <span className={`angka-paparan flex size-10 shrink-0 items-center justify-center rounded-2xl text-lg ${p.lembut} ${p.teks}`}>
                {i + 1}
              </span>
              <div className="min-w-0 pt-1.5">
                <p className="text-lg font-medium leading-snug lg:text-xl">{syarat.name}</p>
                {syarat.note && (
                  <p className="mt-1 max-w-[58ch] leading-relaxed text-muted-foreground">{syarat.note}</p>
                )}
              </div>
            </ItemSkrol>
          );
        })}
      </ul>
      </SenaraiSkrol>

      {/* Videonya menegak. Bingkai 16:9 selebar halaman hanya menghasilkan
          palang hitam yang besar, jadi bingkai mengikut nisbah video itu
          sendiri dan kadnya digugurkan seperti kad lain dalam aplikasi. */}
      <section className="mt-14">
        <h2 className="paparan text-2xl">{t.tonton}</h2>
        <div className="relative mt-5 aspect-[9/16] w-full max-w-xs overflow-hidden kad">
          <iframe
            src="https://www.youtube-nocookie.com/embed/UJqkAkh37pE"
            title={t.tajukVideo}
            loading="lazy"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
            allowFullScreen
            className="absolute inset-0 h-full w-full"
          />
        </div>
      </section>
    </PageShell>
  );
}
