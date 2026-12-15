import SharedLogic
import SwiftUI
import WidgetKit

/// Button grid per widget family. Counts are fixed so a saved layout looks the same on every device.
struct WidgetGrid {
    let columns: Int
    let rows: Int

    static let cellSize: CGFloat = 44
    static let spacing: CGFloat = 6
    static let headerHeight: CGFloat = 28
    static let contentMargin: CGFloat = 16

    var slots: Int { columns * rows }

    var hasHeader: Bool { self != .rectangular }

    var contentSize: CGSize {
        CGSize(
            width: CGFloat(columns) * Self.cellSize + CGFloat(columns - 1) * Self.spacing,
            height: CGFloat(rows) * Self.cellSize + CGFloat(rows - 1) * Self.spacing
                + (hasHeader ? Self.headerHeight + Self.spacing : 0)
        )
    }

    static let rectangular = WidgetGrid(columns: 3, rows: 1)

    init(columns: Int, rows: Int) {
        self.columns = columns
        self.rows = rows
    }

    init(_ size: WidgetSize) {
        self.init(columns: Int(size.columns), rows: Int(size.rows))
    }

    /// The shared layout size for the family, or nil for the lock screen widget which has no saved layout.
    static func size(for family: WidgetFamily) -> WidgetSize? {
        switch family {
        case .systemSmall: .small
        case .systemMedium: .medium
        case .systemLarge: .large
        case .systemExtraLarge: .extraLarge
        default: nil
        }
    }

    static func grid(for family: WidgetFamily) -> WidgetGrid? {
        if family == .accessoryRectangular { return .rectangular }
        return size(for: family).map(WidgetGrid.init)
    }
}

extension WidgetGrid: Equatable {}
