'use client';

import { useEffect, useRef, useState } from 'react';
import { ChevronRightIcon, GiftIcon, LogOutIcon, SettingsIcon, UserRoundIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from '@/components/ui/dialog';
import { useAkaun } from '@/components/AkaunProvider';
import { useTeks } from '@/components/BahasaProvider';
import BarisLagi from '@/components/BarisLagi';
import Footer from '@/components/Footer';
import MaklumBalas from '@/components/MaklumBalas';
import { APP_VERSION } from '@/lib/version';
import { cn } from '@/lib/utils';
import { profilAkaun } from '@/lib/profil';

const ms = {
  logMasuk: 'Log masuk',
  logMasukGoogle: 'Log masuk dengan Google',
  logMasukHuraian: 'Simpan jejak ibadah dan qada anda',
  menu: 'Menu',
  akaunAnda: 'Akaun anda',
  privasi: 'Urus akaun anda.',
  logKeluar: 'Log keluar',
  tetapan: 'Tetapan',
  apaBaru: 'Apa yang baru',
};
const en: typeof ms = {
  logMasuk: 'Sign in',
  logMasukGoogle: 'Sign in with Google',
  logMasukHuraian: 'Keep your tracker and qada saved',
  menu: 'Menu',
  akaunAnda: 'Your account',
  privasi: 'Manage your account.',
  logKeluar: 'Sign out',
  tetapan: 'Settings',
  apaBaru: "What's new",
};
const TEKS = { ms, en };

/**
 * Akaun dalam kepala, bukan terkubur di dalam /qada-solat.
 *
 * Ketika log keluar ia satu ketikan untuk log masuk. Ketika log masuk ia
 * memaparkan avatar — supaya "sudah log masuk" menjadi keadaan yang kelihatan
 * dan bukan sesuatu yang perlu ditemui semula.
 */
export default function ButangAkaun() {
  const { user, memuat, masuk, keluar } = useAkaun();
  const [buka, setBuka] = useState(false);
  const t = useTeks(TEKS);
  // Di komputer (lg ke atas) menu jatuh di bawah avatar seperti KiraPoket; di telefon kekal lembaran.
  const [komputer, setKomputer] = useState(false);
  const bekas = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const mq = window.matchMedia('(min-width: 1024px)');
    const ikut = () => setKomputer(mq.matches);
    ikut();
    mq.addEventListener('change', ikut);
    return () => mq.removeEventListener('change', ikut);
  }, []);

  // Tutup bila klik di luar atau Escape. Klik di dalam dialog anak (maklum balas,
  // kopi) bukan "di luar": menu kekal di belakangnya seperti lembaran.
  useEffect(() => {
    if (!buka || !komputer) return;
    const klik = (e: PointerEvent) => {
      const sasaran = e.target as Element;
      if (bekas.current?.contains(sasaran)) return;
      if (sasaran.closest?.('[data-slot^="dialog"]')) return;
      setBuka(false);
    };
    const kekunci = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !document.querySelector('[data-slot="dialog-content"]')) setBuka(false);
    };
    document.addEventListener('pointerdown', klik);
    document.addEventListener('keydown', kekunci);
    return () => {
      document.removeEventListener('pointerdown', klik);
      document.removeEventListener('keydown', kekunci);
    };
  }, [buka, komputer]);

  const profil = user ? profilAkaun(user) : null;
  const huruf = (profil?.nama ?? user?.email)?.trim().charAt(0).toUpperCase() || null;

  if (memuat) {
    return (
      <Button variant="ghost" size="icon" aria-hidden className="rounded-full">
        <span className="size-7 rounded-full bg-muted" />
      </Button>
    );
  }

  const isi = (
    <div className="flex flex-col gap-2">
      {!user && (
        <button
          onClick={() => { setBuka(false); masuk(); }}
          className="flex items-center gap-3 rounded-2xl bg-muted/60 p-3 text-left transition-colors hover:bg-muted"
        >
          <span className="flex size-10 shrink-0 items-center justify-center rounded-2xl bg-primary/15 text-primary">
            <UserRoundIcon className="size-5" />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block font-semibold">{t.logMasukGoogle}</span>
            <span className="block text-sm text-muted-foreground">{t.logMasukHuraian}</span>
          </span>
          <ChevronRightIcon className="size-4 shrink-0 text-muted-foreground" />
        </button>
      )}
      {user && (
        // Akaun yang sedang log masuk: label sahaja (bukan butang), di tempat baris log masuk.
        <div className="flex items-center gap-3 rounded-2xl bg-muted/60 p-3">
          <Avatar foto={profil?.foto ?? null} huruf={huruf} />
          <span className="min-w-0 flex-1">
            {profil?.nama && <span className="block truncate font-semibold">{profil.nama}</span>}
            {user.email && <span className="block truncate text-sm text-muted-foreground">{user.email}</span>}
          </span>
        </div>
      )}
      {/* Pintasan seperti menu akaun KiraPoket. Semuanya juga ada di Lagi, kerana
          tanpa log masuk tiada lembaran ini. */}
      <ul className="rounded-2xl bg-muted/60 p-1">
        <li>
          <BarisLagi Ikon={SettingsIcon} w={5} label={t.tetapan} href="/tetapan" onNavigate={() => setBuka(false)} />
        </li>
        <li>
          <BarisLagi Ikon={GiftIcon} w={3} label={t.apaBaru} href="/apa-baru" onNavigate={() => setBuka(false)} />
        </li>
        <li>
          <MaklumBalas baris />
        </li>
        <li><Footer baris /></li>
      </ul>
      {user && (
        <button
          onClick={() => { setBuka(false); keluar(); }}
          className="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-full border border-ring px-5 py-2.5 text-sm font-medium text-primary transition-colors hover:bg-muted"
        >
          <LogOutIcon className="size-4" />
          {t.logKeluar}
        </button>
      )}
      <p className="text-center text-xs text-muted-foreground">v{APP_VERSION}</p>
    </div>
  );

  if (komputer) {
    return (
      <div ref={bekas} className="relative">
        {/* Sentiasa membuka menu, juga tanpa log masuk: Tetapan dan Apa yang baru hanya ada di sini. */}
        <Button variant="ghost" size="icon" onClick={() => setBuka(b => !b)} aria-expanded={buka} aria-label={user ? t.akaunAnda : t.menu} className="sentuh rounded-full">
          {user ? <Avatar foto={profil?.foto ?? null} huruf={huruf} kecil /> : <UserRoundIcon />}
        </Button>
        {buka && (
          <div
            role="dialog"
            aria-label={user ? t.akaunAnda : t.menu}
            className="kaca-pop absolute right-0 top-full z-50 mt-2 w-80 rounded-[28px] p-3 animate-in fade-in-0 zoom-in-95 origin-top-right"
          >
            {isi}
          </div>
        )}
      </div>
    );
  }

  return (
    <>
      {/* Sentiasa membuka lembaran, juga tanpa log masuk: Tetapan dan Apa yang baru hanya ada di sini. */}
      <Button variant="ghost" size="icon" onClick={() => setBuka(true)} aria-label={user ? t.akaunAnda : t.menu} className="sentuh rounded-full">
        {user ? <Avatar foto={profil?.foto ?? null} huruf={huruf} kecil /> : <UserRoundIcon />}
      </Button>

      <Dialog open={buka} onOpenChange={setBuka}>
        <DialogContent lembaran className="sm:max-w-sm">
          {/* Tiada tajuk kelihatan: satu kad dan Log keluar sahaja. Tajuk kekal untuk pembaca skrin. */}
          <DialogTitle className="sr-only">{user ? t.akaunAnda : t.menu}</DialogTitle>
          <DialogDescription className="sr-only">{user ? t.privasi : t.logMasukHuraian}</DialogDescription>

          {isi}
        </DialogContent>
      </Dialog>
    </>
  );
}

/**
 * Gambar akaun Google; huruf pertama dalam bulatan warna tema jika tiada gambar, semasa dimuat
 * atau jika gagal (luar talian). Sama seperti iOS dan Android.
 */
function Avatar({ foto, huruf, kecil = false }: { foto: string | null; huruf: string | null; kecil?: boolean }) {
  const [gagal, setGagal] = useState<string | null>(null);
  const [siap, setSiap] = useState<string | null>(null);
  const saiz = kecil ? 'size-7 text-sm' : 'size-10 text-base';
  const ada = !!foto && gagal !== foto;
  return (
    <span aria-hidden className={cn('relative flex shrink-0 items-center justify-center overflow-hidden rounded-full bg-primary font-semibold text-primary-foreground', saiz)}>
      {huruf ?? <UserRoundIcon className={kecil ? 'size-4' : 'size-5'} />}
      {ada && (
        // eslint-disable-next-line @next/next/no-img-element -- gambar luar yang kecil; next/image tidak sesuai untuk eksport statik
        <img
          src={foto}
          alt=""
          referrerPolicy="no-referrer"
          onLoad={() => setSiap(foto)}
          onError={() => setGagal(foto)}
          className={cn('absolute inset-0 size-full object-cover transition-opacity', siap === foto ? 'opacity-100' : 'opacity-0')}
        />
      )}
    </span>
  );
}
