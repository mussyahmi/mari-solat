import { GoogleAuthProvider, reauthenticateWithPopup, type User } from 'firebase/auth';
import { collection, doc, getDocs, query, where, writeBatch } from 'firebase/firestore';
import { db } from '@/firebase';
import { monthKey } from '@/lib/qada';

/**
 * Padam akaun dari laman web: port `PadamAkaun.kt` / `PadamAkaun.swift` supaya ketiga-tiga
 * klien memadam perkara yang sama. Urutan: tahun amalan, amalan, uzur, qada, moderation, kemudian
 * nama samaran, peserta cabaran (24 bulan) dan token, dan users/{uid} paling akhir
 * dan berasingan supaya kegagalan awal tidak meninggalkan akaun separuh dipadam. Akhirnya akaun
 * Firebase; jika log masuk terlalu lama, Google diminta mengesahkan semula sekali.
 */

export type HasilPadam = 'siap' | 'akaunKekal';

async function padamLaluan(laluan: string[]) {
  for (let i = 0; i < laluan.length; i += 500) {
    const b = writeBatch(db);
    laluan.slice(i, i + 500).forEach(l => b.delete(doc(db, l)));
    await b.commit();
  }
}

async function idDokumen(laluan: string) {
  return (await getDocs(collection(db, laluan))).docs.map(d => d.id);
}

async function idMilik(koleksi: string, uid: string) {
  return (await getDocs(query(collection(db, koleksi), where('uid', '==', uid)))).docs.map(d => `${koleksi}/${d.id}`);
}

export async function padamAkaun(user: User): Promise<HasilPadam> {
  const uid = user.uid;
  const u = `users/${uid}`;
  const amalan = await idDokumen(`${u}/amalan`);
  const laluan: string[] = [];
  for (const id of amalan) {
    for (const t of await idDokumen(`${u}/amalan/${id}/tahun`)) laluan.push(`${u}/amalan/${id}/tahun/${t}`);
  }
  for (const id of amalan) laluan.push(`${u}/amalan/${id}`);
  for (const id of await idDokumen(`${u}/uzur`)) laluan.push(`${u}/uzur/${id}`);
  laluan.push(`${u}/qada/counts`, `${u}/moderation/daily`);
  laluan.push(...await idMilik('aliases', uid));
  const kini = new Date();
  // Bulan depan juga: peranti lain mungkin berada dalam zon yang sudah masuk bulan baharu.
  for (let i = -1; i <= 24; i++) {
    laluan.push(`challenge/${monthKey(new Date(kini.getFullYear(), kini.getMonth() - i, 1))}/participants/${uid}`);
  }
  laluan.push(...await idMilik('fcm_tokens', uid));

  await padamLaluan(laluan);
  await padamLaluan([u]);

  try {
    await user.delete();
  } catch (e) {
    if ((e as { code?: string }).code !== 'auth/requires-recent-login') throw e;
    try {
      await reauthenticateWithPopup(user, new GoogleAuthProvider());
    } catch {
      return 'akaunKekal';
    }
    await user.delete();
  }
  return 'siap';
}
