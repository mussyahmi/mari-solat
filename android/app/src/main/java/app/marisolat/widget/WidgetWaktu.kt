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
import androidx.glance.unit.ColorProvider
import app.marisolat.MainActivity
import app.marisolat.MariSolatApp
import app.marisolat.R
import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import app.marisolat.ui.tema.oklch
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
private data class Keadaan(val bahasa: String, val isi: IsiWidget?, val kini: Instant)

/** Isi widget daripada tetapan dan simpanan waktu; null jika tiada zon atau data. */
internal suspend fun muatIsi(ctx: Context, kini: Instant): Pair<String, IsiWidget?> = withContext(Dispatchers.IO) {
    val c = (ctx.applicationContext as MariSolatApp).container
    val t = c.tetapan.aliran.first()
    val zon = t.zon ?: return@withContext t.bahasa to null
    val tarikh = kini.atZone(MYT).toLocalDate()
    val hari = c.storWaktu.hari(zon, tarikh) ?: return@withContext t.bahasa to null
    t.bahasa to isiWidget(hari, c.storWaktu.hari(zon, tarikh.plusDays(1)), kini)
}

class WidgetWaktu : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(KECIL, SEDERHANA))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val kini = Instant.now()
        val (bahasa, isi) = muatIsi(context, kini)
        // Konteks dengan bahasa pilihan pengguna, bukan bahasa peranti.
        val tempatan = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(bahasa)) }
        val ctx = context.createConfigurationContext(tempatan)
        provideContent {
            GlanceTheme { Kandungan(ctx, Keadaan(bahasa, isi, kini)) }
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

private val UNGU = oklch(0.50, 0.15, 295.0)
private val UNGU_LEMBUT = oklch(0.94, 0.04, 295.0)
private val TEKS = oklch(0.205, 0.03, 295.0)
private val TEKS_REDUP = oklch(0.50, 0.03, 295.0)

private fun nama(ctx: Context, w: Waktu) = ctx.getString(
    when (w) {
        Waktu.IMSAK -> R.string.waktu_imsak; Waktu.SUBUH -> R.string.waktu_subuh
        Waktu.SYURUK -> R.string.waktu_syuruk; Waktu.DHUHA -> R.string.waktu_dhuha
        Waktu.ZOHOR -> R.string.waktu_zohor; Waktu.ASAR -> R.string.waktu_asar
        Waktu.MAGHRIB -> R.string.waktu_maghrib; Waktu.ISYAK -> R.string.waktu_isyak
    },
)

private val JAM = DateTimeFormatter.ofPattern("HH:mm")
private fun jam(i: Instant) = JAM.format(i.atZone(MYT))

@Composable
private fun Kandungan(ctx: Context, k: Keadaan) {
    val besar = LocalSize.current.height >= SEDERHANA.height
    Box(
        GlanceModifier.fillMaxSize().background(ColorProvider(Color.White)).cornerRadius(24.dp)
            .padding(if (besar) 12.dp else 8.dp).clickable(actionStartActivity(ComponentName(ctx, MainActivity::class.java))),
        contentAlignment = Alignment.CenterStart,
    ) {
        val isi = k.isi
        if (isi == null) {
            Text(
                ctx.getString(R.string.widget_pilih_zon),
                style = TextStyle(color = ColorProvider(TEKS), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        } else {
            Column(GlanceModifier.fillMaxWidth()) {
                if (besar) {
                    Text(
                        ctx.getString(R.string.widget_seterusnya) + " " + nama(ctx, isi.waktu),
                        style = TextStyle(color = ColorProvider(UNGU), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                    Text(
                        jam(isi.masa),
                        style = TextStyle(color = ColorProvider(TEKS), fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    )
                } else {
                    Text(
                        nama(ctx, isi.waktu) + " " + jam(isi.masa),
                        style = TextStyle(color = ColorProvider(TEKS), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Text(
                    teksBaki(Duration.between(k.kini, isi.masa), k.bahasa),
                    style = TextStyle(color = ColorProvider(TEKS_REDUP), fontSize = 12.sp),
                    maxLines = 1,
                )
                if (besar) {
                    Spacer(GlanceModifier.height(8.dp))
                    // Waktu fardu pertama pada atau selepas waktu seterusnya (Imsak, Syuruk, Dhuha menunjuk ke fardu terdekat).
                    val disorot = (isi.hariIni.firstOrNull { !it.second.isBefore(isi.masa) } ?: isi.hariIni.first()).first
                    Row(GlanceModifier.fillMaxWidth()) {
                        isi.hariIni.forEach { (w, m) ->
                            val aktif = w == disorot
                            Column(
                                GlanceModifier.defaultWeight().cornerRadius(14.dp)
                                    .background(ColorProvider(if (aktif) UNGU else UNGU_LEMBUT)).padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val warna = if (aktif) Color.White else TEKS
                                Text(nama(ctx, w), style = TextStyle(color = ColorProvider(warna), fontSize = 11.sp), maxLines = 1)
                                Text(
                                    jam(m),
                                    style = TextStyle(color = ColorProvider(warna), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
