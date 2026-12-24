package app.marisolat.ui.tema

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.marisolat.solat.Fasa
import app.marisolat.solat.Waktu

/** Mod malam AppCompat untuk pilihan Rupa: Cerah, Gelap atau ikut sistem (null). */
fun modMalam(gelap: Boolean?): Int = when (gelap) {
    true -> AppCompatDelegate.MODE_NIGHT_YES
    false -> AppCompatDelegate.MODE_NIGHT_NO
    null -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
}

/** Rona tema pilihan pengguna, sepadan dengan AKSEN dalam lib/aksen.ts. */
val RONA_AKSEN = mapOf(
    "ungu" to 295.0, "biru" to 255.0, "teal" to 200.0,
    "hijau" to 162.0, "merah" to 355.0, "jingga" to 55.0,
)
const val AKSEN_LALAI = "ungu"

/** Warna palet enam rona. Tetap, tidak mengikut rona tema. */
@Immutable
class Palet(val w: List<Color>, val lembut: List<Color>) {
    val w1 get() = w[0]; val w2 get() = w[1]; val w3 get() = w[2]
    val w4 get() = w[3]; val w5 get() = w[4]; val w6 get() = w[5]
    val w1Lembut get() = lembut[0]; val w2Lembut get() = lembut[1]; val w3Lembut get() = lembut[2]
    val w4Lembut get() = lembut[3]; val w5Lembut get() = lembut[4]; val w6Lembut get() = lembut[5]
}

private val PALET_CERAH = Palet(
    w = listOf(oklch(0.58, 0.19, 295.0), oklch(0.62, 0.11, 195.0), oklch(0.62, 0.15, 150.0),
        oklch(0.62, 0.19, 350.0), oklch(0.70, 0.15, 65.0), oklch(0.58, 0.16, 255.0)),
    lembut = listOf(oklch(0.94, 0.04, 295.0), oklch(0.94, 0.035, 195.0), oklch(0.94, 0.045, 150.0),
        oklch(0.945, 0.035, 350.0), oklch(0.95, 0.045, 75.0), oklch(0.94, 0.035, 255.0)),
)

private val PALET_GELAP = Palet(
    w = listOf(oklch(0.76, 0.14, 295.0), oklch(0.80, 0.10, 195.0), oklch(0.80, 0.14, 150.0),
        oklch(0.78, 0.14, 350.0), oklch(0.83, 0.13, 70.0), oklch(0.76, 0.12, 255.0)),
    lembut = listOf(oklch(0.30, 0.07, 295.0), oklch(0.29, 0.05, 195.0), oklch(0.29, 0.06, 150.0),
        oklch(0.30, 0.07, 350.0), oklch(0.31, 0.06, 70.0), oklch(0.29, 0.06, 255.0)),
)

val LocalPalet = staticCompositionLocalOf { PALET_CERAH }

/** Indeks ke palet, sama dengan WARNA_WAKTU dalam lib/aksen.ts. */
fun indeksWaktu(w: Waktu) = when (w) {
    Waktu.IMSAK -> 5; Waktu.SUBUH -> 0; Waktu.SYURUK -> 4; Waktu.DHUHA -> 4
    Waktu.ZOHOR -> 1; Waktu.ASAR -> 2; Waktu.MAGHRIB -> 3; Waktu.ISYAK -> 5
}

/**
 * Warna tetap setiap bahagian (indeks ke palet), sama dengan WARNA_SEKSYEN dalam lib/aksen.ts dan
 * iOS. Menu, kepala halaman dan tajuk di Utama membaca dari sini. Lihat DESIGN.md, "Section colours".
 */
val WARNA_SEKSYEN = mapOf(
    "/" to 0, "/kategori-solat" to 4, "/satu-pertiga-malam" to 5, "/arah-kiblat" to 2, "/qada-solat" to 3,
    "/jejak-ibadah" to 1, "/peringatan" to 0, "/tasbih" to 4, "/istighfar" to 5,
    "/rukun-solat" to 0, "/syarat-wajib-solat" to 1, "/syarat-sah-solat" to 2, "/pembatal-solat" to 3,
)

/** Indeks palet bagi satu bahagian (laluan web), seperti `paletSeksyen` di web. */
fun indeksSeksyen(href: String): Int = WARNA_SEKSYEN[href] ?: 0

@Composable
fun warnaWaktu(w: Waktu): Color = LocalPalet.current.w[indeksWaktu(w)]

@Composable
fun warnaWaktuLembut(w: Waktu): Color = LocalPalet.current.lembut[indeksWaktu(w)]

private fun skemaCerah(h: Double) = lightColorScheme(
    background = oklch(0.972, 0.014, h),
    onBackground = oklch(0.205, 0.030, h),
    surface = oklch(0.972, 0.014, h),
    onSurface = oklch(0.205, 0.030, h),
    surfaceVariant = oklch(0.945, 0.016, h),
    onSurfaceVariant = oklch(0.50, 0.030, h),
    surfaceContainer = oklch(1.0, 0.0, 0.0),
    surfaceContainerLow = oklch(1.0, 0.0, 0.0),
    surfaceContainerHigh = oklch(0.955, 0.018, h),
    primary = oklch(0.50, 0.150, h),
    onPrimary = oklch(0.985, 0.008, h),
    secondary = oklch(0.945, 0.025, h),
    onSecondary = oklch(0.40, 0.120, h),
    primaryContainer = oklch(0.925, 0.050, h),
    onPrimaryContainer = oklch(0.36, 0.120, h),
    secondaryContainer = oklch(0.925, 0.050, h),
    onSecondaryContainer = oklch(0.36, 0.120, h),
    error = oklch(0.55, 0.20, 27.0),
    outline = oklch(0.62, 0.140, h),
    outlineVariant = oklch(0.905, 0.020, h),
)

private fun skemaGelap(h: Double) = darkColorScheme(
    background = oklch(0.165, 0.022, h),
    onBackground = oklch(0.965, 0.010, h),
    surface = oklch(0.165, 0.022, h),
    onSurface = oklch(0.965, 0.010, h),
    surfaceVariant = oklch(0.255, 0.024, h),
    onSurfaceVariant = oklch(0.74, 0.025, h),
    surfaceContainer = oklch(0.245, 0.028, h),
    surfaceContainerLow = oklch(0.245, 0.028, h),
    surfaceContainerHigh = oklch(0.19, 0.024, h),
    primary = oklch(0.80, 0.140, h),
    onPrimary = oklch(0.17, 0.030, h),
    secondary = oklch(0.26, 0.030, h),
    onSecondary = oklch(0.965, 0.010, h),
    primaryContainer = oklch(0.30, 0.055, h),
    onPrimaryContainer = oklch(0.88, 0.110, h),
    secondaryContainer = oklch(0.30, 0.055, h),
    onSecondaryContainer = oklch(0.88, 0.110, h),
    error = oklch(0.72, 0.19, 22.0),
    outline = oklch(0.70, 0.130, h),
    outlineVariant = Color.White.copy(alpha = 0.10f),
)

/** `--amaran` dalam globals.css (baki Quran, nota kiblat): kuning ambar, tetap tanpa rona tema. */
@Composable
fun warnaAmaran(): Color = if (LocalGelap.current) oklch(0.84, 0.12, 80.0) else oklch(0.62, 0.15, 70.0)

/** `--amaran-lembut` dalam globals.css. */
@Composable
fun warnaAmaranLembut(): Color = if (LocalGelap.current) oklch(0.32, 0.06, 75.0) else oklch(0.93, 0.06, 80.0)

/** Kad putih bersudut 24dp, seperti utiliti `kad` di web. */
val BentukKad = RoundedCornerShape(24.dp)

/** Mod gelap dan rona yang sedang digunakan, untuk lukisan yang menerbitkan warna sendiri. */
val LocalGelap = staticCompositionLocalOf { false }
val LocalRona = staticCompositionLocalOf { RONA_AKSEN.getValue(AKSEN_LALAI) }

/** `--fasa-*` dalam globals.css. */
private fun labFasa(f: Fasa): Lab = when (f) {
    Fasa.MALAM -> labDariOklch(0.45, 0.09, 265.0)
    Fasa.FAJAR -> labDariOklch(0.52, 0.08, 258.0)
    Fasa.SUBUH -> labDariOklch(0.60, 0.10, 285.0)
    Fasa.SYURUK -> labDariOklch(0.75, 0.13, 62.0)
    Fasa.SIANG -> labDariOklch(0.72, 0.10, 215.0)
    Fasa.PETANG -> labDariOklch(0.74, 0.12, 75.0)
    Fasa.MAGHRIB -> labDariOklch(0.62, 0.14, 30.0)
}

/**
 * Basuhan latar di bahagian atas (AppShell web): warna fasa dicampur 45% dengan --primary
 * dalam OKLab, pada kekuatan --kuat-basuh (32% cerah, 30% gelap).
 */
fun warnaBasuh(f: Fasa, rona: Double, gelap: Boolean): Color {
    val utama = if (gelap) labDariOklch(0.80, 0.140, rona) else labDariOklch(0.50, 0.150, rona)
    return labFasa(f).campur(utama, 0.45).warna(if (gelap) 0.30f else 0.32f)
}

@Composable
fun TemaMariSolat(aksen: String, gelap: Boolean, content: @Composable () -> Unit) {
    val rona = RONA_AKSEN[aksen] ?: RONA_AKSEN.getValue(AKSEN_LALAI)
    MaterialTheme(
        colorScheme = if (gelap) skemaGelap(rona) else skemaCerah(rona),
        typography = remember { taipMariSolat() },
        shapes = Shapes(
            extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(20.dp), large = BentukKad, extraLarge = BentukKad,
        ),
    ) {
        CompositionLocalProvider(
            LocalPalet provides if (gelap) PALET_GELAP else PALET_CERAH,
            LocalGelap provides gelap,
            LocalRona provides rona,
            content = content,
        )
    }
}

/** Warna widget (di luar tema Compose): token yang sama dengan skrin, ikut aksen dan mod. */
class WarnaWidget(val kad: Color, val teks: Color, val redup: Color, val palet: Palet)

fun warnaWidget(aksen: String, gelap: Boolean): WarnaWidget {
    val rona = RONA_AKSEN[aksen] ?: RONA_AKSEN.getValue(AKSEN_LALAI)
    val skema = if (gelap) skemaGelap(rona) else skemaCerah(rona)
    return WarnaWidget(skema.surfaceContainer, skema.onSurface, skema.onSurfaceVariant, if (gelap) PALET_GELAP else PALET_CERAH)
}
