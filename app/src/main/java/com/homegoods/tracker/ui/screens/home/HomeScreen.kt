package com.homegoods.tracker.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.data.local.entity.WorkerEntity
import com.homegoods.tracker.domain.BusinessEngine
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.DashboardPeriod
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
    var selectedPeriod by remember { mutableStateOf(DashboardPeriod.TODAY) }
    val dash = snapshot.dashboardFor(selectedPeriod)
    val hasAnyTransactions = snapshot.sales.isNotEmpty() || snapshot.purchases.isNotEmpty() || snapshot.materials.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (selectedPeriod) {
                                DashboardPeriod.TODAY -> "Today's Business"
                                DashboardPeriod.WEEK -> "Last 7 Days"
                                DashboardPeriod.MONTH -> "Last 30 Days"
                                DashboardPeriod.ALL -> "All-Time Summary"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${snapshot.settings.businessName} • 1 Storage, 2 Shops",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DashboardPeriod.entries.forEachIndexed { idx, p ->
                        SegmentedButton(
                            selected = selectedPeriod == p,
                            onClick = { selectedPeriod = p },
                            shape = SegmentedButtonDefaults.itemShape(idx, DashboardPeriod.entries.size)
                        ) { Text(p.label) }
                    }
                }
            }
        }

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
                                "Start describing & selling goods directly, or load sample data to preview charts and reports.",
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

        val totalIssues = dash.transfersWithProblems + dash.salesWithStockProblems + dash.negativeStockCount
        if (totalIssues > 0) {
            item {
                WarningBanner(
                    text = "Action needed: ${dash.salesWithStockProblems} sales stock issue(s), ${dash.transfersWithProblems} transfer issue(s), ${dash.negativeStockCount} negative stock count(s).",
                    isError = true
                )
            }
        }

        // Gradient Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(BrandColors.TealDeep, BrandColors.TealPrimary, BrandColors.TealSoft)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Sales (${selectedPeriod.label})",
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
                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniHeroStat("Cash", MoneyFormatter.birr(dash.cashReceivedFromSales, cur))
                            MiniHeroStat("Telebirr/Bank", MoneyFormatter.birr(dash.digitalReceivedFromSales, cur))
                            MiniHeroStat("Credit owed", MoneyFormatter.birr(dash.soldOnCreditUnpaid, cur))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniHeroStat("COGS", MoneyFormatter.birr(dash.costOfGoodsSold, cur))
                            MiniHeroStat("Expenses", MoneyFormatter.birr(dash.expensesTotal, cur))
                            MiniHeroStat("Gross profit", MoneyFormatter.birr(dash.grossProfit, cur))
                        }
                        Text(
                            text = "Shop worker pay: ${MoneyFormatter.birr(dash.shopWorkerPayTotal, cur)} • Piece pay stays in pillow cost.",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.74f)
                        )
                    }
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
                QuickActionChip("Produce", Icons.Filled.PrecisionManufacturing, Modifier.weight(1f), onNavigateProduction)
            }
        }

        // 7-Day Sales & Profit Bar Chart
        item {
            SectionCard {
                SectionHeader("7-day sales & profit trend")
                WeeklySalesProfitChart(
                    points = snapshot.last7DaysChart,
                    currencySymbol = cur
                )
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
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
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

        // Top Selling Goods Leaderboard
        if (dash.topProducts.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader("Top selling items (${selectedPeriod.label})")
                    dash.topProducts.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "#${idx + 1}",
                                    textColor = MaterialTheme.colorScheme.primary,
                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer
                                )
                                Column {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${MoneyFormatter.qty(item.qtySold)} sold • Profit ${MoneyFormatter.birr(item.profit, cur)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                MoneyFormatter.birr(item.revenue, cur),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }

        // Raw Materials in Hand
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
    val breakdown = snapshot.drawerBreakdownForShopOnDate(shopCode, today)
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
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(BrandColors.TealDeep, BrandColors.TealPrimary)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Today's sales at $shopName", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                        Text(
                            MoneyFormatter.birr(totalToday, cur),
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum")
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniHeroStat("Cash in drawer", MoneyFormatter.birr(breakdown.physicalCashExpected, cur))
                            MiniHeroStat("Telebirr/Bank", MoneyFormatter.birr(breakdown.digitalReceived, cur))
                            MiniHeroStat("On credit", MoneyFormatter.birr(creditToday, cur))
                        }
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
                    MetricRow("Expected drawer cash", MoneyFormatter.birr(closedToday.expectedCash, cur))
                    MetricRow("Digital (Telebirr/Bank)", MoneyFormatter.birr(closedToday.digitalReceived, cur), BrandColors.TelebirrBlue)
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
                        "Open the Sell tab and tap 'Close Cash' when the shop closes.",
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
        shape = RoundedCornerShape(14.dp),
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
