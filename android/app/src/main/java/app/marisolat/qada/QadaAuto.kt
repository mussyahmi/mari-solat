package app.marisolat.qada

import app.marisolat.amalan.BULAN_PENDEK
import app.marisolat.amalan.SLOT
import app.marisolat.amalan.Uzur
import app.marisolat.amalan.tambahHari
import app.marisolat.amalan.uzurPada
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Qada automatik: solat yang tidak ditanda pada hari yang sudah selesai dalam Jejak Ibadah
 * masuk ke Qada dengan sendirinya, dan keluar semula bila ditanda. Port `lib/qadaAuto.ts`:
 * fungsi tulen sahaja. Tarikh "yyyy-MM-dd" (waktu Malaysia) dibandingkan sebagai teks.
 */

data class TetapanQadaAuto(val hidup: Boolean, val mula: String)

data class LejarQadaAuto(
    val ditambah: Map<String, List<String>> = emptyMap(),
    val baru: Map<String, List<String>> = emptyMap(),
    val diselesaikanHingga: String? = null,
)

data class Rancangan(
    val tambah: Map<String, List<String>>,
    val buang: Map<String, List<String>>,
    val lejar: LejarQadaAuto,
)

val LEJAR_KOSONG = LejarQadaAuto()

private val MYT: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

/** Hari terakhir yang sudah selesai: semalam sebaik Subuh hari ini (atau 06:30 MYT jika tidak diketahui) bermula, jika belum kelmarin. */
fun selesaiHingga(hariIni: String, subuhHariIni: Instant?, kini: Instant): String {
    val had = subuhHariIni ?: LocalDate.parse(hariIni).atTime(LocalTime.of(6, 30)).atZone(MYT).toInstant()
    return tambahHari(hariIni, if (kini >= had) -1 else -2)
}

private fun ikutSlot(s: Collection<String>): List<String> = SLOT.filter { it in s }

private fun MutableMap<String, List<String>>.simpan(d: String, s: List<String>) {
    if (s.isNotEmpty()) this[d] = s
}

fun rancangQadaAuto(
    tetapan: TetapanQadaAuto?,
    lejar: LejarQadaAuto,
    logSolat: Map<String, List<String>>,
    uzur: List<Uzur>,
    mulaSolat: String?,
    hingga: String,
): Rancangan {
    if (tetapan == null || !tetapan.hidup || mulaSolat == null) return Rancangan(emptyMap(), emptyMap(), lejar)

    val mula = if (tetapan.mula > mulaSolat) tetapan.mula else mulaSolat
    fun sasaran(d: String): List<String> {
        if (d < mula || d > hingga || uzurPada(uzur, d) != null) return emptyList()
        val ditanda = logSolat[d].orEmpty().toSet()
        return SLOT.filter { it !in ditanda }
    }

    val tarikh = lejar.ditambah.keys.toMutableSet()
    var d = mula
    while (d <= hingga) { tarikh.add(d); d = tambahHari(d, 1) }

    val tambah = mutableMapOf<String, List<String>>()
    val buang = mutableMapOf<String, List<String>>()
    val ditambah = mutableMapOf<String, List<String>>()
    val baru = mutableMapOf<String, List<String>>()
    val lama = lejar.ditambah

    for (t in tarikh.sorted()) {
        if (t > hingga) {
            // Di luar tetingkap: biarkan seperti sedia ada.
            lama[t]?.let { ditambah[t] = it }
            continue
        }
        val sas = sasaran(t)
        val ada = lama[t].orEmpty().toSet()
        val sasSet = sas.toSet()
        tambah.simpan(t, sas.filter { it !in ada })
        buang.simpan(t, ikutSlot(ada.filter { it !in sasSet }))
        ditambah.simpan(t, sas)
    }

    for (t in (lejar.baru.keys + tambah.keys).sorted()) {
        val keluar = buang[t].orEmpty().toSet()
        baru.simpan(t, ikutSlot((lejar.baru[t].orEmpty() + tambah[t].orEmpty()).filter { it !in keluar }))
    }

    return Rancangan(tambah, buang, LejarQadaAuto(ditambah, baru, hingga))
}

data class HasilKiraan(val counts: Map<String, Int>, val initialTotal: Int)

fun terapkanKiraan(counts: Map<String, Int>, initialTotal: Int, r: Rancangan): HasilKiraan {
    val hasil = counts.toMutableMap()
    for (s in SLOT) {
        var delta = 0
        for (sl in r.tambah.values) if (s in sl) delta++
        for (sl in r.buang.values) if (s in sl) delta--
        hasil[s] = maxOf(0, (counts[s] ?: 0) + delta)
    }
    // initialTotal bergerak ikut perubahan sebenar kiraan (kiraan tidak turun bawah 0).
    fun jumlah(c: Map<String, Int>) = SLOT.sumOf { c[it] ?: 0 }
    return HasilKiraan(hasil, maxOf(0, initialTotal + jumlah(hasil) - jumlah(counts)))
}

private fun label(slot: String) = slot.replaceFirstChar { it.uppercase() }

private fun tarikhPendek(d: String, bahasa: String): String {
    val (_, m, h) = d.split("-").map { it.toInt() }
    return "$h ${BULAN_PENDEK.getValue(if (bahasa == "en") "en" else "ms")[m - 1]}"
}

fun teksNotis(baru: Map<String, List<String>>, hariIni: String, bahasa: String): String? {
    val n = baru.values.sumOf { it.size }
    if (n == 0) return null
    val en = bahasa == "en"
    if (n > 1) return if (en) "$n unticked prayers were added to qada." else "$n solat yang tidak ditanda ditambah ke qada."
    val (d, slots) = baru.entries.first { it.value.isNotEmpty() }
    val semalam = d == tambahHari(hariIni, -1)
    val w = label(slots.first())
    return if (en) {
        val bila = if (semalam) "yesterday" else "on ${tarikhPendek(d, bahasa)}"
        "$w $bila wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker."
    } else {
        val bila = if (semalam) "semalam" else "pada ${tarikhPendek(d, bahasa)}"
        "$w $bila tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah."
    }
}

fun teksBuang(tarikh: String, slot: String, bahasa: String): String {
    val t = tarikhPendek(tarikh, bahasa)
    return if (bahasa == "en") "${label(slot)} on $t removed from qada" else "${label(slot)} $t dikeluarkan dari qada"
}
