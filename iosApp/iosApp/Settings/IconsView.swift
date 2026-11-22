import SharedLogic
import SwiftUI

struct IconsView: View {

    @Environment(HubSession.self) private var session

    @State private var reloadToken = 0

    var body: some View {
        ManagedListView(
            title: "Icons",
            noun: "image",
            load: session.loadImages,
            itemId: { $0.id },
            itemName: { $0.filename },
            delete: session.deleteImage,
            reloadToken: reloadToken,
            leading: { AnyView(ImageView(image: $0).frame(width: 60, height: 60)) }
        )
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                ImageUploadMenu { _ in reloadToken += 1 } label: {
                    Label("Add Image", systemImage: "plus")
                }
            }
        }
    }
}
