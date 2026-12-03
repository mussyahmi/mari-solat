#if DEBUG
import FirebaseAuth
import SwiftUI
import Teras

/// SEMENTARA: ganti dengan tab Jejak sebenar pada Tugas 10. Hanya untuk semakan manual Tugas 6.
struct JejakSementara: View {
    @Environment(Akaun.self) private var akaun
    @State private var status = ""
    private let repo = RepoAmalan()

    var body: some View {
        VStack(spacing: 16) {
            Text("Jejak (sementara)").font(.headline)
            Text(akaun.pengguna?.uid ?? "belum log masuk").font(.caption2)
            Button("Log masuk Google") {
                Task { do { try await akaun.masukGoogle(); status = "masuk" } catch { status = "\(error)" } }
            }
            Button("Tanda Subuh hari ini") {
                guard let uid = akaun.pengguna?.uid else { status = "belum log masuk"; return }
                Task {
                    do {
                        try await repo.pastikanLalai(uid: uid)
                        var senarai: [Amalan] = []
                        for try await s in repo.amalan(uid: uid) { senarai = s; break }
                        guard let solat = senarai.first(where: { $0.jenis == "solat" }) else { status = "tiada amalan solat"; return }
                        try await repo.tulis(uid: uid, id: solat.id, tarikh: tarikhMyt(),
                                             log: LogHari(slot: ["subuh": ["solat"]], solat: ["subuh"]))
                        status = "ditulis \(solat.id) \(tarikhMyt())"
                    } catch { status = "\(error)" }
                }
            }
            Button("Keluar") { akaun.keluar() }
            Text(status).font(.caption)
        }
        .padding()
    }
}
#endif
