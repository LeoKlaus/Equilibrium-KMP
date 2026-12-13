import SharedLogic
import SwiftUI

/// Ported from `Devices/DeviceListItem.swift`.
struct DeviceListItem: View {

    let device: Device

    var body: some View {
        HStack {
            VStack {
                if let image = device.image {
                    ImageView(image: image)
                } else if let symbol = SlotSymbols.shared.find(key: device.symbol) {
                    Image(systemName: symbol.sfSymbol)
                        .resizable()
                        .scaledToFit()
                } else {
                    device.type.image
                        .resizable()
                        .scaledToFit()
                }
            }
            .frame(width: 50, height: 50)

            VStack(alignment: .leading) {
                Text(device.name)
                    .font(.title3)
                    .bold()
                Text(device.subtitle)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            Spacer()
        }
    }
}
