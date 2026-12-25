import FirebaseAuth
import SwiftUI

/// Gambar akaun Google; huruf pertama dalam bulatan warna tema jika tiada gambar, semasa dimuat
/// atau jika gagal (luar talian). Sama seperti web dan Android.
struct AvatarAkaun: View {
    @Environment(Tema.self) private var tema
    let pengguna: User
    let saiz: CGFloat

    var body: some View {
        ZStack {
            Circle().fill(tema.primary)
            huruf
            if let url = pengguna.fotoPapar {
                AsyncImage(url: url) { fasa in
                    if case .success(let gambar) = fasa {
                        gambar.resizable().scaledToFill()
                    }
                }
            }
        }
        .frame(width: saiz, height: saiz)
        .clipShape(Circle())
        .accessibilityHidden(true)
    }

    @ViewBuilder private var huruf: some View {
        let h = (pengguna.namaPapar ?? pengguna.email)?.trimmingCharacters(in: .whitespaces).first.map { String($0).uppercased() }
        if let h {
            Text(h).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onPrimary)
        } else {
            Image(systemName: "person").font(.system(size: saiz * 0.45)).foregroundStyle(tema.onPrimary)
        }
    }
}

extension User {
    /// Data Google terkini (diperbaharui setiap kali log masuk); profil Firebase disalin sekali sahaja
    /// semasa akaun dicipta, jadi nama atau gambar yang ditukar di Google hanya kelihatan di sini.
    private var google: UserInfo? { providerData.first { $0.providerID == "google.com" } }
    var namaPapar: String? { [google?.displayName, displayName].compactMap { $0 }.first { !$0.isEmpty } }
    var fotoPapar: URL? { google?.photoURL ?? photoURL }
}
