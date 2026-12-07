package app.marisolat

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.credentials.CredentialManager
import app.marisolat.akaun.Akaun
import app.marisolat.akaun.StorSamaran
import app.marisolat.azan.PenjadualAzan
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
    val api = ApiSolat(OkHttpClient())
    val storWaktu = StorWaktu(File(app.filesDir, "waktu"), api::bulan)
    val penjadual = PenjadualAzan(app, ds, tetapan, storWaktu)

    /** Satu-satunya contoh: pendengar status log masuknya tidak pernah dibuang. */
    val akaun = Akaun(FirebaseAuth.getInstance(), CredentialManager.create(app))

    /** Nama samaran dikongsi lembaran akaun dan Tetapan. */
    val samaran = StorSamaran(akaun, skop)
}
