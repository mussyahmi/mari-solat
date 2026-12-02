package app.marisolat.ui.tema

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** OKLCH ke sRGB: OKLab, kemudian sRGB linear, kemudian gamma, dengan setiap saluran dikepit. `h` dalam darjah. */
fun oklch(l: Double, c: Double, h: Double, alfa: Float = 1f): Color {
    val rad = Math.toRadians(h)
    val a = c * cos(rad)
    val b = c * sin(rad)
    val l_ = l + 0.3963377774 * a + 0.2158037573 * b
    val m_ = l - 0.1055613458 * a - 0.0638541728 * b
    val s_ = l - 0.0894841775 * a - 1.2914855480 * b
    val lc = l_ * l_ * l_
    val mc = m_ * m_ * m_
    val sc = s_ * s_ * s_
    val r = 4.0767416621 * lc - 3.3077115913 * mc + 0.2309699292 * sc
    val g = -1.2684380046 * lc + 2.6097574011 * mc - 0.3413193965 * sc
    val bl = -0.0041960863 * lc - 0.7034186147 * mc + 1.7076147010 * sc
    return Color(gamma(r), gamma(g), gamma(bl), alfa)
}

private fun gamma(v: Double): Float {
    val x = v.coerceIn(0.0, 1.0)
    val g = if (x <= 0.0031308) 12.92 * x else 1.055 * x.pow(1 / 2.4) - 0.055
    return g.coerceIn(0.0, 1.0).toFloat()
}
