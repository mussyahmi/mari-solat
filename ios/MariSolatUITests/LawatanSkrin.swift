import XCTest

/// Bukan ujian tingkah laku: lawatan yang memandu aplikasi pada telefon sebenar dan
/// menyimpan tangkapan skrin setiap hentian, dalam mod Cerah dan Gelap, supaya perubahan
/// reka bentuk (DESIGN.md) boleh disemak tanpa sesiapa menatal sendiri. Jalankan pada akaun
/// demo, kerana tangkapan menunjukkan apa sahaja akaun yang log masuk pada telefon.
///
///     xcodebuild test -scheme LawatanSkrin -destination 'id=<udid iPhone>' \
///       -resultBundlePath lawatan.xcresult
///     xcrun xcresulttool export attachments --path lawatan.xcresult --output-path tangkapan
///
/// Ia tidak pernah menyimpan apa-apa ke akaun. Ia hanya menukar tab, menatal, memilih zon
/// (tetapan pada telefon sahaja) jika belum ada, menukar Mod tema (dikembalikan ke Sistem
/// di hujung), dan membuka pengesahan padam akaun lalu menekan Batal. Butang padam dalam
/// pengesahan tidak pernah disentuh.
final class LawatanSkrin: XCTestCase {
    override func setUp() { continueAfterFailure = true }

    func testCerah() { lawatan(mod: ["Cerah", "Light"], awalan: "cerah") }
    func testGelap() { lawatan(mod: ["Gelap", "Dark"], awalan: "gelap") }

    // MARK: - Lawatan

    private func lawatan(mod: [String], awalan p: String) {
        let app = lancar()
        tetapkanMod(mod, app)
        defer { tetapkanMod(["Sistem", "System"], app) }

        tab(["Hari ini", "Today"], app)
        tatalKeAtas(app)
        tangkap("\(p)-hariini-1", app)
        for i in 2...4 { app.swipeUp(velocity: .slow); tangkap("\(p)-hariini-\(i)", app) }

        tab(["Jejak Ibadah", "Ibadah Tracker"], app)
        tatalKeAtas(app)
        tangkap("\(p)-jejak-1", app)
        for i in 2...4 { app.swipeUp(velocity: .slow); tangkap("\(p)-jejak-\(i)", app) }

        // Qada: tanpa log masuk (simulator) hanya kad log masuk; dengan log masuk, Rekod dan Cabaran.
        tab(["Qada"], app)
        sleep(2)
        tatalKeAtas(app)
        tangkap("\(p)-qada-1", app)
        for i in 2...3 { app.swipeUp(velocity: .slow); tangkap("\(p)-qada-\(i)", app) }
        if let cabaran = cari(app.buttons, ["Cabaran", "Challenge"], app) {
            tatalKeAtas(app)
            if cabaran.isHittable { cabaran.tap(); sleep(2) }
            tangkap("\(p)-qada-cabaran-1", app)
            for i in 2...3 { app.swipeUp(velocity: .slow); tangkap("\(p)-qada-cabaran-\(i)", app) }
        }

        tab(["Kiblat", "Qibla"], app)
        sleep(2)
        tatalKeAtas(app)
        tangkap("\(p)-kiblat-1", app)
        app.swipeUp(velocity: .slow)
        tangkap("\(p)-kiblat-2", app)

        // Dua kali: tetapkanMod meninggalkan Tetapan terbuka dalam Lagi; ketik semula kembali ke senarai.
        tab(["Lagi", "More"], app)
        tab(["Lagi", "More"], app)
        tatalKeAtas(app)
        tangkap("\(p)-lagi-1", app)
        app.swipeUp(velocity: .slow)
        tangkap("\(p)-lagi-2", app)

        bukaTetapan(app)
        tatalKeAtas(app)
        tangkap("\(p)-tetapan-1", app)
        for i in 2...3 { app.swipeUp(velocity: .slow); tangkap("\(p)-tetapan-\(i)", app) }

        // Pengesahan padam akaun: tangkap, kemudian Batal. Tidak pernah menekan Padam.
        if let padam = cari(app.buttons, ["Padam akaun", "Delete account"], app) {
            padam.tap()
            let alert = app.alerts.firstMatch
            if alert.waitForExistence(timeout: 5) {
                tangkap("\(p)-pengesahan-padam", app)
                if let batal = ["Batal", "Cancel"].map({ alert.buttons[$0] }).first(where: { $0.exists }) {
                    batal.tap()
                } else {
                    app.terminate(); app.launch()
                }
            }
        }
    }

    // MARK: - Pembantu

    private func lancar() -> XCUIApplication {
        let app = XCUIApplication()
        app.launch()
        pastikanZon(app)
        sleep(3)
        return app
    }

    /// Jika Hari ini meminta zon, pilih WLY01 melalui carian pemilih zon.
    private func pastikanZon(_ app: XCUIApplication) {
        let tiadaZon = ["Pilih zon anda", "Choose your zone"].contains { app.staticTexts[$0].waitForExistence(timeout: 4) }
        guard tiadaZon else { return }
        guard let pilih = ["Pilih zon", "Choose zone"].map({ app.buttons[$0] }).first(where: { $0.exists }) else { return }
        pilih.tap()
        let medan = app.textFields.firstMatch
        guard medan.waitForExistence(timeout: 10) else { return }
        medan.tap()
        medan.typeText("WLY01")
        let kod = app.staticTexts["WLY01"].firstMatch
        if kod.waitForExistence(timeout: 15) { kod.tap() }
    }

    /// Tetapan → Rupa → Mod. Pilihan ialah butang pil berlabel Cerah/Gelap/Sistem.
    private func tetapkanMod(_ nama: [String], _ app: XCUIApplication) {
        bukaTetapan(app)
        tatalKeAtas(app)
        if let b = cari(app.buttons, nama, app) { b.tap(); sleep(2) } else { XCTFail("Pilihan mod \(nama) tiada") }
        tatalKeAtas(app)
    }

    /// Tetapan dibuka dari tab Lagi. Ketik semula Lagi dahulu supaya senarai (bukan halaman dalam) kelihatan.
    private func bukaTetapan(_ app: XCUIApplication) {
        tab(["Lagi", "More"], app)
        tab(["Lagi", "More"], app)
        tatalKeAtas(app)
        if let b = cari(app.buttons, ["Tetapan", "Settings"], app) { b.tap(); sleep(1) } else { XCTFail("Tetapan tiada dalam Lagi") }
    }

    private func tab(_ nama: [String], _ app: XCUIApplication) {
        for n in nama {
            let b = app.tabBars.buttons[n].firstMatch
            if b.waitForExistence(timeout: 2) { b.tap(); sleep(2); return }
            let c = app.buttons[n].firstMatch
            if c.exists { c.tap(); sleep(2); return }
        }
        XCTFail("Tab \(nama) tiada")
    }

    private func tatalKeAtas(_ app: XCUIApplication) {
        for _ in 0..<4 { app.swipeDown(velocity: .fast) }
        sleep(1)
    }

    private func cari(_ q: XCUIElementQuery, _ nama: [String], _ app: XCUIApplication) -> XCUIElement? {
        for _ in 0..<8 {
            if let e = nama.map({ q[$0].firstMatch }).first(where: { $0.exists && $0.isHittable }) { return e }
            app.swipeUp(velocity: .slow)
        }
        return nil
    }

    private func tangkap(_ nama: String, _ app: XCUIApplication) {
        let a = XCTAttachment(screenshot: app.screenshot())
        a.name = nama
        a.lifetime = .keepAlways
        add(a)
    }
}
