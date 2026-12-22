package app.marisolat.lokasi

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.marisolat.MariSolatApp
import app.marisolat.solat.MYT
import app.marisolat.tetapan.perluKesanLatar
import app.marisolat.tetapan.zonLatar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * "Ikut lokasi semasa berjalan": kira-kira setiap dua jam, kesan zon dari lokasi kasar tanpa membuka
 * aplikasi. Jika zon bertukar: simpan, segarkan waktu, jadual semula azan (yang juga mengemas widget).
 * Zon pilihan sendiri tidak pernah disentuh, dan sebarang kegagalan tidak mengubah apa-apa.
 */
class KerjaLokasi(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val k = applicationContext
        val c = (k as MariSolatApp).container
        app.marisolat.solat.NamaZon.muat(k)
        try {
            val izin = adaIzinLokasiLatar(k)
            if (!perluKesanLatar(c.tetapan.aliran.first(), izin)) return Result.success()
            val z = zonDikesan(k, c.api) ?: return Result.success()
            // Semak semula selepas pengesanan: pengguna mungkin memilih zon sendiri sementara itu.
            val baru = zonLatar(c.tetapan.aliran.first(), izin, z) ?: return Result.success()
            c.tetapan.ubah { zonLatar(it, izin, z) ?: it }
            c.storWaktu.segarkan(baru.zon!!, LocalDate.now(MYT))
            c.penjadual.jadualSemula()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("KerjaLokasi", "Kesan zon latar gagal", e)
        }
        return Result.success()
    }

    companion object {
        private const val NAMA = "kerja_ikut_lokasi"
        private const val NAMA_SEKALI = "kerja_ikut_lokasi_sekali"

        private val syarat = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Daftar kerja berkala; KEEP supaya panggilan berulang (setiap permulaan aplikasi) tidak menetapkan semula jam. */
        fun daftar(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                NAMA,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<KerjaLokasi>(2, TimeUnit.HOURS, 30, TimeUnit.MINUTES)
                    .setConstraints(syarat)
                    .build(),
            )
        }

        /** Satu larian segera (selepas but, atau sebaik suis dihidupkan). */
        fun sekali(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                NAMA_SEKALI,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<KerjaLokasi>().setConstraints(syarat).build(),
            )
        }

        fun batal(ctx: Context) {
            val wm = WorkManager.getInstance(ctx)
            wm.cancelUniqueWork(NAMA)
            wm.cancelUniqueWork(NAMA_SEKALI)
        }

        /** Selaraskan kerja dengan tetapan dan izin semasa. */
        fun selaras(ctx: Context, hidup: Boolean) {
            if (hidup && adaIzinLokasiLatar(ctx)) daftar(ctx) else batal(ctx)
        }
    }
}
