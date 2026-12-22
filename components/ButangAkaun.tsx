'use client';

import { useState } from 'react';
import Link from 'next/link';
import { ChevronRightIcon, LogOutIcon, RotateCcwIcon, UserRoundIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from '@/components/ui/dialog';
import { useAkaun } from '@/components/AkaunProvider';
import { useTeks } from '@/components/BahasaProvider';

const ms = {
  logMasuk: 'Log masuk',
  akaunAnda: 'Akaun anda',
  privasi: 'Urus akaun anda.',
  qada: 'Qada solat',
  belumBermula: 'Belum bermula',
  baki: (n: number) => `${n} baki`,
  logKeluar: 'Log keluar',
};
const en: typeof ms = {
  logMasuk: 'Sign in',
  akaunAnda: 'Your account',
  privasi: 'Manage your account.',
  qada: 'Qada prayers',
  belumBermula: 'Not started',
  baki: n => `${n} left`,
  logKeluar: 'Sign out',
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

  const huruf = (user?.displayName ?? user?.email)?.trim().charAt(0).toUpperCase() || null;

  if (memuat) {
    return (
      <Button variant="ghost" size="sm" aria-hidden>
        <span className="size-5 rounded-full bg-muted" />
      </Button>
    );
  }

  if (!user) {
    return (
      <Button variant="ghost" size="sm" onClick={masuk} aria-label={t.logMasuk} className="sentuh">
        <UserRoundIcon />
      </Button>
    );
  }

  return (
    <>
      <Button variant="ghost" size="sm" onClick={() => setBuka(true)} aria-label={t.akaunAnda} className="sentuh">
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
          <DialogTitle className="sr-only">{t.akaunAnda}</DialogTitle>
          <DialogDescription className="sr-only">{t.privasi}</DialogDescription>

          <div className="flex flex-col gap-2">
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
            <button
              onClick={() => { setBuka(false); keluar(); }}
              className="inline-flex items-center justify-center gap-2 rounded-full bg-muted px-5 py-2.5 text-sm font-semibold text-muted-foreground transition-colors hover:text-foreground"
            >
              <LogOutIcon className="size-4" />
              {t.logKeluar}
            </button>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}
