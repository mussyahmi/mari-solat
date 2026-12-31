'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { motion } from 'motion/react';
import { GoogleAuthProvider, onAuthStateChanged, signInWithPopup, User } from 'firebase/auth';
import { doc, updateDoc, onSnapshot, runTransaction } from 'firebase/firestore';
import { auth, db } from '@/firebase';
import { Skeleton } from '@/components/ui/skeleton';
import { toast } from 'sonner';
import {
  CalendarCheck, CalendarDays, Flame, Moon,
  Sun, SunMedium, Sunrise, Sunset,
  type LucideIcon,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { palet, WARNA_WAKTU } from "@/lib/aksen";
import { isInAppBrowser } from "@/lib/utils";
import InAppBrowserBanner from '@/components/InAppBrowserBanner';
import {
  PRAYERS, DEFAULT,
  todayStr, monthKey, daysBetween,
  formatMalayDateTime, estimateCompletion,
  tindakanSnapshot, patutTulisSemula, tamatSegerak, patutPasangSemula,
  muatRekodWeb, MS_TUNGGU_PELAYAN,
  type Prayer, type QadaCounts, type RekodQadaWeb,
} from '@/lib/qada';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { teksSemasa } from '@/lib/bahasa';
import { Switch } from '@/components/ui/switch';
import { useQadaAuto } from '@/components/useQadaAuto';
import NotisQadaAuto from '@/components/NotisQadaAuto';

const ms = {
  gagalMuat: 'Data qada anda tidak dapat dimuatkan. Rekod anda tidak diubah. Semak sambungan dan cuba lagi sebentar.',
  cubaLagi: 'Cuba lagi',
  gagalSimpan: 'Perubahan tidak disimpan ke akaun anda, jadi kiraan yang tersimpan dipaparkan semula. Semak sambungan dan cuba lagi.',
  gagalStreak: 'Streak anda tidak dapat dikemas kini dalam akaun. Ia akan dicuba semula kemudian.',
  qadaDikurang: (n: number) => `${n} qada dikurangkan`,
  gagalLogMasuk: 'Anda belum log masuk. Cuba lagi, atau buka halaman ini dalam pelayar seperti Chrome atau Safari.',
  jejakTajuk: 'Jejak qada anda',
  jejakHuraian: 'Simpan kiraan solat yang tertinggal, tetapkan kadar harian, dan lihat anggaran tarikh anda selesai.',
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
  autoTajuk: 'Tambah solat yang tidak ditanda ke qada secara automatik',
  autoHuraian: 'Bermula hari ini. Hari haid / nifas tidak dikira. Tandakan dalam Jejak Ibadah untuk mengeluarkannya semula.',
  autoGagal: 'Tetapan tidak disimpan. Semak sambungan dan cuba lagi.',
  mulaBaki: 'Mula dengan memasukkan berapa solat yang perlu diqada.',
  ketikNombor: 'Ketik nombor untuk menaip terus.',
  kurang: (p: string) => `Kurangkan ${p}`,
  taip: (p: string) => `Taip baki ${p}`,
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
};
const en: typeof ms = {
  gagalMuat: "Your qada data couldn't be loaded. Your records weren't changed. Check your connection and try again in a moment.",
  cubaLagi: 'Try again',
  gagalSimpan: "Your change wasn't saved to your account, so your saved count is shown again. Check your connection and try again.",
  gagalStreak: "Your streak couldn't be updated in your account. It will be tried again later.",
  qadaDikurang: n => `${n} qada cleared`,
  gagalLogMasuk: "You're not signed in. Try again, or open this page in a browser like Chrome or Safari.",
  jejakTajuk: 'Track your qada',
  jejakHuraian: 'Keep count of missed prayers, set a daily pace, and see when you’re likely to finish.',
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
  autoTajuk: 'Add unticked prayers to qada automatically',
  autoHuraian: "Starts today. Haid / nifas days are not counted. Tick it in the Ibadah Tracker to take it out again.",
  autoGagal: "The setting wasn't saved. Check your connection and try again.",
  mulaBaki: 'Start by entering how many prayers you need to make up.',
  ketikNombor: 'Tap a number to type it in directly.',
  kurang: p => `Decrease ${p}`,
  taip: p => `Type ${p} balance`,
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


/** Nama paparan waktu (kunci huruf kecil, seperti `capitalize` pada skrin). */
const namaSolat = (p: Prayer) => p.charAt(0).toUpperCase() + p.slice(1);

const btnBulat = 'sentuh flex size-9 items-center justify-center rounded-full text-lg transition-colors disabled:opacity-25';
const btnSekunder = 'rounded-full bg-muted px-6 py-2.5 text-sm font-medium transition-colors hover:bg-muted/70 pointer-coarse:min-h-11';

// ─── Types ───────────────────────────────────────────────────────────────────

/** Snapshot `qada/counts`: `data` null = tiada dokumen (menurut pelayan). */
type SnapRekod = { data: Record<string, unknown> | null; dariCache: boolean };

export default function QadaSolatPage() {
  const [user, setUser] = useState<User | null>(null);

  // Rekod state
  const [counts, setCounts] = useState<QadaCounts>(DEFAULT);
  const [dailyRate, setDailyRate] = useState(1);
  const [initialTotal, setInitialTotal] = useState(0);
  const [streak, setStreak] = useState(0);
  const [lastLogDate, setLastLogDate] = useState('');
  const [preLogCounts, setPreLogCounts] = useState<QadaCounts | null>(null);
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

  const [inAppBrowser, setInAppBrowser] = useState(false);
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const qadaAuto = useQadaAuto({ autoMuat: true });

  useEffect(() => {
    setInAppBrowser(isInAppBrowser());
  }, []);

  // ─── Segerak langsung ──────────────────────────────────────────────────────
  // Selagi halaman terbuka dan pengguna log masuk, pendengar onSnapshot pada
  // `qada/counts` membawa perubahan dari peranti lain
  // (aplikasi, tab lain) dalam satu dua saat. Snapshot digunakan seperti muat; ia
  // dipegang semasa simpanan atau menaip baki, dan gema tulisan sendiri diabaikan.
  // Sama dengan StorQada (iOS) dan QadaViewModel (Android).

  /** uid yang sudah sedia: pendengar dipasang untuknya. */
  const [uidSedia, setUidSedia] = useState<string | null>(null);
  /** Tarikh ketika pendengar dipasang; hari baharu memasangnya semula. */
  const [hariKini, setHariKini] = useState(todayStr);
  /** Bilangan tulisan yang sedang berjalan. */
  const menulisRef = useRef(0);
  /** Baki sedang ditaip: snapshot rekod dipegang. */
  const menaipRef = useRef(false);
  const rekodTertundaRef = useRef<SnapRekod | null>(null);
  /** Snapshot terakhir yang digunakan: dipaparkan semula jika simpanan gagal (seperti aplikasi). */
  const snapTerakhirRef = useRef<SnapRekod | null>(null);
  const terapkanRekodRef = useRef<(s: SnapRekod, bolehTulisSemula?: boolean) => RekodQadaWeb | null>(() => null);
  /** Dokumen mentah yang streaknya sudah ditulis semula sebagai 0 (sekali sahaja). */
  const tulisSemulaUntukRef = useRef<string | null>(null);
  /** `qada/counts` sudah dimuat untuk pengguna ini. */
  const dimuatRef = useRef(false);
  /** uid yang keadaan di atas (dimuatRef, tulisSemulaUntukRef) miliknya. */
  const uidDimuatRef = useRef<string | null>(null);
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

  // ─── Auth ─────────────────────────────────────────────────────────────────

  /** Sediakan [u]: pasang pendengar rekod untuknya. */
  const sediakan = useCallback((u: User) => {
    setGagal(false);
    setLoading(true);
    // Pengguna lain: pendengar uid lama ditanggalkan serta-merta.
    setUidSedia(prev => (prev === u.uid ? prev : null));
    // Rekod dimuat oleh pendengar di bawah (rangka kekal sehingga itu).
    setHariKini(todayStr());
    setUidSedia(u.uid);
  }, []);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, (u) => {
      setUser(u);
      if (u) {
        sediakan(u);
      } else {
        setUidSedia(null);
        setGagal(false);
        aturMemuat(false);
        dimuatRef.current = false;
        uidDimuatRef.current = null;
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
        setLoading(false);
      }
    });
    return unsub;
  }, [sediakan, aturMemuat]); // kedua-duanya stabil; kesan ini tetap berjalan sekali

  /** "Cuba lagi": pasang semula pendengar. */
  const cubaLagi = () => {
    const u = auth.currentUser;
    if (!u) return;
    if (uidSedia !== u.uid) {
      sediakan(u);
      return;
    }
    setGagal(false);
    setLoading(true);
    aturMemuat(true);
    setCuba(c => c + 1);
  };

  // ─── Pendengar rekod ────────────────────────────────────────────

  useEffect(() => {
    if (!uidSedia) return;
    const uid = uidSedia;
    const hariPasang = hariKini;
    // uid bertukar (walaupun tanpa log keluar di antaranya): keadaan uid lama tidak dibawa.
    if (uidDimuatRef.current !== uid) {
      uidDimuatRef.current = uid;
      dimuatRef.current = false;
      tulisSemulaUntukRef.current = null;
    }
    const refRekod = doc(db, 'users', uid, 'qada', 'counts');
    /** Pelayan sudah menjawab (atau masa menunggu tamat) sejak pendengar dipasang. */
    let rekodSegerak = false;
    /** Cache sebelum pelayan menjawab, digunakan jika pelayan tidak menjawab. */
    let sandaranRekod: SnapRekod | null = null;

    /** Dokumen sudah dijawab pelayan (atau masa tamat): kawalan dihidupkan semula. */
    const semak = () => {
      if (!rekodSegerak) return;
      aturMemuat(false);
      if (dimuatRef.current) setLoading(false);
    };

    /** Seperti muat: streak mati ditetapkan semula, log hari ini dibuang jika bukan hari ini. */
    const terapkanRekod = (s: SnapRekod, bolehTulisSemula = true): RekodQadaWeb => {
      const today = todayStr();
      const { rekod: r, tulisSemula } = muatRekodWeb(s.data, today);
      snapTerakhirRef.current = s;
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
              // Hanya medan yang diubah, supaya kiraan tidak menimpa selaras serentak.
              await updateDoc(refRekod, { streak: 0, lastLogDate: r.lastLogDate });
            } catch (err) {
              toast.error(teksSemasa(TEKS).gagalStreak);
              console.error(err);
            }
          });
        }
      }
      return r;
    };
    terapkanRekodRef.current = terapkanRekod;

    /**
     * Pendengar gagal (pendengar Firestore tamat selepas ralat): tanggalkan
     * dan tunjukkan "Cuba lagi", tanpa baki atau kawalan, kerana rekod dalam ingatan
     * mungkin lapuk.
     */
    let berhenti = false;
    const gagalDengar = (err: unknown) => {
      console.error(err);
      if (berhenti) return;
      berhenti = true;
      unsubRekod();
      clearTimeout(tamat);
      clearInterval(detik);
      rekodTertundaRef.current = null;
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
      clearTimeout(tamat);
      clearInterval(detik);
      rekodTertundaRef.current = null;
    };
  }, [uidSedia, hariKini, cuba, menulis, aturMemuat]);

  // ─── Save helpers ─────────────────────────────────────────────────────────

  const saveQada = async (
    seen: { counts: QadaCounts; initialTotal: number },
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
        // Kiraan ditulis sebagai beza daripada yang dilihat halaman ini, di atas dokumen
        // semasa, supaya tambahan qada automatik (peranti ini atau lain) tidak ditimpa.
        const ref = doc(db, 'users', uid, 'qada', 'counts');
        const dilihat = seen.counts;
        const initialDilihat = seen.initialTotal;
        await runTransaction(db, async tx => {
          const semasa = (await tx.get(ref)).data();
          const asal = { ...DEFAULT, ...(semasa ?? {}) } as QadaCounts;
          const hasil = Object.fromEntries(
            PRAYERS.map(p => [p, Math.max(0, asal[p] + (nextCounts[p] - dilihat[p]))]),
          ) as QadaCounts;
          const initialSemasa = typeof semasa?.initialTotal === 'number' ? semasa.initialTotal : 0;
          tx.set(ref, {
            ...hasil,
            dailyRate: nextRate,
            initialTotal: Math.max(0, initialSemasa + (nextInitial - initialDilihat)),
            streak: nextStreak,
            lastLogDate: nextLastLog,
            lastUpdatedPrayer: updatedPrayer ?? lastUpdatedPrayer,
            lastUpdatedAt: updatedAt ?? lastUpdatedAt,
            todayLog: nextTodayLog ?? todayLog,
            preLogCounts: nextPreLogCounts !== undefined ? nextPreLogCounts : preLogCounts,
          });
        });
      } catch {
        toast.error(t.gagalSimpan);
        // Nombor yang tidak disimpan tidak dibiarkan di skrin: rekod tersimpan terakhir dipaparkan semula.
        // Snapshot yang tiba semasa tulisan (lebih baharu) masih digunakan selepas ini oleh lepasTertunda.
        const s = snapTerakhirRef.current;
        if (s) terapkanRekodRef.current(s, false);
      }
    });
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
    await saveQada({ counts: a.counts, initialTotal: a.initialTotal }, next, a.dailyRate, a.initialTotal, a.streak, a.lastLogDate, prayer, now, a.todayLog, a.preLogCounts);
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
    await saveQada({ counts: a.counts, initialTotal: a.initialTotal }, next, a.dailyRate, a.initialTotal, a.streak, a.lastLogDate, prayer, now, a.todayLog, a.preLogCounts);
  };

  const updateRate = async (delta: number) => {
    if (memuatRef.current) return;
    const next = Math.max(1, dailyRate + delta);
    setDailyRate(next);
    await saveQada({ counts, initialTotal }, counts, next, initialTotal, streak, lastLogDate);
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
      const shouldLog = !alreadyLoggedToday && (totalSubtracted > 0 || total === 0);
      const diff = lastLogDate ? daysBetween(lastLogDate, today) : 999;
      const sameMonth = lastLogDate.startsWith(monthKey());
      const newStreak = shouldLog
        ? (sameMonth && diff <= 2 ? streak + 1 : 1)
        : streak;
      const nextLastLog = shouldLog ? today : lastLogDate;
      if (!alreadyLoggedToday) setPreLogCounts(counts);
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
      await saveQada({ counts, initialTotal }, nextCounts, dailyRate, initialTotal, newStreak, nextLastLog, loggedPrayer ?? undefined, loggedPrayer ? now : undefined, newTodayLog, !alreadyLoggedToday ? counts : undefined);
      if (shouldLog || alreadyLoggedToday) {
        if (totalSubtracted > 0) toast.success(t.qadaDikurang(totalSubtracted));
      }
    });
    setSaving(false);
  };

  /**
   * Satu ketikan = satu qada selesai (atau dibatalkan). Ia melalui laluan log
   * yang sama seperti borang lama, jadi baki, log hari ini dan streak
   * kekal tepat, tanpa borang dan butang Sahkan.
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
      // Buat asal mengikut log hari ini sendiri, supaya qada automatik yang masuk kemudian tidak terpadam.
      const restored = preLogCounts
        ? PRAYERS.reduce((acc, p) => ({ ...acc, [p]: Math.max(0, counts[p] + todayLog[p]) }), {} as QadaCounts)
        : counts;
      setCounts(restored);
      setStreak(newStreak);
      setLastLogDate('');
      setPreLogCounts(null);
      await saveQada({ counts, initialTotal }, restored, dailyRate, initialTotal, newStreak, '', undefined, undefined, undefined, null);
    });
  };

  // ─── Derived values ───────────────────────────────────────────────────────

  const estimation = estimateCompletion(total, dailyRate, bahasa);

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
          <motion.header className="mb-8">
            <h1 className="paparan text-4xl lg:text-5xl">{t.tajuk}</h1>
          </motion.header>

          <div className="max-w-xl"><NotisQadaAuto /></div>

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

            {(total > 0 || estimation) && (
              <div className="mt-4 grid grid-cols-3 divide-x divide-accent-foreground/15 rounded-2xl bg-card/60 py-3 text-center">
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <CalendarCheck className="size-3 text-w4" />{t.kadarHarian}
                  </dt>
                  <dd className="mt-1.5 flex items-center justify-center gap-1.5">
                    <button onClick={() => updateRate(-1)} disabled={saving || memuat || dailyRate <= 1} aria-label={t.kurangKadar} className={cn(btnBulat, 'size-6 text-sm bg-muted text-w4')}>−</button>
                    <span className="angka-paparan min-w-5 text-xl leading-none text-w4">{dailyRate}</span>
                    <button onClick={() => updateRate(1)} disabled={saving || memuat} aria-label={t.tambahKadar} className={cn(btnBulat, 'size-6 text-sm bg-muted text-w4')}>+</button>
                  </dd>
                </div>
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <Flame className="size-3 text-w4" />{t.streak}
                  </dt>
                  <dd className="mt-1.5 flex items-baseline justify-center gap-1">
                    <span className="angka-paparan text-xl leading-none text-w4">{streak}</span>
                    <span className="text-xs text-accent-foreground/80">{t.hari(streak)}</span>
                  </dd>
                </div>
                <div className="px-2">
                  <dt className="flex items-center justify-center gap-1 text-[11px] text-accent-foreground/80 sm:text-xs">
                    <CalendarDays className="size-3 text-w4" />{t.anggaranSelesai}
                  </dt>
                  <dd className="mt-1.5">
                    {estimation ? (
                      <>
                        <span className="sr-only">{estimation.label}, {estimation.date}</span>
                        <span aria-hidden className="flex items-baseline justify-center gap-1">
                          <span className="angka-paparan text-xl leading-none text-w4">{estimation.nilai}</span>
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
            {/* ── Rekod ──────────────────────────────────────────────────── */}
              <div className="max-w-xl space-y-8">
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
                        <button type="button" onClick={undoToday} disabled={saving || memuat} className="mt-3 text-sm disabled:opacity-40 text-muted-foreground underline-offset-4 hover:text-foreground hover:underline pointer-coarse:min-h-11">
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
                                disabled={saving || memuat || counts[prayer] === 0}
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
                                  aria-label={t.taip(namaSolat(prayer))}
                                  className={cn('angka-paparan w-14 rounded-xl bg-muted py-1 text-center text-xl outline-none focus-visible:ring-2 focus-visible:ring-ring', w.teks)}
                                  autoFocus min={0}
                                />
                              ) : (
                                <button
                                  onClick={() => { setEditingPrayer(prayer); setEditValue(String(counts[prayer])); }}
                                  disabled={saving || memuat}
                                  aria-label={`${t.taip(namaSolat(prayer))}, ${counts[prayer]}`}
                                  className={cn('angka-paparan min-w-12 rounded-xl py-1 text-center text-xl transition-colors hover:bg-muted', counts[prayer] === 0 ? 'text-muted-foreground' : w.teks)}
                                >{counts[prayer]}</button>
                              )}
                              <button
                                onClick={() => updateCount(prayer, 1)}
                                disabled={saving || memuat}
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

                {/* ── Qada automatik: suis, mati secara lalai ── */}
                <section className="kad flex items-center gap-4 p-4 sm:p-5">
                  <span className="min-w-0 flex-1">
                    <span id="butang-qada-auto" className="block font-semibold">{t.autoTajuk}</span>
                    <span className="mt-0.5 block text-sm leading-relaxed text-muted-foreground">{t.autoHuraian}</span>
                  </span>
                  <Switch
                    aria-labelledby="butang-qada-auto"
                    disabled={!qadaAuto.dimuat}
                    checked={!!qadaAuto.tetapan?.hidup}
                    onCheckedChange={v => { qadaAuto.tukar(v).catch(() => toast.error(t.autoGagal)); }}
                  />
                </section>
              </div>
          </motion.div>
        </>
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
 * dengan kelas dan jarak yang sama: tajuk, kotak baki (tanpa
 * jalur statistik, seperti baki 0), tajuk "Baki mengikut waktu" +
 * butang, nota, dan kad lima baris. Teks tetap (tajuk, butang)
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
      <header className="mb-8">
        <h1 className="paparan text-4xl lg:text-5xl">{t.tajuk}</h1>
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
        <div className="max-w-xl space-y-8">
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

          <section className="kad flex items-center gap-4 p-4 sm:p-5">
            <span className="min-w-0 flex-1">
              <span className="block font-semibold">{t.autoTajuk}</span>
              <span className="mt-0.5 block text-sm leading-relaxed text-muted-foreground">{t.autoHuraian}</span>
            </span>
            <Skeleton className="h-[1.15rem] w-8 rounded-full" />
          </section>
        </div>
      </div>
    </div>
  );
}
