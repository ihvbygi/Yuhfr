package com.homegoods.tracker.ui.screens.buy

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.Categories
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import kotlin.math.floor

@Composable
fun BuyScreen(
    snapshot: BusinessSnapshot,
    onRecordPurchase: (
        productId: Long?,
        itemDescription: String,
        batchNumber: String,
        saveToCatalog: Boolean,
        category: String,
        qty: Double,
        totalCost: Double,
        receivedAt: String,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit,
    onRecordMaterial: (
        kind: MaterialKind,
        batchNumber: String,
        description: String,
        qty: Double,
        purchaseUnit: String,
        metersPerKg: Double?,
        totalMetersEstimate: Double?,
        totalCost: Double,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit,
    onDeletePurchase: (Long) -> Unit,
    onDeleteMaterial: (Long) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val tabs = listOf("Materials", "Products", "Batches")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }
        when (selectedTab) {
            0 -> BuyMaterialsTab(snapshot, cur, onRecordMaterial)
            1 -> BuyProductsTab(snapshot, cur, onRecordPurchase)
            2 -> BatchesHistoryTab(snapshot, cur, onDeletePurchase, onDeleteMaterial)
        }
    }
}

@Composable
private fun BuyMaterialsTab(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordMaterial: (
        kind: MaterialKind,
        batchNumber: String,
        description: String,
        qty: Double,
        purchaseUnit: String,
        metersPerKg: Double?,
        totalMetersEstimate: Double?,
        totalCost: Double,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit
) {
    val suppliers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.SUPPLIER } }
    var kind by remember { mutableStateOf(MaterialKind.COTTON) }
    val suggestedBatch = remember(kind, snapshot.materials.size) {
        val count = snapshot.materials.count { it.materialKind.normalized == kind }
        BusinessEngine.generateBatchCode(kind.batchPrefix, count)
    }
    var batchNumber by remember(suggestedBatch) { mutableStateOf(suggestedBatch) }
    var description by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var metersPerKgText by remember(kind, snapshot.settings) {
        mutableStateOf(
            if (kind.isCloth) MoneyFormatter.qty(snapshot.settings.metersPerKgFor(kind)).replace(",", "") else ""
        )
    }
    var totalMetersText by remember { mutableStateOf("") }
    var totalCostText by remember { mutableStateOf("") }
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var newSupplierName by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var onCredit by remember { mutableStateOf(false) }
    var paidNowText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val totalCost = totalCostText.toDoubleOrNull() ?: 0.0
    val paidNow = if (!onCredit) totalCost else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalCost)
    val stillOwed = (totalCost - paidNow).coerceAtLeast(0.0)
    val unitCost = if (qty > 0) totalCost / qty else 0.0
    val prevKindBatch = remember(kind, snapshot.costing.materialBatches) {
        snapshot.costing.materialBatchesFor(kind).firstOrNull()
    }
    val deltaPct = if (unitCost > 0 && prevKindBatch != null && prevKindBatch.unitCost > 0) {
        ((unitCost - prevKindBatch.unitCost) / prevKindBatch.unitCost) * 100.0
    } else null

    val mPerKg = metersPerKgText.toDoubleOrNull() ?: snapshot.settings.metersPerKgFor(kind)
    val estTotalMeters = totalMetersText.toDoubleOrNull() ?: (qty * mPerKg)
    val costPerMeter = if (kind.isCloth && estTotalMeters > 0 && totalCost > 0) totalCost / estTotalMeters else 0.0
    val estCovers = if (kind.isCloth && snapshot.settings.defaultMetersPerCover > 0) {
        floor(estTotalMeters / snapshot.settings.defaultMetersPerCover).toInt()
    } else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Material Stock Snapshot
        item {
            SectionCard {
                Text("Materials currently in hand", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniMatCard(
                        "White Abujedi",
                        "${MoneyFormatter.qty(snapshot.costing.whiteCloth.remainingKg)} kg",
                        "~${MoneyFormatter.qty(snapshot.costing.whiteCloth.remainingMetersEst)} m",
                        Modifier.weight(1f)
                    )
                    MiniMatCard(
                        "Color Cherke",
                        "${MoneyFormatter.qty(snapshot.costing.colorCloth.remainingKg)} kg",
                        "~${MoneyFormatter.qty(snapshot.costing.colorCloth.remainingMetersEst)} m",
                        Modifier.weight(1f)
                    )
                    MiniMatCard(
                        "Cotton",
                        "${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg",
                        "Avg ${MoneyFormatter.birr(snapshot.costing.avgCottonPerKg, cur)}",
                        Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionCard {
                Text("Buy raw material batch (kg)", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MaterialKind.activeKinds.forEachIndexed { idx, mk ->
                        SegmentedButton(
                            selected = kind == mk,
                            onClick = { kind = mk },
                            shape = SegmentedButtonDefaults.itemShape(idx, MaterialKind.activeKinds.size)
                        ) {
                            Text(
                                when (mk) {
                                    MaterialKind.CLOTH_WHITE -> "White"
                                    MaterialKind.CLOTH_COLOR -> "Color"
                                    else -> "Cotton"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    "Selected: ${kind.displayName} (bought in kg)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = batchNumber,
                        onValueChange = { batchNumber = it },
                        label = { Text("Batch #") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        placeholder = {
                            Text(
                                when (kind) {
                                    MaterialKind.CLOTH_WHITE -> "Abujedi roll..."
                                    MaterialKind.CLOTH_COLOR -> "Striped cherke..."
                                    else -> "Grade A cotton..."
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f)
                    )
                }

                // Quick bulk kilo pills!
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = if (kind == MaterialKind.COTTON) listOf("50", "500", "1000", "2000", "3000") else listOf("10", "20", "25", "50", "100")
                    presets.forEach { preset ->
                        FilterChip(
                            selected = qtyText == preset,
                            onClick = { qtyText = preset },
                            label = { Text("$preset kg") },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(qtyText, { qtyText = it }, "Qty (kg)", Modifier.weight(1f), suffix = "kg")
                    NumberInputField(totalCostText, { totalCostText = it }, "Total batch cost", Modifier.weight(1.2f), suffix = cur)
                }

                if (kind.isCloth) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumberInputField(
                            value = metersPerKgText,
                            onValueChange = { metersPerKgText = it },
                            label = "Meters / kg",
                            modifier = Modifier.weight(1f),
                            suffix = "m"
                        )
                        NumberInputField(
                            value = totalMetersText,
                            onValueChange = { totalMetersText = it },
                            label = "Exact total m",
                            placeholder = MoneyFormatter.qty(qty * mPerKg),
                            modifier = Modifier.weight(1f),
                            suffix = "m"
                        )
                    }
                }

                // Advanced live batch math preview!
                if (qty > 0 && totalCost > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Cost per kg: ${MoneyFormatter.birr(unitCost, cur)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BrandColors.TealDark
                                )
                                PriceDeltaPill(deltaPct)
                            }
                            if (kind.isCloth) {
                                MetricRow("Estimated roll length", "~${MoneyFormatter.qty(estTotalMeters)} m (${MoneyFormatter.birr(costPerMeter, cur)}/m)")
                                MetricRow("Estimated pillow covers", "~$estCovers covers (@ ${MoneyFormatter.qty(snapshot.settings.defaultMetersPerCover)} m/cover)")
                            } else {
                                // Show exact pillow yield & profit projection for EVERY configured pillow type!
                                snapshot.costing.pillowEconomics.forEach { econ ->
                                    val pillowsFromBatch = if (econ.configuredCottonKgPerUnit > 0) floor(qty / econ.configuredCottonKgPerUnit).toInt() else 0
                                    val cottonCostPerPc = econ.configuredCottonKgPerUnit * unitCost
                                    val totalEstCostPerPc = econ.costPerCover + cottonCostPerPc + econ.makingFeePerPillow
                                    val estProfitBatch = pillowsFromBatch * (econ.sellingPrice - totalEstCostPerPc)
                                    Text(
                                        "${econ.product.name} (${MoneyFormatter.qty(econ.configuredCottonKgPerUnit)} kg): ~$pillowsFromBatch pcs • Est. profit ${MoneyFormatter.birr(estProfitBatch, cur)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (estProfitBatch >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Payment method", style = MaterialTheme.typography.labelLarge)
                PaymentMethodChipRow(selected = paymentMethod, onSelect = { paymentMethod = it })

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(!onCredit, { onCredit = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Paid in Full") }
                    SegmentedButton(onCredit, { onCredit = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Supplier Credit") }
                }
                if (suppliers.isNotEmpty()) {
                    DropdownPickerField(
                        label = "Supplier",
                        selectedText = if (newSupplierName.isNotBlank()) "New: $newSupplierName" else (selectedSupplier?.name ?: "Optional"),
                        items = suppliers,
                        itemLabel = { it.name },
                        onSelected = {
                            selectedSupplier = it
                            newSupplierName = ""
                        }
                    )
                }
                OutlinedTextField(
                    value = newSupplierName,
                    onValueChange = { newSupplierName = it },
                    label = { Text("Or new supplier name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (onCredit) {
                    NumberInputField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Still owed to supplier: ${MoneyFormatter.birr(stillOwed, cur)}"
                    )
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
                        onRecordMaterial(
                            kind,
                            batchNumber,
                            description,
                            qty,
                            "kg",
                            if (kind.isCloth) metersPerKgText.toDoubleOrNull() else null,
                            if (kind.isCloth) totalMetersText.toDoubleOrNull() else null,
                            totalCost,
                            if (newSupplierName.isBlank()) selectedSupplier?.id else null,
                            newSupplierName.takeIf { it.isNotBlank() },
                            paymentMethod,
                            paidNow,
                            note
                        )
                        description = ""
                        qtyText = ""
                        totalMetersText = ""
                        totalCostText = ""
                        paidNowText = ""
                        newSupplierName = ""
                        note = ""
                    },
                    enabled = qty > 0 && totalCost > 0,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save ${kind.shortName} Batch")
                }
            }
        }
    }
}

@Composable
private fun BuyProductsTab(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordPurchase: (
        productId: Long?,
        itemDescription: String,
        batchNumber: String,
        saveToCatalog: Boolean,
        category: String,
        qty: Double,
        totalCost: Double,
        receivedAt: String,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit
) {
    val boughtProducts = remember(snapshot.products) {
        snapshot.products.filter { it.type == ProductType.BOUGHT }.ifEmpty { snapshot.products }
    }
    val suppliers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.SUPPLIER } }

    var linkedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var itemDesc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Mattress") }
    var saveToCatalog by remember { mutableStateOf(false) }
    val suggestedBatch = remember(snapshot.purchases.size) {
        BusinessEngine.generateBatchCode("PRD", snapshot.purchases.size)
    }
    var batchNumber by remember(suggestedBatch) { mutableStateOf(suggestedBatch) }
    var qtyText by remember { mutableStateOf("") }
    var totalCostText by remember { mutableStateOf("") }
    var receivedAt by remember { mutableStateOf(LocationCodes.STORAGE) }
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var newSupplierName by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidNowText by remember { mutableStateOf("") }
    var onCredit by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val totalCost = totalCostText.toDoubleOrNull() ?: 0.0
    val paidNow = if (!onCredit) totalCost else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalCost)
    val stillOwed = (totalCost - paidNow).coerceAtLeast(0.0)
    val unitCost = if (qty > 0) totalCost / qty else 0.0

    val prevBatch = remember(linkedProduct, itemDesc, snapshot.costing.productPurchaseBatches) {
        snapshot.costing.productPurchaseBatches.firstOrNull {
            (linkedProduct != null && it.purchase.productId == linkedProduct!!.id) ||
                (itemDesc.isNotBlank() && it.displayItemName.equals(itemDesc.trim(), ignoreCase = true))
        }
    }
    val deltaPct = if (unitCost > 0 && prevBatch != null && prevBatch.unitCost > 0) {
        ((unitCost - prevBatch.unitCost) / prevBatch.unitCost) * 100.0
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text("Buy products to resell", style = MaterialTheme.typography.titleMedium)

                FreeTextWithQuickPicks(
                    value = itemDesc,
                    onValueChange = {
                        itemDesc = it
                        if (it.isBlank()) linkedProduct = null
                    },
                    label = "Describe good bought (or pick chip)",
                    placeholder = "e.g. Ortho mattress 150x200, Floral blanket...",
                    suggestions = boughtProducts,
                    suggestionLabel = { it.name },
                    isSelected = { linkedProduct?.id == it.id },
                    onPickSuggestion = { p ->
                        linkedProduct = p
                        itemDesc = p.name
                        category = p.category
                    }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = batchNumber,
                        onValueChange = { batchNumber = it },
                        label = { Text("Batch #") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownPickerField(
                        label = "Category",
                        selectedText = category,
                        items = Categories.PRODUCT_CATEGORIES,
                        itemLabel = { it },
                        onSelected = { category = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (linkedProduct == null && itemDesc.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveToCatalog, onCheckedChange = { saveToCatalog = it })
                        Text("Save to product catalog for quick reuse", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(qtyText, { qtyText = it }, "Qty", Modifier.weight(1f))
                    NumberInputField(totalCostText, { totalCostText = it }, "Total cost", Modifier.weight(1.2f), suffix = cur)
                }

                if (qty > 0 && totalCost > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Cost per item: ${MoneyFormatter.birr(unitCost, cur)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BrandColors.TealDark
                                )
                                PriceDeltaPill(deltaPct)
                            }
                            Text(
                                "Suggested sell price (30% margin): ${MoneyFormatter.birr(unitCost / 0.70, cur)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                DropdownPickerField(
                    label = "Received at",
                    selectedText = snapshot.locationName(receivedAt),
                    items = LocationCodes.STOCK_LOCATIONS,
                    itemLabel = { snapshot.locationName(it) },
                    onSelected = { receivedAt = it }
                )

                Text("Payment method", style = MaterialTheme.typography.labelLarge)
                PaymentMethodChipRow(selected = paymentMethod, onSelect = { paymentMethod = it })

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(!onCredit, { onCredit = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Paid in Full") }
                    SegmentedButton(onCredit, { onCredit = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Supplier Credit") }
                }
                if (suppliers.isNotEmpty()) {
                    DropdownPickerField(
                        label = "Supplier",
                        selectedText = if (newSupplierName.isNotBlank()) "New: $newSupplierName" else (selectedSupplier?.name ?: "Optional"),
                        items = suppliers,
                        itemLabel = { it.name },
                        onSelected = {
                            selectedSupplier = it
                            newSupplierName = ""
                        }
                    )
                }
                OutlinedTextField(
                    value = newSupplierName,
                    onValueChange = { newSupplierName = it },
                    label = { Text("Or new supplier name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (onCredit) {
                    NumberInputField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Still owed to supplier: ${MoneyFormatter.birr(stillOwed, cur)}"
                    )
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
                        onRecordPurchase(
                            linkedProduct?.id,
                            itemDesc,
                            batchNumber,
                            linkedProduct == null && saveToCatalog,
                            category,
                            qty,
                            totalCost,
                            receivedAt,
                            if (newSupplierName.isBlank()) selectedSupplier?.id else null,
                            newSupplierName.takeIf { it.isNotBlank() },
                            paymentMethod,
                            paidNow,
                            note
                        )
                        linkedProduct = null
                        itemDesc = ""
                        qtyText = ""
                        totalCostText = ""
                        paidNowText = ""
                        newSupplierName = ""
                        note = ""
                    },
                    enabled = itemDesc.isNotBlank() && qty > 0 && totalCost > 0,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Product Batch")
                }
            }
        }
    }
}

@Composable
private fun BatchesHistoryTab(
    snapshot: BusinessSnapshot,
    cur: String,
    onDeletePurchase: (Long) -> Unit,
    onDeleteMaterial: (Long) -> Unit
) {
    var matFilter by remember { mutableStateOf<MaterialKind?>(null) }
    val filteredMatBatches = remember(matFilter, snapshot.costing.materialBatches) {
        if (matFilter == null) snapshot.costing.materialBatches
        else snapshot.costing.materialBatches.filter { it.kind == matFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Material batches (${filteredMatBatches.size})")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = matFilter == null, onClick = { matFilter = null }, label = { Text("All") })
                MaterialKind.activeKinds.forEach { mk ->
                    FilterChip(
                        selected = matFilter == mk,
                        onClick = { matFilter = mk },
                        label = { Text(mk.shortName) }
                    )
                }
            }
        }
        if (filteredMatBatches.isEmpty()) {
            item { EmptyHint("No material batches", "Recorded cloth & cotton batches with live profit math will appear here.") }
        } else {
            items(filteredMatBatches, key = { "m_${it.purchase.id}" }) { b ->
                val owed = (b.purchase.totalCost - b.purchase.paidNow).coerceAtLeast(0.0)
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(b.displayBatchCode, BrandColors.TealDark, BrandColors.TealContainer)
                                PriceDeltaPill(b.priceChangePercent)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${b.kind.shortName} • ${MoneyFormatter.qty(b.qtyBought)} ${b.purchaseUnit}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (b.purchase.description.isNotBlank()) {
                                Text(b.purchase.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${MoneyFormatter.birr(b.unitCost, cur)}/${b.purchaseUnit} • ${formatShortDate(b.purchase.dateEpochMillis)} • ${b.purchase.paymentMethod.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(MoneyFormatter.birr(b.purchase.totalCost, cur), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            IconButton(onClick = { onDeleteMaterial(b.purchase.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                            }
                        }
                    }
                    AnimatedUsageBar(
                        fraction = b.usedFraction.toFloat(),
                        color = when {
                            b.isOverdrawn -> BrandColors.AlertRed
                            b.isExhausted -> BrandColors.ProfitGreen
                            else -> BrandColors.TealPrimary
                        }
                    )
                    MetricRow(
                        "Used / Remaining",
                        "${MoneyFormatter.qty(b.usedQty)} / ${MoneyFormatter.qty(b.remainingQty)} ${b.purchaseUnit}",
                        if (b.isOverdrawn) BrandColors.AlertRed else MaterialTheme.colorScheme.onSurface
                    )
                    if (b.kind.isCloth) {
                        MetricRow(
                            "Meters (~${MoneyFormatter.qty(b.totalMetersEst)} m total)",
                            "${MoneyFormatter.qty(b.usedMeters)} m sewn → ${MoneyFormatter.qty(b.coversProduced)} covers"
                        )
                    } else {
                        MetricRow(
                            "Cotton output",
                            "${MoneyFormatter.qty(b.pillowsProduced)} pillows made"
                        )
                        if (kotlin.math.abs(b.cottonVarianceKg) > 0.05) {
                            MetricRow(
                                "Variance vs fixed recipe",
                                "${if (b.cottonVarianceKg > 0) "+" else ""}${MoneyFormatter.qty(b.cottonVarianceKg)} kg",
                                if (b.cottonVarianceKg > 0) BrandColors.AlertRed else BrandColors.ProfitGreen
                            )
                        }
                    }
                    if (b.laborFeesAttributed > 0 || b.revenueAttributed > 0) {
                        MetricRow("Worker piece pay", MoneyFormatter.birr(b.laborFeesAttributed, cur))
                        MetricRow(
                            "Batch profit after workers (${MoneyFormatter.pct(b.roiPercent)} ROI)",
                            MoneyFormatter.birr(b.profitAfterWorkers, cur),
                            if (b.profitAfterWorkers >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                            bold = true
                        )
                    }
                    if (owed > 0) {
                        Text("Supplier credit left: ${MoneyFormatter.birr(owed, cur)}", style = MaterialTheme.typography.labelMedium, color = BrandColors.AlertRed)
                    }
                }
            }
        }

        item { SectionHeader("Product purchase batches (${snapshot.costing.productPurchaseBatches.size})") }
        if (snapshot.costing.productPurchaseBatches.isEmpty()) {
            item { EmptyHint("No product batches", "Bought mattresses, bed covers, and custom resale goods appear here with price trends.") }
        } else {
            items(snapshot.costing.productPurchaseBatches, key = { "p_${it.purchase.id}" }) { pb ->
                val owed = (pb.purchase.totalCost - pb.purchase.paidNow).coerceAtLeast(0.0)
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(pb.displayBatchCode, BrandColors.Terracotta, BrandColors.TerracottaContainer)
                                StatusPill(pb.categoryLabel, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                                PriceDeltaPill(pb.priceChangePercent)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${pb.displayItemName} × ${MoneyFormatter.qty(pb.qtyBought)}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${MoneyFormatter.birr(pb.unitCost, cur)}/pc • Left: ${MoneyFormatter.qty(pb.remainingQty)} • ${snapshot.locationName(pb.purchase.receivedAtLocationCode)} • ${formatShortDate(pb.purchase.dateEpochMillis)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pb.soldQtyAttributed > 0) {
                                Text(
                                    "Profit: ${MoneyFormatter.birr(pb.profitAttributed, cur)} (${MoneyFormatter.pct(pb.marginPercent)} margin)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pb.profitAttributed >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                                )
                            }
                            if (owed > 0) {
                                Text("Still owed: ${MoneyFormatter.birr(owed, cur)}", style = MaterialTheme.typography.labelMedium, color = BrandColors.AlertRed)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(MoneyFormatter.birr(pb.purchase.totalCost, cur), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            IconButton(onClick = { onDeletePurchase(pb.purchase.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMatCard(label: String, main: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(main, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelMedium, color = BrandColors.TealPrimary, maxLines = 1)
        }
    }
}
