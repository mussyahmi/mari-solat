package app.marisolat.tetapan

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import org.junit.rules.TemporaryFolder

class PrivasiTest {
    @get:Rule val tmp = TemporaryFolder()

    private val lama = LocalDate.of(2025, 1, 1)

    @Test fun tidakLogMasuk_sembunyi() {
        assertEquals(KeputusanPrivasi.SEMBUNYI, keputusanPrivasi(false, null, null, lama))
        assertEquals(KeputusanPrivasi.SEMBUNYI, keputusanPrivasi(false, "2025-01-01", "2025-01-01", lama))
    }

    @Test fun akaunSudahLihat_sembunyi() {
        assertEquals(KeputusanPrivasi.SEMBUNYI, keputusanPrivasi(true, PRIVASI_BERKUAT, null, lama))
    }

    @Test fun akaunLamaBelumLihat_tunjuk() {
        assertEquals(KeputusanPrivasi.TUNJUK, keputusanPrivasi(true, null, null, lama))
        assertEquals(KeputusanPrivasi.TUNJUK, keputusanPrivasi(true, "2025-01-01", "2025-01-01", lama))
    }

    @Test fun pemindahan_tempatanSudahLihat_tandaSenyap() {
        assertEquals(KeputusanPrivasi.TANDA_DIAM, keputusanPrivasi(true, null, PRIVASI_BERKUAT, lama))
        assertEquals(KeputusanPrivasi.TANDA_DIAM, keputusanPrivasi(true, "2025-01-01", PRIVASI_BERKUAT, lama))
    }

    @Test fun akaunBaharu_tandaSenyap() {
        assertEquals(KeputusanPrivasi.TANDA_DIAM, keputusanPrivasi(true, null, null, LocalDate.parse(PRIVASI_BERKUAT)))
        assertEquals(KeputusanPrivasi.TANDA_DIAM, keputusanPrivasi(true, null, null, LocalDate.of(2027, 1, 5)))
        assertEquals(KeputusanPrivasi.TUNJUK, keputusanPrivasi(true, null, null, LocalDate.of(2026, 12, 2)))
    }

    @Test fun tandaDilihat_disimpan() = runBlocking {
        val s = StorTetapan(PreferenceDataStoreFactory.create { tmp.newFile("p.preferences_pb").also { it.delete() } })
        assertNull(s.privasiDilihat.first())
        s.tandaPrivasiDilihat()
        assertEquals(PRIVASI_BERKUAT, s.privasiDilihat.first())
    }
}
