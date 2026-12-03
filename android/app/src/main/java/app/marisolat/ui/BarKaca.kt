package app.marisolat.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.marisolat.ui.tema.LocalGelap
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * Bar bawah kaca, meniru bar KiraPoket (src/components/layout/AppShell.tsx): bar terapung
 * bersudut 24dp, kaca kabur di atas kandungan yang ditatal di belakangnya, ikon sahaja, dan
 * "kanta" yang menggelongsor ke tab aktif. Menatal ke bawah mengecilkan bar ke arah pusatnya;
 * menatal ke atas atau berada dekat bahagian atas memulihkannya. Tiada getaran langsung.
 */

/** cubic-bezier(0.34,1.4,0.5,1) di web: lajak sedikit kemudian mendap, seperti spring. */
private val Lantun = CubicBezierEasing(0.34f, 1.4f, 0.5f, 1f)

/** cubic-bezier(0.5,0,0.2,1) untuk picit/regang kanta. */
private val Picit = CubicBezierEasing(0.5f, 0f, 0.2f, 1f)

private val BentukBar = RoundedCornerShape(24.dp)

private val TINGGI_PENUH = 64.dp
private val TINGGI_KECIL = 52.dp
private val LEBAR_KECIL = 272.dp
private val PAD_DALAM = 8.dp

/** Jarak bar dari tepi bawah: 20dp, atau di atas kawasan gerak isyarat + 8dp. */
@Composable
private fun asasBawah(): Dp =
    max(20.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp)

/**
 * Ruang yang diduduki bar terapung dari tepi bawah skrin. Disediakan oleh Kerangka supaya setiap
 * skrin boleh menambah padding bawah dan item terakhirnya boleh ditatal melepasi bar.
 */
val LocalRuangBar = staticCompositionLocalOf { 0.dp }

/** Padding bawah kandungan skrin bertatal: ruang bar terapung tambah sedikit jarak. */
@Composable
fun ruangBawah(): Dp = LocalRuangBar.current + 16.dp

@Composable
internal fun ruangBarKaca(): Dp = TINGGI_PENUH + asasBawah()

/**
 * Pengesan tatal untuk bar: setiap skrin tab menghantar tatalnya melalui [sambungan]. Kedudukan
 * dianggar daripada jumlah tatal yang digunakan (dikepit pada 0), kerana sambungan tatal bersarang
 * tidak memberi kedudukan sebenar. Lantunan/regangan tatal lampau tidak dikira.
 */
@Stable
class KeadaanBar(private val ambang: Float, private val dekatAtas: Float) {
    var nampak by mutableStateOf(true)
        private set
    private var kedudukan = 0f
    private var terakhir = 0f

    fun setSemula() {
        nampak = true
        kedudukan = 0f
        terakhir = 0f
    }

    val sambungan = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // consumed.y negatif = kandungan bergerak ke atas = pengguna menatal ke bawah.
            kedudukan = (kedudukan - consumed.y).coerceAtLeast(0f)
            // Baki tarikan ke bawah bermakna sudah di bahagian atas.
            if (available.y > 0f) kedudukan = 0f
            val delta = kedudukan - terakhir
            if (abs(delta) < ambang) return Offset.Zero
            nampak = delta < 0 || kedudukan < dekatAtas
            terakhir = kedudukan
            return Offset.Zero
        }
    }
}

@Composable
fun rememberKeadaanBar(): KeadaanBar {
    val ketumpatan = androidx.compose.ui.platform.LocalDensity.current
    return remember(ketumpatan) {
        with(ketumpatan) { KeadaanBar(ambang = 4.dp.toPx(), dekatAtas = 50.dp.toPx()) }
    }
}

/** "Buang animasi" / skala tempoh animator 0 dalam Tetapan sistem; disemak semula setiap kali disambung semula. */
@Composable
private fun gerakDikurangkan(): Boolean {
    var kurang by remember { mutableStateOf(!ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(Unit) {
        kurang = !ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { }
    }
    return kurang
}

class ItemBar(val ikon: ImageVector, val ikonAktif: ImageVector, val label: String)

@Composable
fun BarKaca(
    item: List<ItemBar>,
    aktif: Int,
    nampak: Boolean,
    haze: HazeState,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kurang = gerakDikurangkan()
    val gelap = LocalGelap.current
    val skema = MaterialTheme.colorScheme
    val utama = skema.primary

    val specBar: AnimationSpec<Dp> = if (kurang) snap() else tween(350, easing = Lantun)
    val specPil: AnimationSpec<Dp> = if (kurang) snap() else tween(300, easing = FastOutSlowInEasing)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lebarPenuh = maxWidth - 80.dp
        val bawahAsas = asasBawah()
        val lebar by animateDpAsState(if (nampak) lebarPenuh else min(LEBAR_KECIL, lebarPenuh), specBar, label = "lebar")
        val tinggi by animateDpAsState(if (nampak) TINGGI_PENUH else TINGGI_KECIL, specBar, label = "tinggi")
        // Angkat separuh kejatuhan tinggi supaya bar mengecil ke arah pusatnya.
        val bawah by animateDpAsState(
            if (nampak) bawahAsas else bawahAsas + (TINGGI_PENUH - TINGGI_KECIL) / 2, specBar, label = "bawah",
        )
        val pilL by animateDpAsState(if (nampak) 48.dp else 36.dp, specPil, label = "pilL")
        val pilT by animateDpAsState(if (nampak) 36.dp else 28.dp, specPil, label = "pilT")
        val ikonS by animateDpAsState(if (nampak) 24.dp else 20.dp, specPil, label = "ikon")

        // Kanta: kedudukan dalam unit indeks tab, jadi ia kekal melekat pada pil semasa bar
        // berubah saiz dan hanya beranimasi apabila tab benar-benar bertukar.
        val posisi = remember { Animatable(aktif.coerceAtLeast(0).toFloat()) }
        val regang = remember { Animatable(1f) }
        var keKanan by remember { mutableStateOf(true) }
        var sebelum by remember { mutableIntStateOf(aktif) }
        LaunchedEffect(aktif) {
            val dulu = sebelum
            sebelum = aktif
            if (aktif < 0) return@LaunchedEffect
            if (dulu < 0 || dulu == aktif || kurang) {
                regang.snapTo(1f)
                posisi.snapTo(aktif.toFloat())
                return@LaunchedEffect
            }
            keKanan = aktif > dulu
            launch { posisi.animateTo(aktif.toFloat(), tween(450, easing = Lantun)) }
            launch { regang.animateTo(1.28f, tween(300, easing = Picit)) }
            delay(230)
            regang.animateTo(1f, tween(300, easing = Picit))
        }

        val bayangJauh = if (gelap) Color.Black.copy(alpha = 0.62f) else Color(0xFF1E1712).copy(alpha = 0.18f)
        val bayangDekat = if (gelap) Color.Black.copy(alpha = 0.20f) else Color(0xFF1E1712).copy(alpha = 0.04f)
        val isi = Color.White.copy(alpha = if (gelap) 0.04f else 0.20f)
        val garis = if (gelap) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
        val kilat = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (gelap) 0.12f else 0.30f),
            0.5f to Color.Transparent,
            1f to Color.White.copy(alpha = if (gelap) 0.02f else 0.06f),
        )
        val tepiTerang = Color.White.copy(alpha = if (gelap) 0.10f else 0.55f)
        // API < 31 tiada kabur: tint kad yang lebih pekat supaya teks di belakang tidak bertembung.
        val gayaKaca = HazeStyle(
            backgroundColor = skema.background,
            tint = HazeTint(isi),
            blurRadius = 16.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(skema.surfaceContainer.copy(alpha = 0.85f)),
        )

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bawah)
                .size(lebar, tinggi)
                .dropShadow(BentukBar, Shadow(radius = 32.dp, color = bayangJauh, spread = (-12).dp, offset = DpOffset(0.dp, 20.dp)))
                .dropShadow(BentukBar, Shadow(radius = 6.dp, color = bayangDekat, spread = (-2).dp, offset = DpOffset(0.dp, 2.dp)))
                .clip(BentukBar)
                .hazeEffect(haze, gayaKaca)
                .background(kilat)
                .innerShadow(BentukBar, Shadow(radius = 1.dp, color = tepiTerang, offset = DpOffset(0.dp, 1.dp)))
                .border(1.dp, garis, BentukBar)
                .semantics { traversalIndex = 1f },
        ) {
            if (aktif >= 0) {
                val slot = (lebar - PAD_DALAM * 2) / item.size
                val x = PAD_DALAM + slot * (posisi.value + 0.5f) - pilL / 2
                val y = (tinggi - pilT) / 2
                Box(
                    Modifier
                        .offset(x, y)
                        .size(pilL, pilT)
                        .graphicsLayer {
                            scaleX = regang.value
                            transformOrigin = TransformOrigin(if (keKanan) 0f else 1f, 0.5f)
                        }
                        .background(utama.copy(alpha = if (gelap) 0.25f else 0.20f), CircleShape)
                        .border(1.dp, utama.copy(alpha = if (gelap) 0.25f else 0.30f), CircleShape),
                )
            }
            Row(Modifier.fillMaxSize().padding(horizontal = PAD_DALAM), verticalAlignment = Alignment.CenterVertically) {
                item.forEachIndexed { i, it ->
                    val dipilih = i == aktif
                    val tekan = remember { MutableInteractionSource() }
                    val ditekan by tekan.collectIsPressedAsState()
                    val skala by animateFloatAsState(
                        if (ditekan) 0.95f else 1f,
                        if (kurang) snap() else tween(150),
                        label = "tekan",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(interactionSource = tekan, indication = null, role = Role.Tab) {
                                if (!dipilih) onPilih(i)
                            }
                            .semantics {
                                selected = dipilih
                                contentDescription = it.label
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(pilL, pilT).graphicsLayer { scaleX = skala; scaleY = skala },
                            contentAlignment = Alignment.Center,
                        ) {
                            // Aktif dibawa oleh bentuk (ikon penuh) serta warna, bukan warna sahaja.
                            Icon(
                                if (dipilih) it.ikonAktif else it.ikon,
                                contentDescription = null,
                                tint = if (dipilih) utama else skema.onSurfaceVariant,
                                modifier = Modifier.size(ikonS),
                            )
                        }
                    }
                }
            }
        }
    }
}
