package app.marisolat.kiblat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        val t = titik
        when {
            !izin -> {
                Teks(stringResource(R.string.kiblat_perlu_lokasi), besar = true)
                Teks(stringResource(R.string.kiblat_perlu_lokasi_nota))
                Button(onClick = {
                    if (ditolak) {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } else {
                        minta.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }) {
                    Text(stringResource(if (ditolak) R.string.kiblat_buka_tetapan else R.string.kiblat_benarkan))
                }
            }
            t == null && gagal -> {
                Teks(stringResource(R.string.kiblat_gagal), besar = true)
                Button(onClick = { percubaan++ }) { Text(stringResource(R.string.kiblat_cuba_lagi)) }
            }
            t == null -> Teks(stringResource(R.string.kiblat_mencari))
            else -> Kompas(t, bahasa)
        }
    }
}

@Composable
private fun Teks(s: String, besar: Boolean = false) = Text(
    s,
    style = if (besar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    color = if (besar) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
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
        DisposableEffect(t) {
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
            onDispose { pengurus.unregisterListener(pendengar) }
        }
    }

    val palet = LocalPalet.current
    val ada = sensor != null && !heading.isNaN()
    val beza = if (ada) selisih(bearing, heading.toDouble()) else 180.0
    val hadap = ada && menghadap(beza)
    val warnaJarum = if (hadap) palet.w3 else MaterialTheme.colorScheme.primary
    val warnaCincin = MaterialTheme.colorScheme.outlineVariant
    val warnaTanda = MaterialTheme.colorScheme.onSurfaceVariant

    Text(
        stringResource(R.string.kiblat_darjah, Math.round(bearing).toInt()),
        style = MaterialTheme.typography.displayMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Teks(namaArah(bearing, bahasa), besar = true)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(20.dp)) {
            val c = center
            val r = size.minDimension / 2
            drawCircle(warnaCincin, radius = r, style = Stroke(width = 6.dp.toPx()))
            // Cincin berputar mengikut arah telefon; jarum ke arah kiblat pada cincin itu.
            val putar = if (ada) -heading else 0f
            rotate(putar, c) {
                for (i in 0 until 36) {
                    val sudut = Math.toRadians(i * 10.0)
                    val panjang = if (i % 9 == 0) 16.dp.toPx() else 8.dp.toPx()
                    val d = Offset(sin(sudut).toFloat(), -cos(sudut).toFloat())
                    drawLine(
                        warnaTanda, c + d * (r - panjang - 3.dp.toPx()), c + d * (r - 3.dp.toPx()),
                        strokeWidth = if (i % 9 == 0) 3.dp.toPx() else 1.5.dp.toPx(), cap = StrokeCap.Round,
                    )
                }
                drawCircle(palet.w4, radius = 6.dp.toPx(), center = c + Offset(0f, -(r - 34.dp.toPx())))
                rotate(bearing.toFloat(), c) {
                    drawLine(
                        warnaJarum, c, c + Offset(0f, -(r - 30.dp.toPx())),
                        strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round,
                    )
                    drawCircle(warnaJarum, radius = 14.dp.toPx(), center = c + Offset(0f, -(r - 30.dp.toPx())))
                }
            }
            drawCircle(warnaJarum, radius = 8.dp.toPx(), center = c)
            // Penanda arah hadapan telefon.
            drawLine(
                warnaTanda, Offset(c.x, 0f), Offset(c.x, 14.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round,
            )
        }
    }
    when {
        sensor == null -> Teks(stringResource(R.string.kiblat_tiada_kompas))
        hadap -> Text(
            stringResource(R.string.kiblat_menghadap),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palet.w3,
        )
        ketepatan < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> Teks(stringResource(R.string.kiblat_kalibrasi))
    }
}
