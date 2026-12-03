'use client';

import { useEffect, useRef } from 'react';
import { toast } from 'sonner';
import { teksSemasa } from '@/lib/bahasa';

const POLL_INTERVAL = 5 * 60 * 1000; // 5 minutes
const INITIAL_VERSION = process.env.NEXT_PUBLIC_APP_VERSION ?? '0.0.0';
// Releases on the same day share a version, so a newer deploy is told apart
// by its build id. Any different build counts, including a lower version
// after the versions were renumbered by date.
const INITIAL_BUILD = process.env.NEXT_PUBLIC_BUILD_ID ?? '';

// Bandingkan semver: pulangkan true hanya jika `remote` lebih baru daripada
// `current`. Ini elak toast berulang kalau /version.json tertinggal di
// belakang bundle yang sedang berjalan (cth. deploy yang tak jana semula
// version.json) — keadaan itu tak boleh dibaiki dengan muat semula.
const ms = {
  tajuk: 'Versi baharu tersedia',
  huraian: 'Muat semula untuk mendapatkan kemas kini terbaru.',
  muatSemula: 'Muat semula',
};
const en: typeof ms = {
  tajuk: 'New version available',
  huraian: 'Refresh to get the latest update.',
  muatSemula: 'Refresh',
};
const TEKS = { ms, en };

function isNewer(remote: string, current: string): boolean {
  const parse = (v: string) =>
    v.split('.').map((n) => Number.parseInt(n, 10));
  const r = parse(remote);
  const c = parse(current);
  if (r.some(Number.isNaN) || c.some(Number.isNaN)) return false;
  for (let i = 0; i < Math.max(r.length, c.length); i++) {
    const a = r[i] ?? 0;
    const b = c[i] ?? 0;
    if (a !== b) return a > b;
  }
  return false;
}

// Sama seperti KiraPoket: satu ketikan memuat semula setiap tab MariSolat yang
// terbuka. Pada PWA iOS, reload() hanya muat semula lembut dan mengekalkan JS
// lama; replace() memaksa navigasi sebenar supaya bundle baharu dimuatkan.
const SALURAN = 'msolat-kemas-kini';

function muatSemulaKeras() {
  window.location.replace(window.location.href);
}

export default function UpdatePrompt() {
  const shown = useRef(false);

  useEffect(() => {
    const saluran = typeof BroadcastChannel !== 'undefined' ? new BroadcastChannel(SALURAN) : null;
    if (saluran) saluran.onmessage = () => muatSemulaKeras();

    const check = async () => {
      if (shown.current) return;
      try {
        const res = await fetch('/version.json', { cache: 'no-store' });
        const { version, build } = await res.json();
        const baru =
          build && INITIAL_BUILD
            ? build !== INITIAL_BUILD
            : isNewer(version, INITIAL_VERSION);
        if (baru && !shown.current) {
          shown.current = true;
          const t = teksSemasa(TEKS);
          toast(t.tajuk, {
            description: t.huraian,
            duration: Infinity,
            action: {
              label: t.muatSemula,
              onClick: () => {
                saluran?.postMessage('muat-semula');
                muatSemulaKeras();
              },
            },
          });
        }
      } catch {
        // ignore network errors
      }
    };

    const interval = setInterval(check, POLL_INTERVAL);

    const onVisible = () => {
      if (document.visibilityState === 'visible') check();
    };
    document.addEventListener('visibilitychange', onVisible);

    return () => {
      clearInterval(interval);
      document.removeEventListener('visibilitychange', onVisible);
      saluran?.close();
    };
  }, []);

  return null;
}
