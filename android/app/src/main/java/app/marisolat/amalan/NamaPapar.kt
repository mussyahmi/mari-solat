package app.marisolat.amalan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

private val NAMA_MULA = listOf(
    "Membaca Al-Quran" to "Reading the Quran",
    "Zikir selepas solat" to "Zikir after prayer",
    "Solat 5 waktu" to "Five daily prayers",
)

/**
 * Nama untuk dipaparkan (`namaPapar` web). Amalan permulaan disimpan dengan nama dalam bahasa ketika ia
 * dicipta; selagi namanya belum diubah, ia dipaparkan dalam bahasa semasa. Nama sendiri kekal.
 */
fun namaPapar(nama: String, bahasa: String): String {
    val t = nama.trim()
    for ((ms, en) in NAMA_MULA) if (t == ms || t == en) return if (bahasa == "en") en else ms
    return nama
}

/** "ms" atau "en", ikut bahasa aplikasi semasa. */
fun Context.bahasaSemasa(): String = if (resources.configuration.locales[0].language == "en") "en" else "ms"

/** Nama amalan dalam bahasa semasa, untuk dipaparkan. */
@Composable
fun Amalan.namaTampil(): String =
    namaPapar(nama, if (LocalConfiguration.current.locales[0].language == "en") "en" else "ms")
