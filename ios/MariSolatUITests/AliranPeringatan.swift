import XCTest

/// Ujian tingkah laku: Hari ini → Lihat semua peringatan → tab Hari ini → Lihat semua lagi.
/// Peringatan mesti terbuka semula pada langkah 4 dan kekal terbuka (pepijat 7 Dis 2026:
/// ketikan semula tab Hari ini dikesan melalui binding pilihan TabView, yang turut dipanggil
/// semasa lukis semula, jadi Peringatan tertutup sendiri sebaik dibuka).
final class AliranPeringatan: XCTestCase {
    override func setUp() { continueAfterFailure = false }

    func testBukaTutupBukaSemula() {
        let app = XCUIApplication()
        app.launch()
        pastikanZon(app)
        sleep(3)

        let lede = app.staticTexts.containing(NSPredicate(
            format: "label CONTAINS 'Quran verses and authentic' OR label CONTAINS 'Ayat Al-Quran dan hadis sahih'"
        )).firstMatch

        // 1-2: Hari ini, Lihat semua peringatan.
        bukaSemua(app)
        XCTAssertTrue(lede.waitForExistence(timeout: 5), "langkah 2: Peringatan tidak terbuka")
        sleep(2)
        tangkap("2-peringatan", app)

        // 3: tab Hari ini menutup Peringatan.
        tabHariIni(app)
        sleep(2)
        XCTAssertFalse(lede.exists, "langkah 3: tab Hari ini tidak menutup Peringatan")
        // ...dan Hari ini bermula dari atas (pilihan Semalam/Hari ini/Esok kelihatan).
        let semalam = ["Yesterday", "Semalam"].map { app.buttons[$0].firstMatch }.first { $0.exists }
        XCTAssertTrue(semalam?.isHittable ?? false, "langkah 3: Hari ini tidak ditatal ke atas")
        tangkap("3-hari-ini-atas", app)

        // 4: Lihat semua sekali lagi: mesti terbuka dan kekal terbuka.
        bukaSemua(app)
        XCTAssertTrue(lede.waitForExistence(timeout: 5), "langkah 4: Peringatan tidak terbuka semula")
        sleep(2)
        XCTAssertTrue(lede.exists, "langkah 4: Peringatan tertutup sendiri")
        tangkap("4-peringatan-semula", app)

        // Menatal dalam Peringatan tidak menutupnya.
        app.swipeUp(velocity: .slow)
        sleep(1)
        app.swipeDown(velocity: .slow)
        sleep(1)
        XCTAssertTrue(lede.exists, "Peringatan tertutup semasa menatal")
    }

    private func bukaSemua(_ app: XCUIApplication) {
        for _ in 0..<10 {
            if let b = ["See all reminders", "Lihat semua peringatan"].map({ app.buttons[$0].firstMatch })
                .first(where: { $0.exists && $0.isHittable }) {
                // Kad hari ini (ayat dan hadis) sebelum membuka skrin penuh.
                app.swipeDown(velocity: .slow); sleep(2)
                tangkap("1-kad-hari-ini-\(Int(Date().timeIntervalSince1970) % 1000)", app)
                app.swipeUp(velocity: .slow); sleep(1)
                let semula = ["See all reminders", "Lihat semua peringatan"].map({ app.buttons[$0].firstMatch })
                    .first(where: { $0.exists && $0.isHittable }) ?? b
                semula.tap(); return
            }
            app.swipeUp(velocity: .slow)
        }
        XCTFail("Butang Lihat semua peringatan tiada")
    }

    private func tabHariIni(_ app: XCUIApplication) {
        for n in ["Today", "Hari ini"] {
            let b = app.tabBars.buttons[n].firstMatch
            if b.waitForExistence(timeout: 2) { b.tap(); return }
        }
        XCTFail("Tab Hari ini tiada")
    }

    private func tangkap(_ nama: String, _ app: XCUIApplication) {
        let a = XCTAttachment(screenshot: app.screenshot())
        a.name = nama
        a.lifetime = .keepAlways
        add(a)
    }

    /// Jika Hari ini meminta zon, pilih WLY01 melalui carian pemilih zon (seperti LawatanSkrin).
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
}
