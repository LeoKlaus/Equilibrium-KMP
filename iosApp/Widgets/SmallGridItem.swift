import SwiftUI
import WidgetKit

struct SmallGridItem: View {
    let scene: SceneEntity

    var body: some View {
        HStack {
            Text(String(scene.name.first ?? "U"))
                .font(.title)
                .background {
                    Circle()
                        .fill(.gray.opacity(0.1))
                        .frame(width: 50, height: 50)
                }
                .widgetAccentable()
                .frame(maxWidth: 60, maxHeight: 60)

            Text(scene.name)
                .widgetAccentable()
                .font(.headline)
                .lineLimit(2)
                .minimumScaleFactor(0.5)
                .frame(maxWidth: .infinity)
            Spacer()
        }
        .foregroundColor(.primary)
        .padding(10)
        .frame(maxWidth: .infinity)
        .background(Color.gray.opacity(0.1))
        .cornerRadius(20)
    }
}
