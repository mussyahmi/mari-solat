package app.marisolat.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Sama ada kandungan setiap tab sudah ditatal dari bahagian paling atas: bar atas menjadi kaca
 * bila ditatal dan kembali biasa hanya di atas sekali. Setiap skrin melaporkan kedudukan
 * sebenar [ScrollState]nya (lihat [rememberSkrolKepala]), jadi kedudukan yang dipulihkan selepas
 * aktiviti dicipta semula (tukar bahasa, putaran, proses dimatikan) turut diikuti. Disimpan
 * mengikut laluan, kerana setiap tab memulihkan kedudukan tatalnya sendiri bila dibuka semula.
 */
@Stable
class KeadaanKepala {
    private val ditatal = mutableStateMapOf<String, Boolean>()

    /** Benar jika tab [l] tidak berada di bahagian paling atas. */
    fun ditatal(l: String?): Boolean = l != null && ditatal[l] == true

    /** Skrin [l] melaporkan sama ada ia sudah ditatal. */
    fun lapor(l: String, ditatalKini: Boolean) {
        if (ditatal[l] != ditatalKini) ditatal[l] = ditatalKini
    }

    private val skrol = mutableStateMapOf<String, ScrollState>()

    /** Skrin [l] mendaftar [ScrollState]nya supaya basuhan latar boleh menatal bersamanya. */
    fun daftar(l: String, s: ScrollState) {
        if (skrol[l] !== s) skrol[l] = s
    }

    /**
     * Jarak tatal tab [l] dalam piksel. Dibaca semasa melukis basuhan: bacaan keadaan di situ
     * hanya melukis semula, tanpa menyusun semula.
     */
    fun anjakan(l: String?): Int = l?.let { skrol[it]?.value } ?: 0

    /** [ScrollState] yang didaftarkan oleh skrin [l] sekarang. */
    fun skrolUntuk(l: String): ScrollState? = skrol[l]

    /** Tatal tab [l] ke bahagian paling atas (ketik semula tab, seperti iPhone). */
    suspend fun keAtas(l: String) {
        skrol[l]?.animateScrollTo(0)
    }

    /**
     * Selepas skrin [l] dibina semula (tukar tab, tutup halaman di atasnya), ia mendaftar
     * [ScrollState] baharu dengan kedudukan lama dipulihkan. Tunggu pendaftaran itu (bukan [lama]),
     * kemudian lompat ke atas tanpa animasi, supaya halaman dipapar dari atas.
     */
    suspend fun keAtasSelepasDibina(l: String, lama: ScrollState?) {
        val baru = withTimeoutOrNull(1000) {
            snapshotFlow { skrol[l] }.first { it != null && it !== lama }
        } ?: skrol[l]
        baru?.scrollTo(0)
    }
}

/** Keadaan kepala yang dikongsi; null di luar kerangka (pratonton, ujian). */
val LocalKeadaanKepala = staticCompositionLocalOf<KeadaanKepala?> { null }

/** Laluan tab skrin semasa, supaya [rememberSkrolKepala] tahu tab mana yang dilaporkan. */
val LocalLaluanSkrin = staticCompositionLocalOf<String?> { null }

/**
 * [rememberScrollState] untuk lajur utama skrin tab, yang turut melaporkan kepada kepala sama
 * ada kandungan sudah ditatal (nilai sebenar, bukan anggaran).
 */
@Composable
fun rememberSkrolKepala(): ScrollState {
    val skrol = rememberScrollState()
    val keadaan = LocalKeadaanKepala.current
    val laluan = LocalLaluanSkrin.current
    if (keadaan != null && laluan != null) {
        SideEffect { keadaan.daftar(laluan, skrol) }
        LaunchedEffect(keadaan, laluan, skrol) {
            snapshotFlow { skrol.value > 0 }.collect { keadaan.lapor(laluan, it) }
        }
    }
    return skrol
}

/** Tinggi kepala terapung (termasuk bar status). Skrin bertatal menambahnya sebagai padding atas. */
val LocalRuangKepala = staticCompositionLocalOf { 0.dp }

/** Padding atas kandungan skrin bertatal: ruang kepala terapung. */
@Composable
fun ruangAtas(): Dp = LocalRuangKepala.current
