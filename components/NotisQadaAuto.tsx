'use client';

import { useEffect, useState } from 'react';
import { Info } from 'lucide-react';
import { useBahasa } from '@/components/BahasaProvider';
import { useQadaAuto } from '@/components/useQadaAuto';
import { teksNotis } from '@/lib/qadaAuto';
import { todayStr } from '@/lib/qada';

/**
 * Satu baris senyap apabila solat yang tidak ditanda baru ditambah ke qada.
 * Memaparkannya mengosongkan `baru` dalam lejar; teks ditahan di sini supaya
 * ia tidak hilang sebaik sahaja lejar dikemas kini.
 */
export default function NotisQadaAuto() {
  const { bahasa } = useBahasa();
  const { baru, lihat } = useQadaAuto();
  const ada = Object.values(baru).some(s => s.length > 0);
  const [tunjuk, setTunjuk] = useState(baru);
  if (ada && tunjuk !== baru) setTunjuk(baru);

  useEffect(() => {
    if (ada) void lihat().catch(() => {});
  }, [ada, lihat]);

  const teks = teksNotis(tunjuk, todayStr(), bahasa);
  if (!teks) return null;
  return (
    <p role="status" className="mb-6 flex items-start gap-2.5 rounded-2xl bg-w6-lembut px-4 py-3 text-sm text-w6">
      <Info className="mt-0.5 size-4 shrink-0" aria-hidden />
      <span>{teks}</span>
    </p>
  );
}
