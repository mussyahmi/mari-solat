package app.marisolat.tetapan

import app.marisolat.solat.NamaZon
import app.marisolat.solat.Zon
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Zon yang dikesan menggantikan zon semasa, kecuali pengguna memilih sendiri. Null = tiada perubahan. */
fun putuskanZon(semasa: Tetapan, dikesan: Zon?): Tetapan? {
    if (dikesan == null || semasa.zonManual) return null
    if (semasa.zon == dikesan.jakimCode) return null
    return semasa.copy(zon = dikesan.jakimCode, namaZon = NamaZon.rasmi(dikesan.jakimCode, dikesan.daerah), zonManual = false)
}

fun pilihManual(t: Tetapan, z: Zon) = t.copy(zon = z.jakimCode, namaZon = NamaZon.rasmi(z.jakimCode, z.daerah), zonManual = true)

/**
 * "Kesan semula": zon yang dikesan menggantikan zon semasa DAN bendera manual dibuang, tetapi hanya
 * jika pengesanan berjaya. Gagal (null) = tiada perubahan, zon dan bendera manual kekal.
 */
fun kesanSemula(t: Tetapan, dikesan: Zon?): Tetapan? {
    if (dikesan == null) return null
    return t.copy(zon = dikesan.jakimCode, namaZon = NamaZon.rasmi(dikesan.jakimCode, dikesan.daerah), zonManual = false)
}

/**
 * Pengesanan di latar belakang hanya berjalan jika pengguna menghidupkan "Ikut lokasi semasa berjalan",
 * izin lokasi latar ada, dan zon tidak dipilih sendiri (pilihan manual sentiasa menang).
 */
fun perluKesanLatar(t: Tetapan, izinLatar: Boolean): Boolean = t.ikutLokasi && izinLatar && !t.zonManual

/** Zon baharu dari pengesanan latar belakang, atau null jika tiada apa yang patut berubah. */
fun zonLatar(t: Tetapan, izinLatar: Boolean, dikesan: Zon?): Tetapan? =
    if (perluKesanLatar(t, izinLatar)) putuskanZon(t, dikesan) else null

/** Suis di Tetapan kelihatan hidup hanya jika pilihan disimpan DAN izin latar masih ada. */
fun suisIkutLokasi(t: Tetapan, izinLatar: Boolean): Boolean = t.ikutLokasi && izinLatar

/**
 * Zon baharu dari Tetapan: [simpan], terus [maklum] (Tetapan ditutup dan Hari ini dipapar serta-merta,
 * seperti web), kemudian [segarkan] waktu dan [jadualSemula] azan di latar belakang. Dijalankan dalam
 * [skop] aplikasi, bukan skop skrin: menutup Tetapan membatalkan skop skrin, dan kerja itu akan
 * meninggalkan azan pada zon lama. Kegagalan rangkaian tidak menghalang jadual semula.
 */
fun selesaikanZon(
    skop: CoroutineScope,
    simpan: suspend () -> Unit,
    segarkan: suspend () -> Unit,
    jadualSemula: suspend () -> Unit,
    maklum: () -> Unit,
): Job = skop.launch {
    simpan()
    maklum()
    try {
        segarkan()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // Luar talian: waktu dimuat kemudian (Hari ini, KerjaHarian); azan tetap dijadual semula.
    }
    jadualSemula()
}

/** Migrasi senyap: nama zon tersimpan yang berbeza daripada nama rasmi bagi kodnya diganti. Null = tiada perubahan. */
fun betulkanNamaZon(t: Tetapan): Tetapan? {
    val rasmi = NamaZon.peta[t.zon ?: return null] ?: return null
    return if (t.namaZon == rasmi) null else t.copy(namaZon = rasmi)
}
