/**
 * Senarai zikir Tasbih: satu-satunya sumber untuk web, iOS dan Android.
 * scripts/fixtur-natif.ts menjananya sebagai tasbih.json untuk kedua-dua aplikasi.
 */

export type Preset = {
  id: string;
  name: string;
  arabic?: string;
  target: number; // 0 = no target / freeform
};

export const PRESETS: Preset[] = [
  { id: 'selawat',        name: 'Selawat',           arabic: 'اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ', target: 100 },
  { id: 'subhanallah',    name: 'Subhanallah',       arabic: 'سُبْحَانَ ٱللَّٰهِ',              target: 33  },
  { id: 'alhamdulillah',  name: 'Alhamdulillah',     arabic: 'ٱلْحَمْدُ لِلَّٰهِ',              target: 33  },
  { id: 'allahuakbar',    name: 'Allahu Akbar',      arabic: 'ٱللَّٰهُ أَكْبَرُ',               target: 34  },
  { id: 'lailaha',        name: 'La ilaha illallah', arabic: 'لَا إِلٰهَ إِلَّا ٱللَّٰهُ',         target: 100 },
  { id: 'istighfar',      name: 'Astaghfirullah',    arabic: 'أَسْتَغْفِرُ ٱللَّٰهَ',            target: 100 },
  { id: 'hawqala',        name: 'La hawla wa la quwwata illa billah', arabic: 'لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِٱللَّٰهِ', target: 100 },
  { id: 'bebas',          name: 'Bebas',                                                                  target: 0   },
];
