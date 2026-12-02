package app.marisolat.amalan

import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahDate

/**
 * Umm al-Qura (java.time Hijrah) shifted by [ofset] days, mirroring the web's
 * `hijri()` with its module-level offset.
 */
class Hijri(val ofset: Int) {
    /** (year, month, day) or null outside the chronology range. */
    fun pada(tarikh: String): Triple<Int, Int, Int>? = padaTarikh(LocalDate.parse(tarikh))

    private fun padaTarikh(d: LocalDate): Triple<Int, Int, Int>? = try {
        val h = HijrahDate.from(d.plusDays(ofset.toLong()))
        Triple(h.get(java.time.temporal.ChronoField.YEAR), h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR), h.get(java.time.temporal.ChronoField.DAY_OF_MONTH))
    } catch (e: DateTimeException) {
        null
    }

    companion object
}

/** [hijriHariIni] is the API's "YYYY-MM-DD" Hijri date for [hariIni]. */
fun Hijri.Companion.dariApi(hijriHariIni: String, hariIni: LocalDate): Hijri {
    val hari = hijriHariIni.split("-").getOrNull(2)?.toIntOrNull() ?: return Hijri(0)
    for (cuba in listOf(0, -1, 1)) {
        if (Hijri(0).pada(hariIni.plusDays(cuba.toLong()).toString())?.third == hari) return Hijri(cuba)
    }
    return Hijri(0)
}
