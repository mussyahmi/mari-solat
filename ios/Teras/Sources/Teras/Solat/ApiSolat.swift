import Foundation

public struct Zon: Codable, Hashable, Sendable {
    public let jakimCode: String
    public let negeri: String
    public let daerah: String

    public init(jakimCode: String, negeri: String, daerah: String) {
        self.jakimCode = jakimCode
        self.negeri = negeri
        self.daerah = daerah
    }
}

private struct ZonTerdekat: Decodable {
    let zone: String
    let state: String
    let district: String
}

public struct ApiSolat: Sendable {
    let asas: URL
    let ambil: @Sendable (URL) async throws -> Data

    public init(
        asas: URL = URL(string: "https://api.waktusolat.app")!,
        ambil: @escaping @Sendable (URL) async throws -> Data = ApiSolat.ambilAsal
    ) {
        self.asas = asas
        self.ambil = ambil
    }

    /// Ambilan asal: HTTP bukan 2xx dianggap ralat.
    public static let ambilAsal: @Sendable (URL) async throws -> Data = { url in
        let (data, resp) = try await URLSession.shared.data(from: url)
        if let h = resp as? HTTPURLResponse, !(200..<300).contains(h.statusCode) {
            throw ApiRalat("HTTP \(h.statusCode)")
        }
        return data
    }

    private func url(_ path: String) throws -> URL {
        guard let u = URL(string: asas.absoluteString + path) else { throw ApiRalat("URL tidak sah") }
        return u
    }

    public func bulan(zon: String, tahun: Int, bulan: Int) async throws -> Data {
        try await ambil(url("/v2/solat/\(zon)?year=\(tahun)&month=\(bulan)"))
    }

    public func senaraiZon() async throws -> [Zon] {
        try JSONDecoder().decode([Zon].self, from: await ambil(url("/zones")))
    }

    public func zonTerdekat(lat: Double, lng: Double) async throws -> Zon {
        let z = try JSONDecoder().decode(ZonTerdekat.self, from: await ambil(url("/zones/\(lat)/\(lng)")))
        return Zon(jakimCode: z.zone, negeri: z.state, daerah: z.district)
    }
}
