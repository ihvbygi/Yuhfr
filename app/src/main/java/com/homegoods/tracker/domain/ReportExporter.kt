package com.homegoods.tracker.domain

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.time.LocalDate

/**
 * Generates shareable CSV and PDF reports from a [BusinessSnapshot].
 */
object ReportExporter {

    fun buildCsvReport(snapshot: BusinessSnapshot, period: DashboardPeriod): String {
        val dash = snapshot.dashboardFor(period)
        val sb = StringBuilder()
        sb.appendLine("Report,Period,Sales,COGS,Expenses,ShopWorkerPay,NetProfit,MarginPct")
        sb.appendLine(
            listOf(
                snapshot.settings.businessName.replace(",", " "),
                period.label,
                "%.2f".format(dash.salesTotal),
                "%.2f".format(dash.costOfGoodsSold),
                "%.2f".format(dash.expensesTotal),
                "%.2f".format(dash.shopWorkerPayTotal),
                "%.2f".format(dash.netProfit),
                "%.1f".format(dash.profitMarginPercent)
            ).joinToString(",")
        )
        sb.appendLine()
        sb.appendLine("Shop,Sales,CashCollected,DigitalCollected,CreditUnpaid,Net,StockValue")
        dash.locationStats.forEach { loc ->
            sb.appendLine(
                listOf(
                    snapshot.locationName(loc.locationCode).replace(",", " "),
                    "%.2f".format(loc.sales),
                    "%.2f".format(loc.cashCollected),
                    "%.2f".format(loc.digitalCollected),
                    "%.2f".format(loc.creditUnpaid),
                    "%.2f".format(loc.net),
                    "%.2f".format(loc.stockValueAtCost)
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("Item,QtySold,Revenue,Profit")
        dash.topProducts.forEach { tp ->
            sb.appendLine(
                listOf(
                    tp.name.replace(",", " "),
                    "%.2f".format(tp.qtySold),
                    "%.2f".format(tp.revenue),
                    "%.2f".format(tp.profit)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildTextSummary(snapshot: BusinessSnapshot, period: DashboardPeriod): String {
        val cur = snapshot.settings.currencySymbol
        val dash = snapshot.dashboardFor(period)
        return buildString {
            appendLine("${snapshot.settings.businessName} — ${period.label} Report")
            appendLine("Generated: ${LocalDate.now()}")
            appendLine("----------------------------------------")
            appendLine("Sales:        ${MoneyFormatter.birr(dash.salesTotal, cur)}")
            appendLine("COGS:         ${MoneyFormatter.birr(dash.costOfGoodsSold, cur)}")
            appendLine("Expenses:     ${MoneyFormatter.birr(dash.expensesTotal, cur)}")
            appendLine("Shop pay:     ${MoneyFormatter.birr(dash.shopWorkerPayTotal, cur)}")
            appendLine("Net profit:   ${MoneyFormatter.birr(dash.netProfit, cur)} (${MoneyFormatter.pct(dash.profitMarginPercent)})")
            appendLine("Cash in:      ${MoneyFormatter.birr(dash.cashReceivedFromSales, cur)}")
            appendLine("Digital:      ${MoneyFormatter.birr(dash.digitalReceivedFromSales, cur)}")
            appendLine("Credit:       ${MoneyFormatter.birr(dash.soldOnCreditUnpaid, cur)}")
            appendLine()
            appendLine("By Shop:")
            dash.locationStats.forEach { loc ->
                appendLine("• ${snapshot.locationName(loc.locationCode)}: Sales ${MoneyFormatter.birr(loc.sales, cur)}, Net ${MoneyFormatter.birr(loc.net, cur)}")
            }
            if (dash.topProducts.isNotEmpty()) {
                appendLine()
                appendLine("Top Items:")
                dash.topProducts.forEach { tp ->
                    appendLine("• ${tp.name}: ${MoneyFormatter.qty(tp.qtySold)} sold, Rev ${MoneyFormatter.birr(tp.revenue, cur)}, Profit ${MoneyFormatter.birr(tp.profit, cur)}")
                }
            }
        }
    }

    /**
     * Writes a simple single-page A4-like PDF report to app cache directory.
     */
    fun generatePdfFile(
        context: Context,
        snapshot: BusinessSnapshot,
        period: DashboardPeriod
    ): File {
        val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(outDir, "report_${period.name.lowercase()}_${LocalDate.now()}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 12f }

        var y = 48f
        val lines = buildTextSummary(snapshot, period).lines()
        lines.forEachIndexed { idx, line ->
            val paint = if (idx == 0) titlePaint else bodyPaint
            if (y < 800f) {
                canvas.drawText(line, 36f, y, paint)
                y += if (idx == 0) 28f else 18f
            }
        }
        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
