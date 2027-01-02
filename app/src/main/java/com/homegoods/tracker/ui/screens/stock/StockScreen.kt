package com.homegoods.tracker.ui.screens.stock

import com.homegoods.tracker.ui.components.EditRecordButton
import com.homegoods.tracker.ui.components.ConfirmDeleteButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.ProductEntity
import com.homegoods.tracker.data.local.entity.ProductType
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import java.time.LocalDate

@Composable
fun StockScreen(
    snapshot: BusinessSnapshot,
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String, businessDate: String) -> Unit,
    onDeleteTransfer: (Long) -> Unit,
    onRecordAdjustment: (locationCode: String, productId: Long?, itemDescription: String, qtyChange: Double, reason: String, businessDate: String) -> Unit,
    onUpdateTargets: (product: ProductEntity, shop1Target: Double?, shop2Target: Double?) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val tabs = listOf("Stock", "Transfer", "Adjust", "Refill")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (tabs[selectedTab]) {
            "Stock" -> StockLevelsTab(snapshot, cur)
            "Transfer" -> TransferTab(snapshot, onRecordTransfer, onDeleteTransfer)
            "Adjust" -> AdjustTab(snapshot, onRecordAdjustment)
            "Refill" -> RefillTab(snapshot, onUpdateTargets, onRecordTransfer)
        }
    }
}

@Composable
private fun StockLevelsTab(
    snapshot: BusinessSnapshot,
    cur: String
) {
    val totalVal = snapshot.stockRows.sumOf { it.stockValueAtCost }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                MetricRow("Total inventory value (at cost)", MoneyFormatter.birr(totalVal, cur), BrandColors.TealDark, bold = true)
                Text(
                    "Tracks ${snapshot.settings.storageName}, ${snapshot.settings.shop1Name} (${snapshot.settings.shop1ManagerName}), and ${snapshot.settings.shop2Name}.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
        items(snapshot.stockRows, key = { it.product.id }) { row ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                        val cottonKgPerUnit = row.product.cottonKgPerUnit
                        val recipeInfo = if (row.product.type == ProductType.MADE && cottonKgPerUnit != null) {
                            " • ${MoneyFormatter.qty(cottonKgPerUnit)} kg cotton/pc"
                        } else ""
                        Text(
                            "${row.product.category} • ${row.product.type.name.lowercase().replaceFirstChar { it.uppercase() }}$recipeInfo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (row.isLow) {
                        StatusPill("LOW", BrandColors.AlertRed, BrandColors.AlertRedBg)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StockLocNumber("Storage", row.storageNow, Modifier.weight(1f))
                    StockLocNumber("Shop 1", row.shop1Now, Modifier.weight(1f))
                    StockLocNumber("Shop 2", row.shop2Now, Modifier.weight(1f))
                    StockLocNumber("Total", row.totalNow, Modifier.weight(0.8f), bold = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Unit cost: ${MoneyFormatter.birr(row.costUsed, cur)} • Sell: ${MoneyFormatter.birr(row.product.sellingPrice, cur)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Value: ${MoneyFormatter.birr(row.stockValueAtCost, cur)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun StockLocNumber(label: String, qty: Double, modifier: Modifier = Modifier, bold: Boolean = false) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            MoneyFormatter.qty(qty),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (qty < 0) BrandColors.AlertRed else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TransferTab(
    snapshot: BusinessSnapshot,
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String, businessDate: String) -> Unit,
    onDeleteTransfer: (Long) -> Unit
) {
    var businessDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var linkedProduct by remember(snapshot.products) { mutableStateOf(snapshot.products.firstOrNull()) }
    var itemDesc by remember { mutableStateOf(snapshot.products.firstOrNull()?.name ?: "") }
    var fromLoc by remember { mutableStateOf(LocationCodes.STORAGE) }
    var toLoc by remember { mutableStateOf(LocationCodes.SHOP_1) }
    var qtyText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val availAtFrom = linkedProduct?.let { p ->
        snapshot.stockRows.firstOrNull { it.product.id == p.id }?.stockAt(fromLoc)
    }
    val sameLocation = fromLoc == toLoc
    val notEnough = availAtFrom != null && qty > 0 && qty > availAtFrom

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Move stock", style = MaterialTheme.typography.titleMedium)
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it }
                    )
                }
                FreeTextWithQuickPicks(
                    value = itemDesc,
                    onValueChange = {
                        itemDesc = it
                        if (it.isBlank()) linkedProduct = null
                    },
                    label = "Item moved (describe or pick chip)",
                    placeholder = "e.g. Custom pillows, foam roll...",
                    suggestions = snapshot.products,
                    suggestionLabel = { it.name },
                    isSelected = { linkedProduct?.id == it.id },
                    onPickSuggestion = { p ->
                        linkedProduct = p
                        itemDesc = p.name
                    }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownPickerField(
                        label = if (availAtFrom != null) "From (${MoneyFormatter.qty(availAtFrom)})" else "From",
                        selectedText = snapshot.locationName(fromLoc),
                        items = LocationCodes.STOCK_LOCATIONS,
                        itemLabel = { snapshot.locationName(it) },
                        onSelected = { fromLoc = it },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownPickerField(
                        label = "To",
                        selectedText = snapshot.locationName(toLoc),
                        items = LocationCodes.STOCK_LOCATIONS,
                        itemLabel = { snapshot.locationName(it) },
                        onSelected = { toLoc = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                NumberInputField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = "Quantity to move",
                    supportingText = availAtFrom?.let { "Available at ${snapshot.locationName(fromLoc)}: ${MoneyFormatter.qty(it)}" }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (sameLocation) WarningBanner("FROM and TO locations cannot be the same.", isError = true)
                if (notEnough) WarningBanner("NOT ENOUGH at ${snapshot.locationName(fromLoc)} (only ${MoneyFormatter.qty(availAtFrom ?: 0.0)} left).", isError = true)

                Button(
                    onClick = {
                        onRecordTransfer(linkedProduct?.id, itemDesc, fromLoc, toLoc, qty, note, businessDate)
                        qtyText = ""
                        note = ""
                    },
                    enabled = itemDesc.isNotBlank() && qty > 0 && !sameLocation,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Record Transfer")
                }
            }
        }

        item { SectionHeader("Transfer history (${snapshot.transferChecks.size})") }
        items(snapshot.transferChecks.take(25), key = { it.transfer.id }) { chk ->
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${chk.displayItemName} • ${MoneyFormatter.qty(chk.transfer.qty)} pcs", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${snapshot.locationName(chk.transfer.fromLocationCode)} → ${snapshot.locationName(chk.transfer.toLocationCode)} • ${formatShortDate(chk.transfer.dateEpochMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!chk.isOk) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(chk.status, BrandColors.AlertRed, BrandColors.AlertRedBg)
                        }
                    }
                    EditRecordButton(chk.transfer)
                    ConfirmDeleteButton { onDeleteTransfer(chk.transfer.id) }
                }
            }
        }
    }
}

@Composable
private fun AdjustTab(
    snapshot: BusinessSnapshot,
    onRecordAdjustment: (locationCode: String, productId: Long?, itemDescription: String, qtyChange: Double, reason: String, businessDate: String) -> Unit
) {
    var businessDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedLoc by remember { mutableStateOf(LocationCodes.SHOP_1) }
    var linkedProduct by remember(snapshot.products) { mutableStateOf(snapshot.products.firstOrNull()) }
    var itemDesc by remember { mutableStateOf(snapshot.products.firstOrNull()?.name ?: "") }
    var qtyChangeText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val qtyChange = qtyChangeText.toDoubleOrNull() ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Damaged, lost, or count", style = MaterialTheme.typography.titleMedium)
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it }
                    )
                }
                Text(
                    "Use a minus number (e.g. -2) for damaged/lost items, or a plus number to add found stock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Damaged", "Lost", "Count fix").forEach { quick ->
                        FilterChip(
                            selected = reason.equals(quick, ignoreCase = true),
                            onClick = { reason = quick },
                            label = { Text(quick) }
                        )
                    }
                }
                DropdownPickerField(
                    label = "Location",
                    selectedText = snapshot.locationName(selectedLoc),
                    items = LocationCodes.STOCK_LOCATIONS,
                    itemLabel = { snapshot.locationName(it) },
                    onSelected = { selectedLoc = it }
                )
                FreeTextWithQuickPicks(
                    value = itemDesc,
                    onValueChange = {
                        itemDesc = it
                        if (it.isBlank()) linkedProduct = null
                    },
                    label = "Item (describe or pick chip)",
                    placeholder = "e.g. Torn pillow cover...",
                    suggestions = snapshot.products,
                    suggestionLabel = { it.name },
                    isSelected = { linkedProduct?.id == it.id },
                    onPickSuggestion = { p ->
                        linkedProduct = p
                        itemDesc = p.name
                    }
                )
                NumberInputField(
                    value = qtyChangeText,
                    onValueChange = { qtyChangeText = it },
                    label = "Qty change (+ / -)",
                    placeholder = "-1",
                    allowSigned = true
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    placeholder = { Text("e.g. Damaged seam, stock recount") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onRecordAdjustment(selectedLoc, linkedProduct?.id, itemDesc, qtyChange, reason.ifBlank { "Manual adjustment" }, businessDate)
                        qtyChangeText = ""
                        reason = ""
                    },
                    enabled = itemDesc.isNotBlank() && qtyChange != 0.0,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Adjustment")
                }
            }
        }
        item { SectionHeader("Adjustment log (${snapshot.adjustments.size})") }
        items(snapshot.adjustments.take(25), key = { it.id }) { adj ->
            val label = snapshot.displayItemName(adj.productId, adj.itemDescription)
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$label • ${snapshot.locationName(adj.locationCode)}", style = MaterialTheme.typography.titleMedium)
                        Text("${adj.reason} • ${formatShortDate(adj.dateEpochMillis)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(
                        text = if (adj.qtyChange > 0) "+${MoneyFormatter.qty(adj.qtyChange)}" else MoneyFormatter.qty(adj.qtyChange),
                        textColor = if (adj.qtyChange < 0) BrandColors.AlertRed else BrandColors.ProfitGreen,
                        backgroundColor = if (adj.qtyChange < 0) BrandColors.AlertRedBg else BrandColors.ProfitGreenBg
                    )
                }
            }
        }
    }
}

@Composable
private fun RefillTab(
    snapshot: BusinessSnapshot,
    onUpdateTargets: (ProductEntity, Double?, Double?) -> Unit,
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String, businessDate: String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Set shelf targets for ${snapshot.settings.shop1Name} & ${snapshot.settings.shop2Name} to get 1-tap refill transfers from ${snapshot.settings.storageName}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(snapshot.stockRows, key = { it.product.id }) { row ->
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                        Text("${snapshot.settings.storageName} has ${MoneyFormatter.qty(row.storageNow)} pcs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (row.storageCanCoverRefill.isNotBlank()) {
                        val isShort = row.storageCanCoverRefill.startsWith("SHORT")
                        StatusPill(
                            text = if (isShort) row.storageCanCoverRefill else "Storage OK",
                            textColor = if (isShort) BrandColors.AlertRed else BrandColors.ProfitGreen,
                            backgroundColor = if (isShort) BrandColors.AlertRedBg else BrandColors.ProfitGreenBg
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(snapshot.settings.shop1Name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Now ${MoneyFormatter.qty(row.shop1Now)} / ${row.product.shop1TargetQty?.let { MoneyFormatter.qty(it) } ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                        row.product.shop1TargetQty?.takeIf { it > 0 }?.let { t ->
                            AnimatedUsageBar((row.shop1Now / t).toFloat(), color = BrandColors.Terracotta)
                        }
                        if (row.sendToShop1 > 0) {
                            Text("Send ${MoneyFormatter.qty(row.sendToShop1)}", style = MaterialTheme.typography.labelLarge, color = BrandColors.Terracotta)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(snapshot.settings.shop2Name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Now ${MoneyFormatter.qty(row.shop2Now)} / ${row.product.shop2TargetQty?.let { MoneyFormatter.qty(it) } ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                        row.product.shop2TargetQty?.takeIf { it > 0 }?.let { t ->
                            AnimatedUsageBar((row.shop2Now / t).toFloat(), color = BrandColors.TealPrimary)
                        }
                        if (row.sendToShop2 > 0) {
                            Text("Send ${MoneyFormatter.qty(row.sendToShop2)}", style = MaterialTheme.typography.labelLarge, color = BrandColors.TealPrimary)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { editingProduct = row.product },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Targets") }
                    if (row.sendToShop1 > 0) {
                        FilledTonalButton(
                            onClick = { onRecordTransfer(row.product.id, row.product.name, LocationCodes.STORAGE, LocationCodes.SHOP_1, row.sendToShop1, "Auto refill", LocalDate.now().toString()) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("→ S1 (${MoneyFormatter.qty(row.sendToShop1)})", maxLines = 1) }
                    }
                    if (row.sendToShop2 > 0) {
                        FilledTonalButton(
                            onClick = { onRecordTransfer(row.product.id, row.product.name, LocationCodes.STORAGE, LocationCodes.SHOP_2, row.sendToShop2, "Auto refill", LocalDate.now().toString()) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("→ S2 (${MoneyFormatter.qty(row.sendToShop2)})", maxLines = 1) }
                    }
                }
            }
        }
    }

    editingProduct?.let { prod ->
        var t1 by remember(prod.id) { mutableStateOf(prod.shop1TargetQty?.toInt()?.toString() ?: "") }
        var t2 by remember(prod.id) { mutableStateOf(prod.shop2TargetQty?.toInt()?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text("Targets: ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(t1, { t1 = it }, "${snapshot.settings.shop1Name} target qty")
                    NumberInputField(t2, { t2 = it }, "${snapshot.settings.shop2Name} target qty")
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateTargets(prod, t1.toDoubleOrNull(), t2.toDoubleOrNull())
                    editingProduct = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("Cancel") } }
        )
    }
}
