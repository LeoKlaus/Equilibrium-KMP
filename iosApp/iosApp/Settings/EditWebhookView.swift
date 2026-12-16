import SharedLogic
import SwiftUI
import EasyErrorHandling

/// Creates a webhook, or edits `existing`. Events and scenes left unchecked mean "all".
struct EditWebhookView: View {

    private struct HeaderRow: Identifiable {
        let id = UUID()
        var header = ""
        var value = ""
    }

    private static let bodyMethods: [HttpMethod] = [.post, .patch, .put]

    @Environment(HubSession.self) private var session
    @EnvironmentObject private var errorHandler: ErrorHandler

    let existing: Webhook?
    let onSaved: () -> Void

    @State private var name: String
    @State private var url: String
    @State private var method: HttpMethod
    @State private var headers: [HeaderRow]
    @State private var bodyFormat: WebhookBodyFormat
    @State private var requestBody: String
    @State private var events: Set<String>
    @State private var allEventTypes: Bool
    @State private var sceneIds: Set<Int32>
    @State private var allScenes: Bool
    @State private var enabled: Bool
    @State private var allEvents: [String] = []
    @State private var placeholders: [WebhookPlaceholder] = []
    @State private var isSaving = false

    init(existing: Webhook?, onSaved: @escaping () -> Void) {
        self.existing = existing
        self.onSaved = onSaved
        _name = State(initialValue: existing?.name ?? "")
        _url = State(initialValue: existing?.url ?? "")
        _method = State(initialValue: existing?.method ?? .post)
        _headers = State(initialValue: (existing?.headers ?? [:])
            .sorted { $0.key < $1.key }
            .map { HeaderRow(header: $0.key, value: $0.value) })
        _bodyFormat = State(initialValue: existing?.bodyFormat ?? .json)
        _requestBody = State(initialValue: existing?.bodyTemplate ?? "")
        _events = State(initialValue: Set(existing?.events ?? []))
        _allEventTypes = State(initialValue: (existing?.events ?? []).isEmpty)
        _sceneIds = State(initialValue: Set((existing?.sceneIds ?? []).map(\.int32Value)))
        _allScenes = State(initialValue: (existing?.sceneIds ?? []).isEmpty)
        _enabled = State(initialValue: existing?.enabled ?? true)
    }

    private var canSave: Bool {
        !name.trimmingCharacters(in: .whitespaces).isEmpty
            && !url.trimmingCharacters(in: .whitespaces).isEmpty
            && (allEventTypes || !events.isEmpty)
            && (allScenes || !sceneIds.isEmpty)
            && !isSaving
    }

    private var hasBody: Bool { Self.bodyMethods.contains(method) }

    private func save() {
        let headerMap = Dictionary(
            headers.filter { !$0.header.isEmpty }.map { ($0.header, $0.value) },
            uniquingKeysWith: { _, last in last }
        )
        let webhook = Webhook(
            id: existing?.id,
            name: name.trimmingCharacters(in: .whitespaces),
            url: url.trimmingCharacters(in: .whitespaces),
            method: method,
            headers: headerMap.isEmpty ? nil : headerMap,
            bodyTemplate: hasBody && !requestBody.isEmpty ? requestBody : nil,
            bodyFormat: bodyFormat,
            events: allEventTypes ? [] : allEvents.filter { events.contains($0) },
            sceneIds: allScenes ? [] : session.scenes.compactMap(\.id).filter { sceneIds.contains($0.int32Value) },
            enabled: enabled
        )
        isSaving = true
        Task {
            do {
                if existing == nil {
                    _ = try await session.createWebhook(webhook)
                } else {
                    _ = try await session.updateWebhook(webhook)
                }
                onSaved()
            } catch {
                errorHandler.handle(error, while: "saving webhook")
            }
            isSaving = false
        }
    }

    private func toggle<T: Hashable>(_ value: T, in set: Binding<Set<T>>) -> Binding<Bool> {
        Binding(
            get: { set.wrappedValue.contains(value) },
            set: { isOn in
                if isOn { set.wrappedValue.insert(value) } else { set.wrappedValue.remove(value) }
            }
        )
    }

    var body: some View {
        List {
            Section {
                TextField("Name", text: $name)
                TextField("URL", text: $url)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                    .keyboardType(.URL)
                Picker("Method", selection: $method) {
                    ForEach(HttpMethod.allCases, id: \.self) { Text($0.name) }
                }
                Toggle("Enabled", isOn: $enabled)
            }

            Section {
                Toggle("All events", isOn: $allEventTypes)
                if !allEventTypes {
                    ForEach(allEvents, id: \.self) { event in
                        Toggle(event, isOn: toggle(event, in: $events))
                    }
                }
            } header: {
                Text("Events")
            }

            Section {
                Toggle("All scenes", isOn: $allScenes)
                if !allScenes {
                    ForEach(session.scenes, id: \.self) { scene in
                        if let id = scene.id?.int32Value {
                            Toggle(scene.name ?? "Scene \(id)", isOn: toggle(id, in: $sceneIds))
                        }
                    }
                }
            } header: {
                Text("Scenes")
            }

            Section("Headers") {
                ForEach($headers) { $row in
                    HStack {
                        TextField("Header", text: $row.header)
                        Text(verbatim: ":")
                        TextField("Value", text: $row.value)
                    }
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                }
                .onDelete { headers.remove(atOffsets: $0) }
                Button { headers.append(HeaderRow()) } label: { Label("Add Header", systemImage: "plus") }
            }

            if hasBody {
                Section {
                    Picker("Format", selection: $bodyFormat) {
                        Text("JSON").tag(WebhookBodyFormat.json)
                        Text("Plain text").tag(WebhookBodyFormat.text)
                    }
                    PlaceholderTextView(
                        text: $requestBody,
                        insertions: placeholders.map { "{{ \($0.name) }}" }
                    )
                } header: {
                    Text("Body")
                } footer: {
                    Text("Tap a placeholder above the keyboard to insert it at the cursor. In a JSON body, put quotes around placeholders that stand for text.")
                }
            }

            if !placeholders.isEmpty {
                Section("Placeholders") {
                    ForEach(placeholders, id: \.name) { placeholder in
                        VStack(alignment: .leading) {
                            Text(verbatim: "{{ \(placeholder.name) }}")
                                .font(.footnote.monospaced())
                            Text(placeholder.description_)
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }
        }
        .navigationTitle(existing == nil ? "New Webhook" : "Edit Webhook")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button("Save", action: save).disabled(!canSave)
            }
        }
        .task {
            do {
                allEvents = try await session.loadWebhookEvents()
                placeholders = try await session.loadWebhookPlaceholders()
            } catch {
                errorHandler.handle(error, while: "loading webhook options")
            }
        }
    }
}
