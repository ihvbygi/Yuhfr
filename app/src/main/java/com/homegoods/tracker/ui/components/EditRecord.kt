package com.homegoods.tracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.ui.MainViewModel

private class F(val label: String, val start: String, val number: Boolean = true)
private fun n(label: String, v: Double) = F(label, v.toString())
private fun t(label: String, v: String) = F(label, v, false)

@Composable
fun EditRecordButton(record: Any) {
    val vm: MainViewModel = hiltViewModel()
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
    if (!open) return

    val fields = remember(record) {
        when (record) {
            is SaleEntity -> listOf(n("Quantity", record.qty), n("Price each", record.priceUsed), n("Discount", record.discountAmount), n("Paid", record.paidAmount), t("Note", record.note))
            is MaterialPurchaseEntity -> listOf(n("Quantity", record.qty), n("Total cost", record.totalCost), n("Paid", record.paidNow), t("Description", record.description), t("Note", record.note))
            is ProductPurchaseEntity -> listOf(n("Quantity", record.qty), n("Total cost", record.totalCost), n("Paid", record.paidNow), t("Item", record.itemDescription), t("Note", record.note))
            is SewingEntity -> listOf(n("Cloth meters", record.clothGivenMeters), n("Covers returned", record.coversReturned), t("Note", record.note))
            is ProductionEntity -> listOf(n("Covers given", record.coversGiven), n("Cotton kg", record.cottonGivenKg), n("Pillows made", record.pillowsMade), t("Note", record.note))
            is TransferEntity -> listOf(n("Quantity", record.qty), t("Note", record.note))
            is DebtPaymentEntity -> listOf(n("Amount", record.amount), t("Note", record.note))
            is ExpenseEntity -> listOf(n("Amount", record.amount), t("Description", record.description), t("Paid to", record.paidTo))
            is WorkerPayEntity -> listOf(n("Amount", record.amountPaid), t("Note", record.note))
            is PartyEntity -> listOf(t("Name", record.name), t("Phone", record.phone), n("Opening balance", record.openingBalance))
            else -> emptyList()
        }
    }
    val values = remember(record) { mutableStateListOf(*fields.map { it.start }.toTypedArray()) }
    val valid = fields.indices.all { i ->
        !fields[i].number || values[i].toDoubleOrNull()?.let { it >= 0 && it.isFinite() } == true
    }
    fun d(i: Int) = values[i].toDouble()

    fun edited(): Any = when (record) {
        is SaleEntity -> {
            val discount = d(2).coerceAtMost(d(0) * d(1))
            val total = d(0) * d(1) - discount
            record.copy(qty = d(0), priceUsed = d(1), customPrice = d(1), discountAmount = discount,
                paidAmount = if (record.customerId == null) total else d(3).coerceAtMost(total), note = values[4])
        }
        is MaterialPurchaseEntity -> record.copy(qty = d(0), totalCost = d(1), paidNow = d(2).coerceAtMost(d(1)),
            totalMetersEstimate = record.metersPerKg?.let { it * d(0) } ?: record.totalMetersEstimate,
            description = values[3], note = values[4])
        is ProductPurchaseEntity -> record.copy(qty = d(0), totalCost = d(1), paidNow = d(2).coerceAtMost(d(1)), itemDescription = values[3], note = values[4])
        is SewingEntity -> record.copy(clothGivenMeters = d(0), coversReturned = d(1), note = values[2])
        is ProductionEntity -> record.copy(coversGiven = d(0), cottonGivenKg = d(1), pillowsMade = d(2),
            expectedCottonKg = d(2) * record.standardCottonKgPerUnit, note = values[3])
        is TransferEntity -> record.copy(qty = d(0), note = values[1])
        is DebtPaymentEntity -> record.copy(amount = d(0), note = values[1])
        is ExpenseEntity -> record.copy(amount = d(0), description = values[1], paidTo = values[2])
        is WorkerPayEntity -> record.copy(amountPaid = d(0), usedStandardAmount = record.usedStandardAmount && d(0) == record.amountPaid, note = values[1])
        is PartyEntity -> record.copy(name = values[0].trim().ifBlank { record.name }, phone = values[1].trim(), openingBalance = d(2))
        else -> record
    }

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Edit record") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.forEachIndexed { i, f ->
                    OutlinedTextField(
                        value = values[i], onValueChange = { values[i] = it }, label = { Text(f.label) },
                        keyboardOptions = KeyboardOptions(keyboardType = if (f.number) KeyboardType.Decimal else KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { vm.updateRecord(edited()); values.clear(); values.addAll(fields.map { it.start }); open = false }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
    )
}
