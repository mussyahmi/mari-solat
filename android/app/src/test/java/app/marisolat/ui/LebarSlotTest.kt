package app.marisolat.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LebarSlotTest {
    private fun jumlah(l: List<Float>) = l.sum()

    @Test fun muatDenganPadPenuh() {
        // Lebihan 300 - (30+80+30) - 5*... dibahagi sama rata; setiap tab >= label + 2 pad.
        val w = lebarSlot(listOf(30f, 80f, 30f), 300f, 10f, 24f)
        assertEquals(300f, jumlah(w), 0.01f)
        assertEquals(w[0], w[2], 0.01f)
        assertEquals(50f, w[1] - w[0], 0.01f) // beza lebar = beza label
        assertTrue(w[1] >= 100f)
    }

    @Test fun padDikecilkanBilaSempit() {
        // 140 label + 3*2*10 = 200 > 170: pad menjadi 5, tiada label dipotong.
        val w = lebarSlot(listOf(30f, 80f, 30f), 170f, 10f, 24f)
        assertEquals(170f, jumlah(w), 0.01f)
        assertEquals(90f, w[1], 0.01f)
        assertEquals(40f, w[0], 0.01f)
    }

    @Test fun labelTidakMuatDibahagiIkutNisbah() {
        val w = lebarSlot(listOf(50f, 100f, 50f), 100f, 10f, 24f)
        assertEquals(100f, jumlah(w), 0.01f)
        assertEquals(50f, w[1], 0.01f)
        assertEquals(25f, w[0], 0.01f)
    }

    @Test fun labelPendekSekurangKurangnyaIkon() {
        val w = lebarSlot(listOf(5f, 5f), 48f, 0f, 24f)
        assertEquals(listOf(24f, 24f), w)
    }
}
