import Foundation

/// Qada automatik: solat yang tidak ditanda pada hari yang sudah selesai dalam Jejak Ibadah masuk ke
/// Qada dengan sendirinya, dan keluar semula bila ditanda. Port `lib/qadaAuto.ts`: fungsi tulen sahaja.
/// Tarikh "yyyy-MM-dd" (waktu Malaysia) dibandingkan sebagai teks. Slot ialah rawValue `Waktu.fardu`.

public struct TetapanQadaAuto: Equatable, Sendable {
    public var hidup: Bool
    public var mula: String
    public init(hidup: Bool, mula: String) { self.hidup = hidup; self.mula = mula }
}

public struct LejarQadaAuto: Codable, Equatable, Sendable {
    public var ditambah: [String: [String]]
    public var baru: [String: [String]]
    public var diselesaikanHingga: String?
    public init(ditambah: [String: [String]] = [:], baru: [String: [String]] = [:], diselesaikanHingga: String? = nil) {
        self.ditambah = ditambah; self.baru = baru; self.diselesaikanHingga = diselesaikanHingga
    }
    public static let kosong = LejarQadaAuto()
}

public struct Rancangan: Equatable, Sendable {
    public var tambah: [String: [String]]
    public var buang: [String: [String]]
    public var lejar: LejarQadaAuto
    public init(tambah: [String: [String]], buang: [String: [String]], lejar: LejarQadaAuto) {
        self.tambah = tambah; self.buang = buang; self.lejar = lejar
    }
}

/// Hari terakhir yang sudah selesai: semalam sebaik Subuh hari ini (atau 06:30 MYT jika tidak diketahui)
/// bermula, jika belum kelmarin.
public func selesaiHingga(hariIni: String, subuhHariIni: Date?, kini: Date) -> String {
    let had = subuhHariIni ?? {
        let p = hariIni.split(separator: "-").map { Int($0)! }
        let k = kalendarMYT
        return k.date(from: DateComponents(timeZone: MYT, year: p[0], month: p[1], day: p[2], hour: 6, minute: 30))!
    }()
    return tambahHari(hariIni, kini >= had ? -1 : -2)
}

private func ikutSlot(_ s: [String]) -> [String] {
    let set = Set(s)
    return SLOT.filter { set.contains($0) }
}

private func simpan(_ m: inout [String: [String]], _ d: String, _ s: [String]) {
    if !s.isEmpty { m[d] = s }
}

public func rancangQadaAuto(
    tetapan: TetapanQadaAuto?,
    lejar: LejarQadaAuto,
    logSolat: [String: [String]],
    uzur: [Uzur],
    mulaSolat: String?,
    hingga: String
) -> Rancangan {
    guard let tetapan, tetapan.hidup, let mulaSolat else {
        return Rancangan(tambah: [:], buang: [:], lejar: lejar)
    }
    let mula = tetapan.mula > mulaSolat ? tetapan.mula : mulaSolat
    func sasaran(_ d: String) -> [String] {
        if d < mula || d > hingga || uzurPada(uzur, d) != nil { return [] }
        let ditanda = Set(logSolat[d] ?? [])
        return SLOT.filter { !ditanda.contains($0) }
    }

    var tarikh = Set(lejar.ditambah.keys)
    var d = mula
    while d <= hingga { tarikh.insert(d); d = tambahHari(d, 1) }

    var tambah: [String: [String]] = [:]
    var buang: [String: [String]] = [:]
    var ditambah: [String: [String]] = [:]
    var baru: [String: [String]] = [:]
    let lama = lejar.ditambah

    for d in tarikh.sorted() {
        if d > hingga {
            // Di luar tetingkap: biarkan seperti sedia ada.
            if let l = lama[d] { ditambah[d] = l }
            continue
        }
        let sas = sasaran(d)
        let ada = Set(lama[d] ?? [])
        let sasSet = Set(sas)
        simpan(&tambah, d, sas.filter { !ada.contains($0) })
        simpan(&buang, d, ikutSlot(ada.filter { !sasSet.contains($0) }))
        simpan(&ditambah, d, sas)
    }

    let gabung = Set(lejar.baru.keys).union(tambah.keys)
    for d in gabung.sorted() {
        let keluar = Set(buang[d] ?? [])
        simpan(&baru, d, ikutSlot(((lejar.baru[d] ?? []) + (tambah[d] ?? [])).filter { !keluar.contains($0) }))
    }

    return Rancangan(tambah: tambah, buang: buang,
                     lejar: LejarQadaAuto(ditambah: ditambah, baru: baru, diselesaikanHingga: hingga))
}

public func terapkanKiraan(_ counts: [String: Int], _ initialTotal: Int, _ r: Rancangan) -> (counts: [String: Int], initialTotal: Int) {
    var hasil = counts
    for s in SLOT {
        var delta = 0
        for sl in r.tambah.values where sl.contains(s) { delta += 1 }
        for sl in r.buang.values where sl.contains(s) { delta -= 1 }
        hasil[s] = max(0, (counts[s] ?? 0) + delta)
    }
    // initialTotal bergerak ikut perubahan sebenar kiraan (kiraan tidak turun bawah 0).
    func jumlah(_ c: [String: Int]) -> Int { SLOT.reduce(0) { $0 + (c[$1] ?? 0) } }
    return (hasil, max(0, initialTotal + jumlah(hasil) - jumlah(counts)))
}

private func label(_ slot: String) -> String { slot.prefix(1).uppercased() + slot.dropFirst() }

private func tarikhPendek(_ d: String, _ bahasa: String) -> String {
    let p = d.split(separator: "-").map { Int($0)! }
    return "\(p[2]) \(BULAN_NAMA_PENDEK[bahasa == "en" ? "en" : "ms"]![p[1] - 1])"
}

public func teksNotis(baru: [String: [String]], hariIni: String, bahasa: String) -> String? {
    let n = baru.values.reduce(0) { $0 + $1.count }
    if n == 0 { return nil }
    let en = bahasa == "en"
    if n > 1 {
        return en ? "\(n) unticked prayers were added to qada." : "\(n) solat yang tidak ditanda ditambah ke qada."
    }
    guard let (d, slots) = baru.first(where: { !$0.value.isEmpty }), let slot = slots.first else { return nil }
    let semalam = d == tambahHari(hariIni, -1)
    let w = label(slot)
    if en {
        let bila = semalam ? "yesterday" : "on \(tarikhPendek(d, bahasa))"
        return "\(w) \(bila) wasn't ticked, so it was added to qada. Prayed it? Tick it in the Ibadah Tracker."
    }
    let bila = semalam ? "semalam" : "pada \(tarikhPendek(d, bahasa))"
    return "\(w) \(bila) tidak ditanda, jadi ia ditambah ke qada. Dah solat? Tandakan dalam Jejak Ibadah."
}

public func teksBuang(tarikh: String, slot: String, bahasa: String) -> String {
    let t = tarikhPendek(tarikh, bahasa)
    return bahasa == "en" ? "\(label(slot)) on \(t) removed from qada" : "\(label(slot)) \(t) dikeluarkan dari qada"
}

/// Tahun mula gelung log: tahun `mula` amalan; jika tidak boleh dibaca, tahun `hingga` (tidak pernah 0).
public func tahunMulaLog(mula: String, hingga: String) -> Int {
    Int(mula.prefix(4)) ?? Int(hingga.prefix(4)) ?? 0
}

/// Entri `buang` yang dipaparkan: tarikh yang baru ditulis dahulu, jika tiada yang terawal. Nil jika tiada.
public func pilihBuang(_ buang: [String: [String]], tarikhDitulis: String) -> (tarikh: String, slot: String)? {
    let ada = buang.filter { !$0.value.isEmpty }
    let tarikh = ada[tarikhDitulis] != nil ? tarikhDitulis : ada.keys.min()
    guard let tarikh, let slot = ada[tarikh]?.first else { return nil }
    return (tarikh, slot)
}

