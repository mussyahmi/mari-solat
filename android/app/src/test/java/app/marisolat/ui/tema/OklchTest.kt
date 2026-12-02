package app.marisolat.ui.tema

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class OklchTest {
    private fun semak(c: Color, hex: Int) {
        val kanal = listOf(
            (c.red * 255).roundToInt() to (hex shr 16 and 0xFF),
            (c.green * 255).roundToInt() to (hex shr 8 and 0xFF),
            (c.blue * 255).roundToInt() to (hex and 0xFF),
        )
        kanal.forEach { (a, b) -> assertTrue("$c bukan #${hex.toString(16)}", abs(a - b) <= 1) }
    }

    @Test fun primaryUngu() = semak(oklch(0.50, 0.150, 295.0), 0x6B4CAE)
    @Test fun w1Ungu() = semak(oklch(0.58, 0.19, 295.0), 0x855BDC)
    @Test fun putih() = semak(oklch(1.0, 0.0, 0.0), 0xFFFFFF)
}
