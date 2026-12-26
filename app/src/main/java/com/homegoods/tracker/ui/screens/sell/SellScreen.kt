package com.homegoods.tracker.ui.screens.sell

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
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import java.time.LocalDate

@Composable
fun SellScreen(
    snapshot: BusinessSnapshot,
    currentUser: WorkerEntity,
    onRecordSale: (locationCode: String, productId: Long, qty: Double, customPrice: Double?, customerId: Long?, paidNow: Double, note: String) -> Unit,
    onShowReceipt: (SaleEntity) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onRecordClosing: (locationCode: String, expectedCash: Double, countedCash: Double, note: String) -> Unit
) {
    val isOwner = currentUser.role == UserRole.OWNER
    val lockedLocation = if (currentUser.role == UserRole.SHOP) currentUser.assignedLocation ?: LocationCodes.SHOP_1 else null
    val cur = snapshot.settings.currencySymbol

    var selectedLoc by remember(lockedLocation) { mutableStateOf(lockedLocation ?: LocationCodes.SHOP_1) }
    var selectedProduct by remember(snapshot.products) { mutableStateOf(snapshot.products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("1") }
    var customPriceText by remember { mutableStateOf("") }
    var isCredit by remember { mutableStateOf(false) }
    val customers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.CUSTOMER } }
    var selectedCustomer by remember(customers) { mutableStateOf(customers.firstOrNull()) }
    var paidNowText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var showClosingDialog by remember { mutableStateOf(false) }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val defaultPrice = selectedProduct?.sellingPrice ?: 0.0
    val priceUsed = customPriceText.toDoubleOrNull() ?: defaultPrice
    val total = qty * priceUsed
    val paidNow = if (!isCredit) total else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, total)
    val stillOwed = (total - paidNow).coerceAtLeast(0.0)

    val stockAtSelectedLoc = selectedProduct?.let { prod ->
        snapshot.stockRows.firstOrNull { it.product.id == prod.id }?.stockAt(selectedLoc)
    } ?: 0.0
    val notEnoughStock = qty > 0 && qty > stockAtSelectedLoc

    val visibleSales = remember(snapshot.saleChecks, lockedLocation) {
        if (lockedLocation != null) snapshot.saleChecks.filter { it.sale.locationCode == lockedLocation }
        else snapshot.saleChecks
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
                    Text("Record Sale", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        snapshot.locationName(selectedLoc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showClosingDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Close Cash")
                }
            }
        }

        // Sale Entry Form Card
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

                DropdownPickerField(
                    label = "Product",
                    selectedText = selectedProduct?.let {
                        "${it.name} (${MoneyFormatter.qty(stockAtSelectedLoc)} in stock)"
                    } ?: "Select product",
                    items = snapshot.products,
                    itemLabel = { prod ->
                        val avail = snapshot.stockRows.firstOrNull { it.product.id == prod.id }?.stockAt(selectedLoc) ?: 0.0
                        "${prod.name} • ${MoneyFormatter.birr(prod.sellingPrice, cur)} (${MoneyFormatter.qty(avail)} left)"
                    },
                    onSelected = {
                        selectedProduct = it
                        customPriceText = ""
                    }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = "Quantity",
                        modifier = Modifier.weight(1f)
                    )
                    NumberInputField(
                        value = customPriceText,
                        onValueChange = { customPriceText = it },
                        label = "Custom price",
                        placeholder = MoneyFormatter.qty(defaultPrice),
                        suffix = cur,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (notEnoughStock) {
                    WarningBanner(
                        text = "Only ${MoneyFormatter.qty(stockAtSelectedLoc)} left at ${snapshot.locationName(selectedLoc)}. Sale will create negative stock.",
                        isError = false
                    )
                }

                // Cash vs Credit toggle
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isCredit,
                        onClick = { isCredit = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Cash Sale") }
                    SegmentedButton(
                        selected = isCredit,
                        onClick = { isCredit = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Credit / Part Pay") }
                }

                if (isCredit) {
                    if (customers.isEmpty()) {
                        WarningBanner("Add a customer first in More → Debts to record credit sales.")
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
                        label = "Paid now (part payment)",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Remaining owed: ${MoneyFormatter.birr(stillOwed, cur)}"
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                MetricRow("Total", MoneyFormatter.birr(total, cur), BrandColors.TealPrimary, bold = true)
                if (isCredit) {
                    MetricRow("Paid now", MoneyFormatter.birr(paidNow, cur), BrandColors.ProfitGreen)
                    MetricRow("Still owed", MoneyFormatter.birr(stillOwed, cur), BrandColors.AlertRed, bold = true)
                }

                val canSave = selectedProduct != null && qty > 0 && (!isCredit || selectedCustomer != null)
                Button(
                    onClick = {
                        val prod = selectedProduct ?: return@Button
                        onRecordSale(
                            selectedLoc,
                            prod.id,
                            qty,
                            customPriceText.toDoubleOrNull(),
                            if (isCredit) selectedCustomer?.id else null,
                            if (isCredit) paidNow else total,
                            note
                        )
                        qtyText = "1"
                        customPriceText = ""
                        paidNowText = ""
                        note = ""
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Sale & Receipt")
                }
            }
        }

        // Recent Sales
        item {
            SectionHeader("Recent sales (${visibleSales.size})")
        }
        if (visibleSales.isEmpty()) {
            item {
                EmptyHint("No sales yet", "Saved sales and shareable receipts will appear here.")
            }
        } else {
            items(visibleSales.take(25), key = { it.sale.id }) { check ->
                val prodName = snapshot.productById(check.sale.productId)?.name ?: "Product"
                val custName = check.sale.customerId?.let { snapshot.partyById(it)?.name }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "$prodName x ${MoneyFormatter.qty(check.sale.qty)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${check.sale.receiptNumber} • ${snapshot.locationName(check.sale.locationCode)} • ${formatDateTime(check.sale.dateEpochMillis)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                            if (!check.isOk) {
                                StatusPill(check.status, BrandColors.AlertRed, BrandColors.AlertRedBg)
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
            onSave = { expected, counted, closeNote ->
                onRecordClosing(selectedLoc, expected, counted, closeNote)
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
    onSave: (expected: Double, counted: Double, note: String) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val today = LocalDate.now()
    val expected = snapshot.expectedCashForShopOnDate(locationCode, today)
    var countedText by remember { mutableStateOf(MoneyFormatter.qty(expected).replace(",", "")) }
    var note by remember { mutableStateOf("") }
    val counted = countedText.toDoubleOrNull() ?: 0.0
    val variance = counted - expected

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
                MetricRow("Expected cash", MoneyFormatter.birr(expected, cur), BrandColors.TealPrimary, bold = true)
                NumberInputField(
                    value = countedText,
                    onValueChange = { countedText = it },
                    label = "Actual cash counted",
                    suffix = cur
                )
                MetricRow(
                    "Difference",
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
            Button(onClick = { onSave(expected, counted, note) }) {
                Text("Save Closing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
