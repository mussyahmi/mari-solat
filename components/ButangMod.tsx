'use client';

import { useSyncExternalStore } from 'react';
import { MoonIcon, SunIcon } from 'lucide-react';
import { useTheme } from 'next-themes';
import { Button } from '@/components/ui/button';
import { useTeks } from '@/components/BahasaProvider';

const ms = { modCerah: 'Mod cerah', modGelap: 'Mod gelap' };
const en: typeof ms = { modCerah: 'Light mode', modGelap: 'Dark mode' };
const TEKS = { ms, en };

/**
 * Suis cerah / gelap di kepala, di kiri avatar. Bulan ketika cerah, matahari
 * ketika gelap; satu ketikan menukar secara jelas (mengatasi "ikut telefon").
 * Pilihan Cerah / Gelap / Sistem kekal di Tetapan.
 */
export default function ButangMod() {
  const t = useTeks(TEKS);
  const { resolvedTheme, setTheme } = useTheme();
  // resolvedTheme tidak diketahui di pelayan: tunggu pelekapan supaya ikon tidak tidak sepadan.
  const siap = useSyncExternalStore(() => () => {}, () => true, () => false);
  const gelap = siap && resolvedTheme === 'dark';

  return (
    <Button
      variant="ghost"
      size="icon-sm"
      onClick={() => setTheme(gelap ? 'light' : 'dark')}
      aria-label={gelap ? t.modCerah : t.modGelap}
      className="sentuh rounded-full text-muted-foreground hover:text-foreground"
    >
      {gelap ? <SunIcon className="size-5" /> : <MoonIcon className="size-5" />}
    </Button>
  );
}
