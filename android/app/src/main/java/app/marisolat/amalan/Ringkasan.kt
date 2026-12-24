package app.marisolat.amalan

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor

/** Port of web `lib/ringkasan.ts`. Dates are "YYYY-MM-DD" strings. */

enum class Paparan { MINGGU, BULAN, TAHUN }

data class Kiraan(val perlu: Int, val siap: Int)

private val BULAN = mapOf(
    "ms" to listOf("Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai", "Ogos", "September", "Oktober", "November", "Disember"),
    "en" to listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
)

internal val BULAN_PENDEK = mapOf(
    "ms" to listOf("Jan", "Feb", "Mac", "Apr", "Mei", "Jun", "Jul", "Ogs", "Sep", "Okt", "Nov", "Dis"),
    "en" to listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
)

/** Julat tarikh bagi satu paparan, [anjakan] tempoh ke belakang dari hari ini. */
fun julat(p: Paparan, anjakan: Int, hariIni: String): Pair<String, String> {
    val d = LocalDate.parse(hariIni)
    return when (p) {
        Paparan.MINGGU -> {
            val isnin = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusDays(anjakan * 7L)
            isnin.toString() to isnin.plusDays(6).toString()
        }
        Paparan.BULAN -> {
            val awal = d.withDayOfMonth(1).minusMonths(anjakan.toLong())
            awal.toString() to awal.withDayOfMonth(awal.lengthOfMonth()).toString()
        }
        Paparan.TAHUN -> {
            val y = d.year - anjakan
            "%04d-01-01".format(y) to "%04d-12-31".format(y)
        }
    }
}

fun tajukJulat(p: Paparan, dari: String, hingga: String, bahasa: String): String {
    val a = LocalDate.parse(dari)
    val b = LocalDate.parse(hingga)
    val bhs = if (bahasa == "en") "en" else "ms"
    val pendek = BULAN_PENDEK.getValue(bhs)
    return when (p) {
        Paparan.TAHUN -> a.year.toString()
        Paparan.BULAN -> "${BULAN.getValue(bhs)[a.monthValue - 1]} ${a.year}"
        Paparan.MINGGU -> "${a.dayOfMonth} ${pendek[a.monthValue - 1]} – ${b.dayOfMonth} ${pendek[b.monthValue - 1]}"
    }
}

fun lengkap(p: Petak?): Boolean = p is Petak.Penuh || p is Petak.Qada

/** Hari berturut-turut yang lengkap; hari ini yang belum selesai tidak memutuskannya. */
fun berturut(a: Amalan, log: LogTahun, hariIni: String, hijri: Hijri, uzur: List<Uzur>): Int {
    val had = tambahHari(hariIni, -400)
    val dari = if (had < a.mula) a.mula else had
    val petak = nilai(a, log, dari, hariIni, hariIni, hijri, uzur).petak
    var n = 0
    var s = hariIni
    while (s >= dari) {
        val p = petak[s]
        if (p != null && p !is Petak.Tiada) {
            if (lengkap(p)) n++
            else if (s != hariIni) break
        }
        s = tambahHari(s, -1)
    }
    return n
}

/** Grid keseluruhan: purata semua amalan yang perlu pada hari itu. */
fun keseluruhan(petak: List<Map<String, Petak>>, dari: String, hingga: String, hariIni: String): Map<String, Petak> {
    val hasil = LinkedHashMap<String, Petak>()
    var s = dari
    while (s <= hingga) {
        val hari = petak.mapNotNull { it[s] }.filter { it !is Petak.Tiada }
        hasil[s] = if (hari.isEmpty()) Petak.Tiada else {
            val skor = hari.sumOf { p ->
                when {
                    lengkap(p) -> 1.0
                    p is Petak.Separa -> p.kadar
                    else -> 0.0
                }
            } / hari.size
            when {
                skor >= 1 -> if (hari.any { it is Petak.Qada }) Petak.Qada(0) else Petak.Penuh
                skor > 0 -> Petak.Separa(skor)
                s < hariIni -> Petak.Terlepas
                else -> Petak.Kosong
            }
        }
        s = tambahHari(s, 1)
    }
    return hasil
}

fun kira(petak: Map<String, Petak>, hariIni: String): Kiraan {
    var perlu = 0
    var siap = 0
    for ((s, p) in petak) {
        if (p is Petak.Tiada || s > hariIni) continue
        if (s == hariIni && !lengkap(p)) continue
        perlu++
        if (lengkap(p)) siap++
    }
    return Kiraan(perlu, siap)
}

/** Peratus hari yang dikekalkan, dibundarkan separuh ke atas (seperti Math.round). */
fun kadarSimpan(baris: List<Kiraan>): Int {
    val perlu = baris.sumOf { it.perlu }
    val siap = baris.sumOf { it.siap }
    return if (perlu == 0) 0 else floor(siap.toDouble() / perlu * 100 + 0.5).toInt()
}
