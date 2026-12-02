# MariSolat Android App (v1) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A native Android MariSolat app with four tabs (Hari ini, Jejak Ibadah, Kiblat, Tetapan) that:
- schedules the azan on the phone,
- has a home screen widget and a sensor compass,
- works offline,
- shares Ibadah Tracker data with the website through the same Firebase accounts.

It also adds a `/privasi` page to the website.

**Architecture:** A single Gradle module, `android/app`, with package `app.marisolat`.
- **Pure Kotlin logic** (prayer times, zones, tracker rules, azan schedule) lives in plain classes with JVM unit tests. These are tested against fixtures generated from the website's own TypeScript, so the two cannot drift.
- **Android glue** wraps that logic:
  - Compose screens
  - Firestore and Auth repositories
  - AlarmManager receivers and a playback service
  - a Glance widget
  - WorkManager

  Each piece is a thin layer that calls the pure layer.
- **Dependency injection** is manual, through one `AppContainer`.

**Tech Stack:**
- Kotlin 2.x, Jetpack Compose (BOM) with Material 3, Navigation Compose
- kotlinx.serialization and OkHttp
- DataStore (Preferences)
- Firebase BoM (auth and firestore), Credential Manager with `googleid`
- Play Services Location (fused, coarse)
- WorkManager, Glance AppWidget
- JUnit 4 and kotlinx-coroutines-test

**Spec:** `docs/superpowers/specs/2026-12-02-apl-natif-design.md`

## Global Constraints

- applicationId and package: `app.marisolat`. minSdk 26, target and compile at the latest stable SDK. `versionName "1.0.0"`, `versionCode 1`.
- All user-visible text in Bahasa Melayu (default, `res/values/`) and English (`res/values-en/`). The language follows the in-app setting through `AppCompatDelegate.setApplicationLocales`, not the phone's language.
- **No em dash (U+2014) in any user-visible string.** Comments are fine.
- Prayer data comes only from `https://api.waktusolat.app`:
  - month: `/v2/solat/{zone}?year=Y&month=M`
  - zone list: `/zones`
  - nearest zone: `/zones/{lat}/{lng}`
- Times are interpreted in `Asia/Kuala_Lumpur`, never the device time zone.
- Imsak and Dhuha are computed, not taken from the API:
  - imsak = fajr − 10 min
  - dhuha = syuruk + round((syuruk − fajr) / 3) min, in whole minutes (seconds ignored)
- Firestore format is exactly the web's; no new fields:
  - `users/{uid}/amalan/{id}`
  - `users/{uid}/amalan/{id}/tahun/{yyyy}` = `{ "YYYY-MM-DD": LogHari }`, written with merge
- Azan:
  - respects silent and DND (notification audio usage, not the alarm stream)
  - Subuh uses `azan-subuh.mp3`, the others `azan-standard.mp3`
  - prayers: subuh, zohor, asar, maghrib, isyak
- No `visits` writes, no FCM, no background location. A manual zone holds until changed.
- No vibration anywhere (removed from the web on purpose).
- Theme:
  - six hues: ungu 295 (default), biru 255, teal 200, hijau 162, merah 355, jingga 55
  - prayer colours fixed by `WARNA_WAKTU` (imsak w6, subuh w1, syuruk w5, dhuha w5, zohor w2, asar w3, maghrib w4, isyak w6), counting w1 to w6 from 1
  - logo gradient fixed at `#38bdf8 → #818cf8 → #e879f9`
- Never commit `marisolat-promo/`.

## Review Focus

1. **Phone set to a non-Malaysian time zone** (a traveller, or a mis-set clock zone). Displayed times and alarms must still be the MYT prayer instants. Test in Task 2 (parse) and Task 7 (schedule).
2. **Month rollover offline.** On the last day of the month after Isyak, with no network, Today must still show tomorrow's Subuh countdown from the stored next month. Test in Task 3.
3. **A Quran backlog that started in a previous year.** `nilai()` must read logs across year documents (`tahun/2025` and `tahun/2026`) to get the same backlog as the web. Test in Task 5 (fixture spanning a year boundary).
4. **The zikir list changed after a day was logged.** The stored `n` wins over the current item count, as on the web. Test in Task 5 (fixture case).
5. **Azan disabled for some prayers while alarms are already scheduled.** Old alarms must be cancelled, not just left out of the new set. Test in Task 7 (`PenjadualAzan` cancels the ids missing from the new plan).

---

### Task 0: Toolchain and empty app that builds

**Files:**
- Create:
  - `android/settings.gradle.kts`, `android/build.gradle.kts`, `android/gradle/libs.versions.toml`
  - `android/app/build.gradle.kts`, `android/app/src/main/AndroidManifest.xml`
  - `android/app/src/main/java/app/marisolat/MainActivity.kt`, `android/app/src/main/java/app/marisolat/MariSolatApp.kt`
  - `android/app/google-services.json` (from Firebase)
  - `android/.gitignore` (`build/`, `.gradle/`, `local.properties`, `*.jks`)
- Test: `android/app/src/test/java/app/marisolat/AsapTest.kt`

**Interfaces:**
- Produces: a `MariSolatApp : Application` holding `lateinit var container: AppContainer` (filled in later tasks), and a `MainActivity` with Compose `setContent`.

- [ ] **Step 1:** Install the toolchain. Run `brew install --cask android-studio`. Run `brew install openjdk@17` if Studio's bundled JBR isn't usable from the shell. Install the SDK platform, build-tools and an API 35 emulator image through `sdkmanager`.
  - Pass: `java -version` prints 17 or later, and `$ANDROID_HOME/platform-tools/adb version` runs.
- [ ] **Step 2:** Register the app in Firebase. Run `firebase apps:create android "MariSolat Android" --package-name app.marisolat --project mari-solat`, then `firebase apps:sdkconfig android <appId> > android/app/google-services.json`. Add the debug keystore's SHA-1 (from `keytool -list -v -keystore ~/.android/debug.keystore -storepass android`) with `firebase apps:android:sha:create <appId> <sha1>`.
- [ ] **Step 3:** Create the Gradle project. It uses the Kotlin Android, Compose, serialization and google-services plugins, Compose BOM and Material 3, and a `unitTests.isReturnDefaultValues = true` testOptions. Add a Gradle wrapper (`gradle wrapper` through Studio's Gradle, or copy one in).
- [ ] **Step 4:** Write `AsapTest.kt` with `@Test fun berjalan() = assertEquals(4, 2 + 2)`.
- [ ] **Step 5:** Run `cd android && ./gradlew testDebugUnitTest assembleDebug`.
  - Pass: BUILD SUCCESSFUL, and `app/build/outputs/apk/debug/app-debug.apk` exists.
- [ ] **Step 6:** Commit: `git add android && git commit -m "feat(android): rangka projek Android"`

---

### Task 1: Parity fixtures generated from the website's TypeScript

**Files:**
- Create: `scripts/fixtur-natif.ts`
- Create (generated): `android/app/src/test/resources/fixtur/amalan.json`, `android/app/src/test/resources/fixtur/solat-SGR01-2026-12.json`

**Interfaces:**
- Produces: `amalan.json`, shaped `{ hariIni: string, kes: Array<{ nama: string, amalan: Amalan, log: LogTahun, dari: string, hingga: string, jangka: { petak: Record<string, Petak>, bakiMasuk: Record<string, number>, bakiSebelumHariIni: number } }> }`.
  - `Amalan`, `LogTahun` and `Petak` are the types in `lib/amalan.ts`.
  - The `log` is the merge of every year doc, keyed by date.
- Produces: `solat-SGR01-2026-12.json`, the raw v2 month response, saved verbatim.

- [ ] **Step 1:** Write `scripts/fixtur-natif.ts`. It imports `nilai`, `bakiSebelum` and the types from `@/lib/amalan`, and builds at least these cases with `hariIni = "2026-12-02"`:
  1. `quran-baki`: a Quran `sasaran` habit, target 2, `mula` 2026-11-20, with short days and one overpaid day (a `qada` petak).
  2. `quran-rentas-tahun`: `mula` 2025-12-28; logs on 2025-12-29 and 2026-01-02; grid from 2026-11-03.
  3. `sedekah-tanpa-baki`: a non-Quran `sasaran` habit; must show no `bakiMasuk` carry.
  4. `zikir-n-lama`: 4 items now; some days logged with `n: 6`.
  5. `solat-separa`: days with 0, 3 and 5 prayers.
  6. `jadual-hari`: Monday and Thursday only.
  7. `jadual-hijri`: days 13, 14 and 15 of each Hijri month.
  8. `masa-depan`: the range extends to 2026-12-05.

  Hijri offset: run with no cache, so offset 0. The Kotlin side must also accept a 0 offset in tests (see Task 5).
- [ ] **Step 2:** Run `npx tsx scripts/fixtur-natif.ts`, then save the month fixture with `curl -s "https://api.waktusolat.app/v2/solat/SGR01?year=2026&month=12" > android/app/src/test/resources/fixtur/solat-SGR01-2026-12.json`.
  - Pass: both files exist; `amalan.json` has 8 cases, each with a non-empty `jangka.petak`.
- [ ] **Step 3:** Commit: `git add scripts/fixtur-natif.ts android/app/src/test/resources/fixtur && git commit -m "test: fixtur pariti web untuk aplikasi natif"`

---

### Task 2: Prayer times model and API parsing

**Files:**
- Create: `android/app/src/main/java/app/marisolat/solat/Waktu.kt`, `android/app/src/main/java/app/marisolat/solat/ApiSolat.kt`
- Test: `android/app/src/test/java/app/marisolat/solat/WaktuTest.kt`

**Interfaces:**
- Produces:
  - `enum class Waktu { IMSAK, SUBUH, SYURUK, DHUHA, ZOHOR, ASAR, MAGHRIB, ISYAK }` and `val WAKTU_FARDU = listOf(SUBUH, ZOHOR, ASAR, MAGHRIB, ISYAK)`
  - `val MYT: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")`
  - `data class WaktuHari(val tarikh: LocalDate, val hijri: String, val masa: Map<Waktu, Instant>)` with `fun pada(w: Waktu): Instant`
  - `fun binaBulan(json: String): List<WaktuHari>`: parses the v2 response; imsak and dhuha are computed per the Global Constraints
  - `class ApiSolat(http: OkHttpClient, asas: String = "https://api.waktusolat.app")`, with `suspend fun bulan(zon: String, tahun: Int, bulan: Int): String` (raw body), `suspend fun senaraiZon(): List<Zon>` and `suspend fun zonTerdekat(lat: Double, lng: Double): Zon`
  - `@Serializable data class Zon(val jakimCode: String, val negeri: String, val daerah: String)`

- [ ] **Step 1: Write the failing test.** `binaBulan_SGR01_2Dis2026_samaDenganWeb` reads the fixture and takes day 2. Formatted in MYT as `HH:mm`, it asserts:
  - IMSAK 05:43, SUBUH 05:53, SYURUK 07:02
  - DHUHA **07:25** (the formula; the API says 07:27, and the web shows 07:25)
  - ZOHOR 13:05, ASAR 16:28, MAGHRIB 19:03, ISYAK 20:17

  It also asserts `hijri == "1448-06-22"` and that the list has 31 days.
- [ ] **Step 2: Write the failing test.** `binaBulan_takBergantungZonMasaPeranti` sets `TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"))` and asserts the same SUBUH formatted in MYT (05:53) and `tarikh == LocalDate.of(2026,12,2)`. Restore the default in `@After`.
- [ ] **Step 3:** Run `./gradlew testDebugUnitTest --tests '*WaktuTest*'`.
  - Expect: FAIL (unresolved `binaBulan`).
- [ ] **Step 4:** Implement `Waktu.kt` and `ApiSolat.kt`. Throw `IOException` when `status` isn't OK or the HTTP code isn't 2xx.
- [ ] **Step 5:** Run the same command.
  - Expect: PASS.
- [ ] **Step 6:** Commit: `feat(android): waktu solat dari API v2, imsak dan dhuha ikut formula web`

---

### Task 3: Offline prayer store (current and next month)

**Files:**
- Create: `android/app/src/main/java/app/marisolat/solat/StorWaktu.kt`
- Test: `android/app/src/test/java/app/marisolat/solat/StorWaktuTest.kt`

**Interfaces:**
- Consumes: `ApiSolat.bulan` and `binaBulan` (Task 2).
- Produces:
  - `class StorWaktu(dir: File, ambil: suspend (zon: String, tahun: Int, bulan: Int) -> String)`
    - Files are `dir/waktu-{zon}-{yyyy}-{mm}.json`, holding the raw body.
  - `suspend fun segarkan(zon: String, hariIni: LocalDate)`: fetches the current and next month if missing (always refetches the current month on a zone change), and keeps going if one fetch fails.
  - `fun hari(zon: String, tarikh: LocalDate): WaktuHari?`: from disk only.
  - `fun julat(zon: String, dari: LocalDate, bilHari: Int): List<WaktuHari>`: the days available from disk only.

- [ ] **Step 1: Write the failing tests.**
  1. `hari_dariCakera_tanpaRangkaian`: seed the fixture file, use an `ambil` that throws, and assert `hari("SGR01", 2026-12-02)!!.pada(SUBUH)` is 05:53 MYT.
  2. `segarkan_ambilBulanIniDanDepan`: on 2026-12-31, record the calls and assert `(SGR01,2026,12)` and `(SGR01,2027,1)`.
  3. `julat_rentasBulan`: with Dec and Jan both on disk, `julat(…, 2026-12-31, 2)` returns 2 days, and the second is 2027-01-01.
  4. `segarkan_gagalSatu_simpanYangLain`: the Jan fetch throws; Dec is still written.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*StorWaktuTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement `StorWaktu`. Write atomically (temp file, then rename) so a killed process never leaves half a JSON.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5:** Commit: `feat(android): simpan waktu dua bulan untuk luar talian`

---

### Task 4: Settings and zone choice

**Files:**
- Create: `android/app/src/main/java/app/marisolat/tetapan/Tetapan.kt`, `android/app/src/main/java/app/marisolat/tetapan/PilihZon.kt`
- Test: `android/app/src/test/java/app/marisolat/tetapan/PilihZonTest.kt`

**Interfaces:**
- Produces:
  - `data class Tetapan`:

    ```kotlin
    data class Tetapan(
        val zon: String?, val namaZon: String?, val zonManual: Boolean,
        val azanAktif: Boolean, val azanWaktu: Set<Waktu>,   // default: all five fardu
        val bahasa: String /* "ms" | "en" */, val aksen: String /* "ungu" default */,
        val gelap: Boolean?                                   // null = follow system
    )
    ```

  - `class StorTetapan(ds: DataStore<Preferences>)` with `val aliran: Flow<Tetapan>` and `suspend fun ubah(f: (Tetapan) -> Tetapan)`
  - `fun putuskanZon(semasa: Tetapan, dikesan: Zon?): Tetapan?`: pure. Returns null when there's no change. It never overrides when `zonManual`, and applies `dikesan` otherwise.
  - `fun pilihManual(t: Tetapan, z: Zon) = t.copy(zon = z.jakimCode, namaZon = z.daerah, zonManual = true)` and `fun kesanSemula(t: Tetapan) = t.copy(zonManual = false)`

- [ ] **Step 1: Write the failing tests.**
  - `manual_takDitindih`: manual WLY01 plus a detected SGR01 gives null.
  - `auto_ditukar`: a non-manual WLY01 plus a detected SGR01 gives zone SGR01 with `zonManual = false`.
  - `sama_tiadaPerubahan`: detected equals current gives null.
  - `kesanSemula_buangManual`
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*PilihZonTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement. DataStore keys use the prefix `msolat_` (mirroring the web's names).
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5:** Commit: `feat(android): tetapan dan pemilihan zon`

---

### Task 5: Ibadah Tracker rules (port of `lib/amalan.ts`)

**Files:**
- Create: `android/app/src/main/java/app/marisolat/amalan/Amalan.kt` (types), `android/app/src/main/java/app/marisolat/amalan/Nilai.kt` (rules), `android/app/src/main/java/app/marisolat/amalan/Hijri.kt`
- Test: `android/app/src/test/java/app/marisolat/amalan/NilaiParitiTest.kt`, `android/app/src/test/java/app/marisolat/amalan/HijriTest.kt`

**Interfaces:**
- Produces:
  - Kotlin mirrors of `Amalan`, `Jadual` (sealed), `LogHari`, `Petak` (sealed: `Tiada`, `Kosong`, `Terlepas`, `Separa(kadar: Double)`, `Penuh`, `Qada(dilunas: Int)`) and `typealias LogTahun = Map<String, LogHari>`
    - Plus `fun Amalan.Companion.dariPeta(id: String, m: Map<String, Any?>): Amalan`, `fun LogHari.Companion.dariPeta(m: Map<String, Any?>): LogHari` and `fun LogHari.kePeta(): Map<String, Any>`. These map Firestore data, where numbers arrive as `Long` or `Double`.
  - `class Hijri(ofset: Int)` with `fun pada(tarikh: String): Triple<Int,Int,Int>?` (y, m, d). It uses `java.time.chrono.HijrahDate` (Umm al-Qura) shifted by `ofset` days.
    - `fun Hijri.Companion.dariApi(hijriHariIni: String, hariIni: LocalDate): Hijri` tries offsets 0, −1 and +1 the same way as the web's `ofset()`.
  - Functions with the same names and semantics as the web: `dijadualkan`, `kadarZikir`, `slotLengkap`, `nilai(a, log, dari, hingga, hariIni, hijri): Nilaian`, `bakiSebelum`, `adalahQuran`, `adalahLalai`, `susunAmalan` and `unitPapar(unit, bahasa, n)`.
  - Plus `fun cadangan(hariIni: String, bahasa: String): List<Amalan>`, with the exact names and items of `TEKS_CADANGAN` and the colours solat 2, zikir 1, quran 0.

- [ ] **Step 1: Write the failing test.** `NilaiParitiTest` is parameterised over `fixtur/amalan.json`. For each case, `nilai(...)` must equal `jangka.petak` and `jangka.bakiMasuk` exactly, and `bakiSebelum(a, log, hariIni, hariIni)` must equal `jangka.bakiSebelumHariIni`. It uses `Hijri(0)`.
- [ ] **Step 2: Write the failing test.** `HijriTest.ofset_dariApi`: with `hijriHariIni = "1448-06-22"` and `hariIni = 2026-12-02`, `pada("2026-12-02")?.third == 22`.
- [ ] **Step 3:** Run `./gradlew testDebugUnitTest --tests '*amalan*'`.
  - Expect: FAIL.
- [ ] **Step 4:** Implement. Port `nilai()` line for line. These lines matter:
  - The backlog starts from `a.mula` for `sasaran`.
  - The backlog accrues only when `adalahQuran`.
  - Future days are `Kosong` with no accrual.
  - A `syawal` day not fasted is `Kosong`.
  - `adalahQuran` = `jenis == "sasaran" && (quran == true || nama matches /qur/i)`.
- [ ] **Step 5:** Run the tests.
  - Expect: PASS, all 8 fixture cases.
- [ ] **Step 6:** Commit: `feat(android): peraturan Jejak Ibadah sepadan dengan web`

---

### Task 6: Account and Firestore tracker repository

**Files:**
- Create: `android/app/src/main/java/app/marisolat/akaun/Akaun.kt`, `android/app/src/main/java/app/marisolat/amalan/RepoAmalan.kt`, `android/app/src/main/java/app/marisolat/akaun/PadamAkaun.kt`
- Test: `android/app/src/test/java/app/marisolat/amalan/PetaTest.kt`, `android/app/src/test/java/app/marisolat/akaun/PadamAkaunTest.kt`

**Interfaces:**
- Consumes: the Task 5 types and `cadangan`.
- Produces:
  - `class Akaun(auth: FirebaseAuth, cred: CredentialManager)`:
    - `val pengguna: StateFlow<FirebaseUser?>`
    - `suspend fun masukGoogle(activity: Activity)` (Credential Manager `GetGoogleIdOption`, web client ID from `google-services.json`)
    - `fun keluar()`
  - `class RepoAmalan(db: FirebaseFirestore, uid: String)`:
    - `fun amalan(): Flow<List<Amalan>>`
    - `fun log(id: String, tahun: List<Int>): Flow<LogTahun>` (merges the year docs)
    - `suspend fun tulis(id: String, tarikh: String, isi: LogHari)` (`set` with `SetOptions.merge()` on `tahun/{yyyy}` as `{tarikh: isi.kePeta()}`)
    - `suspend fun pastikanLalai(sedia: List<Amalan>, bahasa: String)` (the same rules and `susunan` placement as `lib/amalan-lalai.ts`, with a once-per-uid guard)
    - `suspend fun kemasPenanda(id: String, surah: Int, ayat: Int)`
  - `suspend fun padamAkaun(db: FirebaseFirestore, user: FirebaseUser)`. Order:
    1. every `users/{uid}/amalan/{id}/tahun/*`
    2. every `amalan/{id}`
    3. every other subcollection under `users/{uid}`: list the qada docs actually used by `app/qada-solat/page.tsx` and delete them
    4. `challenge/*/participants/{uid}` and any `aliases` doc whose `uid` matches
    5. `users/{uid}`
    6. `user.delete()`

    On `FirebaseAuthRecentLoginRequiredException`, re-authenticate with Google and retry once.

- [ ] **Step 1: Write the failing tests.**
  - `PetaTest`: round-trip `LogHari(slot = mapOf(SUBUH to listOf("a")), n = 4)` through `kePeta()` and `dariPeta()`. Assert `dariPeta` accepts `jumlah` as `Long` 3 and as `Double` 3.0.
  - `PadamAkaunTest`: extract the path list into a pure `fun laluanPadam(uid: String, amalanIds: List<String>, tahunPerAmalan: Map<String, List<String>>, lain: List<String>): List<String>`. Assert that the order has every `tahun` doc before its `amalan` doc, and that `users/{uid}` comes last.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*PetaTest*' --tests '*PadamAkaunTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement. Firestore offline persistence is on by default; leave it.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5: Manual check on the emulator.**
  1. Sign in with Google.
  2. Tick Subuh in the app (Task 10 screen, or a temporary debug button).
  3. Open https://marisolat.web.app/amalan with the same account.

  Pass: the web shows Subuh ticked for today. Note it in the commit body.
- [ ] **Step 6:** Commit: `feat(android): akaun Google dan repositori Jejak Ibadah`

---

### Task 7: Azan schedule (pure plan, then Android wiring)

**Files:**
- Create:
  - `android/app/src/main/java/app/marisolat/azan/PelanAzan.kt` (pure)
  - `android/app/src/main/java/app/marisolat/azan/PenjadualAzan.kt` (AlarmManager)
  - `android/app/src/main/java/app/marisolat/azan/PenerimaAzan.kt`
  - `android/app/src/main/java/app/marisolat/azan/PenerimaSistem.kt` (BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED, MY_PACKAGE_REPLACED)
  - `android/app/src/main/java/app/marisolat/azan/KhidmatAzan.kt` (foreground service, `mediaPlayback`)
  - `android/app/src/main/java/app/marisolat/azan/KerjaHarian.kt` (WorkManager, every 24 h)
  - `android/app/src/main/res/raw/azan_subuh.mp3`, `android/app/src/main/res/raw/azan_standard.mp3` (copied from `public/audio/`)
- Modify: `android/app/src/main/AndroidManifest.xml`. Permissions: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`.
- Test: `android/app/src/test/java/app/marisolat/azan/PelanAzanTest.kt`

**Interfaces:**
- Consumes: `StorWaktu.julat`, `Tetapan` and `WAKTU_FARDU`.
- Produces:
  - `data class Penggera(val id: Int, val masa: Instant, val waktu: Waktu?, val peringatanAkhir: Boolean)`
    - `id` is stable: `tarikh.toEpochDay() * 10 + waktu.ordinal`, and `999_999` for the final reminder.
  - `fun pelanAzan(hari: List<WaktuHari>, t: Tetapan, kini: Instant, bilHari: Int = 7): List<Penggera>`:
    - enabled fardu prayers after `kini`, within `bilHari` days;
    - plus one `peringatanAkhir` 30 min after the last azan in the plan;
    - empty if `!t.azanAktif`.
  - `fun idDibatal(lama: Set<Int>, baru: List<Penggera>): Set<Int>`
  - `class PenjadualAzan(ctx: Context)` with `suspend fun jadualSemula()`:
    1. reads Tetapan and the store, and calls `pelanAzan`;
    2. cancels `idDibatal(lama, baru)` (the ids stored in DataStore under `msolat_azan_ids`);
    3. sets `setExactAndAllowWhileIdle`, or `setAndAllowWhileIdle` with a Settings prompt flag when `canScheduleExactAlarms()` is false;
    4. stores the new ids;
    5. calls `KemasWidget.kemas(ctx)` (Task 11; a no-op stub until then).
  - Notification channels:
    - `azan_subuh`: sound `azan_subuh`
    - `azan_standard`: sound `azan_standard`
    - `peringatan`: silent

    All use `AudioAttributes.USAGE_NOTIFICATION`.
  - Notification copy:
    - ms: "Waktu {Nama}" / "Sudah masuk waktu {Nama}." / action "Berhenti"
    - en: "{Nama} time" / "It is now time for {Nama}." / "Stop"
    - final reminder: "Buka MariSolat untuk meneruskan azan" / "Open MariSolat to keep the azan going"
  - `KhidmatAzan` plays the full mp3 only if `AudioManager.ringerMode == RINGER_MODE_NORMAL` and `NotificationManager.currentInterruptionFilter == INTERRUPTION_FILTER_ALL`. Otherwise it stops at once, leaving the silent notification.

- [ ] **Step 1: Write the failing tests** (fixture month, `kini` = 2026-12-02 12:00 MYT):
  1. `pelan_hanyaSelepasKini`: the first item is ZOHOR at 13:05 MYT, and the plan has no SUBUH on 2 Dec.
  2. `pelan_7hari`: with all five enabled and the window ending 2026-12-09 12:00, the plan has 35 azan items plus 1 final reminder.
  3. `pelan_hormatPilihan`: with `azanWaktu = {SUBUH}`, every non-final item is SUBUH.
  4. `pelan_tutup`: `azanAktif = false` gives an empty plan.
  5. `pelan_peringatanAkhir`: the final reminder is 30 min after the last azan.
  6. `pelan_zonMasaPeranti`: with the default time zone set to `America/New_York`, the first item is still 13:05 MYT.
  7. `batal_yangHilang`: `idDibatal(setOf(1,2,3), plan with ids 2,3,4) == setOf(1)`.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*PelanAzanTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement `PelanAzan.kt`.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5:** Implement the Android wiring (the files above). `PenerimaSistem` and `KerjaHarian` call `jadualSemula()`. `KerjaHarian` also calls `StorWaktu.segarkan` first.
  - Add a debug-only Settings row, "Uji azan dalam 1 minit" (only in debug builds).
- [ ] **Step 6: Manual check on the emulator.**
  1. Tap "Uji azan dalam 1 minit". The notification appears and the azan plays.
  2. Tap Berhenti. It stops.
  3. Repeat on silent (`adb shell cmd audio set-ringer-mode SILENT` or similar). The notification appears with no sound.
  4. `adb reboot`, then `adb shell dumpsys alarm | grep app.marisolat`. The alarms are present again.
- [ ] **Step 7:** Commit: `feat(android): azan dijadualkan di telefon, hormat mod senyap`

---

### Task 8: Theme, strings and app shell

**Files:**
- Create:
  - `android/app/src/main/java/app/marisolat/ui/tema/Oklch.kt`, `android/app/src/main/java/app/marisolat/ui/tema/Tema.kt`
  - `android/app/src/main/java/app/marisolat/ui/Kerangka.kt` (bottom bar and NavHost)
  - `android/app/src/main/java/app/marisolat/ui/Logo.kt`
  - `android/app/src/main/res/values/strings.xml`, `android/app/src/main/res/values-en/strings.xml`
  - `android/app/src/main/res/xml/locales_config.xml`
  - launcher icon (adaptive; the Sky gradient mihrab, from `components/Logo.tsx` paths)
- Test: `android/app/src/test/java/app/marisolat/ui/tema/OklchTest.kt`, `android/app/src/test/java/app/marisolat/TeksTest.kt`

**Interfaces:**
- Produces:
  - `fun oklch(l: Double, c: Double, h: Double): Color`: the standard OKLab to linear sRGB to gamma conversion, clamped.
  - `@Composable fun TemaMariSolat(aksen: String, gelap: Boolean, content: @Composable () -> Unit)`
    - It maps the web's light and dark tokens (`--background`, `--foreground`, `--card`, `--primary`, `--muted`, `--accent` and their foregrounds) from `app/globals.css` lines 119–202, with `--rona` = the chosen hue.
    - Plus `val LocalPalet` exposing `w1..w6` and `w1Lembut..w6Lembut` (light and dark values from the same lines) and `fun warnaWaktu(w: Waktu): Color` per `WARNA_WAKTU`.
  - `@Composable fun Kerangka()`: four tabs:
    - Hari ini (`ic` Sun)
    - Jejak Ibadah (`ic` ListChecks)
    - Kiblat (`ic` Compass)
    - Tetapan (`ic` Settings)

    It applies `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(bahasa))` when `Tetapan.bahasa` changes, and then calls `PenjadualAzan.jadualSemula()` so notification text follows.

- [ ] **Step 1: Write the failing tests.**
  - `OklchTest`:
    - `oklch(0.50,0.150,295)` is `#6B4CAE`
    - `oklch(0.58,0.19,295)` is `#855BDC`
    - `oklch(1.0,0.0,0.0)` is `#FFFFFF`

    Each channel may be off by ±1.
  - `TeksTest.tiadaSengkangPanjang`: read both `strings.xml` files from `src/main/res` (path relative to the module dir) and assert neither contains `"—"`.
  - `TeksTest.kunciSama`: the set of `<string name>` in values equals the set in values-en.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*OklchTest*' --tests '*TeksTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement. The cards are white and rounded (`RoundedCornerShape(24.dp)`); controls are pills.
- [ ] **Step 4:** Run the tests and `./gradlew assembleDebug`.
  - Expect: PASS. The app launches to the 4-tab shell in light purple.
- [ ] **Step 5:** Commit: `feat(android): tema warna-warni, dwibahasa dan bar tab`

---

### Task 9: Hari ini (Today) screen

**Files:**
- Create: `android/app/src/main/java/app/marisolat/hariini/HariIniViewModel.kt`, `android/app/src/main/java/app/marisolat/hariini/HariIniSkrin.kt`, `android/app/src/main/java/app/marisolat/solat/Seterusnya.kt`
- Test: `android/app/src/test/java/app/marisolat/solat/SeterusnyaTest.kt`

**Interfaces:**
- Consumes: `StorWaktu`, `StorTetapan`, `putuskanZon`, `ApiSolat.zonTerdekat`, `RepoAmalan` (status row) and `warnaWaktu`.
- Produces:
  - `data class Seterusnya(val waktu: Waktu, val masa: Instant, val esok: Boolean)`
  - `fun seterusnya(hariIni: WaktuHari, esok: WaktuHari?, kini: Instant): Seterusnya?`
    - It walks the order IMSAK..ISYAK and returns the first time after `kini`. After Isyak it returns tomorrow's SUBUH with `esok = true`, or null if tomorrow isn't stored.
  - `fun formatBaki(d: Duration, bahasa: String): String`. It matches the web's `bakiMasaTeks`: "1 jam 4 minit 22 saat" or "1 hour 4 minutes 22 seconds", skipping empty hours and minutes, singular in English for 1.

- [ ] **Step 1: Write the failing tests.**
  - At 12:00 MYT on 2 Dec, the next prayer is ZOHOR.
  - At 21:00, it is tomorrow's SUBUH with `esok == true`.
  - At 21:00 with `esok = null`, the result is null.
  - `formatBaki(3862s, "ms") == "1 jam 4 minit 22 saat"`
  - `formatBaki(61s, "en") == "1 minute 1 second"`
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*SeterusnyaTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement the logic, then the screen:
  - a sky card with a gradient that shifts by time of day and a 1 s ticking countdown;
  - Semalam, Hari ini and Esok as centred date chips; Yesterday and Tomorrow show only the sky card (static) and the times grid;
  - the eight times, each with its `warnaWaktu` chip;
  - Hijri and Gregorian dates;
  - the "Status hari ini" row when signed in (read only);
  - a "Lagi di laman web" list opening `https://marisolat.web.app/{qada-solat,peringatan,istighfar,tasbih,kategori-solat,satu-pertiga-malam,rukun-solat}` in a Custom Tab.

  On first open, with no zone, it shows the zone prompt: Detect (coarse location) or Choose. On resume it calls `segarkan`, then `putuskanZon`, then `jadualSemula` when the zone changed.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5: Manual check.** Compare the emulator's Today against https://marisolat.web.app for the same zone. All eight times must match.
  - Then turn on airplane mode and relaunch. The times still show.
- [ ] **Step 6:** Commit: `feat(android): skrin Hari ini dengan kiraan detik`

---

### Task 10: Jejak Ibadah screen

**Files:**
- Create: `android/app/src/main/java/app/marisolat/amalan/JejakViewModel.kt`, `android/app/src/main/java/app/marisolat/amalan/JejakSkrin.kt`, `android/app/src/main/java/app/marisolat/amalan/KadAmalan.kt`
- Test: `android/app/src/test/java/app/marisolat/amalan/TindakanTest.kt`

**Interfaces:**
- Consumes: `RepoAmalan`, `nilai`, `bakiSebelum`, `susunAmalan`, `unitPapar`, `Hijri.dariApi` (with today's hijri from `StorWaktu`) and `Akaun`.
- Produces pure reducers, which the screen calls before `RepoAmalan.tulis`:
  - `fun togolSolat(log: LogHari?, s: Waktu): LogHari`
  - `fun togolZikir(log: LogHari?, s: Waktu, itemId: String, n: Int): LogHari` (stamps `n` on the log)
  - `fun ubahJumlah(log: LogHari?, delta: Int): LogHari` (floors at 0)
  - `fun togolSelesai(log: LogHari?): LogHari`

- [ ] **Step 1: Write the failing tests.**
  - `togolSolat` adds a prayer, and toggling again removes it.
  - `togolZikir` on a null log gives `slot[SUBUH] == listOf(id)` and `n == 4`.
  - `ubahJumlah(LogHari(jumlah=1), -3).jumlah == 0`
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*TindakanTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement the reducers, then the screen:
  - signed out: a card with "Masuk dengan Google";
  - signed in:
    - the 30-day strip with status dots from `nilai()`; tap a day to select it; swipe horizontally to change days;
    - habits ordered by `susunAmalan`;
    - Solat: five pill toggles;
    - Zikir: a checklist per prayer;
    - Quran: a ± pages stepper, today's target plus the backlog line (Quran only), and the bookmark (surah and ayat), editable;
    - other `sasaran`: a ± stepper, no backlog;
    - `jadual`: a done toggle, shown only on scheduled days;
  - `pastikanLalai` runs on the first load;
  - "Urus amalan" opens https://marisolat.web.app/amalan.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5: Manual check.** Use one account on the emulator and the web; change a past day on each side. Both show the same dots and the same Quran backlog number.
- [ ] **Step 6:** Commit: `feat(android): skrin Jejak Ibadah`

---

### Task 11: Kiblat (Qibla) screen and home screen widget

**Files:**
- Create:
  - `android/app/src/main/java/app/marisolat/kiblat/Kiblat.kt` (pure), `android/app/src/main/java/app/marisolat/kiblat/KiblatSkrin.kt`
  - `android/app/src/main/java/app/marisolat/widget/WidgetWaktu.kt` (Glance), `android/app/src/main/java/app/marisolat/widget/KemasWidget.kt`
  - `android/app/src/main/res/xml/widget_waktu_info.xml`
- Test: `android/app/src/test/java/app/marisolat/kiblat/KiblatTest.kt`, `android/app/src/test/java/app/marisolat/widget/IsiWidgetTest.kt`

**Interfaces:**
- Produces:
  - `fun bearingKiblat(lat: Double, lng: Double): Double`: the same formula and Kaabah point (21.422487, 39.826206) as `lib/kiblat.ts`.
  - `fun selisih(bearing: Double, heading: Double): Double`: the signed difference in [−180, 180).
  - `fun menghadap(selisih: Double) = abs(selisih) <= 3.0`
  - `data class IsiWidget(val nama: String, val masa: Instant, val hariIni: List<Pair<Waktu, Instant>>)` and `fun isiWidget(hari: WaktuHari, esok: WaktuHari?, kini: Instant): IsiWidget?` (reuses `seterusnya`; the list is the five fardu)
  - `object KemasWidget { suspend fun kemas(ctx: Context) }`: updates all widget instances, and sets an exact alarm at the next prayer boundary to update again.

- [ ] **Step 1: Write the failing tests.**
  - `bearingKiblat(3.139, 101.6869)` is 292.54 ± 0.01 (Kuala Lumpur).
  - `bearingKiblat(1.4927, 103.7414)` is 292.97 ± 0.01 (Johor Bahru).
  - `selisih(292.0, 10.0) == -78.0`
  - `selisih(10.0, 350.0) == 20.0`
  - `isiWidget` at 21:00 gives tomorrow's Subuh.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*KiblatTest*' --tests '*IsiWidgetTest*'`.
  - Expect: FAIL.
- [ ] **Step 3:** Implement.
  - **Compass:** `Sensor.TYPE_ROTATION_VECTOR`, then `getRotationMatrix`, then the azimuth, low-pass smoothed and corrected with `GeomagneticField` declination to true north.
    - An accuracy below `SENSOR_STATUS_ACCURACY_MEDIUM` shows a calibration hint ("Gerakkan telefon dalam bentuk angka 8" / "Move your phone in a figure 8").
    - The facing state colours the needle `w3` and shows "Anda menghadap kiblat" / "You're facing the Qibla". No vibration.
  - **Widget:** small (2×1) shows the next prayer, its time, and the minutes remaining. Medium (4×2) adds the five times with the next one highlighted. Tapping opens Hari ini.
- [ ] **Step 4:** Run the tests.
  - Expect: PASS.
- [ ] **Step 5: Manual check.**
  - Add the widget on the emulator; it shows the next prayer.
  - Set the emulator clock past that prayer; the widget moves on.
  - Kiblat shows 292° in KL (set the emulator location to 3.139, 101.6869).
- [ ] **Step 6:** Commit: `feat(android): kompas kiblat dan widget waktu`

---

### Task 12: Tetapan (Settings) screen and account deletion

**Files:**
- Create: `android/app/src/main/java/app/marisolat/tetapan/TetapanSkrin.kt`

**Interfaces:**
- Consumes: `StorTetapan`, `pilihManual`, `kesanSemula`, `ApiSolat.senaraiZon`, `PenjadualAzan`, `Akaun`, `padamAkaun` and `TemaMariSolat`.

- [ ] **Step 1:** Build the screen, top to bottom:
  1. **Zon:** the current zone, "Kesan semula", and "Pilih zon" (a searchable list grouped by `negeri`).
  2. **Azan:**
     - the master switch: turning it on requests `POST_NOTIFICATIONS` and, if needed, opens the exact-alarm settings with an explanation;
     - five per-prayer switches;
     - a note that the azan follows silent mode.
  3. **Bahasa:** Bahasa Melayu or English.
  4. **Rupa:** the six colour swatches (aksen) and the Cerah/Gelap/Ikut sistem pills.
  5. **Akaun:** name and email, Log keluar, and "Padam akaun". The confirmation text:
     - ms: "Ini akan memadam akaun anda dan semua rekod Jejak Ibadah, termasuk di laman web MariSolat. Tindakan ini tidak boleh dibatalkan."
     - en: "This deletes your account and all Ibadah Tracker records, including on the MariSolat website. This can't be undone."
  6. **Tentang:** the version, "Apa yang baru" (opens `/apa-baru`) and "Dasar privasi" (opens `/privasi`).

  Every change that touches zone, azan or language calls `jadualSemula()`.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest lint`.
  - Pass: all tests pass, and lint reports no errors.
- [ ] **Step 3: Manual check.**
  - Change the language: the screens and the next notification text switch.
  - Turn Asar off: `adb shell dumpsys alarm` no longer lists today's Asar id.
  - Delete a test account: on the web, signing in with it shows a fresh, empty tracker.
- [ ] **Step 4:** Commit: `feat(android): skrin Tetapan dan padam akaun`

---

### Task 13: Privacy page on the website

**Files:**
- Create: `app/privasi/page.tsx`
- Modify: `app/tetapan/page.tsx` (link "Dasar privasi" / "Privacy policy" near the version card)

**Interfaces:**
- Consumes: `PageShell` and the `useTeks` pattern (`const ms = {…}; const en: typeof ms = {…}`).

- [ ] **Step 1:** Write the page in BM and EN. It states:
  - What is collected: Google or Apple account ID, name and email (via Firebase Auth); Ibadah Tracker and Qada records (Firestore, private to the account); the chosen zone (on the device). On the website, approximate location for zone detection and anonymous visit statistics.
  - What the apps do with location: they use it only on the phone to find the zone; it is not stored or sent anywhere except the zone lookup request to api.waktusolat.app.
  - No ads and no selling of data.
  - How to delete everything: "Padam akaun" in the app's Settings.
  - Contact: an email address the owner gives. Ask the owner at this step; don't invent one.

  No em dashes.
- [ ] **Step 2:** Run `npm run lint && npm run build`.
  - Pass: no errors, and `/privasi` is listed in the build output.
- [ ] **Step 3:** Commit: `feat: halaman Dasar privasi`
  - Deploying follows the owner's ship workflow (static workaround while Blaze is lapsed).

---

### Task 14: Release build

**Files:**
- Modify: `android/app/build.gradle.kts` (a `release` signing config read from `android/keystore.properties`, which is git-ignored; R8 on)
- Create: `android/keystore.properties.example`, `docs/android/keselamatan-data.md` (the Play data-safety answers), `docs/android/senarai-kedai.md` (store listing text in BM and EN, no em dashes)

- [ ] **Step 1:** Generate the upload key with `keytool -genkeypair -v -keystore ~/marisolat-upload.jks -alias marisolat -keyalg RSA -keysize 4096 -validity 10000`.
  - Tell the owner where it is and that it must be backed up. Don't commit it.
- [ ] **Step 2:** Add the release SHA-1 to Firebase (`firebase apps:android:sha:create`).
- [ ] **Step 3:** Run `./gradlew bundleRelease`.
  - Pass: `app/build/outputs/bundle/release/app-release.aab` exists.
- [ ] **Step 4:** Install a release APK (`./gradlew assembleRelease`, then `adb install`) and repeat the manual checks from Tasks 6, 7 and 9.
  - Pass: Google sign-in works on the release build, the azan fires, and the times match the web.
- [ ] **Step 5:** Commit: `chore(android): binaan keluaran dan dokumen kedai`
