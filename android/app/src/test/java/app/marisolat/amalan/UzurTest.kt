package app.marisolat.amalan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UzurTest {
    private fun uzur(e: JsonElement): Uzur {
        val o = e.jsonObject
        return Uzur(
            id = o["id"]?.jsonPrimitive?.content ?: "",
            jenis = o["jenis"]!!.jsonPrimitive.content,
            mula = o["mula"]!!.jsonPrimitive.content,
            tamat = o["tamat"]!!.jsonPrimitive.content,
        )
    }

    @Test
    fun semuaKesFixturSamaDenganWeb() {
        val text = javaClass.classLoader!!.getResource("fixtur/uzur.json")!!.readText()
        val root = Json.parseToJsonElement(text).jsonObject
        val hariIni = root["hariIni"]!!.jsonPrimitive.content
        var disemak = 0

        for (o in root["tamatLalai"]!!.jsonArray) {
            val x = o.jsonObject
            assertEquals(x["jangka"]!!.jsonPrimitive.content,
                tamatLalai(x["jenis"]!!.jsonPrimitive.content, x["mula"]!!.jsonPrimitive.content))
            disemak++
        }
        for (o in root["sah"]!!.jsonArray) {
            val x = o.jsonObject
            assertEquals("${x["u"]}", x["jangka"]!!.jsonPrimitive.boolean, sahUzur(uzur(x["u"]!!), hariIni))
            disemak++
        }
        for (o in root["bertindih"]!!.jsonArray) {
            val x = o.jsonObject
            val sedia = x["sedia"]!!.jsonArray.map { uzur(it) }
            val hasil = bertindih(sedia, uzur(x["baru"]!!))
            assertEquals(x["nama"]!!.jsonPrimitive.content,
                x["jangka"]!!.jsonArray.map { it.jsonPrimitive.content }.toSet(), hasil.toSet())
            disemak++
        }
        for (o in root["tamatAwal"]!!.jsonArray) {
            val x = o.jsonObject
            val hasil = tamatAwal(uzur(x["u"]!!), hariIni)
            val j = x["jangka"]
            val nama = x["nama"]!!.jsonPrimitive.content
            if (j == null || j is JsonNull) assertNull(nama, hasil) else assertEquals(nama, uzur(j), hasil)
            disemak++
        }
        for (o in root["hariSelepasUzur"]!!.jsonArray) {
            val x = o.jsonObject
            val sedia = x["senarai"]!!.jsonArray.map { uzur(it) }
            val j = x["jangka"]
            val jangka = if (j == null || j is JsonNull) null else j.jsonPrimitive.content
            assertEquals(x["nama"]!!.jsonPrimitive.content, jangka,
                hariSelepasUzur(sedia, x["s"]!!.jsonPrimitive.content)?.id)
            disemak++
        }
        assertTrue(disemak > 15)
    }

    @Test
    fun uzurPadaDanPemalar() {
        val s = listOf(Uzur("a", "haid", "2026-12-01", "2026-12-07"))
        assertEquals("a", uzurPada(s, "2026-12-07")?.id)
        assertNull(uzurPada(s, "2026-12-08"))
        assertEquals(7, PANJANG_LALAI["haid"])
        assertEquals(40, PANJANG_LALAI["nifas"])
        assertEquals(60, PANJANG_MAKS)
    }

    @Test
    fun butangUzurDisembunyikanKecualiHariDalamRekod() {
        val rekod = Uzur("a", "haid", "2026-12-20", "2026-12-26")
        assertTrue(tunjukButangUzur(false, null))
        assertTrue(tunjukButangUzur(false, rekod))
        assertTrue(tunjukButangUzur(true, rekod))
        assertEquals(false, tunjukButangUzur(true, null))
    }
}
