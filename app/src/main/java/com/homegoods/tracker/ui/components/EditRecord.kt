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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.domain.RecalculationImpact
import com.homegoods.tracker.domain.Units
import com.homegoods.tracker.ui.MainViewModel

private class F(val label: String, val start: String, val number: Boolean = true)
private fun n(label: String, v: Double) = F(label, v.toString())
private fun t(label: String, v: String) = F(label, v, false)

@Composable
fun EditRecordButton(record: Any) {
    val vm: MainViewModel = hiltViewModel()
    var open by remember { mutableStateOf(false) }
    var pendingRecalc by remember { mutableStateOf<Triple<Any, Set<Long>, RecalculationImpact>?>(null) }

    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }

    pendingRecalc?.let { (editedRecord, correctedIds, impact) ->
        AlertDialog(
            onDismissRequest = { pendingRecalc = null },
            title = { Text("Confirm recalculation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        impact.summaryMessage(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        "Updating this record will recalculate costs for ${impact.affectedSalesCount} sale(s). " +
                            "Total profit change: ${if (impact.profitChangeSantim >= 0L) "+" else ""}" +
                            MoneyFormatter.birr(impact.profitChangeBirr),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateRecordWithRecalc(editedRecord, correctedIds)
                    pendingRecalc = null
                    open = false
                }) {
                    Text("Apply changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRecalc = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (!open) return

    val initialDate = remember(record) {
        when (record) {
            is SaleEntity -> record.businessDate
            is MaterialPurchaseEntity -> record.businessDate
            is ProductPurchaseEntity -> record.businessDate
            is SewingEntity -> record.businessDate
            is ProductionEntity -> record.businessDate
            is TransferEntity -> record.businessDate
            is DebtPaymentEntity -> record.businessDate
            is ExpenseEntity -> record.businessDate
            is WorkerPayEntity -> record.businessDate
            else -> null
        }
    }
    var selectedDate by remember(record) { mutableStateOf(initialDate) }

    val fields = remember(record) {
        when (record) {
            is SaleEntity -> listOf(n("Quantity", record.qty), n("Price each", record.priceUsed), n("Discount", record.discountAmount), n("Paid", record.paidAmount), t("Note", record.note))
            is MaterialPurchaseEntity -> listOf(n("Quantity", record.qty), n("Total cost", Units.santimToBirr(record.totalCostSantim)), n("Paid", record.paidNow), t("Description", record.description), t("Note", record.note))
            is ProductPurchaseEntity -> listOf(n("Quantity", record.qty), n("Total cost", Units.santimToBirr(record.totalCostSantim)), n("Paid", record.paidNow), t("Item", record.itemDescription), t("Note", record.note))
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

    fun edited(): Any {
        val dateStr = selectedDate
        val dateMillis = dateStr?.let { Units.isoDateToEpochMillis(it) }
        return when (record) {
            is SaleEntity -> {
                val priceSantim = Units.birrToSantim(d(1))
                val maxDisc = d(0) * d(1)
                val discountSantim = Units.birrToSantim(d(2).coerceAtMost(maxDisc))
                val totalSantim = Units.birrToSantim(maxDisc) - discountSantim
                record.copy(
                    businessDate = dateStr ?: record.businessDate,
                    dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                    qty = d(0),
                    priceUsedSantim = priceSantim,
                    customPriceSantim = priceSantim,
                    discountAmountSantim = discountSantim,
                    paidAmountSantim = if (record.customerId == null) totalSantim else Units.birrToSantim(d(3)).coerceAtMost(totalSantim),
                    note = values[4]
                )
            }
            is MaterialPurchaseEntity -> {
                val costSantim = Units.birrToSantim(d(1))
                val landedSantim = costSantim + record.transportFeeSantim + record.loadingFeeSantim + record.otherFeeSantim
                val isMeters = record.purchaseUnit.equals("m", ignoreCase = true)
                val newQtyGrams = if (isMeters) 0L else Units.kgToGrams(d(0))
                val newQtyMm = if (isMeters) Units.metersToMm(d(0)) else null
                val newTotalMm = if (isMeters) newQtyMm else record.mmPerKg?.let { Units.roundHalfAwayFromZero(d(0) * it) } ?: record.totalMmEstimate
                record.copy(
                    businessDate = dateStr ?: record.businessDate,
                    dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                    qtyGrams = newQtyGrams,
                    qtyMm = newQtyMm,
                    totalMmEstimate = newTotalMm,
                    totalCostSantim = costSantim,
                    paidNowSantim = Units.birrToSantim(d(2)).coerceAtMost(landedSantim),
                    description = values[3],
                    note = values[4]
                )
            }
            is ProductPurchaseEntity -> {
                val costSantim = Units.birrToSantim(d(1))
                val landedSantim = costSantim + record.transportFeeSantim + record.loadingFeeSantim + record.otherFeeSantim
                record.copy(
                    businessDate = dateStr ?: record.businessDate,
                    dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                    qty = d(0),
                    totalCostSantim = costSantim,
                    paidNowSantim = Units.birrToSantim(d(2)).coerceAtMost(landedSantim),
                    itemDescription = values[3],
                    note = values[4]
                )
            }
            is SewingEntity -> record.copy(
                businessDate = dateStr ?: record.businessDate,
                dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                clothGivenMm = Units.metersToMm(d(0)),
                coversReturned = d(1),
                note = values[2]
            )
            is ProductionEntity -> record.copy(
                businessDate = dateStr ?: record.businessDate,
                dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                coversGiven = d(0),
                cottonGivenGrams = Units.kgToGrams(d(1)),
                pillowsMade = d(2),
                expectedCottonGrams = Units.roundHalfAwayFromZero(d(2) * record.standardCottonGramsPerUnit),
                note = values[3]
            )
            is TransferEntity -> record.copy(
                businessDate = dateStr ?: record.businessDate,
                dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                qty = d(0),
                note = values[1]
            )
            is DebtPaymentEntity -> record.copy(
                businessDate = dateStr ?: record.businessDate,
                dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                amountSantim = Units.birrToSantim(d(0)),
                note = values[1]
            )
            is ExpenseEntity -> record.copy(
                businessDate = dateStr ?: record.businessDate,
                dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                amountSantim = Units.birrToSantim(d(0)),
                description = values[1],
                paidTo = values[2]
            )
            is WorkerPayEntity -> {
                val newAmt = Units.birrToSantim(d(0))
                record.copy(
                    businessDate = dateStr ?: record.businessDate,
                    dateEpochMillis = dateMillis ?: record.dateEpochMillis,
                    amountPaidSantim = newAmt,
                    usedStandardAmount = record.usedStandardAmount && newAmt == record.amountPaidSantim,
                    note = values[1]
                )
            }
            is PartyEntity -> record.copy(
                name = values[0].trim().ifBlank { record.name },
                phone = values[1].trim(),
                openingBalanceSantim = Units.birrToSantim(d(2))
            )
            else -> record
        }
    }

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Edit record") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedDate?.let { currentDate ->
                    BusinessDatePickerButton(
                        businessDate = currentDate,
                        onDateSelected = { selectedDate = it },
                        labelPrefix = "Date",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                fields.forEachIndexed { i, f ->
                    OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(f.label) },
                        keyboardOptions = KeyboardOptions(keyboardType = if (f.number) KeyboardType.Decimal else KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val updated = edited()
                    val correctedBatchIds = when {
                        updated is MaterialPurchaseEntity && record is MaterialPurchaseEntity &&
                            (updated.totalCostSantim != record.totalCostSantim ||
                                updated.qtyGrams != record.qtyGrams ||
                                updated.businessDate != record.businessDate) -> setOf(updated.id)
                        updated is ProductPurchaseEntity && record is ProductPurchaseEntity &&
                            (updated.totalCostSantim != record.totalCostSantim ||
                                updated.qty != record.qty ||
                                updated.businessDate != record.businessDate) -> setOf(updated.id)
                        else -> emptySet()
                    }
                    val affectsCosts = updated is MaterialPurchaseEntity ||
                        updated is ProductPurchaseEntity ||
                        updated is SewingEntity ||
                        updated is ProductionEntity
                    if (affectsCosts) {
                        vm.previewRecalculationForEdit(updated, correctedBatchIds) { impact ->
                            if (impact.affectedSalesCount > 0) {
                                pendingRecalc = Triple(updated, correctedBatchIds, impact)
                            } else {
                                vm.updateRecordWithRecalc(updated, correctedBatchIds)
                                open = false
                            }
                        }
                    } else {
                        vm.updateRecord(updated)
                        open = false
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
    )
}
