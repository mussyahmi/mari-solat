package app.marisolat.akaun

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Satu sumber baki qada untuk lembaran akaun (ikon profil); dikosongkan semasa log keluar. */
class StorBakiQada(private val akaun: Akaun, private val skop: CoroutineScope) {
    /** Baki qada (jumlah lima solat); null jika belum bermula atau belum dibaca. */
    private val _bakiQada = MutableStateFlow<Int?>(null)
    val bakiQada: StateFlow<Int?> = _bakiQada.asStateFlow()

    init {
        skop.launch {
            akaun.pengguna.collectLatest { _bakiQada.value = null }
        }
    }

    /** Baca semula baki qada (dipanggil bila lembaran akaun dibuka). */
    fun muatQada() {
        val u = akaun.pengguna.value ?: return
        skop.launch {
            try {
                val d = FirebaseFirestore.getInstance().document("users/${u.uid}/qada/counts").get().await()
                _bakiQada.value = if (!d.exists()) null else
                    listOf("subuh", "zohor", "asar", "maghrib", "isyak").sumOf { (d.getLong(it) ?: 0L).toInt() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Biarkan nilai lama.
            }
        }
    }
}
