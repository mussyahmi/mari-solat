# Borang Keselamatan Data Google Play (Data safety)

Dokumen ini ialah jawapan yang dicadangkan untuk borang Data safety di Play Console. Borang itu dalam bahasa Inggeris, jadi jawapan ditulis dalam bahasa Inggeris. Semuanya diambil daripada kod aplikasi Android (versi 1.0.0) dan halaman privasi web (`app/privasi/page.tsx`). Semak semula jika kod berubah.

## Ringkasan (BM)

MariSolat tidak memaparkan iklan dan tidak menjual data. Waktu solat boleh digunakan tanpa log masuk. Jika anda log masuk dengan Google, rekod Jejak Ibadah disimpan di Firestore, hanya boleh dibaca oleh akaun anda, dan boleh dipadam dalam aplikasi (Tetapan, Padam akaun). Lokasi kasar dibaca hanya pada telefon untuk mencari zon JAKIM.

## Basis for the answers

- Permissions in `AndroidManifest.xml`: `POST_NOTIFICATIONS`, `ACCESS_COARSE_LOCATION`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. No fine location, no contacts, no storage, no microphone, no camera.
- Network: prayer times and zone lookup from `api.waktusolat.app` (HTTPS); Firebase Authentication and Cloud Firestore (HTTPS) when signed in.
- No ads SDK, no analytics SDK (no Firebase Analytics, no Crashlytics), no third-party tracking.
- The Android app does not write to the website's `visits` collection. Website visit statistics are web only.

## Section 1: Data collection and security

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | Yes |
| Is all of the user data collected by your app encrypted in transit? | Yes (HTTPS/TLS for all network calls) |
| Do you provide a way for users to request that their data is deleted? | Yes |

Account creation methods: OAuth (Sign in with Google). Signing in is optional.

## Section 2: Data types

### Collected

| Data type | Collected | Shared | Required or optional | Purpose |
|---|---|---|---|---|
| Personal info: Name | Yes | No | Optional (only when signed in) | App functionality, Account management |
| Personal info: Email address | Yes | No | Optional (only when signed in) | App functionality, Account management |
| Personal info: User IDs | Yes | No | Optional (only when signed in) | App functionality, Account management |
| Approximate location | Yes | Yes (see note) | Optional (permission can be refused) | App functionality |
| Health and fitness: Fitness info | See note below | No | Optional (only when signed in) | App functionality |

Notes on each row:

- **Name, email, user ID.** Received from Google through Firebase Authentication when the user signs in. Used to identify the account and show the user's name. Not used for ads or marketing.
- **Approximate location.** Only `ACCESS_COARSE_LOCATION` is requested. The location is read on the phone to find the nearest prayer zone. The coordinates are sent to `api.waktusolat.app` (the prayer times provider) only to look up the zone, and are not stored by MariSolat. Declare this as "Collected" with purpose App functionality. Because the coordinates go to a third-party service to provide the feature, the owner may declare it as "Shared" with the same purpose. Google's definitions exclude transfers to a service provider that processes data on the developer's behalf, so "Not shared" is also defensible. The conservative choice is "Shared, App functionality". Keep the privacy page consistent with whichever is chosen.
- **Ibadah Tracker records** (which prayers and habits the user ticked each day, with dates, and their own habit names). Stored in Cloud Firestore under the user's UID, readable only by that account. Google Play has no exact category for worship records. The closest are "Health and fitness: Fitness info" (habit tracking) or "App activity: Other user-generated content". The recommended answer is **App activity: Other user-generated content**, collected, not shared, optional, purpose App functionality. Do not declare Fitness info unless the reviewer asks.
- **Not collected:** precise location, financial info, health info, messages, photos and videos, audio, files, contacts, calendar, web browsing history, installed apps, device or other IDs (the app does not read the advertising ID), crash logs, diagnostics.

### Shared

No data is shared with third parties for their own purposes (advertising, analytics, data brokers). The only transfer is the coordinates to `api.waktusolat.app` described above, and Firebase (Google) as the processor that stores account and Firestore data.

## Section 3: Data deletion

- **In the app:** Tetapan, Padam akaun (Delete account). This deletes the user's Ibadah Tracker records, Qada counts, alias, chat messages, notification tokens, challenge entries from the last 24 months, and the sign-in account itself.
- **On the web:** https://marisolat.web.app/privasi explains the same and how to request deletion. Use this URL in the Play Console "Delete account URL" field.
- **What is kept after in-app deletion:** website visit statistics, and challenge entries older than two years. Both can be deleted on request by email to mussyahmi31@gmail.com.

## Other declarations

- Ads: **No, the app contains no ads.**
- Data sold: **No.**
- Target audience: general audience (not designed for children under 13).
- Privacy policy URL: https://marisolat.web.app/privasi
- Contact: mussyahmi31@gmail.com

## Reminder for the owner: Google sign-in on Play installs

After the first upload to Play with Play App Signing enabled, Google re-signs the app with its own key. Open Play Console, Setup, App signing, copy the **SHA-1 of the app signing key certificate**, and add it to the Firebase Android app (Project settings, Your apps, Add fingerprint). Also keep the upload key SHA-1 added. Without the Play app signing SHA-1, Google sign-in works on a sideloaded APK but fails for users who install from Play. Download the updated `google-services.json` afterwards if Firebase offers it (it usually does not change, but check).
