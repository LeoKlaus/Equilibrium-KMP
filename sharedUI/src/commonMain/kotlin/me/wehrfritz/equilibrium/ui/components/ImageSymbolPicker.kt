package me.wehrfritz.equilibrium.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.wehrfritz.equilibrium.api.SlotSymbols

/**
 * Chooses what stands for a device or scene: one of the hub's images or a symbol from the catalogue.
 * Picking one clears the other, so at most one is set.
 */
@Composable
fun ImageSymbolPicker(
    imageId: Int?,
    symbol: String?,
    onChange: (imageId: Int?, symbol: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }

    Column(modifier) {
        ImagePickerRow(
            selectedId = imageId,
            noneSelected = imageId == null && symbol == null,
            onSelect = { onChange(it, null) },
            noneDescription = "No image or symbol",
        )
        ValueRow("Symbol", SlotSymbols.find(symbol)?.label ?: "None") { picking = true }
    }

    if (picking) {
        Dialog(onDismissRequest = { picking = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.systemBarsPadding()) {
                    SymbolPicker(
                        selected = symbol,
                        onPick = { picked ->
                            onChange(if (picked != null) null else imageId, picked)
                            picking = false
                        },
                        onBack = { picking = false },
                    )
                }
            }
        }
    }
}
