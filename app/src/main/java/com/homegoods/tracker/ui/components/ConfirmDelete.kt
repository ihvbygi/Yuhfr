package com.homegoods.tracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*

@Composable
fun ConfirmDeleteButton(onConfirm: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    IconButton(onClick = { ask = true }) {
        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
    }
    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text("Delete this record?") },
            text = { Text("Totals and stock will be recalculated.") },
            confirmButton = {
                TextButton(onClick = { ask = false; onConfirm() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { ask = false }) { Text("Cancel") } }
        )
    }
}
