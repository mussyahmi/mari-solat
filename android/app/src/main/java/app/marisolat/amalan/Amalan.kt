package app.marisolat.amalan

/** Kotlin mirror of web `lib/amalan.ts` types. Slot names are the web's strings. */
val SLOT = listOf("subuh", "zohor", "asar", "maghrib", "isyak")

const val SYAWAL = 10
const val SASARAN_SYAWAL = 6

data class ItemZikir(val id: String, val nama: String)

sealed class Jadual {
    data object Harian : Jadual()

    /** 0 = Ahad ... 6 = Sabtu, seperti Date.getDay(). */
    data class Hari(val hari: List<Int>) : Jadual()

    /** Hari bulan Hijri, cth. [13, 14, 15]. */
    data class HijriTarikh(val tarikh: List<Int>) : Jadual()

    data object Syawal : Jadual()
}

/**
 * Teks jadual seperti `teksJadual` web; kata setiap bahasa dihantar masuk. Hari disusun
 * Isnin hingga Ahad, tarikh Hijri menaik.
 */
fun jadualKeTeks(
    j: Jadual?,
    setiapHari: String,
    namaHari: (Int) -> String,
    hijri: (String) -> String,
    syawal: (Int) -> String,
): String = when (j) {
    null, Jadual.Harian -> setiapHari
    is Jadual.Hari -> j.hari.sortedBy { (it + 6) % 7 }.joinToString(", ") { namaHari(it) }
    is Jadual.HijriTarikh -> hijri(j.tarikh.sorted().joinToString(", "))
    Jadual.Syawal -> syawal(SASARAN_SYAWAL)
}

data class Penanda(val surah: Int, val ayat: Int)

data class Amalan(
    val id: String,
    val nama: String,
    val jenis: String, // sasaran | zikir | solat | jadual
    val sasaran: Int? = null,
    val unit: String? = null,
    val item: List<ItemZikir>? = null,
    val jadual: Jadual? = null,
    val penanda: Penanda? = null,
    val quran: Boolean? = null,
    val warna: Int? = null,
    val mula: String,
    val susunan: Int,
) {
    companion object
}

data class LogHari(
    val jumlah: Int? = null,
    val slot: Map<String, List<String>>? = null,
    val n: Int? = null,
    val selesai: Boolean? = null,
    val solat: List<String>? = null,
) {
    companion object
}

typealias LogTahun = Map<String, LogHari>

sealed class Petak {
    data object Tiada : Petak()
    data object Kosong : Petak()
    data object Terlepas : Petak()
    data class Separa(val kadar: Double) : Petak()
    data object Penuh : Petak()
    data class Qada(val dilunas: Int) : Petak()
}

data class Nilaian(val petak: Map<String, Petak>, val bakiMasuk: Map<String, Int>)

/* ── Firestore mapping ─────────────────────────────────────────────── */

private fun Any?.int(): Int? = (this as? Number)?.toInt()

private fun Any?.senaraiInt(): List<Int> =
    (this as? List<*>)?.mapNotNull { it.int() } ?: emptyList()

@Suppress("UNCHECKED_CAST")
private fun Any?.senaraiString(): List<String>? =
    (this as? List<*>)?.mapNotNull { it as? String }

private fun jadualDariPeta(m: Map<*, *>): Jadual? = when (m["jenis"]) {
    "harian" -> Jadual.Harian
    "hari" -> Jadual.Hari(m["hari"].senaraiInt())
    "hijri" -> Jadual.HijriTarikh(m["tarikh"].senaraiInt())
    "syawal" -> Jadual.Syawal
    else -> null
}

fun Amalan.Companion.dariPeta(id: String, m: Map<String, Any?>): Amalan {
    val penanda = (m["penanda"] as? Map<*, *>)?.let {
        val s = it["surah"].int()
        val a = it["ayat"].int()
        if (s != null && a != null) Penanda(s, a) else null
    }
    val item = (m["item"] as? List<*>)?.mapNotNull {
        val x = it as? Map<*, *> ?: return@mapNotNull null
        ItemZikir(x["id"] as? String ?: "", x["nama"] as? String ?: "")
    }
    return Amalan(
        id = id,
        nama = m["nama"] as? String ?: "",
        jenis = m["jenis"] as? String ?: "sasaran",
        sasaran = m["sasaran"].int(),
        unit = m["unit"] as? String,
        item = item,
        jadual = (m["jadual"] as? Map<*, *>)?.let(::jadualDariPeta),
        penanda = penanda,
        quran = m["quran"] as? Boolean,
        warna = m["warna"].int(),
        mula = m["mula"] as? String ?: "",
        susunan = m["susunan"].int() ?: 0,
    )
}

fun LogHari.Companion.dariPeta(m: Map<String, Any?>): LogHari {
    val slot = (m["slot"] as? Map<*, *>)?.let { s ->
        buildMap<String, List<String>> {
            for ((k, v) in s) {
                val key = k as? String ?: continue
                put(key, v.senaraiString() ?: emptyList())
            }
        }
    }
    return LogHari(
        jumlah = m["jumlah"].int(),
        slot = slot,
        n = m["n"].int(),
        selesai = m["selesai"] as? Boolean,
        solat = m["solat"].senaraiString(),
    )
}

/** Null fields are omitted: never write nulls the web would not. */
fun LogHari.kePeta(): Map<String, Any> = buildMap {
    jumlah?.let { put("jumlah", it) }
    slot?.let { put("slot", it) }
    n?.let { put("n", it) }
    selesai?.let { put("selesai", it) }
    solat?.let { put("solat", it) }
}

/** Dokumen amalan seperti web: tanpa `id` dan tanpa medan null. */
fun Amalan.kePeta(): Map<String, Any> = buildMap {
    put("nama", nama)
    put("jenis", jenis)
    sasaran?.let { put("sasaran", it) }
    unit?.let { put("unit", it) }
    item?.let { l -> put("item", l.map { mapOf("id" to it.id, "nama" to it.nama) }) }
    jadual?.let { j ->
        put("jadual", when (j) {
            Jadual.Harian -> mapOf("jenis" to "harian")
            is Jadual.Hari -> mapOf("jenis" to "hari", "hari" to j.hari)
            is Jadual.HijriTarikh -> mapOf("jenis" to "hijri", "tarikh" to j.tarikh)
            Jadual.Syawal -> mapOf("jenis" to "syawal")
        })
    }
    penanda?.let { put("penanda", mapOf("surah" to it.surah, "ayat" to it.ayat)) }
    quran?.let { put("quran", it) }
    warna?.let { put("warna", it) }
    put("mula", mula)
    put("susunan", susunan)
}
