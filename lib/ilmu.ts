// Kandungan ilmu (rukun dan syarat solat) yang dikongsi: web membaca terus
// dari sini, dan skrip `scripts/fixtur-natif.ts` menyalinnya sebagai JSON ke
// aplikasi iOS (ios/MariSolat/Resources/ilmu.json) dan Android
// (android/app/src/main/assets/ilmu.json). Jangan sunting JSON itu dengan tangan.
//
// Bentuk JSON (kunci disusun tetap, 2 ruang, baris baharu di hujung):
//   {
//     "rukun":       { "ms": Rukun,       "en": Rukun },
//     "syaratWajib": { "ms": SyaratWajib, "en": SyaratWajib },
//     "syaratSah":   { "ms": SyaratSah,   "en": SyaratSah },
//     "pembatal":    { "ms": Pembatal,    "en": Pembatal }
//   }
//   Setiap halaman: { tajuk, lede, ...nota halaman, senarai: [...] }.
//   Bilangan item dalam ms dan en sentiasa sama (13, 7, 5, 11).
//   rukun:       + semua, notaTamaninah; senarai: { name, type: "fi'li"|"qauli"|"qalbi", note?: "tama'ninah" }
//                (note hadir bermakna item itu bertanda * dan nota kaki notaTamaninah terpakai)
//   syaratWajib: + tonton, tajukVideo; senarai: { name, note? }
//   syaratSah:   + selepasTajuk, selepasIsi; senarai: { name, desc, quote?: { text, source } }
//   pembatal:    senarai: string[]
import type { Kamus } from '@/lib/bahasa';

export type JenisRukun = "fi'li" | 'qauli' | 'qalbi';
export type ItemRukun = { name: string; type: JenisRukun; note?: string };
export type ItemSyaratWajib = { name: string; note?: string };
export type ItemSyaratSah = {
  name: string;
  desc: string;
  quote?: { text: string; source: string };
};

type Halaman<Nota, Item> = { tajuk: string; lede: string } & Nota & { senarai: Item[] };

export type Ilmu = {
  rukun: Kamus<Halaman<{ semua: string; notaTamaninah: string }, ItemRukun>>;
  syaratWajib: Kamus<Halaman<{ tonton: string; tajukVideo: string }, ItemSyaratWajib>>;
  syaratSah: Kamus<Halaman<{ selepasTajuk: string; selepasIsi: string }, ItemSyaratSah>>;
  pembatal: Kamus<Halaman<object, string>>;
};

export const ILMU: Ilmu = {
  rukun: {
    ms: {
      tajuk: 'Rukun Solat',
      lede: 'Tiga belas perkara yang wajib dilakukan dalam solat. Tidak seperti senarai lain, rukun ini satu urutan: ia dilakukan mengikut susunan.',
      semua: 'Semua',
      notaTamaninah: '* tama\u2019ninah: berhenti seketika, sekadar menyebut subhanallah.',
      senarai: [
        { name: 'Berdiri bagi yang mampu', type: "fi'li" },
        { name: 'Niat', type: 'qalbi' },
        { name: 'Takbiratul Ihram (Allahu Akbar yang pertama)', type: 'qauli' },
        { name: 'Membaca surah Al-Fatihah', type: 'qauli' },
        { name: 'Rukuk dengan tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Iktidal dengan tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Sujud dengan tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Duduk di antara dua sujud dengan tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Duduk Tasyahhud Akhir', type: "fi'li" },
        { name: 'Membaca bacaan Tasyahhud Akhir', type: 'qauli' },
        { name: 'Selawat kepada Nabi Muhammad s.a.w. dalam Tasyahhud Akhir', type: 'qauli' },
        { name: 'Mengucapkan salam yang pertama', type: 'qauli' },
        { name: 'Tertib', type: 'qalbi' },
      ],
    },
    en: {
      tajuk: 'Pillars of Prayer',
      lede: 'The pillars of prayer: thirteen things that must be performed in every prayer. Unlike the other lists, these pillars form a sequence: they are performed in order.',
      semua: 'All',
      notaTamaninah: '* tama\u2019ninah: pausing briefly, for as long as it takes to say subhanallah.',
      senarai: [
        { name: 'Standing, for those who are able', type: "fi'li" },
        { name: 'Niat (intention)', type: 'qalbi' },
        { name: 'Takbiratul Ihram (the first Allahu Akbar)', type: 'qauli' },
        { name: 'Reciting Surah Al-Fatihah', type: 'qauli' },
        { name: 'Rukuk (bowing) with tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Iktidal (standing up from rukuk) with tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Sujud (prostration) with tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Sitting between the two sujud with tama\'ninah', type: "fi'li", note: "tama'ninah" },
        { name: 'Sitting for the final Tasyahhud', type: "fi'li" },
        { name: 'Reciting the final Tasyahhud', type: 'qauli' },
        { name: 'Selawat upon Prophet Muhammad s.a.w. in the final Tasyahhud', type: 'qauli' },
        { name: 'Saying the first salam', type: 'qauli' },
        { name: 'Tertib (performing the pillars in their proper order)', type: 'qalbi' },
      ],
    },
  },
  syaratWajib: {
    ms: {
      tajuk: 'Syarat Wajib Solat',
      lede: 'Tujuh syarat yang menjadikan solat wajib ke atas seseorang. Semuanya perlu dipenuhi serentak.',
      tonton: 'Tonton penerangan',
      tajukVideo: 'Penerangan syarat wajib solat',
      senarai: [
        { name: 'Islam' },
        { name: 'Baligh' },
        {
          name: 'Berakal',
          note: 'Tidak wajib untuk orang bodoh (lemah akal), orang gila, dan orang nyanyuk.',
        },
        { name: 'Suci daripada haid dan nifas bagi perempuan' },
        {
          name: 'Ada pendengaran dan penglihatan',
          note: 'Tidak wajib untuk orang pekak dan buta sejak lahir. Jika pekak atau buta sahaja, masih wajib solat.',
        },
        {
          name: 'Terjaga dan teringat',
          note: 'Tidak wajib untuk orang tertidur dan terlupa. Wajib qada selepas terjaga dan teringat.',
        },
        { name: 'Sampai seruan Islam' },
      ],
    },
    en: {
      tajuk: 'Obligation Conditions',
      lede: 'The conditions of obligation: seven conditions that make prayer obligatory upon a person. All of them must be met at the same time.',
      tonton: 'Watch the explanation (in Malay)',
      tajukVideo: 'Explanation of the conditions of obligation for prayer',
      senarai: [
        { name: 'Islam (being a Muslim)' },
        { name: 'Baligh (having reached puberty)' },
        {
          name: 'Berakal (being of sound mind)',
          note: 'Not obligatory for those who are feeble-minded (weak of intellect), insane, or senile.',
        },
        { name: 'For women, being free from haid (menstruation) and nifas (post-natal bleeding)' },
        {
          name: 'Having hearing and sight',
          note: 'Not obligatory for someone who has been both deaf and blind since birth. Someone who is only deaf or only blind must still pray.',
        },
        {
          name: 'Being awake and not forgetful',
          note: 'Not obligatory for someone who is asleep or has forgotten. Qada becomes obligatory once they wake up or remember.',
        },
        { name: 'The call of Islam has reached them' },
      ],
    },
  },
  syaratSah: {
    ms: {
      tajuk: 'Syarat Sah Solat',
      lede: 'Lima syarat yang menentukan sama ada solat itu sah. Jika satu tidak dipenuhi, solat perlu diulang.',
      selepasTajuk: 'Jika disedari selepas solat',
      selepasIsi:
        'Jika anda menyedari selepas selesai solat bahawa salah satu syarat ini tidak dipenuhi, ' +
        'contohnya ada najis pada sejadah, solat itu perlu diulang kerana ia tidak menepati ' +
        'syarat sah.',
      senarai: [
        {
          name: 'Suci daripada hadas besar dan kecil',
          desc: 'Seseorang itu telah berwuduk dan mandi hadas.',
          quote: {
            text: 'Allah SWT tidak menerima solat mereka yang berhadas sehingga dia berwudhu\'.',
            source: 'Hadis riwayat Imam Bukhari, No. 6954',
          },
        },
        {
          name: 'Suci badan, pakaian, dan tempat solat daripada najis',
          desc: 'Wajib suci pakaian dan tempat solat daripada najis, kecuali najis yang dimaafkan seperti darah yang sedikit atau kotoran yang melekat pada kaki. Najis yang dimaafkan tidak membatalkan solat.',
        },
        {
          name: 'Menutup aurat',
          desc: 'Aurat wanita ialah seluruh tubuh kecuali muka dan kedua tapak tangan. Aurat lelaki ialah antara pusat hingga lutut.',
          quote: {
            text: 'Wahai anak-anak Adam! Pakailah pakaian kamu yang indah berhias pada tiap-tiap kali kamu ke tempat ibadat (atau mengerjakan sembahyang).',
            source: 'Al-A\'raf: 31',
          },
        },
        {
          name: 'Menghadap kiblat',
          desc: 'Diwajibkan menghadap kiblat iaitu Kaabah.',
          quote: {
            text: 'Oleh itu palingkanlah mukamu ke arah Masjid Al-Haraam (tempat letaknya Kaabah).',
            source: 'Al-Baqarah: 144',
          },
        },
        {
          name: 'Yakin waktu solat telah masuk',
          desc: 'Yakin bahawa waktu solat fardu yang hendak dilaksanakan telah masuk.',
        },
      ],
    },
    en: {
      tajuk: 'Validity Conditions',
      lede: 'The conditions of validity: five conditions that determine whether a prayer is valid. If any one is not met, the prayer must be repeated.',
      selepasTajuk: 'If you realise after praying',
      selepasIsi:
        'If you realise after finishing a prayer that one of these conditions was not met ' +
        '(for example, there was najis on the prayer mat), the prayer must be repeated, because ' +
        'it did not meet the conditions of validity.',
      senarai: [
        {
          name: 'Being free from major and minor hadas',
          desc: 'The person has performed wuduk and mandi hadas (the obligatory bath).',
          quote: {
            text: 'Allah SWT does not accept the prayer of one who is in a state of hadas until he performs wuduk.',
            source: 'Hadith narrated by Imam Bukhari, No. 6954',
          },
        },
        {
          name: 'Body, clothing and place of prayer free from najis',
          desc: 'Clothing and the place of prayer must be free from najis, except for pardoned najis such as a small amount of blood or dirt stuck to the feet. Pardoned najis does not invalidate the prayer.',
        },
        {
          name: 'Covering the aurat',
          desc: 'A woman\'s aurat is her whole body except the face and both palms. A man\'s aurat is between the navel and the knees.',
          quote: {
            text: 'O children of Adam! Put on your fine adornment every time you go to a place of worship (or perform prayer).',
            source: 'Al-A\'raf: 31',
          },
        },
        {
          name: 'Facing the kiblat (qibla)',
          desc: 'It is obligatory to face the kiblat, that is, the Kaabah.',
          quote: {
            text: 'So turn your face towards Al-Masjid Al-Haraam (where the Kaabah stands).',
            source: 'Al-Baqarah: 144',
          },
        },
        {
          name: 'Being certain the prayer time has begun',
          desc: 'Being certain that the time for the obligatory (fardu) prayer you are about to perform has begun.',
        },
      ],
    },
  },
  pembatal: {
    ms: {
      tajuk: 'Pembatal Solat',
      lede: 'Sebelas perkara yang membatalkan solat. Jika salah satu berlaku, solat perlu diulang dari awal.',
      senarai: [
        'Keluar atau kedatangan hadas besar atau kecil.',
        'Berkata-kata dengan sengaja walau sedikit yang memberi faham, atau ketawa.',
        'Makan atau minum dengan sengaja.',
        'Melakukan pergerakan di luar rukun solat tiga kali berturut-turut (mutawaliyat).',
        'Berniat keluar dari solat (mufaraqah).',
        'Terkena najis yang tidak dimaafkan pada badan, pakaian, dan tempat solat.',
        'Beralih arah dari kiblat dengan sengaja (berpaling dada).',
        'Terbuka aurat dengan sengaja, atau tidak sengaja tetapi tidak segera ditutup.',
        'Berubah niat dari satu solat ke solat yang lain.',
        'Meninggalkan rukun solat.',
        'Murtad.',
      ],
    },
    en: {
      tajuk: 'Prayer Invalidators',
      lede: 'What invalidates prayer: eleven things that break a prayer. If any one of them happens, the prayer must be repeated from the beginning.',
      senarai: [
        'Incurring major or minor hadas.',
        'Speaking deliberately, even a little, in a way that conveys meaning, or laughing.',
        'Eating or drinking deliberately.',
        'Making movements outside the pillars of prayer three times in succession (mutawaliyat).',
        'Intending to leave the prayer (mufaraqah).',
        'Coming into contact with najis that is not pardoned, on the body, clothing or place of prayer.',
        'Deliberately turning away from the kiblat (turning the chest away).',
        'Exposing the aurat deliberately, or accidentally without covering it straight away.',
        'Changing the intention from one prayer to another.',
        'Leaving out a pillar (rukun) of prayer.',
        'Apostasy (murtad).',
      ],
    },
  },
};
