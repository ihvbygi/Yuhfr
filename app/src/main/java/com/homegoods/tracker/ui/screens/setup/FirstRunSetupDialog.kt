package com.homegoods.tracker.ui.screens.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.AppSettingsEntity
import com.homegoods.tracker.data.local.entity.ProductEntity
import com.homegoods.tracker.data.local.entity.ProductType
import com.homegoods.tracker.data.local.entity.WorkerEntity
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.domain.Units
import com.homegoods.tracker.ui.components.NumberInputField

/**
 * Short first-run setup wizard (Section 7):
 * - Shop names & manager
 * - Cloth kg -> meter defaults
 * - Pillow types confirmation (name, fixed cotton kg, meters/cover, price)
 * - Skip/Finish marks onboardingCompleted = true so it won't nag again.
 */
@Composable
fun FirstRunSetupDialog(
    snapshot: BusinessSnapshot,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onSaveWorker: (WorkerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = snapshot.settings
    var step by remember { mutableIntStateOf(0) }

    var bizName by remember { mutableStateOf(s.businessName) }
    var storageName by remember { mutableStateOf(s.storageName) }
    var shop2Name by remember { mutableStateOf(s.shop2Name) }
    var shop1Name by remember { mutableStateOf(s.shop1Name) }
    var shop1Manager by remember { mutableStateOf(s.shop1ManagerName) }

    val madeProducts = remember(snapshot.products) {
        snapshot.products.filter { it.type == ProductType.MADE }.take(2)
    }
    var pillowEdits by remember(madeProducts) {
        mutableStateOf(
            madeProducts.map { p ->
                PillowDraft(
                    product = p,
                    name = p.name,
                    cottonKg = MoneyFormatter.qty(p.cottonKgPerUnit ?: 0.5).replace(",", ""),
                    metersPerCover = MoneyFormatter.qty(p.metersPerCover ?: 0.5).replace(",", ""),
                    sellPrice = MoneyFormatter.qty(p.sellingPrice).replace(",", "")
                )
            }
        )
    }

    var workerDrafts by remember(snapshot.workers) {
        mutableStateOf(
            snapshot.workers.map { w ->
                WorkerDraft(
                    worker = w,
                    name = w.name,
                    rate = MoneyFormatter.qty(w.ratePerPiece).replace(",", ""),
                    salary = MoneyFormatter.qty(w.baseMonthlySalary).replace(",", "")
                )
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    when (step) {
                        0 -> "Welcome • Shop Setup (1/3)"
                        1 -> "Pillow Types (2/3)"
                        else -> "Workers & Rates (3/3)"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "You can change any of these later in Settings.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    0 -> {
                        OutlinedTextField(bizName, { bizName = it }, label = { Text("Business name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(storageName, { storageName = it }, label = { Text("Storage room name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(shop2Name, { shop2Name = it }, label = { Text("Shop 2 name (You)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(shop1Name, { shop1Name = it }, label = { Text("Shop 1 name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(shop1Manager, { shop1Manager = it }, label = { Text("Shop 1 managed by") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    }
                    1 -> {
                        if (pillowEdits.isEmpty()) {
                            Text(
                                "No pillow types configured yet. Add them in Money → Products after setup.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pillowEdits.forEachIndexed { idx, draft ->
                                Text("Pillow ${idx + 1}", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    draft.name,
                                    { newName -> pillowEdits = pillowEdits.toMutableList().also { it[idx] = draft.copy(name = newName) } },
                                    label = { Text("Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumberInputField(
                                        draft.cottonKg,
                                        { v -> pillowEdits = pillowEdits.toMutableList().also { it[idx] = draft.copy(cottonKg = v) } },
                                        "Cotton/pc",
                                        Modifier.weight(1f),
                                        suffix = "kg"
                                    )
                                    NumberInputField(
                                        draft.metersPerCover,
                                        { v -> pillowEdits = pillowEdits.toMutableList().also { it[idx] = draft.copy(metersPerCover = v) } },
                                        "m/cover",
                                        Modifier.weight(1f),
                                        suffix = "m"
                                    )
                                }
                                NumberInputField(
                                    draft.sellPrice,
                                    { v -> pillowEdits = pillowEdits.toMutableList().also { it[idx] = draft.copy(sellPrice = v) } },
                                    "Selling price",
                                    suffix = s.currencySymbol
                                )
                                if (idx < pillowEdits.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                    else -> {
                        if (workerDrafts.isEmpty()) {
                            Text(
                                "No workers added yet. You can add sewing, filling, and shop workers anytime in Money → Staff & Pay.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            workerDrafts.forEachIndexed { idx, draft ->
                                OutlinedTextField(
                                    draft.name,
                                    { v -> workerDrafts = workerDrafts.toMutableList().also { it[idx] = draft.copy(name = v) } },
                                    label = { Text("Worker name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumberInputField(
                                        draft.rate,
                                        { v -> workerDrafts = workerDrafts.toMutableList().also { it[idx] = draft.copy(rate = v) } },
                                        "Per-piece",
                                        Modifier.weight(1f),
                                        suffix = s.currencySymbol
                                    )
                                    NumberInputField(
                                        draft.salary,
                                        { v -> workerDrafts = workerDrafts.toMutableList().also { it[idx] = draft.copy(salary = v) } },
                                        "Salary/mo",
                                        Modifier.weight(1f),
                                        suffix = s.currencySymbol
                                    )
                                }
                                if (idx < workerDrafts.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (step < 2) {
                Button(onClick = { step++ }) { Text("Next") }
            } else {
                Button(onClick = {
                    onSaveSettings(
                        s.copy(
                            businessName = bizName.trim().ifBlank { s.businessName },
                            storageName = storageName.trim().ifBlank { s.storageName },
                            shop2Name = shop2Name.trim().ifBlank { s.shop2Name },
                            shop1Name = shop1Name.trim().ifBlank { s.shop1Name },
                            shop1ManagerName = shop1Manager.trim().ifBlank { s.shop1ManagerName },
                            onboardingCompleted = true
                        )
                    )
                    pillowEdits.forEach { d ->
                        onSaveProduct(
                            d.product.copy(
                                name = d.name.trim().ifBlank { d.product.name },
                                cottonGramsPerUnit = d.cottonKg.toDoubleOrNull()?.takeIf { it > 0 }?.let { Units.kgToGrams(it) } ?: d.product.cottonGramsPerUnit,
                                mmPerCover = d.metersPerCover.toDoubleOrNull()?.takeIf { it > 0 }?.let { Units.metersToMm(it) } ?: d.product.mmPerCover,
                                sellingPriceSantim = d.sellPrice.toDoubleOrNull()?.takeIf { it >= 0 }?.let { Units.birrToSantim(it) } ?: d.product.sellingPriceSantim
                            )
                        )
                    }
                    workerDrafts.forEach { d ->
                        onSaveWorker(
                            d.worker.copy(
                                name = d.name.trim().ifBlank { d.worker.name },
                                ratePerPieceSantim = d.rate.toDoubleOrNull()?.takeIf { it >= 0 }?.let { Units.birrToSantim(it) } ?: d.worker.ratePerPieceSantim,
                                baseMonthlySalarySantim = d.salary.toDoubleOrNull()?.takeIf { it >= 0 }?.let { Units.birrToSantim(it) } ?: d.worker.baseMonthlySalarySantim
                            )
                        )
                    }
                    onDismiss()
                }) { Text("Finish Setup") }
            }
        },
        dismissButton = {
            Row {
                if (step > 0) {
                    TextButton(onClick = { step-- }) { Text("Back") }
                }
                TextButton(onClick = {
                    onSaveSettings(s.copy(onboardingCompleted = true))
                    onDismiss()
                }) { Text("Skip") }
            }
        }
    )
}

private data class PillowDraft(
    val product: ProductEntity,
    val name: String,
    val cottonKg: String,
    val metersPerCover: String,
    val sellPrice: String
)

private data class WorkerDraft(
    val worker: WorkerEntity,
    val name: String,
    val rate: String,
    val salary: String
)
