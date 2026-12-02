package app.marisolat.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant

/** Kemas kini widget skrin utama dan jadualkan satu penggera untuk kemas kini seterusnya. */
object KemasWidget {
    const val ID_PENGGERA = 999_990
    const val TINDAKAN = "app.marisolat.KEMAS_WIDGET"

    /** Murah dan selamat dipanggil berulang kali; tidak pernah melempar. */
    suspend fun kemas(ctx: Context) {
        val app = ctx.applicationContext
        try {
            val ada = GlanceAppWidgetManager(app).getGlanceIds(WidgetWaktu::class.java).isNotEmpty()
            if (!ada) {
                batal(app)
                return
            }
            WidgetWaktu().updateAll(app)
            val kini = Instant.now()
            val isi = muatIsi(app, kini).second
            if (isi == null) batal(app) else jadual(app, masaKemasSeterusnya(kini, isi.masa))
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("KemasWidget", "Kemas widget gagal", e)
        }
    }

    private fun pi(ctx: Context) = PendingIntent.getBroadcast(
        ctx, ID_PENGGERA,
        Intent(ctx, PenerimaKemasWidget::class.java).setAction(TINDAKAN),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun batal(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pi(ctx))
    }

    private fun jadual(ctx: Context, bila: Instant) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val p = pi(ctx)
        val tepat = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (tepat) am.setExactAndAllowWhileIdle(AlarmManager.RTC, bila.toEpochMilli(), p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC, bila.toEpochMilli(), p)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, bila.toEpochMilli(), p)
        }
    }
}

/** Penggera kemas widget; kemudian kemas dan jadualkan semula. */
class PenerimaKemasWidget : BroadcastReceiver() {
    private companion object {
        val skop = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != KemasWidget.TINDAKAN) return
        val selesai = goAsync()
        skop.launch {
            try {
                KemasWidget.kemas(context)
            } finally {
                selesai.finish()
            }
        }
    }
}
