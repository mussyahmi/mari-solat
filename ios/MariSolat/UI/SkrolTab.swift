import SwiftUI

/// Kandungan tab yang boleh ditatal, dengan jarak tepi yang sama untuk setiap skrin. Melaporkan
/// melalui [KepalaDitatal] sama ada kandungan sudah ditatal dari bahagian paling atas, supaya
/// kepala menjadi kaca cair semasa ditatal dan kembali biasa hanya di atas sekali.
struct SkrolTab<Isi: View>: View {
    var jarak: CGFloat = 16
    @ViewBuilder var isi: () -> Isi
    @State private var ditatal = false
    @State private var atasKandungan: CGFloat = 0
    @State private var atasSkrol: CGFloat = 0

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
            } else {
                // iOS 17: bandingkan bahagian atas kandungan dengan bahagian atas kawasan tatal.
                skrol(ukur: true)
                    .background {
                        GeometryReader { g in
                            Color.clear.preference(key: AtasSkrol.self, value: g.frame(in: .global).minY + g.safeAreaInsets.top)
                        }
                    }
                    .onPreferenceChange(AtasKandungan.self) { atasKandungan = $0; kemas() }
                    .onPreferenceChange(AtasSkrol.self) { atasSkrol = $0; kemas() }
            }
        }
        .preference(key: KepalaDitatal.self, value: ditatal)
    }

    private func skrol(ukur: Bool) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: jarak) { isi() }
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
    }

    private func kemas() {
        let baru = atasKandungan < atasSkrol - 0.5
        if baru != ditatal { ditatal = baru }
    }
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
