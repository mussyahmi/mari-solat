import Foundation

/// Satu zikir dalam tasbih.json (sumber: lib/tasbih.ts web). `target` 0 = kiraan bebas.
public struct PresetTasbih: Codable, Equatable, Sendable {
    public let id: String
    public let name: String
    public let arabic: String?
    public let target: Int

    public init(id: String, name: String, arabic: String?, target: Int) {
        self.id = id; self.name = name; self.arabic = arabic; self.target = target
    }
}

private struct FailPreset: Decodable { let presets: [PresetTasbih] }

/// Senarai zikir daripada tasbih.json: `{ "presets": [...] }`.
public func muatPreset(_ data: Data) throws -> [PresetTasbih] {
    try JSONDecoder().decode(FailPreset.self, from: data).presets
}

/// Kiraan tasbih tersimpan: zikir aktif, kiraan dan pusingan bagi setiap zikir. Kunci JSON
/// `active`, `counts`, `cycles` sama dengan bentuk simpanan web (msolat_tasbih_v1).
public struct KeadaanTasbih: Codable, Equatable, Sendable {
    public var aktif: String
    public var kiraan: [String: Int]
    public var pusingan: [String: Int]

    public init(aktif: String = "selawat", kiraan: [String: Int] = [:], pusingan: [String: Int] = [:]) {
        self.aktif = aktif; self.kiraan = kiraan; self.pusingan = pusingan
    }

    private enum CodingKeys: String, CodingKey { case aktif = "active", kiraan = "counts", pusingan = "cycles" }

    /// Medan yang tiada guna lalai (seperti `loadState` web); jenis yang salah gagal.
    public init(from d: Decoder) throws {
        let c = try d.container(keyedBy: CodingKeys.self)
        aktif = try c.decodeIfPresent(String.self, forKey: .aktif) ?? "selawat"
        kiraan = try c.decodeIfPresent([String: Int].self, forKey: .kiraan) ?? [:]
        pusingan = try c.decodeIfPresent([String: Int].self, forKey: .pusingan) ?? [:]
    }

    /// +1 pada zikir aktif. Mencapai sasaran: kiraan kembali 0, pusingan +1 dan hasilnya true.
    public mutating func tambah(presets: [PresetTasbih]) -> Bool {
        let sasaran = presets.first { $0.id == aktif }?.target ?? 0
        let seterusnya = kiraan[aktif, default: 0] + 1
        if sasaran > 0 && seterusnya >= sasaran {
            kiraan[aktif] = 0
            pusingan[aktif, default: 0] += 1
            return true
        }
        kiraan[aktif] = seterusnya
        return false
    }

    /// -1 pada zikir aktif, tidak kurang dari 0.
    public mutating func tolak() {
        let k = kiraan[aktif, default: 0]
        if k > 0 { kiraan[aktif] = k - 1 }
    }

    /// Kosongkan kiraan dan pusingan zikir aktif sahaja.
    public mutating func kosongkan() {
        kiraan[aktif] = 0
        pusingan[aktif] = 0
    }

    /// Pulihkan daripada data tersimpan; tiada atau rosak jatuh ke Selawat dengan sifar.
    public static func pulih(_ data: Data?) -> KeadaanTasbih {
        guard let data, let k = try? JSONDecoder().decode(KeadaanTasbih.self, from: data) else { return KeadaanTasbih() }
        return k
    }

    /// Seperti `pulih`, tetapi id aktif yang tidak dikenali (zikir dibuang atau ditukar nama)
    /// dikembalikan ke zikir pertama supaya ketikan tidak mengira zikir yang tidak kelihatan.
    public static func pulih(_ data: Data?, presets: [PresetTasbih]) -> KeadaanTasbih {
        var k = pulih(data)
        if let pertama = presets.first, !presets.contains(where: { $0.id == k.aktif }) { k.aktif = pertama.id }
        return k
    }

    public func kod() throws -> Data { try JSONEncoder().encode(self) }
}
