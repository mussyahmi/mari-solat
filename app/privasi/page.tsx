'use client';

import {
  BanIcon, DatabaseIcon, MailIcon, MapPinIcon, TrashIcon, UsersIcon, type LucideIcon,
} from 'lucide-react';
import PageShell from '@/components/PageShell';
import { useBahasa, useTeks } from '@/components/BahasaProvider';
import { BULAN } from '@/lib/bahasa';
import { PRIVASI_BERKUAT } from '@/lib/privasi';
import { palet } from '@/lib/aksen';
import { cn } from '@/lib/utils';

const EMEL = 'mussyahmi31@gmail.com';

type Bahagian = { tajuk: string; titik: string[] };

const ms = {
  tajuk: 'Dasar privasi',
  lede: 'Apa yang MariSolat simpan tentang anda, mengapa, dan bagaimana anda boleh memadamnya.',
  kemaskini: (t: string) => `Dikemas kini ${t}`,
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
        'Jika anda menyertai cabaran bulanan, statistik cabaran anda (seperti streak dan jumlah qada bulan itu) boleh dilihat oleh pengguna lain yang log masuk, bersama nama samaran anda.',
        'Mesej yang anda hantar dalam sembang Qada Solat boleh dibaca oleh pengguna lain yang log masuk, bersama nama samaran anda, bukan nama sebenar anda.',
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
        'Padam akaun dalam Tetapan (di laman web atau aplikasi Android dan iPhone) memadam rekod Tracker Ibadah dan Qada anda, nama samaran, mesej sembang dan akaun log masuk anda.',
        'Semua statistik lawatan laman web, dan penyertaan cabaran yang lebih lama daripada dua tahun, tidak dipadam secara automatik. Emel kami untuk memintanya dipadam.',
        'Anda boleh meminta pemadaman penuh dengan menghubungi kami di bawah.',
      ],
    },
  ] as Bahagian[],
  hubungi: 'Soalan tentang privasi?',
  hubungiIsi: 'Hubungi kami melalui emel:',
};
const en: typeof ms = {
  tajuk: 'Privacy policy',
  lede: 'What MariSolat keeps about you, why, and how you can delete it.',
  kemaskini: t => `Last updated ${t}`,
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
        "If you join the monthly challenge, your challenge stats (such as streak and that month's qada total) can be seen by other signed-in users, together with your nickname.",
        'Messages you send in the Qada Prayers chat can be read by other signed-in users, together with your nickname, not your real name.',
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
        'Delete account in Settings (on the website or in the Android and iPhone apps) removes your Ibadah Tracker and Qada records, nickname, chat messages and sign-in account.',
        'All website visit statistics, and challenge entries older than two years, are not deleted automatically. Email us to have them removed.',
        'You can ask for full deletion by contacting us below.',
      ],
    },
  ],
  hubungi: 'Questions about privacy?',
  hubungiIsi: 'Contact us by email:',
};
const TEKS = { ms, en };

const IKON: LucideIcon[] = [UsersIcon, DatabaseIcon, MapPinIcon, DatabaseIcon, BanIcon, TrashIcon];

export default function PrivasiPage() {
  const t = useTeks(TEKS);
  const { bahasa } = useBahasa();
  const [y, m, d] = PRIVASI_BERKUAT.split('-').map(Number);
  const tarikh = `${d} ${BULAN[bahasa][m - 1]} ${y}`;

  return (
    <PageShell tajuk={t.tajuk} lede={t.lede}>
      <div className="max-w-2xl space-y-4">
        <p className="text-sm text-muted-foreground">{t.kemaskini(tarikh)}</p>
        <p className="leading-relaxed">{t.pengenalan}</p>

        {t.bahagian.map((b, i) => {
          const p = palet(i);
          const Ikon = IKON[i];
          return (
            <section key={b.tajuk} className="kad space-y-3 p-5">
              <h2 className="flex items-center gap-3 font-semibold">
                <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', p.lembut, p.teks)}>
                  <Ikon className="size-5" />
                </span>
                {b.tajuk}
              </h2>
              <ul className="space-y-2">
                {b.titik.map(x => (
                  <li key={x} className="flex gap-3 text-sm leading-relaxed">
                    <span className={cn('mt-2 size-1.5 shrink-0 rounded-full', p.pekat)} aria-hidden />
                    {x}
                  </li>
                ))}
              </ul>
            </section>
          );
        })}

        <section className="kad flex items-center gap-3 p-5">
          <span className={cn('flex size-10 shrink-0 items-center justify-center rounded-2xl', palet(0).lembut, palet(0).teks)}>
            <MailIcon className="size-5" />
          </span>
          <div className="min-w-0">
            <h2 className="font-semibold">{t.hubungi}</h2>
            <p className="text-sm text-muted-foreground">
              {t.hubungiIsi}{' '}
              <a href={`mailto:${EMEL}`} className="font-medium text-primary underline-offset-4 hover:underline">
                {EMEL}
              </a>
            </p>
          </div>
        </section>
      </div>
    </PageShell>
  );
}
