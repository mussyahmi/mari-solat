import SwiftUI

/// Pil Cari masjid berdekatan (CariMasjid pil web): cip warna, label dan tanda keluar. Di tab Kiblat.
struct PilCariMasjid: View {
    @Environment(Tema.self) private var tema
    let aksi: () -> Void

    var body: some View {
        Button(action: aksi) {
            HStack(spacing: 6) {
                CipIkon("mappin.and.ellipse", i: 1, saiz: 28)
                Text(T.teks("lagi_cari_masjid")).font(Fon.jakarta(14, 500)).foregroundStyle(tema.onSurface)
                Image(systemName: "arrow.up.right.square").font(.system(size: 13))
                    .foregroundStyle(tema.onSurfaceVariant).accessibilityHidden(true)
            }
            .padding(.leading, 6).padding(.trailing, 14).padding(.vertical, 6)
            .frame(minHeight: 44)
            .background(tema.surfaceContainer, in: Capsule())
            .bayangKad()
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityHint(T.teks("lagi_buka_peta"))
        .frame(maxWidth: .infinity)
    }
}
