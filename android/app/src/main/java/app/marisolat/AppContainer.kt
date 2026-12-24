package app.marisolat

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.credentials.CredentialManager
import app.marisolat.akaun.Akaun
import app.marisolat.akaun.StorBakiQada
import app.marisolat.amalan.StorUzur
import app.marisolat.azan.PenjadualAzan
import app.marisolat.peringatan.StorPeringatan
import app.marisolat.qada.RepoQadaAuto
import app.marisolat.qada.StorQadaAuto
import app.marisolat.peringatan.SumberTeks
import app.marisolat.peringatan.ambilDenganOkHttp
import app.marisolat.solat.ApiSolat
import app.marisolat.solat.StorWaktu
import app.marisolat.tetapan.StorTetapan
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.io.File

private val Context.dsTetapan: DataStore<Preferences> by preferencesDataStore(name = "tetapan")

/** Pemegang kebergantungan aplikasi. Penerima dan pekerja mencapainya melalui MariSolatApp. */
class AppContainer(context: Context) {
    private val app = context.applicationContext

    /** Skop sepanjang hayat aplikasi. */
    val skop = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val ds: DataStore<Preferences> = app.dsTetapan
    val tetapan = StorTetapan(ds)
    private val http = OkHttpClient()
    val api = ApiSolat(http)
    val storWaktu = StorWaktu(File(app.filesDir, "waktu"), api::bulan)
    val penjadual = PenjadualAzan(app, ds, tetapan, storWaktu)

    /** Satu-satunya contoh: pendengar status log masuknya tidak pernah dibuang. */
    val akaun = Akaun(FirebaseAuth.getInstance(), CredentialManager.create(app))

    /** Baki qada untuk lembaran akaun. */
    val bakiQada = StorBakiQada(akaun, skop)

    /** Qada automatik: suis, lejar langsung dan penyelarasan, dikongsi Qada, Jejak, Hari ini dan Uzur. */
    val qadaAuto = StorQadaAuto(akaun, skop, RepoQadaAuto(storWaktu, tetapan))

    /** Rekod uzur (haid / nifas) pengguna semasa, dikongsi Jejak dan Hari ini; selepas setiap perubahan, qada automatik diselaraskan. */
    val uzur = StorUzur(akaun, skop, selaras = { qadaAuto.selaraskan() })


    /** Peringatan: topik dan simpanan di DataStore, teks di cakera selepas dibaca sekali. */
    val peringatan = StorPeringatan(ds)
    val teksPeringatan = SumberTeks(File(app.filesDir, "peringatan-teks.json"), ambil = ambilDenganOkHttp(http))
}
