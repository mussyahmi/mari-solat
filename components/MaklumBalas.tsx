'use client';

import { useState } from 'react';
import { ExternalLinkIcon, MessageCircleIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import BarisLagi from '@/components/BarisLagi';
import { useTeks } from '@/components/BahasaProvider';

export const URL_MAKLUM_BALAS = 'https://insigh.to/b/marisolat';

const ms = {
  label: 'Beri maklum balas',
  huraian: 'Bantu kami memperbaiki MariSolat. Kongsi pendapat anda, laporkan masalah, atau cadangkan ciri baharu di papan maklum balas kami.',
  buka: 'Buka papan maklum balas',
  batal: 'Batal',
};
const en: typeof ms = {
  label: 'Give feedback',
  huraian: 'Help us improve MariSolat. Share your thoughts, report issues, or suggest new features on our feedback board.',
  buka: 'Open feedback board',
  batal: 'Cancel',
};
const TEKS = { ms, en };

/**
 * Beri maklum balas: satu baris yang membuka dialog dahulu, seperti KiraPoket, supaya
 * orang tahu ke mana mereka dibawa sebelum tab baharu dibuka.
 */
export default function MaklumBalas({ baris }: { baris?: boolean }) {
  const [buka, setBuka] = useState(false);
  const t = useTeks(TEKS);

  return (
    <>
      {baris ? (
        <BarisLagi Ikon={MessageCircleIcon} w={5} label={t.label} hujung="anak-panah" onClick={() => setBuka(true)} />
      ) : (
        <button
          onClick={() => setBuka(true)}
          className="flex items-center gap-2.5 rounded-2xl text-left text-sm text-muted-foreground transition-colors hover:text-foreground"
        >
          <span className="flex size-7 shrink-0 items-center justify-center rounded-xl bg-w6-lembut text-w6">
            <MessageCircleIcon className="size-3.5" />
          </span>
          {t.label}
        </button>
      )}

      <Dialog open={buka} onOpenChange={setBuka}>
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle className="paparan text-2xl">{t.label}</DialogTitle>
            <DialogDescription className="leading-relaxed">{t.huraian}</DialogDescription>
          </DialogHeader>
          {/* Dua butang selebar penuh, bertindan, seperti aplikasi iOS dan Android. */}
          <DialogFooter className="flex-col gap-2 sm:flex-col">
            <Button asChild className="w-full rounded-full">
              <a href={URL_MAKLUM_BALAS} target="_blank" rel="noopener noreferrer" onClick={() => setBuka(false)}>
                {t.buka}
                <ExternalLinkIcon />
              </a>
            </Button>
            <Button variant="outline" className="w-full rounded-full border-ring dark:border-ring" onClick={() => setBuka(false)}>
              {t.batal}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
