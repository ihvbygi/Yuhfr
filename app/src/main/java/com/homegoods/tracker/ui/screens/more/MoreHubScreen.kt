package com.homegoods.tracker.ui.screens.more

import com.homegoods.tracker.ui.components.EditRecordButton
import com.homegoods.tracker.ui.components.ConfirmDeleteButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.repository.SyncStatus
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.Categories
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.ui.components.*
import androidx.compose.ui.platform.LocalContext
import com.homegoods.tracker.domain.DashboardPeriod
import com.homegoods.tracker.domain.ReportExporter
import com.homegoods.tracker.ui.theme.BrandColors
import java.time.LocalDate
import kotlin.math.abs

enum class MoreSection(val title: String) {
    HUB("More"),
    DEBTS("Debts & Payments"),
    WORKERS("Staff & Pay"),
    EXPENSES("Expenses"),
    PRODUCTS("Products & Pillow Types"),
    CLOSINGS("Daily Closings & Handovers"),
    REPORTS("Reports (CSV & PDF)"),
    SETTINGS("Settings & Backup")
}

@Composable
fun MoreHubScreen(
    snapshot: BusinessSnapshot,
    syncStatus: SyncStatus,
    initialSection: MoreSection = MoreSection.HUB,
    onOpenProduction: () -> Unit,
    onRecordDebtPayment: (partyId: Long, amount: Double, method: PaymentMethod, locationCode: String?, note: String, businessDate: String, paidFromDrawer: String?) -> Unit,
    onSaveParty: (PartyEntity) -> Unit,
    onRecordWorkerPay: (workerId: Long, payType: WorkerPayType, customAmount: Double?, method: PaymentMethod, note: String, businessDate: String, paidFromDrawer: String?) -> Unit,
    onSaveWorker: (WorkerEntity) -> Unit,
    onUpdateWorkerPin: (workerId: Long, newPin: String) -> Unit,
    onRecordExpense: (category: String, locationCode: String, description: String, amount: Double, method: PaymentMethod, paidTo: String, businessDate: String, paidFromDrawer: String?) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onDeleteWorkerPay: (Long) -> Unit,
    onDeleteDebtPayment: (Long) -> Unit,
    onMarkClosingHandedOver: (Long, Boolean) -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onExportBackup: () -> Unit,
    onExportSalesCsv: () -> Unit,
    onCheckSync: () -> Unit
) {
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    val cur = snapshot.settings.currencySymbol

    Column(modifier = Modifier.fillMaxSize()) {
        if (section != MoreSection.HUB) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { section = MoreSection.HUB }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(section.title, style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        }

        when (section) {
            MoreSection.HUB -> HubMenu(snapshot, cur, onOpenProduction) { section = it }
            MoreSection.DEBTS -> DebtsSection(snapshot, cur, onRecordDebtPayment, onSaveParty, onDeleteDebtPayment)
            MoreSection.WORKERS -> WorkersSection(snapshot, cur, onRecordWorkerPay, onSaveWorker, onDeleteWorkerPay)
            MoreSection.EXPENSES -> ExpensesSection(snapshot, cur, onRecordExpense, onDeleteExpense)
            MoreSection.PRODUCTS -> ProductsCatalogSection(snapshot, cur, onSaveProduct)
            MoreSection.CLOSINGS -> ClosingsAuditSection(snapshot, cur, onMarkClosingHandedOver)
            MoreSection.REPORTS -> ReportsSection(snapshot, cur)
            MoreSection.SETTINGS -> SettingsSection(
                snapshot = snapshot,
                syncStatus = syncStatus,
                onSaveSettings = onSaveSettings,
                onUpdateWorkerPin = onUpdateWorkerPin,
                onSaveWorker = onSaveWorker,
                onExportBackup = onExportBackup,
                onExportSalesCsv = onExportSalesCsv,
                onCheckSync = onCheckSync
            )
        }
    }
}

@Composable
private fun HubMenu(
    snapshot: BusinessSnapshot,
    cur: String,
    onOpenProduction: () -> Unit,
    onOpen: (MoreSection) -> Unit
) {
    val dash = snapshot.dashboardAllTime
    val entries = listOf(
        Triple(MoreSection.DEBTS, Icons.Filled.AccountBalanceWallet, "Customers owe ${MoneyFormatter.birr(dash.customersOweYou, cur)} • Suppliers ${MoneyFormatter.birr(dash.youOweSuppliers, cur)}"),
        Triple(MoreSection.WORKERS, Icons.Filled.Groups, "Still owed: ${MoneyFormatter.birr(dash.stillOwedToWorkers, cur)}"),
        Triple(MoreSection.EXPENSES, Icons.Filled.ReceiptLong, "Total recorded: ${MoneyFormatter.birr(dash.expensesTotal, cur)}"),
        Triple(MoreSection.PRODUCTS, Icons.Filled.Category, "${snapshot.products.size} items • edit pillow cotton kg & prices"),
        Triple(MoreSection.CLOSINGS, Icons.Filled.FactCheck, "${snapshot.dailyClosings.size} closings • ${dash.pendingHandoverCount} Shop 1 pending"),
        Triple(MoreSection.REPORTS, Icons.Filled.Assessment, "By day, week, month, item & shop (CSV / PDF)"),
        Triple(MoreSection.SETTINGS, Icons.Filled.Settings, "Shops, cloth m/kg, optional PIN lock, exports")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Business Tools", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Owner workspace for ${snapshot.settings.shop2Name} & ${snapshot.settings.shop1Name}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            SectionCard(
                modifier = Modifier.clickable { onOpenProduction() },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Filled.PrecisionManufacturing, contentDescription = null, tint = BrandColors.TealPrimary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pillow Production & Cost Simulator", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BrandColors.TealDark)
                        Text(
                            "White Abujedi & Color Cherke sewing, filling & batch profit math",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = BrandColors.TealDark)
                }
            }
        }
        items(entries) { (sec, icon, sub) ->
            SectionCard(modifier = Modifier.clickable { onOpen(sec) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sec.title, style = MaterialTheme.typography.titleMedium)
                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DebtsSection(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordPayment: (Long, Double, PaymentMethod, String?, String, String, String?) -> Unit,
    onSaveParty: (PartyEntity) -> Unit,
    onDeletePayment: (Long) -> Unit
) {
    var filterType by remember { mutableStateOf(PartyType.CUSTOMER) }
    var showAddParty by remember { mutableStateOf(false) }
    var payParty by remember { mutableStateOf<PartyEntity?>(null) }

    val filtered = snapshot.debtRows.filter { it.party.type == filterType }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    label = "Customers owe you",
                    value = MoneyFormatter.birr(snapshot.dashboardAllTime.customersOweYou, cur),
                    accent = BrandColors.Terracotta,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "You owe suppliers",
                    value = MoneyFormatter.birr(snapshot.dashboardAllTime.youOweSuppliers, cur),
                    accent = BrandColors.AlertRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    SegmentedButton(filterType == PartyType.CUSTOMER, { filterType = PartyType.CUSTOMER }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Customers") }
                    SegmentedButton(filterType == PartyType.SUPPLIER, { filterType = PartyType.SUPPLIER }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Suppliers") }
                }
                FilledTonalIconButton(onClick = { showAddParty = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add")
                }
            }
        }
        items(filtered, key = { it.party.id }) { row ->
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.party.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Opening ${MoneyFormatter.birr(row.party.openingBalance, cur)} + Credit ${MoneyFormatter.birr(row.creditAdded, cur)} − Paid ${MoneyFormatter.birr(row.payments, cur)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        MoneyFormatter.birr(row.remaining, cur),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = if (row.remaining > 0) BrandColors.AlertRed else BrandColors.ProfitGreen
                    )
                    EditRecordButton(row.party)
                }
                FilledTonalButton(
                    onClick = { payParty = row.party },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (row.party.type == PartyType.CUSTOMER) "Record Customer Payment" else "Record Supplier Payment")
                }
            }
        }
        item { SectionHeader("Payment history (${snapshot.debtPayments.size})") }
        items(snapshot.debtPayments.take(20), key = { it.id }) { p ->
            val name = snapshot.partyById(p.partyId)?.name ?: "Party"
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Text("${formatShortDate(p.dateEpochMillis)} • ${p.paymentMethod.displayName} • ${p.note.ifBlank { "Payment" }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(MoneyFormatter.birr(p.amount, cur), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                    EditRecordButton(p)
                    ConfirmDeleteButton { onDeletePayment(p.id) }
                }
            }
        }
    }

    if (showAddParty) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var oldBal by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddParty = false },
            title = { Text("Add ${if (filterType == PartyType.CUSTOMER) "Customer" else "Supplier"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    NumberInputField(oldBal, { oldBal = it }, "Old balance before app", suffix = cur)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSaveParty(PartyEntity(name = name.trim(), type = filterType, phone = phone.trim(), openingBalanceSantim = com.homegoods.tracker.domain.Units.birrToSantim(oldBal.toDoubleOrNull() ?: 0.0)))
                        showAddParty = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddParty = false }) { Text("Cancel") } }
        )
    }

    payParty?.let { party ->
        var businessDate by remember { mutableStateOf(LocalDate.now().toString()) }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var note by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf(LocationCodes.SHOP_2) }
        AlertDialog(
            onDismissRequest = { payParty = null },
            title = { Text("Payment: ${party.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it },
                        labelPrefix = "Date",
                        modifier = Modifier.fillMaxWidth()
                    )
                    NumberInputField(amountText, { amountText = it }, "Amount", suffix = cur)
                    PaymentMethodChipRow(selected = method, onSelect = { method = it })
                    if (party.type == PartyType.CUSTOMER) {
                        DropdownPickerField("Received at", snapshot.locationName(loc), LocationCodes.STOCK_LOCATIONS, { snapshot.locationName(it) }, { loc = it })
                    } else if (method == PaymentMethod.CASH) {
                        DropdownPickerField("Paid from drawer", snapshot.locationName(loc), LocationCodes.STOCK_LOCATIONS, { snapshot.locationName(it) }, { loc = it })
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        onRecordPayment(
                            party.id,
                            amountText.toDoubleOrNull() ?: 0.0,
                            method,
                            if (party.type == PartyType.CUSTOMER) loc else null,
                            note,
                            businessDate,
                            if (method == PaymentMethod.CASH) loc else null
                        )
                        payParty = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { payParty = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WorkersSection(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordPay: (Long, WorkerPayType, Double?, PaymentMethod, String, String, String?) -> Unit,
    onSaveWorker: (WorkerEntity) -> Unit,
    onDeletePay: (Long) -> Unit
) {
    var payWorker by remember { mutableStateOf<WorkerEntity?>(null) }
    var editMonthsWorker by remember { mutableStateOf<WorkerEntity?>(null) }
    var showAddWorker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Piece pay is inside pillow cost. Negative 'Still owed' means advance paid ahead.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { showAddWorker = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        items(snapshot.workerRows, key = { it.worker.id }) { row ->
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.worker.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${row.worker.role.name.lowercase().replaceFirstChar { it.uppercase() }} • " +
                                if (row.worker.role == UserRole.SHOP) "Salary ${MoneyFormatter.birr(row.worker.baseMonthlySalary, cur)}/mo (${MoneyFormatter.qty(row.worker.monthsWorked)} mo)"
                                else "Rate ${MoneyFormatter.birr(row.worker.ratePerPiece, cur)}/pc",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (row.stillOwed >= 0) "Owed ${MoneyFormatter.birr(row.stillOwed, cur)}" else "Adv ${MoneyFormatter.birr(-row.stillOwed, cur)}",
                        textColor = if (row.stillOwed > 0) BrandColors.AlertRed else BrandColors.ProfitGreen,
                        backgroundColor = if (row.stillOwed > 0) BrandColors.AlertRedBg else BrandColors.ProfitGreenBg
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Earned: ${MoneyFormatter.birr(row.earned, cur)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Paid: ${MoneyFormatter.birr(row.paidSoFar, cur)}", style = MaterialTheme.typography.bodyMedium)
                }
                if (row.worker.role == UserRole.STORAGE && (row.coversGiven > 0 || row.coversStillWithWorker != 0.0)) {
                    Text(
                        "Covers: ${MoneyFormatter.qty(row.coversGiven)} • Made: ${MoneyFormatter.qty(row.pillowsMade)} • Held: ${MoneyFormatter.qty(row.coversStillWithWorker)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (row.coversStillWithWorker > 0) BrandColors.WarnAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (abs(row.cottonVarianceKg) > 0.05) {
                    StatusPill(
                        text = "Cotton variance: ${if (row.cottonVarianceKg > 0) "+" else ""}${MoneyFormatter.qty(row.cottonVarianceKg)} kg",
                        textColor = if (row.cottonVarianceKg > 0) BrandColors.AlertRed else BrandColors.ProfitGreen,
                        backgroundColor = if (row.cottonVarianceKg > 0) BrandColors.AlertRedBg else BrandColors.ProfitGreenBg
                    )
                }
                if (row.worker.role == UserRole.SEWING && row.clothGivenM > 0) {
                    Text(
                        "Cloth given: ${MoneyFormatter.qty(row.clothGivenM)} m • Covers sewn: ${MoneyFormatter.qty(row.coversSewn)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { payWorker = row.worker }, shape = RoundedCornerShape(10.dp)) {
                        Text("Pay Worker")
                    }
                    if (row.worker.role == UserRole.SHOP) {
                        OutlinedButton(onClick = { editMonthsWorker = row.worker }, shape = RoundedCornerShape(10.dp)) {
                            Text("Months Worked")
                        }
                    }
                }
            }
        }
        item { SectionHeader("Payment log (${snapshot.workerPays.size})") }
        items(snapshot.workerPays.take(20), key = { it.id }) { wp ->
            val wName = snapshot.workerById(wp.workerId)?.name ?: "Worker"
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$wName • ${wp.payType.displayName}", style = MaterialTheme.typography.titleMedium)
                        Text("${formatShortDate(wp.dateEpochMillis)} • ${wp.paymentMethod.displayName} • ${wp.note}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(MoneyFormatter.birr(wp.amountPaid, cur), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                    EditRecordButton(wp)
                    ConfirmDeleteButton { onDeletePay(wp.id) }
                }
            }
        }
    }

    if (showAddWorker) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.STORAGE) }
        var rateText by remember { mutableStateOf("8") }
        AlertDialog(
            onDismissRequest = { showAddWorker = false },
            title = { Text("Add Staff Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    DropdownPickerField("Role", role.name, listOf(UserRole.SHOP, UserRole.STORAGE, UserRole.SEWING), { it.name }, { role = it })
                    NumberInputField(
                        rateText,
                        { rateText = it },
                        if (role == UserRole.SHOP) "Monthly salary" else "Rate per piece",
                        suffix = cur
                    )
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val salt = PinHasher.generateSalt()
                    val rateSantim = com.homegoods.tracker.domain.Units.birrToSantim(rateText.toDoubleOrNull() ?: 0.0)
                    onSaveWorker(
                        WorkerEntity(
                            name = name.trim(),
                            role = role,
                            assignedLocation = if (role == UserRole.SHOP) LocationCodes.SHOP_1 else LocationCodes.STORAGE,
                            ratePerPieceSantim = if (role == UserRole.SHOP) 0L else rateSantim,
                            baseMonthlySalarySantim = if (role == UserRole.SHOP) rateSantim else 0L,
                            legacyMonthsWorked = if (role == UserRole.SHOP) 1.0 else 0.0,
                            pinHash = PinHasher.hash("0000", salt),
                            pinSalt = salt
                        )
                    )
                    showAddWorker = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddWorker = false }) { Text("Cancel") } }
        )
    }

    payWorker?.let { w ->
        var businessDate by remember { mutableStateOf(LocalDate.now().toString()) }
        var type by remember { mutableStateOf(if (w.role == UserRole.SHOP) WorkerPayType.DAILY_EXTRA else WorkerPayType.PIECE_PAY) }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var drawer by remember { mutableStateOf(LocationCodes.SHOP_2) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { payWorker = null },
            title = { Text("Pay ${w.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it },
                        labelPrefix = "Date",
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownPickerField("Payment type", type.displayName, WorkerPayType.entries, { it.displayName }, { type = it })
                    val stdHint = when (type) {
                        WorkerPayType.DAILY_EXTRA -> "Leave blank for standard ${MoneyFormatter.birr(snapshot.settings.dailyExtraBirr, cur)}"
                        WorkerPayType.MONTHLY_EXTRA -> "Leave blank for standard ${MoneyFormatter.birr(snapshot.settings.monthlyExtraBirr, cur)}"
                        WorkerPayType.SALARY -> "Leave blank for base ${MoneyFormatter.birr(w.baseMonthlySalary, cur)}"
                        else -> "Enter amount paid"
                    }
                    NumberInputField(amountText, { amountText = it }, "Amount", suffix = cur, supportingText = stdHint)
                    PaymentMethodChipRow(selected = method, onSelect = { method = it })
                    if (method == PaymentMethod.CASH) {
                        DropdownPickerField("Paid from drawer", snapshot.locationName(drawer), LocationCodes.STOCK_LOCATIONS, { snapshot.locationName(it) }, { drawer = it })
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val custom = amountText.toDoubleOrNull()
                val canSave = custom != null && custom > 0 || type == WorkerPayType.DAILY_EXTRA || type == WorkerPayType.MONTHLY_EXTRA || type == WorkerPayType.SALARY
                Button(enabled = canSave, onClick = {
                    onRecordPay(w.id, type, custom, method, note, businessDate, if (method == PaymentMethod.CASH) drawer else null)
                    payWorker = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { payWorker = null }) { Text("Cancel") } }
        )
    }

    editMonthsWorker?.let { w ->
        var mText by remember { mutableStateOf(MoneyFormatter.qty(w.monthsWorked)) }
        AlertDialog(
            onDismissRequest = { editMonthsWorker = null },
            title = { Text("Months worked: ${w.name}") },
            text = { NumberInputField(mText, { mText = it }, "Months worked so far") },
            confirmButton = {
                Button(onClick = {
                    onSaveWorker(w.copy(legacyMonthsWorked = mText.toDoubleOrNull() ?: 0.0))
                    editMonthsWorker = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editMonthsWorker = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ExpensesSection(
    snapshot: BusinessSnapshot,
    cur: String,
    onRecordExpense: (String, String, String, Double, PaymentMethod, String, String, String?) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    var businessDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var category by remember { mutableStateOf(Categories.EXPENSE_CATEGORIES.first()) }
    var loc by remember { mutableStateOf(LocationCodes.SHOP_2) }
    var drawer by remember { mutableStateOf(LocationCodes.SHOP_2) }
    var desc by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidTo by remember { mutableStateOf("") }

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
                    Text("Add expense", style = MaterialTheme.typography.titleMedium)
                    BusinessDatePickerButton(
                        businessDate = businessDate,
                        onDateSelected = { businessDate = it }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownPickerField("Category", category, Categories.EXPENSE_CATEGORIES, { it }, { category = it }, Modifier.weight(1f))
                    DropdownPickerField("Location", snapshot.locationName(loc), LocationCodes.EXPENSE_LOCATIONS, { snapshot.locationName(it) }, { loc = it }, Modifier.weight(1f))
                }
                OutlinedTextField(desc, { desc = it }, label = { Text("What was it for?") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(amountText, { amountText = it }, "Amount", Modifier.weight(1f), suffix = cur)
                    OutlinedTextField(paidTo, { paidTo = it }, label = { Text("Paid to") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                PaymentMethodChipRow(selected = method, onSelect = { method = it })
                if (method == PaymentMethod.CASH) {
                    DropdownPickerField("Paid from drawer", snapshot.locationName(drawer), LocationCodes.STOCK_LOCATIONS, { snapshot.locationName(it) }, { drawer = it })
                }
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: return@Button
                        onRecordExpense(category, loc, desc.ifBlank { category }, amt, method, paidTo, businessDate, if (method == PaymentMethod.CASH) drawer else null)
                        desc = ""
                        amountText = ""
                        paidTo = ""
                    },
                    enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Expense") }
            }
        }
        item { SectionHeader("Expense history (${snapshot.expenses.size})") }
        items(snapshot.expenses.take(25), key = { it.id }) { e ->
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${e.category} • ${e.description}", style = MaterialTheme.typography.titleMedium)
                        Text("${snapshot.locationName(e.locationCode)} • ${e.paymentMethod.displayName} • ${formatShortDate(e.dateEpochMillis)}" + if (e.paidTo.isNotBlank()) " • ${e.paidTo}" else "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(MoneyFormatter.birr(e.amount, cur), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                    EditRecordButton(e)
                    ConfirmDeleteButton { onDeleteExpense(e.id) }
                }
            }
        }
    }
}

@Composable
private fun ProductsCatalogSection(
    snapshot: BusinessSnapshot,
    cur: String,
    onSaveProduct: (ProductEntity) -> Unit
) {
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var addingNew by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { addingNew = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add Product or Pillow Type")
            }
        }
        items(snapshot.stockRows, key = { it.product.id }) { row ->
            SectionCard(modifier = Modifier.clickable { editing = row.product }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.product.name, style = MaterialTheme.typography.titleMedium)
                        val recipe = if (row.product.type == ProductType.MADE) {
                            " • ${(row.product.clothKind ?: MaterialKind.CLOTH_WHITE).shortName} • ${MoneyFormatter.qty(row.product.cottonKgPerUnit ?: 0.5)} kg/pc"
                        } else ""
                        Text("${row.product.category} • ${row.product.type.name}$recipe", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(MoneyFormatter.birr(row.product.sellingPrice, cur), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Cost ${MoneyFormatter.birr(row.costUsed, cur)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (addingNew || editing != null) {
        val p = editing
        var name by remember(p?.id) { mutableStateOf(p?.name ?: "") }
        var cat by remember(p?.id) { mutableStateOf(p?.category ?: "Pillow") }
        var type by remember(p?.id) { mutableStateOf(p?.type ?: ProductType.MADE) }
        var clothKind by remember(p?.id) { mutableStateOf((p?.clothKind ?: MaterialKind.CLOTH_WHITE).normalized) }
        var cottonKg by remember(p?.id) { mutableStateOf(p?.cottonKgPerUnit?.let { MoneyFormatter.qty(it).replace(",", "") } ?: "0.5") }
        var metersPerCover by remember(p?.id) { mutableStateOf(p?.metersPerCover?.let { MoneyFormatter.qty(it).replace(",", "") } ?: "0.5") }
        var price by remember(p?.id) { mutableStateOf(p?.sellingPrice?.let { MoneyFormatter.qty(it).replace(",", "") } ?: "") }
        var manualCost by remember(p?.id) { mutableStateOf(p?.manualCost?.let { MoneyFormatter.qty(it).replace(",", "") } ?: "") }
        var low by remember(p?.id) { mutableStateOf(p?.lowStockLevel?.let { MoneyFormatter.qty(it).replace(",", "") } ?: "5") }

        AlertDialog(
            onDismissRequest = { addingNew = false; editing = null },
            title = { Text(if (p == null) "New Product / Pillow Type" else "Edit ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    DropdownPickerField("Category", cat, Categories.PRODUCT_CATEGORIES, { it }, { cat = it })
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(type == ProductType.BOUGHT, { type = ProductType.BOUGHT }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Bought") }
                        SegmentedButton(type == ProductType.MADE, { type = ProductType.MADE }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Made Pillow") }
                    }
                    if (type == ProductType.MADE) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            MaterialKind.clothKinds.forEachIndexed { idx, mk ->
                                SegmentedButton(
                                    selected = clothKind == mk,
                                    onClick = { clothKind = mk },
                                    shape = SegmentedButtonDefaults.itemShape(idx, 2)
                                ) { Text(mk.shortName, maxLines = 1) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputField(cottonKg, { cottonKg = it }, "Cotton / pillow", Modifier.weight(1f), suffix = "kg")
                            NumberInputField(metersPerCover, { metersPerCover = it }, "Cloth / cover", Modifier.weight(1f), suffix = "m")
                        }
                    }
                    NumberInputField(price, { price = it }, "Selling price", suffix = cur)
                    NumberInputField(manualCost, { manualCost = it }, "Manual cost (optional)", suffix = cur)
                    NumberInputField(low, { low = it }, "Low-stock alert qty")
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        val priceSantim = com.homegoods.tracker.domain.Units.birrToSantim(price.toDoubleOrNull() ?: 0.0)
                        val entity = (p ?: ProductEntity(name = name.trim(), category = cat, type = type, sellingPriceSantim = priceSantim)).copy(
                            name = name.trim(),
                            category = cat,
                            type = type,
                            clothKind = if (type == ProductType.MADE) clothKind else null,
                            cottonGramsPerUnit = if (type == ProductType.MADE) cottonKg.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.kgToGrams(it) } else null,
                            mmPerCover = if (type == ProductType.MADE) metersPerCover.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.metersToMm(it) } else null,
                            sellingPriceSantim = priceSantim,
                            manualCostSantim = manualCost.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.birrToSantim(it) },
                            lowStockLevel = low.toDoubleOrNull()
                        )
                        onSaveProduct(entity)
                        addingNew = false
                        editing = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { addingNew = false; editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ClosingsAuditSection(
    snapshot: BusinessSnapshot,
    cur: String,
    onMarkHandedOver: (Long, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (snapshot.dailyClosings.isEmpty()) {
            item { EmptyHint("No daily closings yet", "Close the cash drawer from the Sell screen to track Shop 1 & Shop 2 handovers.") }
        } else {
            items(snapshot.dailyClosings, key = { it.id }) { c ->
                val who = snapshot.workerById(c.closedByWorkerId)?.name ?: "Owner"
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(snapshot.locationName(c.locationCode), style = MaterialTheme.typography.titleMedium)
                            Text("$who • ${formatDateTime(c.dateEpochMillis)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = if (abs(c.variance) < 0.5) "BALANCED" else "Diff ${MoneyFormatter.birr(c.variance, cur)}",
                            textColor = if (abs(c.variance) < 0.5) BrandColors.ProfitGreen else BrandColors.AlertRed,
                            backgroundColor = if (abs(c.variance) < 0.5) BrandColors.ProfitGreenBg else BrandColors.AlertRedBg
                        )
                    }
                    MetricRow("Expected cash", MoneyFormatter.birr(c.expectedCash, cur))
                    MetricRow("Digital received", MoneyFormatter.birr(c.digitalReceived, cur))
                    MetricRow("Counted cash", MoneyFormatter.birr(c.countedCash, cur), bold = true)
                    if (c.locationCode == LocationCodes.SHOP_1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (c.handedOverToOwner) "CASH RECEIVED BY OWNER" else "PENDING HANDOVER",
                                textColor = if (c.handedOverToOwner) BrandColors.ProfitGreen else BrandColors.WarnAmber,
                                backgroundColor = if (c.handedOverToOwner) BrandColors.ProfitGreenBg else BrandColors.WarnAmberBg
                            )
                            TextButton(onClick = { onMarkHandedOver(c.id, !c.handedOverToOwner) }) {
                                Text(if (c.handedOverToOwner) "Undo" else "Mark Received")
                            }
                        }
                    }
                    if (c.note.isNotBlank()) Text(c.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    snapshot: BusinessSnapshot,
    syncStatus: SyncStatus,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onUpdateWorkerPin: (Long, String) -> Unit,
    onSaveWorker: (WorkerEntity) -> Unit,
    onExportBackup: () -> Unit,
    onExportSalesCsv: () -> Unit,
    onCheckSync: () -> Unit
) {
    val s = snapshot.settings
    var bizName by remember(s) { mutableStateOf(s.businessName) }
    var storageName by remember(s) { mutableStateOf(s.storageName) }
    var shop1Name by remember(s) { mutableStateOf(s.shop1Name) }
    var shop1Manager by remember(s) { mutableStateOf(s.shop1ManagerName) }
    var shop2Name by remember(s) { mutableStateOf(s.shop2Name) }
    var whiteMPerKg by remember(s) { mutableStateOf(MoneyFormatter.qty(s.whiteClothMetersPerKg).replace(",", "")) }
    var colorMPerKg by remember(s) { mutableStateOf(MoneyFormatter.qty(s.colorClothMetersPerKg).replace(",", "")) }
    var defMPerCover by remember(s) { mutableStateOf(MoneyFormatter.qty(s.defaultMetersPerCover).replace(",", "")) }
    var dailyExtra by remember(s) { mutableStateOf(MoneyFormatter.qty(s.dailyExtraBirr).replace(",", "")) }
    var monthlyExtra by remember(s) { mutableStateOf(MoneyFormatter.qty(s.monthlyExtraBirr).replace(",", "")) }
    var requirePin by remember(s) { mutableStateOf(s.requirePinLock) }
    var useDarkTheme by remember(s) { mutableStateOf(s.themeMode.equals("DARK", ignoreCase = true)) }

    var pinWorker by remember { mutableStateOf<WorkerEntity?>(null) }
    var rateWorker by remember { mutableStateOf<WorkerEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                SectionHeader("Business & shops")
                OutlinedTextField(bizName, { bizName = it }, label = { Text("Business name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(storageName, { storageName = it }, label = { Text("Storage name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(shop2Name, { shop2Name = it }, label = { Text("Shop 2 (You)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(shop1Name, { shop1Name = it }, label = { Text("Shop 1") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(shop1Manager, { shop1Manager = it }, label = { Text("Shop 1 managed by") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                SectionHeader("Cloth kg → meter defaults")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberInputField(whiteMPerKg, { whiteMPerKg = it }, "White m/kg", Modifier.weight(1f))
                    NumberInputField(colorMPerKg, { colorMPerKg = it }, "Color m/kg", Modifier.weight(1f))
                    NumberInputField(defMPerCover, { defMPerCover = it }, "m / cover", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberInputField(dailyExtra, { dailyExtra = it }, "Daily extra", Modifier.weight(1f), suffix = s.currencySymbol)
                    NumberInputField(monthlyExtra, { monthlyExtra = it }, "Monthly extra", Modifier.weight(1f), suffix = s.currencySymbol)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark theme", style = MaterialTheme.typography.titleMedium)
                        Text("Light theme is default for bright sunlight", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = useDarkTheme, onCheckedChange = { useDarkTheme = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional Owner PIN Lock", style = MaterialTheme.typography.titleMedium)
                        Text("Off by default for fast single-owner entry", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = requirePin, onCheckedChange = { requirePin = it })
                }
                Button(
                    onClick = {
                        onSaveSettings(
                            s.copy(
                                businessName = bizName.ifBlank { s.businessName },
                                storageName = storageName.ifBlank { s.storageName },
                                shop1Name = shop1Name.ifBlank { s.shop1Name },
                                shop1ManagerName = shop1Manager.ifBlank { s.shop1ManagerName },
                                shop2Name = shop2Name.ifBlank { s.shop2Name },
                                whiteClothMmPerKg = whiteMPerKg.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.metersToMm(it) } ?: s.whiteClothMmPerKg,
                                colorClothMmPerKg = colorMPerKg.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.metersToMm(it) } ?: s.colorClothMmPerKg,
                                defaultMmPerCover = defMPerCover.toDoubleOrNull()?.takeIf { it > 0 }?.let { com.homegoods.tracker.domain.Units.metersToMm(it) } ?: s.defaultMmPerCover,
                                dailyExtraSantim = dailyExtra.toDoubleOrNull()?.let { com.homegoods.tracker.domain.Units.birrToSantim(it) } ?: s.dailyExtraSantim,
                                monthlyExtraSantim = monthlyExtra.toDoubleOrNull()?.let { com.homegoods.tracker.domain.Units.birrToSantim(it) } ?: s.monthlyExtraSantim,
                                themeMode = if (useDarkTheme) "DARK" else "LIGHT",
                                requirePinLock = requirePin
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Settings") }
            }
        }
        item {
            SectionCard {
                SectionHeader("Staff rates & owner PIN")
                snapshot.workers.forEach { w ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                w.role.name.lowercase().replaceFirstChar { it.uppercase() } + when (w.role) {
                                    UserRole.SHOP -> " • ${MoneyFormatter.birr(w.baseMonthlySalary, s.currencySymbol)}/mo"
                                    UserRole.STORAGE, UserRole.SEWING -> " • ${MoneyFormatter.birr(w.ratePerPiece, s.currencySymbol)}/pc"
                                    UserRole.OWNER -> " • Owner (${s.shop2Name})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (w.role != UserRole.OWNER) {
                            TextButton(onClick = { rateWorker = w }) { Text("Rate") }
                        } else {
                            TextButton(onClick = { pinWorker = w }) { Text("PIN") }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Exports & backup")
                val backupLabel = s.lastBackupAt?.let { "Last backup: ${formatShortDate(it)}" } ?: "No backup recorded yet"
                Text(backupLabel, style = MaterialTheme.typography.labelLarge, color = if (s.lastBackupAt == null) BrandColors.WarnAmber else BrandColors.ProfitGreen)
                Text(syncStatus.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Full Backup")
                    }
                    OutlinedButton(onClick = onExportSalesCsv, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Sales CSV")
                    }
                }
                FilledTonalButton(onClick = onCheckSync, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Text("Sync Status")
                }
                OutlinedButton(
                    onClick = { onSaveSettings(s.copy(onboardingCompleted = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open First-Run Setup Wizard")
                }
            }
        }
    }

    pinWorker?.let { w ->
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinWorker = null },
            title = { Text("Change PIN: ${w.name}") },
            text = { NumberInputField(newPin, { if (it.length <= 4) newPin = it.filter(Char::isDigit) }, "New 4-digit PIN") },
            confirmButton = {
                Button(enabled = newPin.length == 4, onClick = {
                    onUpdateWorkerPin(w.id, newPin)
                    pinWorker = null
                }) { Text("Update PIN") }
            },
            dismissButton = { TextButton(onClick = { pinWorker = null }) { Text("Cancel") } }
        )
    }

    rateWorker?.let { w ->
        var valText by remember {
            mutableStateOf(
                if (w.role == UserRole.SHOP) MoneyFormatter.qty(w.baseMonthlySalary).replace(",", "")
                else MoneyFormatter.qty(w.ratePerPiece).replace(",", "")
            )
        }
        AlertDialog(
            onDismissRequest = { rateWorker = null },
            title = { Text("Edit Rate: ${w.name}") },
            text = {
                NumberInputField(
                    valText,
                    { valText = it },
                    if (w.role == UserRole.SHOP) "Base monthly salary" else "Rate per piece",
                    suffix = s.currencySymbol
                )
            },
            confirmButton = {
                Button(onClick = {
                    val vSantim = com.homegoods.tracker.domain.Units.birrToSantim(valText.toDoubleOrNull() ?: 0.0)
                    onSaveWorker(if (w.role == UserRole.SHOP) w.copy(baseMonthlySalarySantim = vSantim) else w.copy(ratePerPieceSantim = vSantim))
                    rateWorker = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { rateWorker = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReportsSection(
    snapshot: BusinessSnapshot,
    cur: String
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(DashboardPeriod.WEEK) }
    val dash = snapshot.dashboardFor(period)
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
        item {
            SectionCard {
                SectionHeader("Summary • ${period.label}")
                MetricRow("Sales", MoneyFormatter.birr(dash.salesTotal, cur), bold = true)
                MetricRow("COGS", MoneyFormatter.birr(dash.costOfGoodsSold, cur))
                MetricRow("Expenses", MoneyFormatter.birr(dash.expensesTotal, cur))
                MetricRow("Shop worker pay", MoneyFormatter.birr(dash.shopWorkerPayTotal, cur))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                MetricRow(
                    "Net profit",
                    "${MoneyFormatter.birr(dash.netProfit, cur)} (${MoneyFormatter.pct(dash.profitMarginPercent)})",
                    if (dash.netProfit >= 0) BrandColors.ProfitGreen else BrandColors.AlertRed,
                    bold = true
                )
            }
        }
        item {
            SectionCard {
                SectionHeader("By shop")
                dash.locationStats.forEach { loc ->
                    MetricRow(
                        snapshot.locationName(loc.locationCode),
                        "Sales ${MoneyFormatter.birr(loc.sales, cur)} • Net ${MoneyFormatter.birr(loc.net, cur)}"
                    )
                }
            }
        }
        item {
            SectionCard {
                SectionHeader("Share / export")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val csv = ReportExporter.buildCsvReport(snapshot, period)
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(android.content.Intent.EXTRA_SUBJECT, "${snapshot.settings.businessName} Report (${period.label})")
                                putExtra(android.content.Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, "Share CSV Report"))
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Share CSV") }
                    OutlinedButton(
                        onClick = {
                            val res = runCatching {
                                val file = ReportExporter.generatePdfFile(context, snapshot, period)
                                statusMsg = "PDF saved: ${file.name}"
                                val summary = ReportExporter.buildTextSummary(snapshot, period)
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_SUBJECT, "${snapshot.settings.businessName} PDF Report (${period.label})")
                                    putExtra(android.content.Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(android.content.Intent.createChooser(intent, "Share Report Summary"))
                            }
                            if (res.isFailure) {
                                statusMsg = "PDF export failed: ${res.exceptionOrNull()?.message}"
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Export PDF") }
                }
                statusMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

