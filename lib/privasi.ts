import type { Kamus } from '@/lib/bahasa';

/**
 * Tarikh dasar privasi berkuat kuasa, di satu tempat supaya halaman /privasi
 * dan notis di laman utama tidak tersasar. Naikkan tarikh ini setiap kali
 * dasar berubah dengan cara yang pengguna patut tahu, dan tulis ringkasan
 * baharu dalam RINGKASAN_PRIVASI. Tarikh tanpa ringkasan memberitahu orang
 * dasar berubah tetapi tidak apa yang berubah.
 *
 * Jaga selari dengan android/.../tetapan/Privasi.kt dan strings.xml.
 */
export const PRIVASI_BERKUAT = '2026-12-03';

/** Satu ayat tentang apa yang berubah, dipaparkan pada kad notis. */
export const RINGKASAN_PRIVASI: Kamus<string> = {
  ms: 'MariSolat kini mempunyai dasar privasi yang menerangkan data yang disimpan dan cara memadamkannya.',
  en: 'MariSolat now has a privacy policy explaining what is stored and how to delete it.',
};

export const KUNCI_PRIVASI_DILIHAT = 'msolat_privasi_dilihat';

export function privasiDilihat(): string | null {
  try { return localStorage.getItem(KUNCI_PRIVASI_DILIHAT); } catch { return null; }
}

export function tandaPrivasiDilihat() {
  try { localStorage.setItem(KUNCI_PRIVASI_DILIHAT, PRIVASI_BERKUAT); } catch { /* storan disekat */ }
}
