"use client";

import { memo, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { motion } from "motion/react";
import { toast } from "sonner";
import { Info } from "lucide-react";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import NotisPrivasi from "@/components/NotisPrivasi";
import PeringatanHariIni from "@/components/PeringatanHariIni";
import KadIstighfar from "@/components/KadIstighfar";
import HeroLangit from "@/components/HeroLangit";
import StatusHariIni from "@/components/StatusHariIni";
import { useAkaun } from "@/components/AkaunProvider";
import { useBahasa, useTeks } from "@/components/BahasaProvider";
import { KATEGORI, kategoriPada, julatKategori, julatSemasa } from "@/lib/kategori";
import {
  CalendarDays,
  MoonStar,
  Wind,
  type LucideIcon,
} from "lucide-react";
import { palet, WARNA_WAKTU } from "@/lib/aksen";
import { formatGregorianDate, formatHijriDate, tarikhApi } from "@/utils/format";
import { HARI } from "@/lib/bahasa";
import {
  WAKTU,
  binaWaktu,
  simpanCacheWaktu,
  fetchSolat,
  parseTime,
  type Waktu,
  type WaktuSolat,
} from "@/lib/solat";
import { isManualZone } from "@/lib/zoneState";
import { RALAT_LOKASI, susulanPilihZon } from "@/lib/lokasi";
import { trackVisit } from "@/lib/track";
import { AZAN_PRAYERS, isGlobalAzanOn, isAzanEnabled, triggerAzan } from "@/lib/azan";
import { spring } from "@/lib/motion";

type Hari = "semalam" | "hariIni" | "esok";
type WaktuMengikutHari = Partial<Record<Hari, WaktuSolat>>;
/** `esok`: sasaran ialah Subuh esok (selepas Isyak); grid hari ini tidak menyerlahkan apa-apa, seperti apl. */
type Seterusnya = { label: Waktu | null; masa: Date | null; esok?: boolean };

const ms = {
  hari: { semalam: "Semalam", hariIni: "Hari ini", esok: "Esok" } as Record<Hari, string>,
  masihi: "Masihi",
  hijri: "Hijri",
  zon: "Zon",
  sekilas: 'Sekilas pandang',
  nafasIstighfar: 'Nafas Istighfar',
  kategoriWaktu: "Kategori waktu",
  diLuarWaktu: "Di luar waktu",
  bertukarDalam: "Bertukar dalam",
  tiadaFardu: "Tiada waktu fardu sedang berjalan",
  satuPertigaMalam: "Satu pertiga malam",
  menungguWaktu: "Menunggu waktu",
  berakhirDalam: "Berakhir dalam",
  hingga: "Hingga",
  qadaSolat: "Qada solat",
  belumAdaRekod: "Belum ada rekod",
  tiadaBaki: "Tiada baki tertinggal",
  solatLagi: "solat lagi untuk diqada",
  arahKiblat: "Arah kiblat",
  benarkanLokasi: "Benarkan lokasi untuk mengira",
  dariUtara: (arah: string) => `${arah} dari utara`,
  kiraanHanya: "Kiraan detik hanya berjalan untuk waktu yang belum masuk.",
  jam: "jam",
  minit: "minit",
  saat: "saat",
  pilihZonTajuk: "Pilih zon anda",
  pilihZonHurai:
    "Waktu solat berbeza mengikut zon. Benarkan akses lokasi supaya zon dikesan sendiri, atau pilih zon secara manual.",
  kesanLokasi: "Kesan lokasi saya",
  pilihZon: "Pilih zon",
  gagalTajuk: "Waktu solat tidak dapat dimuatkan",
  gagalHurai:
    "Sambungan ke pangkalan data waktu solat gagal. Semak sambungan internet anda, kemudian cuba sekali lagi.",
  cubaLagi: "Cuba lagi",
  dhuhaTajuk: "Waktu dhuha",
  dhuhaSr: "Waktu mula, waktu tamat dan tempoh bagi dhuha, serta cara ia dikira.",
  kenapaDikira: "Kenapa ia dikira",
  kenapaHurai:
    "JAKIM tidak menerbitkan waktu dhuha, jadi ia dikira daripada syuruk dan subuh menggunakan formula falak yang biasa digunakan.",
  kiraannya: "Kiraannya",
  nMinit: (n: number) => `${n} minit`,
  kaedahLain:
    "Ini satu daripada beberapa kaedah. Ada yang mengira dhuha berdasarkan ketinggian matahari di ufuk, jadi waktu yang anda lihat di tempat lain mungkin berbeza beberapa minit. Rujuk pihak berautoriti di kawasan anda jika ragu.",
};
const en: typeof ms = {
  hari: { semalam: "Yesterday", hariIni: "Today", esok: "Tomorrow" },
  masihi: "Gregorian",
  hijri: "Hijri",
  zon: "Zone",
  sekilas: 'At a glance',
  nafasIstighfar: 'Istighfar Breathing',
  kategoriWaktu: "Prayer time category",
  diLuarWaktu: "Outside prayer time",
  bertukarDalam: "Changes in",
  tiadaFardu: "No obligatory prayer time in progress",
  satuPertigaMalam: "Last third of the night",
  menungguWaktu: "Waiting for prayer times",
  berakhirDalam: "Ends in",
  hingga: "Until",
  qadaSolat: "Qada prayers",
  belumAdaRekod: "No records yet",
  tiadaBaki: "Nothing left to make up",
  solatLagi: "prayers left to make up",
  arahKiblat: "Qibla direction",
  benarkanLokasi: "Allow location access to calculate",
  dariUtara: arah => `${arah}, from north`,
  kiraanHanya: "The countdown only runs for prayer times still to come.",
  jam: "hours",
  minit: "minutes",
  saat: "seconds",
  pilihZonTajuk: "Choose your zone",
  pilihZonHurai:
    "Prayer times differ by zone. Allow location access so your zone is detected automatically, or choose a zone manually.",
  kesanLokasi: "Detect my location",
  pilihZon: "Choose zone",
  gagalTajuk: "Prayer times couldn't be loaded",
  gagalHurai:
    "We couldn't reach the prayer times database. Check your internet connection, then try again.",
  cubaLagi: "Try again",
  dhuhaTajuk: "Dhuha time",
  dhuhaSr: "When dhuha starts and ends, how long it lasts, and how it is calculated.",
  kenapaDikira: "Why it is calculated",
  kenapaHurai:
    "JAKIM doesn't publish a dhuha time, so it is calculated from syuruk and subuh using a commonly used astronomical formula.",
  kiraannya: "The calculation",
  nMinit: n => `${n} ${n === 1 ? "minute" : "minutes"}`,
  kaedahLain:
    "This is one of several methods. Some calculate dhuha from the sun's height above the horizon, so times you see elsewhere may differ by a few minutes. Check with the authorities in your area if in doubt.",
};
const TEKS = { ms, en };
const SENARAI_HARI: Hari[] = ["semalam", "hariIni", "esok"];

export default function HalamanUtama() {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();

  const [zon, setZon] = useState<string | null>(null);
  const [waktuHari, setWaktuHari] = useState<WaktuMengikutHari>({});
  const [hari, setHari] = useState<Hari>("hariIni");
  // Paling banyak satu kad yang meminta sesuatu: notis privasi didahulukan,
  // kad log masuk dalam Status hari ini menunggu sehingga ia ditutup.
  const [notisPrivasiBuka, setNotisPrivasiBuka] = useState(false);
  const [seterusnya, setSeterusnya] = useState<Seterusnya>({ label: null, masa: null });
  const [tiadaZon, setTiadaZon] = useState(false);
  const [ralat, setRalat] = useState(false);

  const [kini, setKini] = useState(() => new Date());
  // Kebanyakan skrin hanya berubah setiap minit; hanya kiraan detik perlukan
  // saat. Memisahkannya mengelakkan render semula setiap saat pada peranti
  // perlahan.
  const minit = Math.floor(kini.getTime() / 60_000);
  useEffect(() => {
    const jam = setInterval(() => setKini(new Date()), 1000);
    return () => clearInterval(jam);
  }, []);


  /* ── Azan ─────────────────────────────────────────────── */
  const terakhirDibunyikan = useRef("");
  useEffect(() => {
    const waktu = waktuHari.hariIni;
    if (!waktu) return;
    const hhmm = `${kini.getHours()}:${String(kini.getMinutes()).padStart(2, "0")}`;
    for (const solat of AZAN_PRAYERS) {
      const t = parseTime(waktu[solat as Waktu]);
      const tHHMM = `${t.getHours()}:${String(t.getMinutes()).padStart(2, "0")}`;
      const id = `${solat}-${kini.toDateString()}-${tHHMM}`;
      if (hhmm === tHHMM && terakhirDibunyikan.current !== id && isGlobalAzanOn() && isAzanEnabled(solat)) {
        terakhirDibunyikan.current = id;
        triggerAzan(solat);
      }
    }
  }, [kini, waktuHari]);

  /* ── Muat zon dan waktu ───────────────────────────────── */
  useEffect(() => {
    const kod = localStorage.getItem("msolat_zone_code");
    const nama = localStorage.getItem("msolat_zone_name");

    if (!kod || !nama) {
      mintaLokasi();
      return;
    }

    muatZon(kod, nama);
    if (isManualZone() || !navigator.geolocation) return;

    // Semak senyap sama ada pengguna kini berada dalam zon yang berbeza.
    navigator.geolocation.getCurrentPosition(
      async ({ coords }) => {
        try {
          const { latitude, longitude } = coords;
          const res = await fetch(`https://api.waktusolat.app/zones/${latitude}/${longitude}`);
          const data = await res.json();
          if (!res.ok || "error" in data) return;
          trackVisit(data.zone, { lat: latitude, lng: longitude });
          if (data.zone !== kod) await muatZon(data.zone, `${data.zone} ${data.district}`);
        } catch {
          /* senyap — zon tersimpan masih boleh digunakan */
        }
      },
      () => {},
      { enableHighAccuracy: true, timeout: 10_000 }
    );
  }, []);

  const mintaLokasi = () => {
    setTiadaZon(false);
    if (!navigator.geolocation) {
      toast.error(RALAT_LOKASI.tidakDisokong(susulanPilihZon()));
      setTiadaZon(true);
      return;
    }
    const hadMasa = setTimeout(() => setTiadaZon(true), 10_000);
    navigator.geolocation.getCurrentPosition(
      async ({ coords }) => {
        clearTimeout(hadMasa);
        try {
          const { latitude, longitude } = coords;
          const res = await fetch(`https://api.waktusolat.app/zones/${latitude}/${longitude}`);
          const data = await res.json();
          if (!res.ok || "error" in data) throw new Error();
          trackVisit(data.zone, { lat: latitude, lng: longitude });
          await muatZon(data.zone, `${data.zone} ${data.district}`);
        } catch {
          toast.error(`${RALAT_LOKASI.tiadaZon} ${susulanPilihZon()}`);
          setTiadaZon(true);
        }
      },
      () => {
        clearTimeout(hadMasa);
        toast.error(RALAT_LOKASI.tidakDibaca(susulanPilihZon()));
        setTiadaZon(true);
      },
      { enableHighAccuracy: true, timeout: 10_000 }
    );
  };

  const muatZon = async (kod: string, nama: string) => {
    try {
      setRalat(false);
      setZon(nama);
      localStorage.setItem("msolat_zone_code", kod);
      localStorage.setItem("msolat_zone_name", nama);

      const tarikh: Record<Hari, Date> = {
        semalam: new Date(Date.now() - 86_400_000),
        hariIni: new Date(),
        esok: new Date(Date.now() + 86_400_000),
      };
      const hasil = await Promise.all(
        SENARAI_HARI.map(h => fetchSolat(kod, tarikh[h]).then(d => [h, binaWaktu(d.prayerTime)] as const))
      );
      const peta = Object.fromEntries(hasil) as WaktuMengikutHari;
      setWaktuHari(peta);
      if (peta.hariIni) simpanCacheWaktu(peta.hariIni);
    } catch {
      // Tiada toast di sini: <GagalMuat /> sudah mengambil alih skrin dengan
      // penjelasan dan butang cuba lagi. Toast hanya akan menyatakan kegagalan
      // yang sama sekali lagi, kemudian hilang.
      setRalat(true);
    }
  };

  /* ── Waktu seterusnya ─────────────────────────────────── */
  useEffect(() => {
    const waktu = waktuHari.hariIni;
    if (!waktu) return;

    if (hari === "semalam" || (hari === "esok" && kini < parseTime(waktu.isyak))) {
      setSeterusnya({ label: null, masa: null });
      return;
    }

    const urutan: Waktu[] = ["subuh", "syuruk", "zohor", "asar", "maghrib", "isyak"];
    for (const nama of urutan) {
      const t = parseTime(waktu[nama]);
      if (hari === "esok") t.setDate(t.getDate() + 1);
      if (t > kini) {
        setSeterusnya({ label: nama, masa: t });
        return;
      }
    }

    // Selepas isyak — sasaran seterusnya ialah subuh esok, tetapi tab kekal
    // pada Hari ini sehingga tarikh benar-benar bertukar pada 12 tengah malam.
    const subuhEsok = parseTime(waktuHari.esok?.subuh ?? waktu.subuh);
    subuhEsok.setDate(subuhEsok.getDate() + 1);
    setSeterusnya({ label: hari === "hariIni" ? "subuh" : null, masa: subuhEsok, esok: true });
  }, [waktuHari, hari, kini]);


  const waktuDipapar = waktuHari[hari];
  const hariIni = hari === "hariIni";
  const tunjukKiraan = hariIni && !!seterusnya.label;

  // Modul menggunakan waktu hari ini, bukan hari yang sedang dilihat — ia
  // menjawab "apa yang benar sekarang", tanpa mengira tab mana yang dipilih.
  const waktuKini = waktuHari.hariIni;

  const julatSolat = waktuKini
    ? julatSemasa(waktuKini, kini, { semalam: waktuHari.semalam, esok: waktuHari.esok })
    : null;
  const julat = julatSolat ? julatKategori(julatSolat.mula, julatSolat.tamat) : null;
  const kategori = julat ? kategoriPada(julat, kini) : null;
  const kategoriTamat = kategori && julat ? julat[kategori].ke : null;

  const malam = useMemo(() => {
    if (!waktuKini || !waktuHari.esok) return null;
    const subuhIni = parseTime(waktuKini.subuh, kini);
    const selepasTengahMalam = kini < subuhIni;
    const m = parseTime(waktuKini.maghrib, kini);
    if (!selepasTengahMalam) m.setDate(m.getDate());
    const s2 = selepasTengahMalam ? subuhIni : parseTime(waktuHari.esok.subuh, new Date(kini.getTime() + 86_400_000));
    const mula = selepasTengahMalam ? new Date(m.getTime() - 86_400_000) : m;
    const jumlah = s2.getTime() - mula.getTime();
    if (jumlah <= 0) return null;
    return { mula: new Date(s2.getTime() - jumlah / 3), tamat: s2 };
  }, [waktuKini, waktuHari.esok, kini]);


  return (
    <main
      className="mx-auto flex min-h-full w-full max-w-7xl flex-col gap-4 px-5 pb-8 lg:gap-5 lg:px-10"
    >
      <NotisPrivasi onBuka={setNotisPrivasiBuka} />
      {(
        <div className="flex shrink-0 items-center justify-between gap-4">
          <div className="flex items-center rounded-full bg-muted p-1">
            {SENARAI_HARI.map(h => (
              <button
                key={h}
                onClick={() => setHari(h)}
                aria-pressed={hari === h}
                className="group relative whitespace-nowrap rounded-full px-4 py-1.5 text-sm outline-none pointer-coarse:min-h-11 transition-colors focus-visible:ring-2 focus-visible:ring-ring"
              >
                {hari === h && (
                  <motion.span
                    layoutId="pilHari"
                    className="absolute inset-0 rounded-full bg-card shadow-sm dark:bg-accent"
                    transition={spring.susunAtur}
                  />
                )}
                <span
                  className={`relative transition-colors ${
                    hari === h
                      ? "font-semibold text-foreground"
                      : "text-muted-foreground group-hover:text-foreground"
                  }`}
                >
                  {t.hari[h]}
                </span>
              </button>
            ))}
          </div>

        </div>
      )}

      {tiadaZon && !waktuDipapar ? (
        <TiadaZon onCubaLagi={mintaLokasi} />
      ) : ralat && !waktuDipapar ? (
        <GagalMuat
          onCubaLagi={() => {
            const kod = localStorage.getItem("msolat_zone_code");
            const nama = localStorage.getItem("msolat_zone_name");
            if (kod && nama) muatZon(kod, nama);
            else mintaLokasi();
          }}
        />
      ) : !waktuDipapar ? (
        <RangkaMuat hariIni={hariIni} sembunyiLogMasuk={notisPrivasiBuka} />
      ) : (
        <>
          {/* Pada skrin lebar hero duduk di dalam mangkuk lengkung, jadi
              gambar dan angkanya dibaca sebagai satu gubahan. Pada telefon
              lengkung terlalu rendah untuk itu, jadi hero jatuh ke bawahnya. */}
          {/* Susun atur bersifat editorial: hero dijajarkan kiri dan data
              sokongan duduk sebagai lajur kanan. Susunan bersimetri di
              tengah tiada ketegangan — semuanya berat yang sama. */}
          <section className="flex flex-col gap-3">
            {tunjukKiraan && seterusnya.label && seterusnya.masa ? (
              <HeroLangit
                waktu={waktuDipapar}
                seterusnya={seterusnya.label}
                masa={seterusnya.masa}
                kini={kini}
                zon={zon}
                kategori={kategori ? { nama: KATEGORI.find(k => k.id === kategori)!.title, tamat: kategoriTamat } : null}
                malam={malam}
              />
            ) : (
              // Semalam dan esok: kad langit yang sama tanpa kiraan detik —
              // fajar untuk esok, senja untuk semalam.
              <HeroLangit
                waktu={waktuDipapar}
                kini={kini}
                zon={zon}
                kategori={null}
                malam={null}
                paparan={{
                  tajuk: t.hari[hari],
                  // Hari dalam minggu + tarikh penuh: jelas hari mana yang sedang dilihat.
                  keterangan: `${HARI[bahasa][tarikhApi(waktuDipapar.gregorianDate).getDay()]}, ${formatGregorianDate(waktuDipapar.gregorianDate, bahasa)} · ${formatHijriDate(waktuDipapar.hijriDate)}`,
                  fasa: hari === 'semalam' ? 'maghrib' : 'syuruk',
                }}
              />
            )}

            {/* Tarikh Masihi dan Hijri sebagai satu baris cip padat di tengah,
                sama untuk semalam, hari ini dan esok. Zon dipaparkan pada kad
                langit hari ini dan di Tetapan. */}
            <dl className="flex flex-wrap justify-center gap-2 text-sm">
              <BarisTarikh ikon={CalendarDays} warna={5} label={t.masihi}>
                {formatGregorianDate(waktuDipapar.gregorianDate, bahasa)}
              </BarisTarikh>
              <BarisTarikh ikon={MoonStar} warna={0} label={t.hijri}>
                {formatHijriDate(waktuDipapar.hijriDate)}
              </BarisTarikh>
            </dl>
          </section>


          {/* Grid lapan waktu untuk setiap hari; hari ini juga mendapat kad lima
              waktu yang boleh ditanda di bawahnya. */}
          <RelWaktu waktu={waktuDipapar} minit={minit} seterusnya={hariIni && !seterusnya.esok ? seterusnya.label : null} hariIni={hariIni} />
          {hariIni && <StatusHariIni waktu={waktuDipapar} kini={kini} sembunyiLogMasuk={notisPrivasiBuka} />}

          {/* Kategori waktu dan satu pertiga malam kini dalam kad langit; kiblat
              dan qada dibuang dari halaman utama — kedua-duanya di bar bawah. */}

        </>
      )}

      {/* Semalam dan esok berhenti di grid waktu — Al-Quran, Nafas Istighfar
          dan peringatan hanya untuk hari ini. Bahagian ini tidak bergantung
          pada waktu solat, jadi ia dipapar sejak rangka lagi dan tidak
          dilekap semula apabila data tiba. */}
      {hariIni && (waktuDipapar || !(tiadaZon || ralat)) && (<>
        <section className="mt-10">
          <h2 className="mb-4 flex items-center gap-3">
            <span className="flex size-10 items-center justify-center rounded-2xl bg-w2-lembut text-w2">
              <Wind className="size-5" />
            </span>
            <span className="paparan text-2xl">{t.nafasIstighfar}</span>
          </h2>
          <KadIstighfar />
        </section>

        <div className="mt-10">
          <PeringatanHariIni />
        </div>
      </>)}
    </main>
  );
}

function BarisTarikh({
  ikon: Ikon,
  warna,
  label,
  children,
}: {
  ikon: LucideIcon;
  warna: number;
  label: string;
  children: React.ReactNode;
}) {
  const p = palet(warna);
  return (
    <div className="flex min-w-0 items-center gap-1.5 rounded-full bg-card py-1.5 pl-1.5 pr-3 shadow-[var(--bayang-kad)]">
      <span className={`flex size-6 shrink-0 items-center justify-center rounded-full ${p.lembut} ${p.teks}`}>
        <Ikon className="size-3.5" />
      </span>
      <dt className="sr-only">{label}</dt>
      <dd className="min-w-0 truncate font-medium">{children}</dd>
    </div>
  );
}

/* ── Rel waktu ──────────────────────────────────────────── */

const RelWaktu = memo(function RelWaktu({
  waktu,
  minit,
  seterusnya,
  hariIni,
}: {
  waktu: WaktuSolat;
  minit: number;
  seterusnya: Waktu | null;
  hariIni: boolean;
}) {
  return (
    <div className="kad shrink-0 p-2">
      {/* Kelapan-lapan waktu mesti kelihatan serentak. Menatal mendatar
          menyembunyikan separuh hari pada skrin yang paling kerap dilihat. */}
      {/* Setiap waktu ada titik warnanya sendiri (WARNA_WAKTU), dan waktu
          seterusnya diisi dengan rona lembut yang sama. Sel dipisahkan oleh
          jurang, bukan garis, jadi sorotan bulat tidak bertembung dengan
          pembahagi. */}
      <ol className="grid grid-cols-4 gap-1 lg:grid-cols-8">
        {WAKTU.map(nama => {
          const p = palet(WARNA_WAKTU[nama]);
          const akanDatang = seterusnya === nama;
          const asas = new Date(minit * 60_000);
          const berlalu = hariIni && !akanDatang && parseTime(waktu[nama], asas) < asas;
          const kandungan = (
            <>
              <span
                className={`relative flex items-center gap-1.5 text-xs ${
                  akanDatang ? `font-semibold ${p.teks}` : "text-muted-foreground"
                }`}
              >
                <span aria-hidden className={`size-2 shrink-0 rounded-full ${p.pekat} ${berlalu ? "opacity-40" : ""}`} />
                {nama[0].toUpperCase() + nama.slice(1)}
                {nama === "dhuha" && <Info className="size-3 opacity-50" />}
              </span>
              <span
                className={`tabular relative whitespace-nowrap text-sm font-semibold ${
                  akanDatang ? p.teks : berlalu ? "text-muted-foreground" : "text-foreground"
                }`}
              >
                {waktu[nama]}
              </span>
            </>
          );

          const kelas = "relative flex h-full w-full flex-col items-center gap-1.5 rounded-2xl px-1 py-3.5 sm:px-2";

          const penanda = akanDatang ? (
            <motion.span
              layoutId="waktuSeterusnya"
              className={`absolute inset-0 rounded-2xl ${p.lembut}`}
              transition={spring.susunAtur}
            />
          ) : null;

          return (
            <li key={nama} className="contents">
              {nama === "dhuha" ? (
                <Dialog>
                  <DialogTrigger className={`${kelas} cursor-pointer hover:bg-muted/60`}>
                    {penanda}
                    {kandungan}
                  </DialogTrigger>
                  <KiraanDhuha subuh={waktu.subuh} syuruk={waktu.syuruk} dhuha={waktu.dhuha} />
                </Dialog>
              ) : (
                <div className={kelas}>
                  {penanda}
                  {kandungan}
                </div>
              )}
            </li>
          );
        })}
      </ol>
    </div>
  );
});

/* ── Keadaan sokongan ───────────────────────────────────── */

function TiadaZon({ onCubaLagi }: { onCubaLagi: () => void }) {
  const t = useTeks(TEKS);
  return (
    <div className="flex flex-1 flex-col items-center justify-center gap-4 text-center">
      <h1 className="paparan text-4xl ">{t.pilihZonTajuk}</h1>
      <p className="max-w-sm text-pretty leading-relaxed text-muted-foreground">
        {t.pilihZonHurai}
      </p>
      <div className="mt-2 flex items-center gap-3">
        <button
          onClick={onCubaLagi}
          className="rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik transition-colors hover:bg-primary/90"
        >
          {t.kesanLokasi}
        </button>
        <Link
          href="/tetapan"
          className="rounded-full px-5 py-2.5 text-sm font-semibold text-foreground transition-colors hover:bg-muted"
        >
          {t.pilihZon}
        </Link>
      </div>
    </div>
  );
}

function GagalMuat({ onCubaLagi }: { onCubaLagi: () => void }) {
  const t = useTeks(TEKS);
  return (
    <div className="flex flex-1 flex-col items-center justify-center gap-4 text-center">
      <h1 className="paparan text-4xl ">{t.gagalTajuk}</h1>
      <p className="max-w-sm text-pretty leading-relaxed text-muted-foreground">
        {t.gagalHurai}
      </p>
      <button
        onClick={onCubaLagi}
        className="mt-2 rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik transition-colors hover:bg-primary/90"
      >
        {t.cubaLagi}
      </button>
    </div>
  );
}

/**
 * Mesti mencerminkan susun atur sebenar, blok demi blok: kad langit, cip
 * tarikh, grid lapan waktu dan Status hari ini. Setiap baris teks memakai
 * saiz huruf dan tinggi baris yang sama dengan kandungan sebenar, jadi
 * halaman tidak melompat apabila data tiba.
 */
function RangkaMuat({ hariIni, sembunyiLogMasuk }: { hariIni: boolean; sembunyiLogMasuk: boolean }) {
  const { user, memuat } = useAkaun();
  const adaAkaun = !!user;
  const baris = "inline-block align-middle";
  return (
    <>
      <section className="flex flex-col gap-3">
        {/* Kad langit: bentuk, bucu dan padding yang sama dengan HeroLangit. */}
        <div className="rounded-3xl bg-muted p-4 shadow-[var(--bayang-kad)] sm:p-6">
          <div className="flex items-start justify-between gap-3">
            <div className="text-[1.75rem] leading-tight sm:text-4xl">
              <Skeleton className={`${baris} h-[0.8em] w-56 rounded-lg sm:w-80`} />
            </div>
            {hariIni && adaAkaun && <Skeleton className="size-11 shrink-0 rounded-full" />}
          </div>
          <div className="mt-1 text-sm sm:text-base">
            <Skeleton className={`${baris} h-[0.85em] w-48`} />
          </div>
          {hariIni && (
            <div className="mt-3 flex gap-1.5">
              <Skeleton className="h-7 w-24 rounded-full" />
            </div>
          )}
          {/* Ufuk dan lengkung matahari pada viewBox yang sama (340 × 128). */}
          <svg
            viewBox="0 0 340 128"
            className={`mx-auto w-full max-w-xl animate-pulse overflow-visible text-accent ${hariIni ? "mt-1" : "mt-7"}`}
            aria-hidden
          >
            <line x1="12" x2="328" y1="78" y2="78" stroke="currentColor" strokeWidth="1" />
            <path d="M18 112 C 95 -20, 245 -20, 322 112" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
          </svg>
        </div>

        {/* Cip tarikh Masihi dan Hijri. */}
        <div className="flex flex-wrap justify-center gap-2 text-sm">
          {["w-32", "w-36"].map(w => (
            <div key={w} className="flex items-center gap-1.5 rounded-full bg-card py-1.5 pl-1.5 pr-3 shadow-[var(--bayang-kad)]">
              <Skeleton className="size-6 shrink-0 rounded-full" />
              <span className="font-medium">
                <Skeleton className={`${baris} h-3.5 ${w}`} />
              </span>
            </div>
          ))}
        </div>
      </section>

      {/* Grid lapan waktu: sel yang sama dengan RelWaktu. */}
      <div className="kad shrink-0 p-2">
        <div className="grid grid-cols-4 gap-1 lg:grid-cols-8">
          {Array.from({ length: 8 }, (_, i) => (
            <div key={i} className="flex flex-col items-center gap-1.5 rounded-2xl px-1 py-3.5 sm:px-2">
              <span className="text-xs">
                <Skeleton className={`${baris} h-3 w-12`} />
              </span>
              <span className="text-sm font-semibold">
                <Skeleton className={`${baris} h-3.5 w-14`} />
              </span>
            </div>
          ))}
        </div>
      </div>

      {/* Status hari ini: kad tiga baris bila log masuk, kad log masuk bila tidak. */}
      {hariIni && (adaAkaun || memuat || !sembunyiLogMasuk) && (
        <section className="mt-6">
          <div className="mb-4 flex items-center gap-3">
            <Skeleton className="size-10 rounded-2xl" />
            <span className="paparan text-2xl">
              <Skeleton className={`${baris} h-[0.8em] w-32`} />
            </span>
          </div>
          {adaAkaun || memuat ? (
            <>
              <div className="kad divide-y divide-border/50 p-5">
                <div className="pb-3.5">
                  <div className="flex items-center justify-between gap-3 text-sm">
                    <span><Skeleton className={`${baris} h-3.5 w-12`} /></span>
                    <span><Skeleton className={`${baris} h-3.5 w-7`} /></span>
                  </div>
                  <div className="mt-2 grid grid-cols-5 gap-1">
                    {Array.from({ length: 5 }, (_, i) => (
                      <Skeleton key={i} className="rounded-full border border-transparent py-1 text-[11px]">{"\u00a0"}</Skeleton>
                    ))}
                  </div>
                </div>
                <div className="py-3.5">
                  <div className="flex items-center justify-between gap-3 text-sm">
                    <span><Skeleton className={`${baris} h-3.5 w-32`} /></span>
                    <span><Skeleton className={`${baris} h-3.5 w-7`} /></span>
                  </div>
                  <div className="mt-2 flex gap-1.5">
                    {Array.from({ length: 5 }, (_, i) => (
                      <Skeleton key={i} className="h-1.5 flex-1 rounded-full" />
                    ))}
                  </div>
                </div>
                <div className="pt-3.5">
                  <div className="flex items-center justify-between gap-3 text-sm">
                    <span><Skeleton className={`${baris} h-3.5 w-16`} /></span>
                    <span><Skeleton className={`${baris} h-3.5 w-20`} /></span>
                  </div>
                  <div className="mt-2" />
                </div>
              </div>
              <span className="mt-3 inline-flex items-center text-sm">
                <span><Skeleton className={`${baris} h-3.5 w-44`} /></span>
              </span>
            </>
          ) : (
            <div className="kad p-5 text-sm">
              <Skeleton className={`${baris} h-3.5 w-full max-w-72`} />
              <div className="mt-3">
                <Skeleton className={`${baris} h-3.5 w-24`} />
              </div>
            </div>
          )}
        </section>
      )}
    </>
  );
}

/* ── Kiraan dhuha ───────────────────────────────────────── */

function KiraanDhuha({ subuh, syuruk, dhuha }: { subuh: string; syuruk: string; dhuha: string }) {
  const t = useTeks(TEKS);
  const keMinit = (t: string) => {
    const [jm, tengahHari] = t.split(" ");
    const [j, m] = jm.split(":").map(Number);
    let jam = j;
    if (tengahHari === "PM" && jam !== 12) jam += 12;
    if (tengahHari === "AM" && jam === 12) jam = 0;
    return jam * 60 + m;
  };
  const beza = keMinit(syuruk) - keMinit(subuh);
  const satuPertiga = Math.round(beza / 3);

  return (
    <DialogContent lembaran className="sm:max-w-lg">
      <DialogHeader>
        <DialogTitle className="paparan text-2xl">{t.dhuhaTajuk}</DialogTitle>
        <DialogDescription className="sr-only">
          {t.dhuhaSr}
        </DialogDescription>
      </DialogHeader>

      <div className="space-y-5 text-sm">
        <div>
          <p className="mb-2 font-semibold">{t.kenapaDikira}</p>
          <p className="leading-relaxed text-muted-foreground">
            {t.kenapaHurai}
          </p>
        </div>

        <div>
          <p className="mb-2 font-semibold">{t.kiraannya}</p>
          <p className="rounded-2xl bg-muted px-4 py-3">Dhuha = Syuruk + ⅓ × (Syuruk − Subuh)</p>
          <div className="tabular mt-2 space-y-1 font-mono text-xs text-muted-foreground">
            <p>= {syuruk} + ⅓ × ({syuruk} − {subuh})</p>
            <p>= {syuruk} + ⅓ × {t.nMinit(beza)}</p>
            <p>= {syuruk} + {t.nMinit(satuPertiga)}</p>
            <p className="pt-1 font-semibold text-foreground">= {dhuha}</p>
          </div>
        </div>

        <p className="leading-relaxed text-muted-foreground">
          {t.kaedahLain}
        </p>
      </div>
    </DialogContent>
  );
}
