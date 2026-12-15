package app.marisolat.qada

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Jadual yang sama dengan `SegerakQadaTest.swift` (Teras iOS). */
class SegerakQadaTest {
    private val hariIni = "2026-12-09"

    private fun rekod(kira: Int = 0, streak: Int = 0, logTerakhir: String = "", logHariIni: Int = 0) =
        RekodQada.BAHARU.copy(
            kira = KiraQada(kira), streak = streak, logTerakhir = logTerakhir, logHariIni = KiraQada(logHariIni),
        )

    private fun t(
        wujud: Boolean = true, tempatan: Boolean = false, cache: Boolean = false, diterima: Boolean = true,
        simpan: Boolean = false, taip: Boolean = false,
    ) = tindakanSnapshot(wujud, tempatan, cache, diterima, simpan, taip)

    @Test fun tindakanSnapshotTest() {
        assertEquals(TindakanSnapshot.GUNA, t())
        // Dokumen tiada menurut pelayan: rekod baharu digunakan.
        assertEquals(TindakanSnapshot.GUNA, t(wujud = false))
        // Gema tulisan sendiri diabaikan, walaupun sedang menyimpan.
        assertEquals(TindakanSnapshot.ABAI, t(tempatan = true))
        assertEquals(TindakanSnapshot.ABAI, t(tempatan = true, simpan = true))
        // "Tiada" daripada cache sahaja (luar talian) tidak pernah menjadi baki sifar.
        assertEquals(TindakanSnapshot.ABAI, t(wujud = false, cache = true))
        assertEquals(TindakanSnapshot.ABAI, t(wujud = false, cache = true, diterima = false))
        // Cache sebelum pelayan menjawab: sandaran sahaja.
        assertEquals(TindakanSnapshot.SANDARAN, t(cache = true, diterima = false))
        assertEquals(TindakanSnapshot.SANDARAN, t(cache = true, diterima = false, simpan = true))
        // Selepas pelayan menjawab, cache (sambungan terputus) digunakan.
        assertEquals(TindakanSnapshot.GUNA, t(cache = true))
        // Simpanan berjalan atau baki sedang ditaip: dipegang.
        assertEquals(TindakanSnapshot.TAHAN, t(simpan = true))
        assertEquals(TindakanSnapshot.TAHAN, t(taip = true))
        assertEquals(TindakanSnapshot.TAHAN, t(wujud = false, taip = true))
    }

    @Test fun patutTulisSemulaTest() {
        val m = rekod(streak = 3, logTerakhir = "2026-12-01")
        assertTrue(patutTulisSemula(true, false, m, null))
        assertFalse(patutTulisSemula(false, false, m, null))
        // Cache mungkin lapuk: tiada tulisan.
        assertFalse(patutTulisSemula(true, true, m, null))
        // Dokumen mentah yang sama sudah ditulis semula: tidak berulang.
        assertFalse(patutTulisSemula(true, false, m, m))
        assertTrue(patutTulisSemula(true, false, m, rekod(streak = 2, logTerakhir = "2026-12-01")))
    }

    @Test fun lupakanSebelumCabaranTest() {
        val lama = rekod(kira = 8, streak = 2, logTerakhir = hariIni, logHariIni = 2)
        // Snapshot sama (gema yang disahkan pelayan): dikekalkan.
        assertFalse(lupakanSebelumCabaran(lama, lama, hariIni))
        // Baki sahaja berubah (Ubah baki di peranti lain): dikekalkan.
        assertFalse(lupakanSebelumCabaran(lama, rekod(kira = 20, streak = 2, logTerakhir = hariIni, logHariIni = 2), hariIni))
        // Log hari ini diubah di peranti lain.
        assertTrue(lupakanSebelumCabaran(lama, rekod(kira = 7, streak = 2, logTerakhir = hariIni, logHariIni = 3), hariIni))
        // Dibatalkan di peranti lain.
        assertTrue(lupakanSebelumCabaran(lama, rekod(kira = 10, streak = 1, logTerakhir = "", logHariIni = 2), hariIni))
        // Log pertama hari ini di peranti lain (tiada log tempatan sebelumnya).
        assertTrue(lupakanSebelumCabaran(rekod(kira = 10), lama, hariIni))
        // Hari baharu.
        assertTrue(lupakanSebelumCabaran(lama, lama, "2026-12-10"))
    }

    @Test fun tamatSegerakTest() {
        assertEquals(TamatSegerak.GUNA_SANDARAN, tamatSegerak(adaSandaran = true, rekodDimuat = false))
        assertEquals(TamatSegerak.GUNA_SANDARAN, tamatSegerak(adaSandaran = true, rekodDimuat = true))
        assertEquals(TamatSegerak.GAGAL, tamatSegerak(adaSandaran = false, rekodDimuat = false))
        assertEquals(TamatSegerak.TUNGGU, tamatSegerak(adaSandaran = false, rekodDimuat = true))
    }

    @Test fun msTungguPelayanTest() {
        assertEquals(10_000L, MS_TUNGGU_PELAYAN)
    }

    @Test fun patutPasangSemulaTest() {
        assertFalse(patutPasangSemula(hariIni, hariIni, menyimpan = false, menaip = false))
        assertTrue(patutPasangSemula("2026-11-30", "2026-12-01", menyimpan = false, menaip = false))
        assertFalse(patutPasangSemula("2026-11-30", "2026-12-01", menyimpan = true, menaip = false))
        assertFalse(patutPasangSemula("2026-11-30", "2026-12-01", menyimpan = false, menaip = true))
    }
}
