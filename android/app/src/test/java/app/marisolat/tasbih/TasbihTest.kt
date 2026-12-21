package app.marisolat.tasbih

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TasbihTest {
    private val presets = muatPreset(File("src/main/assets/tasbih.json").readText())

    private fun ketik(k: KeadaanTasbih, n: Int): Pair<KeadaanTasbih, Boolean> {
        var s = k
        var akhir = false
        repeat(n) { val (b, siap) = s.tambah(presets); s = b; akhir = siap }
        return s to akhir
    }

    @Test fun lapanPresetBebasTerakhir() {
        assertEquals(8, presets.size)
        assertEquals("selawat", presets.first().id)
        assertEquals("bebas", presets.last().id)
        assertEquals(0, presets.last().target)
        assertEquals(null, presets.last().arabic)
    }

    @Test fun pusinganLengkapPadaKetikanSasaran() {
        val mula = KeadaanTasbih(aktif = "subhanallah")
        val (s32, siap32) = ketik(mula, 32)
        assertFalse(siap32); assertEquals(32, s32.kiraan["subhanallah"])
        val (s33, siap33) = s32.tambah(presets)
        assertTrue(siap33)
        assertEquals(0, s33.kiraan["subhanallah"]); assertEquals(1, s33.pusingan["subhanallah"])
    }

    @Test fun tolakTidakKurangDariSifar() {
        val s = KeadaanTasbih(aktif = "subhanallah").tolak()
        assertEquals(0, s.kiraan["subhanallah"] ?: 0)
        val (tiga, _) = ketik(KeadaanTasbih(aktif = "subhanallah"), 3)
        assertEquals(2, tiga.tolak().kiraan["subhanallah"])
    }

    @Test fun kosongkanHanyaYangAktif() {
        var s = KeadaanTasbih(aktif = "subhanallah")
        s = ketik(s, 40).first            // 7 dan satu pusingan
        s = s.copy(aktif = "alhamdulillah"); s = ketik(s, 5).first
        val k = s.kosongkan()
        assertEquals(0, k.kiraan["alhamdulillah"] ?: 0)
        assertEquals(0, k.pusingan["alhamdulillah"] ?: 0)
        assertEquals(7, k.kiraan["subhanallah"]); assertEquals(1, k.pusingan["subhanallah"])
    }

    @Test fun bebasTidakPernahLengkap() {
        val (s, siap) = ketik(KeadaanTasbih(aktif = "bebas"), 500)
        assertFalse(siap); assertEquals(500, s.kiraan["bebas"]); assertEquals(0, s.pusingan["bebas"] ?: 0)
    }

    @Test fun pulihDanSimpan() {
        val (s, _) = ketik(KeadaanTasbih(aktif = "subhanallah"), 40)
        val balik = KeadaanTasbih.pulih(s.keJson())
        assertEquals(s, balik)
        assertTrue(s.keJson().contains("\"active\"") && s.keJson().contains("\"counts\"") && s.keJson().contains("\"cycles\""))
        assertEquals(7, KeadaanTasbih.pulih("""{"active":"selawat","counts":{"selawat":7},"cycles":{}}""").kiraan["selawat"])
    }

    @Test fun pulihRosakAtauTiadaKembaliKeLalai() {
        val lalai = KeadaanTasbih()
        assertEquals("selawat", lalai.aktif)
        assertEquals(lalai, KeadaanTasbih.pulih(null))
        assertEquals(lalai, KeadaanTasbih.pulih("garbage{"))
        assertEquals(lalai, KeadaanTasbih.pulih("[1,2]"))
        assertEquals(lalai, KeadaanTasbih.pulih(""))
    }

    @Test fun idAktifTidakDikenaliKembaliKePertama() {
        val s = KeadaanTasbih.pulih("""{"active":"tiada","counts":{"tiada":3},"cycles":{}}""").sahkan(presets)
        assertEquals("selawat", s.aktif)
        assertEquals("subhanallah", KeadaanTasbih(aktif = "subhanallah").sahkan(presets).aktif)
    }
}
