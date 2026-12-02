package app.marisolat

import android.app.Application
import android.util.Log
import app.marisolat.azan.KerjaHarian
import app.marisolat.azan.NotifAzan
import kotlinx.coroutines.launch

class MariSolatApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotifAzan.cipta(this)
        KerjaHarian.daftar(this)
        container.skop.launch {
            runCatching { container.penjadual.jadualSemula() }
                .onFailure { Log.e("MariSolatApp", "Jadual azan gagal", it) }
        }
    }
}
