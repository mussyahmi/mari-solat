package app.marisolat.kandungan

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Model `changelog.json` (dijana daripada lib/changelog.ts web; sama dengan https://marisolat.web.app/changelog.json). */
@Serializable
class Senarai(val ms: List<String> = emptyList(), val en: List<String> = emptyList()) {
    fun untuk(bahasa: String): List<String> = if (bahasa == "en") en else ms
}

@Serializable
class TajukDwi(val ms: String = "", val en: String = "") {
    fun untuk(bahasa: String): String = if (bahasa == "en") en else ms
}

/** Satu versi. Medan pilihan (tajuk, baiki) boleh tiada; ia tetap dipaparkan. */
@Serializable
class Entri(
    val versi: String = "",
    val tarikh: String = "",
    val tajuk: TajukDwi? = null,
    val perubahan: Senarai = Senarai(),
    val baiki: Senarai = Senarai(),
)

const val SEHALAMAN = 5
const val URL_APA_BARU = "https://marisolat.web.app/changelog.json"

private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

/** Huraikan fail; melontar jika bukan JSON yang sah (pemanggil jatuh balik ke salinan lain). */
fun muatApaBaru(teks: String): List<Entri> =
    json.parseToJsonElement(teks).jsonObject.getValue("entri").jsonArray
        .mapNotNull { runCatching { json.decodeFromJsonElement<Entri>(it) }.getOrNull() }
        .filter { it.versi.isNotBlank() && it.tarikh.isNotBlank() }

fun jumlahHalaman(bilangan: Int): Int = maxOf(1, (bilangan + SEHALAMAN - 1) / SEHALAMAN)

/** Hirisan satu halaman (bermula 1); nombor di luar julat dikepit. */
fun halaman(entri: List<Entri>, ke: Int, saiz: Int = SEHALAMAN): List<Entri> {
    val n = maxOf(1, (entri.size + saiz - 1) / saiz)
    val h = ke.coerceIn(1, n)
    return entri.drop((h - 1) * saiz).take(saiz)
}

/** "2026-12-21" kepada "21 Disember 2026" mengikut [bulan] (dua belas nama). Rosak: dipulangkan apa adanya. */
fun formatTarikh(iso: String, bulan: List<String>): String {
    val b = iso.split("-").map { it.toIntOrNull() }
    if (b.size != 3 || b.any { it == null }) return iso
    val (y, m, d) = b.map { it!! }
    if (m !in 1..12 || bulan.size < 12) return iso
    return "$d ${bulan[m - 1]} $y"
}

/** Sumber senarai: salinan cakera yang terakhir diambil, jika tiada, salinan yang dibungkus dalam aplikasi. */
object StoranApaBaru {
    private fun fail(k: Context) = File(k.filesDir, "changelog-cache.json")

    private fun daripada(teks: () -> String): List<Entri>? =
        runCatching { muatApaBaru(teks()) }.getOrNull()?.takeIf { it.isNotEmpty() }

    /** Segera, tanpa rangkaian: cache, kemudian bundle (fail kecil, boleh dibaca serta-merta). */
    fun segera(k: Context): List<Entri> =
        daripada { fail(k).readText() }
            ?: daripada { k.assets.open("changelog.json").bufferedReader().use { it.readText() } }
            ?: emptyList()

    /** Ambil senarai terkini dan simpan; null jika luar talian, tamat masa atau isi rosak. */
    suspend fun ambilTerkini(k: Context, url: String = URL_APA_BARU): List<Entri>? = withContext(Dispatchers.IO) {
        runCatching {
            val sambung = URL(url).openConnection() as HttpURLConnection
            // Pengawal: hadkan jumlah masa (termasuk DNS) dan putuskan sambungan bila skrin ditinggalkan.
            coroutineScope {
                val pengawal = launch {
                    try { delay(5_000) } finally { sambung.disconnect() }
                }
                try {
                    sambung.connectTimeout = 4_000
                    sambung.readTimeout = 4_000
                    sambung.useCaches = false
                    if (sambung.responseCode != 200) return@coroutineScope null
                    val teks = sambung.inputStream.bufferedReader().use { it.readText() }
                    val senarai = muatApaBaru(teks).takeIf { it.isNotEmpty() } ?: return@coroutineScope null
                    val sementara = File(k.filesDir, "changelog-cache.tmp")
                    sementara.writeText(teks)
                    sementara.renameTo(fail(k))
                    senarai
                } finally {
                    pengawal.cancel()
                }
            }
        }.getOrNull()
    }
}
