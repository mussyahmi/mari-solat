package app.marisolat.ilmu

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Model `ilmu.json` (dijana daripada lib/ilmu.ts web; jangan sunting fail itu dengan tangan). */
@Serializable
class Dwibahasa<T>(val ms: T, val en: T) {
    fun untuk(bahasa: String): T = if (bahasa == "en") en else ms
}

@Serializable
class ItemRukun(val name: String, val type: String, val note: String? = null)

@Serializable
class ItemWajib(val name: String, val note: String? = null)

@Serializable
class Dalil(val text: String, val source: String)

@Serializable
class ItemSah(val name: String, val desc: String, val quote: Dalil? = null)

@Serializable
class HalamanRukun(
    val tajuk: String, val lede: String, val semua: String, val notaTamaninah: String,
    val senarai: List<ItemRukun>,
)

@Serializable
class HalamanWajib(
    val tajuk: String, val lede: String, val tonton: String, val tajukVideo: String,
    val senarai: List<ItemWajib>,
)

@Serializable
class HalamanSah(
    val tajuk: String, val lede: String, val selepasTajuk: String, val selepasIsi: String,
    val senarai: List<ItemSah>,
)

@Serializable
class HalamanPembatal(val tajuk: String, val lede: String, val senarai: List<String>)

@Serializable
class Ilmu(
    val rukun: Dwibahasa<HalamanRukun>,
    val syaratWajib: Dwibahasa<HalamanWajib>,
    val syaratSah: Dwibahasa<HalamanSah>,
    val pembatal: Dwibahasa<HalamanPembatal>,
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun huraikan(teks: String): Ilmu = json.decodeFromString(serializer(), teks)

        @Volatile private var simpanan: Ilmu? = null

        /** Baca aset sekali sahaja; panggilan seterusnya memakai salinan dalam ingatan. */
        fun muat(k: Context): Ilmu = simpanan ?: synchronized(this) {
            simpanan ?: huraikan(k.assets.open("ilmu.json").bufferedReader().use { it.readText() }).also { simpanan = it }
        }

        /** Seperti [muat] tetapi null jika aset hilang atau rosak, supaya skrin tidak ranap. */
        fun cuba(k: Context): Ilmu? = runCatching { muat(k) }.getOrNull()
    }
}
