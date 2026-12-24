package app.marisolat.kiblat

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.marisolat.ui.rememberSkrolKepala
import app.marisolat.ui.ruangAtas
import app.marisolat.ui.ruangBawah
import app.marisolat.ui.CipIkon
import app.marisolat.ui.tema.indeksSeksyen
import app.marisolat.ui.Kad
import app.marisolat.ui.ButangPil
import app.marisolat.ui.TajukHalaman
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.em
import app.marisolat.ui.tema.warnaAmaran
import app.marisolat.ui.tema.warnaAmaranLembut
import app.marisolat.ui.tema.angkaPaparan
import app.marisolat.ui.tema.paparan
import android.content.Context
import android.content.Intent
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.verticalScroll
import kotlin.math.abs
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.marisolat.R
import app.marisolat.ui.mulaAktiviti
import app.marisolat.ui.niatButiranApl
import app.marisolat.lokasi.adaIzinLokasi
import app.marisolat.lokasi.lokasiKasar
import app.marisolat.ui.tema.LocalPalet
import kotlin.math.cos
import kotlin.math.sin

private class Titik(val lat: Double, val lng: Double, val altitud: Double)

@Composable
fun KiblatSkrin(bahasa: String) {
    val ctx = LocalContext.current
    var izin by remember { mutableStateOf(adaIzinLokasi(ctx)) }
    var ditolak by remember { mutableStateOf(false) }
    var percubaan by remember { mutableIntStateOf(0) }
    var titik by remember { mutableStateOf<Titik?>(null) }
    var gagal by remember { mutableStateOf(false) }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        izin = it
        ditolak = !it
    }
    // Pengguna mungkin memberi izin di tetapan aplikasi, jadi semak semula apabila kembali.
    LifecycleResumeEffect(Unit) {
        if (adaIzinLokasi(ctx)) { izin = true; ditolak = false }
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) { if (!izin) minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    LaunchedEffect(izin, percubaan) {
        if (!izin) return@LaunchedEffect
        gagal = false
        val l = lokasiKasar(ctx)
        if (l == null) gagal = true else titik = Titik(l.latitude, l.longitude, l.altitude)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberSkrolKepala()).padding(start = 16.dp, end = 16.dp, top = ruangAtas() + 16.dp, bottom = ruangBawah()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TajukHalaman(stringResource(R.string.kiblat_tajuk), stringResource(R.string.kiblat_lede))
        val t = titik
        when {
            !izin -> KadRalat(
                stringResource(R.string.kiblat_ditolak),
                stringResource(if (ditolak) R.string.kiblat_buka_tetapan else R.string.kiblat_benarkan),
            ) {
                if (ditolak) mulaAktiviti(ctx, niatButiranApl(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            t == null && gagal -> KadRalat(stringResource(R.string.kiblat_gagal_isi), stringResource(R.string.kiblat_cuba_lagi)) { percubaan++ }
            t == null -> Kad(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.kiblat_mencari), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> Kompas(t, bahasa)
        }
    }
}

/** Warna bahagian Arah Kiblat (hijau, WARNA_SEKSYEN): jubin, cip dan petua. */
private val W_KIBLAT get() = indeksSeksyen("/arah-kiblat")

/** Kad ralat lokasi (web): tajuk paparan, huraian dan butang utama. */
@Composable
private fun KadRalat(isi: String?, butang: String, onKlik: () -> Unit) {
    Kad(Modifier.fillMaxWidth(), padding = 24.dp) {
        Text(stringResource(R.string.kiblat_tidak_dikesan), style = paparan(24.sp, 30.sp))
        if (isi != null) {
            Text(isi, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
        }
        ButangPil(butang, Modifier.padding(top = 16.dp), onClick = onKlik)
    }
}

@Composable
private fun Teks(s: String, besar: Boolean = false, hadap: Boolean = false) = Text(
    s,
    style = if (besar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    // Di atas primaryContainer (menghadap), teks memakai onPrimaryContainer, bukan kelabu.
    color = when {
        besar -> MaterialTheme.colorScheme.onBackground
        hadap -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    },
    textAlign = TextAlign.Center,
)

@Composable
private fun Kompas(t: Titik, bahasa: String) {
    val ctx = LocalContext.current
    val paparan = LocalView.current
    val bearing = remember(t) { bearingKiblat(t.lat, t.lng) }
    val pengurus = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { pengurus.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    var heading by remember { mutableFloatStateOf(Float.NaN) }
    var ketepatan by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    if (sensor != null) {
        // Hanya semasa disambung: sensor berhenti bila aplikasi ke latar.
        LifecycleResumeEffect(t) {
            val deklinasi = GeomagneticField(
                t.lat.toFloat(), t.lng.toFloat(), t.altitud.toFloat(), System.currentTimeMillis(),
            ).declination
            val m = FloatArray(9)
            val m2 = FloatArray(9)
            val o = FloatArray(3)
            val pendengar = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(m, e.values)
                    val (x, y) = when (paparan.display?.rotation) {
                        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                        else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                    }
                    SensorManager.remapCoordinateSystem(m, x, y, m2)
                    SensorManager.getOrientation(m2, o)
                    val baru = (Math.toDegrees(o[0].toDouble()) + deklinasi + 360.0) % 360.0
                    val lama = heading
                    heading = if (lama.isNaN()) baru.toFloat() else lancarkanSudut(lama.toDouble(), baru, 0.15).toFloat()
                }

                override fun onAccuracyChanged(s: Sensor?, accuracy: Int) { ketepatan = accuracy }
            }
            pengurus.registerListener(pendengar, sensor, SensorManager.SENSOR_DELAY_UI)
            onPauseOrDispose { pengurus.unregisterListener(pendengar) }
        }
    }

    val palet = LocalPalet.current
    val ada = sensor != null && !heading.isNaN()
    val beza = if (ada) selisih(bearing, heading.toDouble()) else 180.0
    val hadap = ada && menghadap(beza)
    val darjah = Math.round(bearing).toInt()

    // Kad utama: bearing sebagai fakta halaman, kompas sebagai alat (seperti web).
    Kad(
        Modifier.fillMaxWidth(),
        latar = if (hadap) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        jarak = 12.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CipIkon(Icons.Outlined.Explore, palet.w3, palet.w3Lembut, saiz = 44.dp)
            Text(stringResource(R.string.kiblat_kiblat), style = paparan(24.sp, 24.sp))
            if (hadap) {
                Text(
                    stringResource(R.string.kiblat_menghadap),
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        // Satu baris; mengecil hingga 60% pada skrin sempit atau teks sistem besar (iOS minimumScaleFactor 0.6).
        Text(
            stringResource(R.string.kiblat_darjah, darjah),
            style = angkaPaparan(88.sp).copy(lineHeight = 1.em),
            color = if (hadap) MaterialTheme.colorScheme.primary else palet.w3,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = (88 * 0.6).sp, maxFontSize = 88.sp),
        )
        Text(
            stringResource(R.string.kiblat_dari_utara, namaArah(bearing, bahasa)),
            color = if (hadap) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
            Dail(bearing, if (ada) heading else null, hadap)
        }
        when {
            sensor == null -> Teks(stringResource(R.string.kiblat_tiada_kompas), hadap = hadap)
            !hadap && ketepatan < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> Teks(stringResource(R.string.kiblat_kalibrasi), hadap = hadap)
        }
    }

    // Tiga jubin statistik berwarna.
    // Tiga jubin sama tinggi (iOS fixedSize menegak).
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val arahAnda = if (ada) "${Math.round(((heading % 360) + 360) % 360)}°" else "-"
        val bezaSudut = if (ada) "${Math.round(abs(beza))}°" else "-"
        val kompas = stringResource(
            when {
                sensor == null -> R.string.kiblat_tiada_sensor
                ada -> R.string.kiblat_aktif
                else -> R.string.kiblat_belum_aktif
            },
        )
        Jubin(Modifier.weight(1f), arahAnda, stringResource(R.string.kiblat_arah_anda), W_KIBLAT, angka = true, hadap = hadap)
        Jubin(Modifier.weight(1f), bezaSudut, stringResource(R.string.kiblat_beza_sudut), W_KIBLAT, angka = true, hadap = hadap)
        Jubin(Modifier.weight(1f), kompas, stringResource(R.string.kiblat_kompas), W_KIBLAT, angka = false, hadap = false)
    }

    // Cari masjid berdekatan (web: selepas jubin, sebelum "Cara arah ini dikira"), guna lokasi sedia ada.
    app.marisolat.lagi.CariMasjid(awal = t.lat to t.lng)

    Kad(Modifier.fillMaxWidth()) {
        CipIkon(Icons.Outlined.Public, W_KIBLAT)
        Text(stringResource(R.string.kiblat_cara_dikira), Modifier.padding(top = 16.dp), style = paparan(24.sp, 30.sp))
        Text(stringResource(R.string.kiblat_penerangan), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
    }

    Kad(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.kiblat_nombor_tajuk), style = paparan(18.sp, 24.sp))
        Text(stringResource(R.string.kiblat_nombor_teks, darjah), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
        val petua = stringArrayResource(R.array.kiblat_petua)
        val cip = listOf(Icons.Outlined.ElectricalServices, Icons.Outlined.AllInclusive, Icons.Outlined.Smartphone)
        Column(Modifier.padding(top = 12.dp)) {
            petua.forEachIndexed { i, p ->
                if (i > 0) HorizontalDivider(color = app.marisolat.ui.warnaPembahagi())
                Row(
                    Modifier.padding(top = 16.dp, bottom = if (i == petua.lastIndex) 0.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CipIkon(cip[i % cip.size], W_KIBLAT)
                    Text(p, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
                }
            }
        }
    }

    val amaranPekat = warnaAmaran()
    val amaranLembut = warnaAmaranLembut()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(amaranLembut).padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CipIkon(Icons.Outlined.AccountBalance, amaranPekat, MaterialTheme.colorScheme.surfaceContainer)
        Column {
            Text(stringResource(R.string.kiblat_ragu), style = paparan(18.sp, 24.sp))
            Text(
                stringResource(R.string.kiblat_ragu_teks), Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
            )
        }
    }
}

@Composable
private fun Jubin(modifier: Modifier, nilai: String, label: String, i: Int, angka: Boolean, hadap: Boolean) {
    val p = LocalPalet.current
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(p.lembut[i]).padding(16.dp)) {
        // Paling banyak dua baris, mengecil hingga 80% sebelum dipotong (iOS minimumScaleFactor 0.8).
        val saiz = if (angka) 24.sp else 16.sp
        Text(
            nilai,
            style = if (angka) angkaPaparan(24.sp).copy(lineHeight = 1.em) else MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, lineHeight = 1.375.em),
            color = if (hadap && angka) MaterialTheme.colorScheme.primary else p.w[i],
            maxLines = 2,
            autoSize = TextAutoSize.StepBased(minFontSize = saiz * 0.8f, maxFontSize = saiz),
        )
        Text(label, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Dail kompas (QiblaCard web, kotak 300): cincin dan penanda kiblat berputar mengikut arah
 * telefon; jarum tetap menunjuk ke atas, iaitu arah hadapan telefon.
 */
@Composable
private fun Dail(kiblat: Double, heading: Float?, hadap: Boolean) {
    val kad = MaterialTheme.colorScheme.surfaceContainer
    val sempadan = MaterialTheme.colorScheme.outlineVariant
    val latar = MaterialTheme.colorScheme.onSurface
    val utama = MaterialTheme.colorScheme.primary
    val aksen = MaterialTheme.colorScheme.primaryContainer
    val redup = MaterialTheme.colorScheme.onSurfaceVariant
    val w5 = LocalPalet.current.w5
    val mata = stringArrayResource(R.array.kiblat_mata_angin)
    val ukur = rememberTextMeasurer()
    Canvas(Modifier.size(240.dp)) {
        val s = size.minDimension / 300f
        val c = center
        val r = 118f * s
        fun titik(sudut: Double, jejari: Float) = Offset(
            c.x + (cos(Math.toRadians(sudut - 90)) * jejari).toFloat(),
            c.y + (sin(Math.toRadians(sudut - 90)) * jejari).toFloat(),
        )
        if (hadap) drawCircle(utama.copy(alpha = 0.3f), r + 8 * s, c, style = Stroke(14 * s))
        rotate(-(heading ?: 0f), c) {
            drawCircle(if (hadap) aksen.copy(alpha = 0.6f) else kad, r, c)
            drawCircle(if (hadap) utama else sempadan, r, c, style = Stroke((if (hadap) 2.5f else 1.75f) * s))
            for (i in 0 until 12) {
                val major = i % 3 == 0
                val sudut = i * 30.0
                drawLine(
                    latar.copy(alpha = if (major) 0.55f else 0.3f),
                    titik(sudut, r - (if (major) 14 else 7) * s), titik(sudut, r),
                    strokeWidth = (if (major) 1.5f else 1f) * s, cap = StrokeCap.Round,
                )
            }
            mata.forEachIndexed { i, m ->
                val hasil = ukur.measure(m, TextStyle(fontSize = (11 * s / density / fontScale).sp, fontWeight = FontWeight.SemiBold, color = redup))
                val p = titik(i * 90.0, r - 30 * s)
                drawText(hasil, topLeft = Offset(p.x - hasil.size.width / 2f, p.y - hasil.size.height / 2f))
            }
            val tanda = Path().apply {
                val a = titik(kiblat, r - 8 * s); val b = titik(kiblat - 5, r - 26 * s); val d = titik(kiblat + 5, r - 26 * s)
                moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); close()
            }
            drawPath(tanda, if (hadap) utama else w5)
        }
        drawLine(latar.copy(alpha = 0.8f), Offset(c.x, c.y - 10 * s), Offset(c.x, c.y - (118 - 28) * s), strokeWidth = 2 * s, cap = StrokeCap.Round)
        val jarum = Path().apply {
            moveTo(c.x, c.y - (118 - 12) * s); lineTo(c.x - 6 * s, c.y - (118 - 30) * s); lineTo(c.x + 6 * s, c.y - (118 - 30) * s); close()
        }
        drawPath(jarum, latar.copy(alpha = 0.8f))
        drawLine(latar.copy(alpha = 0.35f), Offset(c.x, c.y + 10 * s), Offset(c.x, c.y + (118 - 52) * s), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawCircle(kad, 5 * s, c)
        drawCircle(sempadan, 5 * s, c, style = Stroke(1.5f * s))
    }
}
