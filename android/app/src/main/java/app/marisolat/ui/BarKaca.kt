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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.marisolat.ui.tema.LocalGelap
import kotlin.math.abs

/*
 * Bar bawah kaca cair, meniru bar tab iOS 26 (dan components/BarBawah.tsx di web): kapsul
 * terapung di atas penunjuk rumah, ikon dan label kecil bagi setiap tab, pil kaca lebih cerah
 * di belakang tab terpilih (ikon dan label berwarna tema), dan kaca yang mengabur, menepu dan
 * membiaskan kandungan di tepinya. Seperti bar tab aplikasi iPhone, ia kekal saiz penuh semasa
 * menatal supaya setiap tab sentiasa boleh diketik. Tiada getaran langsung.
 *
 * Kaca dilukis sendiri (bukan Haze): kandungan di belakang dirakam ke dalam satu GraphicsLayer
 * oleh [sumberKaca], dan bar melukis semula lapisan itu di kedudukannya dengan RenderEffect:
 *  - API 33+: kabur + kanta tepi (AGSL RuntimeShader) + tepu.
 *  - API 31-32: kabur + tepu (kaca beku, tanpa kanta).
 *  - API < 31: tiada RenderEffect, jadi isian kad yang lebih pekat sahaja.
 */

private val TINGGI = 62.dp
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
internal fun ruangBarKaca(): Dp = TINGGI + asasBawah()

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
internal fun gerakDikurangkan(): Boolean {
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
 * dibina semula apabila saiz bar berubah (putaran skrin).
 */
internal class KesanKaca(private val shader: RuntimeShader?, private val kaburPx: Float, private val jalurPx: Float, private val kuasaPx: Float) {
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

/** Kesan kaca (shader kanta dikompil) yang diingat; panggil di luar syarat supaya kekal. */
@Composable
internal fun rememberKesanKaca(): KesanKaca {
    val ketumpatan = LocalDensity.current
    return remember(ketumpatan) {
        with(ketumpatan) { KesanKaca(binaShaderKanta(), 10.dp.toPx(), JALUR_KANTA.toPx(), KUASA_KANTA.toPx()) }
    }
}

/**
 * Kaca rata bar atas (seperti kepala KiraPoket: bg-background/60, backdrop-blur-xl,
 * backdrop-saturate-[1.8]): kandungan di belakang ([latar]) dilukis semula dikabur dan ditepu
 * (API 31+, tanpa kanta), kemudian isian [isi] separa lutsinar. Tanpa RenderEffect (API < 31)
 * isian sahaja, lebih pekat supaya teks di belakang tidak bertembung dengan kepala.
 */
@Composable
internal fun LatarKacaRata(
    latar: LatarKaca,
    isi: Color,
    modifier: Modifier = Modifier,
    isiTanpaKabur: Color = isi.copy(alpha = 0.94f),
) {
    val adaKabur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val ketumpatan = LocalDensity.current
    val kesan = remember(ketumpatan, adaKabur) {
        if (adaKabur) {
            val px = with(ketumpatan) { 24.dp.toPx() }
            RenderEffect.createChainEffect(
                RenderEffect.createColorFilterEffect(tepu(1.8f)),
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP),
            ).asComposeRenderEffect()
        } else {
            null
        }
    }
    val lapis = rememberGraphicsLayer()
    var asal by remember { mutableStateOf(Offset.Zero) }
    val warna = if (adaKabur) isi else isiTanpaKabur
    // Pad rakaman di luar bar: kira-kira 3 sigma kabur 24dp.
    val pad = with(ketumpatan) { 36.dp.toPx() }
    Box(
        modifier
            .clipToBounds()
            .onGloballyPositioned { asal = it.positionInWindow() }
            .drawBehind {
                if (kesan != null && size.minDimension > 1f) {
                    if (lapis.renderEffect !== kesan) lapis.renderEffect = kesan
                    // Kedudukan bar dalam sumber: lapisan dianjak sebanyak ini supaya kandungan
                    // yang dikabur betul-betul di belakang bar (tidak teranjak atau meregang).
                    val anjak = asal - latar.asal
                    // Rakam sedikit kandungan sebenar di luar bar (setakat yang wujud dalam sumber)
                    // supaya kabur di tepi mengambil sampel kandungan itu, bukan baris tepi yang
                    // diregang oleh TileMode.CLAMP. Di tepi skrin (bar status) tiada pad, jadi
                    // tiada kawasan lutsinar yang ikut dikabur.
                    val sumber = latar.lapis.size
                    val kiri = anjak.x.coerceIn(0f, pad)
                    val atas = anjak.y.coerceIn(0f, pad)
                    val kanan = (sumber.width - anjak.x - size.width).coerceIn(0f, pad)
                    val bawah = (sumber.height - anjak.y - size.height).coerceIn(0f, pad)
                    lapis.topLeft = IntOffset(-kiri.toInt(), -atas.toInt())
                    lapis.clip = true
                    lapis.record(
                        size = IntSize((size.width + kiri + kanan).toInt(), (size.height + atas + bawah).toInt()),
                    ) {
                        translate(-anjak.x + kiri.toInt(), -anjak.y + atas.toInt()) { drawLayer(latar.lapis) }
                    }
                    // Kabur (dan CLAMP) melimpah keluar dari lapisan; potong tepat pada sempadan bar
                    // supaya tiada salinan kabur di bawah garis halus atau di atas bar status.
                    clipRect { drawLayer(lapis) }
                }
                drawRect(warna)
            },
    )
}

/**
 * Kapsul kaca cair bar bawah: kandungan di belakang ([latar])
 * dilukis semula dikabur, dibias di tepi (API 33+) dan ditepu, kemudian isian, kilauan, tepi
 * spekular dan bayang lembut. [kandungan] dilukis di atas kaca.
 */
@Composable
internal fun KapsulKaca(
    latar: LatarKaca,
    modifier: Modifier = Modifier,
    kesan: KesanKaca = rememberKesanKaca(),
    kandungan: @Composable BoxScope.() -> Unit = {},
) {
    val gelap = LocalGelap.current
    val skema = MaterialTheme.colorScheme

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

    val lapisKaca = rememberGraphicsLayer()
    var asalKaca by remember { mutableStateOf(Offset.Zero) }
    val kesanKaca = kesan

    Box(
        modifier
            .dropShadow(CircleShape, Shadow(radius = 28.dp, color = bayangJauh, spread = (-10).dp, offset = DpOffset(0.dp, 14.dp)))
            .dropShadow(CircleShape, Shadow(radius = 4.dp, color = bayangDekat, offset = DpOffset(0.dp, 1.dp)))
            .onGloballyPositioned { asalKaca = it.positionInWindow() }
            .clip(CircleShape)
            .drawBehind {
                // Kandungan di belakang, dilukis semula di sini dengan kesan kaca.
                if (adaKabur && size.minDimension > 1f) {
                    val kesan = kesanKaca.untuk(size.width, size.height)
                    if (lapisKaca.renderEffect !== kesan) lapisKaca.renderEffect = kesan
                    val anjak = asalKaca - latar.asal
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
            .border(0.5.dp, garisLuar, CircleShape),
        content = kandungan,
    )
}

/** Satu tab: ikon garis bila tidak dipilih, ikon penuh bila dipilih (seperti SF Symbols iOS). */
class ItemBar(val ikon: ImageVector, val ikonPilih: ImageVector, val label: String)

@Composable
fun BarKaca(
    item: List<ItemBar>,
    aktif: Int,
    latar: LatarKaca,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kurang = gerakDikurangkan()
    val gelap = LocalGelap.current
    val skema = MaterialTheme.colorScheme
    val utama = skema.primary

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lebar = maxWidth - SISI * 2
        val bawah = asasBawah()

        // Pil: kedudukan dalam unit indeks tab, digerakkan oleh pegas. Ia meregang mengikut
        // halajunya (lebih laju, lebih panjang dan lebih nipis), jadi ia kelihatan anjal.
        val posisi = remember { Animatable(aktif.coerceAtLeast(0).toFloat()) }
        LaunchedEffect(aktif, kurang) {
            if (aktif < 0) return@LaunchedEffect
            if (kurang) posisi.snapTo(aktif.toFloat())
            else posisi.animateTo(aktif.toFloat(), spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
        }

        val warnaPil = if (gelap) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.07f)

        // Lebar setiap tab ikut labelnya, seperti bar tab iOS: label diukur pada saiz dan tebal
        // sebenar (termasuk skala fon sistem), kemudian ruang lebihan dibahagi sama rata.
        val pengukur = rememberTextMeasurer()
        val ketumpatan = LocalDensity.current
        val gaya = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold)
        val lebarPx = with(ketumpatan) { (lebar - PAD_DALAM * 2).toPx() }
        val slot = remember(item.map { it.label }, lebarPx, ketumpatan, gaya) {
            val label = item.map { pengukur.measure(it.label, gaya, maxLines = 1, softWrap = false).size.width.toFloat() }
            with(ketumpatan) { lebarSlot(label, lebarPx, PAD_LABEL.toPx(), 24.dp.toPx()) }
        }
        val mula = remember(slot) { slot.runningFold(0f) { a, b -> a + b } }

        KapsulKaca(
            latar,
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = SISI, bottom = bawah)
                .size(lebar, TINGGI)
                .semantics { traversalIndex = 1f },
        ) {
            if (aktif >= 0) {
                Box(
                    Modifier
                        .offset(x = PAD_DALAM, y = PAD_DALAM)
                        // Kedudukan dan lebar pil diinterpolasi antara tab bersebelahan semasa bergerak.
                        .layout { ukur, had ->
                            val p = posisi.value.coerceIn(0f, (slot.size - 1).toFloat())
                            val i = p.toInt().coerceAtMost(slot.size - 1)
                            val j = (i + 1).coerceAtMost(slot.size - 1)
                            val f = p - i
                            val x = mula[i] + (mula[j] - mula[i]) * f
                            val w = (slot[i] + (slot[j] - slot[i]) * f).roundToInt()
                            val h = (TINGGI - PAD_DALAM * 2).roundToPx()
                            val b = ukur.measure(Constraints.fixed(w, h))
                            layout(w, h) { b.place(x.roundToInt(), 0) }
                        }
                        .graphicsLayer {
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
                        kurang = kurang,
                        warna = if (i == aktif) utama else skema.onSurface,
                        onKlik = { onPilih(i) }, // termasuk tab semasa: Hari ini menutup Peringatan
                        modifier = Modifier.width(with(ketumpatan) { slot[i].toDp() }).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** Ruang di kiri dan kanan label dalam tab (dan dalam pil terpilih). */
private val PAD_LABEL = 10.dp

/**
 * Lebar setiap tab (px) bagi [label] (lebar label, px; sekurang-kurangnya [ikon]) dalam [ada] px:
 * label + [pad] di kedua-dua sisi, dan ruang lebihan dibahagi sama rata. Jika tidak muat, pad
 * dikecilkan dahulu; jika label sendiri tidak muat (fon sistem sangat besar), lebar dibahagi
 * mengikut nisbah label dan label dipendekkan. Jumlahnya sentiasa [ada].
 */
internal fun lebarSlot(label: List<Float>, ada: Float, pad: Float, ikon: Float): List<Float> {
    if (label.isEmpty()) return emptyList()
    val asas = label.map { maxOf(it, ikon) }
    val jumlahAsas = asas.sum()
    if (jumlahAsas >= ada) return asas.map { ada * it / jumlahAsas }
    val p = minOf(pad, (ada - jumlahAsas) / (2 * label.size))
    val lebihan = (ada - jumlahAsas - 2 * p * label.size) / label.size
    return asas.map { it + 2 * p + lebihan }
}

@Composable
private fun Tab(
    item: ItemBar,
    dipilih: Boolean,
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
            .clickable(interactionSource = tekan, indication = null, role = Role.Tab, onClick = onKlik)
            .semantics(mergeDescendants = true) { selected = dipilih }
            .graphicsLayer { scaleX = skala; scaleY = skala },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(if (dipilih) item.ikonPilih else item.ikon, contentDescription = null, tint = warna, modifier = Modifier.size(24.dp))
        Text(
            item.label,
            color = warna,
            // Saiz mikro 11 (DESIGN.md §4): tiada teks lebih kecil daripada 11.
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = if (dipilih) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            // Tab sudah selebar labelnya; hanya fon sistem yang sangat besar memendekkannya.
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
