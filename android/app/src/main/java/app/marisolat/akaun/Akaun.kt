package app.marisolat.akaun

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import app.marisolat.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/** Log masuk Google melalui Credential Manager, akaun Firebase yang sama dengan web. */
class Akaun(private val auth: FirebaseAuth, private val cred: CredentialManager) {
    private val _pengguna = MutableStateFlow(auth.currentUser)
    val pengguna: StateFlow<FirebaseUser?> = _pengguna.asStateFlow()

    init {
        auth.addAuthStateListener { _pengguna.value = it.currentUser }
    }

    /** Kelayakan Google baharu (untuk log masuk dan untuk pengesahan semula). */
    suspend fun kelayakanGoogle(activity: Activity): AuthCredential {
        // Aliran butang "Log masuk dengan Google", bukan pemilih akaun ringkas (GetGoogleIdOption): pemilih
        // itu ranap sebelum muncul pada sesetengah telefon Xiaomi (TransactionTooLargeException dalam
        // CredentialChooserActivity), lalu log masuk tergantung tanpa jawapan.
        val pilihan = GetSignInWithGoogleOption.Builder(activity.getString(R.string.default_web_client_id)).build()
        val hasil = cred.getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(pilihan).build())
        val c = hasil.credential
        require(c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Jenis kelayakan tidak disokong"
        }
        return GoogleAuthProvider.getCredential(GoogleIdTokenCredential.createFrom(c.data).idToken, null)
    }

    suspend fun masukGoogle(activity: Activity) {
        auth.signInWithCredential(kelayakanGoogle(activity)).await()
    }

    fun keluar() = auth.signOut()
}
