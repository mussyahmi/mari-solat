'use client';

import { useState } from 'react';
import { toast } from 'sonner';
import { Droplet } from 'lucide-react';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { useUzur } from '@/components/useUzur';
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog';
import { BULAN_PENDEK } from '@/lib/bahasa';
import { sahUzur, tamatLalai, uzurPada, type JenisUzur } from '@/lib/uzur';
import { todayStr } from '@/lib/qada';
import { cn } from '@/lib/utils';

const ms = {
  butang: 'Haid / Nifas',
  haidHingga: (d: string) => `Haid hingga ${d}`,
  nifasHingga: (d: string) => `Nifas hingga ${d}`,
  tamatAwal: 'Tamat awal',
  tajuk: 'Haid / Nifas',
  haid: 'Haid · 7 hari',
  nifas: 'Nifas · 40 hari',
  mula: 'Mula',
  tamat: 'Tamat',
  simpan: 'Simpan',
  padamRekod: 'Padam rekod',
  batal: 'Batal',
  gagal: 'Tidak dapat menyimpan. Cuba lagi.',
};
const en: typeof ms = {
  butang: 'Haid / Nifas',
  haidHingga: d => `Haid until ${d}`,
  nifasHingga: d => `Nifas until ${d}`,
  tamatAwal: 'End early',
  tajuk: 'Haid / Nifas',
  haid: 'Haid · 7 days',
  nifas: 'Nifas · 40 days',
  mula: 'Start',
  tamat: 'End',
  simpan: 'Save',
  padamRekod: 'Delete record',
  batal: 'Cancel',
  gagal: 'Could not save. Try again.',
};
const TEKS = { ms, en };

const PIL = 'sentuh inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-sm font-semibold transition-colors pointer-coarse:min-h-11';

/** Butang Haid / Nifas di Jejak Ibadah, dengan lembaran untuk tambah atau ubah rekod. */
export default function ButangUzur({ hariIni }: { hariIni: string }) {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const { senarai, simpan, tamatkan, padam } = useUzur();
  const aktif = uzurPada(senarai, hariIni);

  const [buka, setBuka] = useState(false);
  const [id, setId] = useState<string | undefined>();
  const [jenis, setJenis] = useState<JenisUzur>('haid');
  const [mula, setMula] = useState(hariIni);
  const [tamat, setTamat] = useState('');
  const [tamatDiubah, setTamatDiubah] = useState(false);
  const [sibuk, setSibuk] = useState(false);

  const tarikhPendek = (s: string) => `${Number(s.slice(8, 10))} ${BULAN_PENDEK[bahasa][Number(s.slice(5, 7)) - 1]}`;

  const bukaLembaran = () => {
    const hari = todayStr();
    if (aktif) {
      setId(aktif.id); setJenis(aktif.jenis); setMula(aktif.mula); setTamat(aktif.tamat); setTamatDiubah(true);
    } else {
      setId(undefined); setJenis('haid'); setMula(hari); setTamat(tamatLalai('haid', hari)); setTamatDiubah(false);
    }
    setBuka(true);
  };

  const pilihJenis = (j: JenisUzur) => {
    setJenis(j);
    if (!tamatDiubah) setTamat(tamatLalai(j, mula));
  };
  const ubahMula = (s: string) => {
    setMula(s);
    if (!tamatDiubah && s) setTamat(tamatLalai(jenis, s));
  };

  const draf = { jenis, mula, tamat };
  const sah = !!mula && !!tamat && sahUzur(draf, todayStr());

  const jalan = async (kerja: () => Promise<void>, tutup = true) => {
    setSibuk(true);
    try { await kerja(); if (tutup) setBuka(false); }
    catch { toast(t.gagal); }
    finally { setSibuk(false); }
  };

  const jenisPil: { j: JenisUzur; label: string }[] = [{ j: 'haid', label: t.haid }, { j: 'nifas', label: t.nifas }];

  return (
    <>
      <div className="flex flex-wrap items-center justify-end gap-2">
        <button type="button" onClick={bukaLembaran} className={cn(PIL, aktif ? 'border-primary/40 bg-primary/10 text-primary' : 'bg-card/80')}>
          <Droplet className="size-3.5" />
          {aktif ? (aktif.jenis === 'haid' ? t.haidHingga : t.nifasHingga)(tarikhPendek(aktif.tamat)) : t.butang}
        </button>
        {aktif && (
          <button type="button" disabled={sibuk} onClick={() => jalan(() => tamatkan(aktif), false)} className={cn(PIL, 'bg-card/80')}>
            {t.tamatAwal}
          </button>
        )}
      </div>

      <Dialog open={buka} onOpenChange={setBuka}>
        <DialogContent className="sm:max-w-sm">
          <DialogTitle className="text-lg font-bold">{t.tajuk}</DialogTitle>
          <div className="flex flex-wrap gap-2" role="radiogroup" aria-label={t.tajuk}>
            {jenisPil.map(({ j, label }) => (
              <button
                key={j}
                type="button"
                role="radio"
                aria-checked={jenis === j}
                onClick={() => pilihJenis(j)}
                className={cn(PIL, jenis === j ? 'border-primary bg-primary text-primary-foreground' : 'bg-card/80')}
              >
                {label}
              </button>
            ))}
          </div>
          <div className="grid grid-cols-2 gap-3">
            <label className="grid gap-1 text-sm font-medium">
              {t.mula}
              <input
                type="date"
                value={mula}
                max={todayStr()}
                onChange={e => ubahMula(e.target.value)}
                className="rounded-xl border bg-card px-3 py-2 text-base"
              />
            </label>
            <label className="grid gap-1 text-sm font-medium">
              {t.tamat}
              <input
                type="date"
                value={tamat}
                min={mula || undefined}
                onChange={e => { setTamat(e.target.value); setTamatDiubah(true); }}
                className="rounded-xl border bg-card px-3 py-2 text-base"
              />
            </label>
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2">
            {id ? (
              <button type="button" disabled={sibuk} onClick={() => jalan(() => padam(id))} className="text-sm font-semibold text-destructive pointer-coarse:min-h-11">
                {t.padamRekod}
              </button>
            ) : <span />}
            <div className="flex gap-2">
              <button type="button" onClick={() => setBuka(false)} className="rounded-full px-4 py-2 text-sm font-semibold text-muted-foreground">
                {t.batal}
              </button>
              <button
                type="button"
                disabled={!sah || sibuk}
                onClick={() => jalan(() => simpan({ id, ...draf }))}
                className="rounded-full bg-primary px-5 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-40"
              >
                {t.simpan}
              </button>
            </div>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}

