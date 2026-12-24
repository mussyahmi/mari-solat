import SwiftUI
import Teras
import UIKit

/// ikon bahagian: pengguna, pangkalan data, penanda lokasi, pangkalan data, larangan, tong sampah
/// (IKON dalam app/privasi/page.tsx).
private let IKON_PRIVASI = ["person.2", "cylinder.split.1x2", "mappin.and.ellipse", "cylinder.split.1x2", "nosign", "trash"]

/// dasar privasi.json dimuat sekali daripada bundle (sumber: lib/privasi.ts web).
private enum MuatPrivasi {
    static let kongsi: DasarPrivasi? = {
        guard let url = Bundle.main.url(forResource: "privasi", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return nil }
        return try? DasarPrivasi.nyahkod(data)
    }()
}

/// Dasar privasi (app/privasi/page.tsx): lede, "Dikemas kini", pengenalan, enam kad bahagian
/// berwarna dan kad hubungi.
struct PrivasiSkrin: View {
    @Environment(Tema.self) private var tema
    let onTutup: () -> Void
    var kembali = "tab_lagi"

    var body: some View {
        if let p = MuatPrivasi.kongsi {
            let t = p.untuk(T.bahasa)
            RangkaKandungan(tajuk: t.tajuk, lede: t.lede, kembali: kembali, onTutup: onTutup) {
                Text(T.teks("privasi_kemaskini", tarikhPaparan(p.berkuat, bahasa: T.bahasa)))
                    .font(Fon.jakarta(14)).foregroundStyle(tema.onSurfaceVariant)
                Text(t.pengenalan).font(Fon.badan).lineSpacing(6).foregroundStyle(tema.onSurface)
                ForEach(Array(t.bahagian.enumerated()), id: \.offset) { i, b in
                    let w = 0
                    Kad(padding: 20, jarak: 12) {
                        HStack(spacing: 12) {
                            CipIkon(IKON_PRIVASI[i % IKON_PRIVASI.count], i: w)
                            Text(b.tajuk).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                                .accessibilityAddTraits(.isHeader)
                        }
                        VStack(alignment: .leading, spacing: 8) {
                            ForEach(Array(b.titik.enumerated()), id: \.offset) { _, x in
                                HStack(alignment: .top, spacing: 12) {
                                    Circle().fill(Palet.w[w]).frame(width: 6, height: 6).padding(.top, 8)
                                        .accessibilityHidden(true)
                                    Text(x).font(Fon.jakarta(14)).lineSpacing(5).foregroundStyle(tema.onSurface)
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                }
                            }
                        }
                    }
                }
                Kad(padding: 20) {
                    HStack(spacing: 12) {
                        CipIkon("envelope", i: 0)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(t.hubungi).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                                .accessibilityAddTraits(.isHeader)
                            Button {
                                if let u = URL(string: "mailto:\(p.emel)") { UIApplication.shared.open(u) }
                            } label: {
                                (Text(t.hubungiIsi + " ").foregroundColor(tema.onSurfaceVariant)
                                 + Text(p.emel).foregroundColor(tema.primary).underline())
                                    .font(Fon.jakarta(14)).lineSpacing(4)
                                    .multilineTextAlignment(.leading)
                                    .kawasanSentuh()
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(.isLink)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        } else {
            // privasi.json gagal dimuat: tawarkan halaman di laman web.
            RangkaKandungan(tajuk: T.teks("tetapan_privasi"), lede: "", kembali: kembali, onTutup: onTutup) {
                ButangPil(label: T.teks("privasi_baca"), utama: false) { bukaPautan(laluan: "privasi") }
            }
        }
    }
}
