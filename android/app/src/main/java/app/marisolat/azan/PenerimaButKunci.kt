package app.marisolat.azan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.Instant

/**
 * But langsung: selepas telefon dihidupkan semula tetapi sebelum dibuka kunci, pasang semula
 * penggera daripada salinan pelan dalam storan dilindungi peranti. Selepas dibuka kunci,
 * BOOT_COMPLETED ([PenerimaSistem]) menjadualkan semula sepenuhnya seperti biasa.
 */
class PenerimaButKunci : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        val ctx = context.applicationContext
        try {
            val pelan = StorPelanDP.baca(ctx) ?: return
            val kini = Instant.now()
            val tepat = PenjadualAzan.bolehTepat(ctx)
            pelan.senaraiPenggera().filter { it.masa.isAfter(kini) }.forEach {
                PenjadualAzan.pasang(ctx, it, tepat)
            }
        } catch (e: Exception) {
            Log.e("PenerimaButKunci", "Pasang semula penggera gagal", e)
        }
    }
}
