package com.homegoods.tracker.domain

import com.homegoods.tracker.data.local.entity.PaymentMethod
import com.homegoods.tracker.data.local.entity.SaleEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MoneyFormatter {
    private val integerFmt = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    private val decimalFmt = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    fun birr(amount: Double, symbol: String = "Br"): String {
        val formatted = if (kotlin.math.abs(amount % 1.0) < 0.005) {
            integerFmt.format(amount)
        } else {
            decimalFmt.format(amount)
        }
        return "$formatted $symbol"
    }

    fun qty(value: Double): String = decimalFmt.format(value)

    fun pct(value: Double): String {
        val sign = if (value > 0.05) "+" else ""
        return "$sign${String.format(Locale.US, "%.1f", value)}%"
    }
}

data class ReceiptLineItem(
    val name: String,
    val qty: Double,
    val unitPrice: Double,
    val discount: Double = 0.0
) {
    val lineSubtotal: Double get() = qty * unitPrice
    val lineTotal: Double get() = (lineSubtotal - discount).coerceAtLeast(0.0)
}

object ReceiptFormatter {
    private val dateTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun formatSaleReceipt(
        businessName: String,
        locationName: String,
        productName: String,
        sale: SaleEntity,
        customerName: String?,
        currencySymbol: String = "Br",
        businessPhone: String = "",
        footer: String = "Thank you for your business!"
    ): String {
        val itemName = when {
            sale.itemDescription.isNotBlank() && !sale.itemDescription.equals(productName, ignoreCase = true) ->
                "$productName (${sale.itemDescription})"
            sale.itemDescription.isNotBlank() -> sale.itemDescription
            else -> productName
        }
        return formatMultiLineReceipt(
            businessName = businessName,
            businessPhone = businessPhone,
            locationName = locationName,
            receiptNumber = sale.receiptNumber,
            dateEpochMillis = sale.dateEpochMillis,
            items = listOf(
                ReceiptLineItem(
                    name = itemName,
                    qty = sale.qty,
                    unitPrice = sale.priceUsed,
                    discount = sale.discountAmount
                )
            ),
            totalPaid = if (customerName == null) (sale.qty * sale.priceUsed - sale.discountAmount).coerceAtLeast(0.0) else sale.paidAmount,
            paymentMethod = sale.paymentMethod,
            customerName = customerName,
            note = sale.note,
            currencySymbol = currencySymbol,
            footer = footer
        )
    }

    fun formatMultiLineReceipt(
        businessName: String,
        businessPhone: String = "",
        locationName: String,
        receiptNumber: String,
        dateEpochMillis: Long,
        items: List<ReceiptLineItem>,
        totalPaid: Double,
        paymentMethod: PaymentMethod,
        customerName: String?,
        note: String = "",
        currencySymbol: String = "Br",
        footer: String = "Thank you for shopping with us!"
    ): String {
        val subtotal = items.sumOf { it.lineSubtotal }
        val totalDiscount = items.sumOf { it.discount }
        val grandTotal = (subtotal - totalDiscount).coerceAtLeast(0.0)
        val paid = if (customerName == null) grandTotal else totalPaid.coerceIn(0.0, grandTotal)
        val balance = (grandTotal - paid).coerceAtLeast(0.0)
        val paymentLabel = when {
            customerName == null -> "${paymentMethod.displayName} (Paid in full)"
            balance <= 0.001 -> "${paymentMethod.displayName} (Settled)"
            paid > 0.0 -> "Part pay • ${paymentMethod.displayName} + Credit"
            else -> "Credit"
        }

        return buildString {
            appendLine("================================")
            appendLine("  $businessName")
            appendLine("  $locationName")
            if (businessPhone.isNotBlank()) {
                appendLine("  Tel: $businessPhone")
            }
            appendLine("================================")
            appendLine("Receipt:  $receiptNumber")
            appendLine("Date:     ${dateTimeFmt.format(Date(dateEpochMillis))}")
            if (customerName != null) {
                appendLine("Customer: $customerName")
            }
            appendLine("--------------------------------")
            items.forEach { item ->
                appendLine(item.name)
                appendLine("  ${MoneyFormatter.qty(item.qty)} x ${MoneyFormatter.birr(item.unitPrice, currencySymbol)} = ${MoneyFormatter.birr(item.lineSubtotal, currencySymbol)}")
                if (item.discount > 0.001) {
                    appendLine("  Discount: -${MoneyFormatter.birr(item.discount, currencySymbol)}")
                }
            }
            appendLine("--------------------------------")
            if (totalDiscount > 0.001) {
                appendLine("Subtotal: ${MoneyFormatter.birr(subtotal, currencySymbol)}")
                appendLine("Discount: -${MoneyFormatter.birr(totalDiscount, currencySymbol)}")
            }
            appendLine("TOTAL:    ${MoneyFormatter.birr(grandTotal, currencySymbol)}")
            appendLine("Paid:     ${MoneyFormatter.birr(paid, currencySymbol)}")
            if (balance > 0.001) {
                appendLine("BALANCE:  ${MoneyFormatter.birr(balance, currencySymbol)}")
            }
            appendLine("Method:   $paymentLabel")
            if (note.isNotBlank()) {
                appendLine("Note:     $note")
            }
            appendLine("================================")
            appendLine(footer)
        }
    }

    fun formatShopHandoverSummary(
        businessName: String,
        shopName: String,
        managerName: String,
        dateLabel: String,
        salesTotal: Double,
        cashExpected: Double,
        digitalReceived: Double,
        creditUnpaid: Double,
        refillLines: List<String>,
        currencySymbol: String = "Br"
    ): String = buildString {
        appendLine("================================")
        appendLine("  $businessName")
        appendLine("  Daily Check-In: $shopName")
        appendLine("  Team: $managerName")
        appendLine("  Date: $dateLabel")
        appendLine("================================")
        appendLine("Total Sales:   ${MoneyFormatter.birr(salesTotal, currencySymbol)}")
        appendLine("Cash to Hand:  ${MoneyFormatter.birr(cashExpected, currencySymbol)}")
        appendLine("Digital Paid:  ${MoneyFormatter.birr(digitalReceived, currencySymbol)}")
        appendLine("Sold on Credit:${MoneyFormatter.birr(creditUnpaid, currencySymbol)}")
        if (refillLines.isNotEmpty()) {
            appendLine("--------------------------------")
            appendLine("Stock Refill Needed:")
            refillLines.forEach { appendLine("  - $it") }
        }
        appendLine("================================")
    }
}
