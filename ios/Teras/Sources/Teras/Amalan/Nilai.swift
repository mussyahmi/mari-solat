import Foundation

/// Port peraturan `lib/amalan.ts`. Tarikh ialah rentetan "yyyy-MM-dd" dalam MYT.

func tarikhKeDate(_ s: String) -> Date? {
    let p = s.split(separator: "-")
    guard p.count == 3, let y = Int(p[0]), let m = Int(p[1]), let d = Int(p[2]) else { return nil }
    return kalendarMYT.date(from: DateComponents(year: y, month: m, day: d, hour: 12))
}

private func formatTarikh(_ d: Date) -> String {
    let c = kalendarMYT.dateComponents([.year, .month, .day], from: d)
    return String(format: "%04d-%02d-%02d", c.year!, c.month!, c.day!)
}

public func tambahHari(_ s: String, _ n: Int) -> String {
    let d = tarikhKeDate(s)!
    return formatTarikh(kalendarMYT.date(byAdding: .day, value: n, to: d)!)
}

/// Date.getDay(): 0 = Ahad ... 6 = Sabtu.
private func hariMinggu(_ s: String) -> Int {
    kalendarMYT.component(.weekday, from: tarikhKeDate(s)!) - 1
}

/// Adakah amalan ini perlu dibuat pada tarikh ini?
public func dijadualkan(_ a: Amalan, _ s: String, _ hijri: Hijri, uzur: [Uzur] = []) -> Bool {
    if s < a.mula { return false }
    if a.jenis == "solat" && uzurPada(uzur, s) != nil { return false }
    guard a.jenis == "jadual", let j = a.jadual else { return true }
    switch j {
    case .harian: return true
    case .hari(let h): return h.contains(hariMinggu(s))
    case .hijriTarikh(let t): return hijri.pada(s).map { t.contains($0.2) } ?? false
    case .syawal: return hijri.pada(s).map { $0.1 == SYAWAL } ?? false
    }
}

public func kadarZikir(_ log: LogHari?, _ n: Int) -> Double {
    guard let log, let slot = log.slot, n != 0 else { return 0 }
    let bil = log.n ?? n
    var ditanda = 0
    for s in SLOT { ditanda += min(slot[s]?.count ?? 0, bil) }
    return Double(ditanda) / Double(bil * SLOT.count)
}

public func slotLengkap(_ log: LogHari?, _ slot: String, _ n: Int) -> Bool {
    let bil = log?.n ?? n
    return bil > 0 && (log?.slot?[slot]?.count ?? 0) >= bil
}

public func adalahQuran(_ a: Amalan) -> Bool {
    a.jenis == "sasaran" && (a.quran == true || a.nama.range(of: "qur", options: .caseInsensitive) != nil)
}

public func adalahLalai(_ a: Amalan) -> Bool {
    a.jenis == "solat" || a.jenis == "zikir" || adalahQuran(a)
}

public func nilai(_ a: Amalan, _ log: LogTahun, dari: String, hingga: String, hariIni: String, hijri: Hijri,
                   uzur: [Uzur] = []) -> Nilaian {
    var petak: [String: Petak] = [:]
    var bakiMasuk: [String: Int] = [:]
    let mula = (a.jenis == "sasaran" && a.mula < dari) ? a.mula : dari
    let sasaran = max(a.sasaran ?? 1, 1)
    let n = a.item?.count ?? 0
    var baki = 0

    var s = mula
    while s <= hingga {
        let cur = s
        s = tambahHari(s, 1)
        let papar = cur >= dari
        let lepas = cur < hariIni
        let hari = log[cur]

        if !dijadualkan(a, cur, hijri, uzur: uzur) {
            if papar { petak[cur] = .tiada }
            continue
        }

        if a.jenis == "sasaran" {
            bakiMasuk[cur] = baki
            if cur > hariIni { if papar { petak[cur] = .kosong }; continue }
            let dibuat = hari?.jumlah ?? 0
            let lebihan = max(dibuat - sasaran, 0)
            let dilunas = min(lebihan, baki)
            baki -= dilunas
            if lepas && dibuat < sasaran && adalahQuran(a) { baki += sasaran - dibuat }

            if !papar { continue }
            if dilunas > 0 { petak[cur] = .qada(dilunas) }
            else if dibuat >= sasaran { petak[cur] = .penuh }
            else if dibuat > 0 { petak[cur] = .separa(Double(dibuat) / Double(sasaran)) }
            else { petak[cur] = lepas ? .terlepas : .kosong }
            continue
        }

        if !papar { continue }

        if a.jenis == "zikir" {
            let k = kadarZikir(hari, n)
            if k >= 1 { petak[cur] = .penuh }
            else if k > 0 { petak[cur] = .separa(k) }
            else { petak[cur] = lepas ? .terlepas : .kosong }
            continue
        }

        if a.jenis == "solat" {
            let k = Double(hari?.solat?.count ?? 0) / Double(SLOT.count)
            if k >= 1 { petak[cur] = .penuh }
            else if k > 0 { petak[cur] = .separa(k) }
            else { petak[cur] = lepas ? .terlepas : .kosong }
            continue
        }

        // jadual
        if hari?.selesai == true { petak[cur] = .penuh }
        else if a.jadual == .syawal { petak[cur] = .kosong }
        else { petak[cur] = lepas ? .terlepas : .kosong }
    }
    return Nilaian(petak: petak, bakiMasuk: bakiMasuk)
}

/// Baki terkumpul sehingga (tidak termasuk) tarikh ini.
public func bakiSebelum(_ a: Amalan, _ log: LogTahun, _ s: String, hariIni: String, hijri: Hijri) -> Int {
    if !adalahQuran(a) || s < a.mula { return 0 }
    return nilai(a, log, dari: s, hingga: s, hariIni: hariIni, hijri: hijri).bakiMasuk[s] ?? 0
}

/// Hari Syawal yang sudah berpuasa dalam tahun Hijri tarikh ini.
public func kiraSyawal(_ log: LogTahun, _ s: String, _ hijri: Hijri) -> Int {
    guard let h = hijri.pada(s) else { return 0 }
    return log.filter { t, l in
        guard l.selesai == true, let x = hijri.pada(t) else { return false }
        return x.0 == h.0 && x.1 == SYAWAL
    }.count
}

private let ABJAD = Array("0123456789abcdefghijklmnopqrstuvwxyz")
public func idBaru() -> String { String((0..<8).map { _ in ABJAD.randomElement()! }) }

private struct TeksCadangan { let quran, unit, zikir, solat: String }
private let CADANGAN_MS = TeksCadangan(quran: "Membaca Al-Quran", unit: "muka surat", zikir: "Zikir selepas solat", solat: "Solat 5 waktu")
private let CADANGAN_EN = TeksCadangan(quran: "Reading the Quran", unit: "pages", zikir: "Zikir after prayer", solat: "Five daily prayers")
private let ITEM_CADANGAN = ["Subhanallah 33x", "Alhamdulillah 33x", "Allahu Akbar 33x", "Ayatul Kursi"]

/**
 * Nama untuk dipaparkan (namaPapar web): amalan permulaan yang namanya masih salah satu daripada
 * tiga nama permulaan, dalam mana-mana bahasa, dipaparkan dalam bahasa semasa. Nama lain kekal.
 * Tidak mengubah yang disimpan.
 */
public func namaPapar(_ a: Amalan, bahasa: String) -> String { namaPapar(a.nama, bahasa: bahasa) }

public func namaPapar(_ nama: String, bahasa: String) -> String {
    let n = nama.trimmingCharacters(in: .whitespacesAndNewlines)
    let sasaran = bahasa == "en" ? CADANGAN_EN : CADANGAN_MS
    for (ms, en, sedia) in [(CADANGAN_MS.quran, CADANGAN_EN.quran, sasaran.quran),
                            (CADANGAN_MS.zikir, CADANGAN_EN.zikir, sasaran.zikir),
                            (CADANGAN_MS.solat, CADANGAN_EN.solat, sasaran.solat)] where n == ms || n == en {
        return sedia
    }
    return nama
}

/// Cadangan untuk permulaan; id kosong (Firestore menetapkannya).
public func cadangan(hariIni: String, bahasa: String) -> [Amalan] {
    let t = bahasa == "en" ? CADANGAN_EN : CADANGAN_MS
    return [
        Amalan(id: "", nama: t.solat, jenis: "solat", warna: 2, mula: hariIni, susunan: 0),
        Amalan(id: "", nama: t.zikir, jenis: "zikir", item: ITEM_CADANGAN.map { ItemZikir(id: idBaru(), nama: $0) },
               warna: 1, mula: hariIni, susunan: 1),
        Amalan(id: "", nama: t.quran, jenis: "sasaran", sasaran: 1, unit: t.unit, quran: true, warna: 0,
               mula: hariIni, susunan: 2),
    ]
}

/// Amalan lalai yang belum ada, dengan `susunan` seperti `lib/amalan-lalai.ts`.
public func lalaiYangPerlu(_ sedia: [Amalan], hariIni: String, bahasa: String) -> [Amalan] {
    let perlu = cadangan(hariIni: hariIni, bahasa: bahasa).filter { c in
        switch c.jenis {
        case "solat": return !sedia.contains { $0.jenis == "solat" }
        case "zikir": return !sedia.contains { $0.jenis == "zikir" }
        default: return !sedia.contains { adalahQuran($0) }
        }
    }
    let atas = min(0, sedia.map(\.susunan).min() ?? 0) - perlu.count
    return perlu.enumerated().map { i, c in
        var x = c
        x.susunan = atas + i
        return x
    }
}

private let UNIT_DIKENALI: [(ms: String, en: [String])] = [
    ("muka surat", ["page", "pages"]),
    ("kali", ["time", "times"]),
    ("juzuk", ["juz", "juz"]),
    ("ayat", ["verse", "verses"]),
]

public func unitPapar(_ unit: String?, bahasa: String, n: Int = 2) -> String {
    let u = (unit ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
    let low = u.lowercased()
    guard let kenal = UNIT_DIKENALI.first(where: { $0.ms == low || $0.en.contains(low) }) else { return u }
    return bahasa == "ms" ? kenal.ms : kenal.en[n == 1 ? 0 : 1]
}

public func susunAmalan(_ senarai: [Amalan]) -> [Amalan] {
    func pangkat(_ a: Amalan) -> Int { a.jenis == "solat" ? 0 : a.jenis == "zikir" ? 1 : 2 }
    // Isihan stabil secara eksplisit: pangkat, kemudian susunan, kemudian kedudukan asal.
    return senarai.enumerated().sorted {
        let (a, b) = ($0.element, $1.element)
        if pangkat(a) != pangkat(b) { return pangkat(a) < pangkat(b) }
        if a.susunan != b.susunan { return a.susunan < b.susunan }
        return $0.offset < $1.offset
    }.map(\.element)
}
