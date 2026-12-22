import Foundation

public struct Tetapan: Codable, Equatable, Sendable {
    public var zon: String?
    public var namaZon: String?
    public var zonManual: Bool
    public var azanAktif: Bool
    public var azanWaktu: [Waktu: Bool]
    public var bahasa: String
    public var aksen: String
    public var gelap: Bool?
    public var saizTeks: String
    public var privasiDilihat: String?

    public init(
        zon: String? = nil, namaZon: String? = nil, zonManual: Bool = false,
        azanAktif: Bool = false,
        azanWaktu: [Waktu: Bool] = Tetapan.azanLalai,
        bahasa: String = "ms", aksen: String = "ungu", gelap: Bool? = nil,
        saizTeks: String = SaizTeks.lalai,
        privasiDilihat: String? = nil
    ) {
        self.zon = zon; self.namaZon = namaZon; self.zonManual = zonManual
        self.azanAktif = azanAktif; self.azanWaktu = azanWaktu
        self.bahasa = bahasa; self.aksen = aksen; self.gelap = gelap
        self.saizTeks = saizTeks
        self.privasiDilihat = privasiDilihat
    }

    public static let azanLalai: [Waktu: Bool] = Dictionary(uniqueKeysWithValues: Waktu.fardu.map { ($0, true) })
}

/// Setiap medan disimpan di kunci UserDefaults sendiri, kunci sama dengan Android.
public final class StorTetapan: @unchecked Sendable {
    enum K {
        static let zon = "msolat_zone_code"
        static let namaZon = "msolat_zone_name"
        static let manual = "msolat_manual_zone"
        static let azan = "msolat_azan_on"
        static let azanWaktu = "msolat_azan_waktu"   // [String] nama huruf besar, cth "SUBUH" (sama Android)
        static let bahasa = "msolat_bahasa"
        static let aksen = "msolat_aksen"
        static let gelap = "msolat_gelap"
        static let saizTeks = SaizTeks.kunci
        static let privasiDilihat = "msolat_privasi_dilihat"
    }

    private let defaults: UserDefaults
    private let kunci = NSLock()
    private var pelanggan: [UUID: AsyncStream<Tetapan>.Continuation] = [:]

    public init(defaults: UserDefaults) {
        self.defaults = defaults
        // Migrasi senyap ke nama rasmi zon (disimpan sekali).
        let t = bacaTanpaKunci()
        if t.namaZon != defaults.string(forKey: K.namaZon) { tulis(K.namaZon, t.namaZon) }
    }

    public func baca() -> Tetapan {
        kunci.lock(); defer { kunci.unlock() }
        return bacaTanpaKunci()
    }

    public func ubah(_ f: (inout Tetapan) -> Void) {
        kunci.lock()
        var t = bacaTanpaKunci()
        f(&t)
        tulisTanpaKunci(t)
        let semua = Array(pelanggan.values)
        kunci.unlock()
        for c in semua { c.yield(t) }
    }

    /// Aliran baharu bagi setiap pemanggil: nilai semasa dahulu, kemudian setiap perubahan melalui `ubah`.
    public func aliran() -> AsyncStream<Tetapan> {
        AsyncStream(bufferingPolicy: .bufferingNewest(1)) { c in
            let id = UUID()
            kunci.lock()
            pelanggan[id] = c
            let semasa = bacaTanpaKunci()
            kunci.unlock()
            c.yield(semasa)
            c.onTermination = { [weak self] _ in
                guard let self else { return }
                self.kunci.lock(); self.pelanggan[id] = nil; self.kunci.unlock()
            }
        }
    }

    /// Hantar nilai semasa kepada semua pelanggan. Untuk perubahan yang ditulis oleh proses lain
    /// (widget menukar zon automatik), yang tidak melalui `ubah` dalam proses ini.
    public func umumSemula() {
        kunci.lock()
        let t = bacaTanpaKunci()
        let semua = Array(pelanggan.values)
        kunci.unlock()
        for c in semua { c.yield(t) }
    }

    var bilanganPelanggan: Int {
        kunci.lock(); defer { kunci.unlock() }
        return pelanggan.count
    }

    private func bacaTanpaKunci() -> Tetapan {
        let asal = Tetapan()
        let nama = defaults.stringArray(forKey: K.azanWaktu)
        var waktu = asal.azanWaktu
        if let nama {
            let dipilih = Set(nama.compactMap { n in Waktu.allCases.first { $0.rawValue.uppercased() == n } })
            waktu = Dictionary(uniqueKeysWithValues: Waktu.fardu.map { ($0, dipilih.contains($0)) })
            for w in dipilih where waktu[w] == nil { waktu[w] = true }
        }
        let bahasa = defaults.string(forKey: K.bahasa).flatMap { $0 == "ms" || $0 == "en" ? $0 : nil } ?? asal.bahasa
        let aksen = defaults.string(forKey: K.aksen).flatMap {
            $0.trimmingCharacters(in: .whitespaces).isEmpty ? nil : $0
        } ?? asal.aksen
        return migrasiNamaZon(Tetapan(
            zon: defaults.string(forKey: K.zon),
            namaZon: defaults.string(forKey: K.namaZon),
            zonManual: defaults.object(forKey: K.manual) as? Bool ?? asal.zonManual,
            azanAktif: defaults.object(forKey: K.azan) as? Bool ?? asal.azanAktif,
            azanWaktu: waktu, bahasa: bahasa, aksen: aksen,
            gelap: defaults.object(forKey: K.gelap) as? Bool,
            saizTeks: SaizTeks.sah(defaults.string(forKey: K.saizTeks)),
            privasiDilihat: defaults.string(forKey: K.privasiDilihat)))
    }

    private func tulisTanpaKunci(_ t: Tetapan) {
        tulis(K.zon, t.zon); tulis(K.namaZon, t.namaZon)
        defaults.set(t.zonManual, forKey: K.manual)
        defaults.set(t.azanAktif, forKey: K.azan)
        defaults.set(t.azanWaktu.filter { $0.value }.keys.map { $0.rawValue.uppercased() }.sorted(), forKey: K.azanWaktu)
        defaults.set(t.bahasa, forKey: K.bahasa)
        defaults.set(t.aksen, forKey: K.aksen)
        tulis(K.gelap, t.gelap)
        defaults.set(SaizTeks.sah(t.saizTeks), forKey: K.saizTeks)
        tulis(K.privasiDilihat, t.privasiDilihat)
    }

    private func tulis(_ k: String, _ v: Any?) {
        if let v { defaults.set(v, forKey: k) } else { defaults.removeObject(forKey: k) }
    }
}
