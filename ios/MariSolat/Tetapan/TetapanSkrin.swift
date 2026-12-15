import SwiftUI
import Teras
import UserNotifications

private let PANGKAL_WEB = "https://marisolat.web.app"

@MainActor
private func bukaLaman(_ laluan: String) {
    if let url = URL(string: "\(PANGKAL_WEB)/\(laluan)") { bukaPautan(url) }
}

private func labelWaktu(_ w: Waktu) -> String { T.teks("waktu_\(w.rawValue)") }

/// Versi aplikasi (CFBundleShortVersionString).
var versiApl: String {
    Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
}

/**
 * Tetapan (TetapanSkrin Android, /tetapan web): zon, cara zon dipilih, azan, bahasa, rupa,
 * akaun (termasuk padam akaun), pautan Apa yang baru dan Dasar privasi, dan aplikasi lain.
 */
struct TetapanSkrin: View {
    @Environment(Tema.self) private var tema
    @Environment(Akaun.self) private var akaun
    @Environment(\.scenePhase) private var fasa
    @State private var model = TetapanModel()
    @State private var dialogZon = false
    @State private var dialogPadam = false
    @Environment(ProfilAkaun.self) private var profil
    /// Buka pemilih samaran (dibentangkan oleh Kerangka, dikongsi dengan lembaran akaun).
    let onSamaran: () -> Void
    /// Kembali ke senarai Lagi (butang di atas atau leret dari tepi kiri).
    let onKembali: () -> Void
    /// Zon dipilih atau dikesan: teks pengesahan web ("Zon ditetapkan ke ..."); kerangka pergi ke Hari ini.
    let onZon: (String) -> Void

    var body: some View {
        let t = tema.tetapan
        SkrolTab {
            Button(action: onKembali) {
                HStack(spacing: 4) {
                    Image(systemName: "chevron.left").font(.system(size: 14, weight: .semibold))
                    Text(T.teks("tab_lagi")).font(Fon.jakarta(14, 600))
                }
                .foregroundStyle(tema.primary)
                .kawasanSentuh()
            }
            .buttonStyle(.plain)
            TajukHalaman(tajuk: T.teks("tab_tetapan"), lede: T.teks("tetapan_lede"))
            kadZon(t)
            kadCara
            kadAzan(t)
            kadBahasa(t)
            kadRupa(t)
            kadAkaun
            KadPautan(ikon: "gift", i: 2, tajuk: T.teks("tetapan_apa_baru"),
                      huraian: T.teks("tetapan_versi", versiApl)) { bukaLaman("apa-baru") }
            KadPautan(ikon: "checkmark.shield", i: 4, tajuk: T.teks("tetapan_privasi"),
                      huraian: T.teks("tetapan_privasi_huraian")) { bukaLaman("privasi") }
            kadAplikasiLain
        }
        // Leret dari tepi kiri untuk kembali, seperti Peringatan.
        .simultaneousGesture(
            DragGesture(minimumDistance: 20).onEnded { g in
                if g.startLocation.x < 32 && g.translation.width > 80 && abs(g.translation.height) < 60 { onKembali() }
            }
        )
        .task { model.semakLokasi(); await model.semakNotif() }
        .onChange(of: fasa) { _, f in
            // Kembali dari Tetapan iOS: kebenaran notifikasi atau lokasi mungkin berubah.
            if f == .active { model.semakLokasi(); Task { await model.semakNotif() } }
        }
        .onChange(of: akaun.pengguna?.uid, initial: true) { _, uid in model.penggunaBerubah(uid) }
        .sheet(isPresented: $dialogZon) {
            PilihZonSkrin(api: model.api, onPilih: { z in
                dialogZon = false
                model.pilihZon(z)
                onZon(T.teks("zon_ditetapkan", z.daerah))
            },
                          onTutup: { dialogZon = false })
        }
        .alert(T.teks("tetapan_padam_tajuk"), isPresented: $dialogPadam) {
            Button(T.teks("tetapan_batal"), role: .cancel) {}
            Button(T.teks("tetapan_padam_sahkan"), role: .destructive) { model.padamAkaun(akaun) }
        } message: {
            Text(T.teks("tetapan_padam_isi"))
        }
    }

    // MARK: Zon

    /// Zon: satu-satunya fakta utama halaman ini, dipaparkan sebesar tajuk.
    private func kadZon(_ t: Tetapan) -> some View {
        Kad {
            KepalaKad(ikon: "mappin.and.ellipse", i: 2, tajuk: T.teks("tetapan_zon_anda"))
            VStack(alignment: .leading, spacing: 12) {
                Text(t.namaZon ?? T.teks("tetapan_zon_tiada"))
                    .paparan(36)
                    .foregroundStyle(t.namaZon == nil ? tema.onSurfaceVariant : tema.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                if let zon = t.zon {
                    Text(verbatim: zon)
                        .font(Fon.jakarta(14, 600))
                        .foregroundStyle(tema.onPrimaryContainer)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 4)
                        .background(tema.primaryContainer, in: Capsule())
                }
                if model.kesanGagal {
                    Text(T.teks("tetapan_kesan_gagal")).font(Fon.kecil).foregroundStyle(tema.error)
                }
                // Zon automatik sahaja: zon pilihan sendiri tidak pernah ditukar oleh widget.
                if !t.zonManual && model.lokasiApl == true {
                    if model.lokasiWidget == true {
                        Text(T.teks("tetapan_zon_widget_hidup")).font(Fon.kecil)
                            .foregroundStyle(tema.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    } else if model.lokasiWidget == false {
                        Nota(isi: T.teks("tetapan_zon_widget_isi"), butang: T.teks("tetapan_zon_widget_butang")) {
                            bukaTetapanApl()
                        }
                    }
                }
            }
            .padding(.top, 20)
            Alir(jarak: 12, jarakBaris: 12) {
                ButangIkon(ikon: "pencil", label: T.teks("zon_pilih"), gaya: .utama) { dialogZon = true }
                ButangIkon(ikon: "location", label: T.teks(model.mengesan ? "tetapan_mengesan" : "tetapan_kesan_semula"),
                           gaya: .garis, sibuk: model.mengesan) {
                    model.kesan { z in onZon(T.teks("zon_dikesan", z.daerah)) }
                }
                    .disabled(model.mengesan)
            }
            .padding(.top, 24)
        }
    }

    private var kadCara: some View {
        Kad {
            KepalaKad(ikon: "info.circle", i: 5, tajuk: T.teks("tetapan_cara_tajuk"))
            Group {
                Text(T.teks("tetapan_cara1")).padding(.top, 16)
                Text(T.teks("tetapan_cara2")).padding(.top, 12)
            }
            .font(Fon.jakarta(16))
            .lineSpacing(6)
            .foregroundStyle(tema.onSurfaceVariant)
        }
    }

    // MARK: Azan

    private func kadAzan(_ t: Tetapan) -> some View {
        Kad(jarak: 12) {
            KepalaKad(ikon: "bell.badge", i: 0, tajuk: T.teks("tetapan_azan"))
            BarisSuis(label: T.teks("tetapan_azan_utama"), hidup: t.azanAktif, warna: nil) { model.setAzan($0) }
                .padding(.top, 4)
            if t.azanAktif {
                Rectangle().fill(tema.warnaPembahagi).frame(height: 1)
                ForEach(Waktu.fardu, id: \.self) { w in
                    BarisSuis(label: labelWaktu(w), hidup: t.azanWaktu[w] ?? false, warna: warnaWaktu(w)) {
                        model.setWaktu(w, $0)
                    }
                }
                Text(T.teks("tetapan_azan_senyap")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                if model.notifBoleh == false {
                    Nota(isi: T.teks("tetapan_notif_disekat"), butang: T.teks("tetapan_notif_butang")) { bukaTetapanApl() }
                }
            }
            #if DEBUG
            UjiAzanDebug()
            #endif
        }
    }

    // MARK: Bahasa dan rupa

    private func kadBahasa(_ t: Tetapan) -> some View {
        Kad {
            KepalaKad(ikon: "character.bubble", i: 0, tajuk: T.teks("tetapan_bahasa"))
            // Disimpan sahaja; Bekas menjadual semula azan dalam bahasa baharu.
            PilSegmen(pilihan: [("ms", T.teks("bahasa_ms")), ("en", T.teks("bahasa_en"))],
                      terpilih: t.bahasa, penuh: true, teksAksenGelap: true,
                      ikon: { _, aktif in
                          AnyView(Group {
                              if aktif {
                                  Image(systemName: "checkmark").font(.system(size: 13, weight: .bold))
                                      .foregroundStyle(tema.primary)
                              }
                          })
                      }) { model.setBahasa($0) }
                .padding(.top, 16)
        }
    }

    private func kadRupa(_ t: Tetapan) -> some View {
        Kad {
            KepalaKad(ikon: "paintpalette", i: 3, tajuk: T.teks("tetapan_rupa"))
            Text(T.teks("tetapan_warna_tema")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 16)
            Alir(jarak: 12, jarakBaris: 12) {
                ForEach(SUSUNAN_AKSEN, id: \.self) { a in
                    Swatch(id: a, terpilih: t.aksen == a) { model.setAksen(a) }
                }
            }
            .padding(.top, 12)
            Text(T.teks("tetapan_mod")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 20)
            pilMod(t)
                .padding(.top, 12)
            Text(T.teks("tetapan_saiz_teks")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                .padding(.top, 20)
            pilSaiz(t)
                .padding(.top, 12)
        }
    }

    /// Saiz teks: "Aa" dilukis pada saiz pilihan itu (14/16/18, seperti web) di atas namanya.
    private func pilSaiz(_ t: Tetapan) -> some View {
        let pilihan: [(String, String)] = SaizTeks.semua.map { ($0.id, T.teks("saiz_\($0.id)")) }
        let contoh: [String: CGFloat] = ["kecil": 14, "sederhana": 16, "normal": 18]
        return PilSegmen(pilihan: pilihan, terpilih: SaizTeks.sah(t.saizTeks), penuh: true, teksAksenGelap: true,
                         ikon: { kod, aktif in
                             AnyView(Text(verbatim: "Aa").font(Fon.jakarta(contoh[kod] ?? 16, aktif ? 600 : 400))
                                 .accessibilityHidden(true))
                         }, menegak: true) { model.setSaizTeks($0) }
    }

    private func pilMod(_ t: Tetapan) -> some View {
        let pilihan: [(String, String)] = [("cerah", T.teks("tetapan_cerah")), ("gelap", T.teks("tetapan_gelap")),
                                           ("sistem", T.teks("tetapan_sistem"))]
        let terpilih: String = t.gelap.map { $0 ? "gelap" : "cerah" } ?? "sistem"
        return PilSegmen(pilihan: pilihan, terpilih: terpilih, penuh: true, teksAksenGelap: true,
                         ikon: ikonMod) { (kod: String) in
            model.setGelap(kod == "sistem" ? nil : kod == "gelap")
        }
    }

    private func ikonMod(_ kod: String, _ aktif: Bool) -> AnyView {
        let nama = kod == "cerah" ? "sun.max" : (kod == "gelap" ? "moon" : "circle.lefthalf.filled")
        return AnyView(Image(systemName: nama).font(.system(size: 14)))
    }

    // MARK: Akaun

    /// Di web akaun di butang avatar kepala; di sini satu kad.
    private var kadAkaun: some View {
        Kad(jarak: 12) {
            KepalaKad(ikon: "person", i: 5, tajuk: T.teks("tetapan_akaun"))
                .padding(.bottom, 4)
            statusPadam
            if let u = akaun.pengguna {
                akaunMasuk(email: u.email)
            } else {
                akaunKeluar
            }
        }
    }

    @ViewBuilder private var statusPadam: some View {
        switch model.padam {
        case .memadam:
            HStack(spacing: 12) {
                ProgressView().tint(tema.primary)
                Text(T.teks("tetapan_memadam"))
            }
        case .akaunKekal:
            Text(T.teks("tetapan_padam_separuh")).foregroundStyle(tema.error)
        case .gagal:
            Text(T.teks("tetapan_padam_gagal")).foregroundStyle(tema.error)
        case .siap:
            Text(T.teks("tetapan_padam_siap"))
        case .sedia:
            EmptyView()
        }
    }

    @ViewBuilder private func akaunMasuk(email: String?) -> some View {
        barisSamaran
        if let email {
            Text(email).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
        }
        let kekal = model.padam == .akaunKekal
        Alir(jarak: 8, jarakBaris: 8) {
            ButangIkon(label: T.teks("tetapan_log_keluar"), gaya: .lembut) { model.logKeluar(akaun) }
            ButangIkon(label: T.teks(kekal ? "tetapan_padam_cuba" : "tetapan_padam"), gaya: .bahaya) {
                // Selepas separuh berjaya, cuba semula terus tanpa dialog kedua.
                if kekal { model.padamAkaun(akaun) } else { dialogPadam = true }
            }
        }
        .disabled(model.padam == .memadam)
    }

    /// Nama samaran (bukan nama Google): baris yang boleh disentuh, membuka pemilih.
    private var barisSamaran: some View {
        VStack(alignment: .leading, spacing: 4) {
            Button {
                profil.bukaSamaran()
                onSamaran()
            } label: {
                HStack(spacing: 12) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text(T.teks("tetapan_samaran")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                        if let s = profil.samaran {
                            Text(verbatim: s).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                        } else {
                            Text(T.teks("tetapan_samaran_pilih")).font(Fon.jakarta(16, 600)).foregroundStyle(tema.primary)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "chevron.right").font(.system(size: 14, weight: .medium))
                        .foregroundStyle(tema.onSurfaceVariant)
                        .accessibilityHidden(true)
                }
                .frame(minHeight: 44)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if profil.samaranDikemaskini {
                Text(T.teks("tetapan_samaran_siap")).font(Fon.kecil).foregroundStyle(tema.primary)
            }
        }
    }

    @ViewBuilder private var akaunKeluar: some View {
        if model.padam != .siap {
            Text(T.teks("tetapan_akaun_tiada")).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
        }
        if model.logMasukGagal {
            Text(T.teks("tetapan_log_masuk_gagal")).foregroundStyle(tema.error)
        }
        // Satu tindakan utama sahaja (Pilih zon); log masuk ialah butang garis.
        ButangIkon(label: T.teks("tetapan_log_masuk"), gaya: .garis, sibuk: model.sedangMasuk) {
            model.logMasuk(akaun)
        }
        .disabled(model.sedangMasuk)
    }

    // MARK: Aplikasi lain

    /// Satu-satunya rujukan kepada aplikasi lain, di Tetapan sahaja (seperti web).
    private var kadAplikasiLain: some View {
        Kad {
            KepalaKad(ikon: "square.grid.2x2", i: 4, tajuk: T.teks("tetapan_aplikasi_lain"))
            Button {
                if let url = URL(string: "https://kirapoket.web.app") { bukaPautan(url) }
            } label: {
                HStack(spacing: 16) {
                    Image("kirapoket").resizable().interpolation(.high)
                        .frame(width: 44, height: 44)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .accessibilityHidden(true)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(verbatim: "KiraPoket").font(Fon.jakarta(16, 600))
                        Text(T.teks("tetapan_kirapoket")).font(Fon.kecil).lineSpacing(4)
                            .foregroundStyle(tema.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "arrow.up.right.square")
                        .font(.system(size: 14))
                        .foregroundStyle(tema.onSurfaceVariant)
                        .frame(width: 36, height: 36)
                        .background(tema.surfaceVariant, in: Circle())
                        .accessibilityHidden(true)
                }
                .padding(8)
                .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            }
            .buttonStyle(.plain)
            .padding(.top, 12)
        }
    }
}

// MARK: - Komponen setempat

/// Baris label dan suis; titik warna waktu bagi suis setiap solat.
private struct BarisSuis: View {
    @Environment(Tema.self) private var tema
    let label: String
    let hidup: Bool
    let warna: Color?
    let onUbah: (Bool) -> Void

    var body: some View {
        Toggle(isOn: Binding(get: { hidup }, set: onUbah)) {
            HStack(spacing: 12) {
                if let warna { Circle().fill(warna).frame(width: 10, height: 10).accessibilityHidden(true) }
                Text(label).font(Fon.badan).foregroundStyle(tema.onSurface)
            }
        }
        .tint(tema.primary)
    }
}

/// Nota amaran dengan butang (notifikasi disekat).
private struct Nota: View {
    let isi: String
    let butang: String
    let onKlik: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(isi).font(Fon.kecil).fixedSize(horizontal: false, vertical: true)
            ButangIkon(label: butang, gaya: .garis, aksi: onKlik)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(Palet.lembut[4], in: RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

/// Butang pil dengan ikon pilihan: utama (primary), lembut (primaryContainer), garis, bahaya.
struct ButangIkon: View {
    enum Gaya { case utama, lembut, garis, bahaya }
    @Environment(Tema.self) private var tema
    @Environment(\.isEnabled) private var aktif
    var ikon: String?
    let label: String
    let gaya: Gaya
    var sibuk = false
    var penuh = false
    let aksi: () -> Void

    var body: some View {
        let (latar, teks): (Color, Color) = switch gaya {
        case .utama: (tema.primary, tema.onPrimary)
        case .lembut: (tema.primaryContainer, tema.onPrimaryContainer)
        case .garis: (.clear, tema.primary)
        case .bahaya: (.clear, tema.error)
        }
        Button(action: aksi) {
            HStack(spacing: 8) {
                if sibuk {
                    ProgressView().controlSize(.small).tint(teks)
                } else if let ikon {
                    Image(systemName: ikon).font(.system(size: 14, weight: .medium))
                }
                Text(label).font(Fon.jakarta(14, 500))
            }
            .foregroundStyle(teks)
            .padding(.horizontal, ikon == nil && !sibuk ? 20 : 24)
            .frame(maxWidth: penuh ? .infinity : nil, minHeight: 44)
            .background(latar, in: Capsule())
            .overlay {
                if gaya == .garis { Capsule().strokeBorder(tema.outline, lineWidth: 1) }
                if gaya == .bahaya { Capsule().strokeBorder(tema.error, lineWidth: 1) }
            }
            .contentShape(Capsule())
            .opacity(aktif ? 1 : 0.6)
        }
        .buttonStyle(.plain)
    }
}

/// Kad pautan (Apa yang baru, Dasar privasi): cip ikon, tajuk, huraian dan anak panah.
private struct KadPautan: View {
    @Environment(Tema.self) private var tema
    let ikon: String
    let i: Int
    let tajuk: String
    let huraian: String
    let onKlik: () -> Void

    var body: some View {
        Kad(onClick: onKlik) {
            HStack(spacing: 12) {
                CipIkon(ikon, i: i)
                VStack(alignment: .leading, spacing: 0) {
                    Text(tajuk).font(Fon.jakarta(16, 600)).foregroundStyle(tema.onSurface)
                    Text(huraian).font(Fon.kecil).foregroundStyle(tema.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.right").font(.system(size: 14, weight: .medium))
                    .foregroundStyle(tema.onSurfaceVariant)
                    .accessibilityHidden(true)
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isLink)
    }
}

/// Bulatan warna tema seperti PemilihAksen web: `oklch(0.6 0.15 rona)`, cincin bila dipilih.
private struct Swatch: View {
    @Environment(Tema.self) private var tema
    let id: String
    let terpilih: Bool
    let onKlik: () -> Void

    var body: some View {
        Button(action: onKlik) {
            Circle()
                .fill(Color(UIColor(oklch(0.6, 0.15, ronaAksen(id)))))
                .bayangKad()
                .overlay {
                    if terpilih {
                        Image(systemName: "checkmark").font(.system(size: 16, weight: .bold)).foregroundStyle(.white)
                    }
                }
                .padding(4)
                .frame(width: 44, height: 44)
                .overlay { if terpilih { Circle().strokeBorder(tema.onSurface, lineWidth: 2) } }
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(T.teks("aksen_\(id)"))
        .accessibilityAddTraits(terpilih ? .isSelected : [])
    }
}

#if DEBUG
/// Hanya binaan nyahpepijat: menjadualkan azan ujian (Zohor) dalam seminit.
private struct UjiAzanDebug: View {
    @Environment(Tema.self) private var tema
    @State private var siap = false

    var body: some View {
        Rectangle().fill(tema.warnaPembahagi).frame(height: 1)
        ButangIkon(label: T.teks("uji_azan"), gaya: .garis) {
            Task {
                let bekas = Bekas.kongsi
                _ = await bekas.penjadual.mintaIzin()
                let t = bekas.tetapan.baca(), b = t.bahasa
                let masa = Date().addingTimeInterval(60)
                let p = PermintaanAzan(
                    id: "uji-azan", masa: masa, waktu: .zohor,
                    bunyi: bunyiAzan(.zohor),
                    tajuk: TeksAzan.tajuk(.zohor, masa: masa, bahasa: b), isi: TeksAzan.isi(.zohor, zon: t.namaZon, bahasa: b))
                let r = PenjadualAzan.permintaan(
                    p, pencetus: UNTimeIntervalNotificationTrigger(timeInterval: 60, repeats: false))
                do {
                    try await UNUserNotificationCenter.current().add(r)
                    siap = true
                } catch {
                    logAzan.error("uji: \(error.localizedDescription, privacy: .public)")
                }
            }
        }
        if siap { Text(T.teks("uji_azan_siap")).font(Fon.kecil) }
    }
}
#endif
