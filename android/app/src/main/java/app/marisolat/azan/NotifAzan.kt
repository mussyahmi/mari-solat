package app.marisolat.azan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.marisolat.MainActivity
import app.marisolat.R
import app.marisolat.solat.Waktu

/**
 * Teks pemberitahuan. Peta Kotlin (bukan string resources) kerana penerima berjalan tanpa
 * Activity dan locale per-aplikasi di bawah API 33 tidak sampai kepadanya.
 */
private class TeksNotif(
    val tajuk: (String) -> String,
    val badan: (String) -> String,
    val berhenti: String,
    val peringatanAkhir: String,
)

private val ms = TeksNotif(
    tajuk = { "Waktu $it" },
    badan = { "Sudah masuk waktu $it." },
    berhenti = "Berhenti",
    peringatanAkhir = "Buka MariSolat untuk meneruskan azan",
)

private val en = TeksNotif(
    tajuk = { "$it time" },
    badan = { "It is now time for $it." },
    berhenti = "Stop",
    peringatanAkhir = "Open MariSolat to keep the azan going",
)

private fun teks(bahasa: String) = if (bahasa == "en") en else ms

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

    fun saluran(w: Waktu) = if (w == Waktu.SUBUH) SALURAN_SUBUH else SALURAN_STANDARD

    fun bunyi(w: Waktu) = if (w == Waktu.SUBUH) R.raw.azan_subuh else R.raw.azan_standard

    /**
     * Semua saluran senyap: bunyi azan dimainkan oleh KhidmatAzan sahaja (hanya dalam mod
     * biasa), jadi bunyi saluran dan perkhidmatan tidak pernah bertindih. Tiada getaran.
     */
    fun cipta(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        fun saluran(id: String, nama: String, kepentingan: Int) =
            NotificationChannel(id, nama, kepentingan).apply {
                setSound(null, null)
                enableVibration(false)
                vibrationPattern = null
            }
        nm.createNotificationChannels(
            listOf(
                saluran(SALURAN_SUBUH, "Azan Subuh", NotificationManager.IMPORTANCE_HIGH),
                saluran(SALURAN_STANDARD, "Azan", NotificationManager.IMPORTANCE_HIGH),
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
    fun azan(ctx: Context, id: Int, w: Waktu, bahasa: String): Notification {
        val t = teks(bahasa)
        val nama = namaWaktu(w)
        val henti = PendingIntent.getBroadcast(
            ctx, id,
            Intent(ctx, PenerimaAzan::class.java).setAction(PenerimaAzan.TINDAKAN_BERHENTI).putExtra(PenerimaAzan.EKSTRA_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(ctx, saluran(w))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(t.tajuk(nama))
            .setContentText(t.badan(nama))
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
