package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.*
import com.homegoods.tracker.data.local.migration.V3Conversion
import kotlin.math.max

/**
 * Pure Kotlin stock calculation module.
 * - Excludes two-step WIP (`status == "GIVEN"`) from finished stock.
 * - Provides Shop 1 count & close unrecorded sales formula.
 */
object StockEngine {

    /**
     * Shop 1 count and close formula:
     * `unrecordedSales = lastCount + received - sentBack - damaged - alreadyRecordedSales - thisCount`
     */
    fun unrecordedSalesQty(
        lastCount: Double,
        received: Double,
        sentBack: Double,
        damaged: Double,
        recordedSales: Double,
        thisCount: Double
    ): Double = lastCount + received - sentBack - damaged - recordedSales - thisCount

    /**
     * Returns finished covers still available (sewn & received minus given to filling)
     * scoped to a single [clothKind] so white covers never count toward color pillows.
     */
    fun availableCoversForClothKind(
        clothKind: MaterialKind,
        sewingLogs: List<SewingEntity>,
        productionLogs: List<ProductionEntity>,
        productsById: Map<Long, ProductEntity>
    ): Double {
        val norm = clothKind.normalized
        val returned = sewingLogs
            .filter { it.clothKind.normalized == norm && it.status != V3Conversion.WORK_STATUS_GIVEN }
            .sumOf { it.coversReturned }
        val used = productionLogs
            .filter { log ->
                val prodKind = productsById[log.productId]?.clothKind?.normalized ?: MaterialKind.CLOTH_WHITE
                prodKind == norm
            }
            .sumOf { it.coversGiven }
        return (returned - used).coerceAtLeast(0.0)
    }

    fun computeStockRows(
        products: List<ProductEntity>,
        purchases: List<ProductPurchaseEntity>,
        productionLogs: List<ProductionEntity>,
        transfers: List<TransferEntity>,
        sales: List<SaleEntity>,
        adjustments: List<AdjustmentEntity>,
        unitCostMap: Map<Long, Double>
    ): List<ProductStockRow> = products.map { product ->
        val pPurchases = purchases.filter { it.productId == product.id }
        // Only finished/received production enters finished stock; WIP (GIVEN) stays with worker.
        val pProduction = productionLogs.filter {
            it.productId == product.id && it.status != V3Conversion.WORK_STATUS_GIVEN
        }
        val pTransfers = transfers.filter { it.productId == product.id }
        val pSales = sales.filter { it.productId == product.id }
        val pAdjust = adjustments.filter { it.productId == product.id }

        val shop1Bought = pPurchases.filter { it.receivedAtLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
        val shop2Bought = pPurchases.filter { it.receivedAtLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
        val storageBought = pPurchases.sumOf { it.qty } - shop1Bought - shop2Bought

        val storageMade = pProduction.sumOf { it.pillowsMade }

        val storageIn = pTransfers.filter { it.toLocationCode == LocationCodes.STORAGE }.sumOf { it.qty }
        val storageOut = pTransfers.filter { it.fromLocationCode == LocationCodes.STORAGE }.sumOf { it.qty }
        val storageSold = pSales.filter { it.locationCode == LocationCodes.STORAGE }.sumOf { it.qty }
        val storageAdj = pAdjust.filter { it.locationCode == LocationCodes.STORAGE }.sumOf { it.qtyChange }
        val storageNow = storageBought + storageMade + storageIn - storageOut - storageSold + storageAdj

        val shop1In = pTransfers.filter { it.toLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
        val shop1Out = pTransfers.filter { it.fromLocationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
        val shop1Sold = pSales.filter { it.locationCode == LocationCodes.SHOP_1 }.sumOf { it.qty }
        val shop1Adj = pAdjust.filter { it.locationCode == LocationCodes.SHOP_1 }.sumOf { it.qtyChange }
        val shop1Now = shop1Bought + shop1In - shop1Out - shop1Sold + shop1Adj

        val shop2In = pTransfers.filter { it.toLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
        val shop2Out = pTransfers.filter { it.fromLocationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
        val shop2Sold = pSales.filter { it.locationCode == LocationCodes.SHOP_2 }.sumOf { it.qty }
        val shop2Adj = pAdjust.filter { it.locationCode == LocationCodes.SHOP_2 }.sumOf { it.qtyChange }
        val shop2Now = shop2Bought + shop2In - shop2Out - shop2Sold + shop2Adj

        val totalNow = storageNow + shop1Now + shop2Now
        val costUsed = unitCostMap[product.id] ?: 0.0
        val isLow = product.lowStockLevel != null && totalNow <= product.lowStockLevel

        val send1 = product.shop1TargetQty?.let { max(0.0, it - shop1Now) } ?: 0.0
        val send2 = product.shop2TargetQty?.let { max(0.0, it - shop2Now) } ?: 0.0
        val canCover = when {
            send1 + send2 <= 0.0 -> ""
            storageNow >= send1 + send2 -> "YES"
            else -> "SHORT by ${((send1 + send2) - storageNow).toInt()}"
        }

        val qtySoldAll = pSales.sumOf { it.qty }
        val salesAll = pSales.sumOf { (it.qty * it.priceUsed - it.discountAmount).coerceAtLeast(0.0) }
        val profitAll = pSales.sumOf { sale ->
            val net = (sale.qty * sale.priceUsed - sale.discountAmount).coerceAtLeast(0.0)
            val isUnknown = sale.costStatus == V3Conversion.COST_STATUS_UNKNOWN && sale.unitCostSnapshotSantim == null && costUsed <= 0.0
            if (isUnknown) 0.0
            else {
                val uCost = sale.unitCostSnapshotSantim?.let { Units.santimToBirr(it) } ?: costUsed
                net - (sale.qty * uCost)
            }
        }

        ProductStockRow(
            product = product,
            costUsed = costUsed,
            storageBought = storageBought,
            storageMade = storageMade,
            storageTransferIn = storageIn,
            storageTransferOut = storageOut,
            storageSold = storageSold,
            storageAdjust = storageAdj,
            storageNow = storageNow,
            shop1Bought = shop1Bought,
            shop1TransferIn = shop1In,
            shop1TransferOut = shop1Out,
            shop1Sold = shop1Sold,
            shop1Adjust = shop1Adj,
            shop1Now = shop1Now,
            shop2Bought = shop2Bought,
            shop2TransferIn = shop2In,
            shop2TransferOut = shop2Out,
            shop2Sold = shop2Sold,
            shop2Adjust = shop2Adj,
            shop2Now = shop2Now,
            totalNow = totalNow,
            isLow = isLow,
            stockValueAtCost = totalNow * costUsed,
            storageValue = storageNow * costUsed,
            shop1Value = shop1Now * costUsed,
            shop2Value = shop2Now * costUsed,
            sendToShop1 = send1,
            sendToShop2 = send2,
            storageCanCoverRefill = canCover,
            qtySoldInPeriod = qtySoldAll,
            salesInPeriod = salesAll,
            profitInPeriod = profitAll
        )
    }
}
