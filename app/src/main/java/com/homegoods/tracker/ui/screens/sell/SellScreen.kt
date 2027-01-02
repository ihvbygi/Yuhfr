package com.homegoods.tracker.ui.screens.sell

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.DraftStore
import com.homegoods.tracker.data.local.DraftStore.Companion.optArrayOrEmpty
import com.homegoods.tracker.data.local.DraftStore.Companion.optStringOrEmpty
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.repository.SaleDraftLine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.Categories
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun SellScreen(
    snapshot: BusinessSnapshot,
    draftStore: DraftStore? = null,
    onRecordSaleBatch: (
        locationCode: String,
        lines: List<SaleDraftLine>,
        customerId: Long?,
        newCustomerName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String,
        businessDate: String
    ) -> Unit,
    onShowReceipt: (SaleEntity) -> Unit,
    onDeleteSale: (Long) -> Unit,
    onRecordClosing: (
        locationCode: String,
        expectedCash: Double,
        digitalReceived: Double,
        countedCash: Double,
        handedOverToOwner: Boolean,
        note: String
    ) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val initialDraft = remember { draftStore?.loadJson(DraftStore.KEY_SELL) }

    // Defaults to Shop 2 (Owner's shop), easily switchable to Shop 1 (Son & Worker) or Storage!
    var selectedLoc by remember { mutableStateOf(initialDraft?.optStringOrEmpty("loc")?.ifBlank { LocationCodes.SHOP_2 } ?: LocationCodes.SHOP_2) }
    var businessDate by remember { mutableStateOf(initialDraft?.optStringOrEmpty("date")?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()) }
    var linkedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var selectedBatchId by remember { mutableStateOf<Long?>(null) }
    var itemDesc by remember { mutableStateOf(initialDraft?.optStringOrEmpty("itemDesc") ?: "") }
    var category by remember { mutableStateOf(initialDraft?.optStringOrEmpty("category")?.ifBlank { "Pillow" } ?: "Pillow") }
    var saveToCatalog by remember { mutableStateOf(initialDraft?.optBoolean("saveToCatalog", false) ?: false) }
    var qtyText by remember { mutableStateOf(initialDraft?.optStringOrEmpty("qtyText")?.ifBlank { "1" } ?: "1") }
    var unitPriceText by remember { mutableStateOf(initialDraft?.optStringOrEmpty("unitPriceText") ?: "") }
    var unitCostOverrideText by remember { mutableStateOf(initialDraft?.optStringOrEmpty("unitCostOverrideText") ?: "") }
    var discountText by remember { mutableStateOf(initialDraft?.optStringOrEmpty("discountText") ?: "") }

    var cart by remember {
        mutableStateOf<List<SaleDraftLine>>(
            buildList {
                val arr = initialDraft?.optArrayOrEmpty("cart") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SaleDraftLine(
                            existingProductId = if (o.has("productId") && !o.isNull("productId")) o.getLong("productId") else null,
                            purchaseBatchId = if (o.has("batchId") && !o.isNull("batchId")) o.getLong("batchId") else null,
                            itemDescription = o.optString("desc", ""),
                            category = o.optString("cat", "Pillow"),
                            saveToCatalog = o.optBoolean("save", false),
                            qty = o.optDouble("qty", 1.0),
                            unitPrice = o.optDouble("price", 0.0),
                            unitCostOverride = if (o.has("cost") && !o.isNull("cost")) o.getDouble("cost") else null,
                            lineDiscount = o.optDouble("disc", 0.0)
                        )
                    )
                }
            }
        )
    }

    var isCredit by remember { mutableStateOf(initialDraft?.optBoolean("isCredit", false) ?: false) }
    var paymentMethod by remember {
        mutableStateOf(
            runCatching { PaymentMethod.valueOf(initialDraft?.optStringOrEmpty("payment") ?: "") }
                .getOrDefault(PaymentMethod.CASH)
        )
    }
    val customers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.CUSTOMER } }
    var selectedCustomer by remember(customers) { mutableStateOf<com.homegoods.tracker.data.local.entity.PartyEntity?>(null) }
    var newCustomerName by remember { mutableStateOf(initialDraft?.optStringOrEmpty("newCustomerName") ?: "") }
    var paidNowText by remember { mutableStateOf(initialDraft?.optStringOrEmpty("paidNowText") ?: "") }
    var note by remember { mutableStateOf(initialDraft?.optStringOrEmpty("note") ?: "") }
    var showMore by remember { mutableStateOf(false) }
    var showClosingDialog by remember { mutableStateOf(false) }
    var historyFilter by remember { mutableStateOf("") }

    LaunchedEffect(
        selectedLoc, businessDate, itemDesc, category, saveToCatalog,
        qtyText, unitPriceText, unitCostOverrideText, discountText,
        cart, isCredit, paymentMethod, newCustomerName, paidNowText, note
    ) {
        if (draftStore == null) return@LaunchedEffect
        val cartArr = JSONArray().apply {
            cart.forEach { l ->
                put(JSONObject().apply {
                    put("productId", l.existingProductId ?: JSONObject.NULL)
                    put("batchId", l.purchaseBatchId ?: JSONObject.NULL)
                    put("desc", l.itemDescription)
                    put("cat", l.category)
                    put("save", l.saveToCatalog)
                    put("qty", l.qty)
                    put("price", l.unitPrice)
                    put("cost", l.unitCostOverride ?: JSONObject.NULL)
                    put("disc", l.lineDiscount)
                })
            }
        }
        draftStore.saveJson(
            DraftStore.KEY_SELL,
            JSONObject().apply {
                put("loc", selectedLoc)
                put("date", businessDate)
                put("itemDesc", itemDesc)
                put("category", category)
                put("saveToCatalog", saveToCatalog)
                put("qtyText", qtyText)
                put("unitPriceText", unitPriceText)
                put("unitCostOverrideText", unitCostOverrideText)
                put("discountText", discountText)
                put("cart", cartArr)
                put("isCredit", isCredit)
                put("payment", paymentMethod.name)
                put("newCustomerName", newCustomerName)
                put("paidNowText", paidNowText)
                put("note", note)
            }
        )
    }

    val matchingBatches = remember(linkedProduct, snapshot.costing.productPurchaseBatches) {
        val pid = linkedProduct?.id ?: return@remember emptyList()
        snapshot.costing.productPurchaseBatches.filter { it.purchase.productId == pid && it.remainingQty > 0 }
    }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val unitPrice = unitPriceText.toDoubleOrNull() ?: linkedProduct?.sellingPrice ?: 0.0
    val lineDiscount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, qty * unitPrice)
    val lineNet = (qty * unitPrice - lineDiscount).coerceAtLeast(0.0)
    val estimatedUnitCost = unitCostOverrideText.toDoubleOrNull()
        ?: selectedBatchId?.let { id -> matchingBatches.firstOrNull { it.purchase.id == id }?.unitCost }
        ?: linkedProduct?.let { p -> snapshot.stockRows.firstOrNull { it.product.id == p.id }?.costUsed }
        ?: 0.0
    val lineProfit = lineNet - (qty * estimatedUnitCost)

    val draftLineIfValid: SaleDraftLine? = if (itemDesc.isNotBlank() && qty > 0 && unitPrice >= 0) {
        SaleDraftLine(
            existingProductId = linkedProduct?.id,
            purchaseBatchId = selectedBatchId,
            itemDescription = itemDesc.trim(),
            category = category,
            saveToCatalog = linkedProduct == null && saveToCatalog,
            qty = qty,
            unitPrice = unitPrice,
            unitCostOverride = unitCostOverrideText.toDoubleOrNull(),
            lineDiscount = lineDiscount
        )
    } else null

    val effectiveLines = cart + listOfNotNull(draftLineIfValid)
    val grandTotal = effectiveLines.sumOf { (it.qty * it.unitPrice - it.lineDiscount).coerceAtLeast(0.0) }
    val grandCost = effectiveLines.sumOf { l ->
        val uc = l.unitCostOverride
            ?: l.purchaseBatchId?.let { bid -> snapshot.costing.productPurchaseBatches.firstOrNull { it.purchase.id == bid }?.unitCost }
            ?: l.existingProductId?.let { pid -> snapshot.stockRows.firstOrNull { it.product.id == pid }?.costUsed }
            ?: 0.0
        l.qty * uc
    }
    val grandProfit = grandTotal - grandCost
    val grandMarginPct = if (grandTotal > 0.0) (grandProfit / grandTotal) * 100.0 else 0.0
    val paidNow = if (!isCredit) grandTotal else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grandTotal)
    val stillOwed = (grandTotal - paidNow).coerceAtLeast(0.0)

    val stockAtSelectedLoc = linkedProduct?.let { prod ->
        snapshot.stockRows.firstOrNull { it.product.id == prod.id }?.stockAt(selectedLoc)
    }
    val notEnoughStock = linkedProduct != null && stockAtSelectedLoc != null && qty > 0 && qty > stockAtSelectedLoc

    val filteredSales = remember(snapshot.saleChecks, historyFilter, selectedLoc) {
        val q = historyFilter.trim().lowercase()
        snapshot.saleChecks.filter {
            q.isBlank() ||
                it.displayItemName.lowercase().contains(q) ||
                it.sale.receiptNumber.lowercase().contains(q) ||
                snapshot.locationName(it.sale.locationCode).lowercase().contains(q)
        }
    }

    fun clearItemFields() {
        linkedProduct = null
        selectedBatchId = null
        itemDesc = ""
        qtyText = "1"
        unitPriceText = ""
        unitCostOverrideText = ""
        discountText = ""
        saveToCatalog = false
    }

    val pickProduct: (com.homegoods.tracker.data.local.entity.ProductEntity) -> Unit = { p ->
                        linkedProduct = p
                        selectedBatchId = null
                        itemDesc = p.name
                        category = p.category
                        unitPriceText = MoneyFormatter.qty(p.sellingPrice).replace(",", "")
                        val cost = snapshot.stockRows.firstOrNull { it.product.id == p.id }?.costUsed ?: 0.0
                        unitCostOverrideText = if (cost > 0) MoneyFormatter.qty(cost).replace(",", "") else ""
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("Record Sale", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Type any custom good or pick from catalog",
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
                // Quick Shop switcher
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val locs = listOf(LocationCodes.SHOP_2, LocationCodes.SHOP_1, LocationCodes.STORAGE)
                    locs.forEachIndexed { idx, code ->
                        SegmentedButton(
                            selected = selectedLoc == code,
                            onClick = { selectedLoc = code },
                            shape = SegmentedButtonDefaults.itemShape(idx, locs.size)
                        ) {
                            Text(
                                when (code) {
                                    LocationCodes.SHOP_2 -> "Shop 2 (You)"
                                    LocationCodes.SHOP_1 -> "Shop 1"
                                    else -> "Storage"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                BusinessDatePickerButton(
                    businessDate = businessDate,
                    onDateSelected = { businessDate = it },
                    labelPrefix = "Sale date",
                    modifier = Modifier.fillMaxWidth()
                )

                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(snapshot.products) { p ->
                        val left = snapshot.stockRows.firstOrNull { it.product.id == p.id }?.stockAt(selectedLoc) ?: 0.0
                        val picked = linkedProduct?.id == p.id
                        Card(
                            onClick = { pickProduct(p) },
                            modifier = Modifier.width(140.dp).height(124.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (picked) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Column {
                                    Text(MoneyFormatter.birr(p.sellingPrice, cur), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                                    Text("${MoneyFormatter.qty(left)} in stock", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Free-text item description with quick catalog pills!
                FreeTextWithQuickPicks(
                    value = itemDesc,
                    onValueChange = {
                        itemDesc = it
                        if (linkedProduct != null && !it.equals(linkedProduct!!.name, ignoreCase = true) && !it.contains(linkedProduct!!.name, ignoreCase = true)) {
                            // A different name means a different item
                            run {
                                unitCostOverrideText = ""
                                linkedProduct = null
                                selectedBatchId = null
                            }
                        }
                    },
                    label = "Item name (or tap a product)",
                    placeholder = "e.g. Floral king bed cover, Blue velvet pillow...",
                    suggestions = emptyList(),
                    suggestionLabel = { p ->
                        val st = snapshot.stockRows.firstOrNull { it.product.id == p.id }?.stockAt(selectedLoc) ?: 0.0
                        "${p.name} (${MoneyFormatter.qty(st)})"
                    },
                    isSelected = { linkedProduct?.id == it.id },
                    onPickSuggestion = pickProduct
                )

                if (linkedProduct == null && itemDesc.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = saveToCatalog, onCheckedChange = { saveToCatalog = it })
                            Text("Save to catalog", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (saveToCatalog) {
                            DropdownPickerField(
                                label = "Category",
                                selectedText = category,
                                items = Categories.PRODUCT_CATEGORIES,
                                itemLabel = { it },
                                onSelected = { category = it },
                                modifier = Modifier.width(150.dp)
                            )
                        }
                    }
                }

                if (matchingBatches.isNotEmpty()) {
                    DropdownPickerField(
                        label = "Purchase batch (optional)",
                        selectedText = selectedBatchId?.let { id ->
                            matchingBatches.firstOrNull { it.purchase.id == id }?.let {
                                "${it.displayBatchCode} • ${MoneyFormatter.birr(it.unitCost, cur)}/pc (${MoneyFormatter.qty(it.remainingQty)} left)"
                            }
                        } ?: "Auto average cost",
                        items = listOf(null) + matchingBatches.map { it.purchase.id },
                        itemLabel = { id ->
                            if (id == null) "Auto average cost"
                            else matchingBatches.firstOrNull { it.purchase.id == id }?.let {
                                "${it.displayBatchCode} • ${MoneyFormatter.birr(it.unitCost, cur)}/pc (${MoneyFormatter.qty(it.remainingQty)} left)"
                            } ?: "Batch"
                        },
                        onSelected = { id ->
                            selectedBatchId = id
                            if (id != null) {
                                matchingBatches.firstOrNull { it.purchase.id == id }?.let {
                                    unitCostOverrideText = MoneyFormatter.qty(it.unitCost).replace(",", "")
                                }
                            }
                        }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(qtyText, { qtyText = it }, "Qty", Modifier.weight(0.8f))
                    NumberInputField(unitPriceText, { unitPriceText = it }, "Price / pc", Modifier.weight(1.2f), suffix = cur)
                }

                TextButton(onClick = { showMore = !showMore }) {
                    Text(if (showMore) "Hide cost & discount" else "Cost & discount")
                }
                if (showMore) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(
                        value = unitCostOverrideText,
                        onValueChange = { unitCostOverrideText = it },
                        label = "Unit cost (profit)",
                        placeholder = MoneyFormatter.qty(estimatedUnitCost),
                        suffix = cur,
                        modifier = Modifier.weight(1f)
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
                }

                if (notEnoughStock && stockAtSelectedLoc != null) {
                    WarningBanner(
                        text = "Only ${MoneyFormatter.qty(stockAtSelectedLoc)} left at ${snapshot.locationName(selectedLoc)}. Saving will show negative stock.",
                        isError = false
                    )
                }

                if (draftLineIfValid != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Line: ${MoneyFormatter.birr(lineNet, cur)}  •  Profit: ${MoneyFormatter.birr(lineProfit, cur)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (lineProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                        )
                        FilledTonalButton(
                            onClick = {
                                cart = cart + draftLineIfValid
                                clearItemFields()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add item")
                        }
                    }
                }

                // Multi-item Cart preview
                if (cart.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text("Receipt items (${cart.size})", style = MaterialTheme.typography.labelLarge)
                    cart.forEachIndexed { idx, line ->
                        val lTotal = (line.qty * line.unitPrice - line.lineDiscount).coerceAtLeast(0.0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${line.itemDescription} × ${MoneyFormatter.qty(line.qty)}",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${MoneyFormatter.birr(line.unitPrice, cur)} each" +
                                        if (line.lineDiscount > 0) " • -${MoneyFormatter.birr(line.lineDiscount, cur)}" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(MoneyFormatter.birr(lTotal, cur), style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { cart = cart.filterIndexed { i, _ -> i != idx } }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Text("Payment method", style = MaterialTheme.typography.labelLarge)
                PaymentMethodChipRow(selected = paymentMethod, onSelect = { paymentMethod = it })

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
                    if (customers.isNotEmpty()) {
                        DropdownPickerField(
                            label = "Existing customer",
                            selectedText = if (newCustomerName.isNotBlank()) "Creating: $newCustomerName" else (selectedCustomer?.name ?: "Select"),
                            items = customers,
                            itemLabel = { c ->
                                val owed = snapshot.debtRows.firstOrNull { it.party.id == c.id }?.theyOweMe ?: 0.0
                                if (owed > 0) "${c.name} (owes ${MoneyFormatter.birr(owed, cur)})" else c.name
                            },
                            onSelected = {
                                selectedCustomer = it
                                newCustomerName = ""
                            }
                        )
                    }
                    OutlinedTextField(
                        value = newCustomerName,
                        onValueChange = { newCustomerName = it },
                        label = { Text("Or type new customer name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberInputField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now (part payment)",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Remaining credit balance: ${MoneyFormatter.birr(stillOwed, cur)}"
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
                MetricRow("Total", MoneyFormatter.birr(grandTotal, cur), BrandColors.TealPrimary, bold = true)
                MetricRow(
                    "Est. profit (${MoneyFormatter.pct(grandMarginPct)})",
                    MoneyFormatter.birr(grandProfit, cur),
                    if (grandProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                )
                if (isCredit) {
                    MetricRow("Paid now", MoneyFormatter.birr(paidNow, cur), BrandColors.ProfitGreen)
                    MetricRow("Still owed", MoneyFormatter.birr(stillOwed, cur), BrandColors.AlertRed, bold = true)
                }

                val hasCustomer = !isCredit || selectedCustomer != null || newCustomerName.isNotBlank()
                val canSave = effectiveLines.isNotEmpty() && hasCustomer
                Button(
                    onClick = {
                        onRecordSaleBatch(
                            selectedLoc,
                            effectiveLines,
                            if (isCredit && newCustomerName.isBlank()) selectedCustomer?.id else null,
                            if (isCredit && newCustomerName.isNotBlank()) newCustomerName else null,
                            paymentMethod,
                            if (isCredit) paidNow else grandTotal,
                            note,
                            businessDate
                        )
                        cart = emptyList()
                        clearItemFields()
                        paidNowText = ""
                        newCustomerName = ""
                        selectedCustomer = null
                        note = ""
                        businessDate = LocalDate.now().toString()
                        draftStore?.clear(DraftStore.KEY_SELL)
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (effectiveLines.size > 1) "Save ${effectiveLines.size} Items & Receipt" else "Save Sale & Receipt"
                    )
                }
            }
        }

        // Search & Recent Sales
        item {
            SectionHeader("Recent sales (${filteredSales.size})")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = historyFilter,
                onValueChange = { historyFilter = it },
                placeholder = { Text("Search item, receipt #, or shop...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (filteredSales.isEmpty()) {
            item {
                EmptyHint("No sales recorded", "Saved sales and shareable receipts will appear here.")
            }
        } else {
            items(filteredSales.take(30), key = { it.sale.id }) { check ->
                val custName = check.sale.customerId?.let { snapshot.partyById(it)?.name }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "${check.displayItemName} × ${MoneyFormatter.qty(check.sale.qty)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${check.sale.receiptNumber} • ${snapshot.locationName(check.sale.locationCode)} • ${check.sale.paymentMethod.displayName} • ${formatDateTime(check.sale.dateEpochMillis)}",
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    text = "Profit ${MoneyFormatter.birr(check.profit, cur)} (${MoneyFormatter.pct(check.marginPercent)})",
                                    textColor = if (check.profit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                                    backgroundColor = if (check.profit >= 0) BrandColors.ProfitGreenBg else BrandColors.AlertRedBg
                                )
                                if (!check.isOk) {
                                    StatusPill(check.status, BrandColors.AlertRed, BrandColors.AlertRedBg)
                                }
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
                                EditRecordButton(check.sale)
                                ConfirmDeleteButton { onDeleteSale(check.sale.id) }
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
            onSave = { expected, digital, counted, handedOver, closeNote ->
                onRecordClosing(selectedLoc, expected, digital, counted, handedOver, closeNote)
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
    onSave: (expected: Double, digital: Double, counted: Double, handedOver: Boolean, note: String) -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    val today = LocalDate.now()
    val breakdown = snapshot.drawerBreakdownForShopOnDate(locationCode, today)
    var countedText by remember { mutableStateOf(MoneyFormatter.qty(breakdown.physicalCashExpected).replace(",", "")) }
    var handedOver by remember { mutableStateOf(locationCode == LocationCodes.SHOP_2) }
    var note by remember { mutableStateOf("") }
    val counted = countedText.toDoubleOrNull() ?: 0.0
    val variance = counted - breakdown.physicalCashExpected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Cash Closing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${snapshot.locationName(locationCode)} ($today)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MetricRow("Physical cash expected", MoneyFormatter.birr(breakdown.physicalCashExpected, cur), BrandColors.TealPrimary, bold = true)
                MetricRow("Digital (Telebirr/CBE/Bank)", MoneyFormatter.birr(breakdown.digitalReceived, cur))
                MetricRow("Total collected", MoneyFormatter.birr(breakdown.totalCollected, cur))
                NumberInputField(
                    value = countedText,
                    onValueChange = { countedText = it },
                    label = "Actual cash counted",
                    suffix = cur
                )
                MetricRow(
                    "Difference",
                    MoneyFormatter.birr(variance, cur),
                    if (abs(variance) < 0.5) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    bold = true
                )
                if (locationCode == LocationCodes.SHOP_1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = handedOver, onCheckedChange = { handedOver = it })
                        Text("Cash received from ${snapshot.settings.shop1ManagerName}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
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
            Button(onClick = { onSave(breakdown.physicalCashExpected, breakdown.digitalReceived, counted, handedOver, note) }) {
                Text("Save Closing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
