import Foundation

/// Simpan waktu solat sebulan-sebulan di cakera supaya aplikasi berfungsi tanpa rangkaian.
/// Badan mentah API disimpan; ia di-parse dengan `binaBulan` semasa dibaca.
public actor StorWaktu {
    private let akar: URL
    private let ambilBulan: @Sendable (String, Int, Int) async throws -> Data
    private var sibuk = false
    private var menunggu: [CheckedContinuation<Void, Never>] = []

    public init(akar: URL, ambilBulan: @escaping @Sendable (String, Int, Int) async throws -> Data) {
        self.akar = akar
        self.ambilBulan = ambilBulan
    }

    private var dir: URL { akar.appendingPathComponent("waktu", isDirectory: true) }
    private var failZon: URL { dir.appendingPathComponent("zon-terakhir") }

    private func fail(_ zon: String, _ tahun: Int, _ bulan: Int) -> URL {
        dir.appendingPathComponent(String(format: "%@-%04d-%02d.json", zon, tahun, bulan))
    }

    /// Satu penulis pada satu masa: actor boleh disusup masuk semasa `await`, jadi kunci sendiri.
    private func kunci() async {
        if sibuk { await withCheckedContinuation { menunggu.append($0) } }
        else { sibuk = true }
    }

    private func lepas() {
        if menunggu.isEmpty { sibuk = false } else { menunggu.removeFirst().resume() }
    }

    /// Ambil bulan ini dan bulan depan. True jika ada yang baharu disimpan.
    public func segarkan(zon: String, kini: Date) async throws -> Bool {
        await kunci()
        defer { lepas() }
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let k = kalendarMYT
        let c = k.dateComponents([.year, .month], from: kini)
        let tahun = c.year!, bulan = c.month!
        let depan = k.date(byAdding: .month, value: 1, to: k.date(from: DateComponents(year: tahun, month: bulan, day: 1))!)!
        let d = k.dateComponents([.year, .month], from: depan)

        let zonBerubah = (try? String(contentsOf: failZon, encoding: .utf8)) != zon
        var baharu = false
        let iniBerjaya = await muat(zon, tahun, bulan, paksa: zonBerubah)
        if iniBerjaya.ada, (try? tulis(failZon, Data(zon.utf8))) != nil, iniBerjaya.baharu { baharu = true }
        let depanBerjaya = await muat(zon, d.year!, d.month!, paksa: false)
        if depanBerjaya.baharu { baharu = true }
        return baharu
    }

    /// Pastikan hari itu ada di cakera; ambil bulannya hanya jika hari itu tiada.
    public func pastikan(zon: String, tarikh: String) async -> Bool {
        if hari(zon: zon, tarikh: tarikh) != nil { return true }
        await kunci()
        defer { lepas() }
        guard let (t, b) = Self.tahunBulan(tarikh) else { return false }
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        _ = await muat(zon, t, b, paksa: false)
        return hari(zon: zon, tarikh: tarikh) != nil
    }

    private func muat(_ zon: String, _ tahun: Int, _ bulan: Int, paksa: Bool) async -> (ada: Bool, baharu: Bool) {
        let f = fail(zon, tahun, bulan)
        if !paksa && FileManager.default.fileExists(atPath: f.path) { return (true, false) }
        do {
            let badan = try await ambilBulan(zon, tahun, bulan)
            _ = try binaBulan(badan) // sahkan sebelum menulis
            try tulis(f, badan)
            return (true, true)
        } catch {
            return (false, false)
        }
    }

    private func tulis(_ f: URL, _ isi: Data) throws {
        // Nama sementara unik supaya dua penulis tidak berkongsi satu fail.
        let sementara = f.deletingLastPathComponent()
            .appendingPathComponent("\(f.lastPathComponent).\(UUID().uuidString).tmp")
        try isi.write(to: sementara)
        do {
            if FileManager.default.fileExists(atPath: f.path) {
                _ = try FileManager.default.replaceItemAt(f, withItemAt: sementara)
            } else {
                try FileManager.default.moveItem(at: sementara, to: f)
            }
        } catch {
            try? FileManager.default.removeItem(at: sementara)
            throw error
        }
    }

    private static func tahunBulan(_ tarikh: String) -> (Int, Int)? {
        let p = tarikh.split(separator: "-")
        guard p.count == 3, let t = Int(p[0]), let b = Int(p[1]) else { return nil }
        return (t, b)
    }

    private func baca(_ zon: String, _ tahun: Int, _ bulan: Int) -> [WaktuHari] {
        guard let d = try? Data(contentsOf: fail(zon, tahun, bulan)),
              let h = try? binaBulan(d) else { return [] }
        return h
    }

    /// Baca cakera sahaja.
    public func hari(zon: String, tarikh: String) -> WaktuHari? {
        guard let (t, b) = Self.tahunBulan(tarikh) else { return nil }
        return baca(zon, t, b).first { $0.tarikh == tarikh }
    }

    /// `bilangan` hari bermula `dari`, merentas fail bulan.
    public func julat(zon: String, dari: String, bilangan: Int) -> [WaktuHari] {
        let k = kalendarMYT
        let f = DateFormatter()
        f.calendar = k; f.timeZone = MYT
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        guard bilangan > 0, let mula = f.date(from: dari),
              let tamat = k.date(byAdding: .day, value: bilangan, to: mula) else { return [] }
        let akhir = f.string(from: tamat) // eksklusif
        var hasil: [WaktuHari] = []
        var bulanIni = k.date(from: k.dateComponents([.year, .month], from: mula))!
        while f.string(from: bulanIni) < akhir {
            let c = k.dateComponents([.year, .month], from: bulanIni)
            hasil += baca(zon, c.year!, c.month!)
            bulanIni = k.date(byAdding: .month, value: 1, to: bulanIni)!
        }
        return hasil.filter { $0.tarikh >= dari && $0.tarikh < akhir }.sorted { $0.tarikh < $1.tarikh }
    }
}
