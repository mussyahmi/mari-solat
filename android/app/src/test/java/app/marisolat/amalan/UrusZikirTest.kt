package app.marisolat.amalan

import app.marisolat.solat.Waktu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class UrusZikirTest {
    private val z = listOf(ItemZikir("1", "A"), ItemZikir("2", "B"), ItemZikir("3", "C"))

    private fun log(vararg s: Pair<String, List<String>>) =
        LogHari(slot = SLOT.associateWith { emptyList<String>() } + mapOf(*s), n = 3)

    @Test fun senaraiBolehDibuangHanyaJikaLebihSatu() {
        assertTrue(bolehBuangItem(z))
        assertFalse(bolehBuangItem(z.take(1)))
    }

    @Test fun buangSimpanPotretSenaraiDanTandaHariIni() {
        val l = log("subuh" to listOf("1", "2"), "zohor" to listOf("3"))
        val p = buangDenganPotret(z, "2", l, hariIni = true)
        assertEquals(listOf("1", "3"), p.baru.map { it.id })
        assertEquals(z, p.potret.senarai)
        assertEquals(l.slot, p.potret.slot)
    }

    @Test fun buangHariLepasTidakMenyimpanTanda() {
        val p = buangDenganPotret(z, "2", log("subuh" to listOf("1")), hariIni = false)
        assertNull(p.potret.slot)
    }

    @Test fun logSelepasBuangTapisIdDanKemasN() {
        val l = log("subuh" to listOf("1", "2"), "isyak" to listOf("2"))
        val baru = logSelepasSenarai(l, z.filter { it.id != "2" })!!
        assertEquals(listOf("1"), baru.slot!!["subuh"])
        assertEquals(emptyList<String>(), baru.slot!!["isyak"])
        assertEquals(2, baru.n)
        assertEquals(SLOT.toSet(), baru.slot!!.keys)
    }

    @Test fun logSelepasSenaraiTiadaSlotTiadaTulisan() {
        assertNull(logSelepasSenarai(null, z))
        assertNull(logSelepasSenarai(LogHari(jumlah = 1), z))
    }

    @Test fun tambahZikirMenurunkanWaktuLengkapKeBelumLengkap() {
        val l = LogHari(slot = SLOT.associateWith { if (it == "subuh") listOf("1", "2", "3") else emptyList() }, n = 3)
        assertTrue(slotLengkap(l, "subuh", 3))
        val baru = logSelepasSenarai(l, z + ItemZikir("4", "D"))!!
        assertEquals(4, baru.n)
        assertFalse(slotLengkap(baru, "subuh", 4))
    }

    @Test fun buatAsalMemulihkanSenaraiDanTandaTepat() {
        val l = log("subuh" to listOf("1", "2", "3"), "asar" to listOf("2"))
        val p = buangDenganPotret(z, "2", l, hariIni = true)
        val pulih = logPulih(p.potret, null)!!
        assertEquals(l.slot, pulih.slot)
        assertEquals(3, pulih.n)
        assertEquals(z, p.potret.senarai)
    }

    @Test fun buatAsalTanpaTandaTidakMenulisLog() {
        val p = buangDenganPotret(z, "2", null, hariIni = true)
        assertNull(logPulih(p.potret, null))
    }

    @Test fun tandaSemuaDanKosongkanSatuWaktu() {
        val ids = z.map { it.id }
        val a = tulisSlotZikir(null, "asar", ids, ids)
        assertEquals(ids, a.slot!!["asar"])
        assertEquals(emptyList<String>(), a.slot!!["subuh"])
        assertEquals(3, a.n)
        val b = tulisSlotZikir(a, "asar", emptyList(), ids)
        assertEquals(emptyList<String>(), b.slot!!["asar"])
    }

    @Test fun tulisSlotBuangIdYangTiadaDalamSenarai() {
        val a = tulisSlotZikir(null, "subuh", listOf("1", "x"), listOf("1", "2"))
        assertEquals(listOf("1"), a.slot!!["subuh"])
        assertEquals(2, a.n)
    }

    @Test fun bilWaktuSiapHariIniMenilaiDenganSenaraiSemasa() {
        val l = LogHari(slot = SLOT.associateWith { if (it == "subuh") listOf("1", "2") else emptyList() }, n = 2)
        assertEquals(1, bilWaktuSiap(l, 2, hariIni = true))
        // Zikir ditambah selepas ditanda: hari ini kembali belum lengkap, hari lepas kekal.
        assertEquals(0, bilWaktuSiap(l, 3, hariIni = true))
        assertEquals(1, bilWaktuSiap(l, 3, hariIni = false))
        assertEquals(0, bilWaktuSiap(null, 3, hariIni = true))
    }

    @Test fun segmenBar() {
        val l = LogHari(slot = mapOf("subuh" to listOf("1", "2"), "zohor" to listOf("1")), n = 2)
        assertEquals(
            listOf(Segmen.PENUH, Segmen.SEPARA, Segmen.KOSONG, Segmen.KOSONG, Segmen.KOSONG),
            segmenWaktu(l, 2),
        )
    }

    @Test fun slotSemasaIalahFarduTerakhirYangSudahMasuk() {
        val m = mapOf(
            Waktu.SUBUH to Instant.parse("2026-12-21T05:00:00Z"),
            Waktu.ZOHOR to Instant.parse("2026-12-21T06:00:00Z"),
            Waktu.ASAR to Instant.parse("2026-12-21T09:00:00Z"),
            Waktu.MAGHRIB to Instant.parse("2026-12-21T11:00:00Z"),
            Waktu.ISYAK to Instant.parse("2026-12-21T12:00:00Z"),
        )
        assertNull(slotSemasa(m, Instant.parse("2026-12-21T04:00:00Z")))
        assertEquals("subuh", slotSemasa(m, Instant.parse("2026-12-21T05:00:00Z")))
        assertEquals("zohor", slotSemasa(m, Instant.parse("2026-12-21T08:59:00Z")))
        assertEquals("isyak", slotSemasa(m, Instant.parse("2026-12-21T20:00:00Z")))
        assertNull(slotSemasa(null, Instant.now()))
    }

    @Test fun tindihanItemMenjadiAsasSuntinganSeterusnya() {
        val pelayan = listOf(Amalan(id = "h", nama = "Zikir", jenis = "zikir", mula = "2026-01-01", susunan = 0, item = z))
        val dulu = listOf(z[1], z[0], z[2])
        val lokal = mapOf("h" to dulu)
        // Kedua-dua anjakan daripada tindihan memberi senarai teranjak dua kali.
        val kedua = gunaItemLokal(pelayan, lokal).first().item!!.let { listOf(it[0], it[2], it[1]) }
        assertEquals(listOf("2", "3", "1"), kedua.map { it.id })
        assertEquals(dulu, gunaItemLokal(pelayan, lokal).first().item)
        assertEquals(dulu, itemEfektif(z, dulu))
        // Bersih hanya apabila pelayan sudah sama.
        assertEquals(lokal, bersihItemLokal(pelayan, lokal))
        assertTrue(bersihItemLokal(listOf(pelayan[0].copy(item = dulu)), lokal).isEmpty())
    }

    @Test fun potretKekalkanAsalUntukAmalanSama() {
        val asal = PotretBuang(z, null)
        val baru = PotretBuang(z.drop(1), null)
        assertEquals(asal, potretKekal("h" to asal, "h", baru))
        assertEquals(baru, potretKekal("h" to asal, "lain", baru))
        assertEquals(baru, potretKekal(null, "h", baru))
    }
}
