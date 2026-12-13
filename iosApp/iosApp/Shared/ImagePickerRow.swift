import SharedLogic
import SwiftUI

/// A row of the hub's images to choose from, led by a "none" tile and a tile that uploads a new image.
/// Uploading selects the new image. `noneSelected` says whether the "none" tile is the current choice,
/// for callers where more than `selectedId` decides that.
struct ImagePickerRow: View {

    @Environment(HubSession.self) private var session

    let selectedId: KotlinInt?
    var noneSelected: Bool?
    var noneLabel = "No image"
    var uploadLabel = "Upload image"
    let onSelect: (KotlinInt?) -> Void

    @State private var images: [UserImage] = []

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 12) {
                choice(selected: noneSelected ?? (selectedId == nil), id: nil) {
                    Image(systemName: "nosign").foregroundStyle(.secondary)
                }
                .accessibilityLabel(noneLabel)
                ImageUploadMenu { image in
                    images.append(image)
                    onSelect(image.id)
                } label: {
                    Image(systemName: "plus")
                        .foregroundStyle(.tint)
                        .frame(width: 48, height: 48)
                        .background(RoundedRectangle(cornerRadius: 10).fill(.quinary))
                }
                .accessibilityLabel(uploadLabel)
                ForEach(images, id: \.id) { image in
                    choice(selected: image.id == selectedId, id: image.id) { ImageView(image: image).padding(6) }
                }
            }
            .padding(.vertical, 4)
        }
        .task { images = (try? await session.loadImages()) ?? [] }
    }

    private func choice<Content: View>(selected: Bool, id: KotlinInt?, @ViewBuilder content: () -> Content) -> some View {
        Button { onSelect(id) } label: {
            content()
                .frame(width: 48, height: 48)
                .background(RoundedRectangle(cornerRadius: 10).fill(.quinary))
                .overlay { if selected { RoundedRectangle(cornerRadius: 10).strokeBorder(Color.accentColor, lineWidth: 2) } }
        }
        .buttonStyle(.plain)
    }
}
