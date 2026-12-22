package app.marisolat.tetapan

/**
 * Tarikh dasar privasi berkuat kuasa. Jaga selari dengan lib/privasi.ts di web
 * (PRIVASI_BERKUAT) dan ringkasannya dalam strings.xml (privasi_ringkasan).
 * Naikkan tarikh ini setiap kali dasar berubah dengan cara yang pengguna patut
 * tahu, dan tulis ringkasan baharu dalam kedua-dua bahasa.
 */
const val PRIVASI_BERKUAT = "2026-12-03"

enum class KeputusanPrivasi { SEMBUNYI, TUNJUK, TANDA_DIAM }

/**
 * Menentukan notis dasar privasi. Notis hanya untuk pengguna yang log masuk; nilai "dilihat"
 * disimpan pada akaun (Firestore users/{uid}.privasiDilihat) supaya tidak muncul semula di
 * peranti lain. Tidak log masuk: sembunyi. Akaun sudah sama dengan semasa: sembunyi.
 * Peranti ini sudah melihat dasar semasa, atau akaun dicipta pada/selepas tarikh berkuat:
 * tandakan pada akaun secara senyap. Selain itu: tunjuk.
 */
fun keputusanPrivasi(
    logMasuk: Boolean,
    akaun: String?,
    tempatan: String?,
    dicipta: java.time.LocalDate?,
): KeputusanPrivasi = when {
    !logMasuk -> KeputusanPrivasi.SEMBUNYI
    akaun == PRIVASI_BERKUAT -> KeputusanPrivasi.SEMBUNYI
    tempatan == PRIVASI_BERKUAT -> KeputusanPrivasi.TANDA_DIAM
    dicipta != null && dicipta >= java.time.LocalDate.parse(PRIVASI_BERKUAT) -> KeputusanPrivasi.TANDA_DIAM
    else -> KeputusanPrivasi.TUNJUK
}
