package com.homegoods.tracker.ui.screens.stock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.ProductEntity
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.data.local.entity.WorkerEntity
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors

@Composable
fun StockScreen(
    snapshot: BusinessSnapshot,
    currentUser: WorkerEntity,
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String) -> Unit,
    onDeleteTransfer: (Long) -> Unit,
    onRecordAdjustment: (locationCode: String, productId: Long?, itemDescription: String, qtyChange: Double, reason: String) -> Unit,
    onUpdateTargets: (product: ProductEntity, shop1Target: Double?, shop2Target: Double?) -> Unit
) {
    val isOwner = currentUser.role == UserRole.OWNER
    val canEditStock = currentUser.role == UserRole.OWNER || currentUser.role == UserRole.STORAGE
    val cur = snapshot.settings.currencySymbol

    val tabs = if (canEditStock) listOf("Stock", "Transfer", "Adjust", "Refill") else listOf("Stock", "Refill")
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
            "Stock" -> StockLevelsTab(snapshot, isOwner, cur)
            "Transfer" -> TransferTab(snapshot, onRecordTransfer, onDeleteTransfer)
            "Adjust" -> AdjustTab(snapshot, onRecordAdjustment)
            "Refill" -> RefillTab(snapshot, canEditStock, onUpdateTargets, onRecordTransfer)
        }
    }
}

@Composable
private fun StockLevelsTab(
    snapshot: BusinessSnapshot,
    isOwner: Boolean,
    cur: String
) {
    var search by remember { mutableStateOf("") }
    var onlyLow by remember { mutableStateOf(false) }

    val filtered = remember(snapshot.stockRows, search, onlyLow) {
        snapshot.stockRows.filter { row ->
            val matchQ = search.isBlank() ||
                row.product.name.contains(search, ignoreCase = true) ||
                row.product.category.contains(search, ignoreCase = true) ||
                row.product.description.contains(search, ignoreCase = true)
            val matchLow = !onlyLow || row.isLow
            matchQ && matchLow
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchBarField(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Filter stock by product or category..."
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = onlyLow,
                        onClick = { onlyLow = !onlyLow },
                        label = { Text("Low stock only (${snapshot.stockRows.count { it.isLow }})") },
                        shape = RoundedCornerShape(50)
                    )
                    Text("${filtered.size} items", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(snapshot.settings.storageName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text(snapshot.settings.shop1Name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text(snapshot.settings.shop2Name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("Total", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        items(filtered, key = { it.product.id }) { row ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${row.product.category} • ${row.product.type.name.lowercase().replaceFirstChar { it.uppercase() }}" +
                                if (row.product.description.isNotBlank()) " • ${row.product.description}" else "",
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
                    StockLocNumber(snapshot.settings.storageName, row.storageNow, Modifier.weight(1f))
                    StockLocNumber(snapshot.settings.shop1Name, row.shop1Now, Modifier.weight(1f))
                    StockLocNumber(snapshot.settings.shop2Name, row.shop2Now, Modifier.weight(1f))
                    StockLocNumber("Total", row.totalNow, Modifier.weight(0.8f), bold = true)
                }
                if (isOwner) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Unit cost: ${MoneyFormatter.birr(row.costUsed, cur)}",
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
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String) -> Unit,
    onDeleteTransfer: (Long) -> Unit
) {
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(snapshot.products.firstOrNull()) }
    var itemDescription by remember { mutableStateOf("") }
    var fromLoc by remember { mutableStateOf(LocationCodes.STORAGE) }
    var toLoc by remember { mutableStateOf(LocationCodes.SHOP_1) }
    var qtyText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val availAtFrom = selectedProduct?.let { p ->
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
                Text("Move stock between locations", style = MaterialTheme.typography.titleMedium)
                GoodsDescriptorBox(
                    products = snapshot.products,
                    selectedProduct = selectedProduct,
                    descriptionText = itemDescription,
                    onSelectProduct = { selectedProduct = it },
                    onDescriptionChange = { itemDescription = it },
                    descriptionLabel = "Item / custom goods description",
                    stockHintForProduct = { p ->
                        val av = snapshot.stockRows.firstOrNull { it.product.id == p.id }?.stockAt(fromLoc) ?: 0.0
                        MoneyFormatter.qty(av)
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

                val valid = (selectedProduct != null || itemDescription.isNotBlank()) && qty > 0 && !sameLocation
                Button(
                    onClick = {
                        onRecordTransfer(selectedProduct?.id, itemDescription, fromLoc, toLoc, qty, note)
                        qtyText = ""
                        itemDescription = ""
                        note = ""
                    },
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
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
                    IconButton(onClick = { onDeleteTransfer(chk.transfer.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustTab(
    snapshot: BusinessSnapshot,
    onRecordAdjustment: (locationCode: String, productId: Long?, itemDescription: String, qtyChange: Double, reason: String) -> Unit
) {
    var selectedLoc by remember { mutableStateOf(LocationCodes.SHOP_1) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(snapshot.products.firstOrNull()) }
    var itemDescription by remember { mutableStateOf("") }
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
                Text("Damaged, lost, or count fix", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Use a minus number (e.g. -2) for damaged/lost items, or a plus number to add found stock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DropdownPickerField(
                    label = "Location",
                    selectedText = snapshot.locationName(selectedLoc),
                    items = LocationCodes.STOCK_LOCATIONS,
                    itemLabel = { snapshot.locationName(it) },
                    onSelected = { selectedLoc = it }
                )
                GoodsDescriptorBox(
                    products = snapshot.products,
                    selectedProduct = selectedProduct,
                    descriptionText = itemDescription,
                    onSelectProduct = { selectedProduct = it },
                    onDescriptionChange = { itemDescription = it },
                    descriptionLabel = "Item / custom goods description"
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
                    placeholder = { Text("e.g. Damaged cover, stock recount") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onRecordAdjustment(selectedLoc, selectedProduct?.id, itemDescription, qtyChange, reason.ifBlank { "Manual adjustment" })
                        qtyChangeText = ""
                        itemDescription = ""
                        reason = ""
                    },
                    enabled = (selectedProduct != null || itemDescription.isNotBlank()) && qtyChange != 0.0,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Adjustment")
                }
            }
        }
        item { SectionHeader("Adjustment log (${snapshot.adjustments.size})") }
        items(snapshot.adjustments.take(25), key = { it.id }) { adj ->
            val itemName = snapshot.displayItemName(adj.productId, adj.itemDescription)
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$itemName • ${snapshot.locationName(adj.locationCode)}", style = MaterialTheme.typography.titleMedium)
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
    canEdit: Boolean,
    onUpdateTargets: (ProductEntity, Double?, Double?) -> Unit,
    onRecordTransfer: (productId: Long?, itemDescription: String, fromCode: String, toCode: String, qty: Double, note: String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Set target shelf quantities for each shop to get automatic refill plans from ${snapshot.settings.storageName}.",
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.settings.shop1Name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Now ${MoneyFormatter.qty(row.shop1Now)} / Target ${row.product.shop1TargetQty?.let { MoneyFormatter.qty(it) } ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                        if (row.sendToShop1 > 0) {
                            Text("Send ${MoneyFormatter.qty(row.sendToShop1)}", style = MaterialTheme.typography.labelLarge, color = BrandColors.Terracotta)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.settings.shop2Name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Now ${MoneyFormatter.qty(row.shop2Now)} / Target ${row.product.shop2TargetQty?.let { MoneyFormatter.qty(it) } ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                        if (row.sendToShop2 > 0) {
                            Text("Send ${MoneyFormatter.qty(row.sendToShop2)}", style = MaterialTheme.typography.labelLarge, color = BrandColors.Terracotta)
                        }
                    }
                }
                if (canEdit) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editingProduct = row.product },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Targets") }
                        if (row.sendToShop1 > 0) {
                            FilledTonalButton(
                                onClick = { onRecordTransfer(row.product.id, "", LocationCodes.STORAGE, LocationCodes.SHOP_1, row.sendToShop1, "Auto refill") },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("→ Shop 1 (${MoneyFormatter.qty(row.sendToShop1)})") }
                        }
                        if (row.sendToShop2 > 0) {
                            FilledTonalButton(
                                onClick = { onRecordTransfer(row.product.id, "", LocationCodes.STORAGE, LocationCodes.SHOP_2, row.sendToShop2, "Auto refill") },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("→ Shop 2 (${MoneyFormatter.qty(row.sendToShop2)})") }
                        }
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
