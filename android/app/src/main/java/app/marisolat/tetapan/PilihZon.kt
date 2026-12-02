package app.marisolat.tetapan

import app.marisolat.solat.Zon

/** Zon yang dikesan menggantikan zon semasa, kecuali pengguna memilih sendiri. Null = tiada perubahan. */
fun putuskanZon(semasa: Tetapan, dikesan: Zon?): Tetapan? {
    if (dikesan == null || semasa.zonManual) return null
    if (semasa.zon == dikesan.jakimCode) return null
    return semasa.copy(zon = dikesan.jakimCode, namaZon = dikesan.daerah, zonManual = false)
}

fun pilihManual(t: Tetapan, z: Zon) = t.copy(zon = z.jakimCode, namaZon = z.daerah, zonManual = true)

fun kesanSemula(t: Tetapan) = t.copy(zonManual = false)
