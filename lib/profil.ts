import type { User } from 'firebase/auth';

/**
 * Nama dan gambar daripada data Google terkini (diperbaharui setiap kali log masuk), dengan
 * profil Firebase sebagai sandaran. Profil Firebase disalin sekali sahaja semasa akaun dicipta,
 * jadi nama atau gambar yang ditukar di Google hanya kelihatan melalui data pembekal.
 */
export function profilAkaun(user: User): { nama: string | null; foto: string | null } {
  const google = user.providerData.find(p => p.providerId === 'google.com');
  return {
    nama: google?.displayName || user.displayName || null,
    foto: google?.photoURL || user.photoURL || null,
  };
}
