import Foundation

/// Reducer tulen: skrin memanggilnya sebelum menulis ke Firestore. Bekerja pada rentetan slot web.

public struct BukanWaktuFardu: Error, Equatable { public let waktu: Waktu }

private func kunciSlot(_ s: Waktu) throws -> String {
    guard Waktu.fardu.contains(s) else { throw BukanWaktuFardu(waktu: s) }
    return s.rawValue
}

/// Seperti web: `solat` sentiasa mengikut susunan SLOT, bukan susunan ditanda.
public func togolSolat(_ log: LogHari?, _ s: Waktu) throws -> LogHari {
    let k = try kunciSlot(s)
    var asal = log ?? LogHari()
    let ada = asal.solat ?? []
    asal.solat = ada.contains(k) ? ada.filter { $0 != k } : SLOT.filter { $0 == k || ada.contains($0) }
    return asal
}

/// Seperti web `tulisZikir`: semua lima slot ditulis, dan hanya id dalam `idItem` disimpan.
/// `n` ialah bilangan item semasa.
public func togolZikir(_ log: LogHari?, _ s: Waktu, _ itemId: String, _ idItem: [String]) throws -> LogHari {
    let k = try kunciSlot(s)
    var asal = log ?? LogHari()
    var slot: [String: [String]] = [:]
    for x in SLOT { slot[x] = asal.slot?[x] ?? [] }
    let sedia = slot[k]!
    let togol = sedia.contains(itemId) ? sedia.filter { $0 != itemId } : sedia + [itemId]
    slot[k] = togol.filter { idItem.contains($0) }
    asal.slot = slot
    asal.n = idItem.count
    return asal
}

/// Tulisan tempatan yang belum disahkan menindih snapshot pelayan.
public func logEfektif(_ pelayan: LogHari?, _ tertunda: LogHari?) -> LogHari? { tertunda ?? pelayan }

/// Buang tulisan tertunda selepas berjaya, kecuali ada tulisan lebih baharu pada kunci yang sama.
public func bersihkanTertunda<K: Hashable>(_ tertunda: [K: LogHari], _ kunci: K, _ ditulis: LogHari) -> [K: LogHari] {
    guard tertunda[kunci] == ditulis else { return tertunda }
    var t = tertunda
    t[kunci] = nil
    return t
}

public func ubahJumlah(_ log: LogHari?, _ delta: Int) -> LogHari {
    var asal = log ?? LogHari()
    asal.jumlah = max(0, (asal.jumlah ?? 0) + delta)
    return asal
}

public func togolSelesai(_ log: LogHari?) -> LogHari {
    var asal = log ?? LogHari()
    asal.selesai = asal.selesai != true
    return asal
}

/// "Hari ini" sentiasa mengikut MYT, bukan zon peranti.
public func tarikhMyt(_ kini: Date = Date()) -> String {
    let c = kalendarMYT.dateComponents([.year, .month, .day], from: kini)
    return String(format: "%04d-%02d-%02d", c.year!, c.month!, c.day!)
}

/// Setiap tahun dari tahun `mula` hingga tahun semasa, supaya baki Quran yang bermula tahun lalu sepadan dengan web.
public func tahunDimuat(_ mula: String, _ hariIni: String) -> [Int] {
    guard let a = Int(mula.prefix(4)), let b = Int(hariIni.prefix(4)), a <= b else { return [] }
    return Array(a...b)
}

/// Kadar hari yang lengkap (penuh atau qada); nil jika tiada yang dijadualkan.
public func ringkasHari(_ petak: [Petak]) -> Double? {
    let perlu = petak.filter { $0 != .tiada }
    if perlu.isEmpty { return nil }
    let siap = perlu.filter { if case .penuh = $0 { return true }; if case .qada = $0 { return true }; return false }.count
    return Double(siap) / Double(perlu.count)
}
