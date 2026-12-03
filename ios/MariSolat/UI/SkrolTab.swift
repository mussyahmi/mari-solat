import SwiftUI

/// Kandungan tab yang boleh ditatal, dengan jarak tepi yang sama untuk setiap skrin.
/// Bar tab sistem (Liquid Glass pada iOS 26) mengecil sendiri semasa ditatal ke bawah.
struct SkrolTab<Isi: View>: View {
    var jarak: CGFloat = 16
    @ViewBuilder var isi: () -> Isi

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: jarak) { isi() }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 16)
        }
        .scrollContentBackground(.hidden)
    }
}
