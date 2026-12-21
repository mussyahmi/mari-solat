import Foundation

/// Port `lib/ringkasan.ts`: julat, tajuk, streak dan kiraan Pencapaian. Tarikh "yyyy-MM-dd" dalam MYT.

public enum Paparan: String, Sendable { case minggu, bulan, tahun }

private let BULAN_NAMA: [String: [String]] = [
    "ms": ["Januari", "Februari", "Mac", "April", "Mei", "Jun", "Julai", "Ogos", "September", "Oktober", "November", "Disember"],
    "en": ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"],
]
private let BULAN_NAMA_PENDEK: [String: [String]] = [
    "ms": ["Jan", "Feb", "Mac", "Apr", "Mei", "Jun", "Jul", "Ogs", "Sep", "Okt", "Nov", "Dis"],
    "en": ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"],
]

private func bahagian(_ s: String) -> (y: Int, m: Int, d: Int) {
    let p = s.split(separator: "-").map { Int($0)! }
    return (p[0], p[1], p[2])
}

private func tarikhStr(_ y: Int, _ m: Int, _ d: Int) -> String {
    String(format: "%04d-%02d-%02d", y, m, d)
}

public func julat(_ p: Paparan, anjakan: Int, hariIni: String) -> (dari: String, hingga: String) {
    let t = bahagian(hariIni)
    switch p {
    case .minggu:
        let hari = kalendarMYT.component(.weekday, from: tarikhKeDate(hariIni)!) - 1
        let isnin = tambahHari(hariIni, -((hari + 6) % 7) - anjakan * 7)
        return (isnin, tambahHari(isnin, 6))
    case .bulan:
        let awal = kalendarMYT.date(from: DateComponents(year: t.y, month: t.m - anjakan, day: 1, hour: 12))!
        let c = kalendarMYT.dateComponents([.year, .month], from: awal)
        let hariBulan = kalendarMYT.range(of: .day, in: .month, for: awal)!.count
        return (tarikhStr(c.year!, c.month!, 1), tarikhStr(c.year!, c.month!, hariBulan))
    case .tahun:
        let y = t.y - anjakan
        return ("\(String(format: "%04d", y))-01-01", "\(String(format: "%04d", y))-12-31")
    }
}

public func tajukJulat(_ p: Paparan, dari: String, hingga: String, bahasa: String) -> String {
    let b = bahasa == "en" ? "en" : "ms"
    let a = bahagian(dari), z = bahagian(hingga)
    switch p {
    case .tahun: return String(a.y)
    case .bulan: return "\(BULAN_NAMA[b]![a.m - 1]) \(a.y)"
    case .minggu:
        let pendek = BULAN_NAMA_PENDEK[b]!
        return "\(a.d) \(pendek[a.m - 1]) \u{2013} \(z.d) \(pendek[z.m - 1])"
    }
}

public func lengkap(_ p: Petak?) -> Bool {
    switch p {
    case .penuh?, .qada?: return true
    default: return false
    }
}

public func berturut(_ a: Amalan, _ log: LogTahun, hariIni: String, hijri: Hijri, uzur: [Uzur]) -> Int {
    let had = tambahHari(hariIni, -400)
    let dari = had < a.mula ? a.mula : had
    let petak = nilai(a, log, dari: dari, hingga: hariIni, hariIni: hariIni, hijri: hijri, uzur: uzur).petak
    var n = 0
    var s = hariIni
    while s >= dari {
        defer { s = tambahHari(s, -1) }
        guard let p = petak[s], p != .tiada else { continue }
        if lengkap(p) { n += 1 }
        else if s == hariIni { continue }
        else { break }
    }
    return n
}

public func keseluruhan(_ petak: [[String: Petak]], dari: String, hingga: String, hariIni: String) -> [String: Petak] {
    var hasil: [String: Petak] = [:]
    var s = dari
    while s <= hingga {
        defer { s = tambahHari(s, 1) }
        let hari = petak.compactMap { $0[s] }.filter { $0 != .tiada }
        if hari.isEmpty { hasil[s] = .tiada; continue }
        var jumlah = 0.0
        for p in hari {
            if lengkap(p) { jumlah += 1 }
            else if case .separa(let k) = p { jumlah += k }
        }
        let skor = jumlah / Double(hari.count)
        if skor >= 1 {
            let ada = hari.contains { if case .qada = $0 { return true } else { return false } }
            hasil[s] = ada ? .qada(0) : .penuh
        } else if skor > 0 {
            hasil[s] = .separa(skor)
        } else {
            hasil[s] = s < hariIni ? .terlepas : .kosong
        }
    }
    return hasil
}

public func kira(_ petak: [String: Petak], hariIni: String) -> (perlu: Int, siap: Int) {
    var perlu = 0, siap = 0
    for (s, p) in petak {
        if p == .tiada || s > hariIni { continue }
        if s == hariIni && !lengkap(p) { continue }
        perlu += 1
        if lengkap(p) { siap += 1 }
    }
    return (perlu, siap)
}

public func kadarSimpan(_ baris: [(perlu: Int, siap: Int)]) -> Int {
    let perlu = baris.reduce(0) { $0 + $1.perlu }
    let siap = baris.reduce(0) { $0 + $1.siap }
    guard perlu > 0 else { return 0 }
    return Int((Double(siap) / Double(perlu) * 100).rounded(.toNearestOrAwayFromZero))
}
