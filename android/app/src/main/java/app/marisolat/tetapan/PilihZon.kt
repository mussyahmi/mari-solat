package app.marisolat.tetapan

import app.marisolat.solat.Zon

/** Zon yang dikesan menggantikan zon semasa, kecuali pengguna memilih sendiri. Null = tiada perubahan. */
fun putuskanZon(semasa: Tetapan, dikesan: Zon?): Tetapan? {
    if (dikesan == null || semasa.zonManual) return null
    if (semasa.zon == dikesan.jakimCode) return null
    return semasa.copy(zon = dikesan.jakimCode, namaZon = dikesan.daerah, zonManual = false)
}

fun pilihManual(t: Tetapan, z: Zon) = t.copy(zon = z.jakimCode, namaZon = z.daerah, zonManual = true)

/**
 * "Kesan semula": zon yang dikesan menggantikan zon semasa DAN bendera manual dibuang, tetapi hanya
 * jika pengesanan berjaya. Gagal (null) = tiada perubahan, zon dan bendera manual kekal.
 */
fun kesanSemula(t: Tetapan, dikesan: Zon?): Tetapan? {
    if (dikesan == null) return null
    return t.copy(zon = dikesan.jakimCode, namaZon = dikesan.daerah, zonManual = false)
}

/**
 * Pengesanan di latar belakang hanya berjalan jika pengguna menghidupkan "Ikut lokasi semasa berjalan",
 * izin lokasi latar ada, dan zon tidak dipilih sendiri (pilihan manual sentiasa menang).
 */
fun perluKesanLatar(t: Tetapan, izinLatar: Boolean): Boolean = t.ikutLokasi && izinLatar && !t.zonManual

/** Zon baharu dari pengesanan latar belakang, atau null jika tiada apa yang patut berubah. */
fun zonLatar(t: Tetapan, izinLatar: Boolean, dikesan: Zon?): Tetapan? =
    if (perluKesanLatar(t, izinLatar)) putuskanZon(t, dikesan) else null

/** Suis di Tetapan kelihatan hidup hanya jika pilihan disimpan DAN izin latar masih ada. */
fun suisIkutLokasi(t: Tetapan, izinLatar: Boolean): Boolean = t.ikutLokasi && izinLatar
