package app.marisolat.akaun

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PadamAkaunTest {
    @Test fun susunanLaluan() {
        val l = laluanPadam("u1", listOf("a", "b"), mapOf("a" to listOf("2025", "2026"), "b" to listOf("2026")),
            listOf("z1", "z2"), listOf("fcm_tokens/t1"))
        assertEquals("users/u1", l.last())
        for (id in listOf("a", "b")) {
            val doc = l.indexOf("users/u1/amalan/$id")
            assertTrue(doc >= 0)
            for (t in l.filter { it.startsWith("users/u1/amalan/$id/tahun/") }) assertTrue(l.indexOf(t) < doc)
        }
        assertEquals(2, l.count { it.startsWith("users/u1/amalan/a/tahun/") })
        assertTrue(l.indexOf("users/u1/amalan/b") < l.indexOf("users/u1/qada/counts"))
        assertTrue(l.indexOf("users/u1/amalan/b") < l.indexOf("users/u1/uzur/z1"))
        assertTrue(l.indexOf("users/u1/uzur/z2") < l.indexOf("users/u1/qada/counts"))
        assertTrue(l.indexOf("users/u1/qada/counts") < l.indexOf("users/u1/moderation/daily"))
        assertTrue(l.indexOf("users/u1/moderation/daily") < l.indexOf("fcm_tokens/t1"))
        assertTrue(l.indexOf("fcm_tokens/t1") < l.indexOf("users/u1"))
    }
}
