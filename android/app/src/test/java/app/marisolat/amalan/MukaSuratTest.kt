package app.marisolat.amalan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class MukaSuratTest {
    private fun penanda(e: JsonElement) =
        Penanda(e.jsonObject["surah"]!!.jsonPrimitive.int, e.jsonObject["ayat"]!!.jsonPrimitive.int)

    @Test
    fun semuaKesFixturSamaDenganWeb() {
        val text = javaClass.classLoader!!.getResource("fixtur/muka-surat.json")!!.readText()
        val root = Json.parseToJsonElement(text).jsonObject
        assertEquals(604, root["jumlah"]!!.jsonPrimitive.int)
        var disemak = 0
        for (k in root["kes"]!!.jsonArray) {
            val o = k.jsonObject
            val p = penanda(o["penanda"]!!)
            assertEquals("muka $p", o["muka"]!!.jsonPrimitive.int, mukaBagi(p))
            assertEquals("tambah $p", penanda(o["tambah"]!!), tambahMuka(p))
            assertEquals("tolak $p", penanda(o["tolak"]!!), tolakMuka(p))
            disemak++
        }
        assertEquals(1208, disemak)
    }
}
