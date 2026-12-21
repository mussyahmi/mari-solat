import CoreLocation
import SwiftUI
import Teras
import UIKit

/// Halaman asli yang dibuka di dalam tab Lagi (seperti Peringatan di dalam Hari ini).
enum HalamanLagi { case tetapan, peringatan, kategori, sepertiga, tasbih, istighfar, rukun, syaratWajib, syaratSah, pembatal, apaBaru, privasi }

private enum TujuanLagi {
    /// Halaman web MariSolat (laluan tanpa garis condong), dibuka dalam Safari dalam aplikasi.
    case web(String)
    case asli(HalamanLagi)
}

private struct ItemLagi {
    let kunci: String
    let ikon: String
    /// Indeks palet (0 = w1 ... 5 = w6), sama dengan IKON dalam components/NavLinks.tsx.
    let i: Int
    let tujuan: TujuanLagi
}

/**
 * Kumpulan, susunan dan label `NAV_GROUPS` (lib/nav.ts), tanpa entri yang sudah menjadi tab
 * (Waktu Solat, Arah Kiblat, Qada Solat, Jejak Ibadah). Ikon ialah padanan SF Symbols bagi ikon
 * Lucide laci web.
 */
private let KUMPULAN_LAGI: [(kunci: String, item: [ItemLagi])] = [
    ("lagi_kump_waktu", [
        ItemLagi(kunci: "lagi_kategori", ikon: "square.3.layers.3d", i: 0, tujuan: .asli(.kategori)),
        ItemLagi(kunci: "lagi_sepertiga", ikon: "moon.stars", i: 5, tujuan: .asli(.sepertiga)),
    ]),
    ("lagi_kump_amalan", [
        ItemLagi(kunci: "lagi_peringatan", ikon: "heart", i: 2, tujuan: .asli(.peringatan)),
        ItemLagi(kunci: "lagi_tasbih", ikon: "sparkles", i: 4, tujuan: .asli(.tasbih)),
        ItemLagi(kunci: "lagi_istighfar", ikon: "wind", i: 5, tujuan: .asli(.istighfar)),
    ]),
    ("lagi_kump_ilmu", [
        ItemLagi(kunci: "lagi_rukun", ikon: "book", i: 0, tujuan: .asli(.rukun)),
        ItemLagi(kunci: "lagi_syarat_wajib", ikon: "scroll", i: 1, tujuan: .asli(.syaratWajib)),
        ItemLagi(kunci: "lagi_syarat_sah", ikon: "checkmark.shield", i: 2, tujuan: .asli(.syaratSah)),
        ItemLagi(kunci: "lagi_pembatal", ikon: "nosign", i: 3, tujuan: .asli(.pembatal)),
    ]),
    ("lagi_kump_lain", [
        ItemLagi(kunci: "lagi_tetapan", ikon: "gearshape", i: 5, tujuan: .asli(.tetapan)),
        ItemLagi(kunci: "lagi_apa_baru", ikon: "gift", i: 3, tujuan: .asli(.apaBaru)),
    ]),
]

/// `https://www.google.com/maps/search/masjid/@lat,lng,15z`, seperti CariMasjid.tsx web.
func urlCariMasjid(lat: Double, lng: Double) -> URL? {
    URL(string: String(format: "https://www.google.com/maps/search/masjid/@%.6f,%.6f,15z", locale: Locale(identifier: "en_US_POSIX"), lat, lng))
}

/// Cari masjid berdekatan: lokasi semasa (aliran izin yang sama), kemudian Google Maps. Kedudukan
/// disimpan supaya ketikan kedua tidak meminta lokasi lagi (seperti web).
@MainActor @Observable
final class CariMasjid {
    private(set) var mencari = false
    @ObservationIgnored private let lokasi = LokasiKasar(tepat: true)
    @ObservationIgnored private var kedudukan: CLLocationCoordinate2D?

    /// False jika lokasi tidak dapat dibaca (tiada izin, gagal atau tamat masa).
    func cari() async -> Bool {
        if let k = kedudukan { buka(k); return true }
        guard !mencari else { return true }
        mencari = true
        defer { mencari = false }
        guard await lokasi.mintaIzin(), let l = await lokasi.lokasi() else { return false }
        kedudukan = l.coordinate
        buka(l.coordinate)
        return true
    }

    private func buka(_ k: CLLocationCoordinate2D) {
        // Di luar aplikasi: Google Maps (jika dipasang) atau Safari.
        if let url = urlCariMasjid(lat: k.latitude, lng: k.longitude) { UIApplication.shared.open(url) }
    }
}

/**
 * Tab Lagi: laci navigasi web (components/Header.tsx) sebagai satu skrin. Kumpulan lib/nav.ts,
 * kemudian kaki laci: Cari masjid berdekatan, Beri maklum balas dan baris versi (Apa yang baru).
 * Tetapan, Peringatan, Tasbih, Nafas Istighfar dan empat halaman Ilmu Solat dibuka di dalam tab ini (tanpa animasi,
 * DESIGN.md §9); halaman lain kekal di laman web buat masa ini.
 */
struct LagiSkrin: View {
    @Environment(Tema.self) private var tema
    @Binding var halaman: HalamanLagi?
    /// Dinaikkan oleh kerangka apabila tab Lagi diketik semula: tutup halaman dalam, tatal ke atas.
    var semula = 0
    /// Zon dipilih atau dikesan dalam Tetapan, dengan teks pengesahan.
    let onZon: (String) -> Void
    @State private var keAtas = 0
    @State private var segar = 0
    @State private var tatalSenarai: CGFloat = 0
    /// Apa yang baru atau Privasi dibuka dari Tetapan: kembali ke Tetapan, bukan senarai.
    @State private var dariTetapan = false
    @State private var masjid = CariMasjid()
    @State private var tost: Tost?
    @Environment(TatalBasuh.self) private var tatalBasuh: TatalBasuh?

    var body: some View {
        ZStack {
            senarai
                .id(segar)
                // Senarai kekal hidup (kedudukan tatal) semasa halaman dalam terbuka.
                .opacity(halaman == nil ? 1 : 0)
                .allowsHitTesting(halaman == nil)
                .accessibilityHidden(halaman != nil)
                .transformPreference(KepalaDitatal.self) { if halaman != nil { $0 = false } }
            // Tetapan kekal hidup di bawah Apa yang baru / Dasar privasi yang dibuka dari situ,
            // supaya kedudukan tatal dipulihkan bila kembali (seperti Android).
            if halaman == .tetapan || tetapanDibawah {
                TetapanSkrin(onKembali: tutup, onZon: onZon,
                             onApaBaru: { dariTetapan = true; halaman = .apaBaru },
                             onPrivasi: { dariTetapan = true; halaman = .privasi })
                    .opacity(halaman == .tetapan ? 1 : 0)
                    .allowsHitTesting(halaman == .tetapan)
                    .accessibilityHidden(halaman != .tetapan)
                    .transformPreference(KepalaDitatal.self) { if halaman != .tetapan { $0 = false } }
            }
            switch halaman {
            case .tetapan:
                EmptyView()
            case .peringatan:
                PeringatanSkrin(onTutup: tutup, kembali: "tab_lagi")
            case .kategori:
                KategoriSkrin(onTutup: tutup, kembali: "tab_lagi", onTetapan: { halaman = .tetapan })
            case .sepertiga:
                SepertigaSkrin(onTutup: tutup, kembali: "tab_lagi", onTetapan: { halaman = .tetapan })
            case .tasbih:
                TasbihSkrin(onTutup: tutup, kembali: "tab_lagi")
            case .istighfar:
                IstighfarSkrin(onTutup: tutup, kembali: "tab_lagi")
            case .rukun:
                RukunSkrin(onTutup: tutup)
            case .syaratWajib:
                SyaratWajibSkrin(onTutup: tutup)
            case .syaratSah:
                SyaratSahSkrin(onTutup: tutup)
            case .pembatal:
                PembatalSkrin(onTutup: tutup)
            case .apaBaru:
                ApaBaruSkrin(onTutup: tutupKandungan, kembali: dariTetapan ? "tab_tetapan" : "tab_lagi")
            case .privasi:
                PrivasiSkrin(onTutup: tutupKandungan, kembali: dariTetapan ? "tab_tetapan" : "tab_lagi")
            case nil:
                EmptyView()
            }
        }
        .onChange(of: halaman) { lama, baru in
            // Basuhan latar mengikut halaman yang kelihatan; pulihkan jarak senarai bila kembali.
            if lama == nil, baru != nil { tatalSenarai = tatalBasuh?.y ?? 0; tatalBasuh?.y = 0 }
            if lama != nil, baru == nil { tatalBasuh?.y = tatalSenarai }
        }
        .onChange(of: semula) {
            if halaman != nil {
                // Bina semula dari atas, seperti Hari ini selepas Peringatan ditutup oleh tab.
                tatalSenarai = 0
                dariTetapan = false
                halaman = nil
                segar += 1
            } else {
                keAtas += 1
            }
        }
    }

    private var tetapanDibawah: Bool { dariTetapan && (halaman == .apaBaru || halaman == .privasi) }

    private func tutup() { halaman = nil }

    /// Apa yang baru dan Privasi: kembali ke Tetapan jika dibuka dari sana, selain itu ke senarai.
    private func tutupKandungan() {
        let ke: HalamanLagi? = dariTetapan ? .tetapan : nil
        dariTetapan = false
        halaman = ke
    }

    private var senarai: some View {
        SkrolTab(keAtas: keAtas) {
            TajukHalaman(tajuk: T.teks("tab_lagi"))
                .padding(.bottom, -8)
            ForEach(KUMPULAN_LAGI, id: \.kunci) { k in
                VStack(alignment: .leading, spacing: 8) {
                    Text(T.teks(k.kunci).uppercased(with: Locale(identifier: T.bahasa)))
                        .font(Fon.jakarta(12, 600))
                        .tracking(1.2)
                        .foregroundStyle(tema.onSurfaceVariant)
                        .padding(.leading, 12)
                        .accessibilityAddTraits(.isHeader)
                    Kad(padding: 8) {
                        ForEach(k.item, id: \.kunci) { item in baris(item) }
                    }
                }
            }
            kaki
        }
        .tost($tost, saat: 5)
    }

    @ViewBuilder private func baris(_ item: ItemLagi) -> some View {
        switch item.tujuan {
        case .web(let laluan):
            BarisLagi(ikon: item.ikon, i: item.i, tajuk: T.teks(item.kunci), web: true,
                      petunjuk: T.teks("lagi_buka_laman")) { bukaPautan(laluan: laluan) }
        case .asli(let h):
            BarisLagi(ikon: item.ikon, i: item.i, tajuk: T.teks(item.kunci), web: false) { halaman = h }
        }
    }

    /// Kaki laci web: Cari masjid dan maklum balas bersama, kemudian versi.
    private var kaki: some View {
        VStack(alignment: .leading, spacing: 8) {
            Kad(padding: 8) {
                BarisLagi(ikon: "mappin.and.ellipse", i: 1, tajuk: T.teks("lagi_cari_masjid"), web: true,
                          petunjuk: T.teks("lagi_buka_peta"),
                          sibuk: masjid.mencari) {
                    Task { if await !masjid.cari() { tost = Tost(T.teks("lagi_masjid_gagal")) } }
                }
                .disabled(masjid.mencari)
                BarisLagi(ikon: "message", i: 5, tajuk: T.teks("lagi_maklum_balas"), web: true,
                          petunjuk: T.teks("lagi_buka_pelayar")) {
                    if let url = URL(string: "https://insigh.to/b/marisolat") { bukaPautan(url) }
                }
            }
            Button { halaman = .apaBaru } label: {
                Text(T.teks("lagi_apa_baru_kaki"))
                    .font(Fon.jakarta(12))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .kawasanSentuh()
            }
            .buttonStyle(.plain)
            .padding(.leading, 12)
            .padding(.top, 4)
            .accessibilityAddTraits(.isButton)
        }
        .padding(.top, 8)
    }
}

/// Satu baris laci: cip warna, label, dan anak panah (asli) atau tanda "dibuka di laman web".
private struct BarisLagi: View {
    @Environment(Tema.self) private var tema
    let ikon: String
    let i: Int
    let tajuk: String
    let web: Bool
    /// Petunjuk VoiceOver: ke mana pautan luar dibuka (laman web, Google Maps, pelayar).
    var petunjuk: String?
    var sibuk = false
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            HStack(spacing: 12) {
                CipIkon(ikon, i: i)
                Text(tajuk).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Group {
                    if sibuk {
                        ProgressView().controlSize(.small).tint(tema.primary)
                    } else if web {
                        Image(systemName: "arrow.up.right.square").font(.system(size: 15))
                    } else {
                        Image(systemName: "chevron.right").font(.system(size: 14, weight: .medium))
                    }
                }
                .foregroundStyle(tema.onSurfaceVariant)
                .accessibilityHidden(true)
            }
            .padding(8)
            .frame(minHeight: 44)
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(web ? .isLink : [])
        .accessibilityHint(petunjuk ?? "")
    }
}
