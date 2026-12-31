import type { Kamus } from '@/lib/bahasa';

/**
 * Log perubahan MariSolat (/apa-baru). Terbaru di atas, SATU VERSI DAN SATU ENTRI SETIAP HARI (pelancaran pada tarikh yang sama berkongsi kedua-duanya); versi 1.x diringkaskan dalam satu
 * entri di hujung kerana ia merangkumi lebih 100 pelancaran kecil.
 *
 * Aliran kerja: setiap kali versi dinaikkan, tambah satu entri di sini
 * (versi sama seperti package.json) sebelum commit dan deploy.
 */
export type Entri = {
  versi: string;
  /** YYYY-MM-DD */
  tarikh: string;
  /** Tajuk ringkas pelancaran, jika ada. */
  tajuk?: Kamus<string>;
  /** Baharu: keupayaan baharu. Ditunjuk di bawah tajuk "Baharu". */
  perubahan: Kamus<string[]>;
  /** Pembaikan dan kemas: ditunjuk di bawah "Pembaikan". Sama seperti fix dalam KiraPoket. */
  baiki?: Kamus<string[]>;
};

export const CHANGELOG: Entri[] = [
  {
    versi: '2.8.2',
    tarikh: '2026-12-31',
    perubahan: { ms: [], en: [] },
    baiki: {
      ms: ['Jejak Ibadah: jika amalan gagal dimuatkan, halaman kini menunjukkan sebabnya dengan butang Cuba lagi, bukan senarai kosong', 'Pautan tukar zon pada kad langit kini lebih mudah diketik di telefon', 'Jejak Ibadah: kotak nama zikir kini jelas kelihatan apabila dipilih dengan papan kekunci, dan kotak zikir dibaca oleh pembaca skrin', 'Label Maghrib pada lengkung matahari tidak lagi menimpa garis', 'Halaman kini menunjukkan cincin fokus apabila dipilih dengan papan kekunci', 'Qada Solat: jika perubahan gagal disimpan, kiraan yang tersimpan dipaparkan semula', 'Qada Solat: kotak menaip baki kini dibaca oleh pembaca skrin dan jelas apabila dipilih dengan papan kekunci', 'Mengesan zon tanpa sambungan kini memberitahu sebab sebenar, bukan "tiada zon"', 'Arah Kiblat: jika lokasi gagal dikesan, halaman kini memberitahu sebab sebenar, bukan sekadar meminta izin', 'Arah Kiblat: jika kompas tidak dibenarkan di iPhone, halaman kini memberitahu anda', 'Arah Kiblat: butang Aktifkan kompas kini di bawah kompas, dan kompas muat dalam kadnya walaupun dizum', 'Baris menu tidak lagi menimpa ikon hujungnya apabila dizum', 'Tetapan kini juga ada di bawah halaman Lagi', 'Ikon Tasbih kini gelang manik, bukan bintang'],
      en: ['Ibadah Tracker: if your practices fail to load, the page now says so with a Try again button, instead of an empty list', 'The zone change link on the sky card is now easier to tap on phones', 'Ibadah Tracker: zikir name boxes now show clearly when chosen with the keyboard, and zikir boxes are read out by screen readers', 'The Maghrib label on the sun path no longer sits on the line', 'The page now shows a focus ring when chosen with the keyboard', 'Qada Prayers: if a change fails to save, your saved count is shown again', 'Qada Prayers: the balance box is now read out by screen readers and shows clearly when chosen with the keyboard', 'Detecting your zone without a connection now gives the real reason, not "no zone found"', 'Qibla Direction: if your location can\'t be found, the page now gives the real reason instead of only asking for permission', 'Qibla Direction: if the compass isn\'t allowed on iPhone, the page now tells you', 'Qibla Direction: the Enable compass button is now under the compass, and the compass fits its card even when zoomed in', 'Menu rows no longer run into their end icon when zoomed in', 'Settings is now also at the bottom of the More page', 'The Tasbih icon is now a ring of beads, not sparkles'],
    },
  },
  {
    versi: '2.8.1',
    tarikh: '2026-12-25',
    perubahan: {
      ms: ['Menu akaun kini menunjukkan gambar, nama dan e-mel akaun Google anda'],
      en: ['The account menu now shows your Google photo, name and email'],
    },
    baiki: {
      ms: ['Jejak Ibadah: baris lima waktu solat dan warna bulatannya kini lebih jelas, terutamanya dalam mod gelap', 'Semalam dan Esok kini menunjukkan bulatan solat dan satu pertiga malam, dan bertukar hari hanya menukar waktu, bukan seluruh halaman', 'Jejak Ibadah: nama amalan tidak lagi terpotong, dan butang Haid / Nifas turun ke bawah tajuk apabila ruang sempit', 'Menu akaun lebih kemas: setiap ikon dengan warnanya sendiri dan butang Log keluar seperti aplikasi'],
      en: ['Ibadah Tracker: the five daily prayer rows and their circle colours are now easier to see, especially in dark mode', 'Yesterday and Tomorrow now show the prayer circle and the last third of the night, and switching days only changes the times, not the whole page', 'Ibadah Tracker: practice names are no longer cut off, and the Haid / Nifas buttons move under the heading when space is tight', 'A tidier account menu: every icon has its own colour and the Sign out button matches the apps'],
    },
  },
  {
    versi: '2.8.0',
    tarikh: '2026-12-24',
    perubahan: {
      ms: ['Qada Solat: suis baharu menambah solat yang tidak ditanda dalam Jejak Ibadah ke qada secara automatik, dan mengeluarkannya apabila anda menandanya', 'Butang mod cerah / gelap kini di bar atas, sebelah ikon akaun'],
      en: ['Qada Solat: a new switch adds prayers you didn\'t tick in the Ibadah Tracker to qada automatically, and takes them out when you tick them', 'The light / dark button is now in the top bar, next to the account icon'],
    },
    baiki: {
      ms: ['Tab pertama kini Utama, dengan ikon rumah', 'Kad Status hari ini dibuang dari halaman utama', 'Jejak Ibadah: butang ubah pada setiap tajuk amalan, dan zikir tertutup pada mulanya', 'Pin dibuang daripada Amalan saya', 'Qada Solat dibuang daripada menu akaun', 'Kiraan qada tidak lagi hilang jika disimpan serentak dari dua peranti', 'Amalan saya: Membaca Al-Quran kini kekal di bawah amalan lalai yang lain, tanpa anak panah susun', 'Setiap bahagian kini dengan warnanya sendiri yang tetap, sama di menu, ikon dan kad', 'Butang di bar atas kini dijarakkan sama rata', 'Jejak Ibadah: baris lima waktu solat lebih kemas, hanya waktu semasa bergaris warna', 'Jejak Ibadah kini di alamat /jejak-ibadah; pautan lama masih berfungsi'],
      en: ['The first tab is now Home, with a house icon', 'The Today\'s status card is removed from the home page', 'Ibadah Tracker: an edit button on every practice heading, and zikir starts closed', 'The pin is removed from My practices', 'Qada Prayers is removed from the account menu', 'Qada counts are no longer lost when saved from two devices at once', 'My practices: Reading the Quran now stays under the other default practices, with no reorder arrows', 'Each section now has its own fixed colour, the same in the menu, icons and cards', 'The top bar buttons are now evenly spaced', 'Ibadah Tracker: tidier rows for the five daily prayers, with only the current prayer outlined in colour', 'The Ibadah Tracker is now at /jejak-ibadah; old links still work'],
    },
  },
  {
    versi: '2.7.0',
    tarikh: '2026-12-23',
    perubahan: {
      ms: ['Jejak Ibadah: butang + dan − pada Membaca Al-Quran kini turut menggerakkan "Bacaan terakhir" ke hujung muka surat seterusnya atau sebelumnya'],
      en: ['Ibadah Tracker: the + and − buttons on Reading the Quran now also move "Last read" to the end of the next or previous page'],
    },
    baiki: {
      ms: ['Nama amalan permulaan kini ikut bahasa yang anda pilih', 'Jejak Ibadah: nama setiap amalan kini di atas kadnya dan tidak lagi terpotong', 'Jejak Ibadah: Solat kini dalam satu kad, dengan butang Haid / Nifas di dalamnya', 'Kad Membaca Al-Quran lebih kemas: pengira kecil di sebelah tajuk dan "Bacaan terakhir" dalam satu baris', 'Bulatan hiasan yang berulang dibuang daripada kad Jejak Ibadah', 'Tetingkap Haid / Nifas dan senarai zikir lebih kemas dan sepadan dengan aplikasi', 'Butang Batal kini sama rupa di semua tetingkap'],
      en: ['Starter practice names now follow the language you choose', 'Ibadah Tracker: each practice name now sits above its card and is no longer cut off', 'Ibadah Tracker: Solat is now in one card, with the Haid / Nifas button inside it', 'A tidier Reading the Quran card: a small counter beside the title and "Last read" on one line', 'The repeated decorative circles are removed from Ibadah Tracker cards', 'The Haid / Nifas and zikir list windows are tidier and match the apps', 'Cancel buttons now look the same in every window'],
    },
  },
  {
    versi: '2.6.2',
    tarikh: '2026-12-22',
    perubahan: {
      ms: ['Ikon akaun di atas kanan kini membuka menu, juga tanpa log masuk: Tetapan, mod cerah atau gelap, Apa yang baru, Beri maklum balas dan Belanja kopi', 'Jejak Ibadah: butang Haid / Nifas boleh disembunyikan jika anda tidak memerlukannya, dan dipaparkan semula di Tetapan', 'Cari masjid berdekatan kini di Kiblat'],
      en: ['The account icon at the top right now opens a menu, even when signed out: Settings, light or dark mode, What\'s new, Give feedback and Buy me a coffee', 'Ibadah Tracker: the Haid / Nifas button can be hidden if you don\'t need it, and shown again in Settings', 'Find nearby mosques is now on Qibla'],
    },
    baiki: {
      ms: ['Bar bawah di telefon kini Hari ini, Ibadah, Qada, Kiblat dan Lagi', 'Mod cerah atau gelap kini ikut tetapan telefon atau komputer anda pada kali pertama', 'Zon yang anda pilih sendiri kekal sehingga anda menukarnya', 'Pilih zon di Hari ini kini membuka senarai zon terus di situ', 'Mesej lokasi lebih jelas apabila kebenaran tidak diberi atau zon tidak ditemui', 'Peringatan menunjukkan butang Cuba lagi jika gagal dimuat', 'Butang akaun kini menunjukkan huruf pertama nama anda', 'Qada Solat: butang lain dijeda seketika semasa menyimpan', 'Notis dasar privasi kini hanya untuk akaun yang log masuk, dan sekali ditutup ia tidak muncul lagi pada peranti lain', 'Jejak Ibadah: setiap waktu solat kini dengan warnanya sendiri', 'Zon kini sentiasa dipaparkan dengan nama rasminya, sama ada dikesan dari lokasi atau dipilih sendiri', 'Di telefon, tab Lagi kini membuka halaman penuh dengan semua ciri dikumpulkan, sama seperti aplikasi', 'Selepas Isyak, tab Esok kini menyorot Subuh sebagai waktu seterusnya', 'Beri maklum balas kini menerangkan papan maklum balas sebelum membukanya', 'Versi dan Dasar privasi kini di bahagian bawah Tetapan', 'Halaman Lagi lebih ringkas: Tetapan, Apa yang baru, maklum balas dan kopi kini dalam menu akaun', 'Hari ini: tarikh Masihi dan Hijrah kini sama lebar, sebelah-menyebelah', 'Status hari ini lebih selesa dibaca: tajuk lebih besar, ruang lebih lapang dan bar zikir lebih tebal', 'Di telefon, lembaran dari bawah tiada lagi butang X, sama seperti aplikasi: ketik di luar untuk menutupnya'],
      en: ['The bottom bar on phones is now Today, Tracker, Qada, Qibla and More', 'Light or dark mode now follows your phone or computer the first time', 'A zone you choose yourself stays until you change it', 'Choose zone on Today now opens the zone list right there', 'Clearer location messages when permission is not given or no zone is found', 'Reminders show a Try again button if they fail to load', 'The account button now shows the first letter of your name', 'Qada Prayers: other buttons pause briefly while saving', 'The privacy policy notice is now only for signed-in accounts, and once dismissed it will not show again on your other devices', 'Ibadah Tracker: each prayer now has its own colour', 'A zone now always shows its official name, whether it was detected from your location or chosen yourself', 'On phones, the More tab now opens a full page with every feature grouped, the same as the apps', 'After Isyak, the Tomorrow tab now highlights Subuh as the next prayer', 'Give feedback now explains the feedback board before opening it', 'The version and Privacy policy are now at the bottom of Settings', 'The More page is simpler: Settings, What\'s new, feedback and coffee are now in the account menu', 'Today: the Gregorian and Hijri dates now sit side by side at the same width', 'Today\'s status is easier to read: larger titles, more room and thicker zikir bars', 'On phones, sheets from the bottom no longer have an X button, the same as the apps: tap outside to close them'],
    },
  },
  {
    versi: '2.6.1',
    tarikh: '2026-12-21',
    perubahan: { ms: [], en: [] },
    baiki: {
      ms: ['Nafas Istighfar: butang Mula kini kelihatan tanpa menatal, dan anda boleh ketik bulatan untuk mula atau jeda', 'Nafas Istighfar: teks pada bulatan lebih mudah dibaca dalam mod gelap', 'Tasbih: butang Tolak dan Kosongkan kini kelihatan tanpa menatal', 'Bar atas lebih ringkas: bahasa dan mod cerah/gelap kini di Tetapan', 'Jejak Ibadah: mengubah amalan Membaca Al-Quran tidak lagi membuang penanda bacaan anda', 'Jejak Ibadah: bar kemajuan zikir kini kelihatan dalam mod gelap'],
      en: ['Istighfar Breathing: the Start button is now visible without scrolling, and you can tap the circle to start or pause', 'Istighfar Breathing: the text on the circle is easier to read in dark mode', 'Tasbih: the Subtract and Reset buttons are now visible without scrolling', 'A simpler top bar: language and light/dark are now in Settings', 'Ibadah Tracker: editing your Quran reading practice no longer removes your bookmark', 'Ibadah Tracker: the zikir progress bar is now visible in dark mode'],
    },
  },
  {
    versi: '2.6.0',
    tarikh: '2026-12-17',
    perubahan: {
      ms: ['Butang Haid / Nifas dalam Jejak Ibadah: tandakan tempoh uzur, dan Solat dikelabukan serta tidak dikira terlepas pada hari-hari itu'],
      en: ['Haid / Nifas button in Ibadah Tracker: mark your period, and Solat is greyed out and not counted as missed on those days'],
    },
    baiki: {
      ms: ['Cabaran Qada dan nama samaran dibuang. Qada Solat kini satu halaman, dan tiada apa-apa lagi dikongsi dengan pengguna lain', 'Satu Pertiga Malam: selepas waktunya berakhir, kiraan detik kini menunjukkan sifar'],
      en: ['The Qada Challenge and nicknames are removed. Qada Solat is now one page, and nothing is shared with other users any more', 'Last Third of the Night: once it has ended, the countdown now shows zero'],
    },
  },
  {
    versi: '2.5.0',
    tarikh: '2026-12-15',
    perubahan: {
      ms: ['Qada Solat dikemas kini serta-merta apabila anda mengubahnya pada peranti lain'],
      en: ['Qada Solat updates straight away when you change it on another device'],
    },
    baiki: {
      ms: [
        'Qada Solat menunjukkan butang Cuba lagi jika data gagal dimuat, bukan baki sifar',
        'Batal dalam Qada Solat hanya untuk log hari ini',
      ],
      en: [
        'Qada Solat shows a Try again button if your data fails to load, not a zero balance',
        'Undo in Qada Solat only applies to today\'s log',
      ],
    },
  },
  {
    versi: '2.4.2',
    tarikh: '2026-12-09',
    perubahan: { ms: [], en: [] },
    baiki: {
      ms: ['Selepas Isyak, Hari ini tidak lagi menyerlahkan Subuh yang sudah berlalu'],
      en: ['After Isyak, Today no longer highlights the Subuh that has already passed'],
    },
  },
  {
    versi: '2.4.1',
    tarikh: '2026-12-08',
    perubahan: { ms: [], en: [] },
    baiki: {
      ms: ['Sembang dibuang daripada Qada Solat'],
      en: ['Chat removed from Qada Solat'],
    },
  },
  {
    versi: '2.4.0',
    tarikh: '2026-12-07',
    perubahan: {
      ms: [
        'Ketik ikon profil untuk membuka akaun anda: nama samaran, Qada Solat dan Log keluar di satu tempat',
        'Pilih nama samaran baharu terus dari ikon profil. Ketik ikon putar untuk nama lain, nama sebenar anda tidak pernah ditunjuk kepada orang lain',
        'Laman web kini ada kad Akaun di Tetapan, termasuk Padam akaun',
        'Laman web kini ada mod Sistem, yang mengikut tetapan cerah atau gelap peranti anda',
      ],
      en: [
        'Tap the profile icon to open your account: nickname, Qada Solat and Sign out in one place',
        'Pick a new nickname right from the profile icon. Tap the refresh icon for another name, and your real name is never shown to others',
        'The website now has an Account card in Settings, including Delete account',
        'The website now has a System mode that follows the light or dark setting on your device',
      ],
    },
    baiki: {
      ms: [
        'Membuang zikir kini berlaku serta-merta dengan butang Buat asal selama beberapa saat, tanpa langkah pengesahan',
        'Mesej versi baharu tidak lagi menolak bar navigasi bawah keluar dari skrin di iPhone',
        'Hadis dalam Peringatan yang kadang-kadang gagal dimuatkan kini dimuatkan daripada sumber sandaran',
      ],
      en: [
        'Removing a zikir now happens straight away, with an Undo button for a few seconds instead of a confirm step',
        'The new version message no longer pushes the bottom navigation bar off the screen on iPhone',
        'Hadith in Reminders that sometimes failed to load now load from a backup source',
      ],
    },
  },
  {
    versi: '2.3.2',
    tarikh: '2026-12-06',
    perubahan: {
      ms: [
        'Cabaran Qada kini menunjukkan kemajuan anda sendiri dan jumlah bersama semua peserta, tanpa menyenaraikan kedudukan sesiapa',
        'Cincin kemajuan di kad langit menunjukkan berapa solat telah ditunaikan hari ini. Ketik untuk ke Jejak Ibadah',
      ],
      en: [
        'The Qada challenge now shows your own progress and the total everyone has made up together, without ranking anyone',
        'A progress ring on the sky card shows how many prayers you have done today. Tap it to open the Ibadah Tracker',
      ],
    },
    baiki: {
      ms: [
        'Solat yang sudah ditunaikan dan hari dalam jalur 30 hari kini ditanda dengan ikon, bukan warna sahaja',
        'Teks di atas latar berwarna kini lebih jelas dibaca, termasuk di Jejak Ibadah dan Arah Kiblat',
        'Butang dan pautan kecil kini lebih mudah diketik',
        'Senarai kosong dan mesej ralat kini menerangkan apa yang berlaku dan langkah seterusnya',
        'Butang padam kini berlabel, dan pengesahan menyebut apa yang akan dipadam dan apa yang kekal',
        'Notis privasi kini kad biasa, dan Hari ini hanya memaparkan satu permintaan pada satu masa',
        'Kiraan streak qada kini lebih memberi semangat apabila terlepas sehari dua',
        'Di laman web, butang ikon kecil lebih mudah diketik, teks Arab lebih seragam saiznya dan jarak antara kad lebih lega',
        'Anggaran tarikh siap qada kini dipaparkan kemas sebagai nombor dan tarikh, walaupun tempohnya bertahun-tahun',
        'Kad kini kekal sama rupa semasa ditatal: warna waktu di latar berada di bahagian atas halaman dan menatal pergi bersama kandungan',
        'Halaman dan senarai terus kelihatan tanpa animasi masuk',
        'Rangka semasa memuat kini sepadan dengan kandungan sebenar, jadi tiada apa yang melompat bila data sampai',
      ],
      en: [
        'Prayers you have done and days in the 30-day strip now show an icon, not just a colour',
        'Text on coloured backgrounds is now easier to read, including in the Ibadah Tracker and Qibla Direction',
        'Small buttons and links are now easier to tap',
        'Empty lists and error messages now explain what happened and what to do next',
        'Delete buttons are now labelled, and confirmations say what will be deleted and what stays',
        'The privacy notice is now a normal card, and Today shows only one request at a time',
        'The qada streak wording is now more encouraging when you miss a day or two',
        'On the website, small icon buttons are easier to tap, Arabic text sizes are more consistent and cards have a little more space between them',
        'The qada finish estimate now shows neatly as a number and a date, even when it is years away',
        'Cards now look the same while you scroll: the time-of-day colour sits at the top of the page and scrolls away with the content',
        'Pages and lists appear straight away with no entrance animation',
        'Loading placeholders now match the real content, so nothing jumps when the data arrives',
      ],
    },
  },
  {
    versi: '2.3.1',
    tarikh: '2026-12-05',
    perubahan: { ms: [], en: [] },
    baiki: {
      ms: [
        'Kemas reka bentuk di seluruh laman web supaya warna, butang dan jarak lebih seragam',
      ],
      en: [
        'Design tidy-up across the website so colours, buttons and spacing are more consistent',
      ],
    },
  },
  {
    versi: '2.3.0',
    tarikh: '2026-12-04',
    perubahan: {
      ms: [
        'Bar atas kini menjadi kaca beku apabila anda menatal, dan kembali biasa di bahagian paling atas halaman',
        'Semua tetingkap timbul, menu dan mesej kini kaca beku seperti iPhone, dan teks kekal mudah dibaca',
      ],
      en: [
        'The top bar now turns into frosted glass as you scroll, and returns to normal at the very top of the page',
        'Every pop-up, menu and message is now iPhone-style frosted glass, with text kept easy to read',
      ],
    },
    baiki: {
      ms: [
        'Bar navigasi bawah kini kekal saiz penuh semasa menatal, sama seperti iPhone, supaya setiap tab sentiasa mudah diketik',
        'Maklumat Dhuha, pemilih zon dan penanda bacaan Al-Quran kini muncul dari bawah skrin pada telefon',
        'Pemilih zon kini ada carian: taip nama daerah, negeri atau kod zon untuk terus menemuinya',
        'Dalam mod gelap, kad kini kelihatan timbul dan bukan tenggelam: kad lebih cerah, ada kilauan nipis di tepi atas, cahaya ungu di atas halaman lebih lembut, dan garis putih terang di sekeliling kad telah dibuang',
      ],
      en: [
        'The bottom navigation bar now stays full size while scrolling, just like iPhone, so every tab is always easy to tap',
        'Dhuha info, the zone picker and the Quran bookmark now slide up from the bottom of the screen on phones',
        'The zone picker now has search: type a district, state or zone code to find it straight away',
        'In dark mode, cards now look raised instead of sunken: they are lighter, have a faint highlight along the top edge, the purple glow at the top of the page is softer, and the bright white outline around cards is gone',
      ],
    },
  },
  {
    versi: '2.2.0',
    tarikh: '2026-12-03',
    perubahan: {
      ms: [
        'Bar navigasi bawah baharu berupa kaca seperti iPhone: ikon dengan label, penanda yang meluncur ke tab dipilih, dan mengecil menjadi satu butang apabila anda menatal ke bawah',
        'Halaman Dasar privasi: data yang kami simpan, siapa boleh melihatnya dan cara memadamnya. Dibuka dari Tetapan',
        'Notis kecil di halaman utama apabila dasar privasi berubah, dengan butang untuk membacanya',
      ],
      en: [
        'A new iPhone-style glass bottom navigation bar: icons with labels, a marker that slides to the chosen tab, and it shrinks to a single button as you scroll down',
        'Privacy policy page: what we store, who can see it and how to delete it. Opened from Settings',
        'A small notice on the home page when the privacy policy changes, with a button to read it',
      ],
    },
    baiki: {
      ms: [
        'Notifikasi tolak di laman web telah dibuang kerana tidak lagi dapat dihantar',
        'Nama "Jejak Ibadah" kini sama di menu dan di halaman',
        'Butang "Muat semula" bagi versi baharu kini memuat semula setiap tab MariSolat yang terbuka, dan berfungsi dengan betul apabila laman web ditambah ke skrin utama iPhone',
      ],
      en: [
        'Web push notifications have been removed, as they can no longer be sent',
        'The name "Ibadah Tracker" is now the same in the menu and on the page',
        'The "Refresh" button for a new version now refreshes every open MariSolat tab, and works properly when the website is added to your iPhone home screen',
      ],
    },
  },
  {
    versi: '2.1.1',
    tarikh: '2026-11-30',
    perubahan: {
      ms: [],
      en: [],
    },
    baiki: {
      ms: [
        'Warna tema lalai kini ungu, sepadan dengan logo MariSolat. Warna yang anda sudah pilih dalam Tetapan kekal',
        'Mengemas kini penanda bacaan Al-Quran tidak lagi terus membuka senarai surah',
        'Halaman Apa yang baru kini mengasingkan perubahan setiap versi kepada Baharu dan Pembaikan, dengan lima versi satu halaman supaya yang terkini tidak tenggelam',
        'Kad Apa yang baru dalam Tetapan kini hanya menunjukkan nombor versi',
      ],
      en: [
        'The default theme colour is now purple, to match the MariSolat logo. A colour you already chose in Settings stays',
        'Updating your Quran reading bookmark no longer opens the surah list straight away',
        'The What\'s new page now splits each version\'s changes into New and Fixes, five versions a page, so the latest is never buried',
        'The What\'s new card in Settings now shows just the version number',
      ],
    },
  },
  {
    versi: '2.1.0',
    tarikh: '2026-11-06',
    perubahan: {
      ms: [
        'Jejak Ibadah: jalur 30 hari dengan titik status. Tekan mana-mana hari untuk mengemas kini rekod yang terlupa',
        'Leret ke kiri atau kanan untuk bertukar hari dalam Jejak Ibadah',
        'Halaman utama: kad "Status hari ini" yang ringkas untuk solat, zikir dan Al-Quran. Kemas kini dibuat di Jejak Ibadah',
        'Halaman "Apa yang baru": log perubahan setiap versi',
        'Qada Solat lebih mudah: tekan "+1" untuk setiap qada yang selesai, tanpa borang atau butang Sahkan',
        'Kemajuan harian berbanding sasaran, contohnya "3 / 5 hari ini"',
        'Log perubahan kini merangkumi versi 1.x',
      ],
      en: [
        'Ibadah Tracker: a 30-day strip with status dots. Tap any day to update a forgotten record',
        'Swipe left or right to switch days in the Ibadah Tracker',
        'Home: a simple "Today\'s status" card for solat, zikir and Quran. Updates are made in the Ibadah Tracker',
        'New "What\'s new" page: a changelog for every version',
        'Easier Qada Solat: tap "+1" for each qada you finish, with no form or Confirm button',
        'Daily progress against your target, for example "3 / 5 today"',
        'The changelog now covers version 1.x',
      ],
    },
    baiki: {
      ms: [
        'Kad solat lebih padat',
        'Selepas Isyak, halaman utama kekal pada Hari ini dan mengira detik ke Subuh esok',
        'Hanya Al-Quran membawa baki ke hari berikutnya; amalan lain dinilai hari demi hari',
        'Baki qada hanya diubah melalui butang "Ubah baki", supaya tidak tertukar secara tidak sengaja',
        'Statistik qada dalam satu kad yang lebih padat',
        'Anggaran selesai tidak lagi memaparkan "12 bulan"',
        'Tarikh di halaman utama sebagai cip kecil di tengah, sama untuk Semalam, Hari ini dan Esok',
        'Lencana solat dalam Status hari ini kini sebaris',
      ],
      en: [
        'More compact prayer cards',
        'After Isyak, the home page stays on Today and counts down to tomorrow\'s Subuh',
        'Only the Quran carries a backlog forward; other practices are judged day by day',
        'The qada balance is only changed through "Edit balance", so it is never changed by accident',
        'Qada stats in one more compact card',
        'The estimated finish no longer shows "12 months"',
        'Dates on the home page as small centred chips, the same for Yesterday, Today and Tomorrow',
        'The prayer badges in Today\'s status now fit on one line',
      ],
    },
  },
  {
    versi: '2.0.0',
    tarikh: '2026-10-31',
    tajuk: { ms: 'MariSolat 2.0', en: 'MariSolat 2.0' },
    perubahan: {
      ms: [
        'Kad langit: kiraan detik ke waktu seterusnya dengan laluan matahari',
        'Jejak Ibadah: tanda solat 5 waktu, zikir selepas solat dan bacaan Al-Quran setiap hari, dengan Ringkasan pencapaian',
        'Al-Quran: baki dibawa ke hari berikutnya dan tanda bacaan terakhir',
        'Tambah amalan sendiri: sedekah, puasa sunat dan lain-lain',
        'Nafas Istighfar: bernafas perlahan sambil beristighfar, 30 saat atau 1 minit',
        'Peringatan harian: ayat Al-Quran dan hadis sahih mengikut topik, boleh dikongsi',
        'Pilihan warna tema, Bahasa Melayu dan English',
        'Logo mihrab baharu',
        'Pilihan saiz teks: Kecil, Sederhana atau Normal (Tetapan → Rupa)',
        'Kiraan detik kini menunjukkan saat',
        'Pratonton pautan baharu apabila MariSolat dikongsi di media sosial',
      ],
      en: [
        'Sky card: countdown to the next prayer with the path of the sun',
        'Ibadah Tracker: tick the five prayers, zikir after solat and Quran reading every day, with an Overview of your progress',
        'Quran: missed pages carry forward, plus a last-read bookmark',
        'Add your own practices: sedekah, sunnah fasts and more',
        'Istighfar Breathing: slow breathing with istighfar, 30 seconds or 1 minute',
        'Daily reminders: Quran verses and authentic hadith by topic, shareable',
        'Theme colour choice, Malay and English',
        'New mihrab logo',
        'Text size option: Small, Medium or Normal (Settings → Appearance)',
        'The countdown now shows seconds',
        'New link preview when MariSolat is shared on social media',
      ],
    },
    baiki: {
      ms: [
        'Getaran dibuang dari seluruh aplikasi',
        'Warna grid Ringkasan seragam untuk semua amalan',
        'Semalam dan Esok kini hanya memaparkan waktu solat',
        'Zikir lalai ialah 4 zikir asas selepas solat',
        'Logo kekal dalam warna biru lembut apa jua warna tema',
        'Nama amalan dipaparkan penuh pada skrin kecil',
        'Ikon sematan pada Solat dan Zikir dalam senarai amalan',
      ],
      en: [
        'Vibration removed across the app',
        'Overview grid colours are now the same for every practice',
        'Yesterday and Tomorrow now show prayer times only',
        'The default zikir list is the 4 basic zikir after solat',
        'The logo stays soft blue whatever theme colour is chosen',
        'Practice names show in full on small screens',
        'Pin icon on Solat and Zikir in the practice list',
      ],
    },
  },
  {
    versi: '1.x',
    tarikh: '2025-12-15',
    tajuk: { ms: 'MariSolat 1.x · Dis 2025 – Okt 2026', en: 'MariSolat 1.x · Dec 2025 – Oct 2026' },
    perubahan: {
      ms: [
        'Waktu solat harian untuk setiap zon JAKIM, dengan pengesanan zon automatik',
        'Halaman ilmu solat: rukun, syarat wajib, syarat sah dan pembatal solat',
        'Azan dan notifikasi tolak untuk setiap waktu solat',
        'Qada Solat: jejak solat tertinggal dengan anggaran tarikh selesai, cabaran bulanan dan sembang',
        'Kategori waktu solat dan satu pertiga malam',
        'Arah kiblat dengan kompas',
        'Waktu Imsak dan Dhuha',
        'Tasbih untuk mengira selawat dan zikir',
        'Boleh dipasang sebagai aplikasi di telefon',
      ],
      en: [
        'Daily prayer times for every JAKIM zone, with automatic zone detection',
        'Solat knowledge pages: pillars, conditions of obligation, conditions of validity and what invalidates prayer',
        'Azan and push notifications for each prayer time',
        'Qada Solat: track missed prayers with an estimated finish date, a monthly challenge and chat',
        'Prayer time categories and the last third of the night',
        'Qibla direction with a compass',
        'Imsak and Dhuha times',
        'Tasbih for counting selawat and zikir',
        'Installable as an app on your phone',
      ],
    },
  },
];
