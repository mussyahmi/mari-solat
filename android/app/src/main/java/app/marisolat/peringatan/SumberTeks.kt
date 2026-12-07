package app.marisolat.peringatan

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

const val API_HADIS = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions"

fun urlAyat(p: Peringatan.Ayat) =
    "https://api.alquran.cloud/v1/ayah/${p.surah}:${p.ayat}/editions/quran-uthmani,ms.basmeih,en.sahih"

/**
 * jsDelivr menolak sesetengah fail repo ini (403 "Package size exceeded") bila tiada dalam cache
 * CDN; salinan GitHub mentah ialah sandaran (sama seperti laman web).
 */
const val API_HADIS_SANDARAN = "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions"

fun urlHadis(edisi: String, no: Int, sandaran: Boolean = false) =
    "${if (sandaran) API_HADIS_SANDARAN else API_HADIS}/$edisi/$no.json"

/** GET ringkas; ralat HTTP dilempar supaya kad memaparkan keadaan gagal. */
fun ambilDenganOkHttp(http: OkHttpClient): suspend (String) -> String = { url ->
    withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body.string()
        }
    }
}

/**
 * Teks peringatan (`ambilTeks` web). Teks tidak berubah, jadi ia disimpan di cakera selepas kali
 * pertama (seperti `msolat_peringatan_teks_v1` web): kad yang pernah dibaca dipapar tanpa rangkaian.
 * Paling banyak empat permintaan serentak supaya halaman tidak menembak API percuma sekali gus,
 * dan dua kad yang meminta peringatan yang sama berkongsi satu permintaan. Permintaan berjalan
 * dalam skop sendiri: kad yang ditatal pergi tidak membatalkannya, dan hasilnya tetap disimpan.
 */
class SumberTeks(
    private val fail: File,
    private val skop: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val ambil: suspend (url: String) -> String,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val penyiri = MapSerializer(String.serializer(), Teks.serializer())

    private val kunci = Mutex()
    private val had = Semaphore(4)

    @Volatile private var cache: Map<String, Teks>? = null
    private val dalamProses = mutableMapOf<String, Deferred<Teks>>()

    /** Teks yang sudah ada dalam ingatan, tanpa menunggu: untuk bingkai pertama kad. */
    fun segera(id: String): Teks? = cache?.get(id)

    /** Dipanggil dengan [kunci] dipegang. */
    private suspend fun muatCache(): Map<String, Teks> {
        cache?.let { return it }
        val c = withContext(Dispatchers.IO) {
            runCatching { json.decodeFromString(penyiri, fail.readText()) }.getOrNull()
        } ?: emptyMap()
        cache = c
        return c
    }

    /** Teks [p]: dari cache jika ada, jika tidak diambil dari sumbernya. Melempar jika gagal. */
    suspend fun teks(p: Peringatan): Teks {
        val tugas = kunci.withLock {
            muatCache()[p.id]?.let { return it }
            dalamProses.getOrPut(p.id) { skop.async { ambilDariSumber(p) } }
        }
        return tugas.await()
    }

    private suspend fun ambilDariSumber(p: Peringatan): Teks {
        try {
            val t = had.withPermit {
                when (p) {
                    is Peringatan.Ayat -> huraiAyat(ambil(urlAyat(p)))
                    is Peringatan.Hadis -> coroutineScope {
                        val en = async { huraiHadis(ambilHadis("eng-${p.kitab.id}", p.no)) }
                        val bm = async { huraiHadis(ambilHadis("ind-${p.kitab.id}", p.no)) }
                        Teks(en = en.await(), bm = bm.await())
                    }
                }
            }
            // Ditulis dengan kunci dipegang: dua kad yang siap serentak tidak menulis salinan lama.
            kunci.withLock {
                val baru = muatCache() + (p.id to t)
                cache = baru
                withContext(Dispatchers.IO) { tulis(baru) }
            }
            return t
        } finally {
            kunci.withLock { dalamProses.remove(p.id) }
        }
    }

    /** jsDelivr dahulu, kemudian GitHub mentah jika jsDelivr gagal. */
    private suspend fun ambilHadis(edisi: String, no: Int): String =
        try { ambil(urlHadis(edisi, no)) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { ambil(urlHadis(edisi, no, sandaran = true)) }

    private fun tulis(isi: Map<String, Teks>) {
        runCatching {
            fail.parentFile?.mkdirs()
            val sementara = File.createTempFile(fail.name, ".tmp", fail.parentFile)
            sementara.writeText(json.encodeToString(penyiri, isi))
            if (!sementara.renameTo(fail)) {
                fail.delete()
                sementara.renameTo(fail)
            }
        } // storan penuh: ambil semula lain kali
    }
}
