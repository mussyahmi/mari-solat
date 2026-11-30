/**
 * Warna bar status dan kroma pelayar, sepadan dengan --background dalam
 * globals.css bagi setiap tema.
 *
 * Ia duduk dalam lib dan bukan di sebelah komponen penyelaras kerana tiga
 * tempat memerlukannya merentas sempadan pelayan/klien: eksport `viewport`
 * dalam susun atur akar (modul pelayan), skrip sebaris sebelum cat pertama,
 * dan komponen klien yang menyelaraskannya selepas itu. Mengimportnya dari
 * modul "use client" menyebabkan Next menggugurkan meta theme-color daripada
 * output SSR sepenuhnya.
 *
 * Nilai diambil daripada warna latar sebenar yang dikira pelayar, bukan
 * dianggar dengan tangan — nilai lama #0b1310 tidak sepadan dengan mana-mana
 * tema.
 *
 * Mengikut warna lalai (ungu, --rona 295). Pengguna yang memilih warna lain
 * masih mendapat bar status ungu muda; ia tidak dikira semula per aksen.
 */
export const WARNA_TEMA = {
  cerah: '#f6f4ff',
  gelap: '#0f0c17',
};
