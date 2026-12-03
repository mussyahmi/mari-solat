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

/** Seperti web: `solat` sentiasa mengikut susunan SLOT, bukan susunan ditanda. */
fun togolSolat(log: LogHari?, s: Waktu): LogHari {
    val k = kunciSlot(s)
    val asal = log ?: LogHari()
    val ada = asal.solat.orEmpty()
    val baru = if (k in ada) ada - k else SLOT.filter { it == k || it in ada }
    return asal.copy(solat = baru)
}

/**
 * Seperti web `tulisZikir`: semua lima slot ditulis, dan hanya id yang masih ada dalam
 * [idItem] (senarai semasa) disimpan. `n` ialah bilangan item semasa.
 */
fun togolZikir(log: LogHari?, s: Waktu, itemId: String, idItem: List<String>): LogHari {
    val k = kunciSlot(s)
    val asal = log ?: LogHari()
    val slot = SLOT.associateWith { asal.slot?.get(it).orEmpty() }.toMutableMap()
    slot[k] = slot.getValue(k).togol(itemId).filter { it in idItem }
    return asal.copy(slot = slot, n = idItem.size)
}

/** Log sebenar untuk reducer: tulisan tempatan yang masih belum disahkan menindih snapshot pelayan. */
fun logEfektif(pelayan: LogHari?, tertunda: LogHari?): LogHari? = tertunda ?: pelayan

/** Buang tulisan tertunda selepas berjaya, kecuali ada tulisan lebih baharu pada kunci yang sama. */
fun <K> bersihkanTertunda(tertunda: Map<K, LogHari>, kunci: K, ditulis: LogHari): Map<K, LogHari> =
    if (tertunda[kunci] == ditulis) tertunda - kunci else tertunda

fun ubahJumlah(log: LogHari?, delta: Int): LogHari {
    val asal = log ?: LogHari()
    return asal.copy(jumlah = maxOf(0, (asal.jumlah ?: 0) + delta))
}

fun togolSelesai(log: LogHari?): LogHari {
    val asal = log ?: LogHari()
    return asal.copy(selesai = asal.selesai != true)
}

/** "Hari ini" sentiasa mengikut MYT, bukan zon peranti. */
fun tarikhMyt(kini: Instant = Instant.now()): String = kini.atZone(MYT).toLocalDate().toString()

/** Setiap tahun dari tahun `mula` hingga tahun semasa, supaya baki Quran yang bermula tahun lalu sepadan dengan web. */
fun tahunDimuat(mula: String, hariIni: String): List<Int> {
    val a = mula.take(4).toIntOrNull() ?: return emptyList()
    val b = hariIni.take(4).toInt()
    return (a..b).toList()
}
