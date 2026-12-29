package com.homegoods.tracker.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.homegoods.tracker.ui.MainViewModel

@Composable
fun BackupDialog(vm: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.fullBackup { json ->
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    }
    val json = pending
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (json == null) "Backup & restore" else "Replace all data?") },
        text = { Text(if (json == null) "Keep the backup file somewhere safe, off this phone." else "Everything in the app will be replaced by this file.") },
        confirmButton = {
            if (json == null) TextButton(onClick = { save.launch("shop-backup.json") }) { Text("Save backup") }
            else TextButton(onClick = { vm.restore(json); onClose() }) { Text("Replace") }
        },
        dismissButton = {
            if (json == null) TextButton(onClick = { load.launch(arrayOf("*/*")) }) { Text("Restore") }
            else TextButton(onClick = onClose) { Text("Cancel") }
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
