package app.marisolat.azan

import android.content.Context
import android.os.UserManager
import android.util.Log
import app.marisolat.solat.Waktu
import app.marisolat.tetapan.Tetapan
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

/**
 * Salinan pelan azan dalam storan dilindungi peranti (direct boot). Selepas telefon dihidupkan
 * semula dan belum dibuka kunci, storan biasa (DataStore, waktu solat) tidak boleh dibaca;
 * salinan ini cukup untuk memasang semula penggera dan membunyikan azan (cth. Subuh).
 */
@Serializable
data class PenggeraDP(
    val id: Int,
    val masa: Long,
    val waktu: String? = null,
    val akhir: Boolean = false,
    val hingga: Long? = null,
)

@Serializable
data class PelanDP(
    val bahasa: String = "ms",
    val azanAktif: Boolean = false,
    val azanWaktu: Set<String> = emptySet(),
    val penggera: List<PenggeraDP> = emptyList(),
)

private val json = Json { ignoreUnknownKeys = true }

fun pelanDP(t: Tetapan, pelan: List<Penggera>): PelanDP = PelanDP(
    bahasa = t.bahasa,
    azanAktif = t.azanAktif,
    azanWaktu = t.azanWaktu.map { it.name }.toSet(),
    penggera = pelan.map {
        PenggeraDP(it.id, it.masa.toEpochMilli(), it.waktu?.name, it.peringatanAkhir, it.hingga?.toEpochMilli())
    },
)

private fun waktuDariNama(n: String?) = n?.let { Waktu.entries.firstOrNull { w -> w.name == it } }

/** Penggera dalam pelan; entri rosak (waktu azan tidak dikenali) dibuang. */
fun PelanDP.senaraiPenggera(): List<Penggera> = penggera.mapNotNull { p ->
    val w = waktuDariNama(p.waktu)
    if (!p.akhir && w == null) return@mapNotNull null
    Penggera(p.id, Instant.ofEpochMilli(p.masa), w, p.akhir, p.hingga?.let(Instant::ofEpochMilli))
}

/** Tetapan yang diperlukan oleh penerima azan semasa telefon masih berkunci. */
fun PelanDP.tetapan(): Tetapan = Tetapan(
    azanAktif = azanAktif,
    azanWaktu = azanWaktu.mapNotNull(::waktuDariNama).toSet(),
    bahasa = if (bahasa == "en") "en" else "ms",
)

fun kodPelan(p: PelanDP): String = json.encodeToString(PelanDP.serializer(), p)

fun nyahkodPelan(s: String): PelanDP? =
    runCatching { json.decodeFromString(PelanDP.serializer(), s) }.getOrNull()

/** True selepas pengguna membuka kunci pertama kali sejak but (storan biasa boleh dibaca). */
fun penggunaTerbuka(ctx: Context): Boolean =
    ctx.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true

object StorPelanDP {
    private const val TAG = "StorPelanDP"

    private fun fail(ctx: Context) =
        File(ctx.createDeviceProtectedStorageContext().filesDir, "pelan-azan.json")

    fun simpan(ctx: Context, p: PelanDP) {
        try {
            val f = fail(ctx)
            f.parentFile?.mkdirs()
            val sementara = File.createTempFile(f.name, ".tmp", f.parentFile)
            sementara.writeText(kodPelan(p))
            if (!sementara.renameTo(f)) {
                f.delete()
                sementara.renameTo(f)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Simpan pelan DP gagal", e)
        }
    }

    fun baca(ctx: Context): PelanDP? =
        runCatching { fail(ctx).takeIf { it.exists() }?.readText() }.getOrNull()?.let(::nyahkodPelan)
}
