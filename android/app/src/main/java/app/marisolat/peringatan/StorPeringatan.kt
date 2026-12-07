package app.marisolat.peringatan

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Topik pilihan dan peringatan yang disimpan, di peranti sahaja (localStorage web: kunci yang
 * sama). Simpanan ialah senarai tersusun, yang terbaru di hadapan, seperti di web; tiada segerak.
 */
class StorPeringatan(private val ds: DataStore<Preferences>) {
    private object K {
        val topik = stringPreferencesKey("msolat_peringatan_topik")
        val simpan = stringPreferencesKey("msolat_peringatan_simpan")
    }

    private val penyiri = ListSerializer(String.serializer())

    val topik: Flow<Topik> = ds.data.map { Topik.dari(it[K.topik]) }.distinctUntilChanged()

    val simpanan: Flow<List<String>> = ds.data.map { baca(it[K.simpan]) }.distinctUntilChanged()

    private fun baca(s: String?): List<String> =
        s?.let { runCatching { Json.decodeFromString(penyiri, it) }.getOrNull() }.orEmpty()

    suspend fun pilihTopik(t: Topik) {
        ds.edit { it[K.topik] = t.id }
    }

    suspend fun togolSimpan(id: String) {
        ds.edit { it[K.simpan] = Json.encodeToString(penyiri, togol(baca(it[K.simpan]), id)) }
    }
}
