package app.marisolat

import android.app.Application
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import app.marisolat.azan.KerjaHarian
import app.marisolat.azan.NotifAzan
import app.marisolat.azan.penggunaTerbuka
import app.marisolat.lokasi.KerjaLokasi
import app.marisolat.ui.tema.modMalam
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicBoolean

class MariSolatApp : Application() {
    /**
     * Malas: semasa but langsung (telefon belum dibuka kunci) proses boleh bermula untuk penerima
     * azan, dan DataStore, Firebase serta WorkManager belum boleh digunakan.
     */
    val container: AppContainer by lazy { AppContainer(this) }

    private val dimulakan = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        NotifAzan.cipta(this)
        if (penggunaTerbuka(this)) mulaBiasa()
    }

    /**
     * Permulaan yang memerlukan storan biasa. Dipanggil sekali: dari onCreate, atau dari
     * BOOT_COMPLETED jika proses bermula sebelum telefon dibuka kunci.
     */
    fun mulaBiasa() {
        if (!dimulakan.compareAndSet(false, true)) return
        // Mod gelap dalam aplikasi diterap sebelum aktiviti pertama, supaya bar sistem dan latar
        // tetingkap sepadan dari awal tanpa kelipan atau cipta semula.
        runCatching { runBlocking { container.tetapan.aliran.first().gelap } }
            .onSuccess { AppCompatDelegate.setDefaultNightMode(modMalam(it)) }
        app.marisolat.solat.NamaZon.muat(this)
        KerjaHarian.daftar(this)
        container.skop.launch {
            runCatching { container.tetapan.ubah { app.marisolat.tetapan.betulkanNamaZon(it) ?: it } }
                .onFailure { Log.e("MariSolatApp", "Betulkan nama zon gagal", it) }
        }
        container.skop.launch {
            runCatching { container.penjadual.jadualSemula() }
                .onFailure { Log.e("MariSolatApp", "Jadual azan gagal", it) }
        }
        // Kerja "Ikut lokasi" ikut tetapan dan izin semasa (izin mungkin ditarik dalam Tetapan sistem).
        container.skop.launch {
            runCatching { KerjaLokasi.selaras(this@MariSolatApp, container.tetapan.aliran.first().ikutLokasi) }
                .onFailure { Log.e("MariSolatApp", "Selaras kerja lokasi gagal", it) }
        }
    }
}
