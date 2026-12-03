package app.marisolat.tetapan

import org.junit.Assert.assertEquals
import org.junit.Test

class KeadaanPadamTest {
    @Test fun penggunaSama_kekal() {
        assertEquals(PadamKeadaan.AKAUN_KEKAL, keadaanUntuk(PadamKeadaan.AKAUN_KEKAL, "A", "A"))
    }

    @Test fun penggunaBerbeza_disetSemula() {
        assertEquals(PadamKeadaan.SEDIA, keadaanUntuk(PadamKeadaan.AKAUN_KEKAL, "A", "B"))
        assertEquals(PadamKeadaan.SEDIA, keadaanUntuk(PadamKeadaan.GAGAL, "A", "B"))
        assertEquals(PadamKeadaan.SEDIA, keadaanUntuk(PadamKeadaan.SIAP, "A", "B"))
    }

    @Test fun belumLogMasuk_siapKekal() {
        assertEquals(PadamKeadaan.SIAP, keadaanUntuk(PadamKeadaan.SIAP, "A", null))
    }
}
