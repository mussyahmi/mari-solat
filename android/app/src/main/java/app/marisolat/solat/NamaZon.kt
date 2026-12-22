package app.marisolat.solat

import android.content.Context
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Nama rasmi zon (daerah dari /zones), dimuat dari zon.json (dikongsi dengan web dan iOS).
 * Satu zon sentiasa dipapar dengan satu nama, sama ada dikesan atau dipilih.
 */
object NamaZon {
    @Volatile var peta: Map<String, String> = emptyMap()

    fun huraikan(teks: String): Map<String, String> =
        Json.decodeFromString(MapSerializer(String.serializer(), String.serializer()), teks)

    fun muat(k: Context) {
        if (peta.isNotEmpty()) return
        runCatching { peta = huraikan(k.assets.open("zon.json").bufferedReader().use { it.readText() }) }
    }

    /** Nama rasmi bagi [kod]; jika kod tiada dalam senarai, [ganti] (cth. daerah dari API). */
    fun rasmi(kod: String?, ganti: String?): String? = (kod?.let { peta[it] }) ?: ganti
}
