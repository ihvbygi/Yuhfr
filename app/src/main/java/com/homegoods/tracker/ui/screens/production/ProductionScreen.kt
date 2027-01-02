package com.homegoods.tracker.ui.screens.production

import com.homegoods.tracker.ui.components.EditRecordButton
import com.homegoods.tracker.ui.components.ConfirmDeleteButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.DraftStore
import com.homegoods.tracker.data.local.DraftStore.Companion.optStringOrEmpty
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.ClothTypeSummary
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.floor

@Composable
fun ProductionScreen(
    snapshot: BusinessSnapshot,
    draftStore: DraftStore? = null,
    onRecordSewing: (
        workerId: Long,
        clothKind: MaterialKind,
        clothBatchId: Long?,
        productId: Long?,
        coverDescription: String,
        clothGivenM: Double,
        clothKgUsed: Double?,
        coversReturned: Double,
        note: String,
        businessDate: String
    ) -> Unit,
    onRecordProduction: (
        workerId: Long,
        productId: Long,
        itemDescription: String,
        cottonBatchId: Long?,
        clothBatchId: Long?,
        coversGiven: Double,
        cottonGivenKg: Double,
        pillowsMade: Double,
        note: String,
        businessDate: String
    ) -> Unit,
    onDeleteSewing: (Long) -> Unit,
    onDeleteProduction: (Long) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val tabs = listOf("Sewing", "Filling", "Costing", "Simulator")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }
        when (selectedTab) {
            0 -> SewingTab(snapshot, cur, draftStore, onRecordSewing, onDeleteSewing)
            1 -> FillingTab(snapshot, cur, draftStore, onRecordProduction, onDeleteProduction, onSaveProduct)
            2 -> CostingTab(snapshot, cur)
            3 -> BatchSimulatorTab(snapshot, cur)
        }
    }
}

@Composable
private fun SewingTab(
    snapshot: BusinessSnapshot,
    cur: String,
    draftStore: DraftStore?,
    onRecordSewing: (
        workerId: Long,
        clothKind: MaterialKind,
        clothBatchId: Long?,
        productId: Long?,
        coverDescription: String,
        clothGivenM: Double,
        clothKgUsed: Double?,
        coversReturned: Double,
        note: String,
        businessDate: String
    ) -> Unit,
    onDeleteSewing: (Long) -> Unit
) {
    val sewingWorkers = remember(snapshot.workers) {
        snapshot.workers.filter { it.role == UserRole.SEWING }.ifEmpty { snapshot.workers.filter { it.role != UserRole.OWNER } }
    }
    val madeProducts = remember(snapshot.products) { snapshot.products.filter { it.type == ProductType.MADE } }
    val savedDraft = remember { draftStore?.loadJson("${DraftStore.KEY_MAKE}_sew") }
    var businessDate by remember {
        mutableStateOf(savedDraft?.optStringOrEmpty("businessDate")?.ifBlank { null } ?: LocalDate.now().toString())
    }
    var selectedWorker by remember(sewingWorkers) { mutableStateOf(sewingWorkers.firstOrNull()) }
    var clothKind by remember {
        mutableStateOf(
            runCatching { MaterialKind.valueOf(savedDraft?.optStringOrEmpty("clothKind") ?: "") }
                .getOrDefault(MaterialKind.CLOTH_WHITE)
        )
    }
    var selectedBatchId by remember(clothKind) { mutableStateOf<Long?>(null) }
    var targetProduct by remember(clothKind, madeProducts) {
        mutableStateOf(madeProducts.firstOrNull { (it.clothKind ?: MaterialKind.CLOTH_WHITE).normalized == clothKind })
    }
    var coverDesc by remember { mutableStateOf(savedDraft?.optStringOrEmpty("coverDesc") ?: "") }
    var clothMetersText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("clothMetersText") ?: "") }
    var clothKgOverrideText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("clothKgOverrideText") ?: "") }
    var coversText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("coversText") ?: "") }
    var note by remember { mutableStateOf(savedDraft?.optStringOrEmpty("note") ?: "") }

    LaunchedEffect(businessDate, clothKind, coverDesc, clothMetersText, clothKgOverrideText, coversText, note) {
        val hasContent = coverDesc.isNotBlank() || clothMetersText.isNotBlank() ||
            clothKgOverrideText.isNotBlank() || coversText.isNotBlank() || note.isNotBlank()
        if (hasContent) {
            draftStore?.saveJson(
                "${DraftStore.KEY_MAKE}_sew",
                JSONObject()
                    .put("businessDate", businessDate)
                    .put("clothKind", clothKind.name)
                    .put("coverDesc", coverDesc)
                    .put("clothMetersText", clothMetersText)
                    .put("clothKgOverrideText", clothKgOverrideText)
                    .put("coversText", coversText)
                    .put("note", note)
            )
        }
    }

    val availableBatches = remember(clothKind, snapshot.costing.materialBatches) {
        snapshot.costing.materialBatchesFor(clothKind)
    }
    val clothSummary = snapshot.costing.activeClothSummary(clothKind)
    val selectedBatch = selectedBatchId?.let { id -> availableBatches.firstOrNull { it.purchase.id == id } }
    val effMetersPerKg = selectedBatch?.effectiveMetersPerKg ?: clothSummary.effectiveMetersPerKg

    val metersGiven = clothMetersText.toDoubleOrNull() ?: 0.0
    val kgEquivalent = clothKgOverrideText.toDoubleOrNull() ?: if (effMetersPerKg > 0) metersGiven / effMetersPerKg else 0.0
    val coversReturned = coversText.toDoubleOrNull() ?: 0.0
    val estSewPay = coversReturned * (selectedWorker?.ratePerPiece ?: 0.0)
    val estClothCostPerKg = selectedBatch?.unitCost ?: clothSummary.avgCostPerKg
    val estClothCost = kgEquivalent * estClothCostPerKg
    val estCostPerCover = if (coversReturned > 0) (estClothCost + estSewPay) / coversReturned else 0.0
    val estMetersPerCover = if (coversReturned > 0) metersGiven / coversReturned else 0.0
    val estCoversPerKg = if (kgEquivalent > 0) coversReturned / kgEquivalent else 0.0

    // WIP summary per worker
    val wipSewing = remember(snapshot.sewingLogs) {
        snapshot.sewingLogs
            .filter { it.status == "GIVEN" || it.coversReturned <= 0.0 }
            .groupBy { it.workerId }
            .mapValues { (_, list) -> list.sumOf { it.clothGivenMeters } }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text("Cloth in hand (bought in kg → sewn in m)", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniClothChip("White Abujedi", snapshot.costing.whiteCloth, Modifier.weight(1f))
                    MiniClothChip("Color Cherke", snapshot.costing.colorCloth, Modifier.weight(1f))
                }
                Text(
                    "Sewn covers ready to fill: ${MoneyFormatter.qty(snapshot.costing.coversInHand)} pcs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandColors.TealPrimary
                )
                if (wipSewing.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text("Work in progress (held by workers)", style = MaterialTheme.typography.labelLarge)
                    wipSewing.forEach { (workerId, meters) ->
                        val name = snapshot.workerById(workerId)?.name ?: "Worker"
                        MetricRow(name, "${MoneyFormatter.qty(meters)} m cloth held")
                    }
                }
            }
        }
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Log sewing batch", style = MaterialTheme.typography.titleMedium)
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it }
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MaterialKind.clothKinds.forEachIndexed { idx, mk ->
                        SegmentedButton(
                            selected = clothKind == mk,
                            onClick = { clothKind = mk },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(mk.shortName, maxLines = 1) }
                    }
                }
                DropdownPickerField(
                    label = "Cloth batch (Auto FIFO or pick)",
                    selectedText = selectedBatch?.let {
                        "${it.displayBatchCode} • ${MoneyFormatter.qty(it.remainingQty)} kg (~${MoneyFormatter.qty(it.remainingMetersEst)} m) left"
                    } ?: "Auto FIFO (oldest batch first)",
                    items = listOf(null) + availableBatches.map { it.purchase.id },
                    itemLabel = { id ->
                        if (id == null) "Auto FIFO (oldest batch first)"
                        else availableBatches.firstOrNull { it.purchase.id == id }?.let {
                            "${it.displayBatchCode} • ${MoneyFormatter.birr(it.unitCost, cur)}/kg • ${MoneyFormatter.qty(it.remainingQty)} kg left"
                        } ?: "Batch"
                    },
                    onSelected = { selectedBatchId = it }
                )
                DropdownPickerField(
                    label = "Sewing worker",
                    selectedText = selectedWorker?.let { "${it.name} (${MoneyFormatter.birr(it.ratePerPiece, cur)}/cover)" } ?: "Select",
                    items = sewingWorkers,
                    itemLabel = { "${it.name} (${MoneyFormatter.birr(it.ratePerPiece, cur)}/cover)" },
                    onSelected = { selectedWorker = it }
                )
                if (madeProducts.isNotEmpty()) {
                    DropdownPickerField(
                        label = "For pillow type (optional)",
                        selectedText = targetProduct?.name ?: "Any cover",
                        items = listOf(null) + madeProducts,
                        itemLabel = { it?.name ?: "Any cover" },
                        onSelected = { targetProduct = it }
                    )
                }
                OutlinedTextField(
                    value = coverDesc,
                    onValueChange = { coverDesc = it },
                    label = { Text("Cover description (free text, optional)") },
                    placeholder = { Text("e.g. Striped cherke zipper cover") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(clothMetersText, { clothMetersText = it }, "Cloth given", Modifier.weight(1f), suffix = "m")
                    NumberInputField(clothKgOverrideText, { clothKgOverrideText = it }, "Actual kg", Modifier.weight(1f), placeholder = MoneyFormatter.qty(kgEquivalent), suffix = "kg")
                }
                NumberInputField(coversText, { coversText = it }, "Covers returned (0 if giving only)", suffix = "pcs")

                if (kgEquivalent > clothSummary.remainingKg && clothSummary.remainingKg >= 0) {
                    WarningBanner("Cloth pulled (~${MoneyFormatter.qty(kgEquivalent)} kg) exceeds remaining ${clothKind.shortName} (${MoneyFormatter.qty(clothSummary.remainingKg)} kg).")
                }

                if (metersGiven > 0 || coversReturned > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MetricRow("Kg equivalent from batch", "${MoneyFormatter.qty(kgEquivalent)} kg (@ ${MoneyFormatter.qty(effMetersPerKg)} m/kg)")
                            if (coversReturned > 0) {
                                MetricRow("Yield", "${MoneyFormatter.qty(estMetersPerCover)} m/cover • ${MoneyFormatter.qty(estCoversPerKg)} covers/kg")
                                MetricRow("Sewing fee earned", MoneyFormatter.birr(estSewPay, cur))
                                MetricRow("Est. total cost per cover", MoneyFormatter.birr(estCostPerCover, cur), BrandColors.TealDark, bold = true)
                            } else {
                                Text("Will be recorded as work in progress (held by worker).", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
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
                        onRecordSewing(
                            w.id,
                            clothKind,
                            selectedBatchId,
                            targetProduct?.id,
                            coverDesc,
                            metersGiven,
                            clothKgOverrideText.toDoubleOrNull(),
                            coversReturned,
                            note,
                            businessDate
                        )
                        draftStore?.clear("${DraftStore.KEY_MAKE}_sew")
                        coverDesc = ""
                        clothMetersText = ""
                        clothKgOverrideText = ""
                        coversText = ""
                        note = ""
                    },
                    enabled = selectedWorker != null && (metersGiven > 0 || coversReturned > 0),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(if (coversReturned > 0) "Save Sewing Log" else "Give Cloth (WIP)") }
            }
        }
        item { SectionHeader("Sewing history (${snapshot.sewingLogs.size})") }
        items(snapshot.sewingLogs.take(25), key = { it.id }) { s ->
            val wName = snapshot.workerById(s.workerId)?.name ?: "Worker"
            val batchLabel = s.clothBatchId?.let { snapshot.materialById(it)?.batchNumber }?.takeIf { it.isNotBlank() }
            val mPerCover = if (s.coversReturned > 0) s.clothGivenMeters / s.coversReturned else 0.0
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${s.clothKind.shortName} • ${MoneyFormatter.qty(s.coversReturned)} covers",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (s.coverDescription.isNotBlank()) {
                            Text(s.coverDescription, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "$wName • ${MoneyFormatter.qty(s.clothGivenMeters)} m (${MoneyFormatter.qty(mPerCover)} m/pc)" +
                                (if (batchLabel != null) " • $batchLabel" else "") +
                                " • Earned ${MoneyFormatter.birr(s.coversReturned * s.ratePerPieceUsed, cur)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    EditRecordButton(s)
                    ConfirmDeleteButton { onDeleteSewing(s.id) }
                }
            }
        }
    }
}

@Composable
private fun FillingTab(
    snapshot: BusinessSnapshot,
    cur: String,
    draftStore: DraftStore?,
    onRecordProduction: (
        workerId: Long,
        productId: Long,
        itemDescription: String,
        cottonBatchId: Long?,
        clothBatchId: Long?,
        coversGiven: Double,
        cottonGivenKg: Double,
        pillowsMade: Double,
        note: String,
        businessDate: String
    ) -> Unit,
    onDeleteProduction: (Long) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit
) {
    val storageWorkers = remember(snapshot.workers) {
        snapshot.workers.filter { it.role == UserRole.STORAGE }.ifEmpty { snapshot.workers.filter { it.role != UserRole.OWNER } }
    }
    val madeProducts = remember(snapshot.products) {
        snapshot.products.filter { it.type == ProductType.MADE }.ifEmpty { snapshot.products }
    }
    val cottonBatches = remember(snapshot.costing.materialBatches) {
        snapshot.costing.materialBatchesFor(MaterialKind.COTTON)
    }

    val savedDraft = remember { draftStore?.loadJson("${DraftStore.KEY_MAKE}_fill") }
    var businessDate by remember {
        mutableStateOf(savedDraft?.optStringOrEmpty("businessDate")?.ifBlank { null } ?: LocalDate.now().toString())
    }
    var selectedWorker by remember(storageWorkers) { mutableStateOf(storageWorkers.firstOrNull()) }
    var selectedProduct by remember(madeProducts) { mutableStateOf(madeProducts.firstOrNull()) }
    var selectedCottonBatchId by remember { mutableStateOf<Long?>(null) }
    var itemDesc by remember { mutableStateOf(savedDraft?.optStringOrEmpty("itemDesc") ?: "") }
    var pillowsText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("pillowsText") ?: "") }
    var coversText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("coversText") ?: "") }
    var cottonOverrideText by remember { mutableStateOf(savedDraft?.optStringOrEmpty("cottonOverrideText") ?: "") }
    var note by remember { mutableStateOf(savedDraft?.optStringOrEmpty("note") ?: "") }
    var editingRecipeProduct by remember { mutableStateOf<ProductEntity?>(null) }

    LaunchedEffect(businessDate, itemDesc, pillowsText, coversText, cottonOverrideText, note) {
        val hasContent = itemDesc.isNotBlank() || pillowsText.isNotBlank() ||
            coversText.isNotBlank() || cottonOverrideText.isNotBlank() || note.isNotBlank()
        if (hasContent) {
            draftStore?.saveJson(
                "${DraftStore.KEY_MAKE}_fill",
                JSONObject()
                    .put("businessDate", businessDate)
                    .put("itemDesc", itemDesc)
                    .put("pillowsText", pillowsText)
                    .put("coversText", coversText)
                    .put("cottonOverrideText", cottonOverrideText)
                    .put("note", note)
            )
        }
    }

    val pillowsMade = pillowsText.toDoubleOrNull() ?: 0.0
    val stdKgPerUnit = selectedProduct?.cottonKgPerUnit?.takeIf { it > 0.0 } ?: 0.5
    val expectedCottonKg = pillowsMade * stdKgPerUnit
    val actualCottonKg = cottonOverrideText.toDoubleOrNull() ?: expectedCottonKg
    val coversGiven = coversText.toDoubleOrNull() ?: pillowsMade
    val varianceKg = actualCottonKg - expectedCottonKg

    val activeCottonBatch = selectedCottonBatchId?.let { id -> cottonBatches.firstOrNull { it.purchase.id == id } }
    val cottonRate = activeCottonBatch?.unitCost ?: snapshot.costing.latestCottonCostPerKg
    val makingFee = pillowsMade * (selectedWorker?.ratePerPiece ?: 0.0)
    val econ = snapshot.pillowEconomicsFor(selectedProduct?.id)
    val coverCostEach = econ?.costPerCover ?: snapshot.costing.costPerCover
    val totalBatchCost = (coversGiven * coverCostEach) + (actualCottonKg * cottonRate) + makingFee
    val estUnitCost = if (pillowsMade > 0) totalBatchCost / pillowsMade else 0.0
    val estProfit = if (pillowsMade > 0 && selectedProduct != null) (pillowsMade * selectedProduct!!.sellingPrice) - totalBatchCost else 0.0

    val wipFilling = remember(snapshot.productionLogs) {
        snapshot.productionLogs
            .filter { it.status == "GIVEN" || it.pillowsMade <= 0.0 }
            .groupBy { it.workerId }
            .mapValues { (_, list) ->
                list.sumOf { it.coversGiven } to list.sumOf { it.cottonGivenKg }
            }
    }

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
                Text(
                    "Finished pillows enter ${snapshot.settings.storageName} & pull fixed kg per pillow type.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (wipFilling.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text("Work in progress (held by workers)", style = MaterialTheme.typography.labelLarge)
                    wipFilling.forEach { (workerId, pair) ->
                        val name = snapshot.workerById(workerId)?.name ?: "Worker"
                        MetricRow(name, "${MoneyFormatter.qty(pair.first)} covers • ${MoneyFormatter.qty(pair.second)} kg cotton")
                    }
                }
            }
        }
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Log pillow filling", style = MaterialTheme.typography.titleMedium)
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it }
                    )
                }
                DropdownPickerField(
                    label = "Pillow filling worker",
                    selectedText = selectedWorker?.let {
                        val pending = snapshot.workerRows.firstOrNull { wr -> wr.worker.id == it.id }?.coversStillWithWorker ?: 0.0
                        "${it.name} (${MoneyFormatter.birr(it.ratePerPiece, cur)}/pc)" + if (pending > 0) " • ${MoneyFormatter.qty(pending)} held" else ""
                    } ?: "Select",
                    items = storageWorkers,
                    itemLabel = { "${it.name} (${MoneyFormatter.birr(it.ratePerPiece, cur)}/pc)" },
                    onSelected = { selectedWorker = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DropdownPickerField(
                        label = "Pillow type",
                        selectedText = selectedProduct?.let {
                            "${it.name} (${MoneyFormatter.qty(it.cottonKgPerUnit ?: 0.5)} kg/pc)"
                        } ?: "Select",
                        items = madeProducts,
                        itemLabel = { "${it.name} • ${MoneyFormatter.qty(it.cottonKgPerUnit ?: 0.5)} kg/pc" },
                        onSelected = {
                            selectedProduct = it
                            cottonOverrideText = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedProduct != null) {
                        FilledTonalIconButton(onClick = { editingRecipeProduct = selectedProduct }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit fixed cotton kg")
                        }
                    }
                }

                DropdownPickerField(
                    label = "Cotton batch (Auto FIFO or pick)",
                    selectedText = activeCottonBatch?.let {
                        "${it.displayBatchCode} • ${MoneyFormatter.birr(it.unitCost, cur)}/kg (${MoneyFormatter.qty(it.remainingQty)} kg left)"
                    } ?: "Auto FIFO (oldest batch first)",
                    items = listOf(null) + cottonBatches.map { it.purchase.id },
                    itemLabel = { id ->
                        if (id == null) "Auto FIFO (oldest batch first)"
                        else cottonBatches.firstOrNull { it.purchase.id == id }?.let {
                            "${it.displayBatchCode} • ${MoneyFormatter.birr(it.unitCost, cur)}/kg (${MoneyFormatter.qty(it.remainingQty)} kg left)"
                        } ?: "Batch"
                    },
                    onSelected = { selectedCottonBatchId = it }
                )

                OutlinedTextField(
                    value = itemDesc,
                    onValueChange = { itemDesc = it },
                    label = { Text("Batch description / note (free text)") },
                    placeholder = { Text("e.g. Firm pillows for Shop 2") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(pillowsText, { pillowsText = it }, "Pillows made", Modifier.weight(1f), suffix = "pcs")
                    NumberInputField(coversText, { coversText = it }, "Covers given", Modifier.weight(1f), placeholder = MoneyFormatter.qty(pillowsMade))
                }
                NumberInputField(
                    value = cottonOverrideText,
                    onValueChange = { cottonOverrideText = it },
                    label = "Actual cotton pulled (kg)",
                    placeholder = MoneyFormatter.qty(expectedCottonKg),
                    suffix = "kg",
                    supportingText = "Auto formula: ${MoneyFormatter.qty(pillowsMade)} × ${MoneyFormatter.qty(stdKgPerUnit)} kg = ${MoneyFormatter.qty(expectedCottonKg)} kg"
                )

                if (pillowsMade > 0 && abs(varianceKg) > 0.05) {
                    val isWaste = varianceKg > 0
                    WarningBanner(
                        text = if (isWaste) {
                            "Over-pull: +${MoneyFormatter.qty(varianceKg)} kg above recipe (${MoneyFormatter.birr(varianceKg * cottonRate, cur)} extra cotton)."
                        } else {
                            "Under-pull: ${MoneyFormatter.qty(-varianceKg)} kg saved (${MoneyFormatter.birr(-varianceKg * cottonRate, cur)} saved)."
                        },
                        isError = isWaste
                    )
                }
                if (actualCottonKg > snapshot.costing.cottonInHandKg && snapshot.costing.cottonInHandKg >= 0) {
                    WarningBanner("More cotton pulled (${MoneyFormatter.qty(actualCottonKg)} kg) than currently in hand (${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg).")
                }

                if (pillowsMade > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MetricRow("Making pay earned", MoneyFormatter.birr(makingFee, cur))
                            MetricRow(
                                "Cotton cost (${MoneyFormatter.qty(actualCottonKg)} kg)",
                                if (cottonRate > 0) MoneyFormatter.birr(actualCottonKg * cottonRate, cur) else "Needs cotton price"
                            )
                            MetricRow("Cost per pillow", MoneyFormatter.birr(estUnitCost, cur), BrandColors.TealDark, bold = true)
                            MetricRow(
                                "Est. profit at ${MoneyFormatter.birr(selectedProduct?.sellingPrice ?: 0.0, cur)}",
                                MoneyFormatter.birr(estProfit, cur),
                                if (estProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                                bold = true
                            )
                        }
                    }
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
                        onRecordProduction(
                            w.id,
                            p.id,
                            itemDesc,
                            selectedCottonBatchId,
                            null,
                            coversGiven,
                            actualCottonKg,
                            pillowsMade,
                            note,
                            businessDate
                        )
                        draftStore?.clear("${DraftStore.KEY_MAKE}_fill")
                        itemDesc = ""
                        pillowsText = ""
                        coversText = ""
                        cottonOverrideText = ""
                        note = ""
                    },
                    enabled = selectedWorker != null && selectedProduct != null && (coversGiven > 0 || pillowsMade > 0),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(if (pillowsMade > 0) "Save Production Log" else "Give Materials (WIP)") }
            }
        }
        item { SectionHeader("Production history (${snapshot.productionLogs.size})") }
        items(snapshot.productionLogs.take(25), key = { it.id }) { p ->
            val wName = snapshot.workerById(p.workerId)?.name ?: "Worker"
            val pName = snapshot.displayItemName(p.productId, p.itemDescription)
            val expKg = if (p.expectedCottonKg > 0) p.expectedCottonKg else p.pillowsMade * p.standardCottonKgPerUnit
            val varKg = if (expKg > 0) p.cottonGivenKg - expKg else 0.0
            val cBatch = p.cottonBatchId?.let { snapshot.materialById(it)?.batchNumber }?.takeIf { it.isNotBlank() }
            val batchCostPerKg = p.cottonBatchId?.let { bid ->
                snapshot.costing.materialBatches.firstOrNull { it.purchase.id == bid }?.unitCost
            } ?: snapshot.costing.latestCottonCostPerKg
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("$pName • ${MoneyFormatter.qty(p.pillowsMade)} made", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$wName • ${MoneyFormatter.qty(p.coversGiven)} cov • ${MoneyFormatter.qty(p.cottonGivenKg)} kg" +
                                (if (cBatch != null) " ($cBatch)" else "") +
                                " • Earned ${MoneyFormatter.birr(p.pillowsMade * p.ratePerPieceUsed, cur)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (abs(varKg) > 0.05) {
                            val birrVar = if (batchCostPerKg > 0) " (${MoneyFormatter.birr(abs(varKg) * batchCostPerKg, cur)})" else ""
                            StatusPill(
                                text = "Cotton variance ${if (varKg > 0) "+" else ""}${MoneyFormatter.qty(varKg)} kg$birrVar",
                                textColor = if (varKg > 0) BrandColors.AlertRed else BrandColors.ProfitGreen,
                                backgroundColor = if (varKg > 0) BrandColors.AlertRedBg else BrandColors.ProfitGreenBg
                            )
                        }
                    }
                    EditRecordButton(p)
                    ConfirmDeleteButton { onDeleteProduction(p.id) }
                }
            }
        }
    }

    editingRecipeProduct?.let { prod ->
        var kgText by remember(prod.id) { mutableStateOf(MoneyFormatter.qty(prod.cottonKgPerUnit ?: 0.5).replace(",", "")) }
        var metersText by remember(prod.id) { mutableStateOf(MoneyFormatter.qty(prod.metersPerCover ?: 0.5).replace(",", "")) }
        var sellText by remember(prod.id) { mutableStateOf(MoneyFormatter.qty(prod.sellingPrice).replace(",", "")) }
        var clothChoice by remember(prod.id) { mutableStateOf((prod.clothKind ?: MaterialKind.CLOTH_WHITE).normalized) }

        AlertDialog(
            onDismissRequest = { editingRecipeProduct = null },
            title = { Text("Edit Pillow Recipe: ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        MaterialKind.clothKinds.forEachIndexed { idx, mk ->
                            SegmentedButton(
                                selected = clothChoice == mk,
                                onClick = { clothChoice = mk },
                                shape = SegmentedButtonDefaults.itemShape(idx, 2)
                            ) { Text(mk.shortName, maxLines = 1) }
                        }
                    }
                    NumberInputField(kgText, { kgText = it }, "Fixed cotton per pillow", suffix = "kg")
                    NumberInputField(metersText, { metersText = it }, "Meters per sewn cover", suffix = "m")
                    NumberInputField(sellText, { sellText = it }, "Selling price", suffix = cur)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updated = prod.copy(
                        clothKind = clothChoice,
                        cottonGramsPerUnit = kgText.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.kgToGrams(it) } ?: prod.cottonGramsPerUnit,
                        mmPerCover = metersText.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.metersToMm(it) } ?: prod.mmPerCover,
                        sellingPriceSantim = sellText.toDoubleOrNull()?.takeIf { it >= 0 }?.let { com.homegoods.tracker.domain.Units.birrToSantim(it) } ?: prod.sellingPriceSantim
                    )
                    onSaveProduct(updated)
                    selectedProduct = updated
                    editingRecipeProduct = null
                }) { Text("Save Recipe") }
            },
            dismissButton = { TextButton(onClick = { editingRecipeProduct = null }) { Text("Cancel") } }
        )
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
            SectionHeader("Unit economics by pillow type")
        }
        items(c.pillowEconomics, key = { it.product.id }) { econ ->
            SectionCard(containerColor = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(econ.product.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${econ.clothKind.shortName} • Fixed ${MoneyFormatter.qty(econ.configuredCottonKgPerUnit)} kg/pc",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "${MoneyFormatter.pct(econ.grossMarginPercent)} margin",
                        textColor = if (econ.grossProfitPerUnit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                        backgroundColor = if (econ.grossProfitPerUnit >= 0) BrandColors.ProfitGreenBg else BrandColors.AlertRedBg
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow("Cloth cost / cover", MoneyFormatter.birr(econ.clothCostPerCover, cur))
                MetricRow("Sewing fee / cover", MoneyFormatter.birr(econ.sewingFeePerCover, cur))
                MetricRow("Cotton cost (${MoneyFormatter.qty(econ.actualCottonKgPerUnit)} kg)", MoneyFormatter.birr(econ.cottonCostPerPillow, cur))
                MetricRow("Filling fee / pillow", MoneyFormatter.birr(econ.makingFeePerPillow, cur))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow("TOTAL COST / PILLOW", MoneyFormatter.birr(econ.totalUnitCost, cur), BrandColors.TealPrimary, bold = true)
                MetricRow("Selling price", MoneyFormatter.birr(econ.sellingPrice, cur))
                MetricRow(
                    "Net profit / pillow (after workers)",
                    MoneyFormatter.birr(econ.grossProfitPerUnit, cur),
                    if (econ.grossProfitPerUnit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    bold = true
                )
                MetricRow("35% margin target price", MoneyFormatter.birr(econ.recommendedPrice35Pct, cur))
                MetricRow(
                    "Max can produce now",
                    "${econ.maxCanProduceNow} pcs (limit: ${econ.limitingFactor})",
                    BrandColors.Terracotta
                )
                if (econ.totalSoldQty > 0) {
                    MetricRow(
                        "Total profit on ${MoneyFormatter.qty(econ.totalSoldQty)} sold",
                        MoneyFormatter.birr(econ.totalProfitAfterWorkers, cur),
                        BrandColors.ProfitGreen
                    )
                }
            }
        }

        item { SectionHeader("Cloth tracking (kg bought → meters sewn)") }
        item { ClothBreakdownCard(c.whiteCloth, cur) }
        item { ClothBreakdownCard(c.colorCloth, cur) }

        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("Cotton totals & waste check", modifier = Modifier.weight(1f))
                    PriceDeltaPill(c.cottonPriceChangePercent)
                }
                MetricRow("Cotton bought", "${MoneyFormatter.qty(c.cottonBoughtKg)} kg")
                MetricRow("Cotton total cost", MoneyFormatter.birr(c.cottonCostTotal, cur))
                MetricRow("Avg / Latest cost per kg", "${MoneyFormatter.birr(c.avgCottonPerKg, cur)} / ${MoneyFormatter.birr(c.latestCottonCostPerKg, cur)}", bold = true)
                MetricRow("Used by workers", "${MoneyFormatter.qty(c.cottonGivenToWorkersKg)} kg")
                MetricRow("Expected (fixed formula)", "${MoneyFormatter.qty(c.cottonExpectedTotalKg)} kg")
                MetricRow(
                    "Variance (waste + / saved -)",
                    "${if (c.cottonVarianceTotalKg > 0) "+" else ""}${MoneyFormatter.qty(c.cottonVarianceTotalKg)} kg (${MoneyFormatter.birr(c.cottonVarianceCostTotal, cur)})",
                    if (c.cottonVarianceTotalKg > 0.05) BrandColors.AlertRed else BrandColors.ProfitGreen,
                    bold = true
                )
                MetricRow("Cotton remaining in hand", "${MoneyFormatter.qty(c.cottonInHandKg)} kg", BrandColors.TealPrimary, bold = true)
            }
        }
    }
}

@Composable
private fun ClothBreakdownCard(sum: ClothTypeSummary, cur: String) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sum.kind.displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            PriceDeltaPill(sum.priceChangePercent)
        }
        MetricRow("Bought", "${MoneyFormatter.qty(sum.boughtKg)} kg (~${MoneyFormatter.qty(sum.boughtMetersEst)} m)")
        MetricRow("Avg cost / kg  •  / m", "${MoneyFormatter.birr(sum.avgCostPerKg, cur)} • ${MoneyFormatter.birr(sum.avgCostPerMeter, cur)}")
        MetricRow("Sewn", "${MoneyFormatter.qty(sum.usedKg)} kg (${MoneyFormatter.qty(sum.usedMeters)} m) → ${MoneyFormatter.qty(sum.coversReturned)} covers")
        MetricRow("Yield", "${MoneyFormatter.qty(sum.actualMetersPerCover)} m/cover • ${MoneyFormatter.qty(sum.actualCoversPerKg)} covers/kg")
        MetricRow("Cost per cover (cloth + sew)", "${MoneyFormatter.birr(sum.clothCostPerCover, cur)} + ${MoneyFormatter.birr(sum.sewingFeePerCover, cur)} = ${MoneyFormatter.birr(sum.costPerCover, cur)}", BrandColors.TealPrimary, bold = true)
        MetricRow("Remaining", "${MoneyFormatter.qty(sum.remainingKg)} kg (~${MoneyFormatter.qty(sum.remainingMetersEst)} m • ~${MoneyFormatter.qty(sum.estimatedMoreCovers)} covers)")
    }
}

@Composable
private fun BatchSimulatorTab(snapshot: BusinessSnapshot, cur: String) {
    val defaultEcon = snapshot.costing.pillowEconomics.firstOrNull()
    val defaultSewRate = snapshot.workers.firstOrNull { it.role == UserRole.SEWING }?.ratePerPiece ?: 10.0
    val defaultFillRate = snapshot.workers.firstOrNull { it.role == UserRole.STORAGE }?.ratePerPiece ?: 8.0

    // Pre-filled from REAL inputted data!
    var cottonBatchKgText by remember { mutableStateOf("2000") }
    var cottonPriceText by remember(snapshot.costing.latestCottonCostPerKg) {
        mutableStateOf(MoneyFormatter.qty(snapshot.costing.latestCottonCostPerKg.takeIf { it > 0 } ?: 100.0).replace(",", ""))
    }
    var kgPerPillowText by remember(defaultEcon?.configuredCottonKgPerUnit) {
        mutableStateOf(MoneyFormatter.qty(defaultEcon?.configuredCottonKgPerUnit ?: 0.5).replace(",", ""))
    }
    var clothPriceKgText by remember(snapshot.costing.whiteCloth.avgCostPerKg) {
        mutableStateOf(MoneyFormatter.qty(snapshot.costing.whiteCloth.avgCostPerKg.takeIf { it > 0 } ?: 220.0).replace(",", ""))
    }
    var coversPerKgText by remember(snapshot.costing.whiteCloth.actualCoversPerKg) {
        mutableStateOf(MoneyFormatter.qty(snapshot.costing.whiteCloth.actualCoversPerKg.takeIf { it > 0 } ?: 8.0).replace(",", ""))
    }
    var sewFeeText by remember(defaultSewRate) { mutableStateOf(MoneyFormatter.qty(defaultSewRate).replace(",", "")) }
    var fillFeeText by remember(defaultFillRate) { mutableStateOf(MoneyFormatter.qty(defaultFillRate).replace(",", "")) }
    var sellPriceText by remember(defaultEcon?.sellingPrice) {
        mutableStateOf(MoneyFormatter.qty(defaultEcon?.sellingPrice?.takeIf { it > 0 } ?: 350.0).replace(",", ""))
    }

    val cottonKg = cottonBatchKgText.toDoubleOrNull() ?: 0.0
    val cottonPrice = cottonPriceText.toDoubleOrNull() ?: 0.0
    val kgPerPillow = (kgPerPillowText.toDoubleOrNull() ?: 0.5).coerceAtLeast(0.05)
    val clothPriceKg = clothPriceKgText.toDoubleOrNull() ?: 0.0
    val coversPerKg = (coversPerKgText.toDoubleOrNull() ?: 8.0).coerceAtLeast(0.1)
    val sewFee = sewFeeText.toDoubleOrNull() ?: 0.0
    val fillFee = fillFeeText.toDoubleOrNull() ?: 0.0
    val sellPrice = sellPriceText.toDoubleOrNull() ?: 0.0

    val pillowsOut = floor(cottonKg / kgPerPillow).toInt()
    val clothKgNeeded = pillowsOut / coversPerKg
    val totalCottonCost = cottonKg * cottonPrice
    val totalClothCost = clothKgNeeded * clothPriceKg
    val totalSewPay = pillowsOut * sewFee
    val totalFillPay = pillowsOut * fillFee
    val totalWorkersPay = totalSewPay + totalFillPay
    val totalInvestment = totalCottonCost + totalClothCost + totalWorkersPay
    val unitCost = if (pillowsOut > 0) totalInvestment / pillowsOut else 0.0
    val totalRevenue = pillowsOut * sellPrice
    val netProfit = totalRevenue - totalInvestment
    val roiPct = if (totalInvestment > 0) (netProfit / totalInvestment) * 100.0 else 0.0
    val breakEvenUnits = if (sellPrice > 0) kotlin.math.ceil(totalInvestment / sellPrice).toInt() else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Calculate, contentDescription = null, tint = BrandColors.TealPrimary)
                    Text("Bulk Batch Profit Simulator", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = BrandColors.TealDark)
                }
                Text(
                    "Pre-filled with your real prices & worker rates. Plan any 2,000–3,000 kg cotton batch before you buy!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
        item {
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("500", "1000", "2000", "3000").forEach { preset ->
                        FilterChip(
                            selected = cottonBatchKgText == preset,
                            onClick = { cottonBatchKgText = preset },
                            label = { Text("$preset kg") }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(cottonBatchKgText, { cottonBatchKgText = it }, "Cotton batch", Modifier.weight(1f), suffix = "kg")
                    NumberInputField(cottonPriceText, { cottonPriceText = it }, "Cotton / kg", Modifier.weight(1f), suffix = cur)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(kgPerPillowText, { kgPerPillowText = it }, "Fixed kg / pillow", Modifier.weight(1f), suffix = "kg")
                    NumberInputField(sellPriceText, { sellPriceText = it }, "Sell price / pc", Modifier.weight(1f), suffix = cur)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(clothPriceKgText, { clothPriceKgText = it }, "Cloth / kg", Modifier.weight(1f), suffix = cur)
                    NumberInputField(coversPerKgText, { coversPerKgText = it }, "Covers / kg", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(sewFeeText, { sewFeeText = it }, "Sew pay / cover", Modifier.weight(1f), suffix = cur)
                    NumberInputField(fillFeeText, { fillFeeText = it }, "Fill pay / pillow", Modifier.weight(1f), suffix = cur)
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Projected batch outcome")
                MetricRow("Total pillows produced", "$pillowsOut pcs", BrandColors.TealPrimary, bold = true)
                MetricRow("Cloth needed (auto)", "${MoneyFormatter.qty(clothKgNeeded)} kg")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow("Cotton cost", MoneyFormatter.birr(totalCottonCost, cur))
                MetricRow("Cloth cost", MoneyFormatter.birr(totalClothCost, cur))
                MetricRow("All worker pay (sew + fill)", MoneyFormatter.birr(totalWorkersPay, cur))
                MetricRow("Total investment", MoneyFormatter.birr(totalInvestment, cur), bold = true)
                MetricRow("Cost per pillow", MoneyFormatter.birr(unitCost, cur))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow("Total sales revenue", MoneyFormatter.birr(totalRevenue, cur))
                MetricRow(
                    "NET PROFIT after workers (${MoneyFormatter.pct(roiPct)} ROI)",
                    MoneyFormatter.birr(netProfit, cur),
                    if (netProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    bold = true
                )
                MetricRow("Break-even pillows to sell", "$breakEvenUnits pcs (of $pillowsOut)")
            }
        }
    }
}

@Composable
private fun MiniClothChip(label: String, sum: ClothTypeSummary, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${MoneyFormatter.qty(sum.remainingKg)} kg", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text("~${MoneyFormatter.qty(sum.remainingMetersEst)} m (~${MoneyFormatter.qty(sum.estimatedMoreCovers)} cov)", style = MaterialTheme.typography.labelMedium, color = BrandColors.TealPrimary)
        }
    }
}
