package app.marisolat.azan

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.marisolat.MariSolatApp
import app.marisolat.solat.MYT
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Sekali sehari: segarkan waktu (jika ada rangkaian) dan gerakkan tingkap azan 7 hari ke hadapan. */
class KerjaHarian(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as MariSolatApp).container
        c.tetapan.aliran.first().zon?.let { zon ->
            c.storWaktu.segarkan(zon, LocalDate.now(MYT))
        }
        c.penjadual.jadualSemula()
        return Result.success()
    }

    companion object {
        private const val NAMA = "kerja_harian_azan"

        fun daftar(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                NAMA,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<KerjaHarian>(24, TimeUnit.HOURS).build(),
            )
        }
    }
}
