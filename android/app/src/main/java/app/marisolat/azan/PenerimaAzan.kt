package app.marisolat.azan

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import app.marisolat.MariSolatApp
import app.marisolat.solat.Waktu
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant

/** Menerima penggera azan (dan butang Berhenti) daripada AlarmManager / pemberitahuan. */
class PenerimaAzan : BroadcastReceiver() {
    companion object {
        const val TINDAKAN_AZAN = "app.marisolat.AZAN"
        const val TINDAKAN_BERHENTI = "app.marisolat.AZAN_BERHENTI"
        const val EKSTRA_ID = "id"
        const val EKSTRA_WAKTU = "waktu"
        const val EKSTRA_MASA = "masa"
        const val EKSTRA_AKHIR = "peringatan_akhir"
        const val EKSTRA_UJI = "uji"
        const val EKSTRA_BAHASA = "bahasa"
        const val EKSTRA_HINGGA = "hingga"
        const val EKSTRA_ZON = "zon"
        private const val TAG = "PenerimaAzan"
        private val skop = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        when (intent.action) {
            TINDAKAN_BERHENTI -> {
                val id = intent.getIntExtra(EKSTRA_ID, 0)
                // Berhenti/leret pada pemberitahuan lama tidak menghentikan azan lain yang sedang dimainkan.
                if (KhidmatAzan.idDimainkan == id) ctx.stopService(Intent(ctx, KhidmatAzan::class.java))
                ctx.getSystemService(NotificationManager::class.java).cancel(id)
            }
            TINDAKAN_AZAN -> {
                val selesai = goAsync()
                skop.launch {
                    try {
                        azan(ctx, intent)
                    } catch (e: Exception) {
                        Log.e(TAG, "Azan gagal", e)
                    } finally {
                        selesai.finish()
                    }
                }
            }
        }
    }

    private suspend fun azan(ctx: Context, intent: Intent) {
        // Sebelum dibuka kunci selepas but, storan biasa tidak boleh dibaca: guna salinan pelan DP.
        val t = if (penggunaTerbuka(ctx)) {
            (ctx as MariSolatApp).container.tetapan.aliran.first()
        } else {
            StorPelanDP.baca(ctx)?.tetapan() ?: return
        }
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val uji = intent.getBooleanExtra(EKSTRA_UJI, false)
        NotifAzan.cipta(ctx)

        if (intent.getBooleanExtra(EKSTRA_AKHIR, false)) {
            if (t.azanAktif) nm.notify(ID_PERINGATAN_AKHIR, NotifAzan.peringatanAkhir(ctx, t.bahasa))
            return
        }

        val id = intent.getIntExtra(EKSTRA_ID, 0)
        val w = intent.getStringExtra(EKSTRA_WAKTU)?.let { n -> Waktu.entries.firstOrNull { it.name == n } } ?: return
        if (!uji) {
            // Pertahanan: tetapan mungkin berubah selepas penggera dijadualkan.
            if (!t.azanAktif || w !in t.azanWaktu) return
        }
        val masa = Instant.ofEpochMilli(intent.getLongExtra(EKSTRA_MASA, System.currentTimeMillis()))
        val hingga = if (intent.hasExtra(EKSTRA_HINGGA)) {
            Instant.ofEpochMilli(intent.getLongExtra(EKSTRA_HINGGA, 0L))
        } else {
            masa.plus(HAD_BASI_LALAI)
        }
        val keputusan = keputusanAzan(masa, hingga, Instant.now())
        if (keputusan == KeputusanAzan.ABAI) return

        // Pemberitahuan senyap dahulu, supaya ia tetap muncul walaupun khidmat gagal bermula.
        nm.notify(id, NotifAzan.azan(ctx, id, w, t.bahasa, masa, t.namaZon))
        if (keputusan == KeputusanAzan.SENYAP) return
        // Tanpa pemberitahuan yang kelihatan, tiada butang Berhenti: jangan bunyikan azan langsung.
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled() ||
            nm.getNotificationChannel(NotifAzan.saluran(w))?.importance == NotificationManager.IMPORTANCE_NONE
        ) return
        try {
            ctx.startForegroundService(
                Intent(ctx, KhidmatAzan::class.java)
                    .putExtra(EKSTRA_ID, id)
                    .putExtra(EKSTRA_WAKTU, w.name)
                    .putExtra(EKSTRA_BAHASA, t.bahasa)
                    .putExtra(EKSTRA_MASA, masa.toEpochMilli())
                    .putExtra(EKSTRA_ZON, t.namaZon),
            )
        } catch (e: Exception) {
            // Cth. ForegroundServiceStartNotAllowedException bila penggera tidak tepat (tiada izin).
            Log.w(TAG, "Khidmat azan tidak dapat dimulakan; guna saluran bunyi sandaran", e)
            // Hantar semula id yang sama pada saluran yang membawa bunyi azan; sistem memainkannya.
            // Hanya bila mod dering/Jangan Ganggu memang membenarkan bunyi.
            if (NotifAzan.bolehBunyi(ctx)) nm.notify(id, NotifAzan.azan(ctx, id, w, t.bahasa, masa, t.namaZon, bunyi = true))
        }
    }
}
