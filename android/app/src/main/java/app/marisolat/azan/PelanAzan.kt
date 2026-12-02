package app.marisolat.azan

import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.tetapan.Tetapan
import java.time.Duration
import java.time.Instant

/**
 * Satu penggera azan (atau peringatan akhir). `id` stabil supaya boleh dibatalkan semula.
 * `hingga`: selepas masa ini azan sudah basi (waktu fardu seterusnya), lihat [keputusanAzan].
 */
data class Penggera(
    val id: Int,
    val masa: Instant,
    val waktu: Waktu?,
    val peringatanAkhir: Boolean,
    val hingga: Instant? = null,
)

const val ID_PERINGATAN_AKHIR = 999_999
private val SELANG_PERINGATAN_AKHIR: Duration = Duration.ofMinutes(30)

/** Lewat lebih daripada ini: beritahu sahaja, tanpa bunyi azan. */
val HAD_LEWAT: Duration = Duration.ofMinutes(10)

/** Had basi lalai bila tiada waktu fardu seterusnya diketahui. */
val HAD_BASI_LALAI: Duration = Duration.ofHours(6)

enum class KeputusanAzan { BUNYI, SENYAP, ABAI }

/**
 * Apa yang dibuat bila penggera azan berbunyi pada [kini]:
 * - ABAI jika sudah masuk waktu seterusnya ([hingga]); cth. jam melompat ke hadapan, jadi
 *   longgokan penggera lama tidak membanjiri pemberitahuan.
 * - SENYAP jika lewat lebih [HAD_LEWAT] (cth. penggera tidak tepat ditangguh Doze): masih beritahu.
 * - BUNYI selainnya.
 */
fun keputusanAzan(masa: Instant, hingga: Instant, kini: Instant): KeputusanAzan = when {
    !kini.isBefore(hingga) -> KeputusanAzan.ABAI
    Duration.between(masa, kini) > HAD_LEWAT -> KeputusanAzan.SENYAP
    else -> KeputusanAzan.BUNYI
}

/**
 * Pelan azan tulen: waktu fardu yang dipilih, selepas [kini] dan sebelum [kini] + [bilHari] hari,
 * ditambah satu peringatan akhir 30 minit selepas azan terakhir. Semua masa ialah Instant,
 * jadi zon masa peranti tidak berkesan.
 */
fun pelanAzan(hari: List<WaktuHari>, t: Tetapan, kini: Instant, bilHari: Int = 7): List<Penggera> {
    if (!t.azanAktif) return emptyList()
    val tamat = kini.plus(Duration.ofDays(bilHari.toLong()))
    // Semua waktu fardu (dipilih atau tidak), untuk had basi setiap azan.
    val semuaFardu = hari.flatMap { h -> WAKTU_FARDU.mapNotNull { h.masa[it] } }.sorted()
    fun hingga(masa: Instant) = semuaFardu.firstOrNull { it.isAfter(masa) } ?: masa.plus(HAD_BASI_LALAI)
    val azan = hari.flatMap { h ->
        WAKTU_FARDU.filter { it in t.azanWaktu }.mapNotNull { w ->
            val masa = h.masa[w] ?: return@mapNotNull null
            if (!masa.isAfter(kini) || !masa.isBefore(tamat)) return@mapNotNull null
            Penggera((h.tarikh.toEpochDay() * 10 + w.ordinal).toInt(), masa, w, false, hingga(masa))
        }
    }.sortedBy { it.masa }
    if (azan.isEmpty()) return emptyList()
    val akhir = Penggera(ID_PERINGATAN_AKHIR, azan.last().masa.plus(SELANG_PERINGATAN_AKHIR), null, true)
    return azan + akhir
}

/** Id lama yang tiada lagi dalam pelan baharu, untuk dibatalkan. */
fun idDibatal(lama: Set<Int>, baru: List<Penggera>): Set<Int> = lama - baru.map { it.id }.toSet()
