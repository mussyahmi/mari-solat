package app.marisolat.amalan

import app.marisolat.solat.MYT
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import java.time.Instant
import java.time.LocalDate

/** Reducer tulen: skrin memanggilnya sebelum `RepoAmalan.tulis`. Bekerja pada rentetan slot web. */

private fun kunciSlot(s: Waktu): String {
    require(s in WAKTU_FARDU) { "Bukan waktu fardu: $s" }
    return s.name.lowercase()
}

private fun <T> List<T>.togol(x: T): List<T> = if (x in this) this - x else this + x

fun togolSolat(log: LogHari?, s: Waktu): LogHari {
    val k = kunciSlot(s)
    return (log ?: LogHari()).let { it.copy(solat = (it.solat ?: emptyList()).togol(k)) }
}

fun togolZikir(log: LogHari?, s: Waktu, itemId: String, n: Int): LogHari {
    val k = kunciSlot(s)
    val asal = log ?: LogHari()
    val slot = asal.slot ?: emptyMap()
    return asal.copy(slot = slot + (k to (slot[k] ?: emptyList()).togol(itemId)), n = n)
}

fun ubahJumlah(log: LogHari?, delta: Int): LogHari {
    val asal = log ?: LogHari()
    return asal.copy(jumlah = maxOf(0, (asal.jumlah ?: 0) + delta))
}

fun togolSelesai(log: LogHari?): LogHari {
    val asal = log ?: LogHari()
    return asal.copy(selesai = asal.selesai != true)
}

/** "Hari ini" sentiasa mengikut MYT, bukan zon peranti. */
fun tarikhMyt(kini: Instant = Instant.now()): String = LocalDate.ofInstant(kini, MYT).toString()

/** Setiap tahun dari tahun `mula` hingga tahun semasa, supaya baki Quran yang bermula tahun lalu sepadan dengan web. */
fun tahunDimuat(mula: String, hariIni: String): List<Int> {
    val a = mula.take(4).toIntOrNull() ?: return emptyList()
    val b = hariIni.take(4).toInt()
    return (a..b).toList()
}
