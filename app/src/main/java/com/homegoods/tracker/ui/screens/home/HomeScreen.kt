package com.homegoods.tracker.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.data.local.entity.WorkerEntity
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import java.time.LocalDate

@Composable
fun HomeScreen(
    snapshot: BusinessSnapshot,
    currentUser: WorkerEntity,
    onNavigateSell: () -> Unit,
    onNavigateStock: () -> Unit,
    onNavigateBuy: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDebts: () -> Unit,
    onNavigateWorkers: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    when (currentUser.role) {
        UserRole.OWNER -> OwnerHomeContent(
            snapshot = snapshot,
            cur = cur,
            onNavigateSell = onNavigateSell,
            onNavigateStock = onNavigateStock,
            onNavigateBuy = onNavigateBuy,
            onNavigateProduction = onNavigateProduction,
            onNavigateDebts = onNavigateDebts,
            onNavigateWorkers = onNavigateWorkers,
            onLoadSampleData = onLoadSampleData
        )
        UserRole.SHOP -> ShopWorkerHomeContent(
            snapshot = snapshot,
            worker = currentUser,
            cur = cur,
            onNavigateSell = onNavigateSell,
            onNavigateStock = onNavigateStock
        )
        UserRole.STORAGE, UserRole.SEWING -> StorageWorkerHomeContent(
            snapshot = snapshot,
            worker = currentUser,
            onNavigateStock = onNavigateStock,
            onNavigateProduction = onNavigateProduction
        )
    }
}

@Composable
private fun OwnerHomeContent(
    snapshot: BusinessSnapshot,
    cur: String,
    onNavigateSell: () -> Unit,
    onNavigateStock: () -> Unit,
    onNavigateBuy: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDebts: () -> Unit,
    onNavigateWorkers: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    var showToday by remember { mutableStateOf(true) }
    val dash = if (showToday) snapshot.dashboardToday else snapshot.dashboardAllTime
    val hasAnyTransactions = snapshot.sales.isNotEmpty() || snapshot.purchases.isNotEmpty() || snapshot.materials.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (showToday) "Today's Snapshot" else "All-Time Overview",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = snapshot.settings.businessName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = showToday,
                        onClick = { showToday = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Today") }
                    SegmentedButton(
                        selected = !showToday,
                        onClick = { showToday = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("All") }
                }
            }
        }

        // First-run sample data banner
        if (!hasAnyTransactions) {
            item {
                SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Ready to start tracking",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Start entering sales, or load the workbook's example entries to preview every report.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Button(
                        onClick = onLoadSampleData,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Load Sample Data")
                    }
                }
            }
        }

        // Warnings Banner if any workbook checks fail
        val totalIssues = dash.transfersWithProblems + dash.salesWithStockProblems + dash.negativeStockCount
        if (totalIssues > 0) {
            item {
                WarningBanner(
                    text = "Action needed: ${dash.salesWithStockProblems} sales stock issue(s), ${dash.transfersWithProblems} transfer issue(s), ${dash.negativeStockCount} negative stock count(s).",
                    isError = true
                )
            }
        }

        // Hero Sales & Profit Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BrandColors.TealPrimary)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (showToday) "Sales today" else "Total sales",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = MoneyFormatter.birr(dash.salesTotal, cur),
                                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                        }
                        StatusPill(
                            text = if (dash.netProfit >= 0) "Net +${MoneyFormatter.birr(dash.netProfit, cur)}"
                            else "Net ${MoneyFormatter.birr(dash.netProfit, cur)}",
                            textColor = if (dash.netProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                            backgroundColor = Color.White
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniHeroStat("Cash in", MoneyFormatter.birr(dash.cashReceivedFromSales, cur))
                        MiniHeroStat("On credit", MoneyFormatter.birr(dash.soldOnCreditUnpaid, cur))
                        MiniHeroStat("Gross profit", MoneyFormatter.birr(dash.grossProfit, cur))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniHeroStat("COGS", MoneyFormatter.birr(dash.costOfGoodsSold, cur))
                        MiniHeroStat("Expenses", MoneyFormatter.birr(dash.expensesTotal, cur))
                        MiniHeroStat("Shop pay", MoneyFormatter.birr(dash.shopWorkerPayTotal, cur))
                    }
                    Text(
                        text = "Piece pay is inside pillow cost — never subtracted twice.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("Sell", Icons.Filled.PointOfSale, Modifier.weight(1f), onNavigateSell)
                QuickActionChip("Stock", Icons.Filled.Inventory2, Modifier.weight(1f), onNavigateStock)
                QuickActionChip("Buy", Icons.Filled.ShoppingCart, Modifier.weight(1f), onNavigateBuy)
                QuickActionChip("Make", Icons.Filled.PrecisionManufacturing, Modifier.weight(1f), onNavigateProduction)
            }
        }

        // Debts & Workers KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile(
                    label = "Customers owe you",
                    value = MoneyFormatter.birr(dash.customersOweYou, cur),
                    accent = BrandColors.Terracotta,
                    icon = Icons.Filled.AccountBalanceWallet,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateDebts
                )
                KpiTile(
                    label = "You owe suppliers",
                    value = MoneyFormatter.birr(dash.youOweSuppliers, cur),
                    accent = if (dash.youOweSuppliers > 0) BrandColors.AlertRed else BrandColors.ProfitGreen,
                    icon = Icons.Filled.ReceiptLong,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateDebts
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile(
                    label = "Owed to workers",
                    value = MoneyFormatter.birr(dash.stillOwedToWorkers, cur),
                    subtitle = "Paid: ${MoneyFormatter.birr(dash.cashPaidToWorkersAll, cur)}",
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Filled.Groups,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateWorkers
                )
                KpiTile(
                    label = "Stock value (cost)",
                    value = MoneyFormatter.birr(dash.stockValueAtCost, cur),
                    subtitle = "${dash.lowProductCount} low • ${dash.refillNeededCount} refill",
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Filled.Warehouse,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateStock
                )
            }
        }

        // Materials in hand
        item {
            SectionCard {
                SectionHeader("Raw materials in hand", actionLabel = "Production", onAction = onNavigateProduction)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MaterialPill("Cloth", "${MoneyFormatter.qty(snapshot.costing.clothInHandM)} m", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    MaterialPill("Cotton", "${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    MaterialPill("Covers", "${MoneyFormatter.qty(snapshot.costing.coversInHand)} pcs", Modifier.weight(1f))
                }
                if (snapshot.costing.costPerFinishedPillow > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    MetricRow(
                        label = "Calculated pillow cost (auto)",
                        value = MoneyFormatter.birr(snapshot.costing.costPerFinishedPillow, cur),
                        valueColor = BrandColors.TealPrimary,
                        bold = true
                    )
                }
            }
        }

        // Location Breakdown
        item {
            SectionCard {
                SectionHeader("By location", actionLabel = "Stock", onAction = onNavigateStock)
                dash.locationStats.forEach { loc ->
                    if (loc.locationCode != LocationCodes.GENERAL || loc.expenses > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loc.displayName, style = MaterialTheme.typography.titleMedium)
                                if (loc.locationCode != LocationCodes.GENERAL) {
                                    Text(
                                        "${MoneyFormatter.qty(loc.itemsInStock)} items • Value ${MoneyFormatter.birr(loc.stockValueAtCost, cur)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        "Shared business expenses",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (loc.locationCode != LocationCodes.GENERAL) {
                                    Text(
                                        MoneyFormatter.birr(loc.sales, cur),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                Text(
                                    "Net ${MoneyFormatter.birr(loc.net, cur)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (loc.net >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                }
            }
        }

        // Low Stock & Refill Alerts
        val lowRows = snapshot.stockRows.filter { it.isLow || it.sendToShop1 > 0 || it.sendToShop2 > 0 }
        if (lowRows.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader("Low stock & refill alerts", actionLabel = "Open Stock", onAction = onNavigateStock)
                    lowRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                                val refillNote = buildList {
                                    if (row.sendToShop1 > 0) add("Send ${MoneyFormatter.qty(row.sendToShop1)} → ${snapshot.settings.shop1Name}")
                                    if (row.sendToShop2 > 0) add("Send ${MoneyFormatter.qty(row.sendToShop2)} → ${snapshot.settings.shop2Name}")
                                }.joinToString(" • ")
                                Text(
                                    refillNote.ifBlank { "Total: ${MoneyFormatter.qty(row.totalNow)} left" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (row.isLow) {
                                StatusPill("LOW (${MoneyFormatter.qty(row.totalNow)})", BrandColors.AlertRed, BrandColors.AlertRedBg)
                            } else {
                                StatusPill("REFILL", BrandColors.WarnAmber, BrandColors.WarnAmberBg)
                            }
                        }
                    }
                }
            }
        }

        // Workbook Health Checklist
        item {
            SectionCard {
                SectionHeader("Data health checks")
                MetricRow(
                    "Transfers with a problem",
                    dash.transfersWithProblems.toString(),
                    if (dash.transfersWithProblems == 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                )
                MetricRow(
                    "Sales with stock problem",
                    dash.salesWithStockProblems.toString(),
                    if (dash.salesWithStockProblems == 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                )
                MetricRow(
                    "Stock counts below zero",
                    dash.negativeStockCount.toString(),
                    if (dash.negativeStockCount == 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                )
                MetricRow(
                    "Damaged / lost items",
                    MoneyFormatter.qty(dash.damagedOrLostQty),
                    if (dash.damagedOrLostQty == 0.0) MaterialTheme.colorScheme.onSurface else BrandColors.WarnAmber
                )
            }
        }
    }
}

@Composable
private fun ShopWorkerHomeContent(
    snapshot: BusinessSnapshot,
    worker: WorkerEntity,
    cur: String,
    onNavigateSell: () -> Unit,
    onNavigateStock: () -> Unit
) {
    val shopCode = worker.assignedLocation ?: LocationCodes.SHOP_1
    val shopName = snapshot.locationName(shopCode)
    val today = LocalDate.now()
    val todaySales = snapshot.saleChecks.filter {
        it.sale.locationCode == shopCode && BusinessEngine.epochToLocalDate(it.sale.dateEpochMillis) == today
    }
    val totalToday = todaySales.sumOf { it.total }
    val expectedCash = snapshot.expectedCashForShopOnDate(shopCode, today)
    val creditToday = todaySales.sumOf { it.stillOwed }
    val closedToday = snapshot.dailyClosings.firstOrNull {
        it.locationCode == shopCode && BusinessEngine.epochToLocalDate(it.dateEpochMillis) == today
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(shopName, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Hello, ${worker.name} • Your shop sales & daily cash closing",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BrandColors.TealPrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Today's sales at $shopName", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                    Text(
                        MoneyFormatter.birr(totalToday, cur),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum")
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniHeroStat("Cash in drawer", MoneyFormatter.birr(expectedCash, cur))
                        MiniHeroStat("Sold on credit", MoneyFormatter.birr(creditToday, cur))
                        MiniHeroStat("Sales count", todaySales.size.toString())
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onNavigateSell,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.PointOfSale, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("New Sale")
                }
                OutlinedButton(
                    onClick = onNavigateStock,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Shop Stock")
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Daily cash closing status")
                if (closedToday != null) {
                    StatusPill("CLOSED TODAY", BrandColors.ProfitGreen, BrandColors.ProfitGreenBg)
                    MetricRow("Expected cash", MoneyFormatter.birr(closedToday.expectedCash, cur))
                    MetricRow("Counted cash", MoneyFormatter.birr(closedToday.countedCash, cur))
                    MetricRow(
                        "Difference",
                        MoneyFormatter.birr(closedToday.variance, cur),
                        if (kotlin.math.abs(closedToday.variance) < 0.5) BrandColors.ProfitGreen else BrandColors.AlertRed,
                        bold = true
                    )
                } else {
                    StatusPill("NOT CLOSED YET", BrandColors.WarnAmber, BrandColors.WarnAmberBg)
                    Text(
                        "Open the Sell tab and tap 'Close Day Cash' when the shop closes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageWorkerHomeContent(
    snapshot: BusinessSnapshot,
    worker: WorkerEntity,
    onNavigateStock: () -> Unit,
    onNavigateProduction: () -> Unit
) {
    val refillNeeded = snapshot.stockRows.filter { it.sendToShop1 > 0 || it.sendToShop2 > 0 }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(snapshot.settings.storageName, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Hello, ${worker.name} • Production & stock transfers",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            SectionCard {
                SectionHeader("Materials on hand")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialPill("Cloth", "${MoneyFormatter.qty(snapshot.costing.clothInHandM)} m", Modifier.weight(1f))
                    MaterialPill("Cotton", "${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg", Modifier.weight(1f))
                    MaterialPill("Covers", "${MoneyFormatter.qty(snapshot.costing.coversInHand)} pcs", Modifier.weight(1f))
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onNavigateProduction,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.PrecisionManufacturing, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Production")
                }
                OutlinedButton(
                    onClick = onNavigateStock,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Transfer")
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Covers still with workers")
                snapshot.workerRows.filter { it.coversStillWithWorker > 0.0 }.let { pending ->
                    if (pending.isEmpty()) {
                        Text("All issued covers have been returned!", style = MaterialTheme.typography.bodyMedium, color = BrandColors.ProfitGreen)
                    } else {
                        pending.forEach { w ->
                            MetricRow(w.worker.name, "${MoneyFormatter.qty(w.coversStillWithWorker)} covers", BrandColors.WarnAmber, bold = true)
                        }
                    }
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Shops needing refills (${refillNeeded.size})")
                if (refillNeeded.isEmpty()) {
                    Text("Both shops are at target stock.", style = MaterialTheme.typography.bodyMedium, color = BrandColors.ProfitGreen)
                } else {
                    refillNeeded.forEach { row ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Storage: ${MoneyFormatter.qty(row.storageNow)} • Shop 1 needs ${MoneyFormatter.qty(row.sendToShop1)} • Shop 2 needs ${MoneyFormatter.qty(row.sendToShop2)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniHeroStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White
        )
    }
}

@Composable
private fun MaterialPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
