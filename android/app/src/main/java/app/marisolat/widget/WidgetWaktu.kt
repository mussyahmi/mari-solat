package app.marisolat.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import android.content.ComponentName
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.marisolat.MainActivity
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.ui.tema.WarnaWidget
import app.marisolat.ui.tema.indeksWaktu
import app.marisolat.ui.tema.warnaWidget
import androidx.glance.color.ColorProvider
import androidx.glance.layout.size
import androidx.glance.layout.width
import android.content.res.ColorStateList
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.text.TextAlign
import androidx.glance.ColorFilter
import androidx.glance.Image
import androidx.glance.ImageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val KECIL = DpSize(110.dp, 40.dp)
private val KECIL_TINGGI = DpSize(110.dp, 90.dp)
private val SEDERHANA = DpSize(250.dp, 110.dp)

/** Keadaan yang dilukis widget. [isi] null bermakna tiada zon atau tiada data. */
private data class Keadaan(val bahasa: String, val isi: IsiWidget?, val kini: Instant, val aksen: String, val gelap: Boolean?, val namaZon: String?)

/** Isi widget daripada tetapan dan simpanan waktu; null jika tiada zon atau data. */
internal suspend fun muatIsi(ctx: Context, kini: Instant): Pair<String, IsiWidget?> = muatSemua(ctx, kini).let { it.first.bahasa to it.second }

private suspend fun muatSemua(ctx: Context, kini: Instant): Pair<app.marisolat.tetapan.Tetapan, IsiWidget?> = withContext(Dispatchers.IO) {
    val c = (ctx.applicationContext as MariSolatApp).container
    val t = c.tetapan.aliran.first()
    val zon = t.zon ?: return@withContext t to null
    val tarikh = kini.atZone(MYT).toLocalDate()
    val hari = c.storWaktu.hari(zon, tarikh) ?: return@withContext t to null
    t to isiWidget(hari, c.storWaktu.hari(zon, tarikh.plusDays(1)), kini)
}

class WidgetWaktu : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(KECIL, KECIL_TINGGI, SEDERHANA))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val kini = Instant.now()
        val (t, isi) = muatSemua(context, kini)
        val bahasa = t.bahasa
        // Konteks dengan bahasa pilihan pengguna, bukan bahasa peranti.
        val tempatan = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(bahasa)) }
        val ctx = context.createConfigurationContext(tempatan)
        provideContent {
            GlanceTheme { Kandungan(ctx, Keadaan(bahasa, isi, kini, t.aksen, t.gelap, t.namaZon)) }
        }
    }
}

class KerjaKemasWidget(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        KemasWidget.kemas(applicationContext)
        return Result.success()
    }
}

class PenerimaWidgetWaktu : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetWaktu()

    private fun kemas(context: Context) {
        // Glance sudah memakai goAsync() sendiri; guna WorkManager, bukan goAsync kedua.
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "kemas_widget", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<KerjaKemasWidget>().build(),
        )
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        kemas(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        kemas(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        KemasWidget.batal(context.applicationContext)
    }
}

private fun nama(ctx: Context, w: Waktu) = ctx.getString(
    when (w) {
        Waktu.IMSAK -> R.string.waktu_imsak; Waktu.SUBUH -> R.string.waktu_subuh
        Waktu.SYURUK -> R.string.waktu_syuruk; Waktu.DHUHA -> R.string.waktu_dhuha
        Waktu.ZOHOR -> R.string.waktu_zohor; Waktu.ASAR -> R.string.waktu_asar
        Waktu.MAGHRIB -> R.string.waktu_maghrib; Waktu.ISYAK -> R.string.waktu_isyak
    },
)

/** "1:06 PM" dalam MYT, sama dengan skrin Hari ini dan web. */
private val JAM = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private fun jam(i: Instant) = JAM.format(i.atZone(MYT))

/**
 * Warna mengikut tema aplikasi (aksen, cerah/gelap). Bila mod ikut sistem, Glance memilih
 * warna siang atau malam sendiri.
 */
private class Warna(aksen: String, gelap: Boolean?) {
    val siang = warnaWidget(aksen, gelap ?: false)
    val malam = warnaWidget(aksen, gelap ?: true)
    fun dari(f: (WarnaWidget) -> Color): androidx.glance.unit.ColorProvider = ColorProvider(day = f(siang), night = f(malam))
}

/**
 * Susun atur sama dengan widget iOS (iOS rujukan): cip waktu berwarna di atas, masa besar,
 * baki masa dan baris lokasi. Sederhana menambah baki di kanan cip, lokasi di kanan masa,
 * dan lima waktu fardu di bawah. Widget satu baris (terlalu rendah) kekal ringkas.
 */
@Composable
private fun Kandungan(ctx: Context, k: Keadaan) {
    val tinggi = LocalSize.current.height
    val besar = tinggi >= SEDERHANA.height
    val rendah = tinggi < KECIL_TINGGI.height
    val w = Warna(k.aksen, k.gelap)
    Box(
        GlanceModifier.fillMaxSize().background(w.dari { it.kad }).cornerRadius(24.dp)
            .padding(if (rendah) 10.dp else 16.dp).clickable(actionStartActivity(ComponentName(ctx, MainActivity::class.java))),
        contentAlignment = if (rendah) Alignment.CenterStart else Alignment.TopStart,
    ) {
        val isi = k.isi
        if (isi == null) {
            Text(
                ctx.getString(R.string.widget_pilih_zon),
                style = TextStyle(color = w.dari { it.teks }, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            )
        } else {
            when {
                rendah -> Rendah(ctx, isi, w)
                besar -> Sederhana(ctx, k, isi, w)
                else -> Kecil(ctx, k, isi, w)
            }
        }
    }
}

@Composable
private fun Cip(ctx: Context, wk: Waktu, w: Warna) {
    val i = indeksWaktu(wk)
    Row(
        GlanceModifier.cornerRadius(14.dp).background(w.dari { it.palet.lembut[i] }).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(w.dari { it.palet.w[i] })) {}
        Spacer(GlanceModifier.width(5.dp))
        Text(nama(ctx, wk), style = TextStyle(color = w.dari { it.palet.w[i] }, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

/**
 * "dalam 47:57" yang berdetik sendiri (Chronometer kira detik), sama dengan pemasa widget iOS.
 * Widget dikemas semula pada sempadan waktu, jadi ia tidak sempat lepas sifar.
 */
@Composable
private fun TeksBaki(ctx: Context, isi: IsiWidget, w: Warna, saiz: Float = 13f) {
    val rv = RemoteViews(ctx.packageName, R.layout.widget_baki)
    val asas = SystemClock.elapsedRealtime() + Duration.between(Instant.now(), isi.masa).toMillis()
    rv.setChronometer(R.id.baki, asas, ctx.getString(R.string.widget_dalam, "%s"), true)
    rv.setChronometerCountDown(R.id.baki, true)
    rv.setTextViewTextSize(R.id.baki, TypedValue.COMPLEX_UNIT_SP, saiz)
    if (Build.VERSION.SDK_INT >= 31) {
        rv.setColorStateList(
            R.id.baki, "setTextColor",
            ColorStateList.valueOf(w.siang.redup.toArgb()), ColorStateList.valueOf(w.malam.redup.toArgb()),
        )
    } else {
        val malam = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        rv.setTextColor(R.id.baki, (if (malam) w.malam else w.siang).redup.toArgb())
    }
    // Tanpa tinggi tetap, RemoteViews mengisi baki ruang Column dan menolak baris lokasi keluar.
    AndroidRemoteViews(rv, GlanceModifier.height((saiz + 6).dp))
}

@Composable
private fun MasaBesar(isi: IsiWidget, w: Warna) =
    Text(jam(isi.masa), style = TextStyle(color = w.dari { it.teks }, fontSize = 30.sp, fontWeight = FontWeight.Bold), maxLines = 1)

/** Widget satu baris: tiada ruang untuk cip; nama + baki, kemudian masa. */
@Composable
private fun Rendah(ctx: Context, isi: IsiWidget, w: Warna) {
    val i = indeksWaktu(isi.waktu)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(nama(ctx, isi.waktu), style = TextStyle(color = w.dari { it.palet.w[i] }, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.width(4.dp))
            TeksBaki(ctx, isi, w, 12f)
        }
        Text(jam(isi.masa), style = TextStyle(color = w.dari { it.teks }, fontSize = 18.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun Kecil(ctx: Context, k: Keadaan, isi: IsiWidget, w: Warna) {
    Column(GlanceModifier.fillMaxSize()) {
        Cip(ctx, isi.waktu, w)
        Spacer(GlanceModifier.defaultWeight())
        MasaBesar(isi, w)
        TeksBaki(ctx, isi, w)
        Spacer(GlanceModifier.height(2.dp))
        Lokasi(k.namaZon, w)
    }
}

@Composable
private fun Sederhana(ctx: Context, k: Keadaan, isi: IsiWidget, w: Warna) {
    Column(GlanceModifier.fillMaxSize()) {
        // Bertindih, bukan Row dengan berat: dalam Row Glance, latar cip meregang sepenuh baris.
        Box(GlanceModifier.fillMaxWidth()) {
            Cip(ctx, isi.waktu, w)
            Box(GlanceModifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.CenterEnd) { TeksBaki(ctx, isi, w) }
        }
        Spacer(GlanceModifier.height(4.dp))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MasaBesar(isi, w)
            Spacer(GlanceModifier.width(8.dp))
            Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.CenterEnd) { Lokasi(k.namaZon, w) }
        }
        Spacer(GlanceModifier.defaultWeight())
        // Waktu fardu pertama pada atau selepas waktu seterusnya, disorot seperti grid Hari ini.
        val disorot = (isi.hariIni.firstOrNull { !it.second.isBefore(isi.masa) } ?: isi.hariIni.first()).first
        Row(GlanceModifier.fillMaxWidth()) {
            isi.hariIni.forEachIndexed { n, (wk, m) ->
                if (n > 0) Spacer(GlanceModifier.width(4.dp))
                val aktif = wk == disorot
                val iw = indeksWaktu(wk)
                Column(
                    GlanceModifier.defaultWeight().cornerRadius(14.dp)
                        .background(if (aktif) w.dari { it.palet.lembut[iw] } else w.dari { it.kad })
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(GlanceModifier.size(6.dp).cornerRadius(3.dp).background(w.dari { it.palet.w[iw] })) {}
                        Spacer(GlanceModifier.width(3.dp))
                        Text(
                            nama(ctx, wk),
                            style = TextStyle(
                                color = if (aktif) w.dari { it.palet.w[iw] } else w.dari { it.redup },
                                fontSize = 11.sp, fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        jam(m).removeSuffix(" AM").removeSuffix(" PM"),
                        style = TextStyle(
                            color = if (aktif) w.dari { it.palet.w[iw] } else w.dari { it.teks },
                            fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Baris lokasi: pin + nama zon (daerah), redup, satu baris dipotong "…". Tiada apa jika tiada zon. */
@Composable
private fun Lokasi(namaZon: String?, w: Warna) {
    if (namaZon.isNullOrBlank()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            ImageProvider(R.drawable.ic_lokasi), contentDescription = null,
            modifier = GlanceModifier.size(11.dp), colorFilter = ColorFilter.tint(w.dari { it.redup }),
        )
        Spacer(GlanceModifier.width(3.dp))
        Text(namaZon, style = TextStyle(color = w.dari { it.redup }, fontSize = 11.sp, fontWeight = FontWeight.Medium), maxLines = 1)
    }
}
