import type { Kamus } from '@/lib/bahasa';

/**
 * Warna tema pilihan pengguna.
 *
 * Setiap pilihan hanya menukar --rona dalam globals.css; setiap token lain
 * diterbitkan daripadanya. Ungu ialah lalai kerana ia warna logo MariSolat,
 * dan disenaraikan dahulu dalam pemilih.
 */
export const AKSEN = [
  { id: 'ungu', rona: 295, nama: { ms: 'Ungu', en: 'Purple' } },
  { id: 'biru', rona: 255, nama: { ms: 'Biru', en: 'Blue' } },
  { id: 'teal', rona: 200, nama: { ms: 'Teal', en: 'Teal' } },
  { id: 'hijau', rona: 162, nama: { ms: 'Hijau', en: 'Green' } },
  { id: 'merah', rona: 355, nama: { ms: 'Merah jambu', en: 'Pink' } },
  { id: 'jingga', rona: 55, nama: { ms: 'Jingga', en: 'Orange' } },
] as const satisfies readonly { id: string; rona: number; nama: Kamus<string> }[];

export type Aksen = (typeof AKSEN)[number]['id'];

export const KUNCI_AKSEN = 'msolat_aksen';
/** Warna tanpa atribut data-aksen, iaitu --rona asal dalam globals.css. */
export const LALAI: Aksen = 'ungu';
export const PERISTIWA_AKSEN = 'msolat-aksen';

export function aksenSemasa(): Aksen {
  try {
    const simpan = localStorage.getItem(KUNCI_AKSEN);
    if (AKSEN.some(a => a.id === simpan)) return simpan as Aksen;
  } catch {
    /* storan disekat */
  }
  return LALAI;
}

export function tetapkanAksen(a: Aksen) {
  try { localStorage.setItem(KUNCI_AKSEN, a); } catch { /* storan disekat */ }
  if (a === LALAI) delete document.documentElement.dataset.aksen;
  else document.documentElement.dataset.aksen = a;
  window.dispatchEvent(new Event(PERISTIWA_AKSEN));
}

/** Dijalankan sebaris sebelum cat pertama supaya tiada kelipan warna lalai. */
export const SKRIP_AKSEN = `try{var a=localStorage.getItem('${KUNCI_AKSEN}');if(a&&a!=='${LALAI}')document.documentElement.dataset.aksen=a}catch(e){}`;

/**
 * Enam warna palet (--w1 … --w6 dalam globals.css). Kelas ditulis penuh
 * supaya Tailwind menjananya.
 */
export const PALET = [
  { pekat: 'bg-w1', teks: 'text-w1', lembut: 'bg-w1-lembut', css: 'var(--w1)' },
  { pekat: 'bg-w2', teks: 'text-w2', lembut: 'bg-w2-lembut', css: 'var(--w2)' },
  { pekat: 'bg-w3', teks: 'text-w3', lembut: 'bg-w3-lembut', css: 'var(--w3)' },
  { pekat: 'bg-w4', teks: 'text-w4', lembut: 'bg-w4-lembut', css: 'var(--w4)' },
  { pekat: 'bg-w5', teks: 'text-w5', lembut: 'bg-w5-lembut', css: 'var(--w5)' },
  { pekat: 'bg-w6', teks: 'text-w6', lembut: 'bg-w6-lembut', css: 'var(--w6)' },
] as const;

/**
 * Warna seragam Jejak Ibadah — warna tema pengguna sendiri, supaya senarai
 * amalan kelihatan sekata dan tidak berwarna-warni seperti halaman utama.
 */
export const PALET_UTAMA = { pekat: 'bg-primary', teks: 'text-primary', lembut: 'bg-accent', css: 'var(--primary)' } as const;

/** Kecerunan lembut warna tema — rona digeser sedikit supaya ia hidup, bukan rata. */
export const GRADIEN_UTAMA = gradienPastel('var(--primary)');

/**
 * Kecerunan pastel bagi satu warna: lebih cerah dan kurang pekat daripada
 * warna asal, dengan rona digeser sedikit supaya ia terasa ceria, bukan rata.
 */
export function gradienPastel(css: string) {
  return `linear-gradient(135deg, oklch(from ${css} calc(l + 0.2) calc(c * 0.75) calc(h - 30)), oklch(from ${css} calc(l + 0.08) calc(c * 0.9) h))`;
}

/** Jalur ringkasan harian: pelangi pastel merah jambu → ungu muda → biru langit. */
export const GRADIEN_PELANGI = 'linear-gradient(120deg, var(--w4-lembut), var(--w1-lembut) 50%, var(--w6-lembut))';
export const GRADIEN_PELANGI_PEKAT = 'linear-gradient(90deg, var(--w4), var(--w1), var(--w6))';

/**
 * Warna tetap setiap bahagian (indeks ke dalam PALET). Menu, kepala halaman dan
 * tajuk di Utama membaca dari sini, di web, iOS dan Android. Bahagian bersebelahan
 * dalam menu tidak berkongsi warna. Lihat DESIGN.md, "Warna bahagian".
 */
export const WARNA_SEKSYEN: Record<string, number> = {
  '/': 0, '/kategori-solat': 4, '/satu-pertiga-malam': 5, '/arah-kiblat': 2, '/qada-solat': 3,
  '/jejak-ibadah': 1, '/peringatan': 0, '/tasbih': 4, '/istighfar': 5,
  '/rukun-solat': 0, '/syarat-wajib-solat': 1, '/syarat-sah-solat': 2, '/pembatal-solat': 3,
};

export const palet = (i: number) => PALET[((i % PALET.length) + PALET.length) % PALET.length];

/** Warna palet bagi satu bahagian (laluan dalam lib/nav.ts). */
export const paletSeksyen = (href: keyof typeof WARNA_SEKSYEN) => palet(WARNA_SEKSYEN[href] ?? 0);

/**
 * Warna tetap bagi setiap waktu, dikongsi oleh setiap halaman supaya Subuh
 * sentiasa ungu, Maghrib sentiasa merah jambu, dan seterusnya. Indeks ke
 * dalam PALET.
 */
export const WARNA_WAKTU = {
  imsak: 5, subuh: 0, syuruk: 4, dhuha: 4, zohor: 1, asar: 2, maghrib: 3, isyak: 5,
} as const;
