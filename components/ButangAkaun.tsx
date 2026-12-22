'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { ChevronRightIcon, GiftIcon, LogOutIcon, MoonIcon, RotateCcwIcon, SettingsIcon, SunIcon, UserRoundIcon } from 'lucide-react';
import { useTheme } from 'next-themes';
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

const ms = {
  logMasuk: 'Log masuk',
  logMasukGoogle: 'Log masuk dengan Google',
  logMasukHuraian: 'Simpan jejak ibadah dan qada anda',
  menu: 'Menu',
  akaunAnda: 'Akaun anda',
  privasi: 'Urus akaun anda.',
  qada: 'Qada solat',
  belumBermula: 'Belum bermula',
  baki: (n: number) => `${n} baki`,
  logKeluar: 'Log keluar',
  modCerah: 'Mod cerah',
  modGelap: 'Mod gelap',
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
  qada: 'Qada prayers',
  belumBermula: 'Not started',
  baki: n => `${n} left`,
  logKeluar: 'Sign out',
  modCerah: 'Light mode',
  modGelap: 'Dark mode',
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
  const { user, bakiQada, memuat, masuk, keluar } = useAkaun();
  const [buka, setBuka] = useState(false);
  const t = useTeks(TEKS);
  const { resolvedTheme, setTheme } = useTheme();
  const gelap = resolvedTheme === 'dark';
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

  const huruf = (user?.displayName ?? user?.email)?.trim().charAt(0).toUpperCase() || null;

  if (memuat) {
    return (
      <Button variant="ghost" size="sm" aria-hidden>
        <span className="size-5 rounded-full bg-muted" />
      </Button>
    );
  }

  const isi = (
    <div className="flex flex-col gap-2">
      {user ? (
        <Link
          href="/qada-solat"
          onClick={() => setBuka(false)}
          className="flex items-center gap-3 rounded-2xl bg-muted/60 p-3 transition-colors hover:bg-muted"
        >
          <span className="flex size-10 shrink-0 items-center justify-center rounded-2xl bg-w3-lembut text-w3">
            <RotateCcwIcon className="size-5" />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block font-semibold">{t.qada}</span>
            <span className="block text-sm text-muted-foreground">
              {bakiQada === null ? t.belumBermula : t.baki(bakiQada)}
            </span>
          </span>
          <ChevronRightIcon className="size-4 shrink-0 text-muted-foreground" />
        </Link>
      ) : (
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
      {/* Pintasan seperti menu akaun KiraPoket. Semuanya juga ada di Lagi, kerana
          tanpa log masuk tiada lembaran ini. */}
      <ul className="rounded-2xl bg-muted/60 p-1">
        <li>
          {/* Lembaran kekal terbuka supaya perubahan kelihatan. Sistem kekal di Tetapan. */}
          <BarisLagi
            Ikon={gelap ? SunIcon : MoonIcon}
            w={2}
            label={gelap ? t.modCerah : t.modGelap}
            onClick={() => setTheme(gelap ? 'light' : 'dark')}
          />
        </li>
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
          className="inline-flex items-center justify-center gap-2 rounded-full bg-muted px-5 py-2.5 text-sm font-semibold text-muted-foreground transition-colors hover:text-foreground"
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
        <Button variant="ghost" size="sm" onClick={() => setBuka(b => !b)} aria-expanded={buka} aria-label={user ? t.akaunAnda : t.menu} className="sentuh">
          {huruf ? (
            // Huruf pertama dalam bulatan warna tema, seperti kepala aplikasi iOS dan Android.
            <span aria-hidden className="flex size-7 items-center justify-center rounded-full bg-primary text-sm font-semibold text-primary-foreground">
              {huruf}
            </span>
          ) : (
            <UserRoundIcon />
          )}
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
      <Button variant="ghost" size="sm" onClick={() => setBuka(true)} aria-label={user ? t.akaunAnda : t.menu} className="sentuh">
        {huruf ? (
          // Huruf pertama dalam bulatan warna tema, seperti kepala aplikasi iOS dan Android.
          <span aria-hidden className="flex size-7 items-center justify-center rounded-full bg-primary text-sm font-semibold text-primary-foreground">
            {huruf}
          </span>
        ) : (
          <UserRoundIcon />
        )}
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
