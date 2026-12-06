package app.marisolat.azan

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import app.marisolat.solat.Waktu
import java.time.Instant

/**
 * Memainkan azan penuh sebagai khidmat latar depan (mediaPlayback). Pemberitahuannya ialah
 * pemberitahuan azan itu sendiri (id sama), jadi pengguna nampak satu sahaja, dengan Berhenti.
 * Bunyi hanya dalam mod dering biasa tanpa Jangan Ganggu; selainnya berhenti serta-merta.
 */
class KhidmatAzan : Service() {
    companion object {
        /** Id pemberitahuan azan yang sedang dimainkan; Berhenti dengan id lain diabaikan. */
        @Volatile
        var idDimainkan: Int? = null
            private set
    }

    private var pemain: MediaPlayer? = null
    private var fokus: AudioFocusRequest? = null
    private val atribut: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra(PenerimaAzan.EKSTRA_ID, 0) ?: 0
        val w = intent?.getStringExtra(PenerimaAzan.EKSTRA_WAKTU)
            ?.let { n -> Waktu.entries.firstOrNull { it.name == n } } ?: Waktu.ZOHOR
        val bahasa = intent?.getStringExtra(PenerimaAzan.EKSTRA_BAHASA) ?: "ms"
        val masa = intent?.takeIf { it.hasExtra(PenerimaAzan.EKSTRA_MASA) }
            ?.let { Instant.ofEpochMilli(it.getLongExtra(PenerimaAzan.EKSTRA_MASA, 0L)) }
        val zon = intent?.getStringExtra(PenerimaAzan.EKSTRA_ZON)

        NotifAzan.cipta(this)
        ServiceCompat.startForeground(
            this, id, NotifAzan.azan(this, id, w, bahasa, masa, zon),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )

        if (intent == null || !NotifAzan.bolehBunyi(this)) {
            selesai()
            return START_NOT_STICKY
        }

        lepas()
        idDimainkan = id
        // Fokus audio sementara: muzik/podcast lain berhenti seketika. Azan tetap dimainkan walaupun
        // permintaan ditolak: Android 15+ menolak fokus untuk khidmat yang dimulakan dari latar
        // (penggera), dan azan yang senyap kerana itu lebih buruk daripada bertindih dengan muzik.
        mintaFokus()
        pemain = try {
            MediaPlayer.create(
                this, NotifAzan.bunyi(w), atribut,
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

    /** Tamat (habis main atau tidak dibenarkan berbunyi): pemberitahuan azan kekal. */
    private fun selesai() {
        lepas()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun mintaFokus() {
        val am = getSystemService(AudioManager::class.java)
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(atribut)
            .setOnAudioFocusChangeListener { perubahan ->
                when (perubahan) {
                    // Hilang fokus (panggilan, aplikasi lain main): hentikan azan.
                    AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> selesai()
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> pemain?.setVolume(0.2f, 0.2f)
                    AudioManager.AUDIOFOCUS_GAIN -> pemain?.setVolume(1f, 1f)
                }
            }
            .build()
        fokus = req
        val hasil = am.requestAudioFocus(req)
        if (hasil != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) Log.i("KhidmatAzan", "Fokus audio tidak diberi ($hasil)")
    }

    private fun lepas() {
        fokus?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        fokus = null
        idDimainkan = null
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
