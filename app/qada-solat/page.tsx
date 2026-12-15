'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { motion } from 'motion/react';
import { spring } from '@/lib/motion';
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, signOut, User } from 'firebase/auth';
import {
  doc, getDoc, setDoc, collection, getDocs, deleteDoc, onSnapshot,
} from 'firebase/firestore';
import { auth, db } from '@/firebase';
import { Skeleton } from '@/components/ui/skeleton';
import { toast } from 'sonner';
import {
  Calculator, CalendarCheck, CalendarDays, Flame, Heart, Moon,
  Sun, SunMedium, Sunrise, Sunset, Users, UserRound,
  type LucideIcon,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { palet, WARNA_WAKTU } from "@/lib/aksen";
import { isInAppBrowser } from "@/lib/utils";
import InAppBrowserBanner from '@/components/InAppBrowserBanner';
import PilihSamaran from '@/components/PilihSamaran';
import { useAkaun } from '@/components/AkaunProvider';
import {
  PRAYERS, DEFAULT, CHALLENGE_START,
  generateAlias, todayStr, monthKey, daysBetween,
  formatMalayDateTime, estimateCompletion,
  tindakanSnapshot, patutTulisSemula, lupakanSebelumCabaran, tamatSegerak, patutPasangSemula,
  muatRekodWeb, pesertaDariData, sebelumCabaranUntukLog, MS_TUNGGU_PELAYAN,
  type Prayer, type QadaCounts, type Tab,
  type Participant, type RekodQadaWeb,
} from '@/lib/qada';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { BULAN, teksSemasa } from '@/lib/bahasa';

const ms = {
  gagalMuat: 'Data qada anda tidak dapat dimuatkan. Rekod anda tidak diubah. Semak sambungan dan cuba lagi sebentar.',
  cubaLagi: 'Cuba lagi',
  gagalMuatLb: 'Jumlah bersama tidak dapat dimuatkan. Kemajuan anda tidak terjejas. Cuba lagi sebentar.',
  gagalSimpan: 'Perubahan tidak disimpan ke akaun anda. Semak sambungan, kemudian muat semula halaman untuk melihat kiraan yang tersimpan.',
  qadaDikurang: (n: number) => `${n} qada dikurangkan`,
  samaranDigunakan: 'Nama samaran ini sudah digunakan. Jana semula.',
  samaranDikemaskini: 'Nama samaran dikemaskini.',
  gagalSamaran: 'Nama samaran tidak ditukar. Semak sambungan dan cuba lagi.',
  gagalLogMasuk: 'Anda belum log masuk. Cuba lagi, atau buka halaman ini dalam pelayar seperti Chrome atau Safari.',
  tabRekod: 'Rekod',
  tabCabaran: 'Cabaran',
  jejakTajuk: 'Jejak qada anda',
  jejakHuraian: 'Simpan kiraan solat yang tertinggal, tetapkan kadar harian, dan lihat anggaran tarikh anda selesai. Sertai cabaran bulanan jika mahu ditemani.',
  logMasukGoogle: 'Log masuk dengan Google',
  rekodPeribadi: 'Rekod anda disimpan pada akaun anda sahaja.',
  tajuk: 'Qada Solat',
  bakiQada: 'Baki qada',
  tiadaBaki: 'Tiada baki tertinggal.',
  solatLagi: 'solat lagi untuk diqada',
  kadarHarian: 'Kadar harian',
  kurangKadar: 'Kurangkan kadar harian',
  tambahKadar: 'Tambah kadar harian',
  anggaranSelesai: 'Siap dalam',
  streak: 'Streak',
  hari: (() => 'hari') as (n: number) => string,
  solatTertinggal: 'Solat yang tertinggal',
  qadaHariIni: 'Qada hari ini',
  qadaHariIniNota: 'Tekan "+1" setiap kali anda selesai satu solat qada.',
  sasaranHari: (n: number, k: number) => `${n} / ${k} hari ini`,
  sasaranCapai: 'Sasaran hari ini tercapai, alhamdulillah!',
  satuSelesai: (p: string) => `Tandakan satu qada ${p} selesai`,
  kurangSatu: (p: string) => `Kurangkan satu qada ${p} hari ini`,
  baki: (n: number) => `baki ${n}`,
  bakiMengikutWaktu: 'Baki mengikut waktu',
  ubahBaki: 'Ubah baki',
  ubahBakiNota: 'Untuk menetapkan atau membetulkan jumlah solat yang perlu diqada. Untuk merekod qada yang sudah dibuat, guna "Qada hari ini" di atas.',
  siapUbah: 'Siap',
  mulaBaki: 'Mula dengan memasukkan berapa solat yang perlu diqada.',
  ketikNombor: 'Ketik nombor untuk menaip terus.',
  kurang: (p: string) => `Kurangkan ${p}`,
  tambah: (p: string) => `Tambah ${p}`,
  masukkanBaki: 'Masukkan berapa solat yang perlu diqada di atas.',
  selesaiHariIni: 'Selesai hari ini',
  editLogHariIni: 'Edit log hari ini',
  berapaQada: 'Berapa qada hari ini?',
  kurangLog: (p: string) => `Kurangkan log ${p}`,
  tambahLog: (p: string) => `Tambah log ${p}`,
  sahkan: 'Sahkan',
  batalLog: 'Batal log',
  dikemasKiniPada: 'Dikemas kini pada',
  bulanIni: 'Bulan ini',
  streakSemasa: 'Streak semasa',
  streakTerpanjang: 'Streak terpanjang',
  qadaSelesai: 'Qada selesai',
  hariAktif: 'Hari aktif',
  belumSertai: 'Belum sertai. Log qada dalam tab Rekod untuk masuk cabaran bulan ini.',
  bersamaTajuk: 'Bersama',
  bersamaNota: 'Jumlah semua peserta digabungkan, tanpa nama atau kedudukan.',
  jumlahPeserta: 'peserta',
  jumlahQadaBersama: 'qada ditunaikan bersama',
  jumlahHariBersama: 'hari aktif bersama',
  belumAdaPeserta: 'Belum ada peserta pada bulan ini. Log qada dalam tab Rekod untuk menjadi yang pertama.',
  kenapaTajuk: 'Kenapa ada cabaran ini',
  kenapa1: 'Bila kita nampak ada orang lain yang turut serta, kita pun jadi lebih bersemangat. Log sahaja, in shaa Allah mereka pun akan ikut sama.',
  kenapa2: 'Betulkan semula niat: buat kerana Allah. Streak dan jumlah bersama hanyalah pemangkin semangat, bukan matlamat.',
  caraDikira: 'Cara ia dikira',
  notaKiraan: [
    'Satu log sehari sudah memadai untuk streak. Log yang sama masih boleh diedit pada hari itu.',
    'Terlepas sehari dua? Teruskan esok untuk mula semula.',
    'Semua kiraan cabaran bermula semula setiap awal bulan.',
    'Streak terpanjang, qada selesai dan hari aktif ialah kemajuan anda sendiri. Jumlah bersama menggabungkan semua peserta, tanpa nama.',
  ],
  namaSamaran: 'Nama samaran',
  namaSamaranHuraian: 'Nama sebenar anda tidak pernah dipaparkan. Ketik nama samaran di atas untuk menukarnya bila-bila masa.',
  janaNamaLain: 'Jana nama lain',
  guna: 'Guna',
  logKeluar: 'Log keluar',
};
const en: typeof ms = {
  gagalMuat: "Your qada data couldn't be loaded. Your records weren't changed. Check your connection and try again in a moment.",
  cubaLagi: 'Try again',
  gagalMuatLb: "Group totals couldn't be loaded. Your own progress isn't affected. Try again in a moment.",
  gagalSimpan: "Your change wasn't saved to your account. Check your connection, then reload the page to see your saved count.",
  qadaDikurang: n => `${n} qada cleared`,
  samaranDigunakan: 'This nickname is already taken. Try another.',
  samaranDikemaskini: 'Nickname updated.',
  gagalSamaran: "Your nickname wasn't changed. Check your connection and try again.",
  gagalLogMasuk: "You're not signed in. Try again, or open this page in a browser like Chrome or Safari.",
  tabRekod: 'Record',
  tabCabaran: 'Challenge',
  jejakTajuk: 'Track your qada',
  jejakHuraian: 'Keep count of missed prayers, set a daily pace, and see when you’re likely to finish. Join the monthly challenge if you’d like some company.',
  logMasukGoogle: 'Sign in with Google',
  rekodPeribadi: 'Your record is saved to your account only.',
  tajuk: 'Qada Prayers',
  bakiQada: 'Qada remaining',
  tiadaBaki: 'Nothing left to make up.',
  solatLagi: 'prayers left to make up',
  kadarHarian: 'Daily pace',
  kurangKadar: 'Decrease daily pace',
  tambahKadar: 'Increase daily pace',
  anggaranSelesai: 'Done in',
  streak: 'Streak',
  hari: n => (n === 1 ? 'day' : 'days'),
  solatTertinggal: 'Missed prayers',
  qadaHariIni: "Today's qada",
  qadaHariIniNota: 'Tap "+1" each time you finish one qada prayer.',
  sasaranHari: (n, k) => `${n} / ${k} today`,
  sasaranCapai: "Today's target reached, alhamdulillah!",
  satuSelesai: p => `Mark one ${p} qada done`,
  kurangSatu: p => `Remove one ${p} qada from today`,
  baki: n => `${n} left`,
  bakiMengikutWaktu: 'Balance by prayer',
  ubahBaki: 'Edit balance',
  ubahBakiNota: 'To set or correct how many prayers you need to make up. To record qada you have done, use "Today\'s qada" above.',
  siapUbah: 'Done',
  mulaBaki: 'Start by entering how many prayers you need to make up.',
  ketikNombor: 'Tap a number to type it in directly.',
  kurang: p => `Decrease ${p}`,
  tambah: p => `Increase ${p}`,
  masukkanBaki: 'Enter how many prayers you need to make up above.',
  selesaiHariIni: 'Done for today',
  editLogHariIni: "Edit today's log",
  berapaQada: 'How many qada today?',
  kurangLog: p => `Decrease ${p} log`,
  tambahLog: p => `Increase ${p} log`,
  sahkan: 'Confirm',
  batalLog: 'Undo log',
  dikemasKiniPada: 'Updated',
  bulanIni: 'This month',
  streakSemasa: 'Current streak',
  streakTerpanjang: 'Longest streak',
  qadaSelesai: 'Qada done',
  hariAktif: 'Active days',
  belumSertai: "You haven't joined yet. Log your qada in the Record tab to enter this month's challenge.",
  bersamaTajuk: 'Together',
  bersamaNota: "Everyone's totals combined, with no names or rankings.",
  jumlahPeserta: 'taking part',
  jumlahQadaBersama: 'qada made up together',
  jumlahHariBersama: 'active days together',
  belumAdaPeserta: 'No one has joined this month yet. Log a qada in the Record tab to be the first.',
  kenapaTajuk: 'Why this challenge',
  kenapa1: 'When we see others taking part, we feel more motivated too. Just log, in shaa Allah, they will follow along.',
  kenapa2: 'Renew your intention: do it for Allah. Streaks and group totals are only there to spur you on, not the goal itself.',
  caraDikira: 'How it’s counted',
  notaKiraan: [
    'One log a day is enough for your streak. You can still edit that log on the same day.',
    'Missed a day or two? Pick it up tomorrow to start again.',
    'All challenge counts start over at the beginning of each month.',
    'Longest streak, qada done and active days are your own progress. Group totals add up everyone taking part, without names.',
  ],
  namaSamaran: 'Nickname',
  namaSamaranHuraian: 'Your real name is never shown. Tap your nickname above to change it anytime.',
  janaNamaLain: 'Generate another name',
  guna: 'Use',
  logKeluar: 'Sign out',
};
const TEKS = { ms, en };

// ─── Warna & ikon ────────────────────────────────────────────────────────────

const IKON_WAKTU: Record<Prayer, LucideIcon> = {
  subuh: Sunrise, zohor: Sun, asar: SunMedium, maghrib: Sunset, isyak: Moon,
};

/** Cip ikon berwarna bagi setiap waktu — warna dikongsi dengan halaman lain. */
function CipWaktu({ prayer, kecil }: { prayer: Prayer; kecil?: boolean }) {
  const p = palet(WARNA_WAKTU[prayer]);
  const Ikon = IKON_WAKTU[prayer];
  return (
    <span className={cn('flex shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks, kecil ? 'size-9' : 'size-10')}>
      <Ikon className={kecil ? 'size-4' : 'size-5'} strokeWidth={2} />
    </span>
  );
}

/** Cip ikon untuk tajuk bahagian. */
function CipIkon({ ikon: Ikon, w }: { ikon: LucideIcon; w: number }) {
  const p = palet(w);
  return (
    <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
      <Ikon className="size-5" strokeWidth={2} />
    </span>
  );
}


const btnBulat = 'sentuh flex size-9 items-center justify-center rounded-full text-lg transition-colors disabled:opacity-25';
const btnSekunder = 'rounded-full bg-muted px-6 py-2.5 text-sm font-medium transition-colors hover:bg-muted/70 pointer-coarse:min-h-11';

// ─── Types ───────────────────────────────────────────────────────────────────

/** Snapshot `qada/counts`: `data` null = tiada dokumen (menurut pelayan). */
type SnapRekod = { data: Record<string, unknown> | null; dariCache: boolean };
/** Snapshot dokumen peserta bulan ini: `peserta` null = belum menyertai. */
type SnapPeserta = { peserta: Participant | null };

export default function QadaSolatPage() {
  const [user, setUser] = useState<User | null>(null);
  const [alias, setAlias] = useState('');
  // Nama samaran yang dijana di sini juga dikongsi dengan butang akaun di kepala.
  const { tukarAlias } = useAkaun();
  const [showAliasDialog, setShowAliasDialog] = useState(false);

  // Rekod state
  const [counts, setCounts] = useState<QadaCounts>(DEFAULT);
  const [dailyRate, setDailyRate] = useState(1);
  const [initialTotal, setInitialTotal] = useState(0);
  const [streak, setStreak] = useState(0);
  const [lastLogDate, setLastLogDate] = useState('');
  const [preLogCounts, setPreLogCounts] = useState<QadaCounts | null>(null);
  const [preChallenge, setPreChallenge] = useState<Participant | null | undefined>(undefined);
  const [todayLog, setTodayLog] = useState<QadaCounts>(DEFAULT);
  const [lastUpdatedPrayer, setLastUpdatedPrayer] = useState<string | null>(null);
  const [lastUpdatedAt, setLastUpdatedAt] = useState('');
  const [loading, setLoading] = useState(true);
  /** Muat gagal: "Cuba lagi" dipaparkan, tanpa baki atau kawalan (seperti aplikasi). */
  const [gagal, setGagal] = useState(false);
  /**
   * Pendengar baru dipasang semula (tengah malam, Cuba lagi) dan pelayan belum menjawab:
   * data kekal dipaparkan tetapi kawalan dimatikan (`memuat` aplikasi).
   */
  const [memuat, setMemuat] = useState(false);
  const memuatRef = useRef(false);
  const aturMemuat = useCallback((v: boolean) => {
    memuatRef.current = v;
    setMemuat(v);
  }, []);
  const [saving, setSaving] = useState(false);
  const [editingPrayer, setEditingPrayer] = useState<Prayer | null>(null);
  const [editValue, setEditValue] = useState('');
  /** Senarai baki boleh diubah hanya selepas butang "Ubah baki" ditekan. */
  const [ubahBaki, setUbahBaki] = useState(false);

  // Tab
  const [tab, setTab] = useState<Tab>('rekod');

  // Cabaran state
  const [myChallenge, setMyChallenge] = useState<Participant | null>(null);
  const [leaderboard, setLeaderboard] = useState<Participant[]>([]);
  const [lbMonth, setLbMonth] = useState(() => {
    const mk = monthKey();
    const [y, m] = mk.split('-').map(Number);
    if (y < CHALLENGE_START.year || (y === CHALLENGE_START.year && m < CHALLENGE_START.month)) {
      return `${CHALLENGE_START.year}-${String(CHALLENGE_START.month).padStart(2, '0')}`;
    }
    return mk;
  });
  const [loadingLb, setLoadingLb] = useState(false);

  const [inAppBrowser, setInAppBrowser] = useState(false);
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();

  useEffect(() => {
    setInAppBrowser(isInAppBrowser());
  }, []);

  // ─── Segerak langsung ──────────────────────────────────────────────────────
  // Selagi halaman terbuka dan pengguna log masuk, pendengar onSnapshot pada
  // `qada/counts` dan dokumen peserta bulan ini membawa perubahan dari peranti lain
  // (aplikasi, tab lain) dalam satu dua saat. Snapshot digunakan seperti muat; ia
  // dipegang semasa simpanan atau menaip baki, dan gema tulisan sendiri diabaikan.
  // Sama dengan StorQada (iOS) dan QadaViewModel (Android).

  /** uid yang samarannya sudah sedia: pendengar dipasang untuknya. */
  const [uidSedia, setUidSedia] = useState<string | null>(null);
  /** Tarikh ketika pendengar dipasang; hari baharu memasangnya semula. */
  const [hariKini, setHariKini] = useState(todayStr);
  /** Bilangan tulisan yang sedang berjalan. */
  const menulisRef = useRef(0);
  /** Baki sedang ditaip: snapshot rekod dipegang. */
  const menaipRef = useRef(false);
  const rekodTertundaRef = useRef<SnapRekod | null>(null);
  const pesertaTertundaRef = useRef<SnapPeserta | null>(null);
  const terapkanRekodRef = useRef<(s: SnapRekod, bolehTulisSemula?: boolean) => RekodQadaWeb | null>(() => null);
  const terapkanPesertaRef = useRef<(s: SnapPeserta) => void>(() => {});
  /** Dokumen mentah yang streaknya sudah ditulis semula sebagai 0 (sekali sahaja). */
  const tulisSemulaUntukRef = useRef<string | null>(null);
  /** Log hari ini yang terakhir digunakan, untuk mengesan perubahan dari peranti lain. */
  const logKiniRef = useRef<{ lastLogDate: string; todayLog: QadaCounts }>({ lastLogDate: '', todayLog: DEFAULT });
  /** `qada/counts` sudah dimuat untuk pengguna ini. */
  const dimuatRef = useRef(false);
  /** uid yang keadaan di atas (dimuatRef, tulisSemulaUntukRef, bulanCabaranRef) miliknya. */
  const uidDimuatRef = useRef<string | null>(null);
  /** Bulan yang dokumen pesertanya sudah dibaca ke `myChallenge` (null = belum diketahui). */
  const bulanCabaranRef = useRef<string | null>(null);
  /** Dinaikkan oleh "Cuba lagi": pendengar dipasang semula. */
  const [cuba, setCuba] = useState(0);

  /** Gunakan snapshot yang dipegang, jika tiada simpanan atau taipan lagi. */
  const lepasTertunda = useCallback(() => {
    if (menulisRef.current > 0) return;
    const r = rekodTertundaRef.current;
    if (!menaipRef.current && r) {
      rekodTertundaRef.current = null;
      terapkanRekodRef.current(r);
    }
    const p = pesertaTertundaRef.current;
    if (p) {
      pesertaTertundaRef.current = null;
      terapkanPesertaRef.current(p);
    }
  }, []);

  /** Satu tulisan; snapshot yang tiba semasa itu dipegang dan digunakan selepasnya. */
  const menulis = useCallback(async <T,>(kerja: () => Promise<T>): Promise<T> => {
    menulisRef.current += 1;
    try {
      return await kerja();
    } finally {
      menulisRef.current -= 1;
      if (menulisRef.current === 0) lepasTertunda();
    }
  }, [lepasTertunda]);

  useEffect(() => {
    menaipRef.current = editingPrayer !== null;
    if (editingPrayer === null) lepasTertunda();
  }, [editingPrayer, lepasTertunda]);

  useEffect(() => {
    logKiniRef.current = { lastLogDate, todayLog };
  }, [lastLogDate, todayLog]);

  // ─── Auth ─────────────────────────────────────────────────────────────────

  /** Pastikan samaran [u] (cipta jika tiada), kemudian pasang pendengar untuknya. */
  const sediakan = useCallback(async (u: User) => {
    setGagal(false);
    setLoading(true);
    // Pengguna lain: pendengar uid lama ditanggalkan serta-merta.
    setUidSedia(prev => (prev === u.uid ? prev : null));
    try {
      const userDocRef = doc(db, 'users', u.uid);
      const userDoc = await getDoc(userDocRef);
      let loadedAlias = '';
      if (userDoc.exists() && userDoc.data().alias) {
        loadedAlias = userDoc.data().alias;
      } else {
        for (let i = 0; i < 20; i++) {
          const candidate = generateAlias();
          const taken = await getDoc(doc(db, 'aliases', candidate));
          if (!taken.exists()) { loadedAlias = candidate; break; }
        }
        if (!loadedAlias) loadedAlias = generateAlias();
        await setDoc(userDocRef, { alias: loadedAlias }, { merge: true });
        await setDoc(doc(db, 'aliases', loadedAlias), { uid: u.uid });
      }
      if (auth.currentUser?.uid !== u.uid) return;
      setAlias(loadedAlias);
      tukarAlias(loadedAlias);
      // Rekod dan cabaran dimuat oleh pendengar di bawah (rangka kekal sehingga itu).
      setHariKini(todayStr());
      setUidSedia(u.uid);
    } catch (err) {
      if (auth.currentUser?.uid !== u.uid) return;
      // "Cuba lagi" tanpa kawalan: baki sebenar tidak pernah ditimpa dengan sifar.
      toast.error(teksSemasa(TEKS).gagalMuat);
      console.error(err);
      setGagal(true);
    }
  }, [tukarAlias]);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (u) => {
      setUser(u);
      if (u) {
        await sediakan(u);
      } else {
        setUidSedia(null);
        setGagal(false);
        aturMemuat(false);
        dimuatRef.current = false;
        uidDimuatRef.current = null;
        bulanCabaranRef.current = null;
        tulisSemulaUntukRef.current = null;
        setCounts(DEFAULT);
        setDailyRate(1);
        setInitialTotal(0);
        setStreak(0);
        setLastLogDate('');
        setLastUpdatedPrayer(null);
        setLastUpdatedAt('');
        setTodayLog(DEFAULT);
        setPreLogCounts(null);
        setPreChallenge(undefined);
        setAlias('');
        setMyChallenge(null);
        setLoading(false);
      }
    });
    return unsub;
  }, [sediakan, aturMemuat]); // kedua-duanya stabil; kesan ini tetap berjalan sekali

  /** "Cuba lagi": ulang langkah yang gagal (samaran, atau pasang pendengar). */
  const cubaLagi = () => {
    const u = auth.currentUser;
    if (!u) return;
    if (uidSedia !== u.uid) {
      void sediakan(u);
      return;
    }
    setGagal(false);
    setLoading(true);
    aturMemuat(true);
    setCuba(c => c + 1);
  };

  // ─── Pendengar rekod dan peserta ────────────────────────────────────────────

  useEffect(() => {
    if (!uidSedia) return;
    const uid = uidSedia;
    const hariPasang = hariKini;
    const mk = monthKey();
    // uid bertukar (walaupun tanpa log keluar di antaranya): keadaan uid lama tidak dibawa.
    if (uidDimuatRef.current !== uid) {
      uidDimuatRef.current = uid;
      dimuatRef.current = false;
      tulisSemulaUntukRef.current = null;
      bulanCabaranRef.current = null;
    }
    const refRekod = doc(db, 'users', uid, 'qada', 'counts');
    /** Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang. */
    let rekodSegerak = false;
    let pesertaSegerak = false;
    /** Cache sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab. */
    let sandaranRekod: SnapRekod | null = null;
    let sandaranPeserta: SnapPeserta | null = null;

    /** Kedua-dua dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula. */
    const semak = () => {
      if (!rekodSegerak || !pesertaSegerak) return;
      aturMemuat(false);
      if (dimuatRef.current) setLoading(false);
    };

    /** Seperti muat: streak mati ditetapkan semula, log hari ini dibuang jika bukan hari ini. */
    const terapkanRekod = (s: SnapRekod, bolehTulisSemula = true): RekodQadaWeb => {
      const today = todayStr();
      const { rekod: r, tulisSemula } = muatRekodWeb(s.data, today);
      // Log hari ini sudah tiada, atau diubah di peranti lain: keadaan pra-log lapuk.
      if (lupakanSebelumCabaran(logKiniRef.current, r, today)) setPreChallenge(undefined);
      logKiniRef.current = { lastLogDate: r.lastLogDate, todayLog: r.todayLog };
      setCounts(r.counts);
      setDailyRate(r.dailyRate);
      setInitialTotal(r.initialTotal);
      setStreak(r.streak);
      setLastLogDate(r.lastLogDate);
      setLastUpdatedPrayer(r.lastUpdatedPrayer);
      setLastUpdatedAt(r.lastUpdatedAt);
      setTodayLog(r.todayLog);
      setPreLogCounts(r.preLogCounts);
      dimuatRef.current = true;
      setGagal(false);
      const data = s.data;
      if (bolehTulisSemula && data && menulisRef.current === 0) {
        const kunci = JSON.stringify(data);
        if (patutTulisSemula(tulisSemula, s.dariCache, kunci, tulisSemulaUntukRef.current)) {
          tulisSemulaUntukRef.current = kunci;
          void menulis(async () => {
            rekodTertundaRef.current = null;
            try {
              await setDoc(refRekod, {
                ...{ ...DEFAULT, ...(data as QadaCounts) },
                dailyRate: data.dailyRate ?? 1,
                initialTotal: data.initialTotal ?? 0,
                streak: 0,
                lastLogDate: r.lastLogDate,
                lastUpdatedPrayer: data.lastUpdatedPrayer ?? null,
                lastUpdatedAt: data.lastUpdatedAt ?? '',
              });
            } catch (err) {
              toast.error(teksSemasa(TEKS).gagalSimpan);
              console.error(err);
            }
          });
        }
      }
      return r;
    };
    const terapkanPeserta = (s: SnapPeserta) => {
      setMyChallenge(s.peserta);
      bulanCabaranRef.current = mk;
    };
    terapkanRekodRef.current = terapkanRekod;
    terapkanPesertaRef.current = terapkanPeserta;

    /**
     * Pendengar gagal (pendengar Firestore tamat selepas ralat): tanggalkan kedua-duanya
     * dan tunjukkan "Cuba lagi", tanpa baki atau kawalan, kerana rekod dalam ingatan
     * mungkin lapuk. Satu toast sahaja walaupun kedua-dua pendengar gagal.
     */
    let berhenti = false;
    const gagalDengar = (err: unknown) => {
      console.error(err);
      if (berhenti) return;
      berhenti = true;
      unsubRekod();
      unsubPeserta();
      clearTimeout(tamat);
      clearInterval(detik);
      rekodTertundaRef.current = null;
      pesertaTertundaRef.current = null;
      dimuatRef.current = false;
      aturMemuat(false);
      setGagal(true);
      toast.error(teksSemasa(TEKS).gagalMuat);
    };

    const unsubRekod = onSnapshot(refRekod, { includeMetadataChanges: true }, snap => {
      if (berhenti) return;
      const s: SnapRekod = { data: snap.exists() ? snap.data() : null, dariCache: snap.metadata.fromCache };
      switch (tindakanSnapshot({
        wujud: snap.exists(), tulisanTempatan: snap.metadata.hasPendingWrites, dariCache: s.dariCache,
        cacheDiterima: rekodSegerak, menyimpan: menulisRef.current > 0, menaip: menaipRef.current,
      })) {
        case 'sandaran': sandaranRekod = s; break;
        case 'tahan': rekodTertundaRef.current = s; break;
        case 'guna': terapkanRekod(s); break;
      }
      if (!s.dariCache && !rekodSegerak) {
        rekodSegerak = true;
        sandaranRekod = null;
      }
      semak();
    }, gagalDengar);

    const unsubPeserta = onSnapshot(doc(db, 'challenge', mk, 'participants', uid), { includeMetadataChanges: true }, snap => {
      if (berhenti) return;
      const s: SnapPeserta = { peserta: snap.exists() ? pesertaDariData(uid, snap.data()) : null };
      const dariCache = snap.metadata.fromCache;
      switch (tindakanSnapshot({
        wujud: snap.exists(), tulisanTempatan: snap.metadata.hasPendingWrites, dariCache,
        cacheDiterima: pesertaSegerak, menyimpan: menulisRef.current > 0, menaip: false,
      })) {
        case 'sandaran': sandaranPeserta = s; break;
        case 'tahan': pesertaTertundaRef.current = s; break;
        case 'guna': terapkanPeserta(s); break;
      }
      if (!dariCache && !pesertaSegerak) {
        pesertaSegerak = true;
        sandaranPeserta = null;
      }
      semak();
    }, gagalDengar);

    // Pelayan tidak menjawab (luar talian): guna cache, seperti bacaan sekali yang jatuh ke cache.
    const tamat = setTimeout(() => {
      if (berhenti) return;
      if (!rekodSegerak) {
        const hasil = tamatSegerak(sandaranRekod !== null, dimuatRef.current);
        if (hasil === 'gunaSandaran') {
          rekodSegerak = true;
          if (sandaranRekod) {
            if (menulisRef.current > 0 || menaipRef.current) rekodTertundaRef.current = sandaranRekod;
            else terapkanRekod(sandaranRekod);
          }
        } else if (hasil === 'gagal') {
          // "Cuba lagi"; pendengar terus menunggu: bila pelayan menjawab, data dipaparkan.
          rekodSegerak = true;
          setGagal(true);
          toast.error(teksSemasa(TEKS).gagalMuat);
        }
        // 'tunggu': tiada cache untuk disahkan, kawalan kekal dimatikan sehingga pelayan menjawab.
        sandaranRekod = null;
      }
      if (!pesertaSegerak) {
        pesertaSegerak = true;
        if (sandaranPeserta) {
          if (menulisRef.current > 0) pesertaTertundaRef.current = sandaranPeserta;
          else terapkanPeserta(sandaranPeserta);
        }
        sandaranPeserta = null;
      }
      semak();
    }, MS_TUNGGU_PELAYAN);

    // Hari baharu semasa halaman terbuka: pasang semula untuk tarikh (dan bulan) baharu.
    const detik = setInterval(() => {
      const hariIni = todayStr();
      if (patutPasangSemula(hariPasang, hariIni, menulisRef.current > 0, menaipRef.current)) {
        // Kawalan dimatikan sehingga pelayan menjawab untuk tarikh baharu (seperti aplikasi).
        aturMemuat(true);
        setHariKini(hariIni);
      }
    }, 60_000);

    return () => {
      unsubRekod();
      unsubPeserta();
      clearTimeout(tamat);
      clearInterval(detik);
      rekodTertundaRef.current = null;
      pesertaTertundaRef.current = null;
    };
  }, [uidSedia, hariKini, cuba, menulis, aturMemuat]);

  // ─── Leaderboard load ─────────────────────────────────────────────────────

  useEffect(() => {
    if (!user) return;
    loadLeaderboard();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab, lbMonth, user]);

  const loadLeaderboard = async () => {
    setLoadingLb(true);
    try {
      const snap = await getDocs(collection(db, 'challenge', lbMonth, 'participants'));
      const data = snap.docs
        .map(d => ({ uid: d.id, ...d.data() } as Participant))
        .filter(p => p.activeDays > 0);
      setLeaderboard(data);
    } catch {
      toast.error(t.gagalMuatLb);
    } finally {
      setLoadingLb(false);
    }
  };

  // ─── Save helpers ─────────────────────────────────────────────────────────

  const saveQada = async (
    nextCounts: QadaCounts, nextRate: number, nextInitial: number,
    nextStreak: number, nextLastLog: string,
    updatedPrayer?: string, updatedAt?: string,
    nextTodayLog?: QadaCounts,
    nextPreLogCounts?: QadaCounts | null,
  ) => {
    if (!user) return;
    const uid = user.uid;
    await menulis(async () => {
      // Tulisan penuh ini menggantikan snapshot rekod yang dipegang sebelum ini.
      rekodTertundaRef.current = null;
      try {
        await setDoc(doc(db, 'users', uid, 'qada', 'counts'), {
          ...nextCounts,
          dailyRate: nextRate,
          initialTotal: nextInitial,
          streak: nextStreak,
          lastLogDate: nextLastLog,
          lastUpdatedPrayer: updatedPrayer ?? lastUpdatedPrayer,
          lastUpdatedAt: updatedAt ?? lastUpdatedAt,
          todayLog: nextTodayLog ?? todayLog,
          preLogCounts: nextPreLogCounts !== undefined ? nextPreLogCounts : preLogCounts,
        });
      } catch {
        toast.error(t.gagalSimpan);
      }
    });
  };

  const updateChallengeOnLog = async (totalQadaLogged: number, nextCounts: QadaCounts, nextInitial: number) => {
    if (!user || !alias) return;
    const mk = monthKey();
    const today = todayStr();
    const partRef = doc(db, 'challenge', mk, 'participants', user.uid);

    try {
      const snap = await getDoc(partRef);
      const existing = snap.exists() ? (snap.data() as Participant) : null;

      const lastLog = existing?.lastLogDate ?? '';
      const isNewMonth = !!lastLog && !lastLog.startsWith(mk);
      const sameDay = lastLog === today;

      let newStreak = isNewMonth ? 0 : (existing?.streak ?? 0);
      let newActiveDays = isNewMonth ? 0 : (existing?.activeDays ?? 0);
      let newTotalQada = isNewMonth ? 0 : (existing?.totalQada ?? 0);
      let newLongestStreak = isNewMonth ? 0 : (existing?.longestStreak ?? 0);

      if (!sameDay) {
        const diff = lastLog && !isNewMonth ? daysBetween(lastLog, today) : 999;
        newStreak = diff <= 2 ? newStreak + 1 : 1;
        newActiveDays += 1;
        newLongestStreak = Math.max(newLongestStreak, newStreak);
      }

      newTotalQada += totalQadaLogged;

      const totalRemaining = PRAYERS.reduce((sum, p) => sum + nextCounts[p], 0);
      const qadaDone = nextInitial > 0 && totalRemaining === 0;

      const updated: Participant = {
        uid: user.uid,
        alias,
        streak: newStreak,
        longestStreak: newLongestStreak,
        activeDays: newActiveDays,
        totalQada: newTotalQada,
        lastLogDate: today,
        qadaDone,
      };

      // Tulisan ini menggantikan snapshot peserta yang dipegang sebelum ini.
      pesertaTertundaRef.current = null;
      await setDoc(partRef, updated);
      setMyChallenge(updated);
      bulanCabaranRef.current = mk;
    } catch (err) {
      console.error('Challenge update error:', err);
    }
  };

  // ─── Rekod actions ────────────────────────────────────────────────────────

  /**
   * Asas suntingan baki. Snapshot rekod yang dipegang semasa menaip digunakan dahulu,
   * supaya suntingan dibina di atas perubahan peranti lain dan tidak menimpanya
   * (seperti aplikasi).
   */
  const asasSuntingan = (): RekodQadaWeb => {
    const r = rekodTertundaRef.current;
    if (r && menulisRef.current === 0) {
      rekodTertundaRef.current = null;
      const h = terapkanRekodRef.current(r, false);
      if (h) return h;
    }
    return { counts, dailyRate, initialTotal, streak, lastLogDate, lastUpdatedPrayer, lastUpdatedAt, todayLog, preLogCounts };
  };

  const updateCount = async (prayer: Prayer, delta: number) => {
    if (memuatRef.current) return;
    const a = asasSuntingan();
    const next = { ...a.counts, [prayer]: Math.max(0, a.counts[prayer] + delta) };
    const now = new Date().toISOString();
    setCounts(next);
    setLastUpdatedPrayer(prayer);
    setLastUpdatedAt(now);
    await saveQada(next, a.dailyRate, a.initialTotal, a.streak, a.lastLogDate, prayer, now, a.todayLog, a.preLogCounts);
  };

  const commitPrayerEdit = async (prayer: Prayer) => {
    // Pelayan belum menjawab selepas pasang semula: tiada tulisan (seperti aplikasi).
    if (memuatRef.current) { setEditingPrayer(null); return; }
    const val = Math.max(0, parseInt(editValue) || 0);
    const a = asasSuntingan();
    const next = { ...a.counts, [prayer]: val };
    const now = new Date().toISOString();
    setCounts(next);
    setEditingPrayer(null);
    setLastUpdatedPrayer(prayer);
    setLastUpdatedAt(now);
    await saveQada(next, a.dailyRate, a.initialTotal, a.streak, a.lastLogDate, prayer, now, a.todayLog, a.preLogCounts);
  };

  const updateRate = async (delta: number) => {
    if (memuatRef.current) return;
    const next = Math.max(1, dailyRate + delta);
    setDailyRate(next);
    await saveQada(counts, next, initialTotal, streak, lastLogDate);
  };

  const today = todayStr();
  const total = PRAYERS.reduce((sum, p) => sum + counts[p], 0);
  const doneToday = lastLogDate === today;

  const confirmLog = async (logInputs: QadaCounts) => {
    if (saving || memuatRef.current) return;
    setSaving(true);
    await menulis(async () => {
      const alreadyLoggedToday = lastLogDate === today;
      const startCounts = alreadyLoggedToday
        ? PRAYERS.reduce((acc, p) => ({ ...acc, [p]: counts[p] + todayLog[p] }), {} as QadaCounts)
        : counts;
      const nextCounts = { ...startCounts };
      let totalSubtracted = 0;
      for (const prayer of PRAYERS) {
        const sub = Math.min(logInputs[prayer], startCounts[prayer]);
        nextCounts[prayer] = startCounts[prayer] - sub;
        totalSubtracted += sub;
      }
      const newTodayLog = { ...logInputs } as QadaCounts;
      const prevTodayTotal = PRAYERS.reduce((s, p) => s + todayLog[p], 0);
      const challengeDelta = alreadyLoggedToday ? totalSubtracted - prevTodayTotal : totalSubtracted;
      const shouldLog = !alreadyLoggedToday && (totalSubtracted > 0 || total === 0);
      const diff = lastLogDate ? daysBetween(lastLogDate, today) : 999;
      const sameMonth = lastLogDate.startsWith(monthKey());
      const newStreak = shouldLog
        ? (sameMonth && diff <= 2 ? streak + 1 : 1)
        : streak;
      const nextLastLog = shouldLog ? today : lastLogDate;
      if (!alreadyLoggedToday) {
        setPreLogCounts(counts);
        // Hanya jika dokumen peserta bulan ini sudah dibaca: selepas pertukaran bulan,
        // `myChallenge` mungkin masih dokumen bulan lepas (seperti aplikasi).
        setPreChallenge(sebelumCabaranUntukLog(bulanCabaranRef.current, monthKey(), myChallenge));
      }
      const now = new Date().toISOString();
      const loggedPrayers = PRAYERS.filter(p => logInputs[p] > 0);
      const loggedPrayer = loggedPrayers.length > 0 ? loggedPrayers.join(', ') : null;
      setTodayLog(newTodayLog);
      setCounts(nextCounts);
      setStreak(newStreak);
      setLastLogDate(nextLastLog);
      if (loggedPrayer) {
        setLastUpdatedPrayer(loggedPrayer);
        setLastUpdatedAt(now);
      }
      await saveQada(nextCounts, dailyRate, initialTotal, newStreak, nextLastLog, loggedPrayer ?? undefined, loggedPrayer ? now : undefined, newTodayLog, !alreadyLoggedToday ? counts : undefined);
      if (shouldLog || alreadyLoggedToday) {
        await updateChallengeOnLog(challengeDelta, nextCounts, initialTotal);
        if (totalSubtracted > 0) toast.success(t.qadaDikurang(totalSubtracted));
      }
    });
    setSaving(false);
  };

  /**
   * Satu ketikan = satu qada selesai (atau dibatalkan). Ia melalui laluan log
   * yang sama seperti borang lama, jadi baki, log hari ini, streak dan cabaran
   * kekal tepat — tanpa borang dan butang Sahkan.
   */
  const qadaSatu = (prayer: Prayer, delta: 1 | -1) => {
    const asas = doneToday ? todayLog : DEFAULT;
    const maks = counts[prayer] + (doneToday ? todayLog[prayer] : 0);
    const nilai = Math.min(maks, Math.max(0, asas[prayer] + delta));
    if (nilai === asas[prayer]) return;
    confirmLog({ ...asas, [prayer]: nilai });
  };

  const undoToday = async () => {
    if (!user || memuatRef.current) return;
    await menulis(async () => {
      const newStreak = Math.max(0, streak - 1);
      const restored = preLogCounts ?? counts;
      setCounts(restored);
      setStreak(newStreak);
      setLastLogDate('');
      setPreLogCounts(null);
      await saveQada(restored, dailyRate, initialTotal, newStreak, '', undefined, undefined, undefined, null);
      if (preChallenge !== undefined) {
        const mk = monthKey();
        const partRef = doc(db, 'challenge', mk, 'participants', user.uid);
        // Tulisan ini menggantikan snapshot peserta yang dipegang sebelum ini.
        pesertaTertundaRef.current = null;
        if (preChallenge === null) {
          await deleteDoc(partRef);
        } else {
          await setDoc(partRef, preChallenge);
        }
        setMyChallenge(preChallenge);
        bulanCabaranRef.current = mk;
        setPreChallenge(undefined);
      }
    });
  };

  // ─── Derived values ───────────────────────────────────────────────────────

  const estimation = estimateCompletion(total, dailyRate, bahasa);

  // Cabaran tidak menyusun orang: hanya jumlah bersama, tanpa nama.
  const bersama = leaderboard.reduce(
    (j, p) => ({ peserta: j.peserta + 1, qada: j.qada + (p.totalQada ?? 0), hari: j.hari + (p.activeDays ?? 0) }),
    { peserta: 0, qada: 0, hari: 0 },
  );

  const monthOptions = (() => {
    const opts = [];
    const d = new Date();
    d.setDate(1);
    for (let i = 0; i < 24; i++) {
      const mk = monthKey(d);
      const [y, m] = mk.split('-').map(Number);
      if (y < CHALLENGE_START.year || (y === CHALLENGE_START.year && m < CHALLENGE_START.month)) break;
      opts.push({ key: mk, label: `${BULAN[bahasa][m - 1]} ${y}` });
      d.setMonth(d.getMonth() - 1);
    }
    return opts;
  })();

  const login = async () => {
    if (inAppBrowser) return;
    try {
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: 'select_account' });
      await signInWithPopup(auth, provider);
    } catch {
      toast.error(t.gagalLogMasuk);
    }
  };

  // ─── Render ───────────────────────────────────────────────────────────────


  const TAB_LABEL: [Tab, string][] = [
    ['rekod', t.tabRekod],
    ['cabaran', t.tabCabaran],
  ];

  return (
    <motion.main
      className="mx-auto w-full max-w-7xl px-5 pb-16 pt-4 lg:px-10"
    >
      {gagal && user ? (
        <GagalMuat onCubaLagi={cubaLagi} />
      ) : loading ? (
        <RangkaMuat />
      ) : !user ? (
        /* ── Belum log masuk ──────────────────────────────────────────────── */
        <motion.div className="kad max-w-xl p-6 sm:p-8">
          {/* Barisan cip waktu sebagai hiasan — lima solat yang dijejak. */}
          <div className="flex gap-2" aria-hidden>
            {PRAYERS.map(p => <CipWaktu key={p} prayer={p} kecil />)}
          </div>
          <h1 className="paparan mt-6 text-4xl lg:text-5xl">{t.jejakTajuk}</h1>
          <p className="mt-3 text-pretty text-lg leading-relaxed text-muted-foreground">
            {t.jejakHuraian}
          </p>
          {inAppBrowser ? (
            <div className="mt-8 max-w-md">
              <InAppBrowserBanner />
            </div>
          ) : (
            <button
              onClick={login}
              className="mt-8 inline-flex items-center gap-2.5 rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik transition-colors hover:bg-primary/90"
            >
              <GoogleIcon />
              {t.logMasukGoogle}
            </button>
          )}
          <p className="mt-4 text-sm text-muted-foreground">
            {t.rekodPeribadi}
          </p>
        </motion.div>
      ) : (
        <>
          <motion.header className="mb-8 flex items-start justify-between gap-6">
            <h1 className="paparan text-4xl lg:text-5xl">{t.tajuk}</h1>
            <button
              onClick={() => setShowAliasDialog(true)}
              className="flex shrink-0 items-center gap-2 rounded-full bg-muted py-1 pl-1 pr-3.5 text-sm font-medium transition-colors hover:bg-muted/70 pointer-coarse:min-h-11"
            >
              {user.photoURL ? (
                <img src={user.photoURL} alt="" className="size-7 rounded-full" referrerPolicy="no-referrer" />
              ) : (
                <span className="flex size-7 items-center justify-center rounded-full bg-accent text-accent-foreground">
                  <UserRound className="size-4" />
                </span>
              )}
              {alias}
            </button>
          </motion.header>

          {/* Baki qada ialah satu-satunya fakta halaman ini. Ia mendapat
              jubin terbesar; jubin lain di sebelahnya hanyalah cara untuk
              menurunkan nombor ini. */}
          {/* Satu kad padat: baki sebagai nombor utama, tiga statistik kecil
              sebaris di bawahnya, bukan empat jubin besar. */}
          <motion.dl className="rounded-3xl bg-accent p-4 sm:p-5">
            <div className="flex items-end justify-between gap-4">
              <div>
                <dt className="text-sm font-medium text-accent-foreground/80">{t.bakiQada}</dt>
                <dd className="angka-paparan mt-1 text-5xl leading-none text-primary sm:text-6xl">{total}</dd>
              </div>
              <p className="pb-1 text-right text-sm text-accent-foreground/80">{total === 0 ? t.tiadaBaki : t.solatLagi}</p>
            </div>

            {(total > 0 || myChallenge || estimation) && (
              <div className="mt-4 grid grid-cols-3 divide-x divide-accent-foreground/15 rounded-2xl bg-card/60 py-3 text-center">
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <CalendarCheck className="size-3 text-w6" />{t.kadarHarian}
                  </dt>
                  <dd className="mt-1.5 flex items-center justify-center gap-1.5">
                    <button onClick={() => updateRate(-1)} disabled={memuat || dailyRate <= 1} aria-label={t.kurangKadar} className={cn(btnBulat, 'size-6 text-sm bg-muted text-w6')}>−</button>
                    <span className="angka-paparan min-w-5 text-xl leading-none text-w6">{dailyRate}</span>
                    <button onClick={() => updateRate(1)} disabled={memuat} aria-label={t.tambahKadar} className={cn(btnBulat, 'size-6 text-sm bg-muted text-w6')}>+</button>
                  </dd>
                </div>
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <Flame className="size-3 text-w5" />{t.streak}
                  </dt>
                  <dd className="mt-1.5 flex items-baseline justify-center gap-1">
                    <span className="angka-paparan text-xl leading-none text-w5">{myChallenge?.streak ?? streak}</span>
                    <span className="text-xs text-accent-foreground/80">{t.hari(myChallenge?.streak ?? streak)}</span>
                  </dd>
                </div>
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <CalendarDays className="size-3 text-w1" />{t.anggaranSelesai}
                  </dt>
                  <dd className="mt-1.5">
                    {estimation ? (
                      <>
                        <span className="sr-only">{estimation.label}, {estimation.date}</span>
                        <span aria-hidden className="flex items-baseline justify-center gap-1">
                          <span className="angka-paparan text-xl leading-none text-w1">{estimation.nilai}</span>
                          <span className="text-xs text-accent-foreground/80">{estimation.unit}</span>
                        </span>
                        <span aria-hidden className="mt-1 block whitespace-nowrap text-[11px] text-accent-foreground/80">{estimation.date}</span>
                      </>
                    ) : <span className="text-sm text-accent-foreground/80">-</span>}
                  </dd>
                </div>
              </div>
            )}
          </motion.dl>

          <motion.div className="mt-10">
            <div className="flex w-fit items-center rounded-full bg-muted p-1">
              {TAB_LABEL.map(([tb, label]) => (
                <button
                  key={tb}
                  onClick={() => setTab(tb)}
                  className="group relative rounded-full px-4 py-1.5 text-sm pointer-coarse:min-h-11"
                >
                  {tab === tb && (
                    <motion.span
                      layoutId="tabQada"
                      className="absolute inset-0 rounded-full bg-card shadow-sm"
                      transition={spring.susunAtur}
                    />
                  )}
                  <span className={cn('relative', tab === tb ? 'font-semibold' : 'text-muted-foreground group-hover:text-foreground')}>
                    {label}
                  </span>
                </button>
              ))}
            </div>

            {/* ── Rekod ──────────────────────────────────────────────────── */}
            {tab === 'rekod' ? (
              <div className="max-w-xl space-y-8 pt-8">
                {/* ── Qada hari ini: tindakan utama, satu ketikan setiap solat ── */}
                {(total > 0 || doneToday) && (() => {
                  const hariIniJumlah = doneToday ? PRAYERS.reduce((sum, p) => sum + todayLog[p], 0) : 0;
                  const capai = hariIniJumlah >= dailyRate;
                  return (
                    <section className="kad p-5">
                      <div className="flex items-baseline justify-between gap-3">
                        <h2 className="paparan text-2xl">{t.qadaHariIni}</h2>
                        <span className={cn('text-sm font-semibold tabular-nums', capai ? 'text-primary' : 'text-muted-foreground')}>
                          {t.sasaranHari(hariIniJumlah, dailyRate)}
                        </span>
                      </div>
                      <div className="mt-3 h-2 overflow-hidden rounded-full bg-muted">
                        <div className="h-full rounded-full bg-primary transition-[width] duration-500" style={{ width: `${Math.min(hariIniJumlah / dailyRate, 1) * 100}%` }} />
                      </div>
                      <p className="mt-2 text-sm text-muted-foreground">{capai ? t.sasaranCapai : t.qadaHariIniNota}</p>

                      <div className="mt-4 divide-y divide-border/50">
                        {PRAYERS.filter(p => counts[p] > 0 || (doneToday && todayLog[p] > 0)).map(prayer => {
                          const w = palet(WARNA_WAKTU[prayer]);
                          const kini = doneToday ? todayLog[prayer] : 0;
                          return (
                            <div key={prayer} className="flex items-center gap-3 py-3">
                              <CipWaktu prayer={prayer} kecil />
                              <div className="min-w-0 flex-1">
                                <p className="font-medium capitalize">{prayer}</p>
                                <p className="text-xs text-muted-foreground tabular-nums">{t.baki(counts[prayer])}</p>
                              </div>
                              {kini > 0 && (
                                <>
                                  <button
                                    type="button"
                                    onClick={() => qadaSatu(prayer, -1)}
                                    disabled={saving || memuat}
                                    aria-label={t.kurangSatu(prayer)}
                                    className={cn(btnBulat, 'bg-muted text-muted-foreground hover:text-foreground')}
                                  >−</button>
                                  <span className={cn('angka-paparan min-w-6 text-center text-xl', w.teks)}>{kini}</span>
                                </>
                              )}
                              <button
                                type="button"
                                onClick={() => qadaSatu(prayer, 1)}
                                disabled={saving || memuat || counts[prayer] === 0}
                                aria-label={t.satuSelesai(prayer)}
                                className={cn('rounded-full px-4 py-2 text-sm font-semibold transition-opacity disabled:opacity-40 pointer-coarse:min-h-11', w.lembut, w.teks)}
                              >+1</button>
                            </div>
                          );
                        })}
                      </div>

                      {doneToday && preLogCounts !== null && (
                        <button type="button" onClick={undoToday} disabled={memuat} className="mt-3 text-sm disabled:opacity-40 text-muted-foreground underline-offset-4 hover:text-foreground hover:underline pointer-coarse:min-h-11">
                          {t.batalLog}
                        </button>
                      )}
                    </section>
                  );
                })()}

                {/* ── Baki: dipaparkan sahaja; diubah melalui "Ubah baki" ── */}
                <section>
                  <div className="flex items-center justify-between gap-3">
                    <h2 className="paparan text-2xl">{t.bakiMengikutWaktu}</h2>
                    {!ubahBaki && (
                      <button type="button" onClick={() => setUbahBaki(true)} className={btnSekunder}>{t.ubahBaki}</button>
                    )}
                  </div>
                  {(ubahBaki || (total === 0 && !doneToday)) && (
                    <p className="mt-2 text-sm text-muted-foreground">{total === 0 && !doneToday ? t.mulaBaki : t.ubahBakiNota}</p>
                  )}

                  <div className="kad mt-4 divide-y divide-border/50 px-4 sm:px-5">
                    {PRAYERS.map(prayer => {
                      const w = palet(WARNA_WAKTU[prayer]);
                      const boleh = ubahBaki || (total === 0 && !doneToday);
                      return (
                        <div key={prayer} className="flex items-center gap-3 py-3">
                          <CipWaktu prayer={prayer} kecil />
                          <span className="flex-1 font-medium capitalize">{prayer}</span>
                          {boleh ? (
                            <div className="flex items-center gap-2">
                              <button
                                onClick={() => updateCount(prayer, -1)}
                                disabled={memuat || counts[prayer] === 0}
                                aria-label={t.kurang(prayer)}
                                className={cn(btnBulat, 'bg-muted text-muted-foreground hover:text-foreground')}
                              >−</button>
                              {editingPrayer === prayer ? (
                                <input
                                  type="number"
                                  value={editValue}
                                  onChange={e => setEditValue(e.target.value)}
                                  onBlur={() => commitPrayerEdit(prayer)}
                                  onKeyDown={e => {
                                    if (e.key === 'Enter') commitPrayerEdit(prayer);
                                    if (e.key === 'Escape') setEditingPrayer(null);
                                  }}
                                  className={cn('angka-paparan w-14 rounded-xl bg-muted py-1 text-center text-xl focus:outline-none', w.teks)}
                                  autoFocus min={0}
                                />
                              ) : (
                                <button
                                  onClick={() => { setEditingPrayer(prayer); setEditValue(String(counts[prayer])); }}
                                  disabled={memuat}
                                  className={cn('angka-paparan min-w-12 rounded-xl py-1 text-center text-xl transition-colors hover:bg-muted', counts[prayer] === 0 ? 'text-muted-foreground' : w.teks)}
                                >{counts[prayer]}</button>
                              )}
                              <button
                                onClick={() => updateCount(prayer, 1)}
                                disabled={memuat}
                                aria-label={t.tambah(prayer)}
                                className={cn(btnBulat, w.lembut, w.teks, 'hover:opacity-80')}
                              >+</button>
                            </div>
                          ) : (
                            <span className={cn('angka-paparan text-xl tabular-nums', counts[prayer] === 0 ? 'text-muted-foreground' : w.teks)}>{counts[prayer]}</span>
                          )}
                        </div>
                      );
                    })}
                  </div>

                  {ubahBaki && (
                    <button type="button" onClick={() => { setUbahBaki(false); setEditingPrayer(null); }} className="mt-4 rounded-full bg-primary px-6 py-2.5 text-sm font-semibold text-primary-foreground shadow-naik hover:bg-primary/90 pointer-coarse:min-h-11">
                      {t.siapUbah}
                    </button>
                  )}

                  {total > 0 && lastUpdatedPrayer && lastUpdatedAt && (
                    <p className="mt-5 text-sm text-muted-foreground">
                      {t.dikemasKiniPada} <span className="capitalize">{lastUpdatedPrayer}</span>, {formatMalayDateTime(lastUpdatedAt, bahasa)}
                    </p>
                  )}
                </section>
              </div>

            /* ── Cabaran ────────────────────────────────────────────────── */
            ) : (
              <div className="pt-8">
                <h2 className="paparan text-2xl">{t.bulanIni}</h2>
                {myChallenge ? (
                  <dl className="mt-5 grid max-w-2xl grid-cols-2 gap-2.5 sm:gap-3 lg:grid-cols-4">
                    {[
                      { label: t.streakSemasa, value: myChallenge.streak, w: 4 },
                      { label: t.streakTerpanjang, value: myChallenge.longestStreak, w: 0 },
                      { label: t.qadaSelesai, value: myChallenge.totalQada, w: 2 },
                      { label: t.hariAktif, value: myChallenge.activeDays, w: 5 },
                    ].map(stat => (
                      <div key={stat.label} className={cn('rounded-3xl p-4 sm:p-5', palet(stat.w).lembut)}>
                        <dd className={cn('angka-paparan text-3xl leading-none sm:text-4xl', palet(stat.w).teks)}>{stat.value}</dd>
                        <dt className={cn('mt-2 text-xs leading-snug sm:text-sm', palet(stat.w).teks)}>{stat.label}</dt>
                      </div>
                    ))}
                  </dl>
                ) : (
                  <p className="mt-3 max-w-[62ch] text-muted-foreground">
                    {t.belumSertai}
                  </p>
                )}

                {/* Bersama: jumlah semua peserta, tanpa nama dan tanpa kedudukan. */}
                <div className="mt-12 max-w-2xl">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <h2 className="paparan text-2xl">{t.bersamaTajuk}</h2>
                    <select
                      value={lbMonth}
                      onChange={e => setLbMonth(e.target.value)}
                      className="cursor-pointer rounded-full border-none bg-muted px-3.5 py-1.5 text-sm font-medium focus:outline-none pointer-coarse:min-h-11"
                    >
                      {monthOptions.map(o => (
                        <option key={o.key} value={o.key}>{o.label}</option>
                      ))}
                    </select>
                  </div>
                  <p className="mt-2 text-sm text-muted-foreground">{t.bersamaNota}</p>

                  {loadingLb ? (
                    <div className="mt-5 grid grid-cols-3 gap-2.5 sm:gap-3">
                      {/* Jubin sama seperti di bawah; label tidak kelihatan menetapkan tinggi yang sama. */}
                      {[t.jumlahPeserta, t.jumlahQadaBersama, t.jumlahHariBersama].map(label => (
                        <Skeleton key={label} className="rounded-3xl p-4 sm:p-5">
                          <span className="invisible block">
                            <span className="angka-paparan block text-3xl leading-none sm:text-4xl">0</span>
                            <span className="mt-2 block text-xs leading-snug sm:text-sm">{label}</span>
                          </span>
                        </Skeleton>
                      ))}
                    </div>
                  ) : bersama.peserta === 0 ? (
                    <div className="kad mt-5 flex items-start gap-3 p-4 sm:p-5">
                      <CipIkon ikon={Users} w={2} />
                      <p className="pt-2 text-muted-foreground">{t.belumAdaPeserta}</p>
                    </div>
                  ) : (
                    <dl className="mt-5 grid grid-cols-3 gap-2.5 sm:gap-3">
                      {[
                        { label: t.jumlahPeserta, value: bersama.peserta, w: 0 },
                        { label: t.jumlahQadaBersama, value: bersama.qada, w: 2 },
                        { label: t.jumlahHariBersama, value: bersama.hari, w: 5 },
                      ].map(stat => (
                        <div key={stat.label} className={cn('rounded-3xl p-4 sm:p-5', palet(stat.w).lembut)}>
                          <dd className={cn('angka-paparan text-3xl leading-none sm:text-4xl', palet(stat.w).teks)}>{stat.value}</dd>
                          <dt className={cn('mt-2 text-xs leading-snug sm:text-sm', palet(stat.w).teks)}>{stat.label}</dt>
                        </div>
                      ))}
                    </dl>
                  )}
                </div>

                {/* Nota */}
                <div className="mt-12 grid max-w-2xl gap-4">
                  <section className="kad p-5 sm:p-6">
                    <div className="flex items-center gap-3">
                      <CipIkon ikon={Heart} w={3} />
                      <h2 className="paparan text-xl">{t.kenapaTajuk}</h2>
                    </div>
                    <p className="mt-4 leading-relaxed text-muted-foreground">
                      {t.kenapa1}
                    </p>
                    <p className="mt-3 leading-relaxed text-muted-foreground">
                      {t.kenapa2}
                    </p>
                  </section>

                  {([
                    [Calculator, 5, t.caraDikira, t.notaKiraan],
                  ] as [LucideIcon, number, string, string[]][]).map(([ikon, w, tajuk, nota]) => (
                    <section key={tajuk} className="kad p-5 sm:p-6">
                      <div className="flex items-center gap-3">
                        <CipIkon ikon={ikon} w={w} />
                        <h3 className="paparan text-lg">{tajuk}</h3>
                      </div>
                      <ul className="mt-4 space-y-3 leading-relaxed text-muted-foreground">
                        {nota.map(n => (
                          <li key={n} className="flex gap-3">
                            <span className={cn('mt-2.5 size-1.5 shrink-0 rounded-full', palet(w).pekat)} aria-hidden />
                            <span>{n}</span>
                          </li>
                        ))}
                      </ul>
                    </section>
                  ))}

                  <section className="kad p-5 sm:p-6">
                    <div className="flex items-center gap-3">
                      <CipIkon ikon={UserRound} w={0} />
                      <h3 className="paparan text-lg">{t.namaSamaran}</h3>
                    </div>
                    <p className="mt-4 leading-relaxed text-muted-foreground">
                      {t.namaSamaranHuraian}
                    </p>
                  </section>
                </div>
              </div>
            )}
          </motion.div>
        </>
      )}

      {/* ── Dialog nama samaran ──────────────────────────────────────────── */}
      {user && (
        <PilihSamaran
          buka={showAliasDialog}
          onBuka={setShowAliasDialog}
          uid={user.uid}
          alias={alias}
          onDisimpan={baru => { setAlias(baru); tukarAlias(baru); }}
          kaki={
            <button
              onClick={() => { setShowAliasDialog(false); signOut(auth); }}
              className="mt-5 w-full rounded-full py-2.5 text-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
            >
              {t.logKeluar}
            </button>
          }
        />
      )}
    </motion.main>
  );
}

function GoogleIcon() {
  return (
    <svg className="size-4 shrink-0" viewBox="0 0 24 24">
      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
      <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z" />
      <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
    </svg>
  );
}
/**
 * Rangka muat mencerminkan halaman log masuk yang sebenar, blok demi blok,
 * dengan kelas dan jarak yang sama: tajuk + cip pengguna, kotak baki (tanpa
 * jalur statistik, seperti baki 0), pil tab, tajuk "Baki mengikut waktu" +
 * butang, nota, dan kad lima baris. Teks tetap (tajuk, label tab, butang)
 * dipakai sebagai pengukur yang tidak kelihatan supaya lebarnya tepat dalam
 * kedua-dua bahasa.
 */
/** Muat gagal: tajuk, sebab dan Cuba lagi, tanpa baki atau kawalan (seperti aplikasi). */
function GagalMuat({ onCubaLagi }: { onCubaLagi: () => void }) {
  const t = useTeks(TEKS);
  return (
    <div className="max-w-xl space-y-4">
      <h1 className="paparan text-4xl lg:text-5xl">{t.tajuk}</h1>
      <p className="text-muted-foreground">{t.gagalMuat}</p>
      <button type="button" onClick={onCubaLagi} className={btnSekunder}>{t.cubaLagi}</button>
    </div>
  );
}

function RangkaMuat() {
  const t = useTeks(TEKS);
  // Batang teks di atas latar bg-accent memerlukan warna lain supaya kelihatan.
  const atasAksen = 'bg-card/60';
  return (
    <div aria-busy>
      <header className="mb-8 flex items-start justify-between gap-6">
        <h1 className="paparan text-4xl lg:text-5xl">{t.tajuk}</h1>
        <Skeleton className="h-9 w-36 shrink-0 rounded-full pointer-coarse:h-11" />
      </header>

      <div className="rounded-3xl bg-accent p-4 sm:p-5">
        <div className="flex items-end justify-between gap-4">
          <div>
            <p className="text-sm font-medium text-accent-foreground/80">{t.bakiQada}</p>
            <Skeleton className={cn('mt-1 h-12 w-10 rounded-xl sm:h-15 sm:w-12', atasAksen)} />
          </div>
          <Skeleton className={cn('mb-1.5 h-3.5 w-36', atasAksen)} />
        </div>
      </div>

      <div className="mt-10">
        <Skeleton className="flex w-fit rounded-full p-1">
          {[t.tabRekod, t.tabCabaran].map(label => (
            <span key={label} className="invisible px-4 py-1.5 text-sm font-semibold pointer-coarse:min-h-11">{label}</span>
          ))}
        </Skeleton>

        <div className="max-w-xl space-y-8 pt-8">
          <section>
            <div className="flex items-center justify-between gap-3">
              <h2 className="paparan text-2xl">{t.bakiMengikutWaktu}</h2>
              <Skeleton className="rounded-full px-6 py-2.5 text-sm font-medium pointer-coarse:min-h-11">
                <span className="invisible">{t.ubahBaki}</span>
              </Skeleton>
            </div>
            <div className="mt-2 flex flex-col gap-1.5 py-0.75">
              <Skeleton className="h-3.5 w-full" />
              <Skeleton className="h-3.5 w-2/5" />
            </div>

            <div className="kad mt-4 divide-y divide-border/50 px-4 sm:px-5">
              {PRAYERS.map(p => (
                <div key={p} className="flex items-center gap-3 py-3">
                  <Skeleton className="size-9 shrink-0 rounded-2xl" />
                  <div className="flex-1">
                    <Skeleton className="h-4 w-16" />
                  </div>
                  <div className="flex items-center gap-2">
                    <Skeleton className="size-9 rounded-full" />
                    <Skeleton className="h-7 w-12 rounded-xl" />
                    <Skeleton className="size-9 rounded-full" />
                  </div>
                </div>
              ))}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
