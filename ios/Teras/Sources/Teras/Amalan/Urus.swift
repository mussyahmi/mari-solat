import Foundation

/// Logik tulen pengurusan amalan (cermin `BorangAmalan.tsx` dan fungsi simpan/padam/alih di
/// `app/amalan/page.tsx`): draf borang, pengesahan, dokumen yang disimpan, susunan semula.

public struct DrafAmalan: Equatable, Sendable {
    public var nama: String
    public var jenis: String // sasaran | solat | zikir | jadual
    public var sasaran: Int?
    public var unit: String
    public var item: [ItemZikir]
    public var jadual: Jadual
    public var mula: String
    public var warna: Int?

    public init(nama: String = "", jenis: String = "sasaran", sasaran: Int? = 1, unit: String,
                item: [ItemZikir] = [], jadual: Jadual = .hari([1, 4]), mula: String, warna: Int? = nil) {
        self.nama = nama; self.jenis = jenis; self.sasaran = sasaran; self.unit = unit
        self.item = item; self.jadual = jadual; self.mula = mula; self.warna = warna
    }

    /// Amalan baru: sasaran 1, unit lalai, bermula hari ini, tanpa warna dipilih (seperti web).
    public static func baru(hariIni: String, unitLalai: String) -> DrafAmalan {
        DrafAmalan(unit: unitLalai, mula: hariIni)
    }

    /// Untuk diubah. Warna ialah `warnaAmalan` web (warna atau susunan), dalam 0...5.
    public static func dari(_ a: Amalan, unitLalai: String) -> DrafAmalan {
        DrafAmalan(nama: a.nama, jenis: a.jenis, sasaran: a.sasaran, unit: a.unit ?? "",
                   item: a.item ?? [], jadual: a.jadual ?? .hari([1, 4]), mula: a.mula,
                   warna: (((a.warna ?? a.susunan) % 6) + 6) % 6)
    }
}

/// Draf boleh disimpan: nama tidak kosong; sasaran >= 1; zikir ada item; jadual ada hari/tarikh.
public func sahDraf(_ d: DrafAmalan) -> Bool {
    guard !d.nama.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return false }
    if d.jenis == "sasaran", (d.sasaran ?? 0) < 1 { return false }
    if d.jenis == "zikir", d.item.isEmpty { return false }
    if d.jenis == "jadual" {
        switch d.jadual {
        case .hari(let h): return !h.isEmpty
        case .hijriTarikh(let t): return !t.isEmpty
        case .syawal, .harian: return true
        }
    }
    return true
}

/// Dokumen amalan yang disimpan, seperti `simpan` web: hanya medan jenis itu. `asal` (jika ada)
/// mengekalkan `quran` dan `penanda` supaya mengubah amalan Al-Quran tidak menghilangkannya.
public func amalanDariDraf(_ d: DrafAmalan, id: String, susunan: Int, unitGanti: String, asal: Amalan? = nil) -> Amalan {
    var a = Amalan(id: id, nama: d.nama.trimmingCharacters(in: .whitespacesAndNewlines), jenis: d.jenis,
                   mula: d.mula, susunan: susunan)
    // Warna disimpan sekarang (warna dipilih, atau warna semasa amalan lama, atau susunan) supaya
    // menyusun semula tidak menukar warnanya (seperti web).
    a.warna = d.warna ?? (asal.map { (((($0.warna ?? $0.susunan) % 6) + 6) % 6) } ?? susunan)
    switch d.jenis {
    case "sasaran":
        a.sasaran = d.sasaran
        let u = d.unit.trimmingCharacters(in: .whitespacesAndNewlines)
        a.unit = u.isEmpty ? unitGanti : u
    case "zikir": a.item = d.item
    case "jadual": a.jadual = d.jadual
    default: break
    }
    if let asal {
        a.quran = asal.quran == true ? true : nil
        a.penanda = asal.penanda
    }
    return a
}

/// `susunan` bagi amalan baru: selepas yang terakhir.
public func susunanBaru(_ senarai: [Amalan]) -> Int {
    senarai.reduce(0) { max($0, $1.susunan + 1) }
}

/// Tambah item zikir baru (nama dipangkas); nama kosong tidak menambah.
public func tambahItemZikir(_ item: [ItemZikir], nama: String, id: String = idBaru()) -> [ItemZikir] {
    let n = nama.trimmingCharacters(in: .whitespacesAndNewlines)
    return n.isEmpty ? item : item + [ItemZikir(id: id, nama: n)]
}

/// Tukar item `i` dengan jirannya; di luar julat tiada perubahan.
public func alihItemZikir(_ item: [ItemZikir], _ i: Int, _ arah: Int) -> [ItemZikir] {
    let j = i + arah
    guard item.indices.contains(i), item.indices.contains(j), abs(arah) == 1 else { return item }
    var b = item
    b.swapAt(i, j)
    return b
}

/// Pilihan "Bila" dan nilai lalainya: hari [1, 4], hijri [13, 14, 15].
public func jadualBaru(_ jenis: String) -> Jadual {
    switch jenis {
    case "hari": return .hari([1, 4])
    case "hijri": return .hijriTarikh([13, 14, 15])
    case "syawal": return .syawal
    default: return .harian
    }
}

/// Togol hari dalam minggu (hari dikekalkan mengikut susunan klik, seperti web).
public func togolNilai(_ senarai: [Int], _ n: Int) -> [Int] {
    senarai.contains(n) ? senarai.filter { $0 != n } : senarai + [n]
}

/* ── Senarai "Amalan saya" ─────────────────────────────────────── */

/// Amalan lalai (Solat, Zikir, Al-Quran) disemat di atas; tiada anak panah.
public func amalanDisemat(_ a: Amalan) -> Bool { adalahLalai(a) }
/// Naik dimatikan bagi indeks <= 2 (seperti web).
public func bolehNaik(_ i: Int) -> Bool { i > 2 }
public func bolehTurun(_ i: Int, jumlah: Int) -> Bool { i < jumlah - 1 }
/// Hanya amalan bukan lalai boleh dipadam.
public func bolehPadam(_ a: Amalan) -> Bool { !adalahLalai(a) }

/// Amalan lama tanpa `warna` dalam pasangan yang ditukar: id ke warna semasa (`warna ?? susunan`),
/// ditulis bersama `susunan` baharu supaya menyusun tidak menukar warnanya.
public func warnaDikekalkan(_ tersusun: [Amalan], _ i: Int, _ arah: Int) -> [String: Int] {
    let j = i + arah
    guard tersusun.indices.contains(i), tersusun.indices.contains(j) else { return [:] }
    var hasil: [String: Int] = [:]
    for a in [tersusun[i], tersusun[j]] where a.warna == nil { hasil[a.id] = ((a.susunan % 6) + 6) % 6 }
    return hasil
}

/// Tukar `susunan` amalan ke-`i` dengan jirannya dalam senarai tersusun (`susunAmalan`).
/// Hasil: id ke `susunan` baharu. Jika kedua-duanya berkongsi nombor, jiran digerakkan
/// satu langkah supaya tertib benar-benar bertukar. Nil jika di luar julat.
public func tukarSusunan(_ tersusun: [Amalan], _ i: Int, _ arah: Int) -> [String: Int]? {
    let j = i + arah
    guard abs(arah) == 1, tersusun.indices.contains(i), tersusun.indices.contains(j) else { return nil }
    let a = tersusun[i], b = tersusun[j]
    var hasil = [a.id: b.susunan, b.id: a.susunan]
    if a.susunan == b.susunan { hasil[b.id] = a.susunan - arah }
    return hasil
}
