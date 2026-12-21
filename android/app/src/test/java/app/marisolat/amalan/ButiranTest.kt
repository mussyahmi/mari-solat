package app.marisolat.amalan

import app.marisolat.solat.Waktu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ButiranTest {
    private val myt = ZoneId.of("Asia/Kuala_Lumpur")

    private fun a(id: String, mula: String, jenis: String = "sasaran", jadual: Jadual? = null, sasaran: Int? = null) =
        Amalan(id = id, nama = id, jenis = jenis, sasaran = sasaran, jadual = jadual, mula = mula, susunan = 0)

    private fun jam(h: Int, m: Int): Instant = LocalDateTime.of(2026, 12, 21, h, m).atZone(myt).toInstant()

    @Test fun awalNavigasiAmbilMulaTerawal() {
        val s = listOf(a("x", "2026-03-01"), a("y", "2025-11-20"), a("z", "2026-01-05"))
        assertEquals("2025-11-20", awalNavigasi(s, "2026-12-21"))
        // Tiada amalan, atau mula selepas hari ini: berhenti pada hari ini (seperti `reduce` web).
        assertEquals("2026-12-21", awalNavigasi(emptyList(), "2026-12-21"))
        assertEquals("2026-12-21", awalNavigasi(listOf(a("x", "2027-01-01")), "2026-12-21"))
    }

    @Test fun pengawalBelumMasuk() {
        val masa = mapOf(
            Waktu.SUBUH to jam(5, 50), Waktu.ZOHOR to jam(13, 10), Waktu.ASAR to jam(16, 20),
            Waktu.MAGHRIB to jam(19, 5), Waktu.ISYAK to jam(20, 20),
        )
        val kini = jam(14, 0)
        val h = "2026-12-21"
        assertFalse(solatBelumMasuk(Waktu.ZOHOR, masa, kini, h, h))
        assertTrue(solatBelumMasuk(Waktu.ISYAK, masa, kini, h, h))
        assertTrue(solatBelumMasuk(Waktu.ASAR, masa, kini, h, h))
        // Tepat pada waktunya sudah masuk.
        assertFalse(solatBelumMasuk(Waktu.ASAR, masa, jam(16, 20), h, h))
        // Hari lepas: dibenarkan.
        assertFalse(solatBelumMasuk(Waktu.ISYAK, masa, kini, "2026-12-20", h))
        // Tiada data waktu: dibenarkan.
        assertFalse(solatBelumMasuk(Waktu.ISYAK, emptyMap(), kini, h, h))
        assertFalse(solatBelumMasuk(Waktu.ISYAK, null, kini, h, h))
    }

    @Test fun waktuSemasaSepertiWeb() {
        val masa = mapOf(
            Waktu.SUBUH to jam(5, 50), Waktu.SYURUK to jam(7, 10), Waktu.ZOHOR to jam(13, 10),
            Waktu.ASAR to jam(16, 20), Waktu.MAGHRIB to jam(19, 5), Waktu.ISYAK to jam(20, 20),
        )
        assertNull(waktuSemasa(masa, jam(4, 0)))
        assertEquals(Waktu.SUBUH, waktuSemasa(masa, jam(6, 0)))
        // Antara Syuruk dan Zohor tiada waktu fardu berjalan.
        assertNull(waktuSemasa(masa, jam(9, 0)))
        assertEquals(Waktu.ASAR, waktuSemasa(masa, jam(17, 0)))
        assertEquals(Waktu.ISYAK, waktuSemasa(masa, jam(23, 0)))
        assertNull(waktuSemasa(emptyMap(), jam(12, 0)))
        assertNull(waktuSemasa(null, jam(12, 0)))
    }

    @Test fun pudarJikaTidakDijadualkan() {
        val h = Hijri(0)
        // 2026-12-21 ialah Isnin (1).
        val selasa = a("p", "2026-01-01", "jadual", Jadual.Hari(listOf(2)))
        val isnin = a("q", "2026-01-01", "jadual", Jadual.Hari(listOf(1)))
        assertTrue(pudarPada(selasa, "2026-12-21", h))
        assertFalse(pudarPada(isnin, "2026-12-21", h))
        // Sebelum mula: pudar juga.
        assertTrue(pudarPada(a("r", "2026-12-22"), "2026-12-21", h))
        assertFalse(pudarPada(a("r", "2026-12-21"), "2026-12-21", h))
        // Solat tidak pernah dipudarkan oleh senarai ini (kadnya sentiasa dipaparkan).
        assertFalse(pudarPada(a("s", "2026-12-22", "solat"), "2026-12-21", h))
    }

    @Test fun kemajuanSasaran() {
        // Tanpa baki: perlu = sasaran.
        var k = kemajuanSasaran(sasaran = 5, baki = 0, dibuat = 2)
        assertEquals(5, k.perlu); assertEquals(0.4, k.kadar, 1e-9)
        assertFalse(k.siap); assertFalse(k.amaran); assertFalse(k.tunjukPerlu)
        // Dengan baki: perlu = sasaran + baki, baris "Perlu n" dipaparkan.
        k = kemajuanSasaran(5, 3, 4)
        assertEquals(8, k.perlu); assertEquals(0.5, k.kadar, 1e-9)
        assertTrue(k.tunjukPerlu); assertFalse(k.siap); assertFalse(k.amaran)
        // Melebihi sasaran tetapi belum melunas baki: bar amaran.
        k = kemajuanSasaran(5, 3, 6)
        assertTrue(k.amaran); assertFalse(k.siap)
        // Siap: kadar dihadkan 1; baris Perlu tidak dipaparkan.
        k = kemajuanSasaran(5, 3, 12)
        assertEquals(1.0, k.kadar, 0.0); assertTrue(k.siap); assertFalse(k.tunjukPerlu)
        k = kemajuanSasaran(5, 0, 5)
        assertTrue(k.siap); assertFalse(k.amaran)
    }

    @Test fun barisSyawal() {
        val h = Hijri(0)
        val syawal = a("sy", "2025-01-01", "jadual", Jadual.Syawal)
        val harian = a("hr", "2025-01-01", "jadual", Jadual.Harian)
        val log: LogTahun = mapOf(
            "2026-03-25" to LogHari(selesai = true), "2026-03-26" to LogHari(selesai = true),
            "2026-03-27" to LogHari(selesai = false),
        )
        assertEquals(kiraSyawal(log, "2026-03-26", h), barisSyawal(syawal, log, "2026-03-26", h))
        assertEquals(2, barisSyawal(syawal, log, "2026-03-26", h))
        assertNull(barisSyawal(harian, log, "2026-03-26", h))
        assertNull(barisSyawal(a("sas", "2025-01-01"), log, "2026-03-26", h))
        assertEquals(6, SASARAN_SYAWAL)
    }
}
