package app.marisolat.amalan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetaTest {
    @Test fun logHariPusingan() {
        val l = LogHari(slot = mapOf("subuh" to listOf("a")), n = 4)
        assertEquals(l, LogHari.dariPeta(l.kePeta()))
        assertEquals(setOf("slot", "n"), l.kePeta().keys)
    }

    @Test fun jumlahLongDanDouble() {
        assertEquals(3, LogHari.dariPeta(mapOf("jumlah" to 3L)).jumlah)
        assertEquals(3, LogHari.dariPeta(mapOf("jumlah" to 3.0)).jumlah)
    }

    @Test fun amalanPusingan() {
        val semua = listOf(
            Amalan("x", "Zikir", "zikir", item = listOf(ItemZikir("i1", "A")), mula = "2026-01-01", susunan = -3, warna = 1),
            Amalan("x", "Quran", "sasaran", sasaran = 2, unit = "muka surat", quran = true,
                penanda = Penanda(2, 255), mula = "2026-01-01", susunan = 2),
            Amalan("x", "Puasa", "jadual", jadual = Jadual.Hari(listOf(1, 4)), mula = "2026-01-01", susunan = 3),
            Amalan("x", "Bidh", "jadual", jadual = Jadual.HijriTarikh(listOf(13, 14)), mula = "2026-01-01", susunan = 4),
            Amalan("x", "Syawal", "jadual", jadual = Jadual.Syawal, mula = "2026-01-01", susunan = 5),
            Amalan("x", "Harian", "jadual", jadual = Jadual.Harian, mula = "2026-01-01", susunan = 6),
            Amalan("x", "Solat", "solat", mula = "2026-01-01", susunan = 0),
        )
        for (a in semua) assertEquals(a, Amalan.dariPeta("x", a.kePeta()))
    }

    @Test fun bentukSamaDenganWeb() {
        val m = Amalan("x", "Q", "sasaran", sasaran = 1, penanda = Penanda(1, 2),
            jadual = Jadual.HijriTarikh(listOf(13)), mula = "2026-01-01", susunan = 0).kePeta()
        assertFalse(m.containsKey("id"))
        assertFalse(m.containsKey("unit"))
        assertEquals(mapOf("surah" to 1, "ayat" to 2), m["penanda"])
        assertEquals(mapOf("jenis" to "hijri", "tarikh" to listOf(13)), m["jadual"])
    }

    @Test fun dokumenTidakSahDilangkau() {
        assertNull(Amalan.dariDokumen("a", mapOf("nama" to "x", "mula" to "", "jenis" to "solat")))
        assertNull(Amalan.dariDokumen("a", mapOf("nama" to "x", "mula" to "2026-01-01")))
        assertTrue(Amalan.dariDokumen("a", mapOf("nama" to "x", "mula" to "2026-01-01", "jenis" to "solat")) != null)
    }

    @Test fun lalaiMengikutWeb() {
        val sedia = listOf(
            Amalan("1", "Solat", "solat", mula = "2026-01-01", susunan = -2),
            Amalan("2", "Lain", "sasaran", mula = "2026-01-01", susunan = 5),
        )
        val perlu = lalaiYangPerlu(sedia, "2026-12-02", "ms")
        assertEquals(listOf("zikir", "sasaran"), perlu.map { it.jenis })
        assertEquals(listOf(-4, -3), perlu.map { it.susunan }) // min(0,-2,5) - 2 = -4
        assertEquals(emptyList<Amalan>(), lalaiYangPerlu(
            sedia + cadangan("2026-12-02", "ms").drop(1), "2026-12-02", "ms"))
        assertEquals(listOf(-3, -2, -1), lalaiYangPerlu(emptyList(), "2026-12-02", "en").map { it.susunan })
    }
}
