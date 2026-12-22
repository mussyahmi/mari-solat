package app.marisolat.tetapan

import app.marisolat.solat.NamaZon
import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Zon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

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

    @Test fun kesanSemula_berjaya_buangManualDanTetapZon() {
        val h = kesanSemula(asas.copy(zonManual = true), sgr)!!
        assertEquals("SGR01", h.zon)
        assertEquals("Gombak", h.namaZon)
        assertFalse(h.zonManual)
    }

    @Test fun kesanSemula_zonSama_tetapBuangManual() {
        val h = kesanSemula(asas.copy(zonManual = true), Zon("WLY01", "WP", "Kuala Lumpur"))!!
        assertFalse(h.zonManual)
    }

    @Test fun kesanSemula_gagal_null_zonDanManualKekal() {
        // null = tiada perubahan, jadi bendera manual tidak disentuh
        assertNull(kesanSemula(asas.copy(zonManual = true), null))
    }

    /** Maklum terus selepas simpan (Tetapan ditutup); segarkan dan jadual tetap siap walaupun skop skrin dibatalkan. */
    @Test fun selesaikanZon_maklumDahulu_kerjaSiapWalaupunSkopSkrinDibatalkan() = runBlocking {
        val log = mutableListOf<String>()
        val apl = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val skrin = CoroutineScope(Job())
        val dimula = CompletableDeferred<Job>()
        skrin.launch {
            dimula.complete(
                selesaikanZon(
                    apl,
                    simpan = { log += "simpan" },
                    segarkan = { delay(50); log += "segarkan" },
                    jadualSemula = { log += "jadual" },
                    maklum = { log += "maklum" },
                ),
            )
            awaitCancellation()
        }
        val kerja = dimula.await()
        skrin.cancel() // seperti viewModelScope bila Tetapan ditutup, semasa segarkan masih berjalan
        kerja.join()
        assertEquals(listOf("simpan", "maklum", "segarkan", "jadual"), log)
    }

    @Test fun selesaikanZon_segarkanGagal_azanTetapDijadual() = runBlocking {
        val log = mutableListOf<String>()
        selesaikanZon(
            this,
            simpan = { log += "simpan" },
            segarkan = { throw java.io.IOException("luar talian") },
            jadualSemula = { log += "jadual" },
            maklum = { log += "maklum" },
        ).join()
        assertEquals(listOf("simpan", "maklum", "jadual"), log)
    }

    @Test fun namaRasmi_gantiDaerahApi_dan_migrasi() {
        val lama = NamaZon.peta
        NamaZon.peta = mapOf("WLY01" to "Kuala Lumpur, Putrajaya")
        try {
            val h = kesanSemula(asas, Zon("WLY01", "WP", "W.P. Kuala Lumpur"))!!
            assertEquals("Kuala Lumpur, Putrajaya", h.namaZon)
            assertEquals("Kuala Lumpur, Putrajaya", betulkanNamaZon(asas.copy(namaZon = "W.P. Kuala Lumpur"))!!.namaZon)
            assertNull(betulkanNamaZon(asas.copy(namaZon = "Kuala Lumpur, Putrajaya")))
            // Kod tiada dalam senarai: nama tersimpan kekal.
            assertNull(betulkanNamaZon(asas.copy(zon = "XXX99", namaZon = "Entah")))
            assertEquals("Entah", NamaZon.rasmi("XXX99", "Entah"))
        } finally { NamaZon.peta = lama }
    }
}
