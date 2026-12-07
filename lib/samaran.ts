import {
  collection, doc, getDoc, getDocs, query, where, writeBatch,
} from 'firebase/firestore';
import { db } from '@/firebase';
import { generateAlias, kunciBulanCabaran } from '@/lib/qada';

/**
 * Nama samaran: nama awanama pengguna dalam Cabaran Qada dan sembangnya. Nama sebenar tidak
 * pernah dipaparkan. Dikongsi oleh /qada-solat dan butang akaun di kepala (dan dicerminkan
 * oleh aplikasi Android dan iOS, yang menulis dokumen yang sama).
 */

/** Nama samaran yang belum diambil sesiapa (15 cubaan), atau satu nama rawak jika semua diambil. */
export async function cariSamaranBebas(): Promise<string> {
  for (let i = 0; i < 15; i++) {
    const calon = generateAlias();
    const snap = await getDoc(doc(db, 'aliases', calon));
    if (!snap.exists()) return calon;
  }
  return generateAlias();
}

/**
 * Simpan [baru] sebagai nama samaran [uid] dalam satu kelompok: daftar nama, profil, peserta
 * cabaran bulan ini dan mesej sembang lama. 'diguna' jika orang lain sudah memilikinya.
 * Ralat rangkaian dilempar.
 */
export async function simpanSamaran(uid: string, lama: string, baru: string): Promise<'ok' | 'diguna'> {
  const sedia = await getDoc(doc(db, 'aliases', baru));
  if (sedia.exists() && sedia.data().uid !== uid) return 'diguna';

  const batch = writeBatch(db);
  if (lama && lama !== baru) {
    const snapLama = await getDoc(doc(db, 'aliases', lama));
    if (snapLama.exists()) batch.delete(doc(db, 'aliases', lama));
  }
  batch.set(doc(db, 'aliases', baru), { uid });
  batch.set(doc(db, 'users', uid), { alias: baru }, { merge: true });

  for (const bulan of kunciBulanCabaran()) {
    const peserta = doc(db, 'challenge', bulan, 'participants', uid);
    if ((await getDoc(peserta)).exists()) batch.update(peserta, { alias: baru });
  }

  const sembang = await getDocs(query(collection(db, 'chat'), where('uid', '==', uid)));
  sembang.forEach(d => batch.update(d.ref, { alias: baru }));

  await batch.commit();
  return 'ok';
}
