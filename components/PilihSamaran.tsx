'use client';

import { useEffect, useState } from 'react';
import { Loader2, RefreshCcw, UserRound } from 'lucide-react';
import { toast } from 'sonner';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useTeks } from '@/components/BahasaProvider';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { cariSamaranBebas, simpanSamaran } from '@/lib/samaran';

const ms = {
  namaSamaran: 'Nama samaran',
  privasi: 'Nama sebenar anda tidak pernah dipaparkan kepada pengguna lain.',
  janaNamaLain: 'Jana nama lain',
  guna: 'Guna',
  batal: 'Batal',
  diguna: 'Nama samaran ini sudah digunakan. Jana semula.',
  dikemaskini: 'Nama samaran dikemaskini.',
  gagal: 'Nama samaran tidak ditukar. Semak sambungan dan cuba lagi.',
};
const en: typeof ms = {
  namaSamaran: 'Nickname',
  privasi: 'Your real name is never shown to other users.',
  janaNamaLain: 'Generate another name',
  guna: 'Use',
  batal: 'Cancel',
  diguna: 'This nickname is already taken. Try another.',
  dikemaskini: 'Nickname updated.',
  gagal: "Your nickname wasn't changed. Check your connection and try again.",
};
const TEKS = { ms, en };

/**
 * Dialog pilih nama samaran: pratonton, jana semula, Guna. Nama samaran dijana (kata nama +
 * sifat), tidak ditaip, supaya tiada nama kesat. Tanpa nama samaran, satu calon bebas terus
 * diisi; dengan nama samaran, ia dipaparkan sehingga dijana semula.
 */
export default function PilihSamaran({
  buka, onBuka, uid, alias, onDisimpan, kaki,
}: {
  buka: boolean;
  onBuka: (b: boolean) => void;
  uid: string;
  alias: string;
  onDisimpan: (baru: string) => void;
  /** Kandungan tambahan di bawah butang (cth. Log keluar di /qada-solat). */
  kaki?: React.ReactNode;
}) {
  const t = useTeks(TEKS);
  const [calon, setCalon] = useState('');
  const [sibuk, setSibuk] = useState(false);

  const jana = async () => {
    setSibuk(true);
    try { setCalon(await cariSamaranBebas()); } catch { /* kekal calon lama */ } finally { setSibuk(false); }
  };

  useEffect(() => {
    if (!buka) return;
    setCalon('');
    if (!alias) void jana();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [buka]);

  const simpan = async () => {
    if (!calon) return;
    setSibuk(true);
    try {
      if ((await simpanSamaran(uid, alias, calon)) === 'diguna') {
        toast.error(t.diguna);
        return;
      }
      onDisimpan(calon);
      onBuka(false);
      toast.success(t.dikemaskini);
    } catch (e) {
      console.error('simpanSamaran:', e);
      toast.error(t.gagal);
    } finally {
      setSibuk(false);
    }
  };

  const p = palet(0);
  const dipapar = calon || alias;
  return (
    <Dialog open={buka} onOpenChange={onBuka}>
      <DialogContent lembaran className="sm:max-w-sm">
        <DialogHeader>
          <DialogTitle className="paparan text-2xl">{t.namaSamaran}</DialogTitle>
          <DialogDescription>{t.privasi}</DialogDescription>
        </DialogHeader>
        <div className="pt-2">
          <div className="flex items-center gap-3 rounded-3xl bg-accent p-4">
            <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
              <UserRound className="size-5" strokeWidth={2} />
            </span>
            <p className="paparan min-w-0 flex-1 truncate text-xl text-accent-foreground">{dipapar || '…'}</p>
            <button
              onClick={jana}
              disabled={sibuk}
              aria-label={t.janaNamaLain}
              className="sentuh flex size-9 shrink-0 items-center justify-center rounded-full bg-card/70 text-accent-foreground transition-colors hover:bg-card disabled:opacity-40"
            >
              {sibuk ? <Loader2 className="size-4 animate-spin" /> : <RefreshCcw className="size-4" />}
            </button>
          </div>
          {/* Lembaran: butang penuh lebar bertindan (DESIGN.md), Guna padu di atas, Batal garis luar. */}
          <div className="mt-5 flex flex-col gap-2">
            <button
              onClick={simpan}
              disabled={sibuk || !calon || calon === alias}
              className="w-full rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground transition-colors hover:bg-primary/90 disabled:opacity-40 pointer-coarse:min-h-11"
            >
              {t.guna}
            </button>
            <button
              onClick={() => onBuka(false)}
              className="w-full rounded-full border border-border px-6 py-3 text-sm font-medium transition-colors hover:bg-muted pointer-coarse:min-h-11"
            >
              {t.batal}
            </button>
          </div>
          {kaki}
        </div>
      </DialogContent>
    </Dialog>
  );
}
