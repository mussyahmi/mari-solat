package app.marisolat.amalan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NamaPaparTest {
    @Test
    fun semuaKesFixturSamaDenganWeb() {
        val text = javaClass.classLoader!!.getResource("fixtur/nama-papar.json")!!.readText()
        val kes = Json.parseToJsonElement(text).jsonObject["kes"]!!.jsonArray
        assertTrue(kes.isNotEmpty())
        for (k in kes) {
            val o = k.jsonObject
            val nama = o["nama"]!!.jsonPrimitive.content
            val bahasa = o["bahasa"]!!.jsonPrimitive.content
            assertEquals("$nama/$bahasa", o["papar"]!!.jsonPrimitive.content, namaPapar(nama, bahasa))
        }
    }
}
