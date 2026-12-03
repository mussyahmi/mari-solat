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
 * Menentukan notis dasar privasi daripada nilai "dilihat" yang disimpan.
 * Belum pernah disimpan (pemasangan baharu) bermakna pengguna bermula pada
 * dasar semasa: tandakan senyap, jangan tunjuk. Sama dengan nilai semasa:
 * sembunyi. Selain itu dasar sudah berubah: tunjuk.
 */
fun keputusanPrivasi(disimpan: String?): KeputusanPrivasi = when (disimpan) {
    null -> KeputusanPrivasi.TANDA_DIAM
    PRIVASI_BERKUAT -> KeputusanPrivasi.SEMBUNYI
    else -> KeputusanPrivasi.TUNJUK
}
