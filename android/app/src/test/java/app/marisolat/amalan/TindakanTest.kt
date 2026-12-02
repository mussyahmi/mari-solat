package app.marisolat.amalan

import app.marisolat.solat.Waktu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TindakanTest {
    @Test fun togolSolatTambahDanBuang() {
        val a = togolSolat(null, Waktu.SUBUH)
        assertEquals(listOf("subuh"), a.solat)
        val b = togolSolat(a, Waktu.ASAR)
        assertEquals(listOf("subuh", "asar"), b.solat)
        assertEquals(listOf("asar"), togolSolat(b, Waktu.SUBUH).solat)
        assertEquals(emptyList<String>(), togolSolat(a, Waktu.SUBUH).solat)
    }

    @Test fun togolSolatMengekalkanMedanLain() {
        val l = LogHari(jumlah = 2, solat = listOf("subuh"))
        assertEquals(2, togolSolat(l, Waktu.ZOHOR).jumlah)
    }

    @Test(expected = IllegalArgumentException::class)
    fun togolSolatTolakBukanFardu() { togolSolat(null, Waktu.SYURUK) }

    @Test fun togolZikirLogKosong() {
        val l = togolZikir(null, Waktu.SUBUH, "z1", 4)
        assertEquals(listOf("z1"), l.slot!!["subuh"])
        assertEquals(4, l.n)
    }

    @Test fun togolZikirBuangDanKekalSlotLain() {
        var l = togolZikir(null, Waktu.SUBUH, "z1", 2)
        l = togolZikir(l, Waktu.SUBUH, "z2", 2)
        l = togolZikir(l, Waktu.ISYAK, "z1", 2)
        assertEquals(listOf("z1", "z2"), l.slot!!["subuh"])
        l = togolZikir(l, Waktu.SUBUH, "z1", 2)
        assertEquals(listOf("z2"), l.slot!!["subuh"])
        assertEquals(listOf("z1"), l.slot!!["isyak"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun togolZikirTolakBukanFardu() { togolZikir(null, Waktu.IMSAK, "z", 1) }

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
    @Test fun tiadaJadual() = assertEquals(Petak.Tiada, ringkasHari(listOf(Petak.Tiada)))
    @Test fun semuaPenuh() = assertEquals(Petak.Penuh, ringkasHari(listOf(Petak.Penuh, Petak.Penuh, Petak.Tiada)))
    @Test fun separa() = assertEquals(Petak.Separa(0.5), ringkasHari(listOf(Petak.Penuh, Petak.Terlepas)))
    @Test fun terlepas() = assertEquals(Petak.Terlepas, ringkasHari(listOf(Petak.Terlepas, Petak.Kosong)))
    @Test fun kosong() = assertEquals(Petak.Kosong, ringkasHari(listOf(Petak.Kosong)))
}
