import XCTest

/// Fail teks aplikasi dibaca terus dari ios/MariSolat (tiada salinan), relatif kepada fail ini.
final class TeksTest: XCTestCase {
    private var akarApl: URL {
        URL(fileURLWithPath: #filePath).deletingLastPathComponent()   // TerasTests
            .appendingPathComponent("../../../MariSolat").standardizedFileURL
    }

    private func teks(_ bahasa: String) throws -> [String: String] {
        let url = akarApl.appendingPathComponent("Resources/\(bahasa).lproj/Localizable.strings")
        let data = try Data(contentsOf: url)
        let p = try PropertyListSerialization.propertyList(from: data, format: nil)
        return try XCTUnwrap(p as? [String: String], "\(url.path) bukan fail .strings")
    }

    func testKunciSama() throws {
        let ms = try teks("ms"), en = try teks("en")
        XCTAssertFalse(ms.isEmpty)
        XCTAssertEqual(Set(ms.keys).subtracting(en.keys).sorted(), [], "tiada dalam en")
        XCTAssertEqual(Set(en.keys).subtracting(ms.keys).sorted(), [], "tiada dalam ms")
    }

    func testTiadaSengkangPanjang() throws {
        for b in ["ms", "en"] {
            for (k, v) in try teks(b) where v.contains("\u{2014}") { XCTFail("\(b) \(k): \(v)") }
        }
        for b in ["ms", "en"] {
            let url = akarApl.appendingPathComponent("Resources/\(b).lproj/InfoPlist.strings")
            let p = try PropertyListSerialization.propertyList(from: Data(contentsOf: url), format: nil) as? [String: String]
            let isi = try XCTUnwrap(p)
            XCTAssertNotNil(isi["NSLocationWhenInUseUsageDescription"], b)
            for (k, v) in isi where v.contains("\u{2014}") { XCTFail("InfoPlist \(b) \(k): \(v)") }
        }
    }

    /// Setiap `T.teks("kunci"` dalam kod aplikasi wujud dalam fail teks.
    func testKunciDigunaWujud() throws {
        var ms = try teks("ms")
        // Kunci jamak ada dalam .stringsdict, bukan .strings.
        let dict = try Data(contentsOf: akarApl.appendingPathComponent("Resources/ms.lproj/Localizable.stringsdict"))
        for k in (try XCTUnwrap(PropertyListSerialization.propertyList(from: dict, format: nil) as? [String: Any])).keys { ms[k] = "" }
        let regex = try NSRegularExpression(pattern: #"T\.teks\("([A-Za-z0-9_.]+)""#)
        var dijumpa = 0
        let e = FileManager.default.enumerator(at: akarApl, includingPropertiesForKeys: nil)!
        for case let f as URL in e where f.pathExtension == "swift" {
            let s = try String(contentsOf: f, encoding: .utf8)
            for m in regex.matches(in: s, range: NSRange(s.startIndex..., in: s)) {
                let k = String(s[Range(m.range(at: 1), in: s)!])
                dijumpa += 1
                XCTAssertNotNil(ms[k], "\(f.lastPathComponent): kunci \(k) tiada")
            }
        }
        XCTAssertGreaterThan(dijumpa, 0)
    }
}
