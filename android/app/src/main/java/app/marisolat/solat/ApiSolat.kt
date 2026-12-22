package app.marisolat.solat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

@Serializable
data class Zon(val jakimCode: String, val negeri: String, val daerah: String)

@Serializable
private data class ZonTerdekat(
    val zone: String,
    val state: String,
    val district: String,
)

/** Lokasi dibaca dengan baik tetapi tiada zon waktu solat untuknya (API menjawab 404, atau 500 dengan {"error": ...}, cth. di luar Malaysia). */
class TiadaZonException : IOException("Tiada zon untuk lokasi ini")

class ApiSolat(
    private val http: OkHttpClient,
    private val asas: String = "https://api.waktusolat.app",
) {
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun ambil(path: String, tiadaZon404: Boolean = false): String = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(asas + path).build()).execute().use { r ->
            val isi = r.body.string()
            // API menjawab 500 {"error":"No zone found for the given coordinates."} untuk lokasi tanpa zon.
            if (tiadaZon404 && (r.code == 404 || (!r.isSuccessful && isi.contains("\"error\"")))) throw TiadaZonException()
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            isi
        }
    }

    suspend fun bulan(zon: String, tahun: Int, bulan: Int): String =
        ambil("/v2/solat/$zon?year=$tahun&month=$bulan")

    suspend fun senaraiZon(): List<Zon> =
        json.decodeFromString(ListSerializer(Zon.serializer()), ambil("/zones"))

    suspend fun zonTerdekat(lat: Double, lng: Double): Zon {
        val z = json.decodeFromString(ZonTerdekat.serializer(), ambil("/zones/$lat/$lng", tiadaZon404 = true))
        return Zon(z.zone, z.state, NamaZon.rasmi(z.zone, z.district) ?: z.district)
    }
}
