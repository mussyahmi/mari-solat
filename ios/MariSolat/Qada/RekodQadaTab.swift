import SwiftUI
import Teras
import UIKit

/**
 * Tab Rekod (web: `tab === 'rekod'`): kad "Qada hari ini" dengan +1 / − setiap waktu dan Batal log,
 * kemudian baki mengikut waktu (baca sahaja sehingga "Ubah baki"), dan nota "Dikemas kini pada".
 * Data dan tindakan datang daripada pemanggil, supaya pratonton tidak memerlukan Firestore.
 */
struct RekodQadaTab: View {
    @Environment(Tema.self) private var tema
    let rekod: RekodQada
    /// Tarikh tempatan semasa (`YYYY-MM-DD`), dikira semula pada setiap lukisan.
    let hariIni: String
    /// Memuat atau menyimpan: kawalan dimatikan (stor mengabaikan ketikan ketika itu).
    let sibuk: Bool
    @Binding var ubahBaki: Bool
    let onSatu: (SolatQada, Int) -> Void
    let onBatal: () -> Void
    /// Tetapkan baki satu waktu (nombor ditaip).
    let onUbahKira: (SolatQada, Int) -> Void
    /// −/+ baki satu waktu, daripada baki terkini dalam stor.
    let onTambahKira: (SolatQada, Int) -> Void
    /// Baki sedang ditaip (medan dibuka, belum disimpan): snapshot dari peranti lain dipegang.
    var onMenaip: (Bool) -> Void = { _ in }

    @State private var ditaip: SolatQada?
    @State private var teks = ""
    @FocusState private var fokus: SolatQada?

    var body: some View {
        let jumlah = rekod.kira.jumlah
        let selesaiHariIni = bolehBatal(rekod, hariIni: hariIni)
        VStack(alignment: .leading, spacing: 32) {
            if jumlah > 0 || selesaiHariIni {
                kadHariIni(selesaiHariIni: selesaiHariIni)
            }
            bahagianBaki(jumlah: jumlah, selesaiHariIni: selesaiHariIni)
        }
        .padding(.top, 16)
        // Hilang fokus menyimpan nombor yang ditaip (onBlur web): Siap, ketik di luar medan, atau tatal
        // (QadaSkrin: scrollDismissesKeyboard).
        .onChange(of: fokus) { lama, baru in
            if let lama, lama != baru, ditaip == lama { simpanTaip(lama) }
        }
        .onChange(of: ditaip != nil, initial: true) { _, v in onMenaip(v) }
        .onDisappear { onMenaip(false) }
        // Ketik di mana-mana di luar medan menutup papan kekunci; butang yang diketik tetap bertindak.
        // Hanya jika fokus belum berpindah pada ketikan yang sama (ketik kotak nombor lain menetapkan
        // fokus ke kotak itu, dan ia mesti kekal).
        .background {
            let semasa = fokus
            KetikLuarMedan(aktif: semasa != nil) {
                if fokus == semasa { fokus = nil }
            }
        }
        // Pad nombor tiada kekunci Return: "Siap" di atas papan kekunci menyimpan. Dilekatkan pada
        // pandangan yang kekal, bukan pada medan yang muncul bersama fokus.
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button(T.teks("qada_siap_ubah")) { fokus = nil }
            }
        }
    }

    // MARK: Qada hari ini

    @ViewBuilder private func kadHariIni(selesaiHariIni: Bool) -> some View {
        let log = selesaiHariIni ? rekod.logHariIni : .kosong
        let dibuat = log.jumlah
        let capai = dibuat >= rekod.kadarHarian
        Kad {
            HStack(alignment: .firstTextBaseline, spacing: 12) {
                Text(T.teks("qada_hari_ini")).paparan(24).accessibilityAddTraits(.isHeader)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text(T.teks("qada_sasaran_hari", dibuat, rekod.kadarHarian))
                    .font(Fon.jakarta(14, 600)).monospacedDigit()
                    .foregroundStyle(capai ? tema.primary : tema.onSurfaceVariant)
            }
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(tema.surfaceVariant)
                    Capsule().fill(tema.primary)
                        .frame(width: g.size.width * min(CGFloat(dibuat) / CGFloat(max(rekod.kadarHarian, 1)), 1))
                }
            }
            .frame(height: 8)
            .padding(.top, 12)
            .accessibilityHidden(true)
            Text(T.teks(capai ? "qada_sasaran_capai" : "qada_hari_ini_nota"))
                .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 8)

            let baris = SolatQada.allCases.filter { rekod.kira[$0] > 0 || log[$0] > 0 }
            VStack(spacing: 0) {
                ForEach(Array(baris.enumerated()), id: \.element) { i, s in
                    if i > 0 { pembahagi }
                    barisHariIni(s, kini: log[s])
                }
            }
            .padding(.top, 8)

            if selesaiHariIni && rekod.sebelumLog != nil {
                Button(action: onBatal) {
                    Text(T.teks("qada_batal_log")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                        .frame(minHeight: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(sibuk)
                .opacity(sibuk ? 0.5 : 1)
                .padding(.top, 4)
            }
        }
    }

    private func barisHariIni(_ s: SolatQada, kini: Int) -> some View {
        let i = indeksQada(s)
        let nama = namaQada(s)
        return HStack(spacing: 12) {
            CipWaktuQada(solat: s)
            VStack(alignment: .leading, spacing: 0) {
                Text(nama).font(Fon.jakarta(16, 500))
                Text(T.teks("qada_baki", rekod.kira[s])).font(Fon.jakarta(12)).monospacedDigit()
                    .foregroundStyle(tema.onSurfaceVariant)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if kini > 0 {
                ButangBulatQada(simbol: "minus", label: T.teks("qada_kurang_satu", nama),
                                warna: tema.onSurfaceVariant, latar: tema.surfaceVariant) { onSatu(s, -1) }
                    .disabled(sibuk)
                Text(verbatim: "\(kini)").angkaPaparan(20).foregroundStyle(Palet.w[i])
                    .frame(minWidth: 24)
            }
            Button { onSatu(s, 1) } label: {
                Text(verbatim: "+1").font(Fon.jakarta(14, 600)).foregroundStyle(Palet.w[i])
                    .padding(.horizontal, 16).frame(minHeight: 44)
                    .background(Palet.lembut[i], in: Capsule())
                    .contentShape(Capsule())
            }
            .buttonStyle(.plain)
            .disabled(sibuk || rekod.kira[s] == 0)
            .opacity(sibuk || rekod.kira[s] == 0 ? 0.4 : 1)
            .accessibilityLabel(T.teks("qada_satu_selesai", nama))
        }
        .padding(.vertical, 6)
    }

    // MARK: Baki mengikut waktu

    @ViewBuilder private func bahagianBaki(jumlah: Int, selesaiHariIni: Bool) -> some View {
        let mula = jumlah == 0 && !selesaiHariIni
        let boleh = ubahBaki || mula
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 12) {
                Text(T.teks("qada_baki_mengikut_waktu")).paparan(24).accessibilityAddTraits(.isHeader)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if !ubahBaki {
                    ButangPil(label: T.teks("qada_ubah_baki"), utama: false) { ubahBaki = true }
                        .disabled(sibuk)
                        .fixedSize()
                }
            }
            if boleh {
                Text(T.teks(mula ? "qada_mula_baki" : "qada_ubah_baki_nota"))
                    .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, 8)
            }
            Kad(padding: 0) {
                ForEach(Array(SolatQada.allCases.enumerated()), id: \.element) { i, s in
                    if i > 0 { pembahagi }
                    barisBaki(s, boleh: boleh)
                }
                .padding(.horizontal, 16)
            }
            .padding(.top, 16)
            if ubahBaki {
                ButangPil(label: T.teks("qada_siap_ubah")) {
                    if let d = ditaip { simpanTaip(d) }
                    fokus = nil
                    ubahBaki = false
                }
                .padding(.top, 16)
            }
            if jumlah > 0, let p = rekod.solatDikemaskini, !p.isEmpty, let masa = masaQada(rekod.masaDikemaskini) {
                Text(verbatim: "\(T.teks("qada_dikemas_kini_pada")) \(namaDikemaskini(p)), \(masa)")
                    .font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                    .padding(.top, 20)
            }
        }
    }

    private func barisBaki(_ s: SolatQada, boleh: Bool) -> some View {
        let i = indeksQada(s)
        let n = rekod.kira[s]
        let nama = namaQada(s)
        let warnaNombor = n == 0 ? tema.onSurfaceVariant : Palet.w[i]
        return HStack(spacing: 12) {
            CipWaktuQada(solat: s)
            Text(nama).font(Fon.jakarta(16, 500)).frame(maxWidth: .infinity, alignment: .leading)
            if boleh {
                HStack(spacing: 0) {
                    ButangBulatQada(simbol: "minus", label: T.teks("qada_kurang", nama),
                                    warna: tema.onSurfaceVariant, latar: tema.surfaceVariant) { tambah(s, -1) }
                        .disabled(sibuk || n == 0)
                    if ditaip == s {
                        TextField("", text: $teks)
                            .keyboardType(.numberPad)
                            .focused($fokus, equals: s)
                            .multilineTextAlignment(.center)
                            .angkaPaparan(20)
                            .foregroundStyle(Palet.w[i])
                            .frame(width: 56, height: 36)
                            .background(tema.surfaceVariant, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                            .onSubmit { simpanTaip(s) }
                            .accessibilityLabel(T.teks("qada_taip", nama))
                    } else {
                        Button {
                            if let d = ditaip { simpanTaip(d) }
                            teks = String(n)
                            ditaip = s
                            fokus = s
                        } label: {
                            Text(verbatim: "\(n)").angkaPaparan(20).foregroundStyle(warnaNombor)
                                .frame(minWidth: 48, minHeight: 44).contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .disabled(sibuk)
                        .accessibilityLabel(T.teks("qada_taip", nama))
                        .accessibilityValue("\(n)")
                    }
                    ButangBulatQada(simbol: "plus", label: T.teks("qada_tambah", nama),
                                    warna: Palet.w[i], latar: Palet.lembut[i]) { tambah(s, 1) }
                        .disabled(sibuk)
                }
            } else {
                Text(verbatim: "\(n)").angkaPaparan(20).foregroundStyle(warnaNombor)
            }
        }
        .padding(.vertical, boleh ? 2 : 12)
        .frame(minHeight: 60)
    }

    /// `commitPrayerEdit` web: kosong / bukan nombor menjadi 0 (Teras mengehadkan negatif ke 0).
    private func simpanTaip(_ s: SolatQada) {
        guard ditaip == s else { return }
        ditaip = nil
        let nilai = Int(teks.trimmingCharacters(in: .whitespaces)) ?? 0
        if nilai != rekod.kira[s] { onUbahKira(s, max(0, nilai)) }
    }

    /// −/+ baki, juga menutup papan kekunci. Baris yang sedang ditaip: nombor ditaip ±1 dalam satu
    /// tulisan. Baris lain: nombor ditaip disimpan, kemudian ±1 daripada baki terkini (stor menyimpan
    /// kedua-duanya walaupun ketikan dan simpanan bertindih).
    private func tambah(_ s: SolatQada, _ delta: Int) {
        if ditaip == s {
            ditaip = nil
            fokus = nil
            onUbahKira(s, max(0, (Int(teks.trimmingCharacters(in: .whitespaces)) ?? 0) + delta))
        } else {
            if let d = ditaip { simpanTaip(d) }
            fokus = nil
            onTambahKira(s, delta)
        }
    }

    private var pembahagi: some View {
        Rectangle().fill(tema.warnaPembahagi).frame(height: 1)
    }
}

/// Pengecam ketik pada tetingkap: ketikan di luar medan teks menutup papan kekunci. Ia tidak
/// membatalkan atau melewatkan sentuhan (`cancelsTouchesInView` palsu) dan dikenali serentak dengan
/// semua pengecam lain, jadi butang dan tatalan di bawah jari menerima ketikan yang sama seperti biasa.
private struct KetikLuarMedan: UIViewRepresentable {
    let aktif: Bool
    let onKetik: () -> Void

    func makeCoordinator() -> Penyelaras { Penyelaras() }

    func makeUIView(context: Context) -> PandanganLekap {
        let v = PandanganLekap()
        v.isUserInteractionEnabled = false
        v.pengecam = context.coordinator.pengecam
        return v
    }

    func updateUIView(_ v: PandanganLekap, context: Context) {
        context.coordinator.onKetik = onKetik
        context.coordinator.pengecam.isEnabled = aktif
    }

    static func dismantleUIView(_ v: PandanganLekap, coordinator: Penyelaras) {
        v.pengecam = nil
    }

    /// Memasang pengecam pada tetingkap bila pandangan ini masuk ke dalamnya, dan menanggalkannya bila keluar.
    final class PandanganLekap: UIView {
        var pengecam: UITapGestureRecognizer? {
            didSet {
                if oldValue !== pengecam, let lama = oldValue { lama.view?.removeGestureRecognizer(lama) }
                pasang()
            }
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            pasang()
        }

        private func pasang() {
            guard let pengecam else { return }
            if let window {
                if pengecam.view !== window { window.addGestureRecognizer(pengecam) }
            } else {
                pengecam.view?.removeGestureRecognizer(pengecam)
            }
        }
    }

    final class Penyelaras: NSObject, UIGestureRecognizerDelegate {
        var onKetik: () -> Void = {}
        lazy var pengecam: UITapGestureRecognizer = {
            let g = UITapGestureRecognizer(target: self, action: #selector(diketik))
            g.cancelsTouchesInView = false
            g.delaysTouchesBegan = false
            g.delaysTouchesEnded = false
            g.isEnabled = false
            g.delegate = self
            return g
        }()

        @objc private func diketik(_ g: UITapGestureRecognizer) {
            if g.state == .ended { onKetik() }
        }

        /// Ketikan dalam medan teks (memindah kursor) tidak menutup papan kekunci.
        func gestureRecognizer(_ g: UIGestureRecognizer, shouldReceive t: UITouch) -> Bool {
            var v = t.view
            while let x = v {
                if x is UITextField || x is UITextView { return false }
                v = x.superview
            }
            return true
        }

        func gestureRecognizer(_ g: UIGestureRecognizer,
                               shouldRecognizeSimultaneouslyWith lain: UIGestureRecognizer) -> Bool { true }
    }
}

#if DEBUG
private struct PratontonRekod: View {
    @State var ubah = false
    let rekod: RekodQada
    var body: some View {
        ScrollView {
            RekodQadaTab(rekod: rekod, hariIni: tarikhTempatan(Date()), sibuk: false, ubahBaki: $ubah,
                         onSatu: { _, _ in }, onBatal: {}, onUbahKira: { _, _ in }, onTambahKira: { _, _ in })
                .padding(16)
        }
        .environment(temaPratonton())
    }
}

#Preview("Rekod") { PratontonRekod(rekod: REKOD_CONTOH) }
#Preview("Rekod, ubah baki") { PratontonRekod(ubah: true, rekod: REKOD_CONTOH) }
#Preview("Rekod, kosong") { PratontonRekod(rekod: .baharu) }
#endif
