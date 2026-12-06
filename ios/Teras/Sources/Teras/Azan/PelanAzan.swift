import Foundation

/// Satu pemberitahuan azan setempat (atau peringatan akhir). `id` stabil supaya boleh dibuang semula.
public struct PermintaanAzan: Equatable, Sendable {
    public let id: String
    public let masa: Date
    public let waktu: Waktu?
    /// Nama klip `.caf` (bawah 30 saat), atau nil bagi peringatan akhir yang senyap.
    public let bunyi: String?
    public let tajuk: String
    public let isi: String

    public init(id: String, masa: Date, waktu: Waktu?, bunyi: String?, tajuk: String, isi: String) {
        self.id = id; self.masa = masa; self.waktu = waktu
        self.bunyi = bunyi; self.tajuk = tajuk; self.isi = isi
    }
}

public let ID_AZAN_AKHIR = "azan-akhir"
public let AWALAN_ID_AZAN = "azan-"
/// 12 hari x 5 waktu + 1 peringatan akhir = 61, di bawah had 64 pemberitahuan menunggu iOS.
public let HARI_PELAN_AZAN = 12
public let HAD_PELAN_AZAN = HARI_PELAN_AZAN * 5 + 1
private let SELANG_PERINGATAN_AKHIR: TimeInterval = 60

public func bunyiAzan(_ w: Waktu) -> String { w == .subuh ? "azan_subuh.caf" : "azan_standard.caf" }

/// Pelan azan tulen: waktu fardu yang dipilih dan masih di hadapan, dalam 12 hari bermula hari ini
/// (tarikh MYT), ditambah peringatan akhir 1 minit selepas azan terakhir. Semua masa ialah `Date`
/// mutlak, jadi zon masa peranti tidak berkesan.
public func pelanAzan(hari: [WaktuHari], t: Tetapan, kini: Date) -> [PermintaanAzan] {
    guard t.azanAktif else { return [] }
    let hariIni = tarikhMyt(kini)

    let dipilih = Waktu.fardu.filter { t.azanWaktu[$0] == true }
    let julat = hari.filter { $0.tarikh >= hariIni }
        .sorted { $0.tarikh < $1.tarikh }
        .prefix(HARI_PELAN_AZAN)

    var azan: [PermintaanAzan] = []
    for h in julat {
        for w in dipilih {
            guard let masa = h.masa[w], masa > kini else { continue }
            azan.append(PermintaanAzan(
                id: "\(AWALAN_ID_AZAN)\(h.tarikh)-\(w.rawValue)", masa: masa, waktu: w,
                bunyi: bunyiAzan(w),
                tajuk: TeksAzan.tajuk(w, masa: masa, bahasa: t.bahasa),
                isi: TeksAzan.isi(w, zon: t.namaZon, bahasa: t.bahasa)))
        }
    }
    azan.sort { $0.masa < $1.masa }
    azan = Array(azan.prefix(HAD_PELAN_AZAN - 1))
    guard let terakhir = azan.last else { return [] }
    return azan + [PermintaanAzan(
        id: ID_AZAN_AKHIR, masa: terakhir.masa.addingTimeInterval(SELANG_PERINGATAN_AKHIR), waktu: nil,
        bunyi: nil, tajuk: TeksAzan.tajukPeringatanAkhir, isi: TeksAzan.peringatanAkhir(bahasa: t.bahasa))]
}

/// Id `azan-` yang menunggu tetapi tiada dalam pelan baharu. Pelan baharu ditambah dahulu (id sama
/// menggantikan), kemudian hanya yang basi dibuang, supaya gangguan separuh jalan tidak meninggalkan
/// jadual yang terpotong.
public func idBasi(lama: [String], baharu: [String]) -> [String] {
    let kekal = Set(baharu)
    return lama.filter { $0.hasPrefix(AWALAN_ID_AZAN) && !kekal.contains($0) }
}
