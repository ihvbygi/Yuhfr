package com.homegoods.tracker.ui.screens.production

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.ProductType
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.data.local.entity.WorkerEntity
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors

@Composable
fun ProductionScreen(
    snapshot: BusinessSnapshot,
    currentUser: WorkerEntity,
    onRecordSewing: (workerId: Long, clothGivenM: Double, coversReturned: Double, note: String) -> Unit,
    onRecordProduction: (workerId: Long, productId: Long, coversGiven: Double, cottonGivenKg: Double, pillowsMade: Double, note: String) -> Unit,
    onDeleteSewing: (Long) -> Unit,
    onDeleteProduction: (Long) -> Unit
) {
    val isOwner = currentUser.role == UserRole.OWNER
    val cur = snapshot.settings.currencySymbol
    val tabs = if (isOwner) listOf("Sewing", "Filling", "Costing") else listOf("Sewing", "Filling")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }
        when (tabs[selectedTab]) {
            "Sewing" -> SewingTab(snapshot, isOwner, cur, onRecordSewing, onDeleteSewing)
            "Filling" -> FillingTab(snapshot, isOwner, cur, onRecordProduction, onDeleteProduction)
            "Costing" -> CostingTab(snapshot, cur)
        }
    }
}

@Composable
private fun SewingTab(
    snapshot: BusinessSnapshot,
    isOwner: Boolean,
    cur: String,
    onRecordSewing: (workerId: Long, clothGivenM: Double, coversReturned: Double, note: String) -> Unit,
    onDeleteSewing: (Long) -> Unit
) {
    val sewingWorkers = remember(snapshot.workers) {
        snapshot.workers.filter { it.role == UserRole.SEWING }.ifEmpty { snapshot.workers.filter { it.role != UserRole.OWNER } }
    }
    var selectedWorker by remember(sewingWorkers) { mutableStateOf(sewingWorkers.firstOrNull()) }
    var clothText by remember { mutableStateOf("") }
    var coversText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val clothGiven = clothText.toDoubleOrNull() ?: 0.0
    val coversReturned = coversText.toDoubleOrNull() ?: 0.0
    val estPay = coversReturned * (selectedWorker?.ratePerPiece ?: 0.0)
    val clothInHand = snapshot.costing.clothInHandM

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text("Cloth in hand: ${MoneyFormatter.qty(clothInHand)} m", style = MaterialTheme.typography.titleMedium, color = if (clothInHand < 0) BrandColors.AlertRed else BrandColors.TealPrimary)
                Text("Covers sewn & ready: ${MoneyFormatter.qty(snapshot.costing.coversInHand)} pcs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SectionCard {
                Text("Log sewing batch (cloth → covers)", style = MaterialTheme.typography.titleMedium)
                DropdownPickerField(
                    label = "Sewing worker",
                    selectedText = selectedWorker?.name ?: "Select",
                    items = sewingWorkers,
                    itemLabel = { if (isOwner) "${it.name} (${MoneyFormatter.birr(it.ratePerPiece, cur)}/cover)" else it.name },
                    onSelected = { selectedWorker = it }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(clothText, { clothText = it }, "Cloth given", Modifier.weight(1f), suffix = "m")
                    NumberInputField(coversText, { coversText = it }, "Covers returned", Modifier.weight(1f), suffix = "pcs")
                }
                if (clothGiven > clothInHand) {
                    WarningBanner("Cloth given (${MoneyFormatter.qty(clothGiven)} m) is more than cloth in hand (${MoneyFormatter.qty(clothInHand)} m).")
                }
                if (isOwner && coversReturned > 0) {
                    MetricRow("Piece pay earned", MoneyFormatter.birr(estPay, cur), BrandColors.TealPrimary, bold = true)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val w = selectedWorker ?: return@Button
                        onRecordSewing(w.id, clothGiven, coversReturned, note)
                        clothText = ""
                        coversText = ""
                        note = ""
                    },
                    enabled = selectedWorker != null && (clothGiven > 0 || coversReturned > 0),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Save Sewing Log") }
            }
        }
        item { SectionHeader("Sewing history (${snapshot.sewingLogs.size})") }
        items(snapshot.sewingLogs.take(20), key = { it.id }) { s ->
            val wName = snapshot.workerById(s.workerId)?.name ?: "Worker"
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$wName • ${MoneyFormatter.qty(s.coversReturned)} covers", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${MoneyFormatter.qty(s.clothGivenMeters)} m cloth • ${formatShortDate(s.dateEpochMillis)}" +
                                if (isOwner) " • Earned ${MoneyFormatter.birr(s.coversReturned * s.ratePerPieceUsed, cur)}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isOwner) {
                        IconButton(onClick = { onDeleteSewing(s.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FillingTab(
    snapshot: BusinessSnapshot,
    isOwner: Boolean,
    cur: String,
    onRecordProduction: (workerId: Long, productId: Long, coversGiven: Double, cottonGivenKg: Double, pillowsMade: Double, note: String) -> Unit,
    onDeleteProduction: (Long) -> Unit
) {
    val storageWorkers = remember(snapshot.workers) {
        snapshot.workers.filter { it.role == UserRole.STORAGE }.ifEmpty { snapshot.workers.filter { it.role != UserRole.OWNER } }
    }
    val madeProducts = remember(snapshot.products) {
        snapshot.products.filter { it.type == ProductType.MADE }.ifEmpty { snapshot.products }
    }
    var selectedWorker by remember(storageWorkers) { mutableStateOf(storageWorkers.firstOrNull()) }
    var selectedProduct by remember(madeProducts) { mutableStateOf(madeProducts.firstOrNull()) }
    var coversText by remember { mutableStateOf("") }
    var cottonText by remember { mutableStateOf("") }
    var pillowsText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val coversGiven = coversText.toDoubleOrNull() ?: 0.0
    val cottonGiven = cottonText.toDoubleOrNull() ?: 0.0
    val pillowsMade = pillowsText.toDoubleOrNull() ?: 0.0
    val estPay = pillowsMade * (selectedWorker?.ratePerPiece ?: 0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Covers ready: ${MoneyFormatter.qty(snapshot.costing.coversInHand)}", style = MaterialTheme.typography.titleMedium)
                    Text("Cotton: ${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg", style = MaterialTheme.typography.titleMedium)
                }
                Text("Finished pillows automatically go into ${snapshot.settings.storageName}.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SectionCard {
                Text("Log pillow filling", style = MaterialTheme.typography.titleMedium)
                DropdownPickerField(
                    label = "Storage worker",
                    selectedText = selectedWorker?.name ?: "Select",
                    items = storageWorkers,
                    itemLabel = {
                        val pending = snapshot.workerRows.firstOrNull { wr -> wr.worker.id == it.id }?.coversStillWithWorker ?: 0.0
                        "${it.name}" + if (pending > 0) " (${MoneyFormatter.qty(pending)} covers held)" else ""
                    },
                    onSelected = { selectedWorker = it }
                )
                DropdownPickerField(
                    label = "Product made",
                    selectedText = selectedProduct?.name ?: "Select",
                    items = madeProducts,
                    itemLabel = { it.name },
                    onSelected = { selectedProduct = it }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(coversText, { coversText = it }, "Covers given", Modifier.weight(1f))
                    NumberInputField(cottonText, { cottonText = it }, "Cotton (kg)", Modifier.weight(1f))
                }
                NumberInputField(pillowsText, { pillowsText = it }, "Pillows made (returned to Storage)")
                if (coversGiven > snapshot.costing.coversInHand) {
                    WarningBanner("More covers given than sewn covers currently in hand.")
                }
                if (cottonGiven > snapshot.costing.cottonInHandKg) {
                    WarningBanner("More cotton given than kg currently in hand.")
                }
                if (isOwner && pillowsMade > 0) {
                    MetricRow("Making pay earned", MoneyFormatter.birr(estPay, cur), BrandColors.TealPrimary, bold = true)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val w = selectedWorker ?: return@Button
                        val p = selectedProduct ?: return@Button
                        onRecordProduction(w.id, p.id, coversGiven, cottonGiven, pillowsMade, note)
                        coversText = ""
                        cottonText = ""
                        pillowsText = ""
                        note = ""
                    },
                    enabled = selectedWorker != null && selectedProduct != null && (coversGiven > 0 || pillowsMade > 0),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Save Production Log") }
            }
        }
        item { SectionHeader("Production history (${snapshot.productionLogs.size})") }
        items(snapshot.productionLogs.take(20), key = { it.id }) { p ->
            val wName = snapshot.workerById(p.workerId)?.name ?: "Worker"
            val pName = snapshot.productById(p.productId)?.name ?: "Pillow"
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$pName • ${MoneyFormatter.qty(p.pillowsMade)} made", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$wName • ${MoneyFormatter.qty(p.coversGiven)} covers, ${MoneyFormatter.qty(p.cottonGivenKg)} kg • ${formatShortDate(p.dateEpochMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isOwner) {
                            Text("Earned ${MoneyFormatter.birr(p.pillowsMade * p.ratePerPieceUsed, cur)}", style = MaterialTheme.typography.labelMedium, color = BrandColors.TealPrimary)
                        }
                    }
                    if (isOwner) {
                        IconButton(onClick = { onDeleteProduction(p.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CostingTab(snapshot: BusinessSnapshot, cur: String) {
    val c = snapshot.costing
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                Text("Cost per finished pillow", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(MoneyFormatter.birr(c.costPerFinishedPillow, cur), style = MaterialTheme.typography.headlineLarge, color = BrandColors.TealDark)
                Text(
                    "Cloth + sewing fee + cotton + making fee (weighted average of everything recorded so far).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
        item {
            SectionCard {
                SectionHeader("Cloth")
                MetricRow("Cloth bought", "${MoneyFormatter.qty(c.clothBoughtM)} m")
                MetricRow("Cloth total cost", MoneyFormatter.birr(c.clothCostTotal, cur))
                MetricRow("Avg cloth cost / meter", MoneyFormatter.birr(c.avgClothPerM, cur), bold = true)
            }
        }
        item {
            SectionCard {
                SectionHeader("Cotton")
                MetricRow("Cotton bought", "${MoneyFormatter.qty(c.cottonBoughtKg)} kg")
                MetricRow("Cotton total cost", MoneyFormatter.birr(c.cottonCostTotal, cur))
                MetricRow("Avg cotton cost / kg", MoneyFormatter.birr(c.avgCottonPerKg, cur), bold = true)
            }
        }
        item {
            SectionCard {
                SectionHeader("Covers (Sewing)")
                MetricRow("Cloth given to sewing", "${MoneyFormatter.qty(c.clothGivenToSewingM)} m")
                MetricRow("Covers returned", MoneyFormatter.qty(c.coversReturned))
                MetricRow("Sewing fees total", MoneyFormatter.birr(c.sewingFeesTotal, cur))
                MetricRow("Cloth cost per cover", MoneyFormatter.birr(c.clothCostPerCover, cur))
                MetricRow("Sewing fee per cover", MoneyFormatter.birr(c.sewingFeePerCover, cur))
                HorizontalDivider()
                MetricRow("COST PER COVER", MoneyFormatter.birr(c.costPerCover, cur), BrandColors.TealPrimary, bold = true)
            }
        }
        item {
            SectionCard {
                SectionHeader("Pillow Making")
                MetricRow("Cotton given to workers", "${MoneyFormatter.qty(c.cottonGivenToWorkersKg)} kg")
                MetricRow("Pillows made", MoneyFormatter.qty(c.pillowsMade))
                MetricRow("Cotton cost per pillow", MoneyFormatter.birr(c.cottonCostPerPillow, cur))
                MetricRow("Making fee per pillow", MoneyFormatter.birr(c.makingFeePerPillow, cur))
                HorizontalDivider()
                MetricRow("COST PER PILLOW", MoneyFormatter.birr(c.costPerFinishedPillow, cur), BrandColors.TealPrimary, bold = true)
            }
        }
        item {
            SectionCard {
                SectionHeader("On Hand Now")
                MetricRow("Cloth in hand", "${MoneyFormatter.qty(c.clothInHandM)} m")
                MetricRow("Cotton in hand", "${MoneyFormatter.qty(c.cottonInHandKg)} kg")
                MetricRow("Covers in hand (unfilled)", "${MoneyFormatter.qty(c.coversInHand)} pcs")
            }
        }
    }
}
