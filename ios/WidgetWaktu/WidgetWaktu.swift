import WidgetKit
import SwiftUI
import Teras

struct EntriKosong: TimelineEntry { let date: Date }

struct PenyediaKosong: TimelineProvider {
    func placeholder(in context: Context) -> EntriKosong { EntriKosong(date: .now) }
    func getSnapshot(in context: Context, completion: @escaping (EntriKosong) -> Void) {
        completion(EntriKosong(date: .now))
    }
    func getTimeline(in context: Context, completion: @escaping (Timeline<EntriKosong>) -> Void) {
        completion(Timeline(entries: [EntriKosong(date: .now)], policy: .never))
    }
}

struct WidgetWaktu: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "app.marisolat.widget", provider: PenyediaKosong()) { _ in
            Text(" ").containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("MariSolat")
        .description("Waktu solat")
        .supportedFamilies([.systemSmall])
    }
}

@main
struct PakejWidget: WidgetBundle {
    var body: some Widget { WidgetWaktu() }
}
