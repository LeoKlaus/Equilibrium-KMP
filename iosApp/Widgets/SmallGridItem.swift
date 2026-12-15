import SwiftUI
import WidgetKit

struct SmallGridItem: View {
    let scene: SceneEntity
    var imageData: Data?

    var body: some View {
        HStack {
            SceneIcon(scene: scene, imageData: imageData)
                .widgetAccentable()
                .frame(width: 38, height: 38)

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
