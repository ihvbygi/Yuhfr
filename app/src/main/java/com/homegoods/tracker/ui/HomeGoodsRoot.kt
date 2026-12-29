package com.homegoods.tracker.ui

import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.ui.components.BackupDialog
import com.homegoods.tracker.ui.components.ChangeDefaultPinDialog
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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

    // Optional Owner App Lock — disabled by default so the owner opens straight into Shop 2 workspace!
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

    val tabs = remember {
        listOf(AppTab.HOME, AppTab.SELL, AppTab.STOCK, AppTab.BUY, AppTab.MORE)
    }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var moreInitialSection by remember { mutableStateOf(MoreSection.HUB) }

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
                            text = if (currentTab == AppTab.HOME) snap.settings.businessName else currentTab.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${snap.settings.shop2Name} • Managing ${snap.settings.shop1Name} (${snap.settings.shop1ManagerName})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    if (currentTab == AppTab.MORE) {
                        TextButton(onClick = { showBackup = true }) { Text("Backup") }
                    }
                    IconButton(onClick = { currentTab = AppTab.PRODUCTION }) {
                        Icon(
                            Icons.Filled.PrecisionManufacturing,
                            contentDescription = "Pillow Production & Batch Costing",
                            tint = if (currentTab == AppTab.PRODUCTION) MaterialTheme.colorScheme.primary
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
                tonalElevation = 2.dp
            ) {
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
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> HomeScreen(
                        snapshot = snap,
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
                        onNavigateClosings = {
                            moreInitialSection = MoreSection.CLOSINGS
                            currentTab = AppTab.MORE
                        },
                        onMarkClosingHandedOver = viewModel::markClosingHandedOver,
                        onShareShop1Summary = {
                            val summary = viewModel.buildShop1HandoverSummary()
                            activeSharePreview = "${snap.settings.shop1Name} Daily Check-In" to summary
                        },
                        onLoadSampleData = viewModel::loadSampleData
                    )
                    AppTab.SELL -> SellScreen(
                        snapshot = snap,
                        onRecordSaleBatch = viewModel::recordSaleBatch,
                        onShowReceipt = { sale ->
                            activeSharePreview = "Sale Receipt" to viewModel.buildReceiptForSale(sale)
                        },
                        onDeleteSale = viewModel::deleteSale,
                        onRecordClosing = viewModel::recordDailyClosing
                    )
                    AppTab.STOCK -> StockScreen(
                        snapshot = snap,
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
                        onRecordSewing = viewModel::recordSewing,
                        onRecordProduction = viewModel::recordProduction,
                        onDeleteSewing = viewModel::deleteSewing,
                        onDeleteProduction = viewModel::deleteProduction,
                        onSaveProduct = viewModel::saveProduct
                    )
                    AppTab.MORE -> MoreHubScreen(
                        snapshot = snap,
                        syncStatus = syncStatus,
                        initialSection = moreInitialSection,
                        onOpenProduction = { currentTab = AppTab.PRODUCTION },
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
