package app.marisolat.azan

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import app.marisolat.solat.Waktu

/**
 * Memainkan azan penuh sebagai khidmat latar depan (mediaPlayback). Pemberitahuannya ialah
 * pemberitahuan azan itu sendiri (id sama), jadi pengguna nampak satu sahaja, dengan Berhenti.
 * Bunyi hanya dalam mod dering biasa tanpa Jangan Ganggu; selainnya berhenti serta-merta.
 */
class KhidmatAzan : Service() {
    private var pemain: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra(PenerimaAzan.EKSTRA_ID, 0) ?: 0
        val w = intent?.getStringExtra(PenerimaAzan.EKSTRA_WAKTU)
            ?.let { n -> Waktu.entries.firstOrNull { it.name == n } } ?: Waktu.ZOHOR
        val bahasa = intent?.getStringExtra(PenerimaAzan.EKSTRA_BAHASA) ?: "ms"

        NotifAzan.cipta(this)
        ServiceCompat.startForeground(
            this, id, NotifAzan.azan(this, id, w, bahasa),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )

        if (intent == null || !bolehBunyi()) {
            selesai()
            return START_NOT_STICKY
        }

        lepas()
        pemain = try {
            MediaPlayer.create(
                this, NotifAzan.bunyi(w),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                getSystemService(AudioManager::class.java).generateAudioSessionId(),
            )
        } catch (e: Exception) {
            Log.e("KhidmatAzan", "MediaPlayer gagal", e)
            null
        }
        val p = pemain
        if (p == null) {
            selesai()
            return START_NOT_STICKY
        }
        p.setOnCompletionListener { selesai() }
        p.setOnErrorListener { _, _, _ -> selesai(); true }
        p.start()
        return START_NOT_STICKY
    }

    private fun bolehBunyi(): Boolean {
        val audio = getSystemService(AudioManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        return audio.ringerMode == AudioManager.RINGER_MODE_NORMAL &&
            nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
    }

    /** Tamat (habis main atau tidak dibenarkan berbunyi): pemberitahuan azan kekal. */
    private fun selesai() {
        lepas()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun lepas() {
        pemain?.run {
            setOnCompletionListener(null)
            setOnErrorListener(null)
            runCatching { if (isPlaying) stop() }
            release()
        }
        pemain = null
    }

    override fun onDestroy() {
        lepas()
        super.onDestroy()
    }
}
