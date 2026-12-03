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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val KECIL = DpSize(110.dp, 40.dp)
private val SEDERHANA = DpSize(250.dp, 110.dp)

/** Keadaan yang dilukis widget. [isi] null bermakna tiada zon atau tiada data. */
private data class Keadaan(val bahasa: String, val isi: IsiWidget?, val kini: Instant, val aksen: String, val gelap: Boolean?)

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
    override val sizeMode = SizeMode.Responsive(setOf(KECIL, SEDERHANA))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val kini = Instant.now()
        val (t, isi) = muatSemua(context, kini)
        val bahasa = t.bahasa
        // Konteks dengan bahasa pilihan pengguna, bukan bahasa peranti.
        val tempatan = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(bahasa)) }
        val ctx = context.createConfigurationContext(tempatan)
        provideContent {
            GlanceTheme { Kandungan(ctx, Keadaan(bahasa, isi, kini, t.aksen, t.gelap)) }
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
    private val siang = warnaWidget(aksen, gelap ?: false)
    private val malam = warnaWidget(aksen, gelap ?: true)
    fun dari(f: (WarnaWidget) -> Color): androidx.glance.unit.ColorProvider = ColorProvider(day = f(siang), night = f(malam))
}

@Composable
private fun Kandungan(ctx: Context, k: Keadaan) {
    val besar = LocalSize.current.height >= SEDERHANA.height
    val w = Warna(k.aksen, k.gelap)
    Box(
        GlanceModifier.fillMaxSize().background(w.dari { it.kad }).cornerRadius(24.dp)
            .padding(if (besar) 12.dp else 10.dp).clickable(actionStartActivity(ComponentName(ctx, MainActivity::class.java))),
        contentAlignment = Alignment.CenterStart,
    ) {
        val isi = k.isi
        if (isi == null) {
            Text(
                ctx.getString(R.string.widget_pilih_zon),
                style = TextStyle(color = w.dari { it.teks }, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        } else {
            val i = indeksWaktu(isi.waktu)
            val baki = teksBaki(Duration.between(k.kini, isi.masa), ctx.getString(R.string.unit_jam)) { ctx.getString(R.string.widget_dalam, it) }
            Column(GlanceModifier.fillMaxWidth()) {
                // Tajuk seperti kad langit: "Zohor dalam 1j 5m", nama dalam warna waktunya.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        nama(ctx, isi.waktu),
                        style = TextStyle(color = w.dari { it.palet.w[i] }, fontSize = if (besar) 14.sp else 13.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        " $baki",
                        style = TextStyle(color = w.dari { it.redup }, fontSize = if (besar) 14.sp else 12.sp),
                        maxLines = 1,
                    )
                }
                Text(
                    jam(isi.masa),
                    style = TextStyle(color = w.dari { it.teks }, fontSize = if (besar) 26.sp else 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (besar) {
                    Spacer(GlanceModifier.height(8.dp))
                    // Waktu fardu pertama pada atau selepas waktu seterusnya, disorot seperti grid Hari ini.
                    val disorot = (isi.hariIni.firstOrNull { !it.second.isBefore(isi.masa) } ?: isi.hariIni.first()).first
                    Row(GlanceModifier.fillMaxWidth()) {
                        isi.hariIni.forEach { (wk, m) ->
                            val aktif = wk == disorot
                            val iw = indeksWaktu(wk)
                            Column(
                                GlanceModifier.defaultWeight().cornerRadius(16.dp)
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
                                Text(
                                    jam(m).removeSuffix(" AM").removeSuffix(" PM"),
                                    style = TextStyle(
                                        color = if (aktif) w.dari { it.palet.w[iw] } else w.dari { it.teks },
                                        fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
