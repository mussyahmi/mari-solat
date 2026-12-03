package app.marisolat.tetapan

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PrivasiTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun pemasanganBaharu_tandaSenyap() {
        assertEquals(KeputusanPrivasi.TANDA_DIAM, keputusanPrivasi(null))
    }

    @Test fun samaDenganSemasa_sembunyi() {
        assertEquals(KeputusanPrivasi.SEMBUNYI, keputusanPrivasi(PRIVASI_BERKUAT))
    }

    @Test fun tarikhLama_tunjuk() {
        assertEquals(KeputusanPrivasi.TUNJUK, keputusanPrivasi("2025-01-01"))
    }

    @Test fun tandaDilihat_disimpan() = runBlocking {
        val s = StorTetapan(PreferenceDataStoreFactory.create { tmp.newFile("p.preferences_pb").also { it.delete() } })
        assertNull(s.privasiDilihat.first())
        s.tandaPrivasiDilihat()
        assertEquals(PRIVASI_BERKUAT, s.privasiDilihat.first())
        assertEquals(KeputusanPrivasi.SEMBUNYI, keputusanPrivasi(s.privasiDilihat.first()))
    }
}
