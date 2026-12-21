package app.marisolat.tasbih

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.Kad
import app.marisolat.ui.LocalSnackKaca
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.bayangKad
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.Amiri
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import app.marisolat.ui.tema.warnaAmaran
import app.marisolat.ui.tema.warnaAmaranLembut
import app.marisolat.ui.warnaPembahagi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import app.marisolat.ui.gerakDikurangkan

private const val SIMPAN = "tasbih"
private const val KUNCI = "keadaan_v1"
private val DIGIT_ARAB = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

private fun keArab(n: Int) = n.toString().map { DIGIT_ARAB[it - '0'] }.joinToString("")

/** Tasbih (app/tasbih/page.tsx web): pilih zikir, ketik untuk mengira, simpan pada telefon. */
@Composable
fun TasbihSkrin(onKembali: () -> Unit) {
    val konteks = LocalContext.current
    val prefs = remember { konteks.getSharedPreferences(SIMPAN, Context.MODE_PRIVATE) }
    val presets = remember { konteks.assets.open("tasbih.json").bufferedReader().use { muatPreset(it.readText()) } }
    var keadaan by remember { mutableStateOf(KeadaanTasbih.pulih(prefs.getString(KUNCI, null)).sahkan(presets)) }
    fun ubah(k: KeadaanTasbih) {
        keadaan = k
        prefs.edit().putString(KUNCI, k.keJson()).apply()
    }

    val view = LocalView.current
    val snack = LocalSnackKaca.current
    val skop = rememberCoroutineScope()
    val lengkap = stringResource(R.string.tasbih_lengkap)
    val dikosongkan = stringResource(R.string.tasbih_dikosongkan)
    val kurang = gerakDikurangkan()
    // Tost 2.5 s seperti web dan iOS: tahan sehingga dibatalkan oleh had masa.
    fun tost(teks: String) {
        snack.currentSnackbarData?.dismiss()
        skop.launch { withTimeoutOrNull(2_500) { snack.showSnackbar(teks, duration = SnackbarDuration.Indefinite) } }
    }

    var armed by remember { mutableStateOf(false) }
    var denyut by remember { mutableIntStateOf(0) }
    var siapKe by remember { mutableIntStateOf(0) }
    LaunchedEffect(armed) { if (armed) { delay(2_500); armed = false } }

    val preset = presets.firstOrNull { it.id == keadaan.aktif } ?: presets.first()
    val indeks = presets.indexOf(preset)
    val kiraan = keadaan.kiraan[preset.id] ?: 0
    val pusingan = keadaan.pusingan[preset.id] ?: 0
    val adaSasaran = preset.target > 0
    val kemajuan = if (adaSasaran) minOf(kiraan.toFloat() / preset.target, 1f) else 0f
    val bebas = stringResource(R.string.tasbih_bebas)
    fun nama(p: PresetTasbih) = if (p.id == "bebas") bebas else p.name

    fun ketik() {
        val (baru, siap) = keadaan.tambah(presets)
        ubah(baru)
        if (siap) {
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
            )
            siapKe++
            tost("$lengkap\n" + konteks.getString(R.string.tasbih_lengkap_huraian, preset.name, baru.pusingan[preset.id] ?: 0))
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            denyut++
        }
    }

    // Gelang diberi baki tinggi supaya Tolak dan Kosongkan kelihatan di atas bar tab tanpa tatal;
    // tatal kekal sebagai pilihan terakhir.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val kepadatan = LocalDensity.current
    val gelangMaks = minOf(maxWidth.value * 0.74f, 320f).dp
    var lain by remember { mutableStateOf(380.dp) }   // tinggi kepala hingga butang, tanpa gelang
    val baki = maxHeight - ruangAtas() - ruangBawah()
    val garis = (baki - lain).coerceIn(200.dp, gelangMaks)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah()),
    ) {
      Column(Modifier.fillMaxWidth().onSizeChanged { lain = with(kepadatan) { it.height.toDp() } - garis }) {
        PautanKembali(stringResource(R.string.tab_lagi), stringResource(R.string.kembali_lagi), onKembali)
        TajukHalaman(stringResource(R.string.tasbih_tajuk), stringResource(R.string.tasbih_lede))

        // Pemilih zikir: cip pil yang boleh ditatal mendatar, melepasi padding halaman.
        Row(
            Modifier.padding(top = 8.dp)
                .layout { ukur, had ->
                    val lebihan = 16.dp.roundToPx()
                    val p = ukur.measure(had.copy(maxWidth = had.maxWidth + 2 * lebihan))
                    layout(had.maxWidth, p.height) { p.place(-lebihan, 0) }
                }
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEachIndexed { i, p ->
                CipZikir(nama(p), p.id == preset.id, i) { ubah(keadaan.tukar(p.id)) }
            }
        }

        val w = warnaPreset(indeks)
        Column(Modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Lafaz ialah perkara yang dibaca, jadi ia diberi saiz sebenar.
            if (preset.arabic != null) {
                Text(
                    preset.arabic,
                    Modifier.widthIn(max = 320.dp),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = Amiri, fontSize = 30.sp, lineHeight = 57.sp, textDirection = TextDirection.Rtl,
                    ),
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(stringResource(R.string.tasbih_kiraan_bebas), style = paparan(24.sp, 30.sp))
            }

            CakeraKiraan(
                kiraan, kemajuan, adaSasaran, w.first, denyut, siapKe, kurang, garis, gelangMaks,
                Modifier.padding(top = 40.dp), ::ketik,
            )

            Row(Modifier.padding(top = 48.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val tolakLabel = stringResource(R.string.tasbih_tolak)
                PilTindakan(
                    Icons.Outlined.Remove, tolakLabel, stringResource(R.string.tasbih_tolak_satu),
                    aktif = kiraan > 0, onClick = { ubah(keadaan.tolak()) },
                )
                PilTindakan(
                    if (armed) Icons.Outlined.Check else Icons.Outlined.RestartAlt,
                    stringResource(if (armed) R.string.tasbih_pasti else R.string.tasbih_kosongkan),
                    stringResource(if (armed) R.string.tasbih_sahkan else R.string.tasbih_kosongkan_kiraan),
                    amaran = armed,
                    onClick = {
                        if (!armed) armed = true
                        else {
                            ubah(keadaan.kosongkan()); armed = false; tost(dikosongkan)
                        }
                    },
                )
            }
        }
      }

        // Statistik sebagai jubin berwarna lembut.
        Row(
            Modifier.widthIn(max = 448.dp).fillMaxWidth().padding(top = 44.dp).align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val sasaran = if (adaSasaran) preset.target.toString() else "-"
            val baki = if (adaSasaran) (preset.target - kiraan).toString() else "-"
            listOf(
                R.string.tasbih_sasaran to (sasaran to 0),
                R.string.tasbih_baki to (baki to 2),
                R.string.tasbih_pusingan to (pusingan.toString() to 4),
            ).forEach { (label, nilai) ->
                val (pekat, lembut) = warnaPreset(indeks + nilai.second)
                Column(
                    Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
                        .background(lembut).padding(16.dp),
                ) {
                    Text(nilai.first, style = angkaPaparan(30.sp), color = pekat)
                    Text(stringResource(label), Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 16.sp, color = pekat)
                }
            }
        }

        // Zikir yang pernah dikira: satu-satunya yang berbaloi disenaraikan.
        val tersimpan = presets.filter { (keadaan.kiraan[it.id] ?: 0) > 0 || (keadaan.pusingan[it.id] ?: 0) > 0 }
        if (tersimpan.isNotEmpty()) {
            Column(Modifier.widthIn(max = 448.dp).fillMaxWidth().padding(top = 56.dp).align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.tasbih_tersimpan), style = paparan(24.sp, 30.sp))
                Kad(Modifier.fillMaxWidth().padding(top = 20.dp), padding = 0.dp) {
                  Column(Modifier.padding(horizontal = 16.dp)) {
                    tersimpan.forEachIndexed { n, p ->
                        if (n > 0) HorizontalDivider(color = warnaPembahagi())
                        BarisTersimpan(
                            nama(p), presets.indexOf(p), p.target, keadaan.kiraan[p.id] ?: 0,
                            keadaan.pusingan[p.id] ?: 0, p.id == preset.id,
                        ) { ubah(keadaan.tukar(p.id)) }
                    }
                  }
                }
            }
        }
    }
    }
}

/** Warna zikir mengikut kedudukannya dalam palet enam warna: (pekat, lembut). */
@Composable
private fun warnaPreset(i: Int): Pair<Color, Color> {
    val p = LocalPalet.current
    val n = Math.floorMod(i, 6)
    return p.w[n] to p.lembut[n]
}

@Composable
private fun CipZikir(label: String, aktif: Boolean, i: Int, onClick: () -> Unit) {
    val (pekat, lembut) = warnaPreset(i)
    val skema = MaterialTheme.colorScheme
    Row(
        Modifier.heightIn(min = 44.dp).then(if (aktif) Modifier else Modifier.bayangKad(CircleShape))
            .clip(CircleShape)
            .background(if (aktif) lembut else skema.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = aktif }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(pekat))
        Text(
            label, fontSize = 14.sp, maxLines = 1,
            fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal,
            color = if (aktif) pekat else skema.onSurfaceVariant,
        )
    }
}

/** Cakera ketik: cakera kad, gelang jejak, lengkok kemajuan, kiraan dan angka Arab. */
@Composable
private fun CakeraKiraan(
    kiraan: Int, kemajuan: Float, adaSasaran: Boolean, warna: Color, denyut: Int, siapKe: Int, kurang: Boolean, garis: Dp, garisMaks: Dp,
    modifier: Modifier, onKetik: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val tambah = stringResource(R.string.tasbih_tambah)
    val sumber = remember { MutableInteractionSource() }
    val ditekan by sumber.collectIsPressedAsState()
    // Tiada lantunan (DESIGN.md 9): tween singkat ease-out, dan tiada gerak bila Kurangkan Gerak.
    val skalaTekan by animateFloatAsState(if (ditekan && !kurang) 0.955f else 1f, tween(120, easing = EaseOut), label = "tekan")
    val lengkung by animateFloatAsState(kemajuan, if (kurang) snap() else tween(250), label = "kemajuan")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(denyut) { if (denyut > 0 && !kurang) { pop.snapTo(0.9f); pop.animateTo(1f, tween(180, easing = EaseOut)) } }
    val sinar = remember { Animatable(0f) }
    val sinarSkala = remember { Animatable(0.85f) }
    LaunchedEffect(siapKe) {
        if (siapKe > 0 && !kurang) {
            sinarSkala.snapTo(0.85f); sinar.snapTo(0f)
            launch { sinarSkala.animateTo(1.35f, tween(700, easing = EaseOut)) }
            sinar.animateTo(1f, tween(280)); sinar.animateTo(0f, tween(420))
        }
    }
    val gelap = LocalGelap.current
    val lebarSkrin = LocalConfiguration.current.screenWidthDp
    // Saiz angka seperti web/iOS: clamp mengikut lebar paparan.
    val saizAsas = when {
        kiraan >= 1000 -> (lebarSkrin * 0.12f).coerceIn(48f, 80f)
        kiraan >= 100 -> (lebarSkrin * 0.15f).coerceIn(56f, 96f)
        else -> (lebarSkrin * 0.18f).coerceIn(64f, 112f)
    }
    // Angka mengecil bersama gelang apabila gelang dimampatkan.
    val saizAngka = saizAsas * (garis / garisMaks).coerceIn(0.5f, 1f)

    // Kotak luar tidak dipotong supaya sinar boleh merebak melebihi cakera.
    Box(modifier.size(garis).scale(skalaTekan), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().scale(sinarSkala.value).alpha(sinar.value)) {
            drawCircle(Brush.radialGradient(listOf(warna.copy(alpha = 0.35f), Color.Transparent)))
        }
        Box(
            Modifier.fillMaxSize().clip(CircleShape)
                .clickable(interactionSource = sumber, indication = null, role = Role.Button, onClick = onKetik)
                .semantics { contentDescription = tambah; stateDescription = kiraan.toString() },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize(0.92f).bayangKad(CircleShape).clip(CircleShape).background(skema.surfaceContainer))
            Canvas(Modifier.fillMaxSize()) {
                val tebal = size.width * 8f / 300f
                val jejari = size.width * 138f / 300f
                val pusat = Offset(size.width / 2, size.height / 2)
                drawCircle(warna.copy(alpha = 0.18f), jejari, pusat, style = Stroke(tebal))
                if (adaSasaran) {
                    drawArc(
                        warna, -90f, 360f * lengkung, false,
                        topLeft = Offset(pusat.x - jejari, pusat.y - jejari), size = Size(jejari * 2, jejari * 2),
                        style = Stroke(tebal, cap = StrokeCap.Round),
                    )
                }
                drawCircle(
                    Brush.radialGradient(
                        listOf(warna.copy(alpha = if (gelap) 0.14f else 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.4f), radius = size.width * 0.6f,
                    ),
                    jejari - tebal, pusat,
                )
            }
            Column(Modifier.scale(pop.value), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(kiraan.toString(), style = angkaPaparan(saizAngka.sp), color = skema.onSurface)
                // Sifar dalam angka Arab ialah satu titik, jadi ia bermula pada 1.
                if (kiraan > 0) {
                    Text(
                        keArab(kiraan), Modifier.padding(top = 8.dp), color = warna,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Amiri, fontSize = 24.sp, textDirection = TextDirection.Rtl),
                    )
                }
            }
        }
    }
}

@Composable
private fun PilTindakan(
    ikon: androidx.compose.ui.graphics.vector.ImageVector, label: String, keterangan: String,
    aktif: Boolean = true, amaran: Boolean = false, onClick: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val warna = if (amaran) warnaAmaran() else skema.onSurface
    Row(
        Modifier.heightIn(min = 48.dp)
            .alpha(if (aktif) 1f else 0.3f)
            .then(if (amaran) Modifier else Modifier.bayangKad(CircleShape))
            .clip(CircleShape)
            .background(if (amaran) warnaAmaranLembut() else skema.surfaceContainer)
            .clickable(enabled = aktif, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = keterangan }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(ikon, null, tint = warna, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 14.sp, fontWeight = if (amaran) FontWeight.SemiBold else FontWeight.Normal, color = warna)
    }
}

@Composable
private fun BarisTersimpan(nama: String, i: Int, sasaran: Int, kiraan: Int, pusingan: Int, aktif: Boolean, onClick: () -> Unit) {
    val (pekat, _) = warnaPreset(i)
    val redup = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(pekat))
            Text(nama, fontWeight = if (aktif) FontWeight.SemiBold else FontWeight.Normal, color = if (aktif) pekat else MaterialTheme.colorScheme.onSurface)
        }
        val bil = if (pusingan > 0) pluralStringResource(R.plurals.tasbih_bil_pusingan, pusingan, pusingan) else null
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = app.marisolat.ui.tema.FrauncesAngka, fontSize = 20.sp, fontWeight = FontWeight.Medium)) { append(kiraan.toString()) }
                if (sasaran > 0) withStyle(SpanStyle(fontSize = 14.sp, color = redup)) { append(" / $sasaran") }
                if (bil != null) withStyle(SpanStyle(fontSize = 14.sp, color = redup)) { append("   $bil") }
            },
            textAlign = TextAlign.End,
        )
    }
}
