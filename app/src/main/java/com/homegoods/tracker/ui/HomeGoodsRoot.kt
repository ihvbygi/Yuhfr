package com.homegoods.tracker.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.ui.components.BackupDialog
import com.homegoods.tracker.ui.components.ChangeDefaultPinDialog
import com.homegoods.tracker.ui.screens.auth.PinLoginScreen
import com.homegoods.tracker.ui.screens.buy.BuyScreen
import com.homegoods.tracker.ui.screens.home.HomeScreen
import com.homegoods.tracker.ui.screens.more.MoreHubScreen
import com.homegoods.tracker.ui.screens.more.MoreSection
import com.homegoods.tracker.ui.screens.production.ProductionScreen
import com.homegoods.tracker.ui.screens.sell.SellScreen
import com.homegoods.tracker.ui.screens.setup.FirstRunSetupDialog
import com.homegoods.tracker.ui.screens.stock.StockScreen
import com.homegoods.tracker.ui.theme.HomeGoodsTheme

private enum class AppRoute(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Filled.Home),
    SELL("sell", "Sell", Icons.Filled.PointOfSale),
    BUY("buy", "Buy", Icons.Filled.ShoppingCart),
    MAKE("make", "Make", Icons.Filled.PrecisionManufacturing),
    STOCK("stock", "Stock", Icons.Filled.Inventory2),
    MONEY("money", "Money", Icons.Filled.AccountBalanceWallet),
    SETTINGS("settings", "Settings", Icons.Filled.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeGoodsRoot(
    viewModel: MainViewModel = hiltViewModel()
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val useDarkTheme = snapshot?.settings?.themeMode.equals("DARK", ignoreCase = true)

    HomeGoodsTheme(darkTheme = useDarkTheme) {
        HomeGoodsRootContent(viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeGoodsRootContent(
    viewModel: MainViewModel
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLockedByOwner.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val receiptText by viewModel.lastReceiptText.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var activeSharePreview by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(receiptText) {
        if (receiptText != null) {
            activeSharePreview = "Sale Receipt" to receiptText!!
            viewModel.clearReceipt()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            when (msg) {
                is AppUiMessage.UndoSale -> {
                    val res = snackbarHostState.showSnackbar(
                        message = msg.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.undoSales(msg.saleIds)
                    }
                }
                else -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    val snap = snapshot
    if (snap == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Optional Owner App Lock — disabled by default so the owner opens straight into Shop 2 workspace.
    val user = currentUser
    if (isLocked || user == null) {
        if (snap.settings.requirePinLock || isLocked) {
            val ownerList = remember(snap.workers) {
                snap.workers.filter { it.role == UserRole.OWNER }.ifEmpty { snap.workers }
            }
            PinLoginScreen(
                businessName = snap.settings.businessName,
                workers = ownerList,
                onAttemptLogin = viewModel::tryLogin
            )
            return
        } else {
            LaunchedEffect(Unit) { viewModel.unlockToOwner() }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.HOME.route
    val currentAppRoute = AppRoute.entries.firstOrNull { it.route == currentRoute } ?: AppRoute.HOME

    // Bottom bar per Section 7: Home, Sell, Buy, Make, Stock
    val bottomTabs = remember {
        listOf(AppRoute.HOME, AppRoute.SELL, AppRoute.BUY, AppRoute.MAKE, AppRoute.STOCK)
    }

    var moneyInitialSection by remember { mutableStateOf(MoreSection.HUB) }

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateMoney(section: MoreSection) {
        moneyInitialSection = section
        navController.navigate(AppRoute.MONEY.route) {
            launchSingleTop = true
        }
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    var showBackup by remember { mutableStateOf(false) }
    if (showBackup) BackupDialog(viewModel) { showBackup = false }

    var setupDismissed by remember(snap.settings.onboardingCompleted) { mutableStateOf(false) }
    if (!snap.settings.onboardingCompleted && !setupDismissed) {
        FirstRunSetupDialog(
            snapshot = snap,
            onSaveSettings = viewModel::saveSettings,
            onSaveProduct = viewModel::saveProduct,
            onSaveWorker = viewModel::saveWorker,
            onRecordOpeningCotton = { qtyKg, totalCost, date ->
                viewModel.recordMaterial(
                    materialKind = com.homegoods.tracker.data.local.entity.MaterialKind.COTTON,
                    batchNumber = "OPEN-COT",
                    description = "Opening cotton stock",
                    qty = qtyKg,
                    purchaseUnit = "kg",
                    metersPerKg = null,
                    totalMetersEstimate = null,
                    totalCost = totalCost,
                    supplierId = null,
                    newSupplierName = null,
                    paymentMethod = com.homegoods.tracker.data.local.entity.PaymentMethod.CASH,
                    paidNow = 0.0,
                    note = "Opening balance from first-run setup",
                    businessDate = date,
                    paidFromDrawer = null
                )
            },
            onRecordOpeningCash = { locCode, cash ->
                viewModel.recordDailyClosing(
                    locationCode = locCode,
                    expectedCash = cash,
                    digitalReceived = 0.0,
                    countedCash = cash,
                    handedOverToOwner = true,
                    note = "Opening cash balance from first-run setup"
                )
            },
            onSaveOpeningParty = viewModel::saveParty,
            onDismiss = { setupDismissed = true }
        )
    }

    var pinChanged by remember { mutableStateOf(false) }
    val needsNewPin = remember(user.pinHash) { PinHasher.verify("1234", user.pinSalt, user.pinHash) }
    if (snap.settings.requirePinLock && needsNewPin && !pinChanged) {
        ChangeDefaultPinDialog { viewModel.updateWorkerPin(user.id, it); pinChanged = true }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (currentAppRoute == AppRoute.HOME) snap.settings.businessName else currentAppRoute.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${snap.settings.shop2Name} • ${snap.settings.shop1Name} (${snap.settings.shop1ManagerName})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    if (currentAppRoute == AppRoute.MONEY || currentAppRoute == AppRoute.SETTINGS) {
                        TextButton(onClick = { showBackup = true }) { Text("Backup") }
                    }
                    // Top bar per Section 7: Money and Settings
                    IconButton(onClick = { navigateMoney(MoreSection.HUB) }) {
                        Icon(
                            Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Money",
                            tint = if (currentAppRoute == AppRoute.MONEY) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        navController.navigate(AppRoute.SETTINGS.route) { launchSingleTop = true }
                    }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = if (currentAppRoute == AppRoute.SETTINGS) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (snap.settings.requirePinLock) {
                        IconButton(onClick = viewModel::lockApp) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock App")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                bottomTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentAppRoute == tab,
                        onClick = { navigateTopLevel(tab) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            composable(AppRoute.HOME.route) {
                HomeScreen(
                    snapshot = snap,
                    onNavigateSell = { navigateTopLevel(AppRoute.SELL) },
                    onNavigateStock = { navigateTopLevel(AppRoute.STOCK) },
                    onNavigateBuy = { navigateTopLevel(AppRoute.BUY) },
                    onNavigateProduction = { navigateTopLevel(AppRoute.MAKE) },
                    onNavigateDebts = { navigateMoney(MoreSection.DEBTS) },
                    onNavigateWorkers = { navigateMoney(MoreSection.WORKERS) },
                    onNavigateClosings = { navigateMoney(MoreSection.CLOSINGS) },
                    onMarkClosingHandedOver = viewModel::markClosingHandedOver,
                    onShareShop1Summary = {
                        val summary = viewModel.buildShop1HandoverSummary()
                        activeSharePreview = "${snap.settings.shop1Name} Daily Check-In" to summary
                    }
                )
            }
            composable(AppRoute.SELL.route) {
                SellScreen(
                    snapshot = snap,
                    draftStore = viewModel.draftStore,
                    onRecordSaleBatch = viewModel::recordSaleBatch,
                    onShowReceipt = { sale ->
                        activeSharePreview = "Sale Receipt" to viewModel.buildReceiptForSale(sale)
                    },
                    onDeleteSale = viewModel::deleteSale,
                    onRecordClosing = viewModel::recordDailyClosing
                )
            }
            composable(AppRoute.BUY.route) {
                BuyScreen(
                    snapshot = snap,
                    draftStore = viewModel.draftStore,
                    onRecordPurchase = viewModel::recordPurchase,
                    onRecordMaterial = viewModel::recordMaterial,
                    onDeletePurchase = viewModel::deletePurchase,
                    onDeleteMaterial = viewModel::deleteMaterial
                )
            }
            composable(AppRoute.MAKE.route) {
                ProductionScreen(
                    snapshot = snap,
                    draftStore = viewModel.draftStore,
                    onRecordSewing = viewModel::recordSewing,
                    onRecordProduction = viewModel::recordProduction,
                    onDeleteSewing = viewModel::deleteSewing,
                    onDeleteProduction = viewModel::deleteProduction,
                    onSaveProduct = viewModel::saveProduct
                )
            }
            composable(AppRoute.STOCK.route) {
                StockScreen(
                    snapshot = snap,
                    onRecordTransfer = viewModel::recordTransfer,
                    onDeleteTransfer = viewModel::deleteTransfer,
                    onRecordAdjustment = viewModel::recordAdjustment,
                    onUpdateTargets = viewModel::updateProductTargets
                )
            }
            composable(AppRoute.MONEY.route) {
                MoreHubScreen(
                    snapshot = snap,
                    syncStatus = syncStatus,
                    initialSection = moneyInitialSection,
                    onOpenProduction = { navigateTopLevel(AppRoute.MAKE) },
                    onRecordDebtPayment = viewModel::recordDebtPayment,
                    onSaveParty = viewModel::saveParty,
                    onRecordWorkerPay = viewModel::recordWorkerPay,
                    onSaveWorker = viewModel::saveWorker,
                    onUpdateWorkerPin = viewModel::updateWorkerPin,
                    onRecordExpense = viewModel::recordExpense,
                    onDeleteExpense = viewModel::deleteExpense,
                    onDeleteWorkerPay = viewModel::deleteWorkerPay,
                    onDeleteDebtPayment = viewModel::deleteDebtPayment,
                    onMarkClosingHandedOver = viewModel::markClosingHandedOver,
                    onSaveProduct = viewModel::saveProduct,
                    onSaveSettings = viewModel::saveSettings,
                    onExportBackup = {
                        viewModel.exportBackup { json -> shareText("Home Goods Backup (JSON)", json) }
                    },
                    onExportSalesCsv = {
                        viewModel.exportSalesCsv { csv -> shareText("Home Goods Sales (CSV)", csv) }
                    },
                    onCheckSync = viewModel::triggerSyncCheck
                )
            }
            composable(AppRoute.SETTINGS.route) {
                MoreHubScreen(
                    snapshot = snap,
                    syncStatus = syncStatus,
                    initialSection = MoreSection.SETTINGS,
                    onOpenProduction = { navigateTopLevel(AppRoute.MAKE) },
                    onRecordDebtPayment = viewModel::recordDebtPayment,
                    onSaveParty = viewModel::saveParty,
                    onRecordWorkerPay = viewModel::recordWorkerPay,
                    onSaveWorker = viewModel::saveWorker,
                    onUpdateWorkerPin = viewModel::updateWorkerPin,
                    onRecordExpense = viewModel::recordExpense,
                    onDeleteExpense = viewModel::deleteExpense,
                    onDeleteWorkerPay = viewModel::deleteWorkerPay,
                    onDeleteDebtPayment = viewModel::deleteDebtPayment,
                    onMarkClosingHandedOver = viewModel::markClosingHandedOver,
                    onSaveProduct = viewModel::saveProduct,
                    onSaveSettings = viewModel::saveSettings,
                    onExportBackup = {
                        viewModel.exportBackup { json -> shareText("Home Goods Backup (JSON)", json) }
                    },
                    onExportSalesCsv = {
                        viewModel.exportSalesCsv { csv -> shareText("Home Goods Sales (CSV)", csv) }
                    },
                    onCheckSync = viewModel::triggerSyncCheck
                )
            }
        }
    }

    activeSharePreview?.let { (title, text) ->
        AlertDialog(
            onDismissRequest = { activeSharePreview = null },
            title = { Text(title) },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                Button(onClick = { shareText("$title - ${snap.settings.businessName}", text) }) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeSharePreview = null }) { Text("Done") }
            }
        )
    }
}
