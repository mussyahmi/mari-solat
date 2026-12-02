package app.marisolat.azan

import app.marisolat.solat.WAKTU_FARDU
import app.marisolat.solat.Waktu
import app.marisolat.solat.WaktuHari
import app.marisolat.tetapan.Tetapan
import java.time.Duration
import java.time.Instant

/** Satu penggera azan (atau peringatan akhir). `id` stabil supaya boleh dibatalkan semula. */
data class Penggera(val id: Int, val masa: Instant, val waktu: Waktu?, val peringatanAkhir: Boolean)

const val ID_PERINGATAN_AKHIR = 999_999
private val SELANG_PERINGATAN_AKHIR: Duration = Duration.ofMinutes(30)

/**
 * Pelan azan tulen: waktu fardu yang dipilih, selepas [kini] dan sebelum [kini] + [bilHari] hari,
 * ditambah satu peringatan akhir 30 minit selepas azan terakhir. Semua masa ialah Instant,
 * jadi zon masa peranti tidak berkesan.
 */
fun pelanAzan(hari: List<WaktuHari>, t: Tetapan, kini: Instant, bilHari: Int = 7): List<Penggera> {
    if (!t.azanAktif) return emptyList()
    val tamat = kini.plus(Duration.ofDays(bilHari.toLong()))
    val azan = hari.flatMap { h ->
        WAKTU_FARDU.filter { it in t.azanWaktu }.mapNotNull { w ->
            val masa = h.masa[w] ?: return@mapNotNull null
            if (!masa.isAfter(kini) || !masa.isBefore(tamat)) return@mapNotNull null
            Penggera((h.tarikh.toEpochDay() * 10 + w.ordinal).toInt(), masa, w, false)
        }
    }.sortedBy { it.masa }
    if (azan.isEmpty()) return emptyList()
    val akhir = Penggera(ID_PERINGATAN_AKHIR, azan.last().masa.plus(SELANG_PERINGATAN_AKHIR), null, true)
    return azan + akhir
}

/** Id lama yang tiada lagi dalam pelan baharu, untuk dibatalkan. */
fun idDibatal(lama: Set<Int>, baru: List<Penggera>): Set<Int> = lama - baru.map { it.id }.toSet()
