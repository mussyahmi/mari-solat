import Foundation

/// Butiran kad Hari ini, sama dengan `app/amalan/page.tsx` dan `components/SenaraiSolat.tsx`.

/// Tarikh paling awal yang boleh dilayari: `mula` terawal antara amalan, atau hari ini (web `awalRekod`).
public func awalNavigasi(_ senarai: [Amalan], hariIni: String) -> String {
    senarai.reduce(hariIni) { $1.mula < $0 ? $1.mula : $0 }
}

/// Menanda solat yang waktunya belum masuk hari ini ditolak. Hari lepas dan hari tanpa data waktu dibenarkan.
public func solatBelumMasuk(_ w: Waktu, masa: [Waktu: Date], kini: Date, dipilih: String, hariIni: String) -> Bool {
    guard dipilih == hariIni, let m = masa[w] else { return false }
    return m > kini
}

/// Waktu fardu yang sedang berjalan (`slotSemasa` web): Subuh hingga Syuruk, kemudian setiap waktu hingga yang berikutnya.
public func waktuSemasa(_ masa: [Waktu: Date], kini: Date) -> Waktu? {
    func sudah(_ w: Waktu) -> Bool { masa[w].map { kini >= $0 } ?? false }
    guard masa[.subuh] != nil, masa[.syuruk] != nil, masa[.zohor] != nil, masa[.asar] != nil,
          masa[.maghrib] != nil, masa[.isyak] != nil else { return nil }
    if sudah(.isyak) { return .isyak }
    if sudah(.maghrib) { return .maghrib }
    if sudah(.asar) { return .asar }
    if sudah(.zohor) { return .zohor }
    if sudah(.subuh) && !sudah(.syuruk) { return .subuh }
    return nil
}

/// Amalan bukan Solat yang tidak dijadualkan pada hari ini dipaparkan pudar, bukan disembunyikan.
public func pudarPada(_ a: Amalan, _ s: String, _ hijri: Hijri, uzur: [Uzur] = []) -> Bool {
    a.jenis != "solat" && !dijadualkan(a, s, hijri, uzur: uzur)
}

public struct KemajuanSasaran: Equatable, Sendable {
    /// Sasaran + baki.
    public let perlu: Int
    /// Bar kemajuan 0...1 ke arah `perlu`.
    public let kadar: Double
    public let siap: Bool
    /// Melebihi sasaran biasa tetapi baki belum langsai: bar berwarna amaran.
    public let amaran: Bool
    /// Baris "Perlu n unit · ..." dipaparkan apabila ada baki dan belum siap.
    public let tunjukPerlu: Bool
}

public func kemajuanSasaran(sasaran: Int, baki: Int, dibuat: Int) -> KemajuanSasaran {
    let perlu = sasaran + baki
    let siap = dibuat >= perlu
    let kadar = perlu > 0 ? min(Double(dibuat) / Double(perlu), 1) : 0
    return KemajuanSasaran(perlu: perlu, kadar: kadar, siap: siap,
                           amaran: baki > 0 && dibuat > sasaran, tunjukPerlu: baki > 0 && !siap)
}

/// "n / 6 hari Syawal ini": hanya bagi amalan jadual Syawal; nil bagi yang lain.
public func barisSyawal(_ a: Amalan, _ log: LogTahun, _ s: String, _ hijri: Hijri) -> Int? {
    guard a.jenis == "jadual", a.jadual == .syawal else { return nil }
    return kiraSyawal(log, s, hijri)
}
