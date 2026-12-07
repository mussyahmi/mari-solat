package app.marisolat.azan

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.marisolat.MariSolatApp
import app.marisolat.lokasi.KerjaLokasi
import app.marisolat.lokasi.adaIzinLokasiLatar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Jadual semula azan selepas but, perubahan jam/zon masa, kemas kini aplikasi atau izin penggera tepat. */
class PenerimaSistem : BroadcastReceiver() {
    private companion object {
        val TINDAKAN = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        val skop = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in TINDAKAN) return
        val app = context.applicationContext as MariSolatApp
        // Proses mungkin bermula semasa but langsung (sebelum dibuka kunci); mulakan yang tertangguh.
        app.mulaBiasa()
        val selesai = goAsync()
        skop.launch {
            try {
                app.container.penjadual.jadualSemula()
                // Selepas but: telefon mungkin sudah dibawa ke zon lain semasa ia mati.
                if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
                    app.container.tetapan.aliran.first().ikutLokasi && adaIzinLokasiLatar(app)
                ) KerjaLokasi.sekali(app)
            } catch (e: Exception) {
                Log.e("PenerimaSistem", "Jadual semula gagal", e)
            } finally {
                selesai.finish()
            }
        }
    }
}
