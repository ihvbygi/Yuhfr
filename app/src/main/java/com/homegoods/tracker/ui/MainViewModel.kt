package com.homegoods.tracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homegoods.tracker.data.local.AutoBackupStore
import com.homegoods.tracker.data.local.DraftStore
import com.homegoods.tracker.data.local.PinHasher
import com.homegoods.tracker.data.local.SessionManager
import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.repository.BusinessRepository
import com.homegoods.tracker.data.repository.SaleDraftLine
import com.homegoods.tracker.data.repository.SyncStatus
import com.homegoods.tracker.domain.BusinessSnapshot
import com.homegoods.tracker.domain.LocationCodes
import com.homegoods.tracker.domain.MoneyFormatter
import com.homegoods.tracker.domain.RecalculationImpact
import com.homegoods.tracker.domain.ReceiptFormatter
import com.homegoods.tracker.domain.ReceiptLineItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface AppUiMessage {
    val text: String
    data class Info(override val text: String) : AppUiMessage
    data class Error(override val text: String) : AppUiMessage
    data class UndoSale(override val text: String, val saleIds: List<Long>) : AppUiMessage
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: BusinessRepository,
    private val sessionManager: SessionManager,
    val draftStore: DraftStore,
    private val autoBackupStore: AutoBackupStore
) : ViewModel() {

    val snapshot: StateFlow<BusinessSnapshot?> = repository.snapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val currentUser: StateFlow<WorkerEntity?> = sessionManager.currentUser

    val syncStatus: StateFlow<SyncStatus> = repository.syncGateway.status
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncStatus())

    private val _message = MutableSharedFlow<AppUiMessage>(extraBufferCapacity = 4)
    val message: SharedFlow<AppUiMessage> = _message.asSharedFlow()

    private val _lastReceiptText = MutableStateFlow<String?>(null)
    val lastReceiptText: StateFlow<String?> = _lastReceiptText.asStateFlow()

    private val _isLockedByOwner = MutableStateFlow(false)
    val isLockedByOwner: StateFlow<Boolean> = _isLockedByOwner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val owner = repository.getOwnerProfile()
            val snap = repository.snapshot.first()
            // Open directly into Owner workspace unless optional PIN lock is explicitly enabled
            if (!snap.settings.requirePinLock && owner != null) {
                sessionManager.signIn(owner)
                _isLockedByOwner.value = false
            } else {
                _isLockedByOwner.value = snap.settings.requirePinLock
            }
        }
    }

    fun tryLogin(worker: WorkerEntity, pin: String): Boolean {
        return if (PinHasher.verify(pin, worker.pinSalt, worker.pinHash)) {
            sessionManager.signIn(worker)
            _isLockedByOwner.value = false
            true
        } else {
            false
        }
    }

    fun lockApp() {
        _isLockedByOwner.value = true
        sessionManager.signOut()
    }

    fun unlockToOwner() {
        viewModelScope.launch {
            val owner = repository.getOwnerProfile()
            if (owner != null) {
                sessionManager.signIn(owner)
                _isLockedByOwner.value = false
            }
        }
    }

    fun clearReceipt() {
        _lastReceiptText.value = null
    }

    fun triggerSyncCheck() {
        viewModelScope.launch {
            val res = repository.syncGateway.syncNow()
            res.onSuccess {
                _message.emit(AppUiMessage.Info(it.message))
            }.onFailure {
                _message.emit(AppUiMessage.Error(it.message ?: "Sync check failed"))
            }
        }
    }

    fun recordSaleBatch(
        locationCode: String,
        lines: List<SaleDraftLine>,
        customerId: Long?,
        newCustomerName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        if (lines.isEmpty()) return
        viewModelScope.launch {
            val snap = snapshot.value ?: return@launch
            val user = currentUser.value
            val (receiptNo, savedSales) = repository.recordSaleBatch(
                locationCode = locationCode,
                lines = lines,
                customerId = customerId,
                newCustomerName = newCustomerName,
                paymentMethod = paymentMethod,
                totalPaidNow = paidNow,
                recordedByWorkerId = user?.id,
                note = note,
                businessDate = businessDate
            )
            val customerLabel = when {
                customerId != null -> snap.partyById(customerId)?.name
                !newCustomerName.isNullOrBlank() -> newCustomerName.trim()
                else -> null
            }
            val receiptLines = savedSales.map { s ->
                ReceiptLineItem(
                    name = snap.displayItemName(s.productId, s.itemDescription),
                    qty = s.qty,
                    unitPrice = s.priceUsed,
                    discount = s.discountAmount
                )
            }
            val receipt = ReceiptFormatter.formatMultiLineReceipt(
                businessName = snap.settings.businessName,
                businessPhone = snap.settings.businessPhone,
                locationName = snap.locationName(locationCode),
                receiptNumber = receiptNo,
                dateEpochMillis = savedSales.first().dateEpochMillis,
                items = receiptLines,
                totalPaid = savedSales.sumOf { it.paidAmount },
                paymentMethod = paymentMethod,
                customerName = customerLabel,
                note = note,
                currencySymbol = snap.settings.currencySymbol,
                footer = snap.settings.receiptFooter
            )
            _lastReceiptText.value = receipt
            _message.emit(
                AppUiMessage.UndoSale(
                    text = "Saved ${savedSales.size} item(s) • $receiptNo",
                    saleIds = savedSales.map { it.id }
                )
            )
        }
    }

    fun undoSales(saleIds: List<Long>) {
        if (saleIds.isEmpty()) return
        viewModelScope.launch {
            saleIds.forEach { repository.deleteSale(it) }
            _lastReceiptText.value = null
            _message.emit(AppUiMessage.Info("Sale undone (${saleIds.size} item(s) removed)"))
        }
    }

    fun buildReceiptForSale(sale: SaleEntity): String {
        val snap = snapshot.value ?: return ""
        val grouped = snap.sales.filter { it.receiptNumber == sale.receiptNumber }
        val customerName = sale.customerId?.let { snap.partyById(it)?.name }
        val receiptLines = grouped.map { s ->
            ReceiptLineItem(
                name = snap.displayItemName(s.productId, s.itemDescription),
                qty = s.qty,
                unitPrice = s.priceUsed,
                discount = s.discountAmount
            )
        }
        return ReceiptFormatter.formatMultiLineReceipt(
            businessName = snap.settings.businessName,
            businessPhone = snap.settings.businessPhone,
            locationName = snap.locationName(sale.locationCode),
            receiptNumber = sale.receiptNumber,
            dateEpochMillis = sale.dateEpochMillis,
            items = receiptLines,
            totalPaid = grouped.sumOf { it.paidAmount },
            paymentMethod = sale.paymentMethod,
            customerName = customerName,
            note = sale.note,
            currencySymbol = snap.settings.currencySymbol,
            footer = snap.settings.receiptFooter
        )
    }

    fun buildShop1HandoverSummary(): String {
        val snap = snapshot.value ?: return ""
        val today = LocalDate.now()
        val breakdown = snap.drawerBreakdownForShopOnDate(LocationCodes.SHOP_1, today)
        val locStats = snap.dashboardToday.locationStats.firstOrNull { it.locationCode == LocationCodes.SHOP_1 }
        val refillLines = snap.stockRows
            .filter { it.sendToShop1 > 0.0 }
            .map { "${it.product.name}: send ${MoneyFormatter.qty(it.sendToShop1)}" }
        return ReceiptFormatter.formatShopHandoverSummary(
            businessName = snap.settings.businessName,
            shopName = snap.settings.shop1Name,
            managerName = snap.settings.shop1ManagerName,
            dateLabel = today.toString(),
            salesTotal = locStats?.sales ?: 0.0,
            cashExpected = breakdown.physicalCashExpected,
            digitalReceived = breakdown.digitalReceived,
            creditUnpaid = locStats?.creditUnpaid ?: 0.0,
            refillLines = refillLines,
            currencySymbol = snap.settings.currencySymbol
        )
    }

    fun recordDailyClosing(
        locationCode: String,
        expectedCash: Double,
        digitalReceived: Double,
        countedCash: Double,
        handedOverToOwner: Boolean,
        note: String
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: repository.getOwnerProfile() ?: return@launch
            repository.recordDailyClosing(
                locationCode = locationCode,
                closedByWorkerId = user.id,
                expectedCash = expectedCash,
                digitalReceived = digitalReceived,
                countedCash = countedCash,
                handedOverToOwner = handedOverToOwner,
                note = note
            )
            runCatching {
                autoBackupStore.saveAndPrune(repository.fullBackup(), maxKeep = 14)
                repository.markBackupCompleted()
            }
            _message.emit(AppUiMessage.Info("Daily cash closing & auto-backup saved"))
        }
    }

    fun markClosingHandedOver(closingId: Long, handedOver: Boolean) {
        viewModelScope.launch {
            repository.markClosingHandedOver(closingId, handedOver)
            _message.emit(
                AppUiMessage.Info(if (handedOver) "Shop 1 cash marked received!" else "Marked pending handover")
            )
        }
    }

    fun recordTransfer(
        productId: Long?,
        itemDescription: String,
        fromLocationCode: String,
        toLocationCode: String,
        qty: Double,
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.recordTransfer(
                productId = productId,
                itemDescription = itemDescription,
                fromLocationCode = fromLocationCode,
                toLocationCode = toLocationCode,
                qty = qty,
                recordedByWorkerId = currentUser.value?.id,
                note = note,
                businessDate = businessDate
            )
            _message.emit(AppUiMessage.Info("Transfer recorded"))
        }
    }

    fun recordAdjustment(
        locationCode: String,
        productId: Long?,
        itemDescription: String,
        qtyChange: Double,
        reason: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.recordAdjustment(
                locationCode = locationCode,
                productId = productId,
                itemDescription = itemDescription,
                qtyChange = qtyChange,
                reason = reason,
                recordedByWorkerId = currentUser.value?.id,
                businessDate = businessDate
            )
            _message.emit(AppUiMessage.Info("Stock adjustment saved"))
        }
    }

    fun updateProductTargets(product: ProductEntity, shop1Target: Double?, shop2Target: Double?) {
        viewModelScope.launch {
            repository.saveProduct(product.copy(shop1TargetQty = shop1Target, shop2TargetQty = shop2Target))
            _message.emit(AppUiMessage.Info("Shop target saved"))
        }
    }

    fun recordPurchase(
        productId: Long?,
        itemDescription: String,
        batchNumber: String,
        saveToCatalog: Boolean,
        category: String,
        qty: Double,
        totalCost: Double,
        receivedAtLocationCode: String,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String,
        businessDate: String = LocalDate.now().toString(),
        transportFee: Double = 0.0,
        loadingFee: Double = 0.0,
        otherFee: Double = 0.0,
        paidFromDrawer: String? = null
    ) {
        viewModelScope.launch {
            repository.recordPurchase(
                productId = productId,
                itemDescription = itemDescription,
                batchNumber = batchNumber,
                saveToCatalog = saveToCatalog,
                category = category,
                qty = qty,
                totalCost = totalCost,
                receivedAtLocationCode = receivedAtLocationCode,
                supplierId = supplierId,
                newSupplierName = newSupplierName,
                paymentMethod = paymentMethod,
                paidNow = paidNow,
                note = note,
                businessDate = businessDate,
                transportFee = transportFee,
                loadingFee = loadingFee,
                otherFee = otherFee,
                paidFromDrawer = paidFromDrawer
            )
            _message.emit(AppUiMessage.Info("Purchase batch saved"))
        }
    }

    fun recordMaterial(
        materialKind: MaterialKind,
        batchNumber: String,
        description: String,
        qty: Double,
        purchaseUnit: String,
        metersPerKg: Double?,
        totalMetersEstimate: Double?,
        totalCost: Double,
        supplierId: Long?,
        newSupplierName: String?,
        paymentMethod: PaymentMethod,
        paidNow: Double,
        note: String,
        businessDate: String = LocalDate.now().toString(),
        transportFee: Double = 0.0,
        loadingFee: Double = 0.0,
        otherFee: Double = 0.0,
        paidFromDrawer: String? = null
    ) {
        viewModelScope.launch {
            repository.recordMaterialPurchase(
                materialKind = materialKind,
                batchNumber = batchNumber,
                description = description,
                qty = qty,
                purchaseUnit = purchaseUnit,
                metersPerKg = metersPerKg,
                totalMetersEstimate = totalMetersEstimate,
                totalCost = totalCost,
                supplierId = supplierId,
                newSupplierName = newSupplierName,
                paymentMethod = paymentMethod,
                paidNow = paidNow,
                note = note,
                businessDate = businessDate,
                transportFee = transportFee,
                loadingFee = loadingFee,
                otherFee = otherFee,
                paidFromDrawer = paidFromDrawer
            )
            _message.emit(AppUiMessage.Info("${materialKind.shortName} batch saved"))
        }
    }

    fun recordSewing(
        workerId: Long,
        clothKind: MaterialKind,
        clothBatchId: Long?,
        productId: Long?,
        coverDescription: String,
        clothGivenMeters: Double,
        clothKgUsed: Double?,
        coversReturned: Double,
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.recordSewing(
                workerId = workerId,
                clothKind = clothKind,
                clothBatchId = clothBatchId,
                productId = productId,
                coverDescription = coverDescription,
                clothGivenMeters = clothGivenMeters,
                clothKgUsed = clothKgUsed,
                coversReturned = coversReturned,
                note = note,
                businessDate = businessDate
            )
            _message.emit(AppUiMessage.Info("Sewing batch saved"))
        }
    }

    fun recordProduction(
        workerId: Long,
        productId: Long,
        itemDescription: String,
        cottonBatchId: Long?,
        clothBatchId: Long?,
        coversGiven: Double,
        cottonGivenKg: Double,
        pillowsMade: Double,
        note: String,
        businessDate: String = LocalDate.now().toString()
    ) {
        viewModelScope.launch {
            repository.recordProduction(
                workerId = workerId,
                productId = productId,
                itemDescription = itemDescription,
                cottonBatchId = cottonBatchId,
                clothBatchId = clothBatchId,
                coversGiven = coversGiven,
                cottonGivenKg = cottonGivenKg,
                pillowsMade = pillowsMade,
                note = note,
                businessDate = businessDate
            )
            _message.emit(AppUiMessage.Info("Pillow production saved"))
        }
    }

    fun recordDebtPayment(
        partyId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        locationCode: String?,
        note: String,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = locationCode
    ) {
        viewModelScope.launch {
            repository.recordDebtPayment(
                partyId = partyId,
                amount = amount,
                paymentMethod = paymentMethod,
                locationCode = locationCode,
                note = note,
                recordedByWorkerId = currentUser.value?.id,
                businessDate = businessDate,
                paidFromDrawer = paidFromDrawer
            )
            _message.emit(AppUiMessage.Info("Payment recorded"))
        }
    }

    fun recordExpense(
        category: String,
        locationCode: String,
        description: String,
        amount: Double,
        paymentMethod: PaymentMethod,
        paidTo: String,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = locationCode
    ) {
        viewModelScope.launch {
            repository.recordExpense(
                category = category,
                locationCode = locationCode,
                description = description,
                amount = amount,
                paymentMethod = paymentMethod,
                paidTo = paidTo,
                businessDate = businessDate,
                paidFromDrawer = paidFromDrawer
            )
            _message.emit(AppUiMessage.Info("Expense saved"))
        }
    }

    fun recordWorkerPay(
        workerId: Long,
        payType: WorkerPayType,
        customAmount: Double?,
        paymentMethod: PaymentMethod,
        note: String,
        businessDate: String = LocalDate.now().toString(),
        paidFromDrawer: String? = null
    ) {
        viewModelScope.launch {
            repository.recordWorkerPay(
                workerId = workerId,
                payType = payType,
                customAmount = customAmount,
                paymentMethod = paymentMethod,
                note = note,
                businessDate = businessDate,
                paidFromDrawer = paidFromDrawer
            )
            _message.emit(AppUiMessage.Info("Worker payment saved"))
        }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
            _message.emit(AppUiMessage.Info("Product saved"))
        }
    }

    fun saveParty(party: PartyEntity) {
        viewModelScope.launch {
            repository.saveParty(party)
            _message.emit(AppUiMessage.Info("${party.type.name.lowercase().replaceFirstChar { it.uppercase() }} saved"))
        }
    }

    fun saveWorker(worker: WorkerEntity) {
        viewModelScope.launch {
            repository.saveWorker(worker)
            sessionManager.updateCurrentUserIfSame(worker)
            _message.emit(AppUiMessage.Info("Staff profile updated"))
        }
    }

    fun updateWorkerPin(workerId: Long, newPin: String) {
        viewModelScope.launch {
            repository.updateWorkerPin(workerId, newPin)
            _message.emit(AppUiMessage.Info("PIN updated"))
        }
    }

    fun saveSettings(settings: AppSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            _message.emit(AppUiMessage.Info("Settings saved"))
        }
    }

    fun exportBackup(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.fullBackup()) }
    }

    fun exportSalesCsv(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportSalesCsv()) }
    }

    fun deleteSale(id: Long) { viewModelScope.launch { repository.deleteSale(id) } }
    fun deleteExpense(id: Long) { viewModelScope.launch { repository.deleteExpense(id) } }
    fun deleteTransfer(id: Long) { viewModelScope.launch { repository.deleteTransfer(id) } }
    fun deletePurchase(id: Long) { viewModelScope.launch { repository.deletePurchase(id) } }
    fun deleteMaterial(id: Long) { viewModelScope.launch { repository.deleteMaterial(id) } }
    fun deleteSewing(id: Long) { viewModelScope.launch { repository.deleteSewing(id) } }
    fun deleteProduction(id: Long) { viewModelScope.launch { repository.deleteProduction(id) } }
    fun deleteWorkerPay(id: Long) { viewModelScope.launch { repository.deleteWorkerPay(id) } }
    fun deleteDebtPayment(id: Long) { viewModelScope.launch { repository.deleteDebtPayment(id) } }

    fun updateRecord(record: Any) {
        viewModelScope.launch {
            repository.updateRecord(record)
            _message.emit(AppUiMessage.Info("Changes saved"))
        }
    }

    /**
     * Previews the recalculation impact of updating a record before committing to the DB (Problem 9).
     */
    fun previewRecalculationForEdit(
        editedRecord: Any,
        correctedPurchaseBatchIds: Set<Long> = emptySet(),
        onResult: (RecalculationImpact) -> Unit
    ) {
        viewModelScope.launch {
            val impact = repository.previewRecalculation(
                preserveSavedCosts = correctedPurchaseBatchIds.isEmpty(),
                correctedPurchaseBatchIds = correctedPurchaseBatchIds,
                overrideRecord = editedRecord
            )
            onResult(impact)
        }
    }

    /**
     * Saves an edited record and applies FIFO recalculation atomically, logging to edit_history.
     */
    fun updateRecordWithRecalc(
        record: Any,
        correctedPurchaseBatchIds: Set<Long> = emptySet()
    ) {
        viewModelScope.launch {
            repository.updateRecord(record)
            val impact = repository.applyRecalculation(
                preserveSavedCosts = correctedPurchaseBatchIds.isEmpty(),
                correctedPurchaseBatchIds = correctedPurchaseBatchIds
            )
            val msg = if (impact.affectedSalesCount > 0) {
                "Saved • ${impact.summaryMessage()}"
            } else {
                "Changes saved"
            }
            _message.emit(AppUiMessage.Info(msg))
        }
    }

    fun fullBackup(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.fullBackup()) }
    }

    fun markBackupCompleted() {
        viewModelScope.launch { repository.markBackupCompleted() }
    }

    fun inspectBackup(
        json: String,
        onResult: (com.homegoods.tracker.data.local.migration.BackupPreview) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching { repository.inspectBackup(json) }
                .onSuccess(onResult)
                .onFailure { onError(it.message ?: "Not a valid backup file") }
        }
    }

    fun restore(json: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.restore(json) }
                .onSuccess { preview ->
                    val label = if (preview.isLegacyV3) "v3 backup converted & restored" else "Backup restored"
                    _message.emit(AppUiMessage.Info(label))
                    onDone(true)
                }
                .onFailure {
                    _message.emit(AppUiMessage.Error("Restore failed. Data unchanged."))
                    onDone(false)
                }
        }
    }
}
