import FirebaseAuth
import FirebaseFirestore
import Foundation
import Teras
import UIKit

/// Rekod lawatan harian tanpa nama ke koleksi `visits` (sumber "ios"), sekali sehari seperti web.
/// Senyap: sebarang kegagalan diabaikan; tarikh hanya disimpan selepas tulisan berjaya.
@MainActor
enum RekodLawatan {
    private static let kunciUuid = "msolat_uid"
    private static let kunciTarikh = "msolat_visit_date"
    private static var sedangJalan = false

    static func rekod(defaults: UserDefaults, zon: String?) async {
        let kini = Date()
        guard !sedangJalan,
              perluRekodLawatan(terakhir: defaults.string(forKey: kunciTarikh), kini: kini) else { return }
        sedangJalan = true
        defer { sedangJalan = false }

        // Tunggu Auth memulih keadaan (panggilan pertama pendengar) supaya uid disertakan.
        let uid = await uidSelepasPulih()

        let uuid: String
        if let a = defaults.string(forKey: kunciUuid), !a.isEmpty { uuid = a } else {
            uuid = UUID().uuidString
            defaults.set(uuid, forKey: kunciUuid)
        }
        var data: [String: Any] = [
            "uuid": uuid,
            "zone": zon ?? "",
            "timestamp": Timestamp(date: kini),
            "ua": ua(),
            "sumber": "ios",
        ]
        if let uid { data["uid"] = uid }
        do {
            _ = try await Firestore.firestore().collection("visits").addDocument(data: data)
            defaults.set(kunciLawatan(kini), forKey: kunciTarikh)
        } catch {}
    }

    private static func uidSelepasPulih() async -> String? {
        await withCheckedContinuation { (k: CheckedContinuation<String?, Never>) in
            var pegang: AuthStateDidChangeListenerHandle?
            var selesai = false
            pegang = Auth.auth().addStateDidChangeListener { auth, u in
                guard !selesai else { return }
                selesai = true
                if let p = pegang { auth.removeStateDidChangeListener(p) }
                k.resume(returning: u?.uid)
            }
        }
    }

    private static func ua() -> String {
        var sys = utsname()
        uname(&sys)
        let model = withUnsafePointer(to: &sys.machine) {
            $0.withMemoryRebound(to: CChar.self, capacity: Int(_SYS_NAMELEN)) { String(cString: $0) }
        }
        let versi = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
        let d = UIDevice.current
        return uaLawatan(versi: versi, model: model, namaOS: d.systemName, versiOS: d.systemVersion)
    }
}
