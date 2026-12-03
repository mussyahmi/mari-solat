package app.marisolat.kiblat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KiblatTest {
    @Test fun bearingKualaLumpur() = assertEquals(292.54, bearingKiblat(3.139, 101.6869), 0.01)
    @Test fun bearingJohorBahru() = assertEquals(292.97, bearingKiblat(1.4927, 103.7414), 0.01)

    @Test fun selisihNegatif() = assertEquals(-78.0, selisih(292.0, 10.0), 1e-9)
    @Test fun selisihMelintasiUtara() = assertEquals(20.0, selisih(10.0, 350.0), 1e-9)
    @Test fun selisihSetengahPusingan() = assertEquals(-180.0, selisih(0.0, 180.0), 1e-9)

    @Test fun menghadapDalamToleransi() {
        assertTrue(menghadap(5.0))
        assertTrue(menghadap(-4.9))
        assertFalse(menghadap(5.1))
    }

    @Test fun namaArahMs() {
        assertEquals("Barat laut", namaArah(292.54, "ms"))
        assertEquals("Utara", namaArah(359.0, "ms"))
        assertEquals("Timur", namaArah(90.0, "ms"))
    }

    @Test fun namaArahEn() {
        assertEquals("Northwest", namaArah(292.54, "en"))
        assertEquals("North", namaArah(0.0, "en"))
    }

    @Test fun purataSudutMelintasiNol() {
        // 359 -> 1 mesti bergerak 2 darjah ke hadapan, bukan 358 ke belakang.
        assertEquals(0.0, lancarkanSudut(359.0, 1.0, 0.5), 1e-9)
    }
}
