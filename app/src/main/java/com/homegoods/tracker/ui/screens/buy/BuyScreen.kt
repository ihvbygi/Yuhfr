package com.homegoods.tracker.ui.screens.buy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.Categories
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors

@Composable
fun BuyScreen(
    snapshot: BusinessSnapshot,
    onRecordPurchase: (
        productId: Long?,
        itemDescription: String,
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
        description: String,
        qty: Double,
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
    val tabs = listOf("Products", "Materials", "History")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }
        when (selectedTab) {
            0 -> BuyProductsTab(snapshot, cur, onRecordPurchase)
            1 -> BuyMaterialsTab(snapshot, cur, onRecordMaterial)
            2 -> BuyHistoryTab(snapshot, cur, onDeletePurchase, onDeleteMaterial)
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

    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var itemDescription by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("Other") }
    var saveToCatalog by remember { mutableStateOf(false) }

    var qtyText by remember { mutableStateOf("") }
    var totalCostText by remember { mutableStateOf("") }
    var receivedAt by remember { mutableStateOf(LocationCodes.STORAGE) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var useNewSupplier by remember { mutableStateOf(false) }
    var newSupplierName by remember { mutableStateOf("") }
    var paidNowText by remember { mutableStateOf("") }
    var onCredit by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val totalCost = totalCostText.toDoubleOrNull() ?: 0.0
    val paidNow = if (!onCredit) totalCost else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalCost)
    val stillOwed = (totalCost - paidNow).coerceAtLeast(0.0)
    val unitCost = if (qty > 0) totalCost / qty else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text("Buy goods to resell (free text or catalog)", style = MaterialTheme.typography.titleMedium)
                GoodsDescriptorBox(
                    products = boughtProducts,
                    selectedProduct = selectedProduct,
                    descriptionText = itemDescription,
                    onSelectProduct = {
                        selectedProduct = it
                        if (it != null) saveToCatalog = false
                    },
                    onDescriptionChange = { itemDescription = it },
                    descriptionLabel = "Describe goods bought (e.g. Heavy wool blanket)"
                )
                if (selectedProduct == null) {
                    DropdownPickerField(
                        label = "Category",
                        selectedText = customCategory,
                        items = Categories.PRODUCT_CATEGORIES,
                        itemLabel = { it },
                        onSelected = { customCategory = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Add this item to Products catalog",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(checked = saveToCatalog, onCheckedChange = { saveToCatalog = it })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(qtyText, { qtyText = it }, "Qty", Modifier.weight(1f))
                    NumberInputField(totalCostText, { totalCostText = it }, "Total cost", Modifier.weight(1f), suffix = cur)
                }
                if (qty > 0 && totalCost > 0) {
                    MetricRow("Cost per item", MoneyFormatter.birr(unitCost, cur), BrandColors.TealPrimary)
                }
                DropdownPickerField(
                    label = "Received at",
                    selectedText = snapshot.locationName(receivedAt),
                    items = LocationCodes.STOCK_LOCATIONS,
                    itemLabel = { snapshot.locationName(it) },
                    onSelected = { receivedAt = it }
                )

                Text("Payment channel", style = MaterialTheme.typography.labelLarge)
                PaymentMethodSelector(paymentMethod, { paymentMethod = it })

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(!onCredit, { onCredit = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Paid in Full") }
                    SegmentedButton(onCredit, { onCredit = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Supplier Credit") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (useNewSupplier) "New supplier" else "Supplier", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { useNewSupplier = !useNewSupplier }) {
                        Text(if (useNewSupplier) "Pick existing" else "+ New supplier")
                    }
                }
                if (useNewSupplier || suppliers.isEmpty()) {
                    OutlinedTextField(
                        value = newSupplierName,
                        onValueChange = { newSupplierName = it },
                        label = { Text("Supplier name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    DropdownPickerField(
                        label = "Supplier",
                        selectedText = selectedSupplier?.name ?: "Optional",
                        items = suppliers,
                        itemLabel = { it.name },
                        onSelected = { selectedSupplier = it }
                    )
                }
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
                            selectedProduct?.id,
                            itemDescription,
                            saveToCatalog,
                            customCategory,
                            qty,
                            totalCost,
                            receivedAt,
                            if (!useNewSupplier) selectedSupplier?.id else null,
                            if (useNewSupplier || suppliers.isEmpty()) newSupplierName else null,
                            paymentMethod,
                            paidNow,
                            note
                        )
                        qtyText = ""
                        totalCostText = ""
                        itemDescription = ""
                        paidNowText = ""
                        newSupplierName = ""
                        note = ""
                    },
                    enabled = (selectedProduct != null || itemDescription.isNotBlank()) && qty > 0 && totalCost > 0,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Product Purchase")
                }
            }
        }
    }
}

@Composable
private fun BuyMaterialsTab(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordMaterial: (
        kind: MaterialKind,
        description: String,
        qty: Double,
        totalCost: Double,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String
    ) -> Unit
) {
    val suppliers = remember(snapshot.parties) { snapshot.parties.filter { it.type == PartyType.SUPPLIER } }
    var kind by remember { mutableStateOf(MaterialKind.CLOTH) }
    var description by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var totalCostText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var useNewSupplier by remember { mutableStateOf(false) }
    var newSupplierName by remember { mutableStateOf("") }
    var onCredit by remember { mutableStateOf(false) }
    var paidNowText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val totalCost = totalCostText.toDoubleOrNull() ?: 0.0
    val paidNow = if (!onCredit) totalCost else (paidNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalCost)
    val stillOwed = (totalCost - paidNow).coerceAtLeast(0.0)
    val unitCost = if (qty > 0) totalCost / qty else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Text("Current materials in hand", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Cloth: ${MoneyFormatter.qty(snapshot.costing.clothInHandM)} m", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    Text("Cotton: ${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
        item {
            SectionCard {
                Text("Buy cloth or cotton", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(kind == MaterialKind.CLOTH, { kind = MaterialKind.CLOTH }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Cloth (m)") }
                    SegmentedButton(kind == MaterialKind.COTTON, { kind = MaterialKind.COTTON }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Cotton (kg)") }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Material description (optional)") },
                    placeholder = { Text(if (kind == MaterialKind.CLOTH) "e.g. Striped cotton roll 2m wide" else "e.g. Clean white carded cotton") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(qtyText, { qtyText = it }, "Qty (${kind.unit})", Modifier.weight(1f))
                    NumberInputField(totalCostText, { totalCostText = it }, "Total cost", Modifier.weight(1f), suffix = cur)
                }
                if (qty > 0 && totalCost > 0) {
                    MetricRow("Cost per ${kind.unit}", MoneyFormatter.birr(unitCost, cur), BrandColors.TealPrimary)
                }
                PaymentMethodSelector(paymentMethod, { paymentMethod = it })
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(!onCredit, { onCredit = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Paid in Full") }
                    SegmentedButton(onCredit, { onCredit = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Supplier Credit") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (useNewSupplier) "New supplier" else "Supplier", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { useNewSupplier = !useNewSupplier }) {
                        Text(if (useNewSupplier) "Pick existing" else "+ New supplier")
                    }
                }
                if (useNewSupplier || suppliers.isEmpty()) {
                    OutlinedTextField(
                        value = newSupplierName,
                        onValueChange = { newSupplierName = it },
                        label = { Text("Supplier name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    DropdownPickerField(
                        label = "Supplier",
                        selectedText = selectedSupplier?.name ?: "Optional",
                        items = suppliers,
                        itemLabel = { it.name },
                        onSelected = { selectedSupplier = it }
                    )
                }
                if (onCredit) {
                    NumberInputField(
                        value = paidNowText,
                        onValueChange = { paidNowText = it },
                        label = "Paid now",
                        placeholder = "0",
                        suffix = cur,
                        supportingText = "Still owed: ${MoneyFormatter.birr(stillOwed, cur)}"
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
                            description,
                            qty,
                            totalCost,
                            if (!useNewSupplier) selectedSupplier?.id else null,
                            if (useNewSupplier || suppliers.isEmpty()) newSupplierName else null,
                            paymentMethod,
                            paidNow,
                            note
                        )
                        description = ""
                        qtyText = ""
                        totalCostText = ""
                        paidNowText = ""
                        newSupplierName = ""
                        note = ""
                    },
                    enabled = qty > 0 && totalCost > 0,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save ${kind.displayName} Purchase")
                }
            }
        }
    }
}

@Composable
private fun BuyHistoryTab(
    snapshot: BusinessSnapshot,
    cur: String,
    onDeletePurchase: (Long) -> Unit,
    onDeleteMaterial: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Products bought (${snapshot.purchases.size})") }
        if (snapshot.purchases.isEmpty()) {
            item { EmptyHint("No product purchases", "Recorded mattresses, pillows, and custom goods will appear here.") }
        } else {
            items(snapshot.purchases.take(20), key = { "p_${it.id}" }) { p ->
                val itemName = snapshot.displayItemName(p.productId, p.itemDescription)
                val owed = (p.totalCost - p.paidNow).coerceAtLeast(0.0)
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$itemName x ${MoneyFormatter.qty(p.qty)}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${snapshot.locationName(p.receivedAtLocationCode)} • ${p.paymentMethod.displayName} • ${formatShortDate(p.dateEpochMillis)} • ${p.supplierId?.let { snapshot.partyById(it)?.name } ?: "No supplier"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (owed > 0) {
                                Text("Still owed: ${MoneyFormatter.birr(owed, cur)}", style = MaterialTheme.typography.labelMedium, color = BrandColors.AlertRed)
                            }
                        }
                        Text(MoneyFormatter.birr(p.totalCost, cur), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        IconButton(onClick = { onDeletePurchase(p.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                        }
                    }
                }
            }
        }
        item { SectionHeader("Raw materials bought (${snapshot.materials.size})") }
        if (snapshot.materials.isEmpty()) {
            item { EmptyHint("No material purchases", "Recorded cloth and cotton buys will appear here.") }
        } else {
            items(snapshot.materials.take(20), key = { "m_${it.id}" }) { m ->
                val owed = (m.totalCost - m.paidNow).coerceAtLeast(0.0)
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            val title = buildString {
                                append("${m.materialKind.displayName} • ${MoneyFormatter.qty(m.qty)} ${m.materialKind.unit}")
                                if (m.description.isNotBlank()) append(" (${m.description})")
                            }
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${m.paymentMethod.displayName} • ${formatShortDate(m.dateEpochMillis)} • ${m.supplierId?.let { snapshot.partyById(it)?.name } ?: "No supplier"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (owed > 0) {
                                Text("Still owed: ${MoneyFormatter.birr(owed, cur)}", style = MaterialTheme.typography.labelMedium, color = BrandColors.AlertRed)
                            }
                        }
                        Text(MoneyFormatter.birr(m.totalCost, cur), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                        IconButton(onClick = { onDeleteMaterial(m.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = BrandColors.AlertRed)
                        }
                    }
                }
            }
        }
    }
}
