'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { ChevronDownIcon, SearchIcon } from 'lucide-react';
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
} from '@/components/ui/dialog';
import { useTeks } from '@/components/BahasaProvider';

const ms = {
  pilihZon: 'Pilih zon',
  semuaNegeri: '← Semua negeri',
  pilihNegeri: 'Pilih negeri dahulu.',
  cariZon: 'Cari zon atau negeri',
  tiadaPadanan: 'Tiada zon yang sepadan. Cuba nama daerah, negeri atau kod seperti WLY01.',
  ralatZon:
    'Senarai zon tidak dapat dimuatkan. Semak sambungan internet anda, kemudian cuba sekali lagi.',
  cubaLagi: 'Cuba lagi',
  memuatkan: 'Memuatkan senarai zon…',
};
const en: typeof ms = {
  pilihZon: 'Choose zone',
  semuaNegeri: '← All states',
  pilihNegeri: 'Choose a state first.',
  cariZon: 'Search zone or state',
  tiadaPadanan: 'No matching zones. Try a district, state or a code like WLY01.',
  ralatZon:
    "The zone list couldn't be loaded. Check your internet connection, then try again.",
  cubaLagi: 'Try again',
  memuatkan: 'Loading zone list…',
};
const TEKS = { ms, en };

export type ZonBaris = { jakimCode: string; daerah: string; negeri: string };

function BarisZon({ z, onPilih }: { z: ZonBaris; onPilih: (z: ZonBaris) => void }) {
  return (
    <button
      onClick={() => onPilih(z)}
      className="group flex w-full items-center justify-between gap-6 rounded-2xl px-3 py-3 text-left transition-colors hover:bg-accent hover:text-accent-foreground"
    >
      {/* Satu zon boleh meliputi tujuh daerah. Memotongnya
          menyembunyikan daerah yang mungkin sedang dicari
          pengguna, jadi ia dibiarkan membalut. */}
      <span className="min-w-0 text-pretty leading-relaxed">{z.daerah}</span>
      <span className="shrink-0 rounded-full bg-muted px-2.5 py-0.5 text-xs font-semibold text-muted-foreground group-hover:bg-card">{z.jakimCode}</span>
    </button>
  );
}

/**
 * Pemilih zon, dikongsi oleh Tetapan dan kad "Pilih zon anda" di Hari ini
 * supaya kedua-duanya membukanya di tempat, seperti aplikasi iOS dan Android.
 */
export default function PilihZon({
  buka,
  onBukaBerubah,
  onPilih,
}: {
  buka: boolean;
  onBukaBerubah: (buka: boolean) => void;
  onPilih: (z: ZonBaris) => void;
}) {
  const t = useTeks(TEKS);
  const [allZones, setAllZones] = useState<ZonBaris[]>([]);
  const [ralatZon, setRalatZon] = useState(false);
  const [memuatZon, setMemuatZon] = useState(true);
  const [selectedNegeri, setSelectedNegeri] = useState('');
  const [cariZon, setCariZon] = useState('');
  const senaraiZonRef = useRef<HTMLDivElement | null>(null);
  const [adaLagiBawah, setAdaLagiBawah] = useState(false);
  const pilih = (z: ZonBaris) => {
    setSelectedNegeri('');
    setCariZon('');
    onPilih(z);
  };

  // Senarai negeri dipotong tepat di sempadan baris pada skrin biasa, jadi
  // tiada petunjuk bahawa ada lagi di bawah. Pembayang ini hilang sebaik
  // sahaja pengguna sampai ke hujung senarai.
  const semakLagiBawah = useCallback(() => {
    const el = senaraiZonRef.current;
    if (!el) return;
    setAdaLagiBawah(el.scrollHeight - el.scrollTop - el.clientHeight > 8);
  }, []);

  // Dahulunya kegagalan ini hanya toast, jadi dialog terbuka kosong tanpa
  // penjelasan dan tiada cara untuk mencuba semula.
  const ambilSenarai = () =>
    fetch('https://api.waktusolat.app/zones')
      .then(r => r.json())
      .then(setAllZones)
      .catch(() => setRalatZon(true))
      .finally(() => setMemuatZon(false));

  const muatSenaraiZon = () => {
    setMemuatZon(true);
    setRalatZon(false);
    ambilSenarai();
  };

  useEffect(() => {
    ambilSenarai();
  }, []);

  useEffect(() => {
    if (!buka) return;
    const id = requestAnimationFrame(semakLagiBawah);
    window.addEventListener('resize', semakLagiBawah);
    return () => {
      cancelAnimationFrame(id);
      window.removeEventListener('resize', semakLagiBawah);
    };
  }, [buka, selectedNegeri, cariZon, memuatZon, ralatZon, allZones, semakLagiBawah]);

  const negeriList = Array.from(new Set(allZones.map(z => z.negeri)));
  const qZon = cariZon.trim().toLowerCase();
  const mencariZon = qZon.length > 0;
  const zonDitapis: ZonBaris[] = mencariZon
    ? allZones.filter(z => z.daerah.toLowerCase().includes(qZon) || z.negeri.toLowerCase().includes(qZon) || z.jakimCode.toLowerCase().includes(qZon))
    : [];

  return (
    <Dialog open={buka} onOpenChange={open => { onBukaBerubah(open); if (!open) { setSelectedNegeri(''); setCariZon(''); } }}>
      <DialogContent lembaran className="flex max-h-[80vh] max-w-lg flex-col overflow-hidden max-sm:h-[calc(100dvh-env(safe-area-inset-top)-10px)] max-sm:overflow-hidden">
        <DialogHeader>
          <DialogTitle className="paparan text-2xl">
            {(!mencariZon && selectedNegeri) || t.pilihZon}
          </DialogTitle>
          <DialogDescription asChild>
            {selectedNegeri && !mencariZon ? (
              <button
                className="text-left text-sm text-primary transition-opacity hover:opacity-80"
                onClick={() => setSelectedNegeri('')}
              >
                {t.semuaNegeri}
              </button>
            ) : (
              <span>{t.pilihNegeri}</span>
            )}
          </DialogDescription>
        </DialogHeader>

        {/* Carian merentas semua negeri, seperti aplikasi iOS dan Android. */}
        <label className="flex min-h-12 items-center gap-3 rounded-full bg-muted px-4">
          <SearchIcon aria-hidden className="size-4 shrink-0 text-muted-foreground" />
          <input
            type="search"
            value={cariZon}
            onChange={e => setCariZon(e.target.value)}
            placeholder={t.cariZon}
            aria-label={t.cariZon}
            autoComplete="off"
            autoCorrect="off"
            spellCheck={false}
            className="min-w-0 flex-1 bg-transparent py-3 text-base outline-none placeholder:text-muted-foreground [&::-webkit-search-cancel-button]:appearance-none"
          />
        </label>

        <div className="relative -mx-1 flex min-h-0 flex-1 flex-col">
          <div
            ref={senaraiZonRef}
            onScroll={semakLagiBawah}
            className="flex-1 overflow-y-auto px-1"
            // Pudar dengan topeng, bukan lapisan warna, supaya kaca dialog kekal sekata.
            style={adaLagiBawah ? { maskImage: 'linear-gradient(to bottom, #000 calc(100% - 4rem), transparent)' } : undefined}
          >
            {ralatZon ? (
              <div className="py-6">
                <p className="leading-relaxed text-muted-foreground">
                  {t.ralatZon}
                </p>
                <button
                  onClick={muatSenaraiZon}
                  className="mt-4 rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground transition-colors hover:bg-primary/90"
                >
                  {t.cubaLagi}
                </button>
              </div>
            ) : memuatZon ? (
              <p className="py-6 text-muted-foreground">{t.memuatkan}</p>
            ) : mencariZon ? (
              zonDitapis.length === 0 ? (
                <p className="py-6 text-muted-foreground">{t.tiadaPadanan}</p>
              ) : (
                <div className="flex flex-col gap-0.5">
                  {zonDitapis.map(z => <BarisZon key={z.jakimCode} z={z} onPilih={pilih} />)}
                </div>
              )
            ) : !selectedNegeri ? (
              <div className="flex flex-col gap-0.5">
                {negeriList.map(negeri => (
                  <button
                    key={negeri}
                    onClick={() => setSelectedNegeri(negeri)}
                    className="w-full rounded-2xl px-3 py-3 text-left transition-colors hover:bg-accent hover:text-accent-foreground"
                  >
                    {negeri}
                  </button>
                ))}
              </div>
            ) : (
              <div className="flex flex-col gap-0.5">
                {allZones.filter(z => z.negeri === selectedNegeri).map(z => <BarisZon key={z.jakimCode} z={z} onPilih={pilih} />)}
              </div>
            )}
          </div>
          <div
            aria-hidden
            className={`pointer-events-none absolute inset-x-0 bottom-0 flex h-16 items-end justify-center pb-1 transition-opacity duration-300 ${adaLagiBawah ? 'opacity-100' : 'opacity-0'}`}
          >
            <ChevronDownIcon className="size-5 animate-bounce text-muted-foreground" />
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}
