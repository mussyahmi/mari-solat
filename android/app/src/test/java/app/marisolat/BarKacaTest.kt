package app.marisolat

import app.marisolat.ui.KeadaanBar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarKacaTest {
    private fun bar() = KeadaanBar(ambang = 4f, dekatAtas = 50f, ambangSelepasKetik = 80f)

    // Tatal ke bawah sejauh [jarak] dalam langkah kecil.
    private fun KeadaanBar.bawah(jarak: Float, pengguna: Boolean, langkah: Float = 10f) {
        var baki = jarak
        while (baki > 0f) {
            tatal(-langkah, 0f, pengguna)
            baki -= langkah
        }
    }

    @Test fun menatalKeBawahMengecil() {
        val b = bar()
        b.bawah(300f, pengguna = true)
        assertFalse(b.nampak)
    }

    @Test fun ketikMengembangDanMengabaikanLungsur() {
        val b = bar()
        b.bawah(300f, pengguna = true)
        assertFalse(b.nampak)
        b.kembang()
        assertTrue(b.nampak)
        b.bawah(600f, pengguna = false) // baki lungsur
        assertTrue(b.nampak)
    }

    @Test fun seretanBaharuTidakCukupJauhTidakMengecil() {
        val b = bar()
        b.bawah(300f, pengguna = true)
        b.kembang()
        b.bawah(300f, pengguna = false)
        b.bawah(60f, pengguna = true)
        assertTrue(b.nampak)
    }

    @Test fun seretanBaharuMelepasiAmbangMengecil() {
        val b = bar()
        b.bawah(300f, pengguna = true)
        b.kembang()
        b.bawah(300f, pengguna = false)
        b.bawah(100f, pengguna = true)
        assertFalse(b.nampak)
    }

    @Test fun menatalKeAtasSelepasKetikKekalKembang() {
        val b = bar()
        b.bawah(300f, pengguna = true)
        b.kembang()
        b.tatal(30f, 0f, true)
        assertTrue(b.nampak)
    }
}
