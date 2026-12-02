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

class ApiSolat(
    private val http: OkHttpClient,
    private val asas: String = "https://api.waktusolat.app",
) {
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun ambil(path: String): String = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(asas + path).build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body.string()
        }
    }

    suspend fun bulan(zon: String, tahun: Int, bulan: Int): String =
        ambil("/v2/solat/$zon?year=$tahun&month=$bulan")

    suspend fun senaraiZon(): List<Zon> =
        json.decodeFromString(ListSerializer(Zon.serializer()), ambil("/zones"))

    suspend fun zonTerdekat(lat: Double, lng: Double): Zon {
        val z = json.decodeFromString(ZonTerdekat.serializer(), ambil("/zones/$lat/$lng"))
        return Zon(z.zone, z.state, z.district)
    }
}
