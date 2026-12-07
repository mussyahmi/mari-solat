import SwiftUI

/// Kandungan tab yang boleh ditatal, dengan jarak tepi yang sama untuk setiap skrin. Melaporkan
/// melalui [KepalaDitatal] sama ada kandungan sudah ditatal dari bahagian paling atas, supaya
/// bar atas menjadi kaca semasa ditatal dan kembali biasa hanya di atas sekali.
struct SkrolTab<Isi: View>: View {
    var jarak: CGFloat = 16
    /// Bila nilai ini berubah, tatal ke bahagian paling atas (ketik semula tab).
    var keAtas = 0
    @ViewBuilder var isi: () -> Isi
    @State private var ditatal = false
    /// Ukuran setiap bingkai (iOS 17) disimpan di luar keadaan SwiftUI supaya kandungan tab
    /// tidak dibina semula setiap bingkai tatal; hanya `ditatal` yang mencetuskan kemas kini.
    @State private var ukuran = UkuranSkrol()
    /// Jarak tatal untuk basuhan latar (Kerangka), supaya basuhan menatal pergi bersama kandungan.
    @Environment(TatalBasuh.self) private var tatalBasuh: TatalBasuh?

    var body: some View {
        Group {
            if #available(iOS 18.0, *) {
                skrol(ukur: false)
                    .onScrollGeometryChange(for: Bool.self) { g in
                        // Lantunan getah di atas memberi nilai negatif: kekal "di atas".
                        g.contentOffset.y + g.contentInsets.top > 0.5
                    } action: { _, baru in
                        ditatal = baru
                    }
                    .onScrollGeometryChange(for: CGFloat.self) { g in
                        max(0, g.contentOffset.y + g.contentInsets.top)
                    } action: { _, baru in
                        tatalBasuh?.y = baru
                    }
            } else {
                // iOS 17: bandingkan bahagian atas kandungan dengan bahagian atas kawasan tatal.
                skrol(ukur: true)
                    .background {
                        GeometryReader { g in
                            Color.clear.preference(key: AtasSkrol.self, value: g.frame(in: .global).minY + g.safeAreaInsets.top)
                        }
                    }
                    .onPreferenceChange(AtasKandungan.self) { ukuran.atasKandungan = $0; kemas() }
                    .onPreferenceChange(AtasSkrol.self) { ukuran.atasSkrol = $0; kemas() }
            }
        }
        .preference(key: KepalaDitatal.self, value: ditatal)
    }

    private func skrol(ukur: Bool) -> some View {
        ScrollViewReader { pembaca in
        ScrollView {
            VStack(alignment: .leading, spacing: jarak) { isi() }
                .id(Self.idAtas)
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 16)
                .background {
                    if ukur {
                        GeometryReader { g in
                            Color.clear.preference(key: AtasKandungan.self, value: g.frame(in: .global).minY)
                        }
                    }
                }
        }
        .scrollContentBackground(.hidden)
        .onChange(of: keAtas) { withAnimation { pembaca.scrollTo(Self.idAtas, anchor: .top) } }
        }
    }

    private static var idAtas: String { "skrol-tab-atas" }

    private func kemas() {
        tatalBasuh?.y = max(0, ukuran.atasSkrol - ukuran.atasKandungan)
        let baru = ukuran.atasKandungan < ukuran.atasSkrol - 0.5
        if baru != ditatal { ditatal = baru }
    }
}

/// Jarak tatal satu tab, dibaca hanya oleh basuhan latar: setiap bingkai tatal melukis semula
/// basuhan sahaja, bukan kandungan tab.
@Observable final class TatalBasuh {
    var y: CGFloat = 0
}

/// Pemegang biasa (bukan @Observable) untuk ukuran setiap bingkai.
private final class UkuranSkrol {
    var atasKandungan: CGFloat = 0
    var atasSkrol: CGFloat = 0
}

/// Benar jika kandungan tab sudah ditatal dari bahagian paling atas.
struct KepalaDitatal: PreferenceKey {
    static let defaultValue = false
    static func reduce(value: inout Bool, nextValue: () -> Bool) { value = value || nextValue() }
}

private struct AtasKandungan: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

private struct AtasSkrol: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}
