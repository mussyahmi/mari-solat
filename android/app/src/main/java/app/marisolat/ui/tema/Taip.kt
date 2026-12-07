package app.marisolat.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.marisolat.R

/**
 * Fon yang sama dengan web (app/layout.tsx): Plus Jakarta Sans untuk teks antara muka,
 * Fraunces untuk tajuk dan angka paparan. Kedua-duanya fon boleh ubah (OFL) yang dibawa
 * bersama aplikasi, jadi ia berfungsi tanpa rangkaian.
 */
private fun jakarta(w: Int) = Font(
    R.font.jakarta, FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val Jakarta = FontFamily(listOf(300, 400, 500, 600, 700, 800).map(::jakarta))

/** `.paparan` di globals.css: wght 600, opsz 144, SOFT 60, WONK 1. */
val Fraunces = FontFamily(
    Font(
        R.font.fraunces, FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("opsz", 144f),
            FontVariation.Setting("SOFT", 60f),
            FontVariation.Setting("WONK", 1f),
        ),
    ),
)

/** `.angka-paparan`: wght 500, opsz 144, SOFT 40, WONK 0, digit selari. */
val FrauncesAngka = FontFamily(
    Font(
        R.font.fraunces, FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("opsz", 144f),
            FontVariation.Setting("SOFT", 40f),
            FontVariation.Setting("WONK", 0f),
        ),
    ),
)

/** Amiri (`--font-arab` web, OFL): teks Arab Al-Quran, doa dan zikir sahaja (DESIGN.md §4). */
val Amiri = FontFamily(Font(R.font.amiri, FontWeight.Normal))

/** Tajuk paparan (Fraunces) pada saiz Tailwind: text-xl 20, text-2xl 24, text-4xl 36. */
fun paparan(saiz: TextUnit, tinggi: TextUnit = TextUnit.Unspecified) = TextStyle(
    fontFamily = Fraunces, fontWeight = FontWeight.SemiBold, fontSize = saiz,
    letterSpacing = (-0.02).em, lineHeight = tinggi,
)

fun angkaPaparan(saiz: TextUnit) = TextStyle(
    fontFamily = FrauncesAngka, fontWeight = FontWeight.Medium, fontSize = saiz,
    letterSpacing = (-0.03).em, lineHeight = saiz, fontFeatureSettings = "tnum",
    // leading-none: tiada ruang tambahan di atas dan bawah angka besar.
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

/** Digit selari untuk masa (kelas `tabular` di web). */
val TABULAR = TextStyle(fontFeatureSettings = "tnum")

/** Skala Material dengan Jakarta; saiz kekal ikut sistem (pilihan saiz teks web tidak dibawa). */
fun taipMariSolat(): Typography {
    val asas = Typography()
    fun TextStyle.j() = copy(fontFamily = Jakarta)
    return Typography(
        displayLarge = asas.displayLarge.j(), displayMedium = asas.displayMedium.j(), displaySmall = asas.displaySmall.j(),
        headlineLarge = asas.headlineLarge.j(), headlineMedium = asas.headlineMedium.j(), headlineSmall = asas.headlineSmall.j(),
        titleLarge = asas.titleLarge.j(), titleMedium = asas.titleMedium.j(), titleSmall = asas.titleSmall.j(),
        // Teks badan web: 16/24 (text-base) dan 14/20 (text-sm), tanpa jarak huruf tambahan.
        bodyLarge = asas.bodyLarge.j().copy(letterSpacing = 0.sp, lineHeight = 24.sp),
        bodyMedium = asas.bodyMedium.j().copy(letterSpacing = 0.sp, lineHeight = 20.sp),
        bodySmall = asas.bodySmall.j().copy(letterSpacing = 0.sp, lineHeight = 16.sp),
        labelLarge = asas.labelLarge.j().copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelMedium = asas.labelMedium.j().copy(letterSpacing = 0.sp),
        labelSmall = asas.labelSmall.j().copy(letterSpacing = 0.sp),
    )
}
