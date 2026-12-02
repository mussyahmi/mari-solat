package app.marisolat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class TeksTest {
    private val ms = File("src/main/res/values/strings.xml").readText()
    private val en = File("src/main/res/values-en/strings.xml").readText()
    private fun kunci(s: String) = Regex("""<string\s+name="([^"]+)"""").findAll(s).map { it.groupValues[1] }.toSet()

    @Test fun tiadaSengkangPanjang() {
        assertFalse(ms.contains("—"))
        assertFalse(en.contains("—"))
    }

    @Test fun kunciSama() {
        assertEquals(kunci(ms), kunci(en))
    }
}
