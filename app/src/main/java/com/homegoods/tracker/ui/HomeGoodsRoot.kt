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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.homegoods.tracker.data.local.entity.UserRole
import com.homegoods.tracker.ui.screens.auth.PinLoginScreen
import com.homegoods.tracker.ui.screens.buy.BuyScreen
import com.homegoods.tracker.ui.screens.home.HomeScreen
import com.homegoods.tracker.ui.screens.more.MoreHubScreen
import com.homegoods.tracker.ui.screens.more.MoreSection
import com.homegoods.tracker.ui.screens.production.ProductionScreen
import com.homegoods.tracker.ui.screens.sell.SellScreen
import com.homegoods.tracker.ui.screens.stock.StockScreen

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    SELL("Sell", Icons.Filled.PointOfSale),
    STOCK("Stock", Icons.Filled.Inventory2),
    BUY("Buy", Icons.Filled.ShoppingCart),
    PRODUCTION("Produce", Icons.Filled.PrecisionManufacturing),
    MORE("More", Icons.Filled.MoreHoriz)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeGoodsRoot(
    viewModel: MainViewModel = hiltViewModel()
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val receiptText by viewModel.lastReceiptText.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var activeReceiptPreview by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(receiptText) {
        if (receiptText != null) {
            activeReceiptPreview = receiptText
            viewModel.clearReceipt()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg.text)
        }
    }

    val snap = snapshot
    if (snap == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val user = currentUser
    if (user == null) {
        PinLoginScreen(
            businessName = snap.settings.businessName,
            workers = snap.workers,
            onAttemptLogin = viewModel::tryLogin
        )
        return
    }

    val tabs = remember(user.role) {
        when (user.role) {
            UserRole.OWNER -> listOf(AppTab.HOME, AppTab.SELL, AppTab.STOCK, AppTab.BUY, AppTab.MORE)
            UserRole.SHOP -> listOf(AppTab.HOME, AppTab.SELL, AppTab.STOCK)
            UserRole.STORAGE, UserRole.SEWING -> listOf(AppTab.HOME, AppTab.PRODUCTION, AppTab.STOCK)
        }
    }

    var currentTab by remember(user.id) { mutableStateOf(AppTab.HOME) }
    var moreInitialSection by remember { mutableStateOf(MoreSection.HUB) }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (currentTab == AppTab.HOME) snap.settings.businessName else currentTab.label,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${user.name} • ${user.role.name.lowercase().replaceFirstChar { it.uppercase() }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (user.role == UserRole.OWNER && currentTab != AppTab.PRODUCTION) {
                        IconButton(onClick = { currentTab = AppTab.PRODUCTION }) {
                            Icon(Icons.Filled.PrecisionManufacturing, contentDescription = "Production")
                        }
                    }
                    IconButton(onClick = viewModel::lockAndSwitchUser) {
                        Icon(Icons.Filled.Lock, contentDescription = "Switch User / Lock")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = {
                            if (tab == AppTab.MORE) moreInitialSection = MoreSection.HUB
                            currentTab = tab
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    snapshot = snap,
                    currentUser = user,
                    onNavigateSell = { currentTab = AppTab.SELL },
                    onNavigateStock = { currentTab = AppTab.STOCK },
                    onNavigateBuy = { currentTab = AppTab.BUY },
                    onNavigateProduction = { currentTab = AppTab.PRODUCTION },
                    onNavigateDebts = {
                        moreInitialSection = MoreSection.DEBTS
                        currentTab = AppTab.MORE
                    },
                    onNavigateWorkers = {
                        moreInitialSection = MoreSection.WORKERS
                        currentTab = AppTab.MORE
                    },
                    onLoadSampleData = viewModel::loadSampleData
                )
                AppTab.SELL -> SellScreen(
                    snapshot = snap,
                    currentUser = user,
                    onRecordSaleBatch = viewModel::recordSaleBatch,
                    onShowReceipt = { sale -> activeReceiptPreview = viewModel.buildReceiptForSale(sale) },
                    onDeleteSale = viewModel::deleteSale,
                    onRecordClosing = viewModel::recordDailyClosing
                )
                AppTab.STOCK -> StockScreen(
                    snapshot = snap,
                    currentUser = user,
                    onRecordTransfer = viewModel::recordTransfer,
                    onDeleteTransfer = viewModel::deleteTransfer,
                    onRecordAdjustment = viewModel::recordAdjustment,
                    onUpdateTargets = viewModel::updateProductTargets
                )
                AppTab.BUY -> BuyScreen(
                    snapshot = snap,
                    onRecordPurchase = viewModel::recordPurchase,
                    onRecordMaterial = viewModel::recordMaterial,
                    onDeletePurchase = viewModel::deletePurchase,
                    onDeleteMaterial = viewModel::deleteMaterial
                )
                AppTab.PRODUCTION -> ProductionScreen(
                    snapshot = snap,
                    currentUser = user,
                    onRecordSewing = viewModel::recordSewing,
                    onRecordProduction = viewModel::recordProduction,
                    onDeleteSewing = viewModel::deleteSewing,
                    onDeleteProduction = viewModel::deleteProduction
                )
                AppTab.MORE -> MoreHubScreen(
                    snapshot = snap,
                    syncStatus = syncStatus,
                    initialSection = moreInitialSection,
                    onRecordDebtPayment = viewModel::recordDebtPayment,
                    onSaveParty = viewModel::saveParty,
                    onRecordWorkerPay = viewModel::recordWorkerPay,
                    onSaveWorker = viewModel::saveWorker,
                    onUpdateWorkerPin = viewModel::updateWorkerPin,
                    onRecordExpense = viewModel::recordExpense,
                    onDeleteExpense = viewModel::deleteExpense,
                    onDeleteWorkerPay = viewModel::deleteWorkerPay,
                    onDeleteDebtPayment = viewModel::deleteDebtPayment,
                    onSaveProduct = viewModel::saveProduct,
                    onSaveSettings = viewModel::saveSettings,
                    onLoadSampleData = viewModel::loadSampleData,
                    onExportBackup = {
                        viewModel.exportBackup { json ->
                            shareText("Home Goods Backup (JSON)", json)
                        }
                    },
                    onExportSalesCsv = {
                        viewModel.exportSalesCsv { csv ->
                            shareText("Home Goods Sales (CSV)", csv)
                        }
                    },
                    onCheckSync = viewModel::triggerSyncCheck
                )
            }
        }
    }

    activeReceiptPreview?.let { text ->
        AlertDialog(
            onDismissRequest = { activeReceiptPreview = null },
            title = { Text("Sale Receipt") },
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
                Button(onClick = { shareText("Receipt - ${snap.settings.businessName}", text) }) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeReceiptPreview = null }) { Text("Done") }
            }
        )
    }
}
