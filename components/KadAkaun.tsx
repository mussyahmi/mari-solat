'use client';

import { useState } from 'react';
import { ChevronRightIcon, Loader2, UserRoundIcon } from 'lucide-react';
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog';
import { useAkaun } from '@/components/AkaunProvider';
import { useTeks } from '@/components/BahasaProvider';
import PilihSamaran from '@/components/PilihSamaran';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { padamAkaun } from '@/lib/padamAkaun';

const ms = {
  akaun: 'Akaun',
  tiada: 'Log masuk untuk menyimpan Jejak Ibadah anda dan menyegerakkannya dengan aplikasi telefon.',
  logMasuk: 'Log masuk dengan Google',
  logKeluar: 'Log keluar',
  namaSamaran: 'Nama samaran',
  pilihSamaran: 'Pilih nama samaran',
  padam: 'Padam akaun',
  padamTajuk: 'Padam akaun?',
  padamIsi: 'Ini akan memadam akaun anda dan semua rekod Jejak Ibadah dan Qada, nama samaran dan mesej sembang, termasuk dalam aplikasi Android dan iPhone. Tindakan ini tidak boleh dibatalkan.',
  padamKekal: 'Zon dan tetapan pada peranti ini kekal.',
  padamSahkan: 'Padam',
  batal: 'Batal',
  memadam: 'Memadam akaun…',
  separuh: 'Rekod anda telah dipadam, tetapi akaun anda belum. Pengesahan log masuk tidak selesai. Cuba lagi untuk memadam akaun.',
  gagal: 'Akaun tidak dapat dipadam. Semak sambungan internet anda, kemudian cuba lagi.',
  cuba: 'Cuba padam lagi',
  siap: 'Akaun dan semua rekod anda telah dipadam.',
};
const en: typeof ms = {
  akaun: 'Account',
  tiada: 'Sign in to save your Ibadah Tracker and sync it with the phone apps.',
  logMasuk: 'Sign in with Google',
  logKeluar: 'Sign out',
  namaSamaran: 'Nickname',
  pilihSamaran: 'Choose a nickname',
  padam: 'Delete account',
  padamTajuk: 'Delete account?',
  padamIsi: 'This deletes your account and all Ibadah Tracker and Qada records, your nickname and chat messages, including in the Android and iPhone apps. This can\'t be undone.',
  padamKekal: 'Your zone and settings on this device stay.',
  padamSahkan: 'Delete',
  batal: 'Cancel',
  memadam: 'Deleting account…',
  separuh: 'Your records were deleted, but your account was not. The sign-in confirmation was not completed. Try again to delete the account.',
  gagal: 'The account could not be deleted. Check your internet connection, then try again.',
  cuba: 'Try deleting again',
  siap: 'Your account and all your records have been deleted.',
};
const TEKS = { ms, en };

type Keadaan = 'sedia' | 'memadam' | 'akaunKekal' | 'gagal' | 'siap';

/**
 * Kad Akaun di Tetapan, sama dengan kad Akaun aplikasi Android dan iPhone: nama samaran, emel,
 * Log keluar dan Padam akaun. Padam akaun mesti ada di web juga (pengguna web sahaja, dan
 * Google Play memerlukan cara padam dari web).
 */
export default function KadAkaun() {
  const t = useTeks(TEKS);
  const { user, alias, memuat, masuk, keluar, tukarAlias } = useAkaun();
  const [pilih, setPilih] = useState(false);
  const [sah, setSah] = useState(false);
  const [keadaan, setKeadaan] = useState<Keadaan>('sedia');

  const padam = async () => {
    if (!user) return;
    setSah(false);
    setKeadaan('memadam');
    try {
      const hasil = await padamAkaun(user);
      setKeadaan(hasil === 'siap' ? 'siap' : 'akaunKekal');
      if (hasil === 'siap') await keluar();
    } catch (e) {
      console.error('padamAkaun:', e);
      setKeadaan('gagal');
    }
  };

  const p = palet(5);
  const butangGaris = 'rounded-full border border-border px-5 py-2.5 text-sm font-medium transition-colors hover:bg-muted disabled:opacity-40 pointer-coarse:min-h-11';

  return (
    <section className="kad p-5">
      <div className="flex items-center gap-3">
        <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
          <UserRoundIcon className="size-5" strokeWidth={2} />
        </span>
        <h2 className="paparan text-xl leading-none">{t.akaun}</h2>
      </div>

      <div className="mt-4 flex flex-col gap-3">
        {keadaan === 'memadam' && (
          <p className="flex items-center gap-2 text-sm"><Loader2 className="size-4 animate-spin" />{t.memadam}</p>
        )}
        {keadaan === 'akaunKekal' && <p className="text-sm text-destructive">{t.separuh}</p>}
        {keadaan === 'gagal' && <p className="text-sm text-destructive">{t.gagal}</p>}
        {keadaan === 'siap' && <p className="text-sm">{t.siap}</p>}

        {memuat ? null : !user ? (
          <>
            {keadaan !== 'siap' && <p className="text-sm text-muted-foreground">{t.tiada}</p>}
            <button onClick={masuk} className={cn(butangGaris, 'self-start')}>{t.logMasuk}</button>
          </>
        ) : (
          <>
            <button
              onClick={() => setPilih(true)}
              className="-mx-2 flex items-center gap-3 rounded-2xl px-2 py-2 text-left transition-colors hover:bg-muted/60"
            >
              <span className="flex-1 text-sm text-muted-foreground">{t.namaSamaran}</span>
              <span className={alias ? 'truncate font-semibold' : 'font-semibold text-primary'}>{alias || t.pilihSamaran}</span>
              <ChevronRightIcon className="size-4 shrink-0 text-muted-foreground" />
            </button>
            {user.email && <p className="text-sm text-muted-foreground">{user.email}</p>}
            <div className="flex flex-wrap gap-2">
              <button onClick={keluar} disabled={keadaan === 'memadam'} className={butangGaris}>{t.logKeluar}</button>
              <button
                onClick={() => (keadaan === 'akaunKekal' ? padam() : setSah(true))}
                disabled={keadaan === 'memadam'}
                className="rounded-full border border-destructive px-5 py-2.5 text-sm font-medium text-destructive transition-colors hover:bg-destructive/10 disabled:opacity-40 pointer-coarse:min-h-11"
              >
                {keadaan === 'akaunKekal' ? t.cuba : t.padam}
              </button>
            </div>
            <PilihSamaran buka={pilih} onBuka={setPilih} uid={user.uid} alias={alias} onDisimpan={tukarAlias} />
          </>
        )}
      </div>

      {/* Sahkan padam: amaran berpusat (DESIGN.md: satu keputusan ya/tidak). */}
      <Dialog open={sah} onOpenChange={setSah}>
        <DialogContent className="sm:max-w-sm">
          <DialogTitle className="paparan text-xl font-normal">{t.padamTajuk}</DialogTitle>
          <DialogDescription>{t.padamIsi}</DialogDescription>
          <p className="text-xs text-muted-foreground">{t.padamKekal}</p>
          <div className="mt-2 flex justify-end gap-2">
            <button type="button" onClick={() => setSah(false)} className="rounded-full border border-border px-4 py-2 text-sm font-medium hover:bg-muted pointer-coarse:min-h-11">{t.batal}</button>
            <button type="button" onClick={padam} className="rounded-full bg-destructive px-4 py-2 text-sm font-semibold text-white pointer-coarse:min-h-11">{t.padamSahkan}</button>
          </div>
        </DialogContent>
      </Dialog>
    </section>
  );
}
