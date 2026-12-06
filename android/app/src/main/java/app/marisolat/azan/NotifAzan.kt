package app.marisolat.azan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import app.marisolat.MainActivity
import app.marisolat.R
import app.marisolat.solat.MYT
import app.marisolat.solat.Waktu
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Teks pemberitahuan. Peta Kotlin (bukan string resources) kerana penerima berjalan tanpa
 * Activity dan locale per-aplikasi di bawah API 33 tidak sampai kepadanya.
 */
private class TeksNotif(
    val tajuk: (String) -> String,
    val badan: (String) -> String,
    val badanZon: (String, String) -> String,
    val berhenti: String,
    val peringatanAkhir: String,
)

private val ms = TeksNotif(
    tajuk = { "Waktu $it" },
    badan = { "Sudah masuk waktu $it." },
    badanZon = { w, z -> "Sudah masuk waktu $w bagi $z." },
    berhenti = "Berhenti",
    peringatanAkhir = "Buka MariSolat untuk meneruskan azan",
)

private val en = TeksNotif(
    tajuk = { "$it time" },
    badan = { "It is now time for $it." },
    badanZon = { w, z -> "It is now time for $w in $z." },
    berhenti = "Stop",
    peringatanAkhir = "Open MariSolat to keep the azan going",
)

private fun teks(bahasa: String) = if (bahasa == "en") en else ms

private val FORMAT_JAM_NOTIF: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(MYT)

/** Tajuk, dengan masa waktu jika diberi: "Waktu Zohor · 1:07 PM" (MYT, sama seperti aplikasi). */
fun tajukAzan(w: Waktu, masa: Instant?, bahasa: String): String {
    val asas = teks(bahasa).tajuk(namaWaktu(w))
    return if (masa == null) asas else "$asas · ${FORMAT_JAM_NOTIF.format(masa)}"
}

/** Isi, dengan nama zon jika ada: "Sudah masuk waktu Zohor bagi Sepang." */
fun isiAzan(w: Waktu, zon: String?, bahasa: String): String {
    val t = teks(bahasa)
    val z = zon?.trim().orEmpty()
    return if (z.isEmpty()) t.badan(namaWaktu(w)) else t.badanZon(namaWaktu(w), z)
}

/** Nama paparan waktu; sama dalam BM dan BI. */
fun namaWaktu(w: Waktu): String = when (w) {
    Waktu.IMSAK -> "Imsak"
    Waktu.SUBUH -> "Subuh"
    Waktu.SYURUK -> "Syuruk"
    Waktu.DHUHA -> "Dhuha"
    Waktu.ZOHOR -> "Zohor"
    Waktu.ASAR -> "Asar"
    Waktu.MAGHRIB -> "Maghrib"
    Waktu.ISYAK -> "Isyak"
}

object NotifAzan {
    const val SALURAN_SUBUH = "azan_subuh"
    const val SALURAN_STANDARD = "azan_standard"
    const val SALURAN_PERINGATAN = "peringatan"

    /** Saluran sandaran yang membawa bunyi azan, bila KhidmatAzan tidak dapat dimulakan. */
    const val SALURAN_SUBUH_BUNYI = "azan_subuh_bunyi"
    const val SALURAN_STANDARD_BUNYI = "azan_standard_bunyi"

    fun saluran(w: Waktu, bunyi: Boolean = false) = when {
        w == Waktu.SUBUH -> if (bunyi) SALURAN_SUBUH_BUNYI else SALURAN_SUBUH
        else -> if (bunyi) SALURAN_STANDARD_BUNYI else SALURAN_STANDARD
    }

    /**
     * Mod dering biasa, tiada Jangan Ganggu dan tiada panggilan (berdering atau sedang bercakap):
     * satu-satunya keadaan azan boleh berbunyi. Selain itu, pemberitahuan sahaja.
     */
    fun bolehBunyi(ctx: Context): Boolean {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        return bolehBunyi(audio.ringerMode, nm.currentInterruptionFilter, audio.mode)
    }

    fun bolehBunyi(modDering: Int, penapis: Int, modAudio: Int): Boolean =
        modDering == AudioManager.RINGER_MODE_NORMAL &&
            penapis == NotificationManager.INTERRUPTION_FILTER_ALL &&
            modAudio == AudioManager.MODE_NORMAL

    fun bunyi(w: Waktu) = if (w == Waktu.SUBUH) R.raw.azan_subuh else R.raw.azan_standard

    /**
     * Saluran utama senyap: bunyi azan dimainkan oleh KhidmatAzan (hanya dalam mod biasa), jadi
     * bunyi saluran dan perkhidmatan tidak pernah bertindih. Saluran `_bunyi` hanya digunakan bila
     * khidmat gagal bermula (cth. tiada izin penggera tepat), dan sistem memainkan bunyinya.
     * Tiada getaran di mana-mana.
     */
    fun cipta(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val atribut = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        fun saluran(id: String, nama: String, kepentingan: Int, bunyi: Int? = null) =
            NotificationChannel(id, nama, kepentingan).apply {
                if (bunyi == null) {
                    setSound(null, null)
                } else {
                    setSound(Uri.parse("android.resource://${ctx.packageName}/$bunyi"), atribut)
                }
                enableVibration(false)
                vibrationPattern = null
            }
        nm.createNotificationChannels(
            listOf(
                saluran(SALURAN_SUBUH, "Azan Subuh", NotificationManager.IMPORTANCE_HIGH),
                saluran(SALURAN_STANDARD, "Azan", NotificationManager.IMPORTANCE_HIGH),
                saluran(SALURAN_SUBUH_BUNYI, "Azan Subuh (bunyi sandaran)", NotificationManager.IMPORTANCE_HIGH, R.raw.azan_subuh),
                saluran(SALURAN_STANDARD_BUNYI, "Azan (bunyi sandaran)", NotificationManager.IMPORTANCE_HIGH, R.raw.azan_standard),
                saluran(SALURAN_PERINGATAN, "Peringatan", NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    private fun bukaApl(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Pemberitahuan azan dengan butang Berhenti/Stop. Dikongsi oleh penerima dan khidmat (id sama). */
    fun azan(
        ctx: Context, id: Int, w: Waktu, bahasa: String,
        masa: Instant? = null, zon: String? = null, bunyi: Boolean = false,
    ): Notification {
        val t = teks(bahasa)
        val henti = PendingIntent.getBroadcast(
            ctx, id,
            Intent(ctx, PenerimaAzan::class.java).setAction(PenerimaAzan.TINDAKAN_BERHENTI).putExtra(PenerimaAzan.EKSTRA_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(ctx, saluran(w, bunyi))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(tajukAzan(w, masa, bahasa))
            .setContentText(isiAzan(w, zon, bahasa))
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(bukaApl(ctx))
            .setDeleteIntent(henti)
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(null, t.berhenti, henti).build())
            .build()
    }

    fun peringatanAkhir(ctx: Context, bahasa: String): Notification =
        Notification.Builder(ctx, SALURAN_PERINGATAN)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MariSolat")
            .setContentText(teks(bahasa).peringatanAkhir)
            .setContentIntent(bukaApl(ctx))
            .setAutoCancel(true)
            .build()
}
