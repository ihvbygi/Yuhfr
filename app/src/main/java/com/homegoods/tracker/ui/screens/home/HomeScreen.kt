package com.homegoods.tracker.ui.screens.home

import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.entity.PaymentMethod
import androidx.compose.foundation.clickable
import com.homegoods.tracker.domain.AttentionTarget
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.DashboardPeriod
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MathExplanation
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.domain.SmartInsights
import com.homegoods.tracker.ui.components.*
import com.homegoods.tracker.ui.theme.BrandColors
import kotlin.math.abs

@Composable
fun HomeScreen(
    snapshot: BusinessSnapshot,
    onNavigateSell: () -> Unit,
    onNavigateStock: () -> Unit,
    onNavigateBuy: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDebts: () -> Unit,
    onNavigateWorkers: () -> Unit,
    onNavigateClosings: () -> Unit,
    onMarkClosingHandedOver: (Long, Boolean) -> Unit,
    onShareShop1Summary: () -> Unit
) {
    val cur = snapshot.settings.currencySymbol
    var period by remember { mutableStateOf(DashboardPeriod.TODAY) }
    val dash = snapshot.dashboardFor(period)

    val shop1Stat = dash.locationStats.firstOrNull { it.locationCode == LocationCodes.SHOP_1 }
    val shop2Stat = dash.locationStats.firstOrNull { it.locationCode == LocationCodes.SHOP_2 }
    val pendingShop1 = remember(snapshot.dailyClosings) {
        snapshot.dailyClosings.filter { it.locationCode == LocationCodes.SHOP_1 && !it.handedOverToOwner }
    }
    val attentionItems = remember(snapshot) { SmartInsights.buildNeedsAttention(snapshot) }
    val cottonForecast = remember(snapshot) { SmartInsights.cottonRunOutForecast(snapshot) }
    val moneySummary = remember(snapshot) { SmartInsights.computeWhereIsMyMoney(snapshot) }
    var activeMath by remember { mutableStateOf<MathExplanation?>(null) }

    activeMath?.let { exp ->
        ShowTheMathDialog(explanation = exp, onDismiss = { activeMath = null })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DashboardPeriod.entries.forEachIndexed { idx, p ->
                    SegmentedButton(
                        selected = period == p,
                        onClick = { period = p },
                        shape = SegmentedButtonDefaults.itemShape(idx, DashboardPeriod.entries.size)
                    ) { Text(p.label, maxLines = 1) }
                }
            }
        }

        // Main Flat Hero Card: Net profit large (tap to Show the math), Sales | Cash in | Owed to me
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Net profit (${period.label}) • Tap for math",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        text = "Margin ${MoneyFormatter.pct(dash.profitMarginPercent)}",
                        textColor = if (dash.netProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                        backgroundColor = if (dash.netProfit >= 0) BrandColors.ProfitGreenBg else BrandColors.AlertRedBg
                    )
                }
                Text(
                    text = MoneyFormatter.birr(dash.netProfit, cur),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    color = if (dash.netProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    modifier = Modifier.clickable {
                        activeMath = MathExplanation(
                            title = "Net Profit (${period.label})",
                            formula = "Net profit = Sales - COGS - Expenses - Shop worker pay",
                            valuesUsed = "Sales: ${MoneyFormatter.birr(dash.salesTotal, cur)}\n" +
                                "COGS: ${MoneyFormatter.birr(dash.costOfGoodsSold, cur)}\n" +
                                "Expenses: ${MoneyFormatter.birr(dash.expensesTotal, cur)}\n" +
                                "Shop pay: ${MoneyFormatter.birr(dash.shopWorkerPayTotal, cur)}",
                            result = MoneyFormatter.birr(dash.netProfit, cur),
                            sourceNote = "Piece pay (sewing + filling) is inside pillow COGS, never subtracted twice."
                        )
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniFlatStat("Sales", MoneyFormatter.birr(dash.salesTotal, cur))
                    MiniFlatStat("Cash in", MoneyFormatter.birr(dash.cashReceivedFromSales, cur))
                    MiniFlatStat("Owed to me", MoneyFormatter.birr(dash.customersOweYou, cur))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniFlatStat("COGS", MoneyFormatter.birr(dash.costOfGoodsSold, cur))
                    MiniFlatStat("Expenses", MoneyFormatter.birr(dash.expensesTotal, cur))
                    MiniFlatStat("Shop pay", MoneyFormatter.birr(dash.shopWorkerPayTotal, cur))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onNavigateSell,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("New sale") }
                    OutlinedButton(
                        onClick = onNavigateStock,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Stock") }
                }
            }
        }

        // Needs Attention (max 3 items, Section 6.9)
        if (attentionItems.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader("Needs attention")
                    attentionItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (item.target) {
                                        AttentionTarget.CLOSINGS -> onNavigateClosings()
                                        AttentionTarget.MAKE -> onNavigateProduction()
                                        AttentionTarget.BUY -> onNavigateBuy()
                                        AttentionTarget.STOCK -> onNavigateStock()
                                        AttentionTarget.DEBTS -> onNavigateDebts()
                                        AttentionTarget.SELL -> onNavigateSell()
                                        else -> {}
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = if (item.isError) "Check" else "Info",
                                textColor = if (item.isError) BrandColors.AlertRed else BrandColors.WarnAmber,
                                backgroundColor = if (item.isError) BrandColors.AlertRedBg else BrandColors.WarnAmberBg
                            )
                        }
                    }
                }
            }
        }

        // Cotton left & run-out forecast (Section 6.7)
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cotton left", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${MoneyFormatter.qty(snapshot.costing.cottonInHandKg)} kg",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
                        )
                    }
                    StatusPill(
                        text = cottonForecast,
                        textColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                }
            }
        }

        // Where is my money? (Section 6.6)
        item {
            SectionCard {
                SectionHeader("Where is my money?")
                MetricRow("Cotton value", MoneyFormatter.birr(moneySummary.cottonValue, cur))
                MetricRow("Cloth value", MoneyFormatter.birr(moneySummary.clothValue, cur))
                MetricRow("Finished stock (cost)", MoneyFormatter.birr(moneySummary.finishedStockValue, cur))
                MetricRow("Customers owe you", MoneyFormatter.birr(moneySummary.customerDebts, cur))
                MetricRow("Cash collected (all)", MoneyFormatter.birr(moneySummary.cashCollectedAllTime, cur))
                MetricRow("Less: supplier debts", "-${MoneyFormatter.birr(moneySummary.supplierDebts, cur)}", BrandColors.AlertRed)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow("Estimated total", MoneyFormatter.birr(moneySummary.netWorth, cur), MaterialTheme.colorScheme.primary, bold = true)
            }
        }

        // Warnings Banner if any data checks fail
        val totalIssues = dash.transfersWithProblems + dash.salesWithStockProblems + dash.negativeStockCount
        if (totalIssues > 0) {
            item {
                WarningBanner(
                    text = "Action needed: ${dash.salesWithStockProblems} sales stock issue(s), ${dash.transfersWithProblems} transfer issue(s), ${dash.negativeStockCount} negative stock count(s).",
                    isError = true
                )
            }
        }

        // Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("Sell", Icons.Filled.PointOfSale, Modifier.weight(1f), onNavigateSell)
                QuickActionChip("Buy", Icons.Filled.ShoppingCart, Modifier.weight(1f), onNavigateBuy)
                QuickActionChip("Make", Icons.Filled.PrecisionManufacturing, Modifier.weight(1f), onNavigateProduction)
                QuickActionChip("Stock", Icons.Filled.Inventory2, Modifier.weight(1f), onNavigateStock)
            }
        }

        // Innovative Owner's Remote Check-In: Shop 2 (Owner) vs Shop 1 (Son & Worker)
        item {
            SectionCard {
                SectionHeader(
                    title = "Shop 2 vs Shop 1 Check-In",
                    actionLabel = "Share S1",
                    onAction = onShareShop1Summary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShopMiniCard(
                        title = snapshot.settings.shop2Name,
                        badge = "You",
                        sales = shop2Stat?.sales ?: 0.0,
                        net = shop2Stat?.net ?: 0.0,
                        cash = shop2Stat?.cashCollected ?: 0.0,
                        digital = shop2Stat?.digitalCollected ?: 0.0,
                        stockVal = shop2Stat?.stockValueAtCost ?: 0.0,
                        cur = cur,
                        accent = BrandColors.TealPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ShopMiniCard(
                        title = snapshot.settings.shop1Name,
                        badge = snapshot.settings.shop1ManagerName,
                        sales = shop1Stat?.sales ?: 0.0,
                        net = shop1Stat?.net ?: 0.0,
                        cash = shop1Stat?.cashCollected ?: 0.0,
                        digital = shop1Stat?.digitalCollected ?: 0.0,
                        stockVal = shop1Stat?.stockValueAtCost ?: 0.0,
                        cur = cur,
                        accent = BrandColors.Terracotta,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (pendingShop1.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    val latestPending = pendingShop1.first()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${pendingShop1.size} Shop 1 cash handover pending",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.WarnAmber
                            )
                            Text(
                                "${MoneyFormatter.birr(dash.pendingHandoverCash, cur)} awaiting receipt from ${snapshot.settings.shop1ManagerName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onMarkClosingHandedOver(latestPending.id, true) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Received", maxLines = 1)
                        }
                    }
                    TextButton(
                        onClick = onNavigateClosings,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("View all daily closings →")
                    }
                }
            }
        }

        // 7-Day Sales & Profit Chart
        item {
            SectionCard {
                SectionHeader("7-day sales & profit trend")
                SalesProfitBarChart(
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

        // Materials & Pillow Manufacturing Capacity
        item {
            val c = snapshot.costing
            SectionCard {
                SectionHeader("Raw materials & capacity", actionLabel = "Produce", onAction = onNavigateProduction)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MaterialPill(
                        "White Abujedi",
                        "${MoneyFormatter.qty(c.whiteCloth.remainingKg)} kg",
                        "~${MoneyFormatter.qty(c.whiteCloth.remainingMetersEst)} m",
                        Modifier.weight(1f)
                    )
                    MaterialPill(
                        "Color Cherke",
                        "${MoneyFormatter.qty(c.colorCloth.remainingKg)} kg",
                        "~${MoneyFormatter.qty(c.colorCloth.remainingMetersEst)} m",
                        Modifier.weight(1f)
                    )
                    MaterialPill(
                        "Cotton",
                        "${MoneyFormatter.qty(c.cottonInHandKg)} kg",
                        "${MoneyFormatter.qty(c.coversInHand)} covers",
                        Modifier.weight(1f)
                    )
                }

                if (c.pillowEconomics.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    c.pillowEconomics.forEach { econ ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    econ.product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${MoneyFormatter.qty(econ.configuredCottonKgPerUnit)} kg/pc • Cost ${MoneyFormatter.birr(econ.totalUnitCost, cur)} • Sell ${MoneyFormatter.birr(econ.sellingPrice, cur)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "Up to ${econ.maxCanProduceNow}",
                                textColor = if (econ.maxCanProduceNow > 0) BrandColors.TealDark else BrandColors.AlertRed,
                                backgroundColor = if (econ.maxCanProduceNow > 0) BrandColors.TealContainer else BrandColors.AlertRedBg
                            )
                        }
                    }
                }

                if (abs(c.cottonVarianceTotalKg) > 0.05) {
                    val isWaste = c.cottonVarianceTotalKg > 0
                    WarningBanner(
                        text = if (isWaste) {
                            "Cotton pull variance: +${MoneyFormatter.qty(c.cottonVarianceTotalKg)} kg over fixed recipe (~${MoneyFormatter.birr(c.cottonVarianceCostTotal, cur)} extra)."
                        } else {
                            "Cotton saved: ${MoneyFormatter.qty(-c.cottonVarianceTotalKg)} kg under fixed recipe!"
                        },
                        isError = isWaste
                    )
                }
            }
        }

        // Payment channel breakdown
        if (dash.salesTotal > 0) {
            item {
                SectionCard {
                    SectionHeader("Payments collected (${period.label})")
                    PaymentMethod.entries.forEach { method ->
                        val amt = dash.paymentBreakdown[method] ?: 0.0
                        if (amt > 0.0) {
                            val frac = (amt / dash.salesTotal.coerceAtLeast(1.0)).toFloat()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                MetricRow(
                                    method.displayName,
                                    MoneyFormatter.birr(amt, cur),
                                    if (method.countsAsDrawerCash) BrandColors.TealPrimary else BrandColors.Terracotta
                                )
                                AnimatedUsageBar(
                                    fraction = frac,
                                    color = if (method.countsAsDrawerCash) BrandColors.TealPrimary else BrandColors.Terracotta
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Products
        if (dash.topProducts.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader("Top selling items (${period.label})")
                    dash.topProducts.forEach { tp ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tp.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${MoneyFormatter.qty(tp.qtySold)} sold",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    MoneyFormatter.birr(tp.revenue, cur),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
                                )
                                Text(
                                    "Profit ${MoneyFormatter.birr(tp.profit, cur)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (tp.profit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
                                )
                            }
                        }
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

        // Data Health Checks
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
private fun ShopMiniCard(
    title: String,
    badge: String,
    sales: Double,
    net: Double,
    cash: Double,
    digital: Double,
    stockVal: Double,
    cur: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                MoneyFormatter.birr(sales, cur),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Net ${MoneyFormatter.birr(net, cur)}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = if (net >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed
            )
            Text(
                "Cash ${MoneyFormatter.qty(cash)} • Dig ${MoneyFormatter.qty(digital)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Stock ${MoneyFormatter.birr(stockVal, cur)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniFlatStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MaterialPill(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = BrandColors.TealPrimary, maxLines = 1)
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
            modifier = Modifier.padding(vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
