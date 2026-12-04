import SwiftUI
import Teras

/// Sepanduk Berhenti semasa mp3 azan penuh dimainkan di latar depan.
struct SepandukAzan: View {
    let pemain: PemainAzan
    let bahasa: String

    var body: some View {
        if let w = pemain.sedangMain {
            HStack(spacing: 12) {
                Image(systemName: "speaker.wave.2.fill")
                Text(TeksAzan.tajuk(w, bahasa: bahasa)).font(.subheadline.weight(.semibold)).lineLimit(1)
                Spacer()
                Button(TeksAzan.berhenti(bahasa: bahasa)) { pemain.henti() }
                    .buttonStyle(.borderedProminent)
                    .buttonBorderShape(.capsule)
                    .fixedSize()
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .permukaanKaca(RoundedRectangle(cornerRadius: 24, style: .continuous))
            .padding(.horizontal, 16)
            .transition(.move(edge: .top).combined(with: .opacity))
        }
    }
}
