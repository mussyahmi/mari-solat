import { auth, db } from '@/firebase';
import {
  addDoc, collection, getDocs, limit, orderBy, query, Timestamp,
} from 'firebase/firestore';

function getOrCreateUUID(): string {
  let uid = localStorage.getItem('msolat_uid');
  if (!uid) {
    uid = crypto.randomUUID();
    localStorage.setItem('msolat_uid', uid);
  }
  return uid;
}

/**
 * Koordinat disimpan tepat seperti yang diberikan oleh peranti, tanpa
 * pembundaran.
 *
 * Ini keputusan yang disengajakan dan bukan terlepas pandang. Ketepatan penuh
 * bermakna setiap baris boleh menunjuk ke lokasi sebenar seseorang, jadi ia
 * bergantung sepenuhnya pada bacaan koleksi ini kekal tertutup: lihat
 * firestore.rules, di mana bacaan hanya dibenarkan untuk UID pentadbir
 * (salinan ADMIN_UIDS dalam .env).
 *
 * Jika bacaan awam pernah dibuka semula, atau data ini dieksport ke tempat
 * lain, ketepatan ini mesti diturunkan dahulu.
 */

const kunciHari = (d = new Date()) =>
  `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`;

const KUNCI_HARI = 'msolat_last_tracked_day';
const KUNCI_KOORDINAT = 'msolat_last_tracked_coords';

/**
 * Rekod lawatan hari ini sebagai satu peristiwa baharu.
 *
 * Dahulunya `setDoc(doc(db,'visits',uuid))` — satu dokumen bagi setiap
 * peranti, ditimpa setiap kali. Itu menjadikan koleksi ini jadual "kali
 * terakhir dilihat" dan bukan log: pertumbuhan mengikut minggu, pengguna
 * baharu berbanding berulang, dan pengekalan semuanya mustahil dijawab
 * kerana sejarahnya tidak pernah disimpan. Kini `addDoc`, dengan uuid
 * sebagai medan.
 *
 * Masih sekali sehari bagi setiap peranti — itu memberi sejarah harian yang
 * berguna tanpa satu baris bagi setiap muat halaman.
 *
 * Koordinat pilihan. Zon sahaja sudah memadai untuk merekod lawatan;
 * koordinat menyusul apabila ia memang tersedia.
 */
export function trackVisit(zone: string, koordinat?: { lat: number; lng: number }) {
  // Semakan localStorage di bawah dan penulisannya dipisahkan oleh await
  // addDoc. Halaman utama dan AkaunProvider memanggil fungsi ini serentak
  // semasa muat, jadi kedua-duanya lulus semakan sebelum salah satu sempat
  // menulis — satu lawatan menjadi dua baris dalam saat yang sama. Beratur
  // memastikan setiap panggilan menyemak selepas yang sebelumnya selesai.
  const giliran = antrian.then(() => tulisLawatan(zone, koordinat));
  antrian = giliran;
  return giliran;
}

let antrian: Promise<void> = Promise.resolve();

async function tulisLawatan(zone: string, koordinat?: { lat: number; lng: number }) {
  // UUID hanyalah profil pelayar: aplikasi yang dipasang, tetingkap peribadi
  // dan pemadaman ITP Safari semuanya menghasilkan yang baharu, jadi satu
  // orang boleh muncul beberapa kali dan tidak pernah boleh dipadankan
  // merentas peranti. UID Firebase kekal merentas kesemuanya — tetapi hanya
  // wujud untuk pengguna yang log masuk, jadi ia medan pilihan.
  const uid = auth.currentUser?.uid;
  const hariIni = kunciHari();
  const sudahHariIni = localStorage.getItem(KUNCI_HARI) === hariIni;
  const koordinatHariIni = localStorage.getItem(KUNCI_KOORDINAT) === hariIni;

  // Tulis sekali sehari, kecuali apabila koordinat tiba selepas baris hari ini
  // sudah ditulis tanpanya — baris itu berbaloi dinaik taraf.
  if (sudahHariIni && (!koordinat || koordinatHariIni)) return;

  try {
    const uuid = getOrCreateUUID();
    await addDoc(collection(db, 'visits'), {
      uuid,
      zone,
      timestamp: Timestamp.now(),
      ua: navigator.userAgent.slice(0, 400),
      sumber: 'web',
      ...(uid ? { uid } : {}),
      ...(koordinat ? { lat: koordinat.lat, lng: koordinat.lng } : {}),
    });
    localStorage.setItem(KUNCI_HARI, hariIni);
    if (koordinat) localStorage.setItem(KUNCI_KOORDINAT, hariIni);
  } catch { /* senyap */ }
}

/**
 * Rekod lawatan tanpa sekali-kali meminta kebenaran lokasi.
 *
 * Dipanggil dari AkaunProvider selepas keadaan auth diketahui — dipanggil
 * lebih awal, auth.currentUser masih null walaupun bagi pengguna yang log
 * masuk, jadi uid tidak akan pernah dirakam.
 * Koordinat hanya diambil jika kebenaran sudah diberi sebelum ini — gesaan
 * lokasi pada setiap muat halaman ialah harga yang terlalu mahal untuk satu
 * baris analitik.
 */
export async function trackVisitSenyap() {
  const zone = localStorage.getItem('msolat_zone_code') ?? '';
  if (localStorage.getItem(KUNCI_HARI) === kunciHari()) return;

  let koordinat: { lat: number; lng: number } | undefined;
  try {
    const izin = await navigator.permissions?.query({ name: 'geolocation' });
    if (izin?.state === 'granted') {
      koordinat = await new Promise((selesai, gagal) =>
        navigator.geolocation.getCurrentPosition(
          ({ coords }) => selesai({ lat: coords.latitude, lng: coords.longitude }),
          gagal,
          { timeout: 8000 }
        )
      );
    }
  } catch { /* tiada kebenaran, tiada koordinat — lawatan tetap direkod */ }

  await trackVisit(zone, koordinat);
}

/** Dari mana lawatan datang. Apl iOS dan Android menulis medan yang sama. */
export type Sumber = 'web' | 'ios' | 'android';

export type Visit = {
  uuid: string;
  /** UID Firebase, jika pelawat log masuk. */
  uid: string;
  lat: string;
  lng: string;
  zone: string;
  timestamp: string;
  ua: string;
  /** Baris sebelum medan ini wujud datang dari laman web sahaja. */
  sumber: Sumber;
};

const SUMBER_SAH: readonly string[] = ['web', 'ios', 'android'];

/** Log tambah-sahaja tumbuh tanpa had, jadi jangan muat turun semuanya. */
const HAD_LAWATAN = 2000;

/**
 * Dibaca terus dari klien. firestore.rules hanya membenarkan UID pentadbir,
 * jadi bagi orang lain panggilan ini ditolak dengan 'permission-denied'.
 *
 * Dahulunya melalui /api/pantau dengan Firebase Admin, tetapi laman kini
 * diterbitkan sebagai eksport statik tanpa laluan pelayan.
 */
export async function fetchVisits(): Promise<Visit[]> {
  let snap;
  try {
    snap = await getDocs(
      query(collection(db, 'visits'), orderBy('timestamp', 'desc'), limit(HAD_LAWATAN))
    );
  } catch (e) {
    throw new Error(
      (e as { code?: string }).code === 'permission-denied' ? 'tidak-dibenarkan' : 'gagal'
    );
  }
  return snap.docs.map(d => {
    const data = d.data();
    const masa = data.timestamp;
    return {
      uuid: String(data.uuid ?? ''),
      uid: data.uid ?? '',
      // Baris tanpa lokasi sah (apl tidak pernah menghantarnya); rentetan
      // kosong dan biarkan halaman memutuskan cara memaparkannya.
      lat: data.lat === undefined ? '' : String(data.lat),
      lng: data.lng === undefined ? '' : String(data.lng),
      zone: data.zone ?? '',
      ua: data.ua ?? '',
      timestamp: (masa instanceof Timestamp ? masa.toDate() : new Date(0)).toISOString(),
      sumber: SUMBER_SAH.includes(data.sumber) ? (data.sumber as Sumber) : 'web',
    };
  });
}
