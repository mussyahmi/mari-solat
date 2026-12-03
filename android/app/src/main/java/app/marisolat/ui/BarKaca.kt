package app.marisolat.ui

import android.animation.ValueAnimator
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.marisolat.R
import app.marisolat.ui.tema.LocalGelap
import kotlin.math.abs

/*
 * Bar bawah kaca cair, meniru bar tab iOS 26 (dan components/BarBawah.tsx di web): kapsul
 * terapung di atas penunjuk rumah, ikon dan label kecil bagi setiap tab, pil kaca lebih cerah
 * di belakang tab terpilih (ikon dan label berwarna tema), dan kaca yang mengabur, menepu dan
 * membiaskan kandungan di tepinya. Menatal ke bawah mengecilkannya kepada kapsul kecil berisi
 * ikon tab terpilih di sebelah kiri; menatal ke atas atau tiba dekat bahagian atas
 * mengembangkannya semula. Tiada getaran langsung.
 *
 * Kaca dilukis sendiri (bukan Haze): kandungan di belakang dirakam ke dalam satu GraphicsLayer
 * oleh [sumberKaca], dan bar melukis semula lapisan itu di kedudukannya dengan RenderEffect:
 *  - API 33+: kabur + kanta tepi (AGSL RuntimeShader) + tepu.
 *  - API 31-32: kabur + tepu (kaca beku, tanpa kanta).
 *  - API < 31: tiada RenderEffect, jadi isian kad yang lebih pekat sahaja.
 */

private val TINGGI_PENUH = 62.dp
private val TINGGI_KECIL = 52.dp
private val SISI = 20.dp
private val PAD_DALAM = 4.dp

/** Lebar jalur tepi yang membiaskan dan anjakan maksimumnya (sama seperti web: 16px, 9px). */
private val JALUR_KANTA = 16.dp
private val KUASA_KANTA = 9.dp

/** Jarak bar dari tepi bawah: 20dp, atau di atas kawasan gerak isyarat + 4dp (web: 1.25rem). */
@Composable
private fun asasBawah(): Dp =
    max(20.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 4.dp)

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
class KeadaanBar(
    private val ambang: Float,
    private val dekatAtas: Float,
    /** Jarak tatal ke bawah (selepas ketik) yang diperlukan sebelum bar mengecil semula. */
    private val ambangSelepasKetik: Float = dekatAtas * 1.6f,
) {
    var nampak by mutableStateOf(true)
        private set
    private var kedudukan = 0f
    private var terakhir = 0f

    // Selepas ketik pada kapsul: baki lungsur (fling) diabaikan sehingga ada seretan baharu.
    private var tahan = false
    private var segar = false
    private var dasar = 0f

    fun setSemula() {
        nampak = true
        kedudukan = 0f
        terakhir = 0f
        tahan = false
        segar = false
    }

    /** Ketik pada kapsul kecil: kembang serta-merta dan abaikan baki lungsur yang sedang berjalan. */
    fun kembang() {
        nampak = true
        terakhir = kedudukan
        tahan = true
        segar = false
    }

    /**
     * [dimakan] ialah jumlah tatal yang digunakan (negatif = kandungan ke atas = menatal ke bawah),
     * [tersedia] baki yang tidak digunakan, [daripadaPengguna] benar bagi seretan jari
     * (NestedScrollSource.UserInput), palsu bagi lungsur/kesan sampingan.
     */
    internal fun tatal(dimakan: Float, tersedia: Float, daripadaPengguna: Boolean) {
        val sebelum = kedudukan
        // consumed.y negatif = kandungan bergerak ke atas = pengguna menatal ke bawah.
        kedudukan = (kedudukan - dimakan).coerceAtLeast(0f)
        // Baki tarikan ke bawah bermakna sudah di bahagian atas.
        if (tersedia > 0f) kedudukan = 0f
        if (tahan) {
            if (!segar) {
                if (!daripadaPengguna) {
                    terakhir = kedudukan
                    return
                }
                segar = true
                dasar = sebelum
            }
            if (kedudukan < dasar) dasar = kedudukan
            terakhir = kedudukan
            if (kedudukan - dasar >= ambangSelepasKetik && kedudukan >= dekatAtas) {
                tahan = false
                segar = false
                nampak = false
            }
            return
        }
        val delta = kedudukan - terakhir
        if (abs(delta) < ambang) return
        nampak = delta < 0 || kedudukan < dekatAtas
        terakhir = kedudukan
    }

    val sambungan = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            tatal(consumed.y, available.y, source == NestedScrollSource.UserInput)
            return Offset.Zero
        }
    }
}

@Composable
fun rememberKeadaanBar(): KeadaanBar {
    val ketumpatan = LocalDensity.current
    return remember(ketumpatan) {
        with(ketumpatan) { KeadaanBar(ambang = 4.dp.toPx(), dekatAtas = 50.dp.toPx(), ambangSelepasKetik = 80.dp.toPx()) }
    }
}

/**
 * Kandungan di belakang bar: dirakam oleh [sumberKaca] dan dilukis semula (dikabur, dibias) oleh
 * bar. [asal] ialah kedudukan sumber dalam tetingkap.
 */
@Stable
class LatarKaca(internal val lapis: GraphicsLayer) {
    internal var asal by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberLatarKaca(): LatarKaca {
    val lapis = rememberGraphicsLayer()
    return remember(lapis) { LatarKaca(lapis) }
}

/** Rakam kandungan ini supaya bar kaca boleh melukisnya semula di belakangnya. */
fun Modifier.sumberKaca(latar: LatarKaca): Modifier =
    onGloballyPositioned { latar.asal = it.positionInWindow() }
        .drawWithContent {
            latar.lapis.record { this@drawWithContent.drawContent() }
            drawLayer(latar.lapis)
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

/**
 * Kanta tepi: dalam jalur di tepi kapsul, setiap piksel mengambil sampel lebih ke dalam, jadi
 * kandungan di tepi kelihatan dibesarkan dan dibengkokkan seperti kaca tebal.
 */
private const val AGSL_KANTA = """
uniform shader isi;
uniform float2 saiz;
uniform float jalur;
uniform float kuasa;

half4 main(float2 p) {
    float r = saiz.y * 0.5;
    float2 v = p - float2(clamp(p.x, r, saiz.x - r), r);
    float d = max(length(v), 0.001);
    float dalam = r - d;
    if (dalam > 0.0 && dalam < jalur) {
        float k = 1.0 - dalam / jalur;
        p -= (v / d) * (k * k * kuasa);
    }
    return isi.eval(p);
}
"""

private fun tepu(nilai: Float) = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(nilai) })

@RequiresApi(Build.VERSION_CODES.S)
private fun kesanBeku(kaburPx: Float): RenderEffect = RenderEffect.createChainEffect(
    RenderEffect.createColorFilterEffect(tepu(1.7f)),
    RenderEffect.createBlurEffect(kaburPx, kaburPx, Shader.TileMode.CLAMP),
)

/** Shader kanta dikompil sekali; gagal (pemacu GPU pelik) = null, jadi kaca beku digunakan. */
private fun binaShaderKanta(): RuntimeShader? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { RuntimeShader(AGSL_KANTA) }.getOrNull() else null

/**
 * Kesan kaca yang disimpan mengikut saiz: shader tidak dikompil semula, dan RenderEffect hanya
 * dibina semula apabila saiz bar berubah (semasa animasi kecil/kembang sahaja).
 */
private class KesanKaca(private val shader: RuntimeShader?, private val kaburPx: Float, private val jalurPx: Float, private val kuasaPx: Float) {
    private var w = -1f
    private var h = -1f
    private var kesan: androidx.compose.ui.graphics.RenderEffect? = null

    @RequiresApi(Build.VERSION_CODES.S)
    fun untuk(lebar: Float, tinggi: Float): androidx.compose.ui.graphics.RenderEffect {
        kesan?.let { if (lebar == w && tinggi == h) return it }
        w = lebar
        h = tinggi
        val s = shader
        val kanta = if (s != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                s.setFloatUniform("saiz", lebar, tinggi)
                s.setFloatUniform("jalur", jalurPx)
                s.setFloatUniform("kuasa", kuasaPx)
                RenderEffect.createChainEffect(
                    RenderEffect.createColorFilterEffect(tepu(1.7f)),
                    RenderEffect.createChainEffect(
                        RenderEffect.createRuntimeShaderEffect(s, "isi"),
                        RenderEffect.createBlurEffect(kaburPx, kaburPx, Shader.TileMode.CLAMP),
                    ),
                )
            }.getOrNull()
        } else {
            null
        }
        return (kanta ?: kesanBeku(kaburPx)).asComposeRenderEffect().also { kesan = it }
    }
}

class ItemBar(val ikon: ImageVector, val label: String)

@Composable
fun BarKaca(
    item: List<ItemBar>,
    aktif: Int,
    keadaan: KeadaanBar,
    latar: LatarKaca,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kurang = gerakDikurangkan()
    val gelap = LocalGelap.current
    val skema = MaterialTheme.colorScheme
    val utama = skema.primary
    val penuh = keadaan.nampak
    val ketumpatan = LocalDensity.current

    // Pegas sedikit kenyal untuk saiz bar, seperti bar iOS yang "melantun" bila mengecil/kembang.
    val specBar: AnimationSpec<Dp> = if (kurang) snap() else spring(dampingRatio = 0.72f, stiffness = 420f)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lebarPenuh = maxWidth - SISI * 2
        val bawah = asasBawah()
        val lebar by animateDpAsState(if (penuh) lebarPenuh else TINGGI_KECIL, specBar, label = "lebar")
        val tinggi by animateDpAsState(if (penuh) TINGGI_PENUH else TINGGI_KECIL, specBar, label = "tinggi")
        val alfaPenuh by animateFloatAsState(
            if (penuh) 1f else 0f, if (kurang) snap() else tween(if (penuh) 260 else 160, if (penuh) 120 else 0), label = "alfaPenuh",
        )
        val alfaKecil by animateFloatAsState(
            if (penuh) 0f else 1f, if (kurang) snap() else tween(if (penuh) 120 else 260, if (penuh) 0 else 140), label = "alfaKecil",
        )

        // Pil: kedudukan dalam unit indeks tab, digerakkan oleh pegas. Ia meregang mengikut
        // halajunya (lebih laju, lebih panjang dan lebih nipis), jadi ia kelihatan anjal.
        val posisi = remember { Animatable(aktif.coerceAtLeast(0).toFloat()) }
        LaunchedEffect(aktif, kurang) {
            if (aktif < 0) return@LaunchedEffect
            if (kurang) posisi.snapTo(aktif.toFloat())
            else posisi.animateTo(aktif.toFloat(), spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
        }

        // Warna kaca. Dengan kabur (API 31+) isian lebih nipis; tanpanya isian lebih pekat.
        val adaKabur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val isi = when {
            !adaKabur -> skema.surfaceContainer.copy(alpha = 0.94f)
            gelap -> skema.surfaceContainer.copy(alpha = 0.55f)
            else -> Color.White.copy(alpha = 0.62f)
        }
        val bayangJauh = if (gelap) Color.Black.copy(alpha = 0.55f) else Color(0xFF1E1712).copy(alpha = 0.16f)
        val bayangDekat = if (gelap) Color.Black.copy(alpha = 0.25f) else Color(0xFF1E1712).copy(alpha = 0.05f)
        // Tepi spekular: terang di atas kiri, malap di tengah, sedikit terang semula di bawah kanan.
        val tepi = Brush.linearGradient(
            0f to Color.White.copy(alpha = if (gelap) 0.28f else 0.95f),
            0.45f to Color.White.copy(alpha = if (gelap) 0.04f else 0.25f),
            1f to Color.White.copy(alpha = if (gelap) 0.14f else 0.7f),
        )
        val garisLuar = if (gelap) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.05f)
        val kilau = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (gelap) 0.07f else 0.35f),
            0.55f to Color.Transparent,
        )
        val warnaPil = if (gelap) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.07f)

        val lapisKaca = rememberGraphicsLayer()
        var asalBar by remember { mutableStateOf(Offset.Zero) }
        val kesanKaca = remember(ketumpatan) {
            with(ketumpatan) { KesanKaca(binaShaderKanta(), 10.dp.toPx(), JALUR_KANTA.toPx(), KUASA_KANTA.toPx()) }
        }

        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = SISI, bottom = bawah + (TINGGI_PENUH - tinggi) / 2)
                .size(lebar, tinggi)
                .dropShadow(CircleShape, Shadow(radius = 28.dp, color = bayangJauh, spread = (-10).dp, offset = DpOffset(0.dp, 14.dp)))
                .dropShadow(CircleShape, Shadow(radius = 4.dp, color = bayangDekat, offset = DpOffset(0.dp, 1.dp)))
                .onGloballyPositioned { asalBar = it.positionInWindow() }
                .clip(CircleShape)
                .drawBehind {
                    // Kandungan di belakang, dilukis semula di sini dengan kesan kaca.
                    if (adaKabur && size.minDimension > 1f) {
                        val kesan = kesanKaca.untuk(size.width, size.height)
                        if (lapisKaca.renderEffect !== kesan) lapisKaca.renderEffect = kesan
                        val anjak = asalBar - latar.asal
                        lapisKaca.record(size = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) {
                            translate(-anjak.x, -anjak.y) { drawLayer(latar.lapis) }
                        }
                        drawLayer(lapisKaca)
                    }
                    drawRect(isi)
                    drawRect(kilau)
                }
                .innerShadow(CircleShape, Shadow(radius = 2.dp, color = Color.White.copy(alpha = if (gelap) 0.06f else 0.5f), offset = DpOffset(0.dp, 1.dp)))
                .border(1.dp, tepi, CircleShape)
                .border(0.5.dp, garisLuar, CircleShape)
                .semantics { traversalIndex = 1f },
        ) {
            // Baris penuh: lebarnya tetap supaya bar yang mengecil memotongnya dari kanan.
            Box(
                Modifier
                    .wrapContentSize(Alignment.CenterStart, unbounded = true)
                    .requiredSize(lebarPenuh, TINGGI_PENUH)
                    .graphicsLayer { alpha = alfaPenuh }
                    .then(if (penuh) Modifier else Modifier.clearAndSetSemantics { }),
            ) {
                if (aktif >= 0) {
                    val slot = (lebarPenuh - PAD_DALAM * 2) / item.size
                    Box(
                        Modifier
                            .offset(x = PAD_DALAM, y = PAD_DALAM)
                            .size(slot, TINGGI_PENUH - PAD_DALAM * 2)
                            .graphicsLayer {
                                translationX = slot.toPx() * posisi.value
                                val regang = (abs(posisi.velocity) * 0.05f).coerceAtMost(0.32f)
                                scaleX = 1f + regang
                                scaleY = 1f - regang * 0.35f
                            }
                            .clip(CircleShape)
                            .drawBehind { drawRect(warnaPil) }
                            .border(0.5.dp, Color.White.copy(alpha = if (gelap) 0.08f else 0.5f), CircleShape),
                    )
                }
                Row(Modifier.fillMaxSize().padding(PAD_DALAM)) {
                    item.forEachIndexed { i, it ->
                        Tab(
                            it,
                            dipilih = i == aktif,
                            boleh = penuh,
                            kurang = kurang,
                            warna = if (i == aktif) utama else skema.onSurface,
                            onKlik = { if (i != aktif) onPilih(i) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            // Kapsul kecil: ikon tab terpilih sahaja. Ketik untuk kembangkan.
            if (aktif >= 0) {
                val labelKembang = stringResource(R.string.bar_kembang)
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(TINGGI_KECIL)
                        .graphicsLayer { alpha = alfaKecil }
                        .then(
                            if (penuh) {
                                Modifier.clearAndSetSemantics { }
                            } else {
                                Modifier
                                    .clickable(indication = null, interactionSource = null, role = Role.Button) { keadaan.kembang() }
                                    .semantics { contentDescription = labelKembang }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item[aktif].ikon, contentDescription = null, tint = utama, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun Tab(
    item: ItemBar,
    dipilih: Boolean,
    boleh: Boolean,
    kurang: Boolean,
    warna: Color,
    onKlik: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tekan = remember { MutableInteractionSource() }
    val ditekan by tekan.collectIsPressedAsState()
    // Kecut sedikit ketika ditekan: satu-satunya pengakuan ketikan (tiada getaran, tiada riak).
    val skala by animateFloatAsState(if (ditekan) 0.92f else 1f, if (kurang) snap() else spring(0.6f, 600f), label = "tekan")
    Column(
        modifier
            .clip(CircleShape)
            .clickable(enabled = boleh, interactionSource = tekan, indication = null, role = Role.Tab, onClick = onKlik)
            .semantics(mergeDescendants = true) { selected = dipilih }
            .graphicsLayer { scaleX = skala; scaleY = skala },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(item.ikon, contentDescription = null, tint = warna, modifier = Modifier.size(24.dp))
        Text(
            item.label,
            color = warna,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (dipilih) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
        )
    }
}
