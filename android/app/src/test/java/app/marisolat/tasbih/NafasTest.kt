package app.marisolat.tasbih

import org.junit.Assert.assertEquals
import org.junit.Test

class NafasTest {
    @Test fun fasaMengikutIrama() {
        assertEquals(FasaNafas.MASUK, Nafas.fasa(0))
        assertEquals(FasaNafas.MASUK, Nafas.fasa(3_999))
        assertEquals(FasaNafas.KELUAR, Nafas.fasa(4_000))
        assertEquals(FasaNafas.KELUAR, Nafas.fasa(9_999))
        assertEquals(FasaNafas.MASUK, Nafas.fasa(10_000))
    }

    @Test fun nafasSelesai() {
        assertEquals(5, Nafas.selesai(59_900, 6))
        assertEquals(6, Nafas.selesai(60_000, 6))
        assertEquals(6, Nafas.selesai(70_000, 6))
        assertEquals(0, Nafas.selesai(0, 3))
    }

    @Test fun skalaPadaTitikSampel() {
        assertEquals(0.55f, Nafas.skala(0), 1e-4f)
        assertEquals(1.0f, Nafas.skala(4_000), 1e-4f)
        assertEquals(0.775f, Nafas.skala(2_000), 1e-4f)
        assertEquals(0.775f, Nafas.skala(7_000), 1e-4f)
        assertEquals(0.55f, Nafas.skala(10_000), 1e-4f)
    }

    @Test fun bilanganNafas() {
        assertEquals(3, Nafas.jumlah(30_000))
        assertEquals(6, Nafas.jumlah(60_000))
    }
}
