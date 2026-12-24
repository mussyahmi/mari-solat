package app.marisolat.tasbih

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marisolat.R
import app.marisolat.ui.PautanKembali
import app.marisolat.ui.PilSegmen
import app.marisolat.ui.TajukHalaman
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.tema.Amiri
import app.marisolat.ui.tema.LocalGelap
import app.marisolat.ui.tema.LocalPalet
import app.marisolat.ui.tema.oklch
import app.marisolat.ui.tema.TABULAR
import app.marisolat.ui.tema.paparan
import kotlin.math.ceil
import kotlin.math.min

internal const val LAFAZ_ISTIGHFAR = "أَسْتَغْفِرُ ٱللَّٰهَ"

private enum class Keadaan { SEDIA, JALAN, JEDA, SIAP }

/** Teks di atas w6 pekat: putih dalam mod cerah, gelap dalam mod gelap (w6 gelap terlalu cerah untuk putih), sama seperti iOS dan web. */
@Composable
internal fun teksBola(): Color = if (LocalGelap.current) oklch(0.22, 0.03, 195.0) else Color.White

/** Bola nafas w6 dilukis dalam [Canvas]: halo lembut, cahaya dan bola bergradien. */
@Composable
internal fun BolaNafas(skala: Float, halo: Float, modifier: Modifier = Modifier) {
    val p = LocalPalet.current
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(p.w6Lembut.copy(alpha = 0.6f), r * halo, c)
        val rb = r * skala
        // Cahaya di sekeliling bola (shadow-[0_0_60px_-10px] web).
        drawCircle(
            Brush.radialGradient(listOf(p.w2.copy(alpha = 0.40f), Color.Transparent), c, rb * 1.25f),
            rb * 1.25f, c,
        )
        drawCircle(
            Brush.radialGradient(
                0f to lerp(p.w2, Color.White, 0.28f), 0.7f to p.w2, 1f to p.w2,
                center = Offset(c.x - rb * 0.3f, c.y - rb * 0.4f), radius = rb * 1.4f,
            ),
            rb, c,
        )
    }
}

/** Nafas Istighfar (app/istighfar/page.tsx web). [tempohAwal] dari kad Hari ini (30 000 atau 60 000 ms). */
@Composable
fun IstighfarSkrin(
    tempohAwal: Long, onKembali: () -> Unit,
    labelKembali: Int = R.string.tab_lagi, keteranganKembali: Int = R.string.kembali_lagi,
) {
    // Disimpan (rememberSaveable) supaya sesi bertahan bila tab ditukar dan kembali, seperti iOS.
    var tempoh by rememberSaveable { mutableLongStateOf(if (tempohAwal == Nafas.SAAT_30) Nafas.SAAT_30 else Nafas.SAAT_60) }
    var keadaanInt by rememberSaveable { mutableIntStateOf(Keadaan.SEDIA.ordinal) }
    var berlalu by rememberSaveable { mutableLongStateOf(0L) }
    // Masa diukur daripada jam sebenar: masa terkumpul sebelum jeda, ditambah masa sejak [mulaJam].
    var asas by rememberSaveable { mutableLongStateOf(0L) }
    var mulaJam by rememberSaveable { mutableLongStateOf(0L) }
    val keadaan = Keadaan.entries[keadaanInt]
    fun tetapKeadaan(k: Keadaan) { keadaanInt = k.ordinal }

    LaunchedEffect(keadaanInt, tempoh) {
        if (keadaanInt != Keadaan.JALAN.ordinal) return@LaunchedEffect
        while (true) {
            val e = asas + SystemClock.elapsedRealtime() - mulaJam
            if (e >= tempoh) {
                berlalu = tempoh
                tetapKeadaan(Keadaan.SIAP)
                break
            }
            berlalu = e
            androidx.compose.runtime.withFrameNanos { }
        }
    }

    val mula = { asas = 0; berlalu = 0; mulaJam = SystemClock.elapsedRealtime(); tetapKeadaan(Keadaan.JALAN) }
    val henti = { tetapKeadaan(Keadaan.SEDIA); berlalu = 0; asas = 0 }
    val jeda = {
        asas += SystemClock.elapsedRealtime() - mulaJam
        berlalu = min(asas, tempoh)
        tetapKeadaan(Keadaan.JEDA)
    }
    val sambung = { mulaJam = SystemClock.elapsedRealtime(); tetapKeadaan(Keadaan.JALAN) }

    val jumlah = Nafas.jumlah(tempoh)
    val selesai = Nafas.selesai(berlalu, jumlah)
    val jalan = keadaan == Keadaan.JALAN || keadaan == Keadaan.JEDA
    val fasa = Nafas.fasa(berlalu)
    val skala = if (keadaan == Keadaan.SEDIA || keadaan == Keadaan.SIAP) 0.72f else Nafas.skala(berlalu)
    val bakiSaat = ceil((tempoh - berlalu) / 1000.0).toInt()
    val p = LocalPalet.current
    val teks = teksBola()

    // Bulatan diberi baki tinggi supaya Mula kelihatan tanpa tatal; tatal kekal sebagai pilihan terakhir.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val kepadatan = LocalDensity.current
    var lain by remember { mutableStateOf(420.dp) }          // tinggi kandungan selain bulatan dan padding-nya
    val baki = maxHeight - ruangAtas() - ruangBawah()
    val garis = minOf((baki - lain - 48.dp).coerceIn(200.dp, 288.dp), maxWidth - 32.dp)
    val tindakanBulat = when (keadaan) {
        Keadaan.SEDIA, Keadaan.SIAP -> mula
        Keadaan.JALAN -> jeda
        Keadaan.JEDA -> sambung
    }
    val labelBulat = stringResource(
        when (keadaan) {
            Keadaan.SEDIA -> R.string.istighfar_mula
            Keadaan.JALAN -> R.string.istighfar_jeda
            Keadaan.JEDA -> R.string.istighfar_sambung
            Keadaan.SIAP -> R.string.istighfar_ulang
        },
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala())
            .padding(start = 16.dp, end = 16.dp, top = ruangAtas(), bottom = ruangBawah())
            .onSizeChanged { lain = with(kepadatan) { it.height.toDp() } - garis - 48.dp },
    ) {
        PautanKembali(stringResource(labelKembali), stringResource(keteranganKembali), onKembali)
        TajukHalaman(stringResource(R.string.istighfar_tajuk), stringResource(R.string.istighfar_lede))

        Column(Modifier.widthIn(max = 448.dp).fillMaxWidth().align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
            // Ruangnya dikekalkan walaupun tersembunyi, supaya bulatan tidak melompat sebaik nafas bermula.
            val sembunyi = keadaan != Keadaan.SEDIA
            Column(
                Modifier.fillMaxWidth().alpha(if (sembunyi) 0f else 1f)
                    .then(
                        if (sembunyi) Modifier.clearAndSetSemantics { }.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        } else Modifier,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.istighfar_tempoh).uppercase(),
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                PilSegmen(
                    listOf(
                        Nafas.SAAT_30 to stringResource(R.string.istighfar_saat, 30),
                        Nafas.SAAT_60 to stringResource(R.string.istighfar_minit),
                    ),
                    terpilih = tempoh, padatMenegak = 8.dp,
                ) { tempoh = it }
            }

            // Bulatan nafas.
            // Bulatan juga butang utama: Mula, Jeda, Sambung atau Ulang mengikut keadaan.
            Box(
                Modifier.padding(vertical = 24.dp).size(garis).clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = labelBulat, onClick = tindakanBulat),
                contentAlignment = Alignment.Center,
            ) {
                BolaNafas(skala, min(skala + 0.12f, 1f), Modifier.fillMaxSize())
                Column(Modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        jalan -> {
                            Text(
                                stringResource(if (fasa == FasaNafas.MASUK) R.string.istighfar_masuk else R.string.istighfar_keluar),
                                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = teks.copy(alpha = 0.9f), textAlign = TextAlign.Center,
                            )
                            if (fasa == FasaNafas.KELUAR) Lafaz(teks, Modifier.padding(top = 8.dp))
                            Text(
                                stringResource(R.string.istighfar_saat, bakiSaat), Modifier.padding(top = 8.dp),
                                style = TABULAR, fontSize = 12.sp, color = teks.copy(alpha = 0.8f),
                            )
                        }
                        keadaan == Keadaan.SIAP -> Text(
                            stringResource(R.string.istighfar_siap), style = paparan(24.sp, 30.sp), color = teks, textAlign = TextAlign.Center,
                        )
                        else -> Lafaz(teks)
                    }
                }
            }

            // Kemajuan: satu titik bagi setiap istighfar.
            val keterangan = stringResource(R.string.istighfar_kiraan, selesai, jumlah)
            Row(Modifier.semantics { contentDescription = keterangan }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(jumlah) { i ->
                    Box(
                        Modifier.size(10.dp).clip(CircleShape)
                            .background(if (i < selesai || keadaan == Keadaan.SIAP) p.w2 else MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
            Text(
                when (keadaan) {
                    Keadaan.SIAP -> stringResource(R.string.istighfar_siap_nota, jumlah)
                    Keadaan.SEDIA -> stringResource(R.string.istighfar_sedia)
                    else -> keterangan
                },
                Modifier.padding(top = 8.dp), style = TABULAR, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            if (keadaan != Keadaan.SEDIA) {
                Text(
                    stringResource(R.string.istighfar_makna), Modifier.padding(top = 4.dp),
                    fontSize = 12.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                when (keadaan) {
                    Keadaan.SEDIA -> Butang(Icons.Outlined.PlayArrow, stringResource(R.string.istighfar_mula), utama = true, besar = true, onClick = mula)
                    Keadaan.JALAN -> {
                        Butang(Icons.Outlined.Pause, stringResource(R.string.istighfar_jeda), utama = false, onClick = jeda)
                        Butang(Icons.Outlined.Stop, stringResource(R.string.istighfar_henti), utama = false, onClick = henti)
                    }
                    Keadaan.JEDA -> {
                        Butang(Icons.Outlined.PlayArrow, stringResource(R.string.istighfar_sambung), utama = true, onClick = sambung)
                        Butang(Icons.Outlined.Stop, stringResource(R.string.istighfar_henti), utama = false, onClick = henti)
                    }
                    Keadaan.SIAP -> Butang(Icons.Outlined.RestartAlt, stringResource(R.string.istighfar_ulang), utama = true, besar = true, onClick = mula)
                }
            }
        }
    }
    }
}

@Composable
private fun Lafaz(warna: Color, modifier: Modifier = Modifier) {
    Text(
        LAFAZ_ISTIGHFAR, modifier, color = warna, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = Amiri, fontSize = 30.sp, lineHeight = 54.sp, textDirection = TextDirection.Rtl,
        ),
    )
}

@Composable
private fun Butang(ikon: ImageVector, label: String, utama: Boolean, besar: Boolean = false, onClick: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Row(
        Modifier.heightIn(min = 48.dp).clip(CircleShape)
            .background(if (utama) skema.primary else skema.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (besar) 32.dp else 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val warna = if (utama) skema.onPrimary else skema.onSurface
        Icon(ikon, null, tint = warna, modifier = Modifier.size(if (besar) 20.dp else 16.dp))
        Text(label, fontSize = if (besar) 16.sp else 14.sp, fontWeight = FontWeight.SemiBold, color = warna)
    }
}
