package app.marisolat.qada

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
}
