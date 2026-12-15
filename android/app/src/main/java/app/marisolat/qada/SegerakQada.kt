package app.marisolat.qada

// Segerak langsung Qada Solat: keputusan tulen untuk pendengar snapshot `users/{uid}/qada/counts`
// dan `challenge/{bulan}/participants/{uid}`. Sama dengan `SegerakQada.swift` (Teras iOS) dan
// pembantu yang sama nama dalam `lib/qada.ts` web.

/** Apa yang dibuat dengan satu snapshot dokumen yang tiba. */
enum class TindakanSnapshot {
    /** Gema tulisan sendiri, atau "tiada dokumen" daripada cache sahaja: tidak bermakna apa-apa. */
    ABAI,
    /** Daripada cache sebelum pelayan menjawab: disimpan sebagai sandaran jika pelayan tidak menjawab. */
    SANDARAN,
    /** Simpanan sedang berjalan, atau baki sedang ditaip: dipegang, yang terkini digunakan selepas itu. */
    TAHAN,
    /** Gunakan sekarang (seperti muat). */
    GUNA,
}

/**
 * Snapshot yang tiba. [cacheDiterima]: pelayan sudah menjawab sejak pendengar dipasang (atau masa
 * menunggu tamat). Sebelum itu data cache mungkin lapuk (apl digantung, log di peranti lain), jadi
 * ia tidak dipaparkan sebagai data yang boleh ditulis semula.
 */
fun tindakanSnapshot(
    wujud: Boolean, tulisanTempatan: Boolean, dariCache: Boolean, cacheDiterima: Boolean,
    menyimpan: Boolean, menaip: Boolean,
): TindakanSnapshot = when {
    tulisanTempatan -> TindakanSnapshot.ABAI
    dariCache && !wujud -> TindakanSnapshot.ABAI
    dariCache && !cacheDiterima -> TindakanSnapshot.SANDARAN
    menyimpan || menaip -> TindakanSnapshot.TAHAN
    else -> TindakanSnapshot.GUNA
}

/**
 * Streak mati ditulis semula sebagai 0 hanya daripada data pelayan (cache lapuk akan menimpa log
 * peranti lain), dan sekali sahaja bagi setiap dokumen mentah: tulisan itu sendiri tidak berulang.
 */
fun patutTulisSemula(tulisSemula: Boolean, dariCache: Boolean, mentah: RekodQada, terakhir: RekodQada?): Boolean =
    tulisSemula && !dariCache && mentah != terakhir

/**
 * Keadaan peserta sebelum log (untuk Batal) dilupakan bila log hari ini sudah tiada, atau bila
 * snapshot menunjukkan log hari ini diubah di peranti lain. Batal kemudian tidak menyentuh
 * dokumen peserta (seperti web bila ia tidak tahu).
 */
fun lupakanSebelumCabaran(lama: RekodQada, baru: RekodQada, hariIni: String): Boolean =
    baru.logTerakhir != hariIni || baru.logTerakhir != lama.logTerakhir || baru.logHariIni != lama.logHariIni

/** Hasil bila pelayan tidak menjawab dalam masa menunggu (biasanya luar talian). */
enum class TamatSegerak {
    /** Guna dokumen daripada cache (seperti bacaan sekali yang jatuh ke cache). */
    GUNA_SANDARAN,
    /** Belum pernah dimuat dan tiada cache: muat gagal ("Cuba lagi"); pendengar terus menunggu. */
    GAGAL,
    /**
     * Data yang sudah dimuat kekal dipaparkan, tetapi kawalan kekal dimatikan sehingga pelayan
     * menjawab: dokumen tiada ketika terakhir dilihat, jadi tiada cache untuk disahkan.
     */
    TUNGGU,
}

/**
 * Masa menunggu pelayan selepas pendengar dipasang, sebelum cache digunakan. Sama dengan masa
 * SDK Firestore memutuskan ia luar talian (kira-kira 10 saat), supaya sambungan yang perlahan
 * tidak menjadikan cache lapuk boleh ditulis lebih awal daripada bacaan sekali yang lama.
 */
const val MS_TUNGGU_PELAYAN = 10_000L

fun tamatSegerak(adaSandaran: Boolean, rekodDimuat: Boolean): TamatSegerak = when {
    adaSandaran -> TamatSegerak.GUNA_SANDARAN
    rekodDimuat -> TamatSegerak.TUNGGU
    else -> TamatSegerak.GAGAL
}

/**
 * Hari baharu (atau bulan baharu) semasa skrin terbuka: pasang semula pendengar, supaya streak,
 * log hari ini dan dokumen peserta bulan ini dikira untuk tarikh baharu. Tidak semasa simpanan atau
 * menaip; cuba lagi pada semakan seterusnya.
 */
fun patutPasangSemula(hariPasang: String, hariIni: String, menyimpan: Boolean, menaip: Boolean): Boolean =
    hariPasang != hariIni && !menyimpan && !menaip
