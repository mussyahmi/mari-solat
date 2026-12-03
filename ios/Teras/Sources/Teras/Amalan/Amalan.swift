import Foundation

/// Cermin jenis `lib/amalan.ts`. Nama slot ialah rentetan web.
public let SLOT = ["subuh", "zohor", "asar", "maghrib", "isyak"]
public let SYAWAL = 10
public let SASARAN_SYAWAL = 6

public struct ItemZikir: Equatable, Sendable {
    public var id: String
    public var nama: String
    public init(id: String, nama: String) { self.id = id; self.nama = nama }
}

public enum Jadual: Equatable, Sendable {
    case harian
    /// 0 = Ahad ... 6 = Sabtu, seperti Date.getDay().
    case hari([Int])
    /// Hari bulan Hijri, cth. [13, 14, 15].
    case hijriTarikh([Int])
    case syawal
}

public struct Penanda: Equatable, Sendable {
    public var surah: Int
    public var ayat: Int
    public init(surah: Int, ayat: Int) { self.surah = surah; self.ayat = ayat }
}

public struct Amalan: Equatable, Sendable {
    public var id: String
    public var nama: String
    public var jenis: String // sasaran | zikir | solat | jadual
    public var sasaran: Int?
    public var unit: String?
    public var item: [ItemZikir]?
    public var jadual: Jadual?
    public var penanda: Penanda?
    public var quran: Bool?
    public var warna: Int?
    public var mula: String
    public var susunan: Int

    public init(id: String, nama: String, jenis: String, sasaran: Int? = nil, unit: String? = nil,
                item: [ItemZikir]? = nil, jadual: Jadual? = nil, penanda: Penanda? = nil,
                quran: Bool? = nil, warna: Int? = nil, mula: String, susunan: Int) {
        self.id = id; self.nama = nama; self.jenis = jenis; self.sasaran = sasaran; self.unit = unit
        self.item = item; self.jadual = jadual; self.penanda = penanda; self.quran = quran
        self.warna = warna; self.mula = mula; self.susunan = susunan
    }
}

public struct LogHari: Equatable, Sendable {
    public var jumlah: Int?
    public var slot: [String: [String]]?
    public var n: Int?
    public var selesai: Bool?
    public var solat: [String]?

    public init(jumlah: Int? = nil, slot: [String: [String]]? = nil, n: Int? = nil,
                selesai: Bool? = nil, solat: [String]? = nil) {
        self.jumlah = jumlah; self.slot = slot; self.n = n; self.selesai = selesai; self.solat = solat
    }
}

public typealias LogTahun = [String: LogHari]

public enum Petak: Equatable, Sendable {
    case tiada, kosong, terlepas
    case separa(Double)
    case penuh
    case qada(Int)
}

public struct Nilaian: Equatable, Sendable {
    public var petak: [String: Petak]
    public var bakiMasuk: [String: Int]
}

/* ── Pemetaan Firestore ───────────────────────────────────────────── */

/// Terima Int, Int64, Double atau NSNumber; bukan Bool.
private func int(_ x: Any?) -> Int? {
    guard let x else { return nil }
    if let b = x as? NSNumber, CFGetTypeID(b) == CFBooleanGetTypeID() { return nil }
    if let i = x as? Int { return i }
    if let n = x as? NSNumber {
        if CFGetTypeID(n) == CFBooleanGetTypeID() { return nil }
        return intTepu(n.doubleValue)
    }
    if let d = x as? Double { return intTepu(d) }
    return nil
}

/// Pangkas ke arah sifar dan tepu pada had Int seperti `Double.toInt()` Kotlin (`Int(d)` akan ranap
/// bagi nilai di luar julat). Bukan nombor terhingga = nil.
func intTepu(_ d: Double) -> Int? {
    guard d.isFinite else { return nil }
    if d >= Double(Int.max) { return Int.max }
    if d <= Double(Int.min) { return Int.min }
    return Int(d)
}

private func senaraiInt(_ x: Any?) -> [Int] { (x as? [Any])?.compactMap(int) ?? [] }
private func senaraiString(_ x: Any?) -> [String]? { (x as? [Any])?.compactMap { $0 as? String } }

private func bool(_ x: Any?) -> Bool? {
    guard let n = x as? NSNumber, CFGetTypeID(n) == CFBooleanGetTypeID() else { return x as? Bool }
    return n.boolValue
}

private func jadualDariPeta(_ m: [String: Any]) -> Jadual? {
    switch m["jenis"] as? String {
    case "harian": return .harian
    case "hari": return .hari(senaraiInt(m["hari"]))
    case "hijri": return .hijriTarikh(senaraiInt(m["tarikh"]))
    case "syawal": return .syawal
    default: return nil
    }
}

extension Amalan {
    public static func dariPeta(id: String, _ m: [String: Any]) -> Amalan {
        var penanda: Penanda?
        if let p = m["penanda"] as? [String: Any], let s = int(p["surah"]), let a = int(p["ayat"]) {
            penanda = Penanda(surah: s, ayat: a)
        }
        let item = (m["item"] as? [Any])?.compactMap { e -> ItemZikir? in
            guard let x = e as? [String: Any] else { return nil }
            return ItemZikir(id: x["id"] as? String ?? "", nama: x["nama"] as? String ?? "")
        }
        return Amalan(
            id: id,
            nama: m["nama"] as? String ?? "",
            jenis: m["jenis"] as? String ?? "sasaran",
            sasaran: int(m["sasaran"]),
            unit: m["unit"] as? String,
            item: item,
            jadual: (m["jadual"] as? [String: Any]).flatMap(jadualDariPeta),
            penanda: penanda,
            quran: bool(m["quran"]),
            warna: int(m["warna"]),
            mula: m["mula"] as? String ?? "",
            susunan: int(m["susunan"]) ?? 0
        )
    }

    /// Nil jika dokumen tiada `jenis` atau `mula` kosong (jangan ranap).
    public static func dariDokumen(id: String, _ m: [String: Any]) -> Amalan? {
        guard m["jenis"] is String else { return nil }
        guard let mula = m["mula"] as? String, !mula.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return nil }
        return dariPeta(id: id, m)
    }

    /// Dokumen amalan seperti web: tanpa `id` dan tanpa medan nil.
    public func kePeta() -> [String: Any] {
        var m: [String: Any] = ["nama": nama, "jenis": jenis]
        if let sasaran { m["sasaran"] = sasaran }
        if let unit { m["unit"] = unit }
        if let item { m["item"] = item.map { ["id": $0.id, "nama": $0.nama] } }
        if let jadual {
            switch jadual {
            case .harian: m["jadual"] = ["jenis": "harian"] as [String: Any]
            case .hari(let h): m["jadual"] = ["jenis": "hari", "hari": h] as [String: Any]
            case .hijriTarikh(let t): m["jadual"] = ["jenis": "hijri", "tarikh": t] as [String: Any]
            case .syawal: m["jadual"] = ["jenis": "syawal"] as [String: Any]
            }
        }
        if let penanda { m["penanda"] = ["surah": penanda.surah, "ayat": penanda.ayat] }
        if let quran { m["quran"] = quran }
        if let warna { m["warna"] = warna }
        m["mula"] = mula
        m["susunan"] = susunan
        return m
    }
}

extension LogHari {
    public static func dariPeta(_ m: [String: Any]) -> LogHari {
        var slot: [String: [String]]?
        if let s = m["slot"] as? [String: Any] {
            var d: [String: [String]] = [:]
            for (k, v) in s { d[k] = senaraiString(v) ?? [] }
            slot = d
        }
        return LogHari(jumlah: int(m["jumlah"]), slot: slot, n: int(m["n"]),
                       selesai: bool(m["selesai"]), solat: senaraiString(m["solat"]))
    }

    /// Medan nil tidak ditulis: jangan tulis null yang web tidak tulis.
    public func kePeta() -> [String: Any] {
        var m: [String: Any] = [:]
        if let jumlah { m["jumlah"] = jumlah }
        if let slot { m["slot"] = slot }
        if let n { m["n"] = n }
        if let selesai { m["selesai"] = selesai }
        if let solat { m["solat"] = solat }
        return m
    }
}
