# MariSolat native apps (Android in Kotlin, iOS in Swift): design

Date: 2026-12-02
Status: draft, awaiting approval

## Intent

MariSolat is a Malaysian prayer times PWA (Next.js, Firebase). The owner wants native
Android and iOS apps for two reasons, in their words: **"something the website can't do,
and a better feel."**

The biggest thing the website can no longer do is deliver the azan. Push notifications
came from a server cron (`app/api/cron/azan`) that needs Firebase Blaze. Blaze lapsed on
30 Nov 2026, so nothing is sent now. A native app can schedule the azan on the phone
itself, which needs no server and works offline.

The website stays. It remains the place for everything the apps don't cover yet.

## Goals (version 1, chosen by the owner)

1. **Azan that always plays**, even when the app is closed or the phone is offline.
   It is scheduled locally on the phone, not by a server.
2. **Home screen widget** showing the next prayer and a countdown.
3. **A Qibla compass** that uses the phone's sensors directly.
4. **Fully offline** after the first load. Prayer times for the current month and the
   next are stored on the phone.

Plus the core screens: **Today** (prayer times), the **Ibadah Tracker** and **Settings**.

## Non-goals for version 1

- **Lock screen countdown** (iOS Live Activity, Android ongoing notification) and
  **ticking the tracker from a notification**: planned for version 2.
- **Pages that stay on the website**, linked from the app:
  - Qada Solat, including the challenge and chat
  - Daily reminders (Peringatan)
  - Nafas Istighfar and Tasbih
  - The ilmu solat pages
  - Prayer categories and ⅓ malam
  - What's new and /pantau
- **Creating and editing habits, and the Overview grid**: these stay on the website in
  version 1 (the builder's call, see below). The app shows and ticks every habit.
- **Server-sent FCM push**: the apps do not use FCM at all.
- **A shared code layer** (no Kotlin Multiplatform). The owner chose two fully separate
  apps.

## Anti-goals (a failure even if it technically works)

- An azan that fires at the wrong time, or not at all, after a reboot, a time zone
  change, a month rollover or days without opening the app.
- Habit data that diverges from the website for the same account, for example a tick on
  the phone that the web doesn't show, or a different Quran backlog number.
- Prayer times that differ from the website for the same zone and day.
- An app that looks like a wrapped website. The feel has to be native.
- Any em dash (—) in user-visible text. Owner rule; it "looks AI".

## Approaches considered

- **A. Two separate native apps in this repo (chosen).** `android/` (Kotlin, Jetpack
  Compose) and `ios/` (Swift, SwiftUI) sit next to the Next.js app. Each app has its own
  copy of the small logic layer, about 500 lines: prayer fetch and parse, zone lookup,
  the tracker evaluation and azan scheduling.
  - Pros: plain, standard toolchains. The Firestore data format and `firestore.rules`
    live in one repo, so one commit can change all three clients.
  - Con: a rule change must be made in three places.
- **B. Kotlin Multiplatform shared logic with native UI.** Rejected: the iOS build gets
  much more complex to save about 500 lines.
- **C. Like A, but in separate repos.** Rejected: data format changes would span three
  repos.

## Constraints

- **Toolchain.** This Mac has no Xcode and no Android Studio yet. It has only the
  Command Line Tools and no Java; 80 GB of disk is free. Setup step:
  - install Xcode from the App Store;
  - install Android Studio (or a JDK 17+ plus the command-line SDK);
  - create one emulator and one simulator.
- **Firebase stays on the free Spark plan.** Only Auth and Firestore are used, and both
  are fine on Spark. Register the Android and iOS apps in project `mari-solat` with
  `firebase apps:create` and add `google-services.json` and `GoogleService-Info.plist`.
  - The iOS plist is not secret, but keep both out of public screenshots.
  - The `.gitignore` decision is left to the builder; these files are normally committed.
- **Apple rules:**
  - An iOS app that offers Google sign-in must also offer **Sign in with Apple**
    (guideline 4.8). This needs the owner's Apple Developer account (USD 99 a year),
    Apple turned on in Firebase Auth, and a Services ID.
  - The account is also needed to run on a real iPhone for more than 7 days and to
    publish.
- **iOS notification limits:**
  - At most **64 pending local notifications** per app.
  - A notification sound plays for at most **30 seconds** and must be bundled as `.caf`,
    `.aiff` or `.wav`.
  - The bundled azans are 142 s (Subuh) and 232 s (standard), so iOS uses 30-second clips
    cut from them.
  - When the app is open in the foreground, it plays the full azan itself.
- **Android exact alarms:**
  - Exact timing needs `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`. Play allows
    `USE_EXACT_ALARM` only for alarm and clock style apps; prayer apps commonly qualify,
    but builder: if in doubt, use `SCHEDULE_EXACT_ALARM` and guide the user to the
    setting.
  - Alarms must be re-registered after reboot, time or time zone change, and app update.
  - The full azan plays through a short foreground service (media playback type) with a
    Stop action, on a notification channel per sound.
- **Data source** is `https://api.waktusolat.app`, the same as the web, so times match.
  The apps use the **monthly** endpoint `/v2/solat/{zone}?year=&month=`, which returns
  Unix timestamps for imsak, fajr, syuruk, dhuha, dhuhr, asr, maghrib and isha, plus the
  hijri date.
- **Dhuha and Imsak must match the website.** The web does not use the API's dhuha and
  imsak. It computes them in `lib/solat.ts` `binaWaktu()`:
  - imsak = fajr − 10 min
  - dhuha = syuruk + round((syuruk − fajr) / 3) minutes

  The apps must use the same formulas so the three clients agree.
- **Zones** come from `/zones` (the full list) and `/zones/{lat}/{lng}` (the nearest
  zone).
  - Manual choice wins over detection, as on the web (`lib/zoneState.ts`, Settings copy).
  - Zone choice is stored on the device only.

## What gets built

### Repo layout

```
android/   Gradle project, Kotlin, Jetpack Compose, Material 3, min SDK 26, target latest
ios/       Xcode project, Swift, SwiftUI, iOS 17+, a widget extension target
docs/superpowers/specs/  this document
```

`firebase.json` and `firestore.rules` are unchanged by this work. The Next.js app gets one
change: a **Sign in with Apple** button next to Google (see Accounts below).

### Screens (both apps, same structure)

A bottom tab bar with four tabs: **Hari ini**, **Jejak Ibadah**, **Kiblat**, **Tetapan**.

1. **Hari ini (Today)**
   - The countdown to the next prayer, with seconds, in a sky card like the web's
     `HeroLangit`. Native, not a copy of the SVG.
   - The eight times, with Hijri and Gregorian dates.
   - Yesterday and Tomorrow chips.
   - After Isyak it stays on Today and counts down to tomorrow's Subuh, as the web does.
   - A small "Status hari ini" row (solat, zikir, Quran) if signed in.
   - Links to the web pages listed in Non-goals.
2. **Jejak Ibadah (Ibadah Tracker)**
   - Sign in with Google (plus Apple on iOS).
   - Today's habits, sorted as on the web (`susunAmalan`): solat, then zikir, then the
     rest.
   - Tick the five prayers, the zikir checklist per prayer, and Quran pages with the
     backlog and the bookmark.
   - Tick or count any custom habit type (`sasaran`, `jadual`).
   - The 30-day strip with status dots; tap a past day to edit it. Swipe between days.
   - Default habits are auto-created if missing, the same as `pastikanLalai`.
3. **Kiblat (Qibla)**
   - The bearing from `lib/kiblat.ts` (great circle to the Kaabah).
   - A live compass:
     - Android: the rotation vector sensor.
     - iOS: `CLLocationManager` heading.
   - A calibration hint, and a clear "you're facing Qibla" state.
4. **Tetapan (Settings)**
   - Zone: detect, or choose from the list.
   - Azan on or off, globally and per prayer: Subuh, Zohor, Asar, Maghrib, Isyak.
   - Language: Bahasa Melayu (default) or English.
   - Theme colour: the same six hues as `lib/aksen.ts`, purple by default.
   - Light or dark mode.
   - Account.
   - App version, and a link to What's new on the web.

### Look and feel

- Follow the web's colourful style:
  - white rounded cards
  - the six-colour palette (`WARNA_WAKTU` fixes each prayer's colour)
  - pill-shaped controls
  - purple by default
  - the fixed "Sky" gradient mihrab logo (it does not follow the theme)
- Use native components, gestures, haptics-free interactions (vibration was removed on
  purpose) and system text sizing, in place of the web's three text size options.
- All text in Bahasa Melayu and English. The language follows the in-app setting, not
  the phone's language.
- No em dashes.

### Data and sync

- **Prayer times:**
  - Fetch the current month and the next for the chosen zone.
  - Store them on the device: Room or DataStore on Android, a JSON file or SwiftData on
    iOS (builder's call).
  - Refetch when the zone changes, when entering a new month, and opportunistically in
    the background.
  - Everything displays from the store, so the app works offline.
- **Ibadah Tracker:** the native Firebase SDKs with offline persistence on. The Firestore
  structure is exactly the web's, with no new fields:
  - `users/{uid}/amalan/{id}`: the `Amalan` type in `lib/amalan.ts`.
  - `users/{uid}/amalan/{id}/tahun/{yyyy}`: a map `{ "YYYY-MM-DD": LogHari }`, written
    with merge.
  - Port `nilai()`, `bakiSebelum()`, `kadarZikir()`, `slotLengkap()`, `dijadualkan()`,
    `adalahQuran()`, `adalahLalai()`, `susunAmalan()` and `unitPapar()` faithfully. The
    Hijri date uses Umm al-Qura with the same ±1 day offset correction against the API's
    hijri date as `lib/amalan.ts` `ofset()`.
- **Settings** (zone, azan, language, theme) are stored on the device only, the same as
  the web's localStorage. They do not sync between devices.

### Azan scheduling

- **Recompute after each of these:** app launch, zone change, azan setting change,
  reboot, time or time zone change, app update, a new month's data arriving, and a daily
  background refresh (WorkManager on Android, `BGAppRefreshTask` on iOS).
- **Android:** an exact alarm for each enabled prayer over the next 7 days.
  - When it fires, the receiver posts a notification ("Waktu Zohor", "Sudah masuk waktu
    Zohor.") and starts the azan service.
  - Subuh uses `azan-subuh.mp3`; the others use `azan-standard.mp3`.
  - The notification has a Stop action.
- **iOS:** `UNCalendarNotificationTrigger`s for the next N days of enabled prayers, kept
  under 64 in total (5 a day × 12 days = 60).
  - Each uses the 30-second clip (Subuh or standard) as its sound.
  - If the app is in the foreground at prayer time, it plays the full azan with a Stop
    button.
- **Notification text** is in the language chosen in the app at the time of scheduling,
  and the schedule is rebuilt when the language changes.

### Widget

- **Sizes:**
  - Small: next prayer name, time and a live countdown.
  - Medium: the same, plus today's five prayer times with the next one highlighted.
- **iOS:** a WidgetKit timeline with one entry per prayer boundary. The countdown uses
  `Text(date, style: .timer)`, so it ticks without reloads. It reads from an App Group
  shared store.
- **Android:** Jetpack Glance, updated at each prayer boundary by the same alarm
  machinery. The countdown uses a `Chronometer` (countdown mode) or shows the next time
  plus minutes remaining (builder's call; Glance limits live text).
- Tapping the widget opens Today.

## Accounts

- Same Firebase accounts on all three clients.
  - **Android:** Google sign-in.
  - **iOS:** Google and Apple sign-in.
  - **Web:** gains Apple sign-in. That way an account made with Apple on iPhone opens
    on the web too, and its tracker data shows everywhere.
- Firebase stays on "one account per email address". If Apple sign-in hits
  `account-exists-with-different-credential`, the client says "This email already uses
  Google. Sign in with Google", then links the Apple credential to that account. This
  applies to web and iOS alike.
- **Delete my account** (Settings): deletes `users/{uid}` and all subcollections, then the
  Auth user. The confirmation text says plainly that this also removes the data on the
  website.
  - There is no Cloud Function on Spark, so the client deletes the documents itself. It
    removes every `amalan/{id}/tahun/*` doc, then every `amalan/{id}`, then
    `users/{uid}`, then the Auth user.
  - It re-authenticates first if Firebase asks for it.
  - Qada, challenge and alias docs are deleted the same way where they belong to the uid.
- **Blocked until the Apple Developer account exists** (the owner hasn't paid yet):
  - Apple sign-in on iOS and on the web (Apple needs a Services ID and key).
  - Running on a real iPhone beyond free provisioning.
  - The App Store.

  Until then, iOS is built and tested on the simulator, signed in with Google.

## Azan behaviour

- **Respect the phone's silent and Do Not Disturb settings on both platforms.** On
  silent, the notification shows without sound.
  - **Android:** use a notification channel per azan sound with the default
    (notification) audio usage, not the alarm stream. The foreground playback service
    starts only when the ringer mode is normal and DND isn't blocking the channel.
  - **iOS:** standard notification sounds already behave this way.
- **The schedule window ends** after 12 days on iOS (the 64-notification cap) and 7 days
  on Android, and both rely on the stored months.
  - The last scheduled item is a quiet notification after the final azan in the window:
    "Buka MariSolat untuk meneruskan azan" / "Open MariSolat to keep the azan going".
  - On Android a daily WorkManager job normally extends the window first, so users
    rarely see it.

## Zone

- Detection runs only when the app is opened and the user hasn't chosen a zone
  manually. It uses foreground location only: "While Using" on iOS, coarse location on
  Android.
- **There is no background location.** A user who travels without opening the app keeps
  the old zone's times until they open it.
- **A manual zone holds until the user changes it**, unlike the web's 24-hour expiry. On
  the phone, the azan schedule depends on the zone being stable.
- Settings has a "Detect again" button that clears the manual choice.

## Analytics

- The apps do not write to `visits` in version 1. That keeps the store privacy forms to
  account data and approximate location used on the device only. App users won't appear
  on /pantau.

## Release

- **Build to store-ready standard from the start:**
  - account deletion
  - a privacy policy page on the web (`/privasi`, BM and EN)
  - the Play data-safety answers drafted in the repo
  - `SCHEDULE_EXACT_ALARM` with a guided prompt (safer in Play review than
    `USE_EXACT_ALARM`)
- **Android goes first and is completed end to end.** The owner can publish it once a
  Play Console account (USD 25, one time) exists.
- **iOS is built on the simulator in parallel or after Android,** and finished once the
  owner buys the Apple Developer membership.

## Decided by the owner

- On iPhone, offer Sign in with Apple, and add it to the website too, so every account
  works on all three clients.
- Respect silent and Do Not Disturb on both platforms.
- There is no Apple Developer account yet (not paid). Work that needs it waits.
- Native Kotlin (Android) and Swift (iOS), as two separate apps in this repo (Approach A).
- The goal is "something the website can't do and a better feel".
- Version 1 scope: azan scheduled on the phone, the home screen widget, a native Qibla
  compass, offline use, and the core screens.
- The lock screen countdown and acting from notifications wait for version 2.

## Calls made in this document (owner can overrule)

- Habit creation, editing and the Overview grid stay on the website in version 1.
- Qada, reminders, Istighfar, Tasbih and the ilmu pages stay on the website, linked from
  the app.
- Four tabs: Hari ini, Jejak Ibadah, Kiblat, Tetapan.
- System text size instead of the web's three options.
- Bundle and application ID `app.marisolat` on both platforms.
- Android minimum SDK 26 (Android 8); iOS minimum 17.
- Android builds first, then iOS. Android needs no paid account to test on a real phone.
- App version numbers start at 1.0.0, separate from the web's version.
- Store-ready from day one: account deletion, a privacy policy page and the data-safety
  answers.
- The zone is detected only when the app is opened, with no background location. A
  manual zone holds until changed.
- When the schedule window runs out, a quiet "open the app" notification.
- No `visits` tracking from the apps in version 1.
- Android exact alarms use `SCHEDULE_EXACT_ALARM` with a guided prompt.

## Left to the builder

- The persistence layer for cached prayer times on each platform.
- The internal architecture: ViewModel and MVVM on Android; Observable on iOS.
- The exact Glance countdown technique.
- How to cut and convert the 30-second iOS azan clips (for example `afconvert` to `.caf`;
  fade out at the end).
- The test approach for the ported logic. These should be unit tests that check the
  ported tracker functions give the same answers as `lib/amalan.ts` for shared fixtures,
  and that `binaWaktu`-equivalent output matches the web for a known zone and day.

## Owner actions needed along the way

1. Install Xcode and Android Studio, or approve that the builder installs the
   command-line Android SDK and JDK through Homebrew.
2. An Apple Developer account, to sign in with Apple, run on a real iPhone, and publish.
3. A Google Play Console account (USD 25 one time) to publish on Android.
4. Turn on Apple sign-in in Firebase Auth.
5. Add the Android app's SHA-1 fingerprint in the Firebase console for Google sign-in.
   The CLI can do this too.
