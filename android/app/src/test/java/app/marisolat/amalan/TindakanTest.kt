package app.marisolat.amalan

import app.marisolat.solat.Waktu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TindakanTest {
    @Test fun togolSolatTambahDanBuangMengikutSusunanSlot() {
        val a = togolSolat(null, Waktu.ASAR)
        assertEquals(listOf("asar"), a.solat)
        val b = togolSolat(a, Waktu.SUBUH)
        assertEquals(listOf("subuh", "asar"), b.solat)
        assertEquals(listOf("subuh", "zohor", "asar"), togolSolat(b, Waktu.ZOHOR).solat)
        assertEquals(listOf("asar"), togolSolat(b, Waktu.SUBUH).solat)
        assertEquals(emptyList<String>(), togolSolat(a, Waktu.ASAR).solat)
    }

    @Test fun togolSolatMengekalkanMedanLain() {
        val l = LogHari(jumlah = 2, solat = listOf("subuh"))
        assertEquals(2, togolSolat(l, Waktu.ZOHOR).jumlah)
    }

    @Test(expected = IllegalArgumentException::class)
    fun togolSolatTolakBukanFardu() { togolSolat(null, Waktu.SYURUK) }

    @Test fun togolZikirLogKosongTulisLimaSlot() {
        val l = togolZikir(null, Waktu.SUBUH, "z1", listOf("z1", "z2", "z3", "z4"))
        assertEquals(listOf("z1"), l.slot!!["subuh"])
        assertEquals(SLOT.toSet(), l.slot!!.keys)
        assertEquals(emptyList<String>(), l.slot!!["isyak"])
        assertEquals(4, l.n)
    }

    @Test fun togolZikirBuangDanKekalSlotLain() {
        val ids = listOf("z1", "z2")
        var l = togolZikir(null, Waktu.SUBUH, "z1", ids)
        l = togolZikir(l, Waktu.SUBUH, "z2", ids)
        l = togolZikir(l, Waktu.ISYAK, "z1", ids)
        assertEquals(listOf("z1", "z2"), l.slot!!["subuh"])
        l = togolZikir(l, Waktu.SUBUH, "z1", ids)
        assertEquals(listOf("z2"), l.slot!!["subuh"])
        assertEquals(listOf("z1"), l.slot!!["isyak"])
    }

    @Test fun togolZikirBuangIdYangTiadaDalamSenarai() {
        val asal = LogHari(slot = mapOf("subuh" to listOf("lama", "z1"), "zohor" to listOf("lama")), n = 3)
        val l = togolZikir(asal, Waktu.ASAR, "z1", listOf("z1", "z2"))
        // slot yang disentuh ditapis; slot lain disalin seperti web (web hanya menapis slot yang diubah)
        assertEquals(listOf("lama", "z1"), l.slot!!["subuh"])
        assertEquals(listOf("z1"), l.slot!!["asar"])
        assertEquals(2, l.n)
        val m = togolZikir(asal, Waktu.SUBUH, "z2", listOf("z1", "z2"))
        assertEquals(listOf("z1", "z2"), m.slot!!["subuh"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun togolZikirTolakBukanFardu() { togolZikir(null, Waktu.IMSAK, "z", listOf("z")) }

    @Test fun overlayLogEfektif() {
        val pelayan = LogHari(solat = listOf("subuh", "zohor"))
        val tunda = LogHari(solat = listOf("subuh"))
        assertEquals(tunda, logEfektif(pelayan, tunda))
        assertEquals(pelayan, logEfektif(pelayan, null))
    }

    @Test fun overlayDibersihkanSelepasBerjaya() {
        val a = LogHari(solat = listOf("subuh"))
        val b = LogHari(solat = listOf("subuh", "asar"))
        val peta = mapOf("k" to a)
        assertEquals(emptyMap<String, LogHari>(), bersihkanTertunda(peta, "k", a))
        // tulisan lebih baharu pada kunci sama kekal
        assertEquals(mapOf("k" to b), bersihkanTertunda(mapOf("k" to b), "k", a))
    }

    @Test fun senarioWebTandaZohorTidakDipadam() {
        // Android tanda Subuh (berjaya, overlay dibersihkan); web tanda Zohor; Android tanda Asar.
        val selepasWeb = LogHari(solat = listOf("subuh", "zohor"))
        val hasil = togolSolat(logEfektif(selepasWeb, null), Waktu.ASAR)
        assertEquals(listOf("subuh", "zohor", "asar"), hasil.solat)
    }

    @Test fun ubahJumlahLantaiSifar() {
        assertEquals(0, ubahJumlah(LogHari(jumlah = 1), -3).jumlah)
        assertEquals(1, ubahJumlah(null, 1).jumlah)
        assertEquals(3, ubahJumlah(LogHari(jumlah = 2), 1).jumlah)
    }

    @Test fun togolSelesai() {
        assertEquals(true, togolSelesai(null).selesai)
        assertEquals(false, togolSelesai(LogHari(selesai = true)).selesai)
    }

    @Test fun tarikhHariIniMyt() {
        // 17:00 UTC pada 1 Dis = 01:00 MYT pada 2 Dis
        assertEquals("2026-12-02", tarikhMyt(java.time.Instant.parse("2026-12-01T17:00:00Z")))
    }

    @Test fun tahunDimuat() {
        assertEquals(listOf(2025, 2026), tahunDimuat("2025-11-03", "2026-12-02"))
        assertEquals(listOf(2026), tahunDimuat("2026-12-02", "2026-12-02"))
    }
}

class RingkasHariTest {
    @Test fun tiadaJadual() = assertEquals(null, ringkasHari(listOf(Petak.Tiada)))
    @Test fun semuaLengkapTermasukQada() = assertEquals(1.0, ringkasHari(listOf(Petak.Penuh, Petak.Qada(2), Petak.Tiada))!!, 0.0)
    @Test fun separaTidakDikira() = assertEquals(0.5, ringkasHari(listOf(Petak.Penuh, Petak.Separa(0.9)))!!, 0.0)
    @Test fun terlepasDanKosong() = assertEquals(0.0, ringkasHari(listOf(Petak.Terlepas, Petak.Kosong))!!, 0.0)
}
