#if DEBUG
import SwiftUI
import WidgetKit

// The extension only hosts widget previews, so the grid is drawn by a throwaway widget.
// Switch the canvas device (iPhone SE, Pro Max, iPad) to compare sizes.

private struct GridEntry: TimelineEntry {
    let date = Date()
}

private struct GridProvider: TimelineProvider {
    func placeholder(in context: Context) -> GridEntry { GridEntry() }
    func getSnapshot(in context: Context, completion: @escaping (GridEntry) -> Void) { completion(GridEntry()) }
    func getTimeline(in context: Context, completion: @escaping (Timeline<GridEntry>) -> Void) {
        completion(Timeline(entries: [GridEntry()], policy: .never))
    }
}

/// Fixed-size cells: anything that does not fit the widget gets clipped or squeezed.
private struct GridSketchView: View {
    @Environment(\.widgetFamily) var family

    var body: some View {
        if let grid = WidgetGrid.grid(for: family) {
            VStack(spacing: WidgetGrid.spacing) {
                if grid.hasHeader {
                    RoundedRectangle(cornerRadius: 6)
                        .fill(.gray.opacity(0.25))
                        .frame(height: WidgetGrid.headerHeight)
                }
                ForEach(0..<grid.rows, id: \.self) { row in
                    HStack(spacing: WidgetGrid.spacing) {
                        ForEach(0..<grid.columns, id: \.self) { column in
                            RoundedRectangle(cornerRadius: 8)
                                .fill(.blue.opacity(0.35))
                                .frame(width: WidgetGrid.cellSize, height: WidgetGrid.cellSize)
                                .overlay { Text("\(row * grid.columns + column + 1)").font(.caption2) }
                        }
                    }
                }
            }
        } else {
            Text("No grid for this family")
        }
    }
}

private struct GridPreviewWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "GridPreview", provider: GridProvider()) { _ in
            GridSketchView().containerBackground(.fill.tertiary, for: .widget)
        }
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge, .systemExtraLarge, .accessoryRectangular])
    }
}

#Preview("Small", as: .systemSmall) { GridPreviewWidget() } timeline: { GridEntry() }
#Preview("Medium", as: .systemMedium) { GridPreviewWidget() } timeline: { GridEntry() }
#Preview("Large", as: .systemLarge) { GridPreviewWidget() } timeline: { GridEntry() }
#Preview("Extra large", as: .systemExtraLarge) { GridPreviewWidget() } timeline: { GridEntry() }
#Preview("Rectangular", as: .accessoryRectangular) { GridPreviewWidget() } timeline: { GridEntry() }
#endif
