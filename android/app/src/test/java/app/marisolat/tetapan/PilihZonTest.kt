package app.marisolat.tetapan

import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Zon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PilihZonTest {
    private val asas = Tetapan(
        zon = "WLY01", namaZon = "Kuala Lumpur", zonManual = false,
        azanAktif = false, azanWaktu = WAKTU_FARDU.toSet(),
        bahasa = "ms", aksen = "ungu", gelap = null,
    )
    private val sgr = Zon("SGR01", "Selangor", "Gombak")

    @Test fun manual_takDitindih() {
        assertNull(putuskanZon(asas.copy(zonManual = true), sgr))
    }

    @Test fun auto_ditukar() {
        val h = putuskanZon(asas, sgr)!!
        assertEquals("SGR01", h.zon)
        assertEquals("Gombak", h.namaZon)
        assertFalse(h.zonManual)
    }

    @Test fun sama_tiadaPerubahan() {
        assertNull(putuskanZon(asas, Zon("WLY01", "WP", "Kuala Lumpur")))
    }

    @Test fun tiadaKesanan_null() {
        assertNull(putuskanZon(asas, null))
    }

    @Test fun pilihManual_menetapkan() {
        val h = pilihManual(asas, sgr)
        assertEquals("SGR01", h.zon)
        assertEquals(true, h.zonManual)
    }

    @Test fun kesanSemula_buangManual() {
        assertFalse(kesanSemula(asas.copy(zonManual = true)).zonManual)
    }
}
