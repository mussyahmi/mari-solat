package app.marisolat.lawatan

import android.os.Build
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import java.util.concurrent.atomic.AtomicBoolean
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/** Kunci tarikh hari ini (YYYY-MM-DD, Gregorian, tanpa pengaruh locale). */
fun kunciTarikh(t: LocalDate): String =
    DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT).format(t)

/** Rekod sekali sehari bagi setiap peranti: langkau jika tarikh terakhir yang direkod sama dengan hari ini. */
fun perluRekod(terakhir: String?, hariIni: String): Boolean = terakhir != hariIni

/** `MariSolat android <versi>; <model peranti>; Android <versi OS>`, dihadkan 400 aksara. */
fun binaUa(versiApl: String, pengeluar: String, model: String, versiOs: String): String {
    val peranti = if (model.startsWith(pengeluar, ignoreCase = true)) model else "$pengeluar $model"
    return "MariSolat android $versiApl; ${peranti.trim()}; Android $versiOs".take(400)
}

/** Penjaga dalam proses: hanya satu rekod berjalan pada satu masa. */
class PenjagaSekali {
    private val jalan = AtomicBoolean(false)
    fun cuba(): Boolean = jalan.compareAndSet(false, true)
    fun lepas() = jalan.set(false)
}

/**
 * Rekod lawatan harian ke koleksi `visits` (sumber "android"). Senyap: sebarang kegagalan
 * ditelan dan percubaan seterusnya berlaku apabila aplikasi ke latar depan lagi.
 */
class RekodLawatan(private val ds: DataStore<Preferences>, private val zon: suspend () -> String?) {
    private object K {
        val uuid = stringPreferencesKey("msolat_uid")
        val tarikh = stringPreferencesKey("msolat_lawatan_tarikh")
    }

    private companion object { val penjaga = PenjagaSekali() }

    suspend fun rekod(versiApl: String) {
        if (!penjaga.cuba()) return
        try {
            val hariIni = kunciTarikh(LocalDate.now())
            if (!perluRekod(ds.data.first()[K.tarikh], hariIni)) return
            var uuid = ds.data.first()[K.uuid]
            if (uuid.isNullOrBlank()) {
                uuid = UUID.randomUUID().toString()
                ds.edit { it[K.uuid] = uuid }
            }
            val data = mutableMapOf<String, Any>(
                "uuid" to uuid,
                "zone" to (zon() ?: ""),
                "timestamp" to Timestamp.now(),
                "ua" to binaUa(versiApl, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE),
                "sumber" to "android",
            )
            FirebaseAuth.getInstance().currentUser?.uid?.let { data["uid"] = it }
            // Dikira selesai sebaik sahaja tulisan diberi kepada SDK (beratur setempat, dihantar
            // apabila ada talian), supaya latar depan luar talian tidak menimbun tulisan.
            FirebaseFirestore.getInstance().collection("visits").add(data)
            ds.edit { it[K.tarikh] = hariIni }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("RekodLawatan", "Lawatan tidak direkod", e)
        } finally {
            penjaga.lepas()
        }
    }
}
