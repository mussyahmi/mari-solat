'use client';

import { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  CheckIcon, ChevronRightIcon, ExternalLinkIcon, GiftIcon, InfoIcon, ShieldCheckIcon, LanguagesIcon, LayoutGridIcon,
  DropletIcon, Loader2Icon, LocateFixedIcon, MapPinIcon, PaletteIcon, PencilIcon, type LucideIcon,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { toast } from 'sonner';
import PilihZon, { type ZonBaris } from '@/components/PilihZon';
import PageShell from '@/components/PageShell';
import { setManualZone } from '@/lib/zoneState';
import { RALAT_LOKASI } from '@/lib/lokasi';
import {
  AZAN_PRAYERS, PRAYER_LABELS,
  isGlobalAzanOn, setGlobalAzanOn,
  isAzanEnabled, setAzanEnabled,
} from '@/lib/azan';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { BAHASA, NAMA_BAHASA } from '@/lib/bahasa';
import PemilihAksen from '@/components/PemilihAksen';
import KadAkaun from '@/components/KadAkaun';
import { useAkaun } from '@/components/AkaunProvider';
import { useSembunyiUzur } from '@/components/useSembunyiUzur';
import { APP_VERSION } from '@/lib/version';
import Link from 'next/link';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';
import { namaZonRasmi } from '@/lib/namaZon';

/** Cip ikon berwarna — setiap bahagian tetapan mendapat warna paletnya sendiri. */
function CipIkon({ ikon: Ikon, i }: { ikon: LucideIcon; i: number }) {
  const p = palet(i);
  return (
    <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
      <Ikon className="size-5" strokeWidth={2} />
    </span>
  );
}

function KepalaKad({ ikon, i, tajuk }: { ikon: LucideIcon; i: number; tajuk: string }) {
  return (
    <div className="flex items-center gap-3">
      <CipIkon ikon={ikon} i={i} />
      <h2 className="paparan text-xl leading-none">{tajuk}</h2>
    </div>
  );
}

const ms = {
  tajuk: 'Tetapan',
  lede: 'Zon menentukan setiap waktu yang dipaparkan dalam aplikasi ini.',
  zonDitetapkan: (d: string) => `Zon ditetapkan ke ${d}.`,
  zonDikesan: (d: string) => `Zon dikesan: ${d}.`,
  zonAnda: 'Zon anda',
  belumDipilih: 'Belum dipilih',
  pilihZon: 'Pilih zon',
  mengesan: 'Mengesan…',
  kesanLokasi: 'Kesan dari lokasi semasa',
  caraTajuk: 'Cara zon dipilih',
  cara1:
    'JAKIM membahagikan Malaysia kepada zon waktu solat, setiap satu dengan kod tersendiri seperti WLY01. Waktu berbeza beberapa minit antara zon bersebelahan, jadi pilih zon tempat anda benar-benar berada.',
  cara2:
    'Mengesan dari lokasi semasa akan memilih zon terdekat secara automatik. Zon yang anda pilih sendiri tidak akan ditukar olehnya.',
  bahasa: 'Bahasa',
  rupa: 'Rupa',
  aplikasiLain: 'Aplikasi lain',
  apaBaru: 'Apa yang baru',
  privasi: 'Dasar privasi',
  privasiHuraian: 'Data yang kami simpan dan cara memadamnya',
  versi: (v: string) => `Versi ${v}`,
  kiraPoket: 'Jejak perbelanjaan mengikut kitaran gaji, bukan bulan kalendar.',
  jejak: 'Jejak Ibadah',
  butangUzur: 'Butang Haid / Nifas',
  butangUzurHuraian: 'Tunjukkan butang untuk menandakan tempoh haid atau nifas dalam Jejak Ibadah.',
  gagal: 'Tiada apa yang berubah. Semak sambungan dan cuba lagi.',
};
const en: typeof ms = {
  tajuk: 'Settings',
  lede: 'Your zone sets every prayer time shown in this app.',
  zonDitetapkan: d => `Zone set to ${d}.`,
  zonDikesan: d => `Zone detected: ${d}.`,
  zonAnda: 'Your zone',
  belumDipilih: 'Not chosen yet',
  pilihZon: 'Choose zone',
  mengesan: 'Detecting…',
  kesanLokasi: 'Detect from current location',
  caraTajuk: 'How zones work',
  cara1:
    'JAKIM divides Malaysia into prayer time zones, each with its own code such as WLY01. Times differ by a few minutes between neighbouring zones, so choose the zone where you actually are.',
  cara2:
    "Detecting from your current location picks the nearest zone automatically. It won't override a zone you chose yourself.",
  bahasa: 'Language',
  rupa: 'Appearance',
  aplikasiLain: 'Other apps',
  apaBaru: "What's new",
  privasi: 'Privacy policy',
  privasiHuraian: 'The data we keep and how to delete it',
  versi: v => `Version ${v}`,
  kiraPoket: 'Track spending by pay cycle, not calendar month.',
  jejak: 'Ibadah Tracker',
  butangUzur: 'Haid / Nifas button',
  butangUzurHuraian: 'Show the button for marking haid or nifas days in the Ibadah Tracker.',
  gagal: 'Nothing has changed. Check your connection and try again.',
};
const TEKS = { ms, en };

export default function TetapanPage() {
  const router = useRouter();
  const t = useTeks(TEKS);
  const { bahasa, tukar } = useBahasa();
  const { user } = useAkaun();
  const { sembunyi: sembunyiUzur, tetapkan: tetapkanUzur } = useSembunyiUzur();
  const [zone, setZone] = useState<string | null>(null);
  const [showZoneSelector, setShowZoneSelector] = useState(false);
  const [isLocating, setIsLocating] = useState(false);
  const [azanOn, setAzanOn] = useState(false);
  const [prayerToggles, setPrayerToggles] = useState<Record<string, boolean>>({});

  useEffect(() => {
    const savedName = localStorage.getItem('msolat_zone_name');
    const savedCode = localStorage.getItem('msolat_zone_code');
    if (savedName && savedCode) {
      const rasmi = `${savedCode} · ${namaZonRasmi(savedCode, savedName.replace(/^[A-Z]{3}\d{2} · /, ''))}`;
      if (rasmi !== savedName) localStorage.setItem('msolat_zone_name', rasmi);
      setZone(rasmi);
    } else if (savedName) setZone(savedName);


    setAzanOn(isGlobalAzanOn());
    setPrayerToggles(Object.fromEntries(AZAN_PRAYERS.map(p => [p, isAzanEnabled(p)])));
  }, []);

  const saveZone = (code: string, name: string, manual: boolean) => {
    localStorage.setItem('msolat_zone_code', code);
    localStorage.setItem('msolat_zone_name', name);
    setManualZone(manual);
    setZone(name);
  };

  const handleZoneSelect = (zoneData: ZonBaris) => {
    saveZone(zoneData.jakimCode, `${zoneData.jakimCode} · ${zoneData.daerah}`, true);
    setShowZoneSelector(false);
    toast.success(t.zonDitetapkan(zoneData.daerah));
    router.push('/');
  };

  const detectLocation = () => {
    if (!navigator.geolocation) {
      toast.error(RALAT_LOKASI.tidakDisokong());
      return;
    }
    setIsLocating(true);
    navigator.geolocation.getCurrentPosition(
      async ({ coords: c }) => {
        try {
          const res = await fetch(`https://api.waktusolat.app/zones/${c.latitude}/${c.longitude}`);
          const data = await res.json();
          if (!res.ok || 'error' in data) throw new Error();
          const nama = namaZonRasmi(data.zone, data.district);
          saveZone(data.zone, `${data.zone} · ${nama}`, false);
          toast.success(t.zonDikesan(nama));
          router.push('/');
        } catch {
          toast.error(RALAT_LOKASI.tiadaZon);
        } finally {
          setIsLocating(false);
        }
      },
      (ralat) => {
        toast.error(ralat.code === 1 ? RALAT_LOKASI.ditolak : RALAT_LOKASI.zonTidakDikesan);
        setIsLocating(false);
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  const togglePrayer = (prayer: string, value: boolean) => {
    setAzanEnabled(prayer, value);
    setPrayerToggles(prev => ({ ...prev, [prayer]: value }));
  };

  // Zon disimpan sebagai "WLY01 · Kuala Lumpur". Rentetan titik-tengah itu
  // ialah format storan, bukan sesuatu yang perlu dibaca begitu — jadi ia
  // dipecahkan semula kepada nama dan kod.
  const [kodZon, namaZon] = (() => {
    if (!zone) return [null, null] as const;
    const [kod, ...baki] = zone.split(' · ');
    return baki.length ? ([kod, baki.join(' · ')] as const) : ([null, kod] as const);
  })();

  return (
    <PageShell
      tajuk={t.tajuk}
      lede={t.lede}
    >
      {/* Zon ialah satu-satunya fakta halaman ini, jadi ia diberi layanan
          yang sama seperti nombor hero di halaman lain. */}
      <section className="kad max-w-2xl p-5 lg:p-7">
        <div className="flex items-center gap-3">
          <CipIkon ikon={MapPinIcon} i={2} />
          <p className="paparan text-xl leading-none">{t.zonAnda}</p>
        </div>
        <div className="mt-5 flex flex-col items-start gap-3">
          {namaZon ? (
            <>
              <p className="paparan text-4xl leading-[1.05] lg:text-5xl">{namaZon}</p>
              {kodZon && (
                <span className="rounded-full bg-accent px-3 py-1 text-sm font-semibold text-accent-foreground">
                  {kodZon}
                </span>
              )}
            </>
          ) : (
            <p className="paparan text-4xl leading-[1.05] text-muted-foreground lg:text-5xl">
              {t.belumDipilih}
            </p>
          )}
        </div>

        <div className="mt-6 flex flex-wrap gap-3">
          <button
            onClick={() => setShowZoneSelector(true)}
            className="inline-flex items-center gap-2 rounded-full bg-primary px-6 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik transition-colors hover:bg-primary/90"
          >
            <PencilIcon className="size-4" />
            {t.pilihZon}
          </button>
          <button
            onClick={detectLocation}
            disabled={isLocating}
            className="inline-flex items-center gap-2 rounded-full border border-border bg-card px-6 py-2.5 text-sm font-semibold text-foreground transition-colors hover:bg-muted disabled:opacity-40 pointer-coarse:min-h-11"
          >
            {isLocating ? <Loader2Icon className="size-4 animate-spin" /> : <LocateFixedIcon className="size-4" />}
            {isLocating ? t.mengesan : t.kesanLokasi}
          </button>
        </div>
      </section>

      <div className="mt-4 grid max-w-2xl gap-4">
        <section className="kad p-5">
          <KepalaKad ikon={InfoIcon} i={5} tajuk={t.caraTajuk} />
          <p className="mt-4 leading-relaxed text-muted-foreground">{t.cara1}</p>
          <p className="mt-3 leading-relaxed text-muted-foreground">{t.cara2}</p>
        </section>

        <section className="kad p-5">
          <KepalaKad ikon={LanguagesIcon} i={0} tajuk={t.bahasa} />
          <div role="radiogroup" aria-label={t.bahasa} className="mt-4 inline-flex w-full rounded-full bg-muted p-1">
            {BAHASA.map(b => (
              <button
                key={b}
                role="radio"
                aria-checked={bahasa === b}
                lang={b}
                onClick={() => tukar(b)}
                className={`flex flex-1 items-center justify-center gap-2 rounded-full px-4 py-2 text-sm transition-colors pointer-coarse:min-h-11 ${
                  bahasa === b ? 'bg-card font-semibold text-foreground shadow-sm dark:bg-accent dark:text-accent-foreground' : 'text-muted-foreground hover:text-foreground'
                }`}
              >
                {bahasa === b && <CheckIcon className="size-4 shrink-0 text-primary" />}
                <span>{NAMA_BAHASA[b]}</span>
              </button>
            ))}
          </div>
        </section>

        <section className="kad p-5">
          <KepalaKad ikon={PaletteIcon} i={3} tajuk={t.rupa} />
          <div className="mt-4">
            <PemilihAksen />
          </div>
        </section>

        {user && (
          <section className="kad p-5">
            <KepalaKad ikon={DropletIcon} i={1} tajuk={t.jejak} />
            <div className="mt-4 flex items-center gap-4">
              <span className="min-w-0 flex-1">
                <span id="butang-uzur-label" className="block font-semibold">{t.butangUzur}</span>
                <span className="mt-0.5 block text-sm leading-relaxed text-muted-foreground">{t.butangUzurHuraian}</span>
              </span>
              <Switch
                aria-labelledby="butang-uzur-label"
                checked={!sembunyiUzur}
                onCheckedChange={v => { tetapkanUzur(!v).catch(() => toast(t.gagal)); }}
              />
            </div>
          </section>
        )}

        <KadAkaun />

        <Link href="/apa-baru" className="kad flex items-center gap-3 p-5 transition-colors hover:bg-muted/40">
          <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', palet(2).lembut, palet(2).teks)}>
            <GiftIcon className="size-5" />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block font-semibold">{t.apaBaru}</span>
            <span className="block text-sm text-muted-foreground">{t.versi(APP_VERSION)}</span>
          </span>
          <ChevronRightIcon className="size-4 text-muted-foreground" />
        </Link>

        <Link href="/privasi" className="kad flex items-center gap-3 p-5 transition-colors hover:bg-muted/40">
          <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', palet(4).lembut, palet(4).teks)}>
            <ShieldCheckIcon className="size-5" />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block font-semibold">{t.privasi}</span>
            <span className="block text-sm text-muted-foreground">{t.privasiHuraian}</span>
          </span>
          <ChevronRightIcon className="size-4 text-muted-foreground" />
        </Link>

        {/* Satu-satunya rujukan kepada aplikasi lain dalam keseluruhan MariSolat,
            dan ia diletakkan di sini dengan sengaja: Tetapan ialah tempat orang
            datang untuk melihat tentang aplikasi ini. Ia tidak diletakkan pada
            halaman waktu solat, halaman ilmu atau tasbih — promosi di sebelah
            kiraan detik azan atau bacaan zikir menjatuhkan nada aplikasi. */}
        <section className="kad p-5">
          <KepalaKad ikon={LayoutGridIcon} i={4} tajuk={t.aplikasiLain} />
          <a
            href="https://kirapoket.web.app"
            target="_blank"
            rel="noopener noreferrer"
            className="group -mx-2 mt-3 flex items-center gap-4 rounded-2xl p-2 transition-colors hover:bg-muted"
          >
            {/* Disalin dari src/app/icon.tsx KiraPoket, sama seperti KiraPoket
                menyimpan public/marisolat-icon.png untuk arah sebaliknya. Fail
                tempatan, bukan pautan panas: tiada kebergantungan pada tapak lain
                dan tiada permintaan rentas-tapak semasa halaman dimuatkan. */}
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src="/kirapoket-icon.png"
              alt=""
              width={44}
              height={44}
              className="size-11 shrink-0 rounded-2xl"
            />
            <span className="min-w-0 flex-1">
              <span className="font-semibold">KiraPoket</span>
              <span className="mt-0.5 block text-sm leading-relaxed text-muted-foreground">
                {t.kiraPoket}
              </span>
            </span>
            <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-muted text-muted-foreground transition-colors group-hover:bg-accent group-hover:text-accent-foreground">
              <ExternalLinkIcon className="size-4" />
            </span>
          </a>
        </section>
      </div>

      {/* Tetapan azan dalam halaman di bawah dimatikan sebelum kerja ini
          bermula, jadi ia dibiarkan seperti asal — bukan keputusan reka bentuk.
          Nyahkomen untuk menghidupkannya semula; gayanya perlu diselaraskan
          dengan senarai halaman lain jika itu berlaku. */}

      {/* Azan global toggle */}
      {/* <div className="py-4">
        <p className="mb-3 text-sm font-semibold text-muted-foreground">Azan</p>
        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <p className="text-sm">Mainkan azan waktu solat</p>
            <Switch checked={azanOn} onCheckedChange={v => { setGlobalAzanOn(v); setAzanOn(v); }} />
          </div>
        </div>
      </div> */}

      {/* Per-prayer azan toggles */}
      {/* {azanOn && (
        <div className="py-4">
          <p className="mb-3 text-sm font-semibold text-muted-foreground">Azan Setiap Solat</p>
          <div className="space-y-3">
            {AZAN_PRAYERS.map(prayer => (
              <div key={prayer} className="flex items-center justify-between">
                <p className="text-sm">{PRAYER_LABELS[prayer]}</p>
                <Switch checked={prayerToggles[prayer] ?? true} onCheckedChange={v => togglePrayer(prayer, v)} />
              </div>
            ))}
          </div>
        </div>
      )} */}

      <PilihZon
        buka={showZoneSelector}
        onBukaBerubah={setShowZoneSelector}
        onPilih={handleZoneSelect}
      />
    </PageShell>
  );
}
