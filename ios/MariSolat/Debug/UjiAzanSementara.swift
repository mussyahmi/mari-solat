#if DEBUG
import SwiftUI
import Teras
import UserNotifications

/// SEMENTARA: semakan manual Tugas 7. Tugas 12 memindahkan butang uji ke Tetapan.
struct UjiAzanSementara: View {
    @State private var status = ""
    private let bekas = Bekas.kongsi

    var body: some View {
        VStack(spacing: 12) {
            Text("Azan (sementara)").font(.headline)
            Button("Hidupkan azan") {
                Task {
                    let izin = await bekas.penjadual.mintaIzin()
                    bekas.tetapan.ubah { t in
                        if t.zon == nil { t.zon = "SGR01"; t.namaZon = "Gombak" }
                        t.azanAktif = true
                    }
                    await bekas.segarkan()
                    status = "izin=\(izin)"
                }
            }
            Button("Uji azan dalam 1 minit") {
                Task {
                    let izin = await bekas.penjadual.mintaIzin()
                    let b = bekas.tetapan.baca().bahasa
                    let p = PermintaanAzan(
                        id: "uji-azan", masa: Date().addingTimeInterval(60), waktu: .zohor,
                        bunyi: bunyiAzan(.zohor),
                        tajuk: TeksAzan.tajuk(.zohor, bahasa: b), isi: TeksAzan.isi(.zohor, bahasa: b))
                    let r = PenjadualAzan.permintaan(
                        p, pencetus: UNTimeIntervalNotificationTrigger(timeInterval: 60, repeats: false))
                    do { try await UNUserNotificationCenter.current().add(r); status = "uji dijadual, izin=\(izin)" }
                    catch { status = "\(error)" }
                    logAzan.notice("uji: dijadual 60s, izin=\(izin, privacy: .public)")
                }
            }
            Button("Togol Asar") {
                bekas.tetapan.ubah { $0.azanWaktu[.asar] = !($0.azanWaktu[.asar] ?? false) }
                status = "asar=\(bekas.tetapan.baca().azanWaktu[.asar] ?? false)"
            }
            Button("Kira menunggu") {
                Task {
                    let s = await UNUserNotificationCenter.current().pendingNotificationRequests()
                    let n = s.count, asar = s.filter { $0.identifier.hasSuffix("-asar") }.count
                    print("pendingNotificationRequests().count = \(n), asar = \(asar)")
                    logAzan.notice("menunggu: \(n) (asar \(asar))")
                    status = "menunggu=\(n) asar=\(asar)"
                }
            }
            Text(status).font(.caption)
        }
        .padding()
    }
}
#endif
