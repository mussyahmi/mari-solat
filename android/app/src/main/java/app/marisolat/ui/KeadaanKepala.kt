package app.marisolat.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sama ada kandungan setiap tab sudah ditatal dari bahagian paling atas: kepala menjadi kaca
 * cair bila ditatal dan kembali biasa hanya di atas sekali. Kedudukan dianggar daripada jumlah
 * tatal yang digunakan (dikepit pada 0), kerana sambungan tatal bersarang tidak memberi
 * kedudukan sebenar; baki tarikan ke bawah bermakna sudah di atas. Disimpan mengikut laluan,
 * kerana setiap tab memulihkan kedudukan tatalnya sendiri bila dibuka semula.
 */
@Stable
class KeadaanKepala(private val laluan: () -> String?) {
    private val kedudukan = HashMap<String, Float>()
    private val ditatal = mutableStateMapOf<String, Boolean>()

    /** Benar jika tab [l] tidak berada di bahagian paling atas. */
    fun ditatal(l: String?): Boolean = l != null && ditatal[l] == true

    /**
     * [dimakan] ialah tatal yang digunakan (negatif = kandungan ke atas = menatal ke bawah),
     * [tersedia] baki yang tidak digunakan (positif = tarik ke bawah di bahagian atas).
     */
    internal fun tatal(l: String, dimakan: Float, tersedia: Float) {
        var k = ((kedudukan[l] ?: 0f) - dimakan).coerceAtLeast(0f)
        if (tersedia > 0f) k = 0f
        kedudukan[l] = k
        val baru = k > 0.5f
        if (ditatal[l] != baru) ditatal[l] = baru
    }

    val sambungan = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            laluan()?.let { tatal(it, consumed.y, available.y) }
            return Offset.Zero
        }
    }
}

/** Tinggi kepala terapung (termasuk bar status). Skrin bertatal menambahnya sebagai padding atas. */
val LocalRuangKepala = staticCompositionLocalOf { 0.dp }

/** Padding atas kandungan skrin bertatal: ruang kepala terapung. */
@Composable
fun ruangAtas(): Dp = LocalRuangKepala.current
