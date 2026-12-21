package app.marisolat.kandungan

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Model `privasi.json` (dijana daripada lib/privasi.ts web). Tarikh dalam skrin dibina daripada [berkuat]. */
@Serializable
class BahagianPrivasi(val tajuk: String, val titik: List<String>)

@Serializable
class TeksPrivasi(
    val tajuk: String, val lede: String, val pengenalan: String,
    val bahagian: List<BahagianPrivasi>, val hubungi: String, val hubungiIsi: String,
)

@Serializable
class DasarPrivasi(val berkuat: String, val emel: String, val ms: TeksPrivasi, val en: TeksPrivasi) {
    fun untuk(bahasa: String): TeksPrivasi = if (bahasa == "en") en else ms

    companion object {
        @Volatile private var simpanan: DasarPrivasi? = null

        /** Salinan dalam ingatan jika sudah dimuat, tanpa membaca cakera. */
        fun disimpan(): DasarPrivasi? = simpanan

        /** Baca aset sekali; null jika hilang atau rosak. Panggil di luar thread utama. */
        fun cuba(k: Context): DasarPrivasi? = simpanan ?: runCatching {
            muatDasarPrivasi(k.assets.open("privasi.json").bufferedReader().use { it.readText() })
        }.getOrNull()?.also { simpanan = it }
    }
}

fun muatDasarPrivasi(teks: String): DasarPrivasi =
    Json { ignoreUnknownKeys = true }.decodeFromString(DasarPrivasi.serializer(), teks)
