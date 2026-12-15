'use client';

import { useEffect, useState, useRef } from 'react';
import dynamic from 'next/dynamic';
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, type User } from 'firebase/auth';
import { auth } from '@/firebase';
import { fetchVisits, type Sumber, type Visit } from '@/lib/track';
import { useTeks } from '@/components/BahasaProvider';

import PageShell from '@/components/PageShell';
import { Skeleton } from '@/components/ui/skeleton';

const VisitorMap = dynamic(() => import('@/components/VisitorMap'), { ssr: false });

const ms = {
  lede: 'Data pelawat MariSolat.',
  peribadiTajuk: 'Halaman peribadi',
  peribadiHuraian: 'Data pelawat mengandungi lokasi dan peranti pengguna, jadi ia hanya dibuka kepada akaun yang dibenarkan.',
  logMasuk: 'Log masuk',
  ditolakTajuk: 'Akaun ini tiada akses',
  ditolakHuraian: 'Akaun ini belum berada dalam senarai pentadbir, jadi Firestore menolak bacaan. Tiada data diubah. Tambah UID di bawah ke ADMIN_UIDS dalam .env dan ke senarai pentadbir dalam firestore.rules, kemudian terbitkan peraturan semula.',
  gagalTajuk: 'Data tidak dimuatkan',
  gagalHuraian: 'Data pelawat tidak dapat dibaca. Tiada data diubah. Semak sambungan dan muat semula halaman.',
  perantiUnik: 'Peranti unik',
  lawatan: 'Lawatan',
  hariIni: 'Hari ini',
  baharu: 'Baharu',
  berulang: 'Berulang',
  akaunLogMasuk: 'Akaun log masuk',
  zonBerbeza: 'Zon berbeza',
  direkodSejak: 'Direkod sejak',
  terakhirDilihat: 'Terakhir dilihat',
  notaBaharu: (had: number) => `Lawatan dikira sekali sehari bagi setiap peranti. Baharu: datang sehari sahaja. Berulang: datang lebih dari sehari. Dikira daripada ${had} rekod terkini.`,
  tempoh: [['Semua masa', null], ['30 hari', 30], ['7 hari', 7]] as [string, number | null][],
  semua: 'Semua',
  sumber: { web: 'Web', ios: 'Apl iOS', android: 'Apl Android' } as Record<Sumber, string>,
  plat: { iOS: 'iOS', Android: 'Android', Desktop: 'Desktop', Lain: 'Lain' } as Record<string, string>,
  ikutSumber: 'Mengikut sumber',
  lajurSumber: 'Sumber',
  lajurPeranti: 'Peranti',
  peta: 'Peta pelawat',
  ikutZon: 'Peranti mengikut zon',
  kaliTerakhir: 'Kali terakhir dilihat',
  nDaripadaPeranti: (a: number, b: number) => `${a} daripada ${b} peranti`,
  nDaripada: (a: number, b: number) => `${a} daripada ${b}`,
  logMasukLabel: 'log masuk',
  nLawatan: (n: number) => `${n} lawatan`,
  log: 'Log lawatan',
  masa: 'Masa',
  zon: 'Zon',
  koordinat: 'Koordinat',
  pelayar: 'Pelayar',
  tiadaLokasi: 'Tiada lokasi',
  tiadaZon: 'Tiada zon',
  lokal: 'ms-MY',
};
const en: typeof ms = {
  lede: 'MariSolat visitor data.',
  peribadiTajuk: 'Private page',
  peribadiHuraian: "Visitor data holds people's locations and devices, so it's open only to allowed accounts.",
  logMasuk: 'Sign in',
  ditolakTajuk: "This account doesn't have access",
  ditolakHuraian: "This account isn't on the admin list yet, so Firestore refused the read. Nothing was changed. Add the UID below to ADMIN_UIDS in .env and to the admin list in firestore.rules, then publish the rules again.",
  gagalTajuk: "Data didn't load",
  gagalHuraian: "Visitor data couldn't be read. Nothing was changed. Check your connection and reload the page.",
  perantiUnik: 'Unique devices',
  lawatan: 'Visits',
  hariIni: 'Today',
  baharu: 'New',
  berulang: 'Returning',
  akaunLogMasuk: 'Signed-in accounts',
  zonBerbeza: 'Zones',
  direkodSejak: 'Recorded since',
  terakhirDilihat: 'Last seen',
  notaBaharu: (had: number) => `Visits count once per device per day. New: came on one day only. Returning: came on more than one day. Counted from the latest ${had} records.`,
  tempoh: [['All time', null], ['30 days', 30], ['7 days', 7]],
  semua: 'All',
  sumber: { web: 'Web', ios: 'iOS app', android: 'Android app' },
  plat: { iOS: 'iOS', Android: 'Android', Desktop: 'Desktop', Lain: 'Other' },
  ikutSumber: 'By source',
  lajurSumber: 'Source',
  lajurPeranti: 'Devices',
  peta: 'Visitor map',
  ikutZon: 'Devices by zone',
  kaliTerakhir: 'Last seen',
  nDaripadaPeranti: (a, b) => `${a} of ${b} devices`,
  nDaripada: (a, b) => `${a} of ${b}`,
  logMasukLabel: 'signed in',
  nLawatan: n => `${n} ${n === 1 ? 'visit' : 'visits'}`,
  log: 'Visit log',
  masa: 'Time',
  zon: 'Zone',
  koordinat: 'Coordinates',
  pelayar: 'Browser',
  tiadaLokasi: 'No location',
  tiadaZon: 'No zone',
  lokal: 'en-MY',
};
const TEKS = { ms, en };

const SEMUA_SUMBER: Sumber[] = ['web', 'ios', 'android'];
/** Sama dengan HAD_LAWATAN dalam lib/track.ts. */
const HAD_BACA = 2000;

function UaCell({ ua }: { ua: string }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    function handle(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener('mousedown', handle);
    return () => document.removeEventListener('mousedown', handle);
  }, [open]);

  const short = ua.slice(0, 32) + (ua.length > 32 ? '…' : '');

  return (
    <div ref={ref} className="relative">
      <button onClick={() => setOpen(v => !v)} className="text-left text-muted-foreground hover:text-foreground transition font-mono">
        {short}
      </button>
      {open && (
        <div className="absolute z-50 left-0 top-full mt-1 w-80 kaca-pop rounded-[20px] p-3 text-xs text-muted-foreground break-all">
          {ua}
        </div>
      )}
    </div>
  );
}

export default function PantauPage() {
  const t = useTeks(TEKS);
  const [rows, setRows] = useState<Visit[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [user, setUser] = useState<User | null>(null);
  const [ditolak, setDitolak] = useState(false);
  /** Hari ke belakang, atau null untuk semua. */
  const [tempoh, setTempoh] = useState<number | null>(null);
  /** Sumber lawatan, atau null untuk semua. */
  const [sumber, setSumber] = useState<Sumber | null>(null);
  /** Nama platform, atau null untuk semua. */
  const [plat, setPlat] = useState<string | null>(null);

  // Dibaca terus dari Firestore. firestore.rules hanya membenarkan UID
  // pentadbir; orang lain mendapat 'permission-denied'. Tiada laluan pelayan,
  // kerana laman diterbitkan sebagai eksport statik.
  useEffect(() => {
    return onAuthStateChanged(auth, async u => {
      setUser(u);
      if (!u) { setLoading(false); return; }
      setLoading(true);
      try {
        setRows(await fetchVisits());
        setDitolak(false);
        setError(false);
      } catch (e) {
        if ((e as Error).message === 'tidak-dibenarkan') setDitolak(true);
        else setError(true);
      } finally {
        setLoading(false);
      }
    });
  }, []);

  // Bukan "pengguna": UUID hidup dalam localStorage, jadi ia mengira profil
  // pelayar yang belum dikosongkan. Aplikasi yang dipasang mendapat storan
  // berasingan daripada Safari, tetingkap peribadi bermula kosong, dan ITP
  // Safari memadam localStorage selepas tujuh hari tanpa interaksi — satu
  // orang boleh muncul beberapa kali. "Peranti" ialah dakwaan yang paling
  // hampir dengan apa yang data ini benar-benar tahu.
  // ── Penapis ─────────────────────────────────────────────────────────
  // Penapis memandu keseluruhan halaman, bukan log sahaja. Menapis jadual
  // sambil membiarkan nombor hero kekal pada jumlah keseluruhan menjadikan
  // nombor itu kelihatan rosak.
  const HARI_MS = 24 * 60 * 60 * 1000;
  const dalamTempoh = (r: Visit, hari: number | null) =>
    hari === null || Date.now() - new Date(r.timestamp).getTime() < hari * HARI_MS;

  const platform = (ua: string) => {
    if (/iphone|ipad|ipod/i.test(ua)) return 'iOS';
    if (/android/i.test(ua)) return 'Android';
    if (/windows|macintosh|linux|cros/i.test(ua)) return 'Desktop';
    return 'Lain';
  };

  // Penapis bertingkat: masa, kemudian sumber, kemudian platform peranti.
  // Kiraan pada setiap baris tab dikira sebelum penapis baris itu sendiri,
  // supaya anda boleh melihat ke mana anda beralih.
  const barisMasa = rows.filter(r => dalamTempoh(r, tempoh));
  const barisSumber = barisMasa.filter(r => !sumber || r.sumber === sumber);
  const barisTapis = barisSumber.filter(r => !plat || platform(r.ua ?? '') === plat);

  // "Lawatan" di seluruh halaman ialah hari berbeza bagi setiap peranti, bukan
  // baris. Baris bukan satu sehari: web menulis baris kedua apabila koordinat
  // tiba selepas baris hari itu, dan penulisan luar talian yang beratur boleh
  // dihantar semula. Hari mengikut tarikh tempatan pelayar yang membaca.
  const hariLawatan = (r: Visit) => new Date(r.timestamp).toDateString();
  const kunciLawatan = (r: Visit) => `${r.uuid}|${hariLawatan(r)}`;
  const kiraLawatan = (baris: Visit[]) => new Set(baris.map(kunciLawatan)).size;
  const kiraIkut = (baris: Visit[], kumpulan: (r: Visit) => string) => {
    const set: Record<string, Set<string>> = {};
    for (const r of baris) (set[kumpulan(r)] ??= new Set()).add(kunciLawatan(r));
    return Object.fromEntries(Object.entries(set).map(([k, v]) => [k, v.size])) as Record<string, number>;
  };

  const kiraSumber = kiraIkut(barisMasa, r => r.sumber);
  const tabSumber: [Sumber | null, string, number][] = [
    [null, t.semua, kiraLawatan(barisMasa)],
    ...SEMUA_SUMBER.map(n => [n, t.sumber[n], kiraSumber[n] ?? 0] as [Sumber, string, number]),
  ];

  const kiraPlatform = kiraIkut(barisSumber, r => platform(r.ua ?? ''));
  const tabPlatform: [string | null, string, number][] = [
    [null, t.semua, kiraLawatan(barisSumber)],
    ...(['iOS', 'Android', 'Desktop', 'Lain'] as const)
      .filter(n => kiraPlatform[n])
      .map(n => [n, t.plat[n], kiraPlatform[n]] as [string, string, number]),
  ];

  // Baharu atau berulang dinilai pada keseluruhan sejarah yang dimuatkan,
  // bukan tempoh yang dipilih: "7 hari" tidak menjadikan pengguna lama baharu.
  // Dikira sebagai tarikh tempatan berbeza, bukan bilangan baris (lihat
  // kunciLawatan di atas): baharu = satu hari sahaja, berulang = lebih.
  const hariPeranti = new Map<string, Set<string>>();
  for (const r of rows) {
    const s = hariPeranti.get(r.uuid) ?? new Set<string>();
    s.add(hariLawatan(r));
    hariPeranti.set(r.uuid, s);
  }
  const hariIni = new Date().toDateString();
  const ringkasan = (baris: Visit[]) => {
    const unik = new Set(baris.map(r => r.uuid));
    let berulang = 0;
    for (const u of unik) if ((hariPeranti.get(u)?.size ?? 0) > 1) berulang++;
    return {
      peranti: unik.size,
      lawatan: kiraLawatan(baris),
      hariIni: new Set(baris.filter(r => hariLawatan(r) === hariIni).map(r => r.uuid)).size,
      baharu: unik.size - berulang,
      berulang,
    };
  };
  const semasa = ringkasan(barisTapis);
  // Pecahan sumber mengikut tempoh dan platform peranti, tetapi bukan penapis
  // sumber itu sendiri, supaya ketiga-tiganya sentiasa boleh dibandingkan.
  const barisPlatSahaja = barisMasa.filter(r => !plat || platform(r.ua ?? '') === plat);
  const pecahanSumber = SEMUA_SUMBER.map(n => ({
    n,
    ...ringkasan(barisPlatSahaja.filter(r => r.sumber === n)),
  }));

  const perantiUnik = semasa.peranti;
  // Satu-satunya pengenal yang bertahan merentas peranti dan pemadaman
  // storan — tetapi hanya wujud untuk pengguna yang log masuk, jadi ia
  // sentiasa lebih rendah daripada bilangan peranti.
  const akaunUnik = new Set(barisTapis.filter(r => r.uid).map(r => r.uid)).size;
  // Tajuknya "Peranti mengikut zon", jadi kira peranti berbeza, bukan baris.
  const perantiZon: Record<string, Set<string>> = {};
  for (const r of barisTapis) (perantiZon[r.zone] ??= new Set()).add(r.uuid);
  const zoneCount = Object.fromEntries(
    Object.entries(perantiZon).map(([z, u]) => [z, u.size])
  ) as Record<string, number>;
  const topZones = Object.entries(zoneCount).sort((a, b) => b[1] - a[1]).slice(0, 10);
  const jumlahZon = Object.keys(zoneCount).length;

  const terkini = [...barisTapis].sort(
    (a, b) => new Date(b.timestamp).getTime() - new Date(a.timestamp).getTime()
  );
  // Satu baris bagi setiap peranti, diterbitkan daripada log. Log menulis
  // lebih kurang sekali sehari bagi setiap peranti, jadi "terakhir" ialah
  // baris terkini pada hari terakhir mereka datang, bukan bukaan terakhir
  // sebenar. "kali" ialah hari berbeza dalam penapis, bukan bilangan baris.
  const ikutPeranti = new Map<string, { akhir: Visit; hari: Set<string> }>();
  for (const r of terkini) {
    const p = ikutPeranti.get(r.uuid);
    if (p) p.hari.add(hariLawatan(r));
    else ikutPeranti.set(r.uuid, { akhir: r, hari: new Set([hariLawatan(r)]) });
  }
  const peranti = [...ikutPeranti.values()].map(({ akhir, hari }) => ({ akhir, kali: hari.size }));
  const HAD_PERANTI = 50;
  const perantiDipapar = peranti.slice(0, HAD_PERANTI);
  const masaPendek = (iso: string) =>
    new Date(iso).toLocaleString(t.lokal, {
      day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit',
    });

  const HAD_LOG = 50;
  const logDipapar = terkini.slice(0, HAD_LOG);
  const tarikhPendek = (iso: string) =>
    new Date(iso).toLocaleDateString(t.lokal, { day: 'numeric', month: 'short', year: 'numeric' });
  const masaTerkini = terkini[0] ? tarikhPendek(terkini[0].timestamp) : '-';
  const masaTerawal = terkini.length ? tarikhPendek(terkini[terkini.length - 1].timestamp) : '-';
  const zonTertinggi = topZones[0]?.[1] ?? 0;

  return (
    <PageShell tajuk="Pantau" lede={t.lede}>
      {!user && !loading ? (
        <div className="max-w-md">
          <p className="paparan text-2xl">{t.peribadiTajuk}</p>
          <p className="mt-2 leading-relaxed text-muted-foreground">{t.peribadiHuraian}</p>
          <button
            onClick={() => signInWithPopup(auth, new GoogleAuthProvider())}
            className="mt-6 inline-flex rounded-full bg-primary px-6 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik transition-colors hover:bg-primary/90"
          >
            {t.logMasuk}
          </button>
        </div>
      ) : ditolak && user ? (
        <div className="max-w-md">
          <p className="paparan text-2xl">{t.ditolakTajuk}</p>
          <p className="mt-2 leading-relaxed text-muted-foreground">{t.ditolakHuraian}</p>
          {/* Tanpa ini tiada cara untuk mengetahui UID sendiri, jadi senarai
              putih yang kosong tidak boleh diisi buat kali pertama. */}
          <p className="mt-4 break-all font-mono text-sm">{user.uid}</p>
        </div>
      ) : loading ? (
        <RangkaMuat />
      ) : error ? (
        <div className="max-w-md">
          <p className="paparan text-2xl">{t.gagalTajuk}</p>
          <p className="mt-2 leading-relaxed text-muted-foreground">{t.gagalHuraian}</p>
        </div>
      ) : (
        <>
          {/* Bilangan pengguna unik ialah fakta halaman ini; dua nombor lain
              hanyalah konteks untuknya. */}
          <div className="flex flex-col items-start gap-2">
            <p className="paparan text-2xl leading-none lg:text-3xl">{t.perantiUnik}</p>
            <p className="angka-paparan text-[22vw] leading-none sm:text-[16vw] lg:text-[9vw]">
              {perantiUnik}
            </p>
          </div>

          {/* Konteks untuk nombor hero. "Lawatan" ialah hari berbeza bagi
              setiap peranti (bukan baris); Hari ini, Baharu dan Berulang
              ialah peranti. Semuanya mengikut penapis di bawah. */}
          <dl className="mt-10 divide-y divide-border/50 border-t border-border/60 lg:flex lg:flex-wrap lg:gap-x-12 lg:divide-y-0 lg:pt-5">
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.lawatan}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{semasa.lawatan}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.hariIni}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{semasa.hariIni}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.baharu}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{semasa.baharu}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.berulang}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{semasa.berulang}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.akaunLogMasuk}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{akaunUnik}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.zonBerbeza}</dt>
              <dd className="angka-paparan text-2xl lg:mt-1">{jumlahZon}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.direkodSejak}</dt>
              <dd className="text-lg lg:mt-1">{masaTerawal}</dd>
            </div>
            <div className="flex items-baseline justify-between py-3.5 lg:block lg:py-0">
              <dt className="text-sm text-muted-foreground">{t.terakhirDilihat}</dt>
              <dd className="text-lg lg:mt-1">{masaTerkini}</dd>
            </div>
          </dl>
          <p className="mt-4 max-w-xl text-xs leading-relaxed text-muted-foreground">
            {t.notaBaharu(HAD_BACA)}
          </p>

          {/* Dua baris tab dan bukan menu jatuh: sama seperti setiap penapis
              lain dalam aplikasi. Kiraan duduk pada tab platform, jadi baris
              ini juga merupakan pecahan platform — tiada bahagian berasingan
              yang mengulang nombor yang sama. */}
          <div className="mt-12 space-y-1">
            <div className="-ml-3 flex flex-wrap items-center lg:-ml-3.5">
              {t.tempoh.map(([label, h]) => (
                <button
                  key={label}
                  onClick={() => setTempoh(h)}
                  aria-pressed={tempoh === h}
                  className="group px-3 py-2 text-sm transition-colors lg:px-3.5"
                >
                  <span className={tempoh === h ? 'font-semibold text-foreground' : 'text-muted-foreground group-hover:text-foreground'}>
                    {label}
                  </span>
                </button>
              ))}
            </div>
            <div className="-ml-3 flex flex-wrap items-center lg:-ml-3.5">
              {tabSumber.map(([nilai, label, kira]) => (
                <button
                  key={label}
                  onClick={() => { setSumber(nilai); setPlat(null); }}
                  aria-pressed={sumber === nilai}
                  className="group px-3 py-2 text-sm transition-colors lg:px-3.5"
                >
                  <span className={sumber === nilai ? 'font-semibold text-foreground' : 'text-muted-foreground group-hover:text-foreground'}>
                    {label}
                  </span>
                  <span className="ml-1.5 text-muted-foreground">{kira}</span>
                </button>
              ))}
            </div>
            <div className="-ml-3 flex flex-wrap items-center lg:-ml-3.5">
              {tabPlatform.map(([nilai, label, kira]) => (
                <button
                  key={label}
                  onClick={() => setPlat(nilai)}
                  aria-pressed={plat === nilai}
                  className="group px-3 py-2 text-sm transition-colors lg:px-3.5"
                >
                  <span className={plat === nilai ? 'font-semibold text-foreground' : 'text-muted-foreground group-hover:text-foreground'}>
                    {label}
                  </span>
                  <span className="ml-1.5 text-muted-foreground">{kira}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Satu baris bagi setiap sumber, dengan lajur yang sama seperti
              nombor di atas, supaya web dan apl boleh dibandingkan terus. */}
          <section className="mt-20 max-w-3xl">
            <h2 className="paparan text-2xl">{t.ikutSumber}</h2>
            <div className="mt-5 overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-border/60 text-left text-muted-foreground">
                    <th className="py-2.5 pr-6 font-normal">{t.lajurSumber}</th>
                    <th className="py-2.5 pr-6 text-right font-normal">{t.lajurPeranti}</th>
                    <th className="py-2.5 pr-6 text-right font-normal">{t.lawatan}</th>
                    <th className="py-2.5 pr-6 text-right font-normal">{t.hariIni}</th>
                    <th className="py-2.5 pr-6 text-right font-normal">{t.baharu}</th>
                    <th className="py-2.5 text-right font-normal">{t.berulang}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/50">
                  {pecahanSumber.map(b => (
                    <tr key={b.n}>
                      <td className="py-3 pr-6">
                        <button
                          onClick={() => { setSumber(sumber === b.n ? null : b.n); setPlat(null); }}
                          aria-pressed={sumber === b.n}
                          className={sumber === b.n ? 'font-semibold' : 'hover:underline underline-offset-4'}
                        >
                          {t.sumber[b.n]}
                        </button>
                      </td>
                      <td className="tabular py-3 pr-6 text-right">{b.peranti}</td>
                      <td className="tabular py-3 pr-6 text-right">{b.lawatan}</td>
                      <td className="tabular py-3 pr-6 text-right">{b.hariIni}</td>
                      <td className="tabular py-3 pr-6 text-right">{b.baharu}</td>
                      <td className="tabular py-3 text-right">{b.berulang}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="mt-20">
            <h2 className="paparan text-2xl">{t.peta}</h2>
            <div className="mt-5 overflow-hidden rounded-2xl">
              <VisitorMap rows={barisTapis} />
            </div>
          </section>

          <section className="mt-20 max-w-xl">
            <h2 className="paparan text-2xl">{t.ikutZon}</h2>
            <ol className="mt-5 divide-y divide-border/50 border-t border-border/50">
              {topZones.map(([zone, count], i) => (
                <li key={zone} className="relative flex items-center justify-between gap-6 py-3.5">
                  {/* Ukuran kadar sebagai garis nipis di dasar baris. Blok
                      penuh di belakang teks terbaca seperti sorotan, bukan bar. */}
                  <span aria-hidden className="pointer-events-none absolute inset-x-0 bottom-0">
                    <span
                      className="block h-px bg-primary"
                      style={{ width: zonTertinggi ? `${(count / zonTertinggi) * 100}%` : 0 }}
                    />
                  </span>
                  <span className="flex min-w-0 items-baseline gap-4">
                    <span className="angka-paparan w-5 shrink-0 text-muted-foreground">{i + 1}</span>
                    <span className="truncate">{zone || t.tiadaZon}</span>
                  </span>
                  <span className="angka-paparan shrink-0 text-xl">{count}</span>
                </li>
              ))}
            </ol>
          </section>

          <section className="mt-20 max-w-3xl">
            <div className="flex items-baseline justify-between gap-4">
              <h2 className="paparan text-2xl">{t.kaliTerakhir}</h2>
              <p className="text-sm text-muted-foreground">
                {t.nDaripadaPeranti(perantiDipapar.length, peranti.length)}
              </p>
            </div>
            <ul className="mt-5 divide-y divide-border/50 border-t border-border/50">
              {perantiDipapar.map(({ akhir, kali }) => (
                <li key={akhir.uuid} className="flex flex-col gap-1 py-3.5 sm:flex-row sm:items-baseline sm:justify-between sm:gap-6">
                  <span className="min-w-0">
                    <span className="font-mono text-sm">{akhir.uuid.slice(0, 8)}…</span>
                    <span className="ml-3 text-sm text-muted-foreground">
                      {t.sumber[akhir.sumber]} · {t.plat[platform(akhir.ua ?? '')]} · {akhir.zone || t.tiadaZon}
                      {akhir.uid ? ` · ${t.logMasukLabel}` : ''}
                    </span>
                  </span>
                  <span className="shrink-0 text-sm sm:text-right">
                    {masaPendek(akhir.timestamp)}
                    <span className="ml-3 inline-block w-20 text-muted-foreground">
                      {t.nLawatan(kali)}
                    </span>
                  </span>
                </li>
              ))}
            </ul>
          </section>

          <section className="mt-20">
            <div className="flex items-baseline justify-between gap-4">
              <h2 className="paparan text-2xl">{t.log}</h2>
              <p className="text-sm text-muted-foreground">
                {t.nDaripada(logDipapar.length, barisTapis.length)}
              </p>
            </div>

            {/* Lima lajur data hanya muat pada skrin lebar. Pada telefon jadual
                yang sama menjadi senarai berbaris, bukan skrol mendatar. */}
            <div className="mt-5 hidden overflow-x-auto lg:block">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-border/60 text-left text-muted-foreground">
                    <th className="py-2.5 pr-6 font-normal">{t.masa}</th>
                    <th className="py-2.5 pr-6 font-normal">{t.lajurSumber}</th>
                    <th className="py-2.5 pr-6 font-normal">{t.zon}</th>
                    <th className="py-2.5 pr-6 font-normal">{t.koordinat}</th>
                    <th className="py-2.5 pr-6 font-normal">UUID</th>
                    <th className="py-2.5 font-normal">{t.pelayar}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/50">
                  {logDipapar.map((r, i) => (
                    <tr key={i}>
                      <td className="whitespace-nowrap py-3 pr-6 text-muted-foreground">
                        {new Date(r.timestamp).toLocaleString(t.lokal)}
                      </td>
                      <td className="whitespace-nowrap py-3 pr-6">{t.sumber[r.sumber]}</td>
                      <td className="py-3 pr-6">{r.zone || t.tiadaZon}</td>
                      <td className="tabular py-3 pr-6 font-mono text-muted-foreground">
                        {r.lat && r.lng ? (
                          <a
                            href={`https://www.google.com/maps?q=${r.lat},${r.lng}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="underline-offset-4 transition-colors hover:text-foreground hover:underline"
                          >
                            {parseFloat(r.lat).toFixed(4)}, {parseFloat(r.lng).toFixed(4)}
                          </a>
                        ) : (
                          <span>{t.tiadaLokasi}</span>
                        )}
                      </td>
                      <td className="py-3 pr-6 font-mono text-muted-foreground">{r.uuid.slice(0, 8)}…</td>
                      <td className="py-3"><UaCell ua={r.ua ?? ''} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="mt-5 divide-y divide-border/50 border-t border-border/50 lg:hidden">
              {logDipapar.map((r, i) => (
                <div key={i} className="py-4">
                  <div className="flex items-baseline justify-between gap-4">
                    <span className="font-semibold">
                      {r.zone || t.tiadaZon}
                      <span className="ml-2 font-normal text-muted-foreground">{t.sumber[r.sumber]}</span>
                    </span>
                    <span className="shrink-0 text-sm text-muted-foreground">
                      {new Date(r.timestamp).toLocaleString(t.lokal)}
                    </span>
                  </div>
                  <div className="mt-1.5 flex flex-wrap items-baseline gap-x-4 text-sm text-muted-foreground">
                    {r.lat && r.lng ? (
                      <a
                        href={`https://www.google.com/maps?q=${r.lat},${r.lng}`}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="tabular font-mono underline-offset-4 hover:text-foreground hover:underline"
                      >
                        {parseFloat(r.lat).toFixed(4)}, {parseFloat(r.lng).toFixed(4)}
                      </a>
                    ) : (
                      <span>{t.tiadaLokasi}</span>
                    )}
                    <span className="font-mono">{r.uuid.slice(0, 8)}…</span>
                  </div>
                  <p className="mt-1 truncate font-mono text-sm text-muted-foreground">{r.ua}</p>
                </div>
              ))}
            </div>
          </section>
        </>
      )}
    </PageShell>
  );
}

/** Rangka muat mengikut susun atur sebenar: nombor hero, baris meta, peta. */
function RangkaMuat() {
  return (
    <div>
      <Skeleton className="h-8 w-40" />
      <Skeleton className="mt-4 h-[22vw] w-[24vw] sm:h-[16vw] lg:h-[9vw] lg:w-[10vw]" />
      <div className="mt-12 flex flex-wrap gap-x-12 gap-y-5 border-t border-border/60 pt-5">
        {[0, 1, 2].map(i => (
          <div key={i}>
            <Skeleton className="h-4 w-24" />
            <Skeleton className="mt-2 h-7 w-16" />
          </div>
        ))}
      </div>
      <Skeleton className="mt-16 h-8 w-40" />
      <Skeleton className="mt-5 h-[420px] w-full rounded-2xl" />
    </div>
  );
}
