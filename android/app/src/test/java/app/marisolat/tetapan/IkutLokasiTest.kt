package app.marisolat.tetapan

import app.marisolat.solat.Zon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IkutLokasiTest {
    private val asas = Tetapan(zon = "WLY01", namaZon = "Kuala Lumpur", zonManual = false, ikutLokasi = true)
    private val sgr = Zon("SGR01", "Selangor", "Gombak")

    @Test fun lalai_mati() {
        assertFalse(Tetapan().ikutLokasi)
        assertFalse(perluKesanLatar(Tetapan(), izinLatar = true))
    }

    @Test fun perlu_hanyaJikaHidupIzinDanBukanManual() {
        assertTrue(perluKesanLatar(asas, izinLatar = true))
        assertFalse(perluKesanLatar(asas, izinLatar = false))
        assertFalse(perluKesanLatar(asas.copy(ikutLokasi = false), izinLatar = true))
        assertFalse(perluKesanLatar(asas.copy(zonManual = true), izinLatar = true))
    }

    @Test fun zonBerubah_diterap() {
        val h = zonLatar(asas, izinLatar = true, dikesan = sgr)!!
        assertEquals("SGR01", h.zon)
        assertEquals("Gombak", h.namaZon)
        assertFalse(h.zonManual)
        assertTrue(h.ikutLokasi)
    }

    @Test fun zonSama_tiadaPerubahan() {
        assertNull(zonLatar(asas, izinLatar = true, dikesan = Zon("WLY01", "WP", "Kuala Lumpur")))
    }

    @Test fun gagalKesan_tiadaPerubahan() {
        assertNull(zonLatar(asas, izinLatar = true, dikesan = null))
    }

    @Test fun manual_menang() {
        assertNull(zonLatar(asas.copy(zonManual = true), izinLatar = true, dikesan = sgr))
    }

    @Test fun tanpaIzinAtauMati_tiadaPerubahan() {
        assertNull(zonLatar(asas, izinLatar = false, dikesan = sgr))
        assertNull(zonLatar(asas.copy(ikutLokasi = false), izinLatar = true, dikesan = sgr))
    }

    @Test fun suis_perluPilihanDanIzin() {
        assertTrue(suisIkutLokasi(asas, izinLatar = true))
        assertFalse(suisIkutLokasi(asas, izinLatar = false))
        assertFalse(suisIkutLokasi(asas.copy(ikutLokasi = false), izinLatar = true))
    }
}
