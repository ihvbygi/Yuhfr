package com.homegoods.tracker.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.migration.BackupPreview
import com.homegoods.tracker.ui.MainViewModel
import java.time.LocalDate

@Composable
fun BackupDialog(vm: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var pendingJson by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true
            errorMsg = null
            statusMsg = null
            vm.fullBackup { json ->
                runCatching {
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: error("Could not open file for writing")
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }.onSuccess {
                    vm.markBackupCompleted()
                    statusMsg = "Full backup saved. Keep a copy off this phone."
                }.onFailure {
                    errorMsg = "Could not save backup: ${it.message ?: "storage error"}"
                }
                busy = false
            }
        }
    }

    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            errorMsg = null
            statusMsg = null
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
            }.onSuccess { text ->
                vm.inspectBackup(
                    json = text,
                    onResult = { info ->
                        pendingJson = text
                        preview = info
                        busy = false
                    },
                    onError = { msg ->
                        pendingJson = null
                        preview = null
                        errorMsg = msg
                        busy = false
                    }
                )
            }.onFailure {
                errorMsg = "Could not read backup file: ${it.message ?: "read error"}"
                busy = false
            }
        }
    }

    val json = pendingJson
    val info = preview
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(if (info == null) "Backup & restore" else "Replace all data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (info == null) {
                    Text("Save a full backup file off this phone. Supports restoring both v3 and v4 backups.")
                } else {
                    Text("Schema version: v${info.schemaVersion}" + if (info.isLegacyV3) " (will convert to v4)" else "")
                    info.exportedAt?.let { Text("Exported: $it") }
                    Text("Total rows: ${info.totalRows}")
                    Text("Current data in this app will be replaced atomically. Any error rolls back safely.")
                }
                if (busy) LinearProgressIndicator()
                statusMsg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (json == null || info == null) {
                TextButton(
                    enabled = !busy,
                    onClick = { save.launch("homegoods-backup-${LocalDate.now()}.json") }
                ) { Text("Save backup") }
            } else {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        vm.restore(json) { ok ->
                            busy = false
                            if (ok) onClose()
                            else errorMsg = "Restore failed. Existing data unchanged."
                        }
                    }
                ) { Text("Replace") }
            }
        },
        dismissButton = {
            if (json == null || info == null) {
                TextButton(
                    enabled = !busy,
                    onClick = { load.launch(arrayOf("application/json", "*/*")) }
                ) { Text("Restore") }
            } else {
                TextButton(enabled = !busy, onClick = { pendingJson = null; preview = null }) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun ChangeDefaultPinDialog(onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Choose a new PIN") },
        text = {
            Column {
                OutlinedTextField(
                    value = pin, onValueChange = { v -> pin = v.filter { it.isDigit() }.take(4) },
                    label = { Text("4 digits, not 1234") }, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
        },
        confirmButton = { TextButton(enabled = pin.length == 4 && pin != "1234", onClick = { onSave(pin) }) { Text("Save") } }
    )
}
