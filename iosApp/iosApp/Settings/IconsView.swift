import PhotosUI
import SharedLogic
import SwiftUI
import UniformTypeIdentifiers
import EasyErrorHandling

struct IconsView: View {

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    @State private var reloadToken = 0
    @State private var showPhotoPicker = false
    @State private var showFilePicker = false
    @State private var selectedPhoto: PhotosPickerItem?

    private func upload(fileName: String, contentType: String?, data: Data) async {
        do {
            try await session.uploadImage(
                fileName: fileName,
                contentType: contentType ?? "application/octet-stream",
                data: data
            )
            reloadToken += 1
        } catch {
            errorHandler.handle(error, while: "uploading image")
        }
    }

    private func uploadPhoto(_ item: PhotosPickerItem) async {
        defer { selectedPhoto = nil }
        guard let data = try? await item.loadTransferable(type: Data.self) else {
            errorHandler.handle("Couldn't load the selected photo", while: "uploading image")
            return
        }
        let type = item.supportedContentTypes.first
        await upload(
            fileName: "photo-\(UUID().uuidString).\(type?.preferredFilenameExtension ?? "jpg")",
            contentType: type?.preferredMIMEType,
            data: data
        )
    }

    private func uploadFile(_ result: Result<URL, any Error>) async {
        do {
            let url = try result.get()
            guard url.startAccessingSecurityScopedResource() else {
                errorHandler.handle("Couldn't access the selected file", while: "uploading image")
                return
            }
            defer { url.stopAccessingSecurityScopedResource() }
            await upload(
                fileName: url.lastPathComponent,
                contentType: UTType(filenameExtension: url.pathExtension)?.preferredMIMEType,
                data: try Data(contentsOf: url)
            )
        } catch {
            errorHandler.handle(error, while: "uploading image")
        }
    }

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
                Menu {
                    Button {
                        showPhotoPicker = true
                    } label: {
                        Label("Upload from photos", systemImage: "photo")
                    }
                    Button {
                        showFilePicker = true
                    } label: {
                        Label("Upload from files", systemImage: "folder")
                    }
                } label: {
                    Label("Add Image", systemImage: "plus")
                }
            }
        }
        .photosPicker(isPresented: $showPhotoPicker, selection: $selectedPhoto, matching: .images)
        .fileImporter(isPresented: $showFilePicker, allowedContentTypes: [.image]) { result in
            Task { await uploadFile(result) }
        }
        .onChange(of: selectedPhoto) { _, item in
            if let item { Task { await uploadPhoto(item) } }
        }
    }
}
