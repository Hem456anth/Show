package app.show.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.show.tv.data.ParentalState
import app.show.tv.data.ParentalStore
import app.show.tv.ui.theme.ShowColors

/** 2.0.0: asks for the PIN before Settings opens while the parental lock is on. */
@Composable
fun PinDialog(onUnlock: (String) -> ParentalStore.PinResult, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ShowColors.Night,
        title = { Text("Enter PIN") },
        text = {
            Column {
                Text("Settings and locked categories are protected.", style = MaterialTheme.typography.bodySmall, color = ShowColors.Mist)
                PinField(pin, { pin = it; error = null }, error, "pin_unlock")
            }
        },
        confirmButton = {
            ShowPrimaryButton(onClick = {
                when (val r = onUnlock(pin)) { is ParentalStore.PinResult.Error -> { error = r.reason; pin = "" }; ParentalStore.PinResult.Ok -> Unit }
            }, modifier = Modifier.testTag("pin_ok")) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White) } },
        modifier = Modifier.testTag("pin_dialog"),
    )
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, error: String?, tag: String, label: String = "PIN") {
    OutlinedTextField(
        value = value, onValueChange = { v -> onChange(v.filter(Char::isDigit).take(8)) },
        label = { Text(label) }, singleLine = true, isError = error != null,
        supportingText = { error?.let { Text(it) } },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(tag),
    )
}

/** Settings section: hidden channels, a PIN, and the categories the PIN locks. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentalSettings(state: ParentalState, store: ParentalStore, categories: List<String>, onLock: () -> Unit) {
    Column(Modifier.testTag("parental_section")) {
        Text("Hidden channels & parental lock", style = MaterialTheme.typography.titleMedium)
        Text(
            if (state.hiddenIds.isEmpty()) "Hide a channel from its details page. Hidden channels leave every row, search and My List."
            else "${state.hiddenIds.size} hidden channel(s).",
            style = MaterialTheme.typography.bodySmall, color = ShowColors.Mist,
        )
        if (state.hiddenIds.isNotEmpty()) TextButton(onClick = store::unhideAll, modifier = Modifier.testTag("unhide_all")) { Text("Show all hidden channels", color = Color.White) }

        var pin by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf<String?>(null) }
        if (!state.hasPin) {
            Text("Set a PIN to lock Settings and hide chosen categories.", style = MaterialTheme.typography.bodySmall, color = ShowColors.Mist, modifier = Modifier.padding(top = 8.dp))
            PinField(pin, { pin = it; msg = null }, msg, "pin_new", "New PIN (4–8 digits)")
            ShowPrimaryButton(onClick = {
                when (val r = store.setPin(pin)) { is ParentalStore.PinResult.Error -> msg = r.reason; ParentalStore.PinResult.Ok -> { pin = ""; msg = null } }
            }, modifier = Modifier.testTag("pin_set")) { Text("Set PIN") }
        } else {
            Text("Locked while the PIN is on: choose categories to hide.", style = MaterialTheme.typography.bodySmall, color = ShowColors.Mist, modifier = Modifier.padding(top = 8.dp))
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    val mod = Modifier.testTag("lock_cat_$c")
                    if (c in state.lockedCategories) ShowPrimaryButton(onClick = { store.toggleCategory(c) }, modifier = mod) { Text(c) }
                    else ShowSecondaryButton(onClick = { store.toggleCategory(c) }, modifier = mod) { Text(c) }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShowPrimaryButton(onClick = { store.lock(); onLock() }, modifier = Modifier.testTag("pin_lock")) { Text("Lock now") }
                ShowSecondaryButton(onClick = { store.removePin() }, modifier = Modifier.testTag("pin_remove")) { Text("Remove PIN") }
            }
        }
    }
}

/** 2.0.0: export / restore My List, history and settings to a file (no account needed). */
@Composable
fun BackupSettings(message: String?, onExport: () -> Unit, onImport: () -> Unit) {
    Column(Modifier.testTag("backup_section")) {
        Text("Backup", style = MaterialTheme.typography.titleMedium)
        Text("Save My List, history, hidden channels, the guide and settings to a file, or restore one. Keys, tokens and your PIN are never included.",
            style = MaterialTheme.typography.bodySmall, color = ShowColors.Mist)
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.padding(top = 6.dp).testTag("backup_msg")) }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShowPrimaryButton(onClick = onExport, modifier = Modifier.testTag("backup_export")) { Text("Save backup") }
            ShowSecondaryButton(onClick = onImport, modifier = Modifier.testTag("backup_import")) { Text("Restore") }
        }
    }
}
