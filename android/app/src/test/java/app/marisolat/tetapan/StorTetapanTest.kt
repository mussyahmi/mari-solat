package app.marisolat.tetapan

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StorTetapanTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun ds() = PreferenceDataStoreFactory.create { tmp.newFile("t.preferences_pb").also { it.delete() } }

    @Test fun lalai_danBulatPergi() = runBlocking {
        val d = ds()
        val s = StorTetapan(d)
        val a = s.aliran.first()
        assertNull(a.zon)
        assertEquals(WAKTU_FARDU.toSet(), a.azanWaktu)
        s.ubah { it.copy(zon = "SGR01", gelap = true, azanWaktu = setOf(Waktu.SUBUH)) }
        val b = s.aliran.first()
        assertEquals("SGR01", b.zon)
        assertEquals(true, b.gelap)
        assertEquals(setOf(Waktu.SUBUH), b.azanWaktu)
        s.ubah { it.copy(gelap = null) }
        assertNull(s.aliran.first().gelap)
        assertEquals(false, s.aliran.first().ikutLokasi)
        s.ubah { it.copy(ikutLokasi = true) }
        assertEquals(true, s.aliran.first().ikutLokasi)
    }

    @Test fun waktuTakDikenali_diabaikan() = runBlocking {
        val d = ds()
        d.edit { it[stringSetPreferencesKey("msolat_azan_waktu")] = setOf("SUBUH", "BUKAN") }
        assertEquals(setOf(Waktu.SUBUH), StorTetapan(d).aliran.first().azanWaktu)
    }
}
