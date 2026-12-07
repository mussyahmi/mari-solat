package app.marisolat.tetapan

import org.junit.Assert.assertEquals
import org.junit.Test

class SaizTeksTest {
    @Test fun skalaMengikutId() {
        assertEquals(0.875f, SaizTeks.skala("kecil"), 0f)
        assertEquals(0.9375f, SaizTeks.skala("sederhana"), 0f)
        assertEquals(1f, SaizTeks.skala("normal"), 0f)
    }

    @Test fun idTidakDikenaliJatuhKeNormal() {
        assertEquals(1f, SaizTeks.skala(null), 0f)
        assertEquals(1f, SaizTeks.skala("besar"), 0f)
        assertEquals("normal", SaizTeks.sah("besar"))
        assertEquals("kecil", SaizTeks.sah("kecil"))
    }
}
