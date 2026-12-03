import SwiftUI
import Teras

@main
struct MariSolatApp: App {
    private let kumpulan = FileManager.default
        .containerURL(forSecurityApplicationGroupIdentifier: "group.app.marisolat")

    init() {
        print("MARISOLAT_CONTAINER_URL: \(kumpulan?.path ?? "nil")")
    }

    var body: some Scene {
        WindowGroup {
            // Placeholder; paparan sebenar datang pada tugas kemudian.
            Text(kumpulan?.path ?? "nil").font(.caption2)
        }
    }
}
