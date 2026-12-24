'use client';

import { useEffect, useState } from 'react';
import { Info } from 'lucide-react';
import { useBahasa } from '@/components/BahasaProvider';
import { useQadaAuto } from '@/components/useQadaAuto';
import { gabungDipaparkan, tapisDitambah, teksNotis } from '@/lib/qadaAuto';
import { todayStr } from '@/lib/qada';

/**
 * Satu baris senyap apabila solat yang tidak ditanda baru ditambah ke qada.
 * Memaparkannya mengosongkan `baru` dalam lejar; teks ditahan di sini supaya
 * ia tidak hilang sebaik sahaja lejar dikemas kini.
 */
export default function NotisQadaAuto() {
  const { bahasa } = useBahasa();
  const { baru, ditambah, lihat } = useQadaAuto();
  const ada = Object.values(baru).some(s => s.length > 0);
  const [tunjuk, setTunjuk] = useState(baru);
  const [lihatBaru, setLihatBaru] = useState(baru);
  // Gabung entri baharu ke teks yang sudah dipaparkan, bukan menggantikannya.
  if (ada && lihatBaru !== baru) {
    setLihatBaru(baru);
    setTunjuk(gabungDipaparkan(tunjuk, baru));
  }

  useEffect(() => {
    if (ada) void lihat(baru).catch(() => {});
  }, [ada, baru, lihat]);

  // Sembunyikan waktu yang sudah tidak ada dalam lejar (cth. ditanda kemudian).
  const kekal = tapisDitambah(tunjuk, ditambah);
  const teks = teksNotis(kekal, todayStr(), bahasa);
  if (!teks) return null;
  return (
    <p role="status" className="mb-6 flex items-start gap-2.5 rounded-2xl bg-w4-lembut px-4 py-3 text-sm text-w4">
      <Info className="mt-0.5 size-4 shrink-0" aria-hidden />
      <span>{teks}</span>
    </p>
  );
}
