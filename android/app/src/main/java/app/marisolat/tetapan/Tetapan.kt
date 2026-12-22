package app.marisolat.tetapan

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Tetapan(
    val zon: String? = null,
    val namaZon: String? = null,
    val zonManual: Boolean = false,
    val azanAktif: Boolean = false,
    val azanWaktu: Set<Waktu> = WAKTU_FARDU.toSet(),
    val bahasa: String = "ms",
    val aksen: String = "ungu",
    val gelap: Boolean? = null,
    val saizTeks: String = SaizTeks.LALAI,
    /** "Ikut lokasi semasa berjalan": zon dikesan semula di latar belakang (KerjaLokasi). */
    val ikutLokasi: Boolean = false,
)

class StorTetapan(private val ds: DataStore<Preferences>) {
    private object K {
        val zon = stringPreferencesKey("msolat_zone_code")
        val namaZon = stringPreferencesKey("msolat_zone_name")
        val manual = booleanPreferencesKey("msolat_manual_zone")
        val azan = booleanPreferencesKey("msolat_azan_on")
        val azanWaktu = stringSetPreferencesKey("msolat_azan_waktu")
        val bahasa = stringPreferencesKey("msolat_bahasa")
        val aksen = stringPreferencesKey("msolat_aksen")
        val gelap = booleanPreferencesKey("msolat_gelap")
        val saizTeks = stringPreferencesKey("msolat_saiz_teks")
        val privasiDilihat = stringPreferencesKey("msolat_privasi_dilihat")
        val ikutLokasi = booleanPreferencesKey("msolat_ikut_lokasi")
    }

    val aliran: Flow<Tetapan> = ds.data.map { baca(it) }

    /** Tarikh dasar privasi yang terakhir dilihat pada peranti ini (untuk pemindahan ke akaun), atau null. */
    val privasiDilihat: Flow<String?> = ds.data.map { it[K.privasiDilihat] }

    suspend fun tandaPrivasiDilihat() {
        ds.edit { it[K.privasiDilihat] = PRIVASI_BERKUAT }
    }

    suspend fun ubah(f: (Tetapan) -> Tetapan) {
        ds.edit { p ->
            val t = f(baca(p))
            tulis(p, K.zon, t.zon)
            tulis(p, K.namaZon, t.namaZon)
            p[K.manual] = t.zonManual
            p[K.azan] = t.azanAktif
            p[K.azanWaktu] = t.azanWaktu.map { it.name }.toSet()
            p[K.bahasa] = t.bahasa
            p[K.aksen] = t.aksen
            tulis(p, K.gelap, t.gelap)
            p[K.saizTeks] = SaizTeks.sah(t.saizTeks)
            p[K.ikutLokasi] = t.ikutLokasi
        }
    }

    private fun <T> tulis(p: androidx.datastore.preferences.core.MutablePreferences, k: Preferences.Key<T>, v: T?) {
        if (v == null) p.remove(k) else p[k] = v
    }

    private fun baca(p: Preferences): Tetapan {
        val asal = Tetapan()
        val waktu = p[K.azanWaktu]?.mapNotNull { n -> Waktu.entries.firstOrNull { it.name == n } }?.toSet()
        return Tetapan(
            zon = p[K.zon],
            namaZon = p[K.namaZon],
            zonManual = p[K.manual] ?: asal.zonManual,
            azanAktif = p[K.azan] ?: asal.azanAktif,
            azanWaktu = waktu ?: asal.azanWaktu,
            bahasa = p[K.bahasa]?.takeIf { it == "ms" || it == "en" } ?: asal.bahasa,
            aksen = p[K.aksen]?.takeIf { it.isNotBlank() } ?: asal.aksen,
            gelap = p[K.gelap],
            saizTeks = SaizTeks.sah(p[K.saizTeks]),
            ikutLokasi = p[K.ikutLokasi] ?: asal.ikutLokasi,
        )
    }
}
