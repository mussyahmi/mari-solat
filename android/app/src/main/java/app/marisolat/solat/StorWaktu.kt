package app.marisolat.solat

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Simpan waktu solat sebulan-sebulan di cakera supaya aplikasi berfungsi tanpa rangkaian. */
class StorWaktu(
    private val dir: File,
    private val ambil: suspend (zon: String, tahun: Int, bulan: Int) -> String,
) {
    private fun fail(zon: String, ym: YearMonth) =
        File(dir, "waktu-$zon-%04d-%02d.json".format(ym.year, ym.monthValue))

    private val failZon get() = File(dir, "zon-terakhir")

    /** Satu penulis pada satu masa: segarkan serentak (skrin, pekerja, penerima) tidak berlaga. */
    private val kunci = Mutex()

    private val _disegarkan = MutableStateFlow(0)

    /**
     * Bertambah selepas setiap [segarkan]: skrin yang memaparkan waktu membaca cakera semula,
     * cth. Hari ini selepas zon ditukar di Tetapan dan waktunya tiba di latar belakang.
     */
    val disegarkan: StateFlow<Int> = _disegarkan.asStateFlow()

    suspend fun segarkan(zon: String, hariIni: LocalDate) = kunci.withLock {
        dir.mkdirs()
        val ini = YearMonth.from(hariIni)
        val zonBerubah = runCatching { failZon.readText() }.getOrNull() != zon
        val iniBerjaya = muat(zon, ini, paksa = zonBerubah)
        if (iniBerjaya) tulis(failZon, zon)
        muat(zon, ini.plusMonths(1), paksa = false).also { _disegarkan.update { it + 1 } }
    }

    /**
     * Pastikan bulan [tarikh] ada di cakera (cth. Semalam pada 1hb memerlukan bulan lepas,
     * yang [segarkan] tidak pernah ambil). True jika ada selepas panggilan ini.
     */
    suspend fun pastikan(zon: String, tarikh: LocalDate): Boolean = kunci.withLock {
        dir.mkdirs()
        muat(zon, YearMonth.from(tarikh), paksa = false)
    }

    /** True jika bulan itu ada di cakera selepas panggilan ini. */
    private suspend fun muat(zon: String, ym: YearMonth, paksa: Boolean): Boolean {
        val f = fail(zon, ym)
        if (!paksa && f.exists()) return true
        return try {
            val badan = ambil(zon, ym.year, ym.monthValue)
            binaBulan(badan) // sahkan sebelum menulis
            tulis(f, badan)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun tulis(f: File, isi: String) {
        // Nama sementara unik: walaupun ada dua penulis, mereka tidak berkongsi satu fail .tmp.
        val sementara = File.createTempFile(f.name, ".tmp", f.parentFile)
        sementara.writeText(isi)
        if (!sementara.renameTo(f)) {
            f.delete()
            sementara.renameTo(f)
        }
    }

    private fun baca(zon: String, ym: YearMonth): List<WaktuHari> {
        val f = fail(zon, ym)
        if (!f.exists()) return emptyList()
        return try {
            binaBulan(f.readText())
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun hari(zon: String, tarikh: LocalDate): WaktuHari? =
        baca(zon, YearMonth.from(tarikh)).firstOrNull { it.tarikh == tarikh }

    fun julat(zon: String, dari: LocalDate, bilHari: Int): List<WaktuHari> {
        val tamat = dari.plusDays(bilHari.toLong())
        val bulan = generateSequence(YearMonth.from(dari)) { it.plusMonths(1) }
            .takeWhile { !it.atDay(1).isAfter(tamat.minusDays(1)) }
        return bulan.flatMap { baca(zon, it) }
            .filter { !it.tarikh.isBefore(dari) && it.tarikh.isBefore(tamat) }
            .sortedBy { it.tarikh }
            .toList()
    }
}
