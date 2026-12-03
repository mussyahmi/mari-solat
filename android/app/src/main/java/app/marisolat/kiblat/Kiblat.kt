package app.marisolat.kiblat

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Kaabah, Makkah. Sama dengan lib/kiblat.ts. */
private const val KAABAH_LAT = 21.422487
private const val KAABAH_LNG = 39.826206

/** Bearing bulatan besar dari satu titik ke Kaabah, darjah dari utara sebenar. */
fun bearingKiblat(lat: Double, lng: Double): Double {
    val f1 = Math.toRadians(lat)
    val f2 = Math.toRadians(KAABAH_LAT)
    val dl = Math.toRadians(KAABAH_LNG - lng)
    val y = sin(dl)
    val x = cos(f1) * tan(f2) - sin(f1) * cos(dl)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

private fun norm360(d: Double) = ((d % 360.0) + 360.0) % 360.0

/** Beza bertanda bearing - heading dalam [-180, 180). */
fun selisih(bearing: Double, heading: Double): Double = norm360(bearing - heading + 180.0) - 180.0

/** Menghadap kiblat dalam 5°, sama dengan halaman /arah-kiblat web. */
fun menghadap(selisih: Double): Boolean = abs(selisih) <= 5.0

/** Pelicinan laluan rendah pada bulatan: bergerak [alfa] ke arah [baru] ikut jalan terpendek. */
fun lancarkanSudut(lama: Double, baru: Double, alfa: Double): Double =
    norm360(lama + alfa * selisih(baru, lama))

private val MATA_ANGIN = mapOf(
    "ms" to listOf("Utara", "Timur laut", "Timur", "Tenggara", "Selatan", "Barat daya", "Barat", "Barat laut"),
    "en" to listOf("North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest"),
)

fun namaArah(bearing: Double, bahasa: String): String {
    val senarai = MATA_ANGIN[bahasa] ?: MATA_ANGIN.getValue("ms")
    return senarai[Math.round(bearing / 45.0).toInt() % 8]
}
