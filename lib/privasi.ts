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

/** Medan pada dokumen Firestore users/{uid}. */
export const MEDAN_PRIVASI_DILIHAT = 'privasiDilihat';

export type KeputusanPrivasi = 'tunjuk' | 'tanda' | 'tiada';

/**
 * Keputusan notis privasi. Hanya untuk akaun yang log masuk.
 * - tiada: jangan paparkan apa-apa (belum log masuk, akaun belum dimuat, atau sudah dilihat)
 * - tanda: tulis nilai ke akaun secara senyap (peranti ini sudah melihatnya, atau akaun baharu)
 * - tunjuk: paparkan notis
 * `akaun` ialah nilai pada akaun; undefined bermakna belum dimuat, null bermakna tiada.
 * `dicipta` ialah masa akaun dicipta (tarikh ISO atau masa).
 */
export function keputusanPrivasi(
  masuk: boolean,
  akaun: string | null | undefined,
  tempatan: string | null,
  dicipta: Date | null,
): KeputusanPrivasi {
  if (!masuk || akaun === undefined) return 'tiada';
  if (akaun === PRIVASI_BERKUAT) return 'tiada';
  if (tempatan === PRIVASI_BERKUAT) return 'tanda';
  if (dicipta && !Number.isNaN(dicipta.getTime()) && dicipta.getTime() >= Date.parse(PRIVASI_BERKUAT + 'T00:00:00Z')) return 'tanda';
  return 'tunjuk';
}

export function tandaPrivasiDilihat() {
  try { localStorage.setItem(KUNCI_PRIVASI_DILIHAT, PRIVASI_BERKUAT); } catch { /* storan disekat */ }
}

/**
 * Kandungan halaman /privasi, dikongsi dengan aplikasi iOS dan Android melalui
 * privasi.json (scripts/fixtur-natif.ts). Ubah di sini sahaja.
 */
export const EMEL_PRIVASI = 'mussyahmi31@gmail.com';

export type BahagianPrivasi = { tajuk: string; titik: string[] };

const ms = {
  tajuk: 'Dasar privasi',
  kemaskini: (t: string) => `Dikemas kini ${t}`,
  lede: 'Apa yang MariSolat simpan tentang anda, mengapa, dan bagaimana anda boleh memadamnya.',
    pengenalan:
    'Dasar ini meliputi laman web MariSolat dan aplikasi MariSolat untuk Android dan iPhone. Kami tidak menjual data anda dan tidak memaparkan iklan.',
  bahagian: [
    {
      tajuk: 'Akaun anda',
      titik: [
        'Log masuk menggunakan akaun Google atau Apple melalui Firebase Authentication. Kami menerima ID akaun, nama dan emel anda.',
        'Anda boleh menggunakan waktu solat tanpa log masuk. Log masuk hanya diperlukan untuk ciri yang menyimpan data anda, seperti Tracker Ibadah dan Qada Solat.',
      ],
    },
    {
      tajuk: 'Data yang disimpan dalam akaun anda',
      titik: [
        'Rekod Tracker Ibadah dan bilangan solat qada anda disimpan di Firestore. Ia peribadi dan hanya akaun anda yang boleh membacanya.',
      ],
    },
    {
      tajuk: 'Lokasi',
      titik: [
        'Lokasi digunakan untuk mencari zon waktu solat anda dan arah kiblat. Anda boleh menolak kebenaran lokasi dan memilih zon sendiri.',
        'Dalam aplikasi Android dan iPhone, lokasi hanya dibaca pada telefon anda. Aplikasi hanya menghantar koordinat anda kepada api.waktusolat.app untuk mencari zon, dan tidak menyimpannya. Arah kiblat dikira pada telefon anda. Laman web berbuat demikian juga, dan turut merekodnya dalam statistik lawatan jika anda telah memberi kebenaran lokasi kepadanya (lihat di bawah).',
        'Ikut lokasi semasa berjalan: jika anda menghidupkannya, aplikasi Android menyemak lokasi anggaran anda kira-kira sekali setiap dua jam walaupun aplikasi ditutup, dan widget iPhone menyemaknya apabila widget dikemas kini. Tujuannya hanya supaya zon, widget dan waktu azan kekal betul apabila anda berjalan. Koordinat dihantar kepada api.waktusolat.app sahaja untuk mencari zon, dan tidak disimpan. Ia tidak berjalan jika anda memilih zon sendiri, dan anda boleh mematikannya di Tetapan atau menarik balik kebenaran lokasi pada bila-bila masa.',
        'Zon yang anda pilih disimpan pada peranti anda. Zon juga disertakan dalam statistik lawatan yang diterangkan di bawah.',
      ],
    },
    {
      tajuk: 'Statistik lawatan di laman web',
      titik: [
        'Laman web merekod satu lawatan setiap hari bagi setiap peranti untuk kami memahami penggunaan. Rekod ini mengandungi zon, masa, pengecam rawak pelayar anda, jenis pelayar anda, dan ID akaun jika anda log masuk.',
        'Jika anda telah memberi kebenaran lokasi kepada laman web, koordinat lokasi peranti anda turut direkod. Laman web tidak akan meminta kebenaran lokasi hanya untuk statistik ini.',
        'Rekod ini tidak boleh dibaca dari aplikasi atau laman web. Hanya pentadbir MariSolat yang dapat melihatnya.',
      ],
    },
    {
      tajuk: 'Perkara yang tidak kami lakukan',
      titik: [
        'Tiada iklan.',
        'Kami tidak menjual atau berkongsi data anda dengan pengiklan.',
        'Kami tidak menjejak anda merentas aplikasi atau laman lain.',
      ],
    },
    {
      tajuk: 'Memadam data anda',
      titik: [
        'Padam akaun dalam Tetapan (di laman web atau aplikasi Android dan iPhone) memadam rekod Tracker Ibadah dan Qada anda dan akaun log masuk anda.',
        'Semua statistik lawatan laman web tidak dipadam secara automatik. Emel kami untuk memintanya dipadam.',
        'Anda boleh meminta pemadaman penuh dengan menghubungi kami di bawah.',
      ],
    },
  ] as BahagianPrivasi[],
  hubungi: 'Soalan tentang privasi?',
  hubungiIsi: 'Hubungi kami melalui emel:',
};
const en: typeof ms = {
  tajuk: 'Privacy policy',
  kemaskini: t => `Last updated ${t}`,
  lede: 'What MariSolat keeps about you, why, and how you can delete it.',
    pengenalan:
    'This policy covers the MariSolat website and the MariSolat apps for Android and iPhone. We do not sell your data and we do not show ads.',
  bahagian: [
    {
      tajuk: 'Your account',
      titik: [
        'You sign in with a Google or Apple account through Firebase Authentication. We receive your account ID, name and email.',
        'You can use prayer times without signing in. Signing in is only needed for features that save your data, such as the Ibadah Tracker and Qada Prayers.',
      ],
    },
    {
      tajuk: 'Data stored in your account',
      titik: [
        'Your Ibadah Tracker records and qada prayer counts are stored in Firestore. They are private and only your account can read them.',
      ],
    },
    {
      tajuk: 'Location',
      titik: [
        'Location is used to find your prayer time zone and the Qibla direction. You can decline the location permission and pick your zone yourself.',
        'In the Android and iPhone apps, location is only read on your phone. The app only sends your coordinates to api.waktusolat.app to look up your zone, and does not store them. The Qibla direction is worked out on your phone. The website does the same, and also records them in visit statistics if you have given it location permission (see below).',
        'Follow my location when travelling: if you turn it on, the Android app checks your approximate location about once every two hours even when the app is closed, and the iPhone widget checks it when the widget refreshes. This is only to keep your zone, widget and azan times right when you travel. The coordinates are sent only to api.waktusolat.app to look up your zone, and are not stored. It does not run if you picked your zone yourself, and you can turn it off in Settings or remove the location permission at any time.',
        'The zone you choose is kept on your device. The zone is also included in the visit statistics described below.',
      ],
    },
    {
      tajuk: 'Visit statistics on the website',
      titik: [
        'The website records one visit per day per device so we can understand usage. A record holds the zone, the time, a random identifier for your browser, your browser type, and your account ID if you are signed in.',
        "If you have already given the website location permission, your device's location coordinates are recorded too. The website will not ask for location just for these statistics.",
        'These records cannot be read from the app or the website. Only the MariSolat admin can see them.',
      ],
    },
    {
      tajuk: 'What we do not do',
      titik: [
        'No ads.',
        'We do not sell or share your data with advertisers.',
        'We do not track you across other apps or sites.',
      ],
    },
    {
      tajuk: 'Deleting your data',
      titik: [
        'Delete account in Settings (on the website or in the Android and iPhone apps) removes your Ibadah Tracker and Qada records and sign-in account.',
        'Website visit statistics aren\'t deleted automatically. Email us to have them removed.',
        'You can ask for full deletion by contacting us below.',
      ],
    },
  ],
  hubungi: 'Questions about privacy?',
  hubungiIsi: 'Contact us by email:',
};
export const DASAR_PRIVASI = { ms, en };
