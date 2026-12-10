package app.marisolat.qada

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PengawalQadaTest {
    @Test fun bolehTulisTest() {
        assertTrue(bolehTulis("u1", rekodDimuat = true, memuat = false, menyimpan = false))
        assertFalse(bolehTulis(null, rekodDimuat = true, memuat = false, menyimpan = false))
        // Belum dimuat atau muat gagal: tiada tulisan di atas baki sebenar.
        assertFalse(bolehTulis("u1", rekodDimuat = false, memuat = false, menyimpan = false))
        assertFalse(bolehTulis("u1", rekodDimuat = true, memuat = true, menyimpan = false))
        assertFalse(bolehTulis("u1", rekodDimuat = true, memuat = false, menyimpan = true))
    }

    @Test fun sebelumCabaranTest() {
        val p = PesertaCabaran("u1", "Helang Sabar", 2, 5, 3, 10, "2026-12-08", false)
        assertEquals(SebelumCabaran.Diketahui(p), sebelumCabaranUntukLog("2026-12", "2026-12", p))
        // Dibaca, dokumen tiada: diketahui sebagai null (Batal memadamnya).
        assertEquals(SebelumCabaran.Diketahui(null), sebelumCabaranUntukLog("2026-12", "2026-12", null))
        // Belum dibaca, atau bulan lain: tidak diketahui (Batal tidak menyentuhnya).
        assertEquals(SebelumCabaran.TidakDiketahui, sebelumCabaranUntukLog(null, "2026-12", null))
        assertEquals(SebelumCabaran.TidakDiketahui, sebelumCabaranUntukLog("2026-11", "2026-12", p))
    }
}
