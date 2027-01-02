package com.homegoods.tracker.ui.screens.sell

import androidx.compose.foundation.background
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
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.repository.SaleDraftLine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.Categories
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import java.time.LocalDate

@Composable
fun SellScreen(
    snapshot: BusinessSnapshot,
    currentUser: WorkerEntity,
    onRecordSaleBatch: (
        locationCode: String,
        lines: List<SaleDraftLine>,
        customerId: Long?,
        newCustomerName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit,
    onShowReceipt: (SaleEntity) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onRecordClosing: (locationCode: String, expectedCash: Double, digitalReceived: Double, countedCash: Double, note: String) -> Unit
) {
    val isOwner = currentUser.role == UserRole.OWNER
    val lockedLocation = if (currentUser.role == UserRole.SHOP) currentUser.assignedLocation ?: LocationCodes.SHOP_1 else null
    val cur = snapshot.settings.currencySymbol

    var selectedLoc by remember(lockedLocation) { mutableStateOf(lockedLocation ?: LocationCodes.SHOP_1) }

    // Line item editor state: defaults to Custom / Free-text OR quick-pick catalog item
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var itemDescription by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("Other") }
    var saveToCatalog by remember { mutableStateOf(false) }
    var customUnitCostText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }

    // Cart for multi-item receipts
    val cart = remember { mutableStateListOf<SaleDraftLine>() }

    // Payment & customer state
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var isCredit by remember { mutableStateOf(false) }
    val customers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.CUSTOMER } }
    var selectedCustomer by remember(customers) { mutableStateOf(customers.firstOrNull()) }
    var useNewCustomer by remember { mutableStateOf(false) }
    var newCustomerName by remember { mutableStateOf("") }
    var paidNowText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var showClosingDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val unitPrice = priceText.toDoubleOrNull() ?: (selectedProduct?.sellingPrice ?: 0.0)
    val lineDiscount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, qty * unitPrice)
    val draftValid = qty > 0 && unitPrice >= 0 && (selectedProduct != null || itemDescription.isNotBlank()) &&
        (selectedProduct != null || priceText.toDoubleOrNull() != null)

    val draftLine: SaleDraftLine? = if (draftValid) {
        SaleDraftLine(
            existingProductId = selectedProduct?.id,
            itemDescription = itemDescription.ifBlank { selectedProduct?.name ?: "" },
            category = selectedProduct?.category ?: customCategory,
            saveToCatalog = selectedProduct == null && saveToCatalog,
            qty = qty,
            unitPrice = unitPrice,
            unitCostOverride = if (selectedProduct == null) customUnitCostText.toDoubleOrNull() else null,
            lineDiscount = lineDiscount
        )
    } else null

    val effectiveLines = if (cart.isNotEmpty()) {
        if (draftLine != null && (itemDescription.isNotBlank() || selectedProduct != null)) cart + draftLine else cart.toList()
    } else {
        listOfNotNull(draftLine)
    }

    val grandSubtotal = effectiveLines.sumOf { it.qty * it.unitPrice }
    val grandDiscount = effectiveLines.sumOf { it.lineDiscount }
    val grandTotal = (grandSubtotal - grandDiscount).coerceAtLeast(0.0)
    val paidNow = if (!isCredit) grandTotal else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
    val stillOwed = (grandTotal - paidNow).coerceAtLeast(0.0)

    val stockAtSelectedLoc = selectedProduct?.let { prod ->
        snapshot.stockRows.firstOrNull { it.product.id == prod.id }?.stockAt(selectedLoc)
    }
    val notEnoughStock = stockAtSelectedLoc != null && qty > 0 && qty > stockAtSelectedLoc

    val visibleSales = remember(snapshot.saleChecks, lockedLocation, searchQuery) {
        snapshot.saleChecks.filter { chk ->
            val locOk = lockedLocation == null || chk.sale.locationCode == lockedLocation
            val q = searchQuery.trim()
            val matchQ = q.isBlank() ||
                chk.displayItemName.contains(q, ignoreCase = true) ||
                chk.sale.receiptNumber.contains(q, ignoreCase = true) ||
                (chk.sale.customerId?.let { snapshot.partyById(it)?.name?.contains(q, ignoreCase = true) } == true)
            locOk && matchQ
        }
    }

    fun resetCurrentLine() {
        selectedProduct = null
        itemDescription = ""
        saveToCatalog = false
        customUnitCostText = ""
        qtyText = "1"
        priceText = ""
        discountText = ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Point of Sale", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${snapshot.locationName(selectedLoc)} • Describe any item or pick from stock",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showClosingDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Close Cash")
                }
            }
        }

        // Sale Builder Card
        item {
            SectionCard {
                if (isOwner) {
                    DropdownPickerField(
                        label = "Sold at",
                        selectedText = snapshot.locationName(selectedLoc),
                        items = LocationCodes.STOCK_LOCATIONS,
                        itemLabel = { snapshot.locationName(it) },
                        onSelected = { selectedLoc = it }
                    )
                }

                Text("1. Item description (free text or quick-pick)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                GoodsDescriptorBox(
                    products = snapshot.products,
                    selectedProduct = selectedProduct,
                    descriptionText = itemDescription,
                    onSelectProduct = { prod ->
                        selectedProduct = prod
                        if (prod != null) {
                            priceText = MoneyFormatter.qty(prod.sellingPrice).replace(",", "")
                            saveToCatalog = false
                        } else {
                            priceText = ""
                        }
                    },
                    onDescriptionChange = { itemDescription = it },
                    stockHintForProduct = { prod ->
                        val avail = snapshot.stockRows.firstOrNull { it.product.id == prod.id }?.stockAt(selectedLoc) ?: 0.0
                        MoneyFormatter.qty(avail)
                    }
                )

                // Extra options for custom free-text items
                if (selectedProduct == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DropdownPickerField(
                            label = "Category",
                            selectedText = customCategory,
                            items = Categories.PRODUCT_CATEGORIES,
                            itemLabel = { it },
                            onSelected = { customCategory = it },
                            modifier = Modifier.weight(1f)
                        )
                        if (isOwner) {
                            NumberInputField(
                                value = customUnitCostText,
                                onValueChange = { customUnitCostText = it },
                                label = "Unit cost (opt)",
                                placeholder = "0",
                                suffix = cur,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Save this item to Products list for next time",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(checked = saveToCatalog, onCheckedChange = { saveToCatalog = it })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = "Qty",
                        modifier = Modifier.weight(0.8f)
                    )
                    NumberInputField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = "Unit price",
                        placeholder = selectedProduct?.let { MoneyFormatter.qty(it.sellingPrice) } ?: "0",
                        suffix = cur,
                        modifier = Modifier.weight(1.1f)
                    )
                    NumberInputField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = "Discount",
                        placeholder = "0",
                        suffix = cur,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (notEnoughStock) {
                    WarningBanner(
                        text = "Only ${MoneyFormatter.qty(stockAtSelectedLoc ?: 0.0)} left at ${snapshot.locationName(selectedLoc)}. Saving will make stock negative.",
                        isError = false
                    )
                }

                // Multi-item cart add button
                OutlinedButton(
                    onClick = {
                        draftLine?.let {
                            cart.add(it)
                            resetCurrentLine()
                        }
                    },
                    enabled = draftValid,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Item to Basket (for multi-item receipt)")
                }

                if (cart.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Basket (${cart.size} items)", style = MaterialTheme.typography.labelLarge)
                        cart.forEachIndexed { idx, line ->
                            val net = (line.qty * line.unitPrice - line.lineDiscount).coerceAtLeast(0.0)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.itemDescription, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                    Text(
                                        "${MoneyFormatter.qty(line.qty)} x ${MoneyFormatter.birr(line.unitPrice, cur)}" +
                                            if (line.lineDiscount > 0) " (-${MoneyFormatter.birr(line.lineDiscount, cur)})" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(MoneyFormatter.birr(net, cur), style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { cart.removeAt(idx) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Text("2. Payment & customer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                PaymentMethodSelector(selected = paymentMethod, onSelected = { paymentMethod = it })

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isCredit,
                        onClick = { isCredit = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Paid in Full") }
                    SegmentedButton(
                        selected = isCredit,
                        onClick = { isCredit = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Credit / Part Pay") }
                }

                if (isCredit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (useNewCustomer) "Type new customer name" else "Select customer",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(onClick = { useNewCustomer = !useNewCustomer }) {
                            Text(if (useNewCustomer) "Pick existing" else "+ New customer")
                        }
                    }
                    if (useNewCustomer || customers.isEmpty()) {
                        OutlinedTextField(
                            value = newCustomerName,
                            onValueChange = { newCustomerName = it },
                            label = { Text("Customer name") },
                            placeholder = { Text("e.g. Dawit Bekele") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        DropdownPickerField(
                            label = "Customer",
                            selectedText = selectedCustomer?.name ?: "Pick customer",
                            items = customers,
                            itemLabel = { c ->
                                val owed = snapshot.debtRows.firstOrNull { it.party.id == c.id }?.theyOweMe ?: 0.0
                                if (owed > 0) "${c.name} (owes ${MoneyFormatter.birr(owed, cur)})" else c.name
                            },
                            onSelected = { selectedCustomer = it }
                        )
                    }
                    NumberInputField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now via ${paymentMethod.displayName}",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Remaining owed: ${MoneyFormatter.birr(stillOwed, cur)}"
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Order note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                if (grandDiscount > 0) {
                    MetricRow("Subtotal", MoneyFormatter.birr(grandSubtotal, cur))
                    MetricRow("Discount", "-${MoneyFormatter.birr(grandDiscount, cur)}", BrandColors.Terracotta)
                }
                MetricRow("TOTAL (${effectiveLines.size} item${if (effectiveLines.size == 1) "" else "s"})", MoneyFormatter.birr(grandTotal, cur), BrandColors.TealPrimary, bold = true)
                if (isCredit) {
                    MetricRow("Paid now (${paymentMethod.displayName})", MoneyFormatter.birr(paidNow, cur), BrandColors.ProfitGreen)
                    MetricRow("Still owed", MoneyFormatter.birr(stillOwed, cur), BrandColors.AlertRed, bold = true)
                }

                val hasCustomerIfCredit = !isCredit || ((!useNewCustomer && customers.isNotEmpty() && selectedCustomer != null) || newCustomerName.isNotBlank())
                Button(
                    onClick = {
                        onRecordSaleBatch(
                            selectedLoc,
                            effectiveLines,
                            if (isCredit && !useNewCustomer) selectedCustomer?.id else null,
                            if (isCredit && (useNewCustomer || customers.isEmpty())) newCustomerName else null,
                            paymentMethod,
                            if (isCredit) paidNow else grandTotal,
                            note
                        )
                        cart.clear()
                        resetCurrentLine()
                        paidNowText = ""
                        newCustomerName = ""
                        note = ""
                    },
                    enabled = effectiveLines.isNotEmpty() && hasCustomerIfCredit,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Complete Sale & Print Receipt")
                }
            }
        }

        // Search & Recent Sales
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Recent sales (${visibleSales.size})")
                SearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search by item description, receipt #, customer..."
                )
            }
        }
        if (visibleSales.isEmpty()) {
            item {
                EmptyHint("No matching sales", "Describe any good above to record your first sale and generate a shareable receipt.")
            }
        } else {
            items(visibleSales.take(30), key = { it.sale.id }) { check ->
                val custName = check.sale.customerId?.let { snapshot.partyById(it)?.name }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${check.displayItemName} x ${MoneyFormatter.qty(check.sale.qty)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${check.sale.receiptNumber} • ${snapshot.locationName(check.sale.locationCode)} • ${formatDateTime(check.sale.dateEpochMillis)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = check.sale.paymentMethod.displayName,
                                    textColor = if (check.sale.paymentMethod.countsAsDrawerCash) BrandColors.ProfitGreen else BrandColors.TelebirrBlue,
                                    backgroundColor = if (check.sale.paymentMethod.countsAsDrawerCash) BrandColors.ProfitGreenBg else BrandColors.TelebirrBg
                                )
                                if (check.discount > 0) {
                                    StatusPill(
                                        text = "-${MoneyFormatter.birr(check.discount, cur)}",
                                        textColor = BrandColors.Terracotta,
                                        backgroundColor = BrandColors.TerracottaContainer
                                    )
                                }
                                if (!check.isOk) {
                                    StatusPill(check.status, BrandColors.AlertRed, BrandColors.AlertRedBg)
                                }
                            }
                            if (custName != null) {
                                Text(
                                    "Credit: $custName (Paid ${MoneyFormatter.birr(check.paid, cur)}, Owed ${MoneyFormatter.birr(check.stillOwed, cur)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (check.stillOwed > 0) BrandColors.Terracotta else BrandColors.ProfitGreen
                                )
                            }
                            if (isOwner) {
                                Text(
                                    "Profit: ${MoneyFormatter.birr(check.profit, cur)} (cost ${MoneyFormatter.birr(check.unitCost, cur)}/pc)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (check.profit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                MoneyFormatter.birr(check.total, cur),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Row {
                                IconButton(onClick = { onShowReceipt(check.sale) }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share Receipt", tint = MaterialTheme.colorScheme.primary)
                                }
                                if (isOwner) {
                                    IconButton(onClick = { onDeleteSale(check.sale.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClosingDialog) {
        DailyClosingDialog(
            snapshot = snapshot,
            locationCode = selectedLoc,
            onDismiss = { showClosingDialog = false },
            onSave = { expectedCash, digital, counted, closeNote ->
                onRecordClosing(selectedLoc, expectedCash, digital, counted, closeNote)
                showClosingDialog = false
            }
        )
    }
}

@Composable
private fun DailyClosingDialog(
    snapshot: BusinessSnapshot,
    locationCode: String,
    onDismiss: () -> Unit,
    onSave: (expectedCash: Double, digitalReceived: Double, countedCash: Double, note: String) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val today = LocalDate.now()
    val breakdown = snapshot.drawerBreakdownForShopOnDate(locationCode, today)
    var countedText by remember { mutableStateOf(MoneyFormatter.qty(breakdown.physicalCashExpected).replace(",", "")) }
    var note by remember { mutableStateOf("") }
    val counted = countedText.toDoubleOrNull() ?: 0.0
    val variance = counted - breakdown.physicalCashExpected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Cash Closing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Location: ${snapshot.locationName(locationCode)} ($today)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MetricRow("Physical cash expected", MoneyFormatter.birr(breakdown.physicalCashExpected, cur), BrandColors.TealPrimary, bold = true)
                MetricRow("Telebirr / CBE / Bank", MoneyFormatter.birr(breakdown.digitalReceived, cur), BrandColors.TelebirrBlue)
                MetricRow("Total collected today", MoneyFormatter.birr(breakdown.totalCollected, cur))
                NumberInputField(
                    value = countedText,
                    onValueChange = { countedText = it },
                    label = "Physical cash counted in drawer",
                    suffix = cur
                )
                MetricRow(
                    "Drawer variance",
                    MoneyFormatter.birr(variance, cur),
                    if (kotlin.math.abs(variance) < 0.5) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    bold = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(breakdown.physicalCashExpected, breakdown.digitalReceived, counted, note) }) {
                Text("Save Closing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
