import FirebaseAuth
import FirebaseCore
import GoogleSignIn
import Observation
import UIKit

enum RalatAkaun: Error { case tiadaPaparan, tiadaToken, tiadaKlien }

/// Log masuk Google melalui GoogleSignIn, akaun Firebase yang sama dengan web dan Android.
@MainActor @Observable
final class Akaun {
    private(set) var pengguna: User?
    @ObservationIgnored private var pendengar: AuthStateDidChangeListenerHandle?

    init() {
        pengguna = Auth.auth().currentUser
        pendengar = Auth.auth().addStateDidChangeListener { [weak self] _, u in
            Task { @MainActor in self?.pengguna = u }
        }
    }

    deinit { if let pendengar { Auth.auth().removeStateDidChangeListener(pendengar) } }

    private func paparanAsas() -> UIViewController? {
        let tetingkap = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)
        var v = tetingkap?.rootViewController
        while let p = v?.presentedViewController { v = p }
        return v
    }

    /// Kelayakan Google baharu (untuk log masuk dan untuk pengesahan semula).
    func kelayakanGoogle() async throws -> AuthCredential {
        guard let klien = FirebaseApp.app()?.options.clientID else { throw RalatAkaun.tiadaKlien }
        guard let vc = paparanAsas() else { throw RalatAkaun.tiadaPaparan }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: klien)
        let hasil = try await GIDSignIn.sharedInstance.signIn(withPresenting: vc)
        guard let idToken = hasil.user.idToken?.tokenString else { throw RalatAkaun.tiadaToken }
        return GoogleAuthProvider.credential(withIDToken: idToken, accessToken: hasil.user.accessToken.tokenString)
    }

    func masukGoogle() async throws {
        let k = try await kelayakanGoogle()
        _ = try await Auth.auth().signIn(with: k)
    }

    func keluar() {
        GIDSignIn.sharedInstance.signOut()
        try? Auth.auth().signOut()
    }
}
