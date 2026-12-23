package app.marisolat.amalan

/** Muka surat mushaf Madinah (604 muka), sama dengan lib/mukaSurat.ts web. */
internal const val JUMLAH_MUKA = 604

private fun akhirSurah(muka: Int) = AKHIR_MUKA_RATA[(muka - 1) * 2]
private fun akhirAyat(muka: Int) = AKHIR_MUKA_RATA[(muka - 1) * 2 + 1]

/** Sebelum (<0), sama (0) atau selepas (>0) ayat terakhir [muka], ikut susunan mushaf. */
private fun banding(p: Penanda, muka: Int) = (p.surah - akhirSurah(muka)).let { if (it != 0) it else p.ayat - akhirAyat(muka) }

private fun akhir(muka: Int) = Penanda(akhirSurah(muka), akhirAyat(muka))

/** Muka surat (1 hingga 604) yang memuatkan ayat ini: muka pertama yang ayat terakhirnya >= [p]. */
internal fun mukaBagi(p: Penanda): Int {
    var lo = 1
    var hi = JUMLAH_MUKA
    while (lo < hi) {
        val tengah = (lo + hi) / 2
        if (banding(p, tengah) <= 0) hi = tengah else lo = tengah + 1
    }
    return lo
}

/**
 * +1 muka: penanda di tengah muka pergi ke ayat terakhir muka itu; yang sudah di hujung muka pergi
 * ke hujung muka seterusnya. Selepas muka 604 kembali ke hujung muka 1.
 */
internal fun tambahMuka(p: Penanda): Penanda {
    val muka = mukaBagi(p)
    if (banding(p, muka) < 0) return akhir(muka)
    return akhir(if (muka == JUMLAH_MUKA) 1 else muka + 1)
}

/** -1 muka: ke ayat terakhir muka sebelumnya (dari muka 1 kembali ke hujung muka 604). */
internal fun tolakMuka(p: Penanda): Penanda {
    val muka = mukaBagi(p)
    return akhir(if (muka == 1) JUMLAH_MUKA else muka - 1)
}
