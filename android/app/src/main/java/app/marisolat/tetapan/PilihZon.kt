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
