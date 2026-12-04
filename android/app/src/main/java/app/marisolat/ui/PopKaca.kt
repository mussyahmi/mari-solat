package app.marisolat.ui

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import android.view.Window
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.launch
import app.marisolat.ui.tema.LocalGelap
import java.util.function.Consumer

/*
 * Pop timbul kaca beku (seperti iOS 26 dan utiliti `kaca-pop` di web): permukaan separa lut sinar,
 * kabur kuat di belakangnya, garis rambut, tepi atas yang bercahaya dan bucu besar. Tirai di
 * belakang dialog hanya malap ringan dengan sedikit kabur, bukan tirai pekat.
 *
 * Dialog ialah tetingkap berasingan, jadi kandungan aplikasi tidak boleh dirakam ke dalamnya.
 * Sebaliknya, pada Android 12+ (API 31) sistem mengaburkan skrin di belakang tetingkap dialog
 * (kabur latar dalam bentuk kad, dan kabur ringan seluruh skrin di belakang tirai). Kabur merentas
 * tetingkap boleh dimatikan oleh sistem (penjimat bateri, GPU lemah); ketika itu, dan di bawah
 * API 31, permukaan dilukis hampir legap supaya teks kekal jelas.
 *
 * Peraturan: setiap pop timbul mesti kekal mudah dibaca. Dengan kabur, permukaan 88% (latar yang
 * sibuk hanya tinggal kabur lembut). Tanpa kabur (API < 31, penjimat bateri, binaan OEM, atau
 * "kurangkan ketelusan"), permukaan legap sepenuhnya dan tirai lebih malap: pada 97% pun teks
 * kontras tinggi di belakang masih kelihatan sebagai teks hantu di telefon sebenar.
 */

/** Bucu dialog (web: rounded-[28px]). */
val BentukDialogKaca = RoundedCornerShape(28.dp)

/** Bucu menu lungsur (web: 20 hingga 24px). */
val BentukMenuKaca = RoundedCornerShape(20.dp)

private val KABUR_LATAR = 40.dp
private val KABUR_TIRAI = 4.dp

/** Kelegapan permukaan pop timbul bila sistem mengaburkan di belakangnya. */
internal const val ALFA_POP_KABUR = 0.88f

/** Kelegapan permukaan pop timbul tanpa kabur: legap, supaya tiada teks hantu dari belakang. */
internal const val ALFA_POP_TANPA_KABUR = 1f

@RequiresApi(Build.VERSION_CODES.S)
private object KaburSilang {
    fun aktif(wm: WindowManager): Boolean = wm.isCrossWindowBlurEnabled
    fun dengar(wm: WindowManager, d: Consumer<Boolean>) = wm.addCrossWindowBlurEnabledListener(d)
    fun henti(wm: WindowManager, d: Consumer<Boolean>) = wm.removeCrossWindowBlurEnabledListener(d)

    /** Kaburkan seluruh skrin di belakang tetingkap (0 = tiada kabur). */
    fun kaburBelakang(w: Window, jejari: Int) {
        if (jejari > 0) {
            w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            w.attributes = w.attributes.also { it.blurBehindRadius = jejari }
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        }
    }
}

/** Sama ada sistem sedang mengaburkan di belakang tetingkap (Android 12+, tidak dimatikan). */
@Composable
internal fun kaburSilangAktif(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val konteks = LocalContext.current
    val wm = remember(konteks) { konteks.getSystemService(Context.WINDOW_SERVICE) as? WindowManager }
    var aktif by remember(wm) { mutableStateOf(wm?.let(KaburSilang::aktif) == true) }
    DisposableEffect(wm) {
        if (wm == null) return@DisposableEffect onDispose { }
        val d = Consumer<Boolean> { aktif = it }
        KaburSilang.dengar(wm, d)
        onDispose { KaburSilang.henti(wm, d) }
    }
    return aktif
}

/** Isian kaca: separa lut sinar bila ada kabur di belakangnya, legap bila tiada. */
@Composable
internal fun isiKacaPop(kabur: Boolean): Color =
    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (kabur) ALFA_POP_KABUR else ALFA_POP_TANPA_KABUR)

/**
 * Isian, garis rambut (hitam 6% cerah, putih 10% gelap) dan tepi atas bercahaya (`--kaca-tepi`).
 * Bayang tidak dilukis di sini kerana tetingkap dialog memotong apa-apa di luar kad.
 */
@Composable
fun Modifier.permukaanKacaPop(bentuk: Shape, kabur: Boolean): Modifier {
    val gelap = LocalGelap.current
    val garis = if (gelap) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)
    val tepi = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (gelap) 0.22f else 0.85f),
        0.12f to Color.White.copy(alpha = if (gelap) 0.04f else 0.2f),
        1f to Color.White.copy(alpha = if (gelap) 0.06f else 0.35f),
    )
    return clip(bentuk)
        .background(isiKacaPop(kabur))
        .border(1.dp, tepi, bentuk)
        .border(0.5.dp, garis, bentuk)
}

/**
 * Dialog kaca beku: kandungan dalam kad kaca bersudut 28dp di atas tirai malap ringan yang
 * sedikit kabur. Lebar mengikut lalai platform, seperti Dialog biasa.
 */
@Composable
fun DialogKaca(
    onTutup: () -> Unit,
    modifier: Modifier = Modifier,
    padding: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val gelap = LocalGelap.current
    val kabur = kaburSilangAktif()
    Dialog(
        onDismissRequest = onTutup,
        properties = DialogProperties(
            blurBehindRadius = if (kabur) KABUR_TIRAI else 0.dp,
            backgroundBlurRadius = if (kabur) KABUR_LATAR else 0.dp,
            // Tanpa kabur, tirai lebih malap supaya skrin di belakang jelas surut.
            scrimAlpha = when {
                kabur -> if (gelap) 0.32f else 0.22f
                else -> if (gelap) 0.5f else 0.36f
            },
            windowShape = BentukDialogKaca,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(modifier.permukaanKacaPop(BentukDialogKaca, kabur).padding(padding), content = content)
        }
    }
}

/** Bucu atas helaian (iOS: presentationCornerRadius 32). */
val BentukLembaranKaca = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/**
 * Kabur di belakang tetingkap helaian. Tetingkap ModalBottomSheet memenuhi skrin, jadi kabur latar
 * tidak boleh dihadkan pada bentuk helaian seperti DialogKaca; seluruh skrin di belakangnya dikabur
 * cukup kuat supaya teks di belakang permukaan 88% tidak terbaca, dan bahagian di atas helaian
 * kekal dikenali sebagai bentuk lembut di bawah tirai.
 */
private val KABUR_LEMBARAN = 24.dp

/**
 * Helaian bawah kaca beku (helaian iOS dengan `latarHelaianKaca`): pemegang seret, bucu atas 32dp,
 * permukaan dan tirai mengikut peraturan DialogKaca (88% dengan kabur, legap dengan tirai lebih
 * malap tanpa kabur). Kandungan mendapat `tutup`, yang menurunkan helaian dengan animasi dahulu
 * kemudian memanggil [onTutup]; gunakannya untuk butang tutup supaya helaian tidak hilang mendadak.
 *
 * [penuh]: langkau separuh kembang (helaian zon). Selainnya helaian tinggi bermula separuh
 * (detent sederhana iOS) dan boleh ditarik ke atas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LembaranKaca(
    onTutup: () -> Unit,
    modifier: Modifier = Modifier,
    penuh: Boolean = false,
    content: @Composable ColumnScope.(tutup: (selepas: () -> Unit) -> Unit) -> Unit,
) {
    val gelap = LocalGelap.current
    val kabur = kaburSilangAktif()
    val keadaan = rememberModalBottomSheetState(skipPartiallyExpanded = penuh)
    val skop = rememberCoroutineScope()
    val tutup: (() -> Unit) -> Unit = { selepas ->
        skop.launch { keadaan.hide() }.invokeOnCompletion { selepas(); onTutup() }
    }
    val bentuk = BentukLembaranKaca
    val garis = if (gelap) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)
    val tepi = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (gelap) 0.22f else 0.85f),
        0.12f to Color.White.copy(alpha = if (gelap) 0.04f else 0.2f),
        1f to Color.White.copy(alpha = if (gelap) 0.06f else 0.35f),
    )
    val redup = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    ModalBottomSheet(
        onDismissRequest = onTutup,
        sheetState = keadaan,
        modifier = Modifier.border(1.dp, tepi, bentuk).border(0.5.dp, garis, bentuk),
        shape = bentuk,
        containerColor = isiKacaPop(kabur),
        contentColor = MaterialTheme.colorScheme.onSurface,
        // Tanpa kabur, tirai lebih malap supaya skrin di belakang jelas surut (seperti DialogKaca).
        scrimColor = Color.Black.copy(
            alpha = when {
                kabur -> if (gelap) 0.32f else 0.22f
                else -> if (gelap) 0.5f else 0.36f
            },
        ),
        // Penunjuk seret iOS: kapsul 36 x 5 dekat tepi atas.
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 3.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp, 5.dp).clip(CircleShape).background(redup))
            }
        },
    ) {
        KaburTetingkapHelaian(if (kabur) KABUR_LEMBARAN else 0.dp)
        Column(modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)) { content(tutup) }
    }
}

/** Pasang kabur belakang pada tetingkap helaian (Android 12+), ikut keadaan kabur sistem. */
@Composable
private fun KaburTetingkapHelaian(jejari: Dp) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val tetingkap = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val px = with(LocalDensity.current) { jejari.roundToPx() }
    DisposableEffect(tetingkap, px) {
        KaburSilang.kaburBelakang(tetingkap, px)
        onDispose { }
    }
}

/**
 * Pengganti AlertDialog Material dalam kaca beku: tajuk, isi (boleh ditatal oleh pemanggil) dan
 * butang di hujung kanan, dengan susun atur dan gaya teks yang sama seperti AlertDialog.
 */
@Composable
fun AlertKaca(
    onTutup: () -> Unit,
    tajuk: @Composable () -> Unit,
    isi: @Composable () -> Unit,
    sahkan: @Composable () -> Unit,
    batal: (@Composable () -> Unit)? = null,
) {
    DialogKaca(onTutup, Modifier.fillMaxWidth()) {
        ProvideTextStyle(MaterialTheme.typography.headlineSmall) { tajuk() }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.weight(1f, fill = false)) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { isi() }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            batal?.invoke()
            sahkan()
        }
    }
}

/**
 * Snackbar aplikasi. Hos dilukis oleh Kerangka di luar sumber kaca (seperti bar bawah), supaya
 * kapsul boleh mengaburkan kandungan skrin di belakangnya; skrin hanya memanggil showSnackbar.
 */
val LocalSnackKaca = staticCompositionLocalOf { SnackbarHostState() }

/**
 * Snackbar kapsul kaca, dilukis dalam tetingkap aplikasi: kandungan di belakangnya ([latar])
 * dikabur dan ditepu seperti bar atas (API 31+), kemudian isian kaca, garis rambut, tepi bercahaya
 * dan bayang lembut seperti bar bawah.
 */
@Composable
internal fun SnackKaca(data: SnackbarData, latar: LatarKaca, modifier: Modifier = Modifier) {
    val gelap = LocalGelap.current
    val bentuk = RoundedCornerShape(50)
    val kabur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val garis = if (gelap) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f)
    val tepi = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (gelap) 0.22f else 0.85f),
        0.3f to Color.White.copy(alpha = if (gelap) 0.04f else 0.2f),
        1f to Color.White.copy(alpha = if (gelap) 0.08f else 0.4f),
    )
    val bayangJauh = if (gelap) Color.Black.copy(alpha = 0.55f) else Color(0xFF1E1712).copy(alpha = 0.16f)
    val bayangDekat = if (gelap) Color.Black.copy(alpha = 0.25f) else Color(0xFF1E1712).copy(alpha = 0.05f)
    Box(
        modifier
            .padding(horizontal = 16.dp)
            .dropShadow(bentuk, Shadow(radius = 28.dp, color = bayangJauh, spread = (-10).dp, offset = DpOffset(0.dp, 12.dp)))
            .dropShadow(bentuk, Shadow(radius = 4.dp, color = bayangDekat, offset = DpOffset(0.dp, 1.dp)))
            .clip(bentuk),
    ) {
        // Kabur dalam tetingkap (RenderEffect) tidak bergantung pada kabur merentas tetingkap.
        // Tanpa RenderEffect (API < 31), isian 95% supaya teks di belakang tidak terbaca.
        LatarKacaRata(
            latar,
            isi = isiKacaPop(kabur),
            isiTanpaKabur = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
            modifier = Modifier.matchParentSize(),
        )
        // Toast iOS: teks 14/500, pad 20 mendatar dan 12 menegak.
        val tindakan = data.visuals.actionLabel != null
        Row(
            Modifier.border(1.dp, tepi, bentuk).border(0.5.dp, garis, bentuk)
                .padding(start = 20.dp, end = if (tindakan) 8.dp else 20.dp, top = if (tindakan) 0.dp else 12.dp, bottom = if (tindakan) 0.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                data.visuals.message,
                Modifier.padding(vertical = if (tindakan) 12.dp else 0.dp).weight(1f, fill = false),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            data.visuals.actionLabel?.let { label ->
                TextButton(onClick = { data.performAction() }) {
                    Text(label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
