package app.curser.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import app.curser.ui.components.SwipeRow
import app.curser.ui.components.pressable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.curser.core.BtStatus
import app.curser.core.Connection
import app.curser.core.HostDevice
import app.curser.core.UiState
import app.curser.ui.components.ActivityIndicator
import app.curser.ui.components.Cell
import app.curser.ui.components.CellDivider
import app.curser.ui.components.CellText
import app.curser.ui.components.Glyph
import app.curser.ui.components.GlyphIcon
import app.curser.ui.components.GroupedSection
import app.curser.ui.components.IconTile
import app.curser.ui.components.LargeTitleScaffold
import app.curser.ui.components.PrimaryButton
import app.curser.ui.components.glyph
import app.curser.ui.theme.CurserTheme
import app.curser.ui.theme.CurserType

@Composable
fun DevicesScreen(
    state: UiState,
    onConnect: (String) -> Unit,
    onPairNew: () -> Unit,
    onAllowBluetooth: () -> Unit,
    onTurnOnBluetooth: () -> Unit,
    onRemove: (HostDevice) -> Unit,
    removed: HostDevice?,
    onUndoRemove: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CurserTheme.colors
    var openRow by remember { mutableStateOf<String?>(null) }
    LargeTitleScaffold(title = "Curser", modifier = modifier) {
        when (state.bt) {
            BtStatus.NO_PERMISSION -> Banner(
                title = "Bluetooth Access Needed",
                body = "Curser needs permission to use Bluetooth so your computer can see this phone as a trackpad.",
                action = "Allow Bluetooth",
                onAction = onAllowBluetooth,
            )
            BtStatus.DISABLED -> Banner(
                title = "Bluetooth Is Off",
                body = "Turn on Bluetooth to connect to your computer.",
                action = "Turn On Bluetooth",
                onAction = onTurnOnBluetooth,
            )
            BtStatus.UNSUPPORTED -> Banner(
                title = "Not Supported",
                body = "This phone cannot act as a Bluetooth input device.",
                action = null,
                onAction = {},
            )
            else -> {}
        }

        if (removed != null) RemovedNotice(removed, onUndoRemove, onOpenBluetoothSettings)

        val ready = state.bt == BtStatus.READY
        GroupedSection(
            header = "My Devices",
            footer = if (state.bonded.isNotEmpty()) "Swipe left on a computer to remove it." else null,
        ) {
            if (state.bonded.isEmpty()) {
                EmptyDevices()
            } else {
                state.bonded.forEachIndexed { i, device ->
                    if (i > 0) CellDivider(startInset = 60.dp)
                    key(device.address) {
                        val remove = {
                            openRow = null
                            onRemove(device)
                        }
                        SwipeRow(
                            actionLabel = "Remove",
                            open = openRow == device.address,
                            onOpenChange = { open -> openRow = if (open) device.address else null },
                            onAction = remove,
                        ) {
                            DeviceCell(
                                device, state.connection, enabled = ready,
                                // a tap on an open row closes it instead of connecting
                                onClick = { if (openRow != null) openRow = null else onConnect(device.address) },
                                onLongClick = { openRow = device.address },
                                onRemove = remove,
                            )
                        }
                    }
                }
            }
        }

        val canPair = state.bt != BtStatus.UNSUPPORTED && state.bt != BtStatus.NO_PERMISSION
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            PrimaryButton("Pair New Device", onPairNew, glyph = Glyph.Plus, enabled = canPair)
            Text(
                "Curser turns this phone into a Bluetooth trackpad for your Mac, Windows PC or iPad. Nothing to install on the computer.",
                style = CurserType.Footnote,
                color = colors.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
        }
    }
}

@Composable
private fun DeviceCell(
    device: HostDevice,
    connection: Connection,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = CurserTheme.colors
    Cell(
        // TalkBack cannot swipe the row, so Remove is offered as an action as well
        modifier = Modifier.semantics {
            customActions = listOf(CustomAccessibilityAction("Remove") { onRemove(); true })
        },
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
    ) {
        IconTile(device.os.glyph(), colors.blue)
        Spacer(Modifier.width(12.dp))
        CellText(device.name, device.os.label)
        Spacer(Modifier.width(8.dp))
        when {
            connection is Connection.Connecting && connection.device.address == device.address ->
                ActivityIndicator(colors.secondary)
            connection is Connection.Connected && connection.device.address == device.address ->
                Text("Connected", style = CurserType.Body, color = colors.green)
            else -> GlyphIcon(Glyph.ChevronRight, colors.secondary, size = 16.dp)
        }
    }
}

@Composable
private fun RemovedNotice(device: HostDevice, onUndo: () -> Unit, onOpenSettings: () -> Unit) {
    val colors = CurserTheme.colors
    GroupedSection {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${device.name} Removed", style = CurserType.Headline, color = colors.label)
            Text(
                "It no longer shows in Curser, but it is still paired with this phone. To unpair it completely, forget it in Bluetooth settings.",
                style = CurserType.Body,
                color = colors.secondary,
            )
            PrimaryButton("Open Bluetooth Settings", onOpenSettings)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .pressable(onClick = onUndo),
                contentAlignment = Alignment.Center,
            ) {
                Text("Undo", style = CurserType.Headline, color = colors.blue)
            }
        }
    }
}

@Composable
private fun EmptyDevices() {
    val colors = CurserTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlyphIcon(Glyph.Laptop, colors.secondary, size = 40.dp)
        Spacer(Modifier.height(12.dp))
        Text("No Computers Yet", style = CurserType.Headline, color = colors.label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(
            "Tap Pair New Device below, then pick this phone in your computer's Bluetooth settings.",
            style = CurserType.Footnote,
            color = colors.secondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Banner(title: String, body: String, action: String?, onAction: () -> Unit) {
    val colors = CurserTheme.colors
    GroupedSection {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Glyph.Bluetooth, if (action == null) colors.red else colors.orange)
                Spacer(Modifier.width(12.dp))
                Text(title, style = CurserType.Headline, color = colors.label)
            }
            Text(body, style = CurserType.Body, color = colors.secondary)
            if (action != null) PrimaryButton(action, onAction)
        }
    }
}
