import Foundation
import Teras
import UIKit
import WidgetKit

/// Satu StorTetapan, satu StorWaktu dan satu penjadual bagi setiap proses. Widget hanya menulis
/// bila ia menukar zon automatik (lihat WidgetWaktu/ZonWidget.swift).
@MainActor
final class Bekas {
    static let kongsi = Bekas()

    nonisolated let tetapan: StorTetapan
    nonisolated let waktu: StorWaktu
    nonisolated let penjadual: PenjadualAzan
    let pemain = PemainAzan()

    private var dimulakan = false

    private init() {
        let defaults = UserDefaults(suiteName: "group.my.marisolat")!
        let akar = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: "group.my.marisolat")
            ?? FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        tetapan = StorTetapan(defaults: defaults)
        waktu = StorWaktu(akar: akar, ambilBulan: { try await ApiSolat().bulan(zon: $0, tahun: $1, bulan: $2) })
        penjadual = PenjadualAzan(tetapan: tetapan, waktu: waktu)
    }

    /// Ambil bulan ini dan depan; jadual semula jika ada data baharu.
    nonisolated func segarkan() async {
        guard let zon = tetapan.baca().zon else { return }
        if (try? await waktu.segarkan(zon: zon, kini: Date())) == true {
            await penjadual.jadualSemula()
        }
    }

    /// Pelancaran: jadual semula, segarkan, kemudian dengar perubahan jam, zon masa dan tetapan.
    func mulakan() {
        guard !dimulakan else { return }
        dimulakan = true
        TugasLatar.jadual()
        Task.detached(priority: .utility) { PenjadualAzan.salinBunyi() }
        Task {
            await penjadual.jadualSemula()
            await segarkan()
        }
        let nc = NotificationCenter.default
        for nama in [UIApplication.significantTimeChangeNotification, .NSSystemTimeZoneDidChange] {
            nc.addObserver(forName: nama, object: nil, queue: .main) { [penjadual] _ in
                Task { await penjadual.jadualSemula() }
            }
        }
        Task { [tetapan, penjadual] in
            var lama: KunciJadual?
            var rupaLama: KunciRupa?
            for await t in tetapan.aliran() {
                // Aksen dan mod tidak menjadual semula azan, tetapi widget mesti dilukis semula.
                let rupa = KunciRupa(aksen: t.aksen, gelap: t.gelap)
                if let rupaLama, rupaLama != rupa { WidgetCenter.shared.reloadAllTimelines() }
                rupaLama = rupa
                let baru = KunciJadual(t)
                defer { lama = baru }
                guard let lama, lama != baru else { continue }
                if lama.zon != baru.zon { await self.segarkan() }
                await penjadual.jadualSemula()
            }
        }
    }

    /// Kembali ke latar depan: tetingkap 12 hari bergerak, dan data mungkin baharu.
    func aktif() {
        TugasLatar.jadual()
        // Widget mungkin telah menukar zon automatik semasa aplikasi digantung: hantar tetapan
        // semasa kepada pendengar (Tema, dan pendengar di atas yang menyegar dan menjadual semula).
        tetapan.umumSemula()
        Task {
            await penjadual.jadualSemula()
            await segarkan()
        }
    }
}

/// Hanya medan yang mengubah jadual azan.
private struct KunciJadual: Equatable {
    let zon: String?
    let azanAktif: Bool
    let azanWaktu: [Waktu: Bool]
    let bahasa: String

    init(_ t: Tetapan) {
        zon = t.zon; azanAktif = t.azanAktif; azanWaktu = t.azanWaktu; bahasa = t.bahasa
    }
}

/// Medan yang hanya mengubah rupa widget.
private struct KunciRupa: Equatable {
    let aksen: String
    let gelap: Bool?
}
