# Jawapan App Privacy App Store (iOS)

Dokumen ini ialah jawapan yang dicadangkan untuk bahagian "App Privacy" di App Store Connect. Borang itu dalam bahasa Inggeris, jadi jawapan ditulis dalam bahasa Inggeris. Semuanya diambil daripada kod aplikasi iOS (versi 1.0.0), `ios/MariSolat/PrivacyInfo.xcprivacy` dan halaman privasi web (`app/privasi/page.tsx`). Strukturnya mengikut `docs/android/keselamatan-data.md`. Semak semula jika kod berubah.

## Ringkasan (BM)

MariSolat tidak memaparkan iklan, tidak menjejak anda merentas aplikasi atau laman web, dan tidak menjual data. Waktu solat dan azan boleh digunakan tanpa log masuk. Jika anda log masuk dengan Google, rekod Jejak Ibadah disimpan di Firestore, hanya boleh dibaca oleh akaun anda, dan boleh dipadam dalam aplikasi (Tetapan, Padam akaun). Lokasi kasar dibaca pada telefon untuk mencari zon dan mengira arah kiblat; hanya koordinat kasar dihantar ke api.waktusolat.app untuk mencari zon.

## Basis for the answers

- Permissions and capabilities (`ios/project.yml`): `NSLocationWhenInUseUsageDescription` only (reduced accuracy requested, never "Always"), local notifications for the azan, Background Modes: `fetch` only. No camera, microphone, contacts, photos, Bluetooth or tracking permission (no ATT prompt, no `NSUserTrackingUsageDescription`).
- Network: prayer times and zone lookup from `api.waktusolat.app` (HTTPS); Firebase Authentication, Google Sign-In and Cloud Firestore (HTTPS) when signed in.
- Linked SDKs: `FirebaseAuth`, `FirebaseFirestore`, `GoogleSignIn`. No Firebase Analytics, no Crashlytics, no Firebase Messaging, no ads SDK, no third-party tracking.
- The iOS app does not write to the website's `visits` collection and sends no push tokens. Website visit statistics are web only.
- Azan notifications are scheduled locally on the phone. No notification content or token is sent to a server.

## Step 1: Data collection

"Do you or your third-party partners collect data from this app?" **Yes** (only when the user signs in, or when the user allows location).

"Tracking": **No.** The app does not use data to track users, so there is no ATT prompt. `NSPrivacyTracking` is `false` and there are no tracking domains.

## Step 2: Data types

| Apple data type | Collected | Linked to the user | Used for tracking | Purpose |
|---|---|---|---|---|
| Contact Info: Name | Yes (only when signed in) | Yes | No | App Functionality |
| Contact Info: Email Address | Yes (only when signed in) | Yes | No | App Functionality |
| Identifiers: User ID | Yes (only when signed in) | Yes | No | App Functionality |
| User Content: Other User Content | Yes (only when signed in) | Yes | No | App Functionality |
| Location: Coarse Location | Yes (optional) | No | No | App Functionality |

Notes on each row:

- **Name, email, user ID.** Received from Google through Firebase Authentication when the user signs in. Used to identify the account and show the user's name. Not used for ads, marketing or analytics.
- **Other User Content.** The Ibadah Tracker records: which prayers and habits the user ticked each day, with dates, and the user's own habit names. Stored in Cloud Firestore under the user's UID, readable only by that account (`firestore.rules`). Apple has no category for worship records, and these are not health data, so "Other User Content" is the closest honest fit. Do not declare Health and Fitness.
- **Coarse Location.** The app asks only for While Using, with reduced accuracy. It is read on the phone to find the nearest prayer zone and to calculate the Qibla bearing (calculated on the phone). Only the coarse coordinates are sent to `api.waktusolat.app` to look up the zone; MariSolat does not store them and does not link them to an account. The conservative choice is to declare it as collected, not linked, not tracking, App Functionality. Keep the web privacy page consistent.
- **Not collected:** precise location, financial info, health and fitness, sensitive info, contacts, messages, photos or videos, audio, browsing history, search history, device ID, advertising data, purchases, product interaction, crash data, performance data, other diagnostic data.

## Required-reason APIs (privacy manifest)

| API category | Reason | Why |
|---|---|---|
| UserDefaults | CA92.1 | The app reads and writes its own settings (zone, azan choices, language, colour) in its own defaults. |
| UserDefaults | 1C8F.1 | The app and the home-screen widget share those settings through the App Group `group.app.marisolat`. |

The widget extension has its own manifest with `1C8F.1` only, because it only reads the shared suite. The code does not read file timestamps, system boot time, disk space or active keyboards, so no other category is declared. Firebase and GoogleSignIn ship their own manifests, which Xcode merges into the privacy report.

## Data deletion

- **In the app:** Tetapan, Padam akaun (Delete account). This deletes the user's Ibadah Tracker records, Qada prayer counts (saved from the website), chat moderation counters, alias, chat messages, notification tokens, challenge entries from the last 24 months, and the sign-in account itself. This satisfies Apple's rule that apps with account creation must offer deletion inside the app.
- **On the web:** https://marisolat.web.app/privasi explains the same and how to request deletion.
- **What is kept after in-app deletion:** website visit statistics, and challenge entries older than two years. Both can be deleted on request by email to mussyahmi31@gmail.com.

## Other declarations

- Ads: **No, the app contains no ads.**
- Data sold: **No.**
- Sign in with Apple: the only sign-in is Google. Apple's guideline 4.8 asks for an equivalent privacy-preserving login option when a third-party login is the primary way to sign in. Signing in is optional here and not needed for the main features, but mention this in review notes if asked.
- Age rating: 4+ (no objectionable content).
- Privacy policy URL: https://marisolat.web.app/privasi
- Support and contact: mussyahmi31@gmail.com
