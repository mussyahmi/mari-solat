import Foundation

/*
 * Segerak langsung Qada Solat: keputusan tulen untuk pendengar snapshot `users/{uid}/qada/counts`
 * dan `challenge/{bulan}/participants/{uid}`. Sama dengan `SegerakQada.kt` Android dan pembantu
 * yang sama nama dalam `lib/qada.ts` web.
 */

/// Apa yang dibuat dengan satu snapshot dokumen yang tiba.
public enum TindakanSnapshot: Equatable, Sendable {
    /// Gema tulisan sendiri, atau "tiada dokumen" daripada cache sahaja: tidak bermakna apa-apa.
    case abai
    /// Daripada cache sebelum pelayan menjawab: disimpan sebagai sandaran jika pelayan tidak menjawab.
    case sandaran
    /// Simpanan sedang berjalan, atau baki sedang ditaip: dipegang, yang terkini digunakan selepas itu.
    case tahan
    /// Gunakan sekarang (seperti muat).
    case guna
}

/// Snapshot yang tiba. [cacheDiterima]: pelayan sudah menjawab sejak pendengar dipasang (atau masa
/// menunggu tamat). Sebelum itu data cache mungkin lapuk (apl digantung, log di peranti lain), jadi
/// ia tidak dipaparkan sebagai data yang boleh ditulis semula.
public func tindakanSnapshot(wujud: Bool, tulisanTempatan: Bool, dariCache: Bool, cacheDiterima: Bool,
                             menyimpan: Bool, menaip: Bool) -> TindakanSnapshot {
    if tulisanTempatan { return .abai }
    if dariCache && !wujud { return .abai }
    if dariCache && !cacheDiterima { return .sandaran }
    if menyimpan || menaip { return .tahan }
    return .guna
}

/// Streak mati ditulis semula sebagai 0 hanya daripada data pelayan (cache lapuk akan menimpa log
/// peranti lain), dan sekali sahaja bagi setiap dokumen mentah: tulisan itu sendiri tidak berulang.
public func patutTulisSemula(tulisSemula: Bool, dariCache: Bool, mentah: RekodQada,
                             terakhir: RekodQada?) -> Bool {
    tulisSemula && !dariCache && mentah != terakhir
}

/// Keadaan peserta sebelum log (untuk Batal) dilupakan bila log hari ini sudah tiada, atau bila
/// snapshot menunjukkan log hari ini diubah di peranti lain. Batal kemudian tidak menyentuh
/// dokumen peserta (seperti web bila ia tidak tahu).
public func lupakanSebelumCabaran(lama: RekodQada, baru: RekodQada, hariIni: String) -> Bool {
    baru.logTerakhir != hariIni || baru.logTerakhir != lama.logTerakhir || baru.logHariIni != lama.logHariIni
}

/// Hasil bila pelayan tidak menjawab dalam masa menunggu (biasanya luar talian).
public enum TamatSegerak: Equatable, Sendable {
    /// Guna dokumen daripada cache (seperti bacaan sekali yang jatuh ke cache).
    case gunaSandaran
    /// Belum pernah dimuat dan tiada cache: muat gagal ("Cuba lagi"); pendengar terus menunggu.
    case gagal
    /// Data yang sudah dimuat kekal dipaparkan, tetapi kawalan kekal dimatikan sehingga pelayan
    /// menjawab: dokumen tiada ketika terakhir dilihat, jadi tiada cache untuk disahkan.
    case tunggu
}

/// Masa menunggu pelayan selepas pendengar dipasang, sebelum cache digunakan. Sama dengan masa
/// SDK Firestore memutuskan ia luar talian (kira-kira 10 saat), supaya sambungan yang perlahan
/// tidak menjadikan cache lapuk boleh ditulis lebih awal daripada bacaan sekali yang lama.
public let saatTungguPelayan = 10

public func tamatSegerak(adaSandaran: Bool, rekodDimuat: Bool) -> TamatSegerak {
    if adaSandaran { return .gunaSandaran }
    return rekodDimuat ? .tunggu : .gagal
}

/// Hari baharu (atau bulan baharu) semasa skrin terbuka: pasang semula pendengar, supaya streak,
/// log hari ini dan dokumen peserta bulan ini dikira untuk tarikh baharu. Tidak semasa simpanan atau
/// menaip; cuba lagi pada semakan seterusnya.
public func patutPasangSemula(hariPasang: String, hariIni: String, menyimpan: Bool, menaip: Bool) -> Bool {
    hariPasang != hariIni && !menyimpan && !menaip
}
