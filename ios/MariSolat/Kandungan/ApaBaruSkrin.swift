import SwiftUI
import Teras
import UIKit

/// Rangka bersama skrin kandungan (Apa yang baru, Dasar privasi): butang kembali dengan label tab
/// asal, tajuk dan lede, kandungan; leret dari tepi kiri untuk kembali (seperti RangkaIlmu).
struct RangkaKandungan<Isi: View>: View {
    @Environment(Tema.self) private var tema
    let tajuk: String
    let lede: String
    let kembali: String
    var keAtas = 0
    let onTutup: () -> Void
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        SkrolTab(keAtas: keAtas) {
            VStack(alignment: .leading, spacing: 16) {
                Button(action: onTutup) {
                    HStack(spacing: 4) {
                        Image(systemName: "chevron.left").font(.system(size: 14, weight: .semibold))
                        Text(T.teks(kembali)).font(Fon.jakarta(14, 600))
                    }
                    .foregroundStyle(tema.primary)
                    .kawasanSentuh()
                }
                .buttonStyle(.plain)
                TajukHalaman(tajuk: tajuk, lede: lede)
                    .padding(.bottom, -16)
                isi()
            }
        }
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onTutup() }
            }
        )
    }
}

/// Senarai perubahan: salinan terbina dalam dahulu (atau salinan simpanan jika ada), terus
/// dipaparkan; bila telefon dalam talian, salinan terkini dari laman web menggantikannya dan
/// disimpan. Tiada pemutar di atas kandungan, tiada ralat: gagal bermakna kekal pada yang ada.
@MainActor @Observable
final class ModelApaBaru {
    private(set) var entri: [EntriApaBaru]
    /// Senarai terkini yang sudah diambil tetapi belum dipaparkan (pembaca bukan di halaman 1).
    private var tertunda: [EntriApaBaru]?

    @ObservationIgnored private static let url = URL(string: "https://marisolat.web.app/changelog.json")!
    @ObservationIgnored private static var failSimpanan: URL? {
        FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first?.appendingPathComponent("changelog.json")
    }

    /// Murah: hanya salinan terbina dalam (dinyahkod sekali). Salinan simpanan dibaca dalam `muat()`.
    init() { entri = Self.terbina }

    private static let terbina: [EntriApaBaru] = {
        guard let u = Bundle.main.url(forResource: "changelog", withExtension: "json"),
              let d = try? Data(contentsOf: u), let e = try? muatApaBaru(d) else { return [] }
        return e
    }()

    /// Yang lebih baharu antara salinan simpanan dan terbina dalam: aplikasi yang baru dikemas kini
    /// mungkin membawa senarai lebih baharu daripada yang disimpan dahulu.
    func muat() {
        guard let s = Self.muatSimpanan(), let ds = s.first else { return }
        guard let db = Self.terbina.first else { entri = s; return }
        if (ds.tarikh, ds.versi) > (db.tarikh, db.versi), s != entri { entri = s }
    }

    /// Paparkan senarai yang tertunda (dipanggil bila pembaca di halaman 1).
    func terapkan() {
        if let t = tertunda { tertunda = nil; if t != entri { entri = t } }
    }

    private static func muatSimpanan() -> [EntriApaBaru]? {
        guard let u = failSimpanan, let d = try? Data(contentsOf: u), let e = try? muatApaBaru(d), !e.isEmpty else { return nil }
        return e
    }

    func segarkan() async {
        var minta = URLRequest(url: Self.url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 5)
        minta.setValue("application/json", forHTTPHeaderField: "Accept")
        guard let (data, resp) = try? await URLSession.shared.data(for: minta),
              (resp as? HTTPURLResponse)?.statusCode == 200,
              let baru = try? muatApaBaru(data), !baru.isEmpty else { return }
        tertunda = baru
        if let u = Self.failSimpanan { try? data.write(to: u, options: .atomic) }
    }
}

/// Apa yang baru (app/apa-baru/page.tsx): garis masa, terbaru di atas, satu kad bagi setiap versi,
/// lima versi satu halaman.
struct ApaBaruSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void
    var kembali = "tab_lagi"
    @State private var model = ModelApaBaru()
    @State private var halamanSemasa = 1
    @State private var keAtas = 0

    var body: some View {
        let bahasa = T.bahasa
        let jumlah = jumlahHalamanApaBaru(model.entri.count)
        let h = min(halamanSemasa, jumlah)
        RangkaKandungan(tajuk: T.teks("apa_baru_tajuk"), lede: T.teks("apa_baru_lede"),
                        kembali: kembali, keAtas: keAtas, onTutup: onTutup) {
            VStack(alignment: .leading, spacing: 32) {
                ForEach(Array(halaman(model.entri, ke: h).enumerated()), id: \.element.versi) { _, e in
                    kadEntri(e, terkini: e == model.entri.first, bahasa: bahasa)
                }
            }
            .padding(.leading, 24)
            .background(alignment: .leading) {
                Rectangle().fill(tema.warnaSempadan).frame(width: 2)
            }
            if jumlah > 1 { pager(h: h, jumlah: jumlah) }
            Text(T.teks("apa_baru_versi_apl", versiApl, binaanApl))
                .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .padding(.horizontal, 4)
        }
        .task {
            model.muat()
            await model.segarkan()
            if halamanSemasa == 1 { model.terapkan() }
        }
    }

    private func kadEntri(_ e: EntriApaBaru, terkini: Bool, bahasa: String) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Alir(jarak: 12, jarakBaris: 4) {
                Text(verbatim: "v\(e.versi)").paparan(24).accessibilityAddTraits(.isHeader)
                if let t = e.tajuk {
                    Text(t.untuk(bahasa)).font(Fon.jakarta(14, 600)).foregroundStyle(tema.primary)
                }
                if terkini {
                    Text(T.teks("apa_baru_terkini")).font(Fon.jakarta(12, 600))
                        .foregroundStyle(tema.onSecondaryContainer)
                        .padding(.horizontal, 8).padding(.vertical, 2)
                        .background(tema.secondaryContainer, in: Capsule())
                }
            }
            Text(tarikhPaparan(e.tarikh, bahasa: bahasa))
                .font(Fon.jakarta(14)).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 4)
            Kad(padding: 16, jarak: 16) {
                ForEach(Array(e.kumpulan(bahasa).enumerated()), id: \.offset) { _, k in
                    VStack(alignment: .leading, spacing: 8) {
                        Text(T.teks(k.jenis == .baharu ? "apa_baru_baharu" : "apa_baru_baiki").uppercased(with: Locale(identifier: bahasa)))
                            .font(Fon.jakarta(12, 600)).tracking(0.6)
                            .foregroundStyle(tema.onSurfaceVariant)
                        ForEach(Array(k.baris.enumerated()), id: \.offset) { _, baris in
                            HStack(alignment: .top, spacing: 12) {
                                Circle()
                                    .fill(k.jenis == .baharu ? tema.primary : tema.onSurfaceVariant.opacity(0.5))
                                    .frame(width: 6, height: 6)
                                    .padding(.top, 8)
                                    .accessibilityHidden(true)
                                Text(baris).font(Fon.jakarta(14)).lineSpacing(5).foregroundStyle(tema.onSurface)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                            }
                        }
                    }
                }
            }
            .padding(.top, 12)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .overlay(alignment: .topLeading) {
            // Titik garis masa: tengah pada garis, tepi seluas latar (web: border-[3px] border-background).
            // Pepejal tanpa cincin: cincin warna latar kelihatan sebagai halo di atas basuhan.
            // Garis ialah x 0..2 (tengah 1); titik 12pt berpusat di situ.
            Circle().fill(terkini ? tema.primary : tema.onSurfaceVariant).frame(width: 12, height: 12)
            .offset(x: -29, y: 6)
            .accessibilityHidden(true)
        }
    }

    private func pager(h: Int, jumlah: Int) -> some View {
        HStack(spacing: 8) {
            butang("chevron.left", T.teks("apa_baru_lebih_baharu"), depan: true, aktif: h > 1) { pergi(h - 1) }
            Spacer(minLength: 0)
            Text(T.teks("apa_baru_halaman", h, jumlah)).font(Fon.jakarta(14)).monospacedDigit()
                .foregroundStyle(tema.onSurfaceVariant)
            Spacer(minLength: 0)
            butang("chevron.right", T.teks("apa_baru_lebih_lama"), depan: false, aktif: h < jumlah) { pergi(h + 1) }
        }
        .padding(.top, 12)
        .overlay(alignment: .top) { Rectangle().fill(tema.warnaSempadan).frame(height: 1) }
    }

    private func butang(_ ikon: String, _ label: String, depan: Bool, aktif: Bool, aksi: @escaping () -> Void) -> some View {
        Button(action: aksi) {
            HStack(spacing: 4) {
                if depan { Image(systemName: ikon).font(.system(size: 13, weight: .semibold)) }
                Text(label).font(Fon.jakarta(14, 500))
                if !depan { Image(systemName: ikon).font(.system(size: 13, weight: .semibold)) }
            }
            .foregroundStyle(tema.onSurface)
            .padding(.horizontal, 12)
            .frame(minHeight: 44)
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .disabled(!aktif)
        .opacity(aktif ? 1 : 0.3)
    }

    private func pergi(_ h: Int) {
        halamanSemasa = h
        if h == 1 { model.terapkan() }
        keAtas += 1
    }
}

/// Nombor binaan (CFBundleVersion) untuk baris versi aplikasi.
var binaanApl: String {
    Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "?"
}
