package app.marisolat.tasbih

import kotlin.math.PI
import kotlin.math.cos

enum class FasaNafas { MASUK, KELUAR }

/** Irama Nafas Istighfar (app/istighfar/page.tsx web): 4 saat tarik, 6 saat hembus. Semua dalam milisaat. */
object Nafas {
    const val MASUK = 4_000L
    const val KELUAR = 6_000L
    const val SATU = MASUK + KELUAR
    const val SAAT_30 = 30_000L
    const val SAAT_60 = 60_000L

    fun fasa(ms: Long): FasaNafas = if (ms % SATU < MASUK) FasaNafas.MASUK else FasaNafas.KELUAR

    fun jumlah(tempoh: Long): Int = (tempoh / SATU).toInt()

    /** Nafas yang sudah lengkap, tidak melebihi [jumlah]. */
    fun selesai(ms: Long, jumlah: Int): Int = minOf((ms / SATU).toInt(), jumlah)

    /** Skala bulatan: 0.55 + 0.45 * (1 - cos(pi * k)) / 2, k naik 0..1 semasa tarik dan turun 1..0 semasa hembus. */
    fun skala(ms: Long): Float {
        val dalam = ms % SATU
        val k = if (dalam < MASUK) dalam.toDouble() / MASUK else 1 - (dalam - MASUK).toDouble() / KELUAR
        return (0.55 + 0.45 * (1 - cos(PI * k)) / 2).toFloat()
    }
}
