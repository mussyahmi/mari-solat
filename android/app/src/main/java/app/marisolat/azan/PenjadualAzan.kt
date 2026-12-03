package app.marisolat.azan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.marisolat.solat.MYT
import app.marisolat.solat.StorWaktu
import app.marisolat.solat.Waktu
import app.marisolat.tetapan.StorTetapan
import app.marisolat.widget.KemasWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant

/** Menjadualkan azan dengan AlarmManager supaya telefon sendiri berbunyi tanpa pelayan. */
class PenjadualAzan(
    ctx: Context,
    private val ds: DataStore<Preferences>,
    private val tetapan: StorTetapan,
    private val waktu: StorWaktu,
    private val jam: () -> Instant = Instant::now,
) {
    private val ctx = ctx.applicationContext
    private val am = this.ctx.getSystemService(AlarmManager::class.java)
    private val kunci = Mutex()

    companion object {
        const val BIL_HARI = 7
        const val ID_UJI = 999_998
        val K_IDS = stringSetPreferencesKey("msolat_azan_ids")
        val K_PERLU_IZIN_TEPAT = booleanPreferencesKey("msolat_perlu_izin_tepat")

        fun bolehTepat(ctx: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

        private fun niat(ctx: Context) =
            Intent(ctx, PenerimaAzan::class.java).setAction(PenerimaAzan.TINDAKAN_AZAN)

        /** Pasang satu penggera. Juga digunakan oleh [PenerimaButKunci] sebelum telefon dibuka kunci. */
        fun pasang(ctx: Context, p: Penggera, tepat: Boolean, uji: Boolean = false) {
            val am = ctx.getSystemService(AlarmManager::class.java)
            val i = niat(ctx)
                .putExtra(PenerimaAzan.EKSTRA_ID, p.id)
                .putExtra(PenerimaAzan.EKSTRA_MASA, p.masa.toEpochMilli())
                .putExtra(PenerimaAzan.EKSTRA_AKHIR, p.peringatanAkhir)
                .putExtra(PenerimaAzan.EKSTRA_UJI, uji)
            p.waktu?.let { i.putExtra(PenerimaAzan.EKSTRA_WAKTU, it.name) }
            p.hingga?.let { i.putExtra(PenerimaAzan.EKSTRA_HINGGA, it.toEpochMilli()) }
            val pi = PendingIntent.getBroadcast(
                ctx, p.id, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val bila = p.masa.toEpochMilli()
            if (tepat) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, bila, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, bila, pi)
            }
        }
    }

    /** Kira semula pelan, batal yang hilang, set yang baharu. Selamat dipanggil berulang kali. */
    suspend fun jadualSemula() = kunci.withLock {
        withContext(Dispatchers.IO) {
            val t = tetapan.aliran.first()
            val lama = ds.data.first()[K_IDS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
            val zon = t.zon
            val baru = if (zon == null) {
                emptyList()
            } else {
                val kini = jam()
                val hari = waktu.julat(zon, kini.atZone(MYT).toLocalDate(), BIL_HARI + 1)
                pelanAzan(hari, t, kini, BIL_HARI)
            }
            idDibatal(lama, baru).forEach { batal(it) }
            val tepat = bolehTepat(ctx)
            baru.forEach { pasang(ctx, it, tepat) }
            // Salinan untuk but langsung: azan masih berbunyi selepas but semula sebelum dibuka kunci.
            StorPelanDP.simpan(ctx, pelanDP(t, baru))
            ds.edit {
                it[K_IDS] = baru.map { p -> p.id.toString() }.toSet()
                it[K_PERLU_IZIN_TEPAT] = !tepat
            }
        }
        KemasWidget.kemas(ctx)
    }

    /** Penggera ujian sekali (butang debug), melalui laluan penerima yang sama. */
    suspend fun uji(selepas: Duration = Duration.ofSeconds(60)) {
        val tepat = bolehTepat(ctx)
        pasang(ctx, Penggera(ID_UJI, jam().plus(selepas), Waktu.ZOHOR, false), tepat, uji = true)
        ds.edit { it[K_PERLU_IZIN_TEPAT] = !tepat }
    }

    private fun batal(id: Int) {
        val pi = PendingIntent.getBroadcast(
            ctx, id, niat(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.cancel(pi)
        pi.cancel()
    }
}
