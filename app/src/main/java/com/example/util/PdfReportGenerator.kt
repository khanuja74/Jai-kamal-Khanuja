package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Customer
import com.example.data.Product
import com.example.data.SaleTransaction
import com.example.data.Vendor
import com.example.data.PurchaseInvoice
import com.example.data.PurchaseInvoiceItem
import com.example.data.SaleInvoice
import com.example.data.SaleInvoiceItem
import com.example.data.InventoryMovementLog
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    var activeCurrencyCode: String = "INR"

    // A4 dimensions in points (1/72 inch)
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    private const val MARGIN_LEFT = 40
    private const val MARGIN_RIGHT = 555 // 595 - 40
    private const val MARGIN_TOP = 50
    private const val MARGIN_BOTTOM = 792 // 842 - 50
    private const val PAGE_HEIGHT = 842

    // Color Theme Palette
    private const val RGB_PRIMARY_DARK = 0xFF1E293B.toInt() // Slate 800 (Dark Header background)
    private const val RGB_ACCENT = 0xFF0D9488.toInt()       // Teal 600 (Accents and highlights)
    private const val RGB_TEXT_DARK = 0xFF0F172A.toInt()    // Slate 900 (Main text)
    private const val RGB_TEXT_MUTED = 0xFF64748B.toInt()   // Slate 500 (Labels and muted text)
    private const val RGB_BORDER = 0xFFE2E8F0.toInt()       // Slate 200 (Table borders/grid lines)
    private const val RGB_ZEBRA = 0xFFF8FAFC.toInt()        // Slate 50 (Alternating table row)
    private const val RGB_HEADER_TEXT = 0xFFFFFFFF.toInt()  // White
    
    // Simple Currency Formatter Helper
    private fun formatReportCurrency(amount: Double, isUsd: Boolean): String {
        val raw = com.example.data.CurrencyHelper.format(amount, activeCurrencyCode)
        return com.example.util.StringEncodingHelper.sanitizeForPdf(raw)
    }

    /**
     * Generates a Customer Ledger PDF and prompts the user to open/verify it.
     */
    fun buildCustomerLedgerPdf(
        context: Context,
        customer: Customer,
        transactions: List<SaleTransaction>,
        isUsd: Boolean
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()
            
            // Filter transactions for this specific customer
            // Standard ledger displays double-entry entries:
            // 1. Invoice debit for buying
            // 2. Receipt credit for payment
            val filteredTxns = transactions.filter { 
                it.customerName.equals(customer.name, ignoreCase = true) 
            }.sortedBy { it.timestamp }

            var currentPageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            // Paint configurations
            val textPaint = Paint().apply {
                color = RGB_TEXT_DARK
                isAntiAlias = true
            }
            
            // Draw Header on first page
            var y = drawPdfHeader(canvas, "CUSTOMER ACCOUNT LEDGER", paint, textPaint, context)
            
            // Draw Customer Info Panel block
            y = drawCustomerMetadataBlock(canvas, customer, y, paint, textPaint)

            // Columns setup for Ledger: Date, Ref No, Description, Debit, Credit, Running Balance
            val ledgerCols = listOf("Date", "Ref No", "Description", "Debit", "Credit", "Balance")
            val ledgerColWidths = listOf(75, 80, 140, 70, 70, 80) // Sums to 515
            
            // Compute the ledger rows (De-normalized double entries)
            // Each PAID transaction creates:
            // - Invoice line: Debit = totalAmount, Credit = 0
            // - Payment line: Debit = 0, Credit = totalAmount
            // Each REFUNDED transaction creates:
            // - Invoice line: Debit = totalAmount, Credit = 0
            // - Refund line: Debit = 0, Credit = totalAmount (Returned)
            
            class LedgerTuple(
                val dateLabel: String,
                val refNo: String,
                val desc: String,
                val debit: Double,
                val credit: Double,
                var runningBal: Double
            )

            val ledgerEntries = mutableListOf<LedgerTuple>()
            var calculatedBal = 0.0

            filteredTxns.forEach { txn ->
                val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(txn.timestamp))
                
                if (txn.status == "NULLED") {
                    ledgerEntries.add(
                        LedgerTuple(
                            dateLabel = dateStr,
                            refNo = "VOID-${txn.id}",
                            desc = "VOID/NULLED: ${txn.productName} (x${txn.quantity})",
                            debit = 0.0,
                            credit = 0.0,
                            runningBal = calculatedBal
                        )
                    )
                } else {
                    // 1. Invoice Entry
                    calculatedBal += txn.totalAmount
                    ledgerEntries.add(
                        LedgerTuple(
                            dateLabel = dateStr,
                            refNo = "INV-${txn.id}",
                            desc = "Invoice: ${txn.productName} (x${txn.quantity})",
                            debit = txn.totalAmount,
                            credit = 0.0,
                            runningBal = calculatedBal
                        )
                    )

                    if (txn.status == "PAID") {
                        calculatedBal -= txn.totalAmount
                        ledgerEntries.add(
                            LedgerTuple(
                                dateLabel = dateStr,
                                refNo = "PAY-${txn.id}",
                                desc = "Account payment received",
                                debit = 0.0,
                                credit = txn.totalAmount,
                                runningBal = calculatedBal
                            )
                        )
                    } else if (txn.status == "REFUNDED") {
                        calculatedBal -= txn.totalAmount
                        ledgerEntries.add(
                            LedgerTuple(
                                dateLabel = dateStr,
                                refNo = "REF-${txn.id}",
                                desc = "Customer return credit refund",
                                debit = 0.0,
                                credit = txn.totalAmount,
                                runningBal = calculatedBal
                            )
                        )
                    }
                }
            }

            // Draw Table Header
            y = drawTableHeader(canvas, y, ledgerCols, ledgerColWidths, paint, textPaint)

            var totalDebit = 0.0
            var totalCredit = 0.0

            ledgerEntries.forEachIndexed { index, entry ->
                totalDebit += entry.debit
                totalCredit += entry.credit

                // Row Height
                val rowHeight = 24
                
                // Page overflow boundary check
                if (y + rowHeight > MARGIN_BOTTOM) {
                    drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                    pdfDocument.finishPage(page)
                    
                    currentPageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    
                    // Reset drawing coordinate for the new page
                    y = MARGIN_TOP
                    y = drawTableHeader(canvas, y, ledgerCols, ledgerColWidths, paint, textPaint)
                }

                // Draw alternating background row colors
                paint.style = Paint.Style.FILL
                paint.color = if (index % 2 == 0) RGB_ZEBRA else Color.WHITE
                canvas.drawRect(
                    MARGIN_LEFT.toFloat(),
                    (y - 2).toFloat(),
                    MARGIN_RIGHT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    paint
                )

                // Render cell grid divider line
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                paint.color = RGB_BORDER
                canvas.drawLine(
                    MARGIN_LEFT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    MARGIN_RIGHT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    paint
                )

                // Render cell texts
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textPaint.textSize = 8.5f
                textPaint.color = RGB_TEXT_DARK

                var currX = MARGIN_LEFT
                
                // 1. Date (Left aligned)
                canvas.drawText(entry.dateLabel, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += ledgerColWidths[0]

                // 2. Ref No (Left aligned)
                canvas.drawText(entry.refNo, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += ledgerColWidths[1]

                // 3. Description (Left aligned, truncated if necessary)
                var dStr = entry.desc
                if (dStr.length > 28) dStr = dStr.substring(0, 26) + ".."
                canvas.drawText(dStr, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += ledgerColWidths[2]

                // 4. Debit (Right aligned)
                val debText = if (entry.debit > 0) formatReportCurrency(entry.debit, isUsd) else "—"
                drawRightAlignedText(canvas, debText, currX + ledgerColWidths[3] - 4, y + 13, textPaint)
                currX += ledgerColWidths[3]

                // 5. Credit (Right aligned)
                val credText = if (entry.credit > 0) formatReportCurrency(entry.credit, isUsd) else "—"
                drawRightAlignedText(canvas, credText, currX + ledgerColWidths[4] - 4, y + 13, textPaint)
                currX += ledgerColWidths[4]

                // 6. Running Balance (Right aligned)
                val balText = formatReportCurrency(entry.runningBal, isUsd)
                drawRightAlignedText(canvas, balText, currX + ledgerColWidths[5] - 4, y + 13, textPaint)

                y += rowHeight
            }

            // Summary Totals row at the bottom
            val summaryRowHeight = 32
            if (y + summaryRowHeight > MARGIN_BOTTOM) {
                drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                pdfDocument.finishPage(page)
                
                currentPageNum++
                pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN_TOP
            }

            // Subdued dark grey panel block for totals
            paint.style = Paint.Style.FILL
            paint.color = 0xFFF1F5F9.toInt() // Slate 100
            canvas.drawRect(
                MARGIN_LEFT.toFloat(),
                (y - 2).toFloat(),
                MARGIN_RIGHT.toFloat(),
                (y + summaryRowHeight - 2).toFloat(),
                paint
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = RGB_PRIMARY_DARK
            canvas.drawRect(
                MARGIN_LEFT.toFloat(),
                (y - 2).toFloat(),
                MARGIN_RIGHT.toFloat(),
                (y + summaryRowHeight - 2).toFloat(),
                paint
            )

            // Draw Summary Texts
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 9f
            textPaint.color = RGB_TEXT_DARK
            
            canvas.drawText("TOTAL LEDGER BALANCES", (MARGIN_LEFT + 8).toFloat(), (y + 18).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            
            // Total debit position corresponding to columns
            var sumX = MARGIN_LEFT + ledgerColWidths[0] + ledgerColWidths[1] + ledgerColWidths[2]
            drawRightAlignedText(
                canvas, 
                formatReportCurrency(totalDebit, isUsd), 
                sumX + ledgerColWidths[3] - 4, 
                y + 18, 
                textPaint
            )
            sumX += ledgerColWidths[3]

            // Total credit position
            drawRightAlignedText(
                canvas, 
                formatReportCurrency(totalCredit, isUsd), 
                sumX + ledgerColWidths[4] - 4, 
                y + 18, 
                textPaint
            )
            sumX += ledgerColWidths[4]

            // Out-standing net due
            val netDifference = totalDebit - totalCredit
            val netText = formatReportCurrency(netDifference, isUsd)
            drawRightAlignedText(
                canvas, 
                netText, 
                sumX + ledgerColWidths[5] - 4, 
                y + 18, 
                textPaint
            )

            drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
            pdfDocument.finishPage(page)

            // Save PDF document code
            val reportFile = writePdfFileToDownloads(context, pdfDocument, "Ledger_${customer.name.replace(" ", "_")}.pdf")
            pdfDocument.close()
            
            if (reportFile != null) {
                triggerPdfIntent(context, reportFile)
            }
            return reportFile

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error printing ledger PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
        return null
    }

    /**
     * Generates a Stock Summary PDF item list and prompts the user to open/verify it.
     */
    fun buildStockSummaryPdf(
        context: Context,
        category: String, // "All Products" or specific
        products: List<Product>,
        isUsd: Boolean
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()

            // Filter products based on selected category boundary
            val filteredProducts = if (category.equals("All Products", ignoreCase = true)) {
                products
            } else {
                products.filter { it.category.equals(category, ignoreCase = true) }
            }.sortedBy { it.name }

            var currentPageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            val textPaint = Paint().apply {
                color = RGB_TEXT_DARK
                isAntiAlias = true
            }

            // Draw Header
            var y = drawPdfHeader(canvas, "INVENTORY STOCK SUMMARY", paint, textPaint, context)

            // Draw Filter Details Block
            y = drawFilterMetadataBlock(canvas, category, filteredProducts.size, y, paint, textPaint)

            // Columns setup for Stock Summary: HSN, Name, Category, Unit Cost, Unit Price, Stock, Total Cost Value
            val stockCols = listOf("HSN Code", "Product Name", "Category", "Unit Cost", "Price", "Stock", "Value")
            val stockColWidths = listOf(70, 135, 75, 55, 55, 50, 75) // Sums to 515

            y = drawTableHeader(canvas, y, stockCols, stockColWidths, paint, textPaint)

            var grandTotalCost = 0.0
            var grandTotalValue = 0.0
            var totalUnits = 0

            filteredProducts.forEachIndexed { index, product ->
                val costVal = product.unitCost * product.availableStock
                val sellVal = product.unitPrice * product.availableStock
                
                grandTotalCost += costVal
                grandTotalValue += sellVal
                totalUnits += product.availableStock

                val rowHeight = 24

                // Page overflow boundary check
                if (y + rowHeight > MARGIN_BOTTOM) {
                    drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                    pdfDocument.finishPage(page)

                    currentPageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = MARGIN_TOP
                    y = drawTableHeader(canvas, y, stockCols, stockColWidths, paint, textPaint)
                }

                // Alternating zebra color fill
                paint.style = Paint.Style.FILL
                paint.color = if (index % 2 == 0) RGB_ZEBRA else Color.WHITE
                canvas.drawRect(
                    MARGIN_LEFT.toFloat(),
                    (y - 2).toFloat(),
                    MARGIN_RIGHT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    paint
                )

                // Divider Line
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.5f
                paint.color = RGB_BORDER
                canvas.drawLine(
                    MARGIN_LEFT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    MARGIN_RIGHT.toFloat(),
                    (y + rowHeight - 2).toFloat(),
                    paint
                )

                // Cell rendering
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textPaint.textSize = 8f
                textPaint.color = RGB_TEXT_DARK

                var currX = MARGIN_LEFT

                // 1. HSN (Left aligned)
                canvas.drawText(product.hsnCode, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += stockColWidths[0]

                // 2. Name (Left aligned, truncated)
                var pName = product.name
                if (pName.length > 24) pName = pName.substring(0, 22) + ".."
                canvas.drawText(pName, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += stockColWidths[1]

                // 3. Category (Left aligned)
                var catLabel = product.category
                if (catLabel.length > 12) catLabel = catLabel.substring(0, 10) + ".."
                canvas.drawText(catLabel, (currX + 4).toFloat(), (y + 13).toFloat(), textPaint)
                currX += stockColWidths[2]

                // 4. Unit Cost (Right aligned)
                drawRightAlignedText(canvas, formatReportCurrency(product.unitCost, isUsd), currX + stockColWidths[3] - 4, y + 13, textPaint)
                currX += stockColWidths[3]

                // 5. Price (Right aligned)
                drawRightAlignedText(canvas, formatReportCurrency(product.unitPrice, isUsd), currX + stockColWidths[4] - 4, y + 13, textPaint)
                currX += stockColWidths[4]

                // 6. Stock Quantities (Right aligned with warning background for low stock levels)
                val isLow = product.availableStock <= product.lowStockThreshold
                if (isLow) {
                    paint.style = Paint.Style.FILL
                    paint.color = 0xFFFFDAD6.toInt() // Pale Red alert fill
                    canvas.drawRect(
                        currX.toFloat() + 2,
                        (y + 1).toFloat(),
                        (currX + stockColWidths[5] - 2).toFloat(),
                        (y + rowHeight - 3).toFloat(),
                        paint
                    )
                    textPaint.color = 0xFFBA1A1A.toInt() // Hard Red Text alert
                    textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                drawRightAlignedText(canvas, "${product.availableStock}", currX + stockColWidths[5] - 8, y + 13, textPaint)
                textPaint.color = RGB_TEXT_DARK
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                currX += stockColWidths[5]

                // 7. Total Value (Right aligned)
                drawRightAlignedText(canvas, formatReportCurrency(sellVal, isUsd), currX + stockColWidths[6] - 4, y + 13, textPaint)

                y += rowHeight
            }

            // Summary row drawing
            val summaryRowHeight = 40
            if (y + summaryRowHeight > MARGIN_BOTTOM) {
                drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                pdfDocument.finishPage(page)

                currentPageNum++
                pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN_TOP
            }

            paint.style = Paint.Style.FILL
            paint.color = 0xFFF1F5F9.toInt() // Slate 100
            canvas.drawRect(
                MARGIN_LEFT.toFloat(),
                (y - 2).toFloat(),
                MARGIN_RIGHT.toFloat(),
                (y + summaryRowHeight - 2).toFloat(),
                paint
            )
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = RGB_ACCENT
            canvas.drawRect(
                MARGIN_LEFT.toFloat(),
                (y - 2).toFloat(),
                MARGIN_RIGHT.toFloat(),
                (y + summaryRowHeight - 2).toFloat(),
                paint
            )

            // Draw Summary Header / Details
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 9.5f
            textPaint.color = RGB_PRIMARY_DARK
            canvas.drawText("TOTAL INVENTORY VALUATION", (MARGIN_LEFT + 8).toFloat(), (y + 17).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 7.5f
            textPaint.color = RGB_TEXT_MUTED
            
            val netMargin = if (grandTotalValue > 0) ((grandTotalValue - grandTotalCost) / grandTotalValue * 100).toInt() else 0
            canvas.drawText(
                "Total Items: ${filteredProducts.size}  |  Valued Margin Rate: $netMargin% Potential Profit",
                (MARGIN_LEFT + 8).toFloat(),
                (y + 30).toFloat(),
                textPaint
            )

            // Dynamic columns coordinates
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = RGB_TEXT_DARK

            var sumX = MARGIN_LEFT + stockColWidths[0] + stockColWidths[1] + stockColWidths[2] + stockColWidths[3] + stockColWidths[4]
            // Draw sum of stock units
            drawRightAlignedText(canvas, "$totalUnits", sumX + stockColWidths[5] - 8, y + 22, textPaint)
            sumX += stockColWidths[5]

            // Draw sum of values
            drawRightAlignedText(canvas, formatReportCurrency(grandTotalValue, isUsd), sumX + stockColWidths[6] - 4, y + 22, textPaint)

            drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
            pdfDocument.finishPage(page)

            // Save PDF
            val reportFile = writePdfFileToDownloads(context, pdfDocument, "StockSummary_${category.replace(" ", "_")}.pdf")
            pdfDocument.close()

            if (reportFile != null) {
                triggerPdfIntent(context, reportFile)
            }
            return reportFile

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error printing stock PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
        return null
    }

    /**
     * Shared canvas top visual drawing
     */
    private fun drawPdfHeader(canvas: Canvas, title: String, paint: Paint, textPaint: Paint, context: Context? = null): Int {
        // Top banner shape background
        paint.style = Paint.Style.FILL
        paint.color = RGB_PRIMARY_DARK
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            MARGIN_TOP.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (MARGIN_TOP + 55).toFloat(),
            paint
        )

        // Accent visual line
        paint.color = RGB_ACCENT
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            (MARGIN_TOP + 55).toFloat(),
            MARGIN_RIGHT.toFloat(),
            (MARGIN_TOP + 58).toFloat(),
            paint
        )

        // Enterprise Title and Subtitle text loaded dynamically from settings
        var enterpriseName = "WEALTHBOARD RETAIL MANAGEMENT"
        var enterpriseTagline = "Enterprise Ledger Book & Inventory Core System"
        context?.let { ctx ->
            val prefs = ctx.getSharedPreferences("BusinessProfilePrefs", Context.MODE_PRIVATE)
            enterpriseName = prefs.getString("company_name", "WEALTHBOARD RETAIL MANAGEMENT") ?: "WEALTHBOARD RETAIL MANAGEMENT"
            enterpriseTagline = prefs.getString("company_tagline", "Enterprise Ledger Book & Inventory Core System") ?: "Enterprise Ledger Book & Inventory Core System"
        }

        textPaint.color = RGB_HEADER_TEXT
        textPaint.isAntiAlias = true
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 13f
        canvas.drawText(enterpriseName.uppercase(Locale.getDefault()), (MARGIN_LEFT + 15).toFloat(), (MARGIN_TOP + 24).toFloat(), textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 9.5f
        canvas.drawText(enterpriseTagline, (MARGIN_LEFT + 15).toFloat(), (MARGIN_TOP + 38).toFloat(), textPaint)

        // Dynamic Right side date info details
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textPaint.textSize = 8f
        val currentDateStr = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.getDefault()).format(Date())
        drawRightAlignedText(canvas, "Generated: $currentDateStr", MARGIN_RIGHT - 15, MARGIN_TOP + 20, textPaint)
        drawRightAlignedText(canvas, "Format: Ledger-A4 Standard", MARGIN_RIGHT - 15, MARGIN_TOP + 34, textPaint)

        // Title Headline of Report
        textPaint.color = RGB_TEXT_DARK
        textPaint.textSize = 14f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, MARGIN_LEFT.toFloat(), (MARGIN_TOP + 80).toFloat(), textPaint)

        // Accent underline for heading
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = RGB_ACCENT
        canvas.drawLine(
            MARGIN_LEFT.toFloat(),
            (MARGIN_TOP + 86).toFloat(),
            (MARGIN_LEFT + 120).toFloat(),
            (MARGIN_TOP + 86).toFloat(),
            paint
        )

        return MARGIN_TOP + 98
    }

    /**
     * Draw metadata box for customer details
     */
    private fun drawCustomerMetadataBlock(
        canvas: Canvas,
        customer: Customer,
        startY: Int,
        paint: Paint,
        textPaint: Paint
    ): Int {
        val blockHeight = 44
        paint.style = Paint.Style.FILL
        paint.color = RGB_ZEBRA
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            startY.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (startY + blockHeight).toFloat(),
            paint
        )

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f
        paint.color = RGB_BORDER
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            startY.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (startY + blockHeight).toFloat(),
            paint
        )

        // Render Details
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.color = RGB_TEXT_DARK
        canvas.drawText("CUSTOMER DETAILS:", (MARGIN_LEFT + 10).toFloat(), (startY + 16).toFloat(), textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = RGB_TEXT_DARK
        canvas.drawText("${customer.name} (Segment: ${customer.category})", (MARGIN_LEFT + 10).toFloat(), (startY + 30).toFloat(), textPaint)

        textPaint.color = RGB_TEXT_MUTED
        canvas.drawText("Phone: ${customer.phone}", (MARGIN_LEFT + 240).toFloat(), (startY + 16).toFloat(), textPaint)
        canvas.drawText("Email: ${customer.email}", (MARGIN_LEFT + 240).toFloat(), (startY + 30).toFloat(), textPaint)

        // Render visual stamp status
        drawBadgeLabel(canvas, "Secured Data Archive", MARGIN_RIGHT - 110, startY + 14, paint, textPaint)

        return startY + blockHeight + 16
    }

    /**
     * Draw metadata box for stock summary filters
     */
    private fun drawFilterMetadataBlock(
        canvas: Canvas,
        category: String,
        rowCount: Int,
        startY: Int,
        paint: Paint,
        textPaint: Paint
    ): Int {
        val blockHeight = 44
        paint.style = Paint.Style.FILL
        paint.color = RGB_ZEBRA
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            startY.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (startY + blockHeight).toFloat(),
            paint
        )

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f
        paint.color = RGB_BORDER
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            startY.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (startY + blockHeight).toFloat(),
            paint
        )

        // Render details
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.color = RGB_TEXT_DARK
        canvas.drawText("INVENTORY REPORT SPECIFICATION:", (MARGIN_LEFT + 10).toFloat(), (startY + 16).toFloat(), textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = RGB_TEXT_DARK
        canvas.drawText("Target Category Scope: $category", (MARGIN_LEFT + 10).toFloat(), (startY + 30).toFloat(), textPaint)

        textPaint.color = RGB_TEXT_MUTED
        canvas.drawText("Active Records: $rowCount Products Listing", (MARGIN_LEFT + 260).toFloat(), (startY + 16).toFloat(), textPaint)
        canvas.drawText("Standard HSN Code compliant", (MARGIN_LEFT + 260).toFloat(), (startY + 30).toFloat(), textPaint)

        // Stamp badge
        drawBadgeLabel(canvas, "Live Asset Valuation", MARGIN_RIGHT - 115, startY + 14, paint, textPaint)

        return startY + blockHeight + 16
    }

    /**
     * Shared table structure header renderer
     */
    private fun drawTableHeader(
        canvas: Canvas,
        startY: Int,
        columns: List<String>,
        widths: List<Int>,
        paint: Paint,
        textPaint: Paint
    ): Int {
        val headerHeight = 22
        
        paint.style = Paint.Style.FILL
        paint.color = RGB_PRIMARY_DARK
        canvas.drawRect(
            MARGIN_LEFT.toFloat(),
            startY.toFloat(),
            MARGIN_RIGHT.toFloat(),
            (startY + headerHeight).toFloat(),
            paint
        )

        // Write header columns
        textPaint.color = RGB_HEADER_TEXT
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        var currX = MARGIN_LEFT
        columns.forEachIndexed { i, columnName ->
            // Date (i=0), RefNo (i=1), Description (i=2), HSN(i=0), Name(i=1), Cat(i=2) are left aligned
            // Quantities or Double balance fields are right aligned
            val isRightAlignedField = when (columnName) {
                "Debit", "Credit", "Balance", "Unit Cost", "Price", "Stock", "Value" -> true
                else -> false
            }

            if (isRightAlignedField) {
                drawRightAlignedText(canvas, columnName, currX + widths[i] - 4, startY + 14, textPaint)
            } else {
                canvas.drawText(columnName, (currX + 4).toFloat(), (startY + 14).toFloat(), textPaint)
            }
            currX += widths[i]
        }

        return startY + headerHeight + 2
    }

    /**
     * Shared canvas helper to align numerical texts safely
     */
    private fun drawRightAlignedText(canvas: Canvas, text: String, rightX: Int, y: Int, textPaint: Paint) {
        val width = textPaint.measureText(text)
        canvas.drawText(text, (rightX - width), y.toFloat(), textPaint)
    }

    /**
     * Helper to render neat badges on the report
     */
    private fun drawBadgeLabel(canvas: Canvas, text: String, x: Int, y: Int, paint: Paint, textPaint: Paint) {
        val badgeWidth = textPaint.measureText(text) + 12
        val badgeHeight = 16
        
        paint.style = Paint.Style.FILL
        paint.color = 0xFFCCFBF1.toInt() // Pale Teal Background
        canvas.drawRect(
            x.toFloat(),
            y.toFloat(),
            (x + badgeWidth),
            (y + badgeHeight).toFloat(),
            paint
        )

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f
        paint.color = RGB_ACCENT
        canvas.drawRect(
            x.toFloat(),
            y.toFloat(),
            (x + badgeWidth),
            (y + badgeHeight).toFloat(),
            paint
        )

        textPaint.color = RGB_ACCENT
        textPaint.textSize = 7f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(text, (x + 6).toFloat(), (y + 11).toFloat(), textPaint)
    }

    /**
     * Footer draw
     */
    private fun drawFooterPageNum(canvas: Canvas, pageNumber: Int, paint: Paint, textPaint: Paint) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.5f
        paint.color = RGB_BORDER
        canvas.drawLine(
            MARGIN_LEFT.toFloat(),
            MARGIN_BOTTOM.toFloat(),
            MARGIN_RIGHT.toFloat(),
            MARGIN_BOTTOM.toFloat(),
            paint
        )

        textPaint.color = RGB_TEXT_MUTED
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(
            "System generated verified accounting document. WealthBoard.", 
            MARGIN_LEFT.toFloat(), 
            (MARGIN_BOTTOM + 15).toFloat(), 
            textPaint
        )
        
        drawRightAlignedText(
            canvas, 
            "Page $pageNumber", 
            MARGIN_RIGHT, 
            MARGIN_BOTTOM + 15, 
            textPaint
        )
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, textPaint: Paint) {
        val paint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
            color = RGB_BORDER
        }
        canvas.drawLine(
            MARGIN_LEFT.toFloat(),
            MARGIN_BOTTOM.toFloat(),
            MARGIN_RIGHT.toFloat(),
            MARGIN_BOTTOM.toFloat(),
            paint
        )

        textPaint.color = RGB_TEXT_MUTED
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(
            "System generated verified accounting document. WealthBoard.", 
            MARGIN_LEFT.toFloat(), 
            (MARGIN_BOTTOM + 15).toFloat(), 
            textPaint
        )
        
        drawRightAlignedText(
            canvas, 
            "Page $pageNumber", 
            MARGIN_RIGHT, 
            MARGIN_BOTTOM + 15, 
            textPaint
        )
    }

    /**
     * Writes document bytes safely to external public directory downloads
     */
    private fun writePdfFileToDownloads(context: Context, pdfDocument: PdfDocument, filename: String): File? {
        return try {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            if (dir != null && !dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, filename)
            val stream = FileOutputStream(file)
            pdfDocument.writeTo(stream)
            stream.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Launches the native Android intent mechanism to share/open PDF document immediately
     */
    private fun triggerPdfIntent(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        try {
            val fileUri = FileProvider.getUriForFile(
                context,
                authority,
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            Toast.makeText(context, "PDF Report file created: ${file.name}", Toast.LENGTH_SHORT).show()
        } catch (e: Throwable) {
            e.printStackTrace()
            // Fallback to simpler sharing if no PDF viewer installed
            try {
                val fileUri = FileProvider.getUriForFile(
                    context,
                    authority,
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                val chooserIntent = Intent.createChooser(shareIntent, "Share Ledger PDF")
                if (context !is android.app.Activity) {
                    chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooserIntent)
            } catch (ex: Throwable) {
                ex.printStackTrace()
                Toast.makeText(context, "PDF Export Complete. Path: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- JSON Parsers for ERP Tables ---
    fun parseSaleInvoiceItems(jsonStr: String): List<SaleInvoiceItem> {
        val list = mutableListOf<SaleInvoiceItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    SaleInvoiceItem(
                        srNo = obj.optInt("srNo", i + 1),
                        productName = obj.optString("productName", ""),
                        productCode = obj.optString("productCode", ""),
                        hsnCode = obj.optString("hsnCode", ""),
                        quantity = obj.optInt("quantity", 1),
                        unit = obj.optString("unit", "pcs"),
                        rate = obj.optDouble("rate", 0.0),
                        discount = obj.optDouble("discount", 0.0),
                        taxPercentage = obj.optDouble("taxPercentage", 0.0),
                        cgstAmount = obj.optDouble("cgstAmount", 0.0),
                        sgstAmount = obj.optDouble("sgstAmount", 0.0),
                        igstAmount = obj.optDouble("igstAmount", 0.0),
                        totalAmount = obj.optDouble("totalAmount", 0.0)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun parsePurchaseInvoiceItems(jsonStr: String): List<PurchaseInvoiceItem> {
        val list = mutableListOf<PurchaseInvoiceItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    PurchaseInvoiceItem(
                        id = obj.optInt("id", i + 1),
                        productName = obj.optString("productName", ""),
                        category = obj.optString("category", ""),
                        brand = obj.optString("brand", ""),
                        batchNumber = obj.optString("batchNumber", "N/A"),
                        hsnCode = obj.optString("hsnCode", ""),
                        quantity = obj.optInt("quantity", 1),
                        unit = obj.optString("unit", "pcs"),
                        purchasePrice = obj.optDouble("purchasePrice", 0.0),
                        sellingPrice = obj.optDouble("sellingPrice", 0.0),
                        mrp = obj.optDouble("mrp", 0.0),
                        discount = obj.optDouble("discount", 0.0),
                        taxPercentage = obj.optDouble("taxPercentage", 0.0),
                        cgstAmount = obj.optDouble("cgstAmount", 0.0),
                        sgstAmount = obj.optDouble("sgstAmount", 0.0),
                        igstAmount = obj.optDouble("igstAmount", 0.0),
                        totalAmount = obj.optDouble("totalAmount", 0.0)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    /**
     * Generates a square QR Code Bitmap from raw data string (com.google.zxing)
     */
    fun generateQrCodeBitmap(data: String, size: Int = 100): android.graphics.Bitmap? {
        return try {
            val bitMatrix = com.google.zxing.MultiFormatWriter().encode(
                data,
                com.google.zxing.BarcodeFormat.QR_CODE,
                size,
                size
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            bitmap
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generates a tax invoice or estimate document in high contrast A4 layout
     */
    fun buildSalesInvoicePdf(
        context: Context,
        invoice: SaleInvoice,
        isUsd: Boolean
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()
            val textPaint = Paint().apply {
                color = RGB_TEXT_DARK
                isAntiAlias = true
            }

            var currentPageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            // Page Header
            var y = drawPdfHeader(canvas, invoice.invoiceType.uppercase(), paint, textPaint, context)

            // Dynamic Business Details Block (GSTIN, Address, Phone, Email)
            val businessPrefs = context.getSharedPreferences("BusinessProfilePrefs", Context.MODE_PRIVATE)
            val bizGstin = businessPrefs.getString("company_gstin", "07AAAAA1111A1Z1") ?: "07AAAAA1111A1Z1"
            val bizPhone = businessPrefs.getString("company_phone", "+91 98765 43210") ?: "+91 98765 43210"
            val bizEmail = businessPrefs.getString("company_email", "billing@wealthboard.in") ?: "billing@wealthboard.in"
            val bizAddress = businessPrefs.getString("company_address", "Sector 4, Innovation Tech Hub, New Delhi, India") ?: "Sector 4, Innovation Tech Hub, New Delhi, India"
            val bizName = businessPrefs.getString("company_name", "WEALTHBOARD RETAIL") ?: "WEALTHBOARD RETAIL"

            y += 8
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = RGB_TEXT_DARK
            canvas.drawText("SUPPLIER / ISSUING BUSINESS PROFILE DETAILS:", MARGIN_LEFT.toFloat(), y.toFloat(), textPaint)
            
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 7.5f
            textPaint.color = RGB_TEXT_MUTED
            canvas.drawText("Address / Hub: $bizAddress", MARGIN_LEFT.toFloat(), (y + 11).toFloat(), textPaint)
            canvas.drawText("GSTIN: $bizGstin | Contact Line: $bizPhone | Email Hub: $bizEmail", MARGIN_LEFT.toFloat(), (y + 22).toFloat(), textPaint)
            
            y += 30

            // Invoice Summary Card
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = RGB_BORDER
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 90).toFloat(), paint)

            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect(MARGIN_LEFT.toFloat() + 1, y.toFloat() + 1, MARGIN_RIGHT.toFloat() - 1, (y + 24).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 10f
            textPaint.color = RGB_TEXT_DARK
            canvas.drawText("INVOICE METRICS SUMMARY", (MARGIN_LEFT + 10).toFloat(), (y + 16).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 9f
            canvas.drawText("Invoice Number: ${invoice.invoiceNo}", (MARGIN_LEFT + 10).toFloat(), (y + 42).toFloat(), textPaint)
            canvas.drawText("Invoice Date: ${invoice.invoiceDate}", (MARGIN_LEFT + 10).toFloat(), (y + 58).toFloat(), textPaint)
            canvas.drawText("Payment Due: ${invoice.dueDate}", (MARGIN_LEFT + 10).toFloat(), (y + 74).toFloat(), textPaint)

            canvas.drawText("Payment Type: ${invoice.paymentMethod}", (MARGIN_LEFT + 260).toFloat(), (y + 42).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Terms Status: ${invoice.paymentStatus}", (MARGIN_LEFT + 260).toFloat(), (y + 58).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Client GSTIN: ${invoice.gstin.ifEmpty { "N/A / Unregistered" }}", (MARGIN_LEFT + 260).toFloat(), (y + 74).toFloat(), textPaint)

            y += 105

            // Customer Block
            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 80).toFloat(), paint)

            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect(MARGIN_LEFT.toFloat() + 1, y.toFloat() + 1, MARGIN_RIGHT.toFloat() - 1, (y + 20).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 9f
            canvas.drawText("BILL TO / DESPATCH DETAILS", (MARGIN_LEFT + 10).toFloat(), (y + 14).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Company/Client: ${invoice.customerName}", (MARGIN_LEFT + 10).toFloat(), (y + 36).toFloat(), textPaint)
            canvas.drawText("Address / Billing: ${invoice.billingAddress.ifEmpty { "Counter Walk-in Profile" }}", (MARGIN_LEFT + 10).toFloat(), (y + 52).toFloat(), textPaint)
            canvas.drawText("Shipping Address: ${invoice.shippingAddress.ifEmpty { "Counter Despatch" }}", (MARGIN_LEFT + 10).toFloat(), (y + 68).toFloat(), textPaint)

            y += 95

            // Multi-product Table
            val items = parseSaleInvoiceItems(invoice.itemsJson)

            // SrNo | Name | HSN | Qty | Rate | Tax% | Total
            val headers = listOf("Sr", "Product Details", "HSN/SAC", "Qty", "Rate", "Tax", "Amount")
            val colPositions = listOf(MARGIN_LEFT + 5, MARGIN_LEFT + 30, MARGIN_LEFT + 210, MARGIN_LEFT + 275, MARGIN_LEFT + 335, MARGIN_LEFT + 405, MARGIN_LEFT + 465)

            paint.style = Paint.Style.FILL
            paint.color = RGB_PRIMARY_DARK
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 24).toFloat(), paint)

            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            for (colIdx in headers.indices) {
                canvas.drawText(headers[colIdx], colPositions[colIdx].toFloat(), (y + 16).toFloat(), textPaint)
            }

            y += 24

            textPaint.color = RGB_TEXT_DARK
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            for (idx in items.indices) {
                val item = items[idx]

                paint.style = Paint.Style.FILL
                paint.color = if (idx % 2 == 0) RGB_ZEBRA else Color.WHITE
                canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 24).toFloat(), paint)

                canvas.drawText(item.srNo.toString(), colPositions[0].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(item.productName, colPositions[1].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(item.hsnCode, colPositions[2].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText("${item.quantity} ${item.unit}", colPositions[3].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(formatReportCurrency(item.rate, isUsd), colPositions[4].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText("${item.taxPercentage}%", colPositions[5].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(formatReportCurrency(item.totalAmount, isUsd), colPositions[6].toFloat(), (y + 16).toFloat(), textPaint)

                y += 24

                if (y > MARGIN_BOTTOM - 180) {
                    drawFooter(canvas, currentPageNum, textPaint)
                    pdfDocument.finishPage(page)
                    currentPageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = drawPdfHeader(canvas, invoice.invoiceType.uppercase(), paint, textPaint, context) + 20
                }
            }

            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawLine(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), y.toFloat(), paint)

            y += 15

            // Summary Totals Card
            val sumY = y
            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect((MARGIN_RIGHT - 240).toFloat(), sumY.toFloat(), MARGIN_RIGHT.toFloat(), (sumY + 110).toFloat(), paint)

            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawRect((MARGIN_RIGHT - 240).toFloat(), sumY.toFloat(), MARGIN_RIGHT.toFloat(), (sumY + 110).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.color = RGB_TEXT_DARK
            
            canvas.drawText("Subtotal:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 20).toFloat(), textPaint)
            val subtotal = invoice.totalAmount + invoice.discountSum - invoice.cgstSum - invoice.sgstSum - invoice.igstSum
            drawRightAlignedText(canvas, formatReportCurrency(subtotal, isUsd), MARGIN_RIGHT - 10, sumY + 20, textPaint)

            canvas.drawText("Product Discounts:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 38).toFloat(), textPaint)
            drawRightAlignedText(canvas, "- " + formatReportCurrency(invoice.discountSum, isUsd), MARGIN_RIGHT - 10, sumY + 38, textPaint)

            canvas.drawText("CGST + SGST (9%+9%):", (MARGIN_RIGHT - 230).toFloat(), (sumY + 56).toFloat(), textPaint)
            drawRightAlignedText(canvas, "+ " + formatReportCurrency(invoice.cgstSum + invoice.sgstSum, isUsd), MARGIN_RIGHT - 10, sumY + 56, textPaint)

            canvas.drawText("IGST Tax Zone:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 74).toFloat(), textPaint)
            drawRightAlignedText(canvas, "+ " + formatReportCurrency(invoice.igstSum, isUsd), MARGIN_RIGHT - 10, sumY + 74, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("INVOICE GRAND TOTAL:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 95).toFloat(), textPaint)
            drawRightAlignedText(canvas, formatReportCurrency(invoice.totalAmount, isUsd), MARGIN_RIGHT - 10, sumY + 95, textPaint)

            // Bank Accounts and Scannable QR Codes Panel
            val accHolder = businessPrefs.getString("bank_account_name", "WEALTHBOARD RETAIL PRIVATE LIMITED") ?: "WEALTHBOARD RETAIL PRIVATE LIMITED"
            val bankName = businessPrefs.getString("bank_name", "State Bank of India (SBI)") ?: "State Bank of India (SBI)"
            val accNo = businessPrefs.getString("bank_account_number", "340010204050") ?: "340010204050"
            val ifscCode = businessPrefs.getString("bank_ifsc_code", "SBIN0001234") ?: "SBIN0001234"
            val branchName = businessPrefs.getString("bank_branch_name", "Main Corporate Branch, Delhi") ?: "Main Corporate Branch, Delhi"
            val upiId = businessPrefs.getString("bank_upi_id", "wealthboard@sbi") ?: "wealthboard@sbi"

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.color = RGB_TEXT_DARK
            canvas.drawText("OFFICIAL BANK PAYMENT CHANNELS:", MARGIN_LEFT.toFloat(), (sumY + 16).toFloat(), textPaint)
            
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 7.5f
            textPaint.color = RGB_TEXT_DARK
            canvas.drawText("Holder: $accHolder", MARGIN_LEFT.toFloat(), (sumY + 27).toFloat(), textPaint)
            canvas.drawText("Bank: $bankName", MARGIN_LEFT.toFloat(), (sumY + 37).toFloat(), textPaint)
            canvas.drawText("A/C No: $accNo", MARGIN_LEFT.toFloat(), (sumY + 47).toFloat(), textPaint)
            canvas.drawText("IFSC: $ifscCode | Branch: $branchName", MARGIN_LEFT.toFloat(), (sumY + 57).toFloat(), textPaint)
            canvas.drawText("Direct UPI ID: $upiId", MARGIN_LEFT.toFloat(), (sumY + 67).toFloat(), textPaint)

            val upiPayload = "upi://pay?pa=$upiId&pn=${bizName.replace(" ", "%20")}&am=${invoice.totalAmount}"
            val qrBitmap = generateQrCodeBitmap(upiPayload, 56)
            
            if (qrBitmap != null) {
                paint.style = Paint.Style.STROKE
                paint.color = RGB_BORDER
                canvas.drawRect((MARGIN_LEFT + 225).toFloat(), (sumY + 10).toFloat(), (MARGIN_LEFT + 288).toFloat(), (sumY + 73).toFloat(), paint)
                
                canvas.drawBitmap(qrBitmap, (MARGIN_LEFT + 227).toFloat(), (sumY + 12).toFloat(), paint)
                
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 6.5f
                textPaint.color = RGB_ACCENT
                canvas.drawText("SCAN TO PAY UPI", (MARGIN_LEFT + 225).toFloat(), (sumY + 81).toFloat(), textPaint)
            }

            // Left notes
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 7.5f
            canvas.drawText("COMPLIANCE NOTE & ACCREDITATION:", MARGIN_LEFT.toFloat(), (sumY + 92).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 6.5f
            canvas.drawText("1. Tax paid on Reverse Charge mechanism: No. Accredited Invoice Document.", MARGIN_LEFT.toFloat(), (sumY + 101).toFloat(), textPaint)
            canvas.drawText("2. Serves as an original copy of document.", MARGIN_LEFT.toFloat(), (sumY + 109).toFloat(), textPaint)

            // Authorized block (re-moved or adjusted down to prevent overlapping)
            // Draw Seal
            paint.style = Paint.Style.STROKE
            paint.color = RGB_ACCENT
            paint.strokeWidth = 1f
            // We draw the seal box at the bottom left-ish area
            canvas.drawRect(MARGIN_LEFT.toFloat(), (sumY + 115).toFloat(), (MARGIN_LEFT + 120).toFloat(), (sumY + 132).toFloat(), paint)
            textPaint.color = RGB_ACCENT
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 7f
            canvas.drawText("VERIFIED SAAS SEAL", (MARGIN_LEFT + 12).toFloat(), (sumY + 126).toFloat(), textPaint)

            drawFooter(canvas, currentPageNum, textPaint)
            pdfDocument.finishPage(page)

            // Write File
            val filename = "Sales_Invoice_${invoice.invoiceNo}.pdf"
            val file = writePdfFileToDownloads(context, pdfDocument, filename)
            pdfDocument.close()

            if (file != null) {
                triggerPdfIntent(context, file)
            }
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Generates a purchase bill voucher layout
     */
    fun buildPurchaseInvoicePdf(
        context: Context,
        purchase: PurchaseInvoice,
        isUsd: Boolean
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()
            val textPaint = Paint().apply {
                color = RGB_TEXT_DARK
                isAntiAlias = true
            }

            var currentPageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            // Page Header
            var y = drawPdfHeader(canvas, "PURCHASE VOUCHER RECORD", paint, textPaint, context)

            // Bill Summary Card
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = RGB_BORDER
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 90).toFloat(), paint)

            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect(MARGIN_LEFT.toFloat() + 1, y.toFloat() + 1, MARGIN_RIGHT.toFloat() - 1, (y + 24).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 10f
            textPaint.color = RGB_TEXT_DARK
            canvas.drawText("PURCHASE TRANSACTION SUMMARY", (MARGIN_LEFT + 10).toFloat(), (y + 16).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 9f
            canvas.drawText("Purchase Bill No: ${purchase.purchaseNo}", (MARGIN_LEFT + 10).toFloat(), (y + 42).toFloat(), textPaint)
            canvas.drawText("Purchase Date: ${purchase.purchaseDate}", (MARGIN_LEFT + 10).toFloat(), (y + 58).toFloat(), textPaint)
            canvas.drawText("Due Amount: ${formatReportCurrency(purchase.dueAmount, isUsd)}", (MARGIN_LEFT + 10).toFloat(), (y + 74).toFloat(), textPaint)

            canvas.drawText("Paid Route: ${purchase.paymentMethod}", (MARGIN_LEFT + 260).toFloat(), (y + 42).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Bill Status: ${purchase.paymentStatus}", (MARGIN_LEFT + 260).toFloat(), (y + 58).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Supplier GSTIN: ${purchase.gstin.ifEmpty { "N/A / Unregistered" }}", (MARGIN_LEFT + 260).toFloat(), (y + 74).toFloat(), textPaint)

            y += 105

            // Vendor Info Block
            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 80).toFloat(), paint)

            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect(MARGIN_LEFT.toFloat() + 1, y.toFloat() + 1, MARGIN_RIGHT.toFloat() - 1, (y + 20).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 9f
            canvas.drawText("SUPPLIER / VENDOR DETAILS", (MARGIN_LEFT + 10).toFloat(), (y + 14).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Vendor Name: ${purchase.vendorName} (${purchase.companyName})", (MARGIN_LEFT + 10).toFloat(), (y + 36).toFloat(), textPaint)
            canvas.drawText("Address: ${purchase.address.ifEmpty { "Registered Vendor Address" }}", (MARGIN_LEFT + 10).toFloat(), (y + 52).toFloat(), textPaint)
            canvas.drawText("Mobile: ${purchase.phone}  |  Email: ${purchase.email}", (MARGIN_LEFT + 10).toFloat(), (y + 68).toFloat(), textPaint)

            y += 95

            // Purchases Table
            val items = parsePurchaseInvoiceItems(purchase.itemsJson)

            // SrNo | Name | Batch | Qty | Price | Tax% | Subtotal
            val headers = listOf("Sr", "Product Description", "Batch No", "Qty", "Price", "Tax", "Amount")
            val colPositions = listOf(MARGIN_LEFT + 5, MARGIN_LEFT + 30, MARGIN_LEFT + 205, MARGIN_LEFT + 270, MARGIN_LEFT + 330, MARGIN_LEFT + 400, MARGIN_LEFT + 460)

            paint.style = Paint.Style.FILL
            paint.color = RGB_PRIMARY_DARK
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 24).toFloat(), paint)

            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            for (colIdx in headers.indices) {
                canvas.drawText(headers[colIdx], colPositions[colIdx].toFloat(), (y + 16).toFloat(), textPaint)
            }

            y += 24

            textPaint.color = RGB_TEXT_DARK
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            for (idx in items.indices) {
                val item = items[idx]

                paint.style = Paint.Style.FILL
                paint.color = if (idx % 2 == 0) RGB_ZEBRA else Color.WHITE
                canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 24).toFloat(), paint)

                canvas.drawText((idx + 1).toString(), colPositions[0].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(item.productName, colPositions[1].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(item.batchNumber, colPositions[2].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText("${item.quantity} ${item.unit}", colPositions[3].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(formatReportCurrency(item.purchasePrice, isUsd), colPositions[4].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText("${item.taxPercentage}%", colPositions[5].toFloat(), (y + 16).toFloat(), textPaint)
                canvas.drawText(formatReportCurrency(item.totalAmount, isUsd), colPositions[6].toFloat(), (y + 16).toFloat(), textPaint)

                y += 24

                if (y > MARGIN_BOTTOM - 180) {
                    drawFooter(canvas, currentPageNum, textPaint)
                    pdfDocument.finishPage(page)
                    currentPageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = drawPdfHeader(canvas, "PURCHASE RECORD", paint, textPaint, context) + 20
                }
            }

            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawLine(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), y.toFloat(), paint)

            y += 15

            // Totals
            val sumY = y
            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect((MARGIN_RIGHT - 240).toFloat(), sumY.toFloat(), MARGIN_RIGHT.toFloat(), (sumY + 110).toFloat(), paint)

            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            canvas.drawRect((MARGIN_RIGHT - 240).toFloat(), sumY.toFloat(), MARGIN_RIGHT.toFloat(), (sumY + 110).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.color = RGB_TEXT_DARK

            canvas.drawText("Subtotal Cost:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 20).toFloat(), textPaint)
            val subPrice = purchase.totalAmount - purchase.cgstSum - purchase.sgstSum - purchase.igstSum - purchase.transportCharges - purchase.otherCharges + purchase.discountSum
            drawRightAlignedText(canvas, formatReportCurrency(subPrice, isUsd), MARGIN_RIGHT - 10, sumY + 20, textPaint)

            canvas.drawText("Purchase Discounts:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 38).toFloat(), textPaint)
            drawRightAlignedText(canvas, "- " + formatReportCurrency(purchase.discountSum, isUsd), MARGIN_RIGHT - 10, sumY + 38, textPaint)

            canvas.drawText("Input CGST+SGST:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 56).toFloat(), textPaint)
            drawRightAlignedText(canvas, "+ " + formatReportCurrency(purchase.cgstSum + purchase.sgstSum, isUsd), MARGIN_RIGHT - 10, sumY + 56, textPaint)

            canvas.drawText("Lorry / Other Fees:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 74).toFloat(), textPaint)
            drawRightAlignedText(canvas, "+ " + formatReportCurrency(purchase.transportCharges + purchase.otherCharges, isUsd), MARGIN_RIGHT - 10, sumY + 74, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("BILL TOTAL AMOUNT:", (MARGIN_RIGHT - 230).toFloat(), (sumY + 95).toFloat(), textPaint)
            drawRightAlignedText(canvas, formatReportCurrency(purchase.totalAmount, isUsd), MARGIN_RIGHT - 10, sumY + 95, textPaint)

            // Notes
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8f
            canvas.drawText("AUDITING / INWARD DOCUMENT INFO:", MARGIN_LEFT.toFloat(), (sumY + 20).toFloat(), textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("- Generated for internal retail inventory audit.", MARGIN_LEFT.toFloat(), (sumY + 34).toFloat(), textPaint)
            canvas.drawText("- Input Tax Credit (ITC) claim matches supplier GSTR-1.", MARGIN_LEFT.toFloat(), (sumY + 46).toFloat(), textPaint)
            canvas.drawText("- Transport / Lorry details registered on voucher.", MARGIN_LEFT.toFloat(), (sumY + 58).toFloat(), textPaint)

            // Stamp
            paint.style = Paint.Style.STROKE
            paint.color = RGB_PRIMARY_DARK
            paint.strokeWidth = 1f
            canvas.drawRect(MARGIN_LEFT.toFloat(), (sumY + 75).toFloat(), (MARGIN_LEFT + 150).toFloat(), (sumY + 110).toFloat(), paint)
            textPaint.color = RGB_PRIMARY_DARK
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("INWARDED STAMP", (MARGIN_LEFT + 25).toFloat(), (sumY + 95).toFloat(), textPaint)

            drawFooter(canvas, currentPageNum, textPaint)
            pdfDocument.finishPage(page)

            // Save File
            val filename = "Purchase_Bill_${purchase.purchaseNo}.pdf"
            val file = writePdfFileToDownloads(context, pdfDocument, filename)
            pdfDocument.close()

            if (file != null) {
                triggerPdfIntent(context, file)
            }
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Generates a beautiful multi-page PDF document representing the entire ERP and Retail database sheets.
     */
    fun buildFullDatabasePdf(
        context: Context,
        users: List<Pair<String, String>>,
        products: List<Product>,
        customers: List<Customer>,
        sales: List<SaleTransaction>,
        vendors: List<Vendor>,
        purchases: List<PurchaseInvoice>,
        invoices: List<SaleInvoice>,
        inventoryLogs: List<InventoryMovementLog>,
        isUsd: Boolean
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()
            val textPaint = Paint().apply {
                color = RGB_TEXT_DARK
                isAntiAlias = true
            }

            var currentPageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            var y = drawPdfHeader(canvas, "COMPLETE SYSTEM DATABASE BACKUP", paint, textPaint, context)

            // Database Overview stat summary block
            paint.style = Paint.Style.FILL
            paint.color = RGB_ZEBRA
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 60).toFloat(), paint)
            paint.style = Paint.Style.STROKE
            paint.color = RGB_BORDER
            paint.strokeWidth = 1f
            canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 60).toFloat(), paint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 10f
            textPaint.color = RGB_PRIMARY_DARK
            canvas.drawText("DATABASE SNAPSHOT REPORT SUMMARY", (MARGIN_LEFT + 12).toFloat(), (y + 20).toFloat(), textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 8.5f
            textPaint.color = RGB_TEXT_MUTED
            canvas.drawText("Users: ${users.size} | Products: ${products.size} | Customers: ${customers.size} | Sales: ${sales.size}", (MARGIN_LEFT + 12).toFloat(), (y + 36).toFloat(), textPaint)
            canvas.drawText("Vendors: ${vendors.size} | Purchases: ${purchases.size} | Invoices: ${invoices.size} | Logs: ${inventoryLogs.size}", (MARGIN_LEFT + 12).toFloat(), (y + 48).toFloat(), textPaint)

            y += 80

            // Helper to render sections
            fun <T> drawTabularSection(
                sectionTitle: String,
                items: List<T>,
                cols: List<String>,
                colWidths: List<Int>,
                rowRenderer: (T, Int, Int) -> Unit
            ) {
                if (y + 50 > MARGIN_BOTTOM) {
                    drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                    pdfDocument.finishPage(page)
                    currentPageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = MARGIN_TOP
                    y = drawPdfHeader(canvas, "COMPLETE SYSTEM DATABASE BACKUP", paint, textPaint, context)
                }

                paint.style = Paint.Style.FILL
                paint.color = RGB_PRIMARY_DARK
                canvas.drawRect(MARGIN_LEFT.toFloat(), y.toFloat(), MARGIN_RIGHT.toFloat(), (y + 20).toFloat(), paint)

                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 9f
                textPaint.color = RGB_HEADER_TEXT
                canvas.drawText(sectionTitle, (MARGIN_LEFT + 10).toFloat(), (y + 14).toFloat(), textPaint)

                y += 24
                y = drawTableHeader(canvas, y, cols, colWidths, paint, textPaint)

                if (items.isEmpty()) {
                    paint.style = Paint.Style.FILL
                    paint.color = RGB_ZEBRA
                    canvas.drawRect(MARGIN_LEFT.toFloat(), (y - 2).toFloat(), MARGIN_RIGHT.toFloat(), (y + 18).toFloat(), paint)
                    
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                    textPaint.textSize = 8f
                    textPaint.color = RGB_TEXT_MUTED
                    canvas.drawText("No records found inside this worksheet table.", (MARGIN_LEFT + 10).toFloat(), (y + 11).toFloat(), textPaint)
                    y += 20
                } else {
                    items.forEachIndexed { idx, item ->
                        val rowHeight = 22
                        if (y + rowHeight > MARGIN_BOTTOM) {
                            drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
                            pdfDocument.finishPage(page)
                            currentPageNum++
                            pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, currentPageNum).create()
                            page = pdfDocument.startPage(pageInfo)
                            canvas = page.canvas
                            y = MARGIN_TOP
                            y = drawPdfHeader(canvas, "COMPLETE SYSTEM DATABASE BACKUP", paint, textPaint, context)
                            y = drawTableHeader(canvas, y, cols, colWidths, paint, textPaint)
                        }

                        paint.style = Paint.Style.FILL
                        paint.color = if (idx % 2 == 0) RGB_ZEBRA else Color.WHITE
                        canvas.drawRect(MARGIN_LEFT.toFloat(), (y - 2).toFloat(), MARGIN_RIGHT.toFloat(), (y + rowHeight - 2).toFloat(), paint)

                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 0.5f
                        paint.color = RGB_BORDER
                        canvas.drawLine(MARGIN_LEFT.toFloat(), (y + rowHeight - 2).toFloat(), MARGIN_RIGHT.toFloat(), (y + rowHeight - 2).toFloat(), paint)

                        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                        textPaint.textSize = 7.5f
                        textPaint.color = RGB_TEXT_DARK

                        rowRenderer(item, idx, y)
                        y += rowHeight
                    }
                }
                y += 20
            }

            // USER REGISTRY
            drawTabularSection(
                "1. USERS SECURITY REGISTRY",
                users,
                listOf("No.", "Username", "Credentials Type"),
                listOf(50, 200, 265)
            ) { item, idx, startY ->
                canvas.drawText("${idx + 1}", (MARGIN_LEFT + 6).toFloat(), (startY + 12).toFloat(), textPaint)
                canvas.drawText(item.first, (MARGIN_LEFT + 56).toFloat(), (startY + 12).toFloat(), textPaint)
                canvas.drawText("Active SHA-256 Authentication credentials (Hidden for security reasons)", (MARGIN_LEFT + 256).toFloat(), (startY + 12).toFloat(), textPaint)
            }

            // PRODUCTS CATALOG INVENTORY
            drawTabularSection(
                "2. PRODUCTS CATALOG INVENTORY",
                products,
                listOf("ID", "Product Name", "Category", "Cost Price", "Sell Price", "Stock"),
                listOf(40, 180, 110, 65, 65, 55)
            ) { item, idx, startY ->
                canvas.drawText("P-${item.id}", (MARGIN_LEFT + 4).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var pName = item.name
                if (pName.length > 32) pName = pName.substring(0, 30) + ".."
                canvas.drawText(pName, (MARGIN_LEFT + 44).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var cat = item.category
                if (cat.length > 18) cat = cat.substring(0, 16) + ".."
                canvas.drawText(cat, (MARGIN_LEFT + 224).toFloat(), (startY + 12).toFloat(), textPaint)
                
                drawRightAlignedText(canvas, formatReportCurrency(item.unitCost, isUsd), MARGIN_LEFT + 220 + 65 + 40, startY + 12, textPaint)
                drawRightAlignedText(canvas, formatReportCurrency(item.unitPrice, isUsd), MARGIN_LEFT + 220 + 65 * 2 + 40, startY + 12, textPaint)
                drawRightAlignedText(canvas, "${item.availableStock}", MARGIN_RIGHT - 10, startY + 12, textPaint)
            }

            // CUSTOMER REGISTRY
            drawTabularSection(
                "3. CUSTOMER REGISTRY",
                customers,
                listOf("ID", "Customer Name", "Category", "Phone No", "Email / Notes"),
                listOf(40, 140, 100, 100, 135)
            ) { item, idx, startY ->
                canvas.drawText("C-${item.id}", (MARGIN_LEFT + 4).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var name = item.name
                if (name.length > 22) name = name.substring(0, 20) + ".."
                canvas.drawText(name, (MARGIN_LEFT + 44).toFloat(), (startY + 12).toFloat(), textPaint)
                
                canvas.drawText(item.category, (MARGIN_LEFT + 184).toFloat(), (startY + 12).toFloat(), textPaint)
                canvas.drawText(item.phone, (MARGIN_LEFT + 284).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var details = "${item.email} ${item.notes}".trim()
                if (details.isEmpty()) details = "No contact notes listed."
                if (details.length > 26) details = details.substring(0, 24) + ".."
                canvas.drawText(details, (MARGIN_LEFT + 384).toFloat(), (startY + 12).toFloat(), textPaint)
            }

            // SALES REGISTER HISTORY
            drawTabularSection(
                "4. SALES REGISTER HISTORY",
                sales,
                listOf("ID", "Date", "Product Item Name", "Customer", "Qty", "Total", "Status"),
                listOf(35, 80, 130, 115, 35, 60, 60)
            ) { item, idx, startY ->
                canvas.drawText("${item.id}", (MARGIN_LEFT + 4).toFloat(), (startY + 12).toFloat(), textPaint)
                
                val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(item.timestamp))
                canvas.drawText(dateLabel, (MARGIN_LEFT + 39).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var pName = item.productName
                if (pName.length > 22) pName = pName.substring(0, 20) + ".."
                canvas.drawText(pName, (MARGIN_LEFT + 119).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var cust = item.customerName.ifEmpty { "Counter Walk-in" }
                if (cust.length > 18) cust = cust.substring(0, 16) + ".."
                canvas.drawText(cust, (MARGIN_LEFT + 249).toFloat(), (startY + 12).toFloat(), textPaint)
                
                drawRightAlignedText(canvas, "${item.quantity}", MARGIN_LEFT + 364 + 31, startY + 12, textPaint)
                drawRightAlignedText(canvas, formatReportCurrency(item.totalAmount, isUsd), MARGIN_LEFT + 399 + 56, startY + 12, textPaint)
                
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 7.5f
                val isVoid = item.status == "NULLED" || item.status == "REFUNDED"
                if (isVoid) {
                    textPaint.color = 0xFFBA1A1A.toInt()
                } else {
                    textPaint.color = 0xFF2E7D32.toInt()
                }
                canvas.drawText(item.status, (MARGIN_LEFT + 464).toFloat(), (startY + 12).toFloat(), textPaint)
            }

            // VENDORS REGISTRY
            drawTabularSection(
                "5. VENDORS REGISTRY",
                vendors,
                listOf("ID", "Vendor Name", "Contact Phone", "Address & Location Details"),
                listOf(50, 150, 110, 205)
            ) { item, idx, startY ->
                canvas.drawText("V-${item.id}", (MARGIN_LEFT + 6).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var name = item.name
                if (name.length > 24) name = name.substring(0, 22) + ".."
                canvas.drawText(name, (MARGIN_LEFT + 56).toFloat(), (startY + 12).toFloat(), textPaint)
                
                canvas.drawText(item.phone, (MARGIN_LEFT + 206).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var adr = item.address.ifEmpty { "No address listed." }
                if (adr.length > 38) adr = adr.substring(0, 36) + ".."
                canvas.drawText(adr, (MARGIN_LEFT + 316).toFloat(), (startY + 12).toFloat(), textPaint)
            }

            // ERP PURCHASES INWARDS LOG
            drawTabularSection(
                "6. ERP PURCHASES INWARDS LOG",
                purchases,
                listOf("ID", "Receipt Date", "Invoice No Reference", "Vendor Name", "Total Amount"),
                listOf(50, 100, 110, 155, 100)
            ) { item, idx, startY ->
                canvas.drawText("${item.id}", (MARGIN_LEFT + 6).toFloat(), (startY + 12).toFloat(), textPaint)
                
                val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(item.timestamp))
                canvas.drawText(dateLabel, (MARGIN_LEFT + 56).toFloat(), (startY + 12).toFloat(), textPaint)
                
                canvas.drawText(item.purchaseNo, (MARGIN_LEFT + 156).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var vendor = item.vendorName
                if (vendor.length > 24) vendor = vendor.substring(0, 22) + ".."
                canvas.drawText(vendor, (MARGIN_LEFT + 266).toFloat(), (startY + 12).toFloat(), textPaint)
                
                drawRightAlignedText(canvas, formatReportCurrency(item.totalAmount, isUsd), MARGIN_RIGHT - 12, startY + 12, textPaint)
            }

            // TAX INVOICES & BILLS SUMMARY
            drawTabularSection(
                "7. TAX INVOICES & BILLS SUMMARY",
                invoices,
                listOf("ID", "Invoice Reference No.", "Invoice Type", "Customer Name", "Invoice Net Total"),
                listOf(40, 130, 95, 150, 100)
            ) { item, idx, startY ->
                canvas.drawText("${item.id}", (MARGIN_LEFT + 4).toFloat(), (startY + 12).toFloat(), textPaint)
                canvas.drawText(item.invoiceNo, (MARGIN_LEFT + 44).toFloat(), (startY + 12).toFloat(), textPaint)
                canvas.drawText(item.invoiceType, (MARGIN_LEFT + 174).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var custName = item.customerName.ifEmpty { "Counter Walk-in" }
                if (custName.length > 24) custName = custName.substring(0, 22) + ".."
                canvas.drawText(custName, (MARGIN_LEFT + 269).toFloat(), (startY + 12).toFloat(), textPaint)
                
                drawRightAlignedText(canvas, formatReportCurrency(item.totalAmount, isUsd), MARGIN_RIGHT - 12, startY + 12, textPaint)
            }

            // REALTIME STOCK AUDIT TRAIL LOGS
            drawTabularSection(
                "8. REALTIME STOCK AUDIT TRAIL LOGS",
                inventoryLogs,
                listOf("ID", "Log Timestamp", "Operation Action", "Product Name Ref", "Change", "Ref Reference"),
                listOf(40, 105, 90, 175, 50, 55)
            ) { item, idx, startY ->
                canvas.drawText("${item.id}", (MARGIN_LEFT + 4).toFloat(), (startY + 12).toFloat(), textPaint)
                
                val timeLabel = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(item.timestamp))
                canvas.drawText(timeLabel, (MARGIN_LEFT + 44).toFloat(), (startY + 12).toFloat(), textPaint)
                
                canvas.drawText(item.actionType, (MARGIN_LEFT + 149).toFloat(), (startY + 12).toFloat(), textPaint)
                
                var name = item.productName
                if (name.length > 30) name = name.substring(0, 28) + ".."
                canvas.drawText(name, (MARGIN_LEFT + 239).toFloat(), (startY + 12).toFloat(), textPaint)
                
                val changeStr = if (item.changeQty >= 0) "+${item.changeQty}" else "${item.changeQty}"
                drawRightAlignedText(canvas, changeStr, MARGIN_LEFT + 414 + 46, startY + 12, textPaint)
                drawRightAlignedText(canvas, item.referenceNo, MARGIN_RIGHT - 12, startY + 12, textPaint)
            }

            drawFooterPageNum(canvas, currentPageNum, paint, textPaint)
            pdfDocument.finishPage(page)

            val dir = context.cacheDir
            val pdfFile = File(dir, "retail_ledger_database.pdf")
            val stream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(stream)
            stream.close()
            pdfDocument.close()

            return pdfFile
        } catch (e: Throwable) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * CODEBOOK 2: SECURE DIRECT WHATSAPP & SHARING INTENT FOR INVOICE PDFS
     */
    fun shareInvoicePdfViaWhatsApp(
        context: Context,
        file: File,
        phone: String?,
        invoiceNo: String,
        totalAmount: Double,
        currencySymbol: String = "₹"
    ) {
        val authority = "${context.packageName}.fileprovider"
        try {
            // 1. FILE PROVIDER SETUP: Safely configure FileProvider URI for external application sharing
            val fileUri = FileProvider.getUriForFile(context, authority, file)
            
            // 3. MESSAGE & PHONE PARSING: Dynamically clean phone number (remove spaces, symbols)
            val cleanedPhone = (phone ?: "").replace(Regex("[^0-9]"), "")
            
            // 4. TEXT COMPOSITION: Compose professional message
            val message = "Dear Customer,\n\nThank you for choosing us! Please find attached the PDF invoice *#$invoiceNo* totaling *$currencySymbol$totalAmount*.\n\nWe appreciate your business!\nBest Regards."

            // 2. DIRECT WHATSAPP TARGETING: Construct intent with target package "com.whatsapp"
            val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_TEXT, message)
                if (cleanedPhone.isNotEmpty()) {
                    // Correct WhatsApp deep link / message routing schema via JID
                    putExtra("jid", "$cleanedPhone@s.whatsapp.net")
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(whatsappIntent)
            Toast.makeText(context, "Opening WhatsApp...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            
            // 5. ROBUST SYSTEM FALLBACK: Gracefully fall back to standard Share Chooser Intent
            try {
                val fileUri = FileProvider.getUriForFile(context, authority, file)
                val message = "Dear Customer,\n\nThank you for choosing us! Please find attached the PDF invoice *#$invoiceNo* totaling *$currencySymbol$totalAmount*.\n\nWe appreciate your business!\nBest Regards."
                
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                val chooser = Intent.createChooser(fallbackIntent, "Send Invoice via...")
                if (context !is android.app.Activity) {
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                Toast.makeText(context, "WhatsApp not available. Opened system share sheet.", Toast.LENGTH_SHORT).show()
            } catch (ex: Exception) {
                ex.printStackTrace()
                Toast.makeText(context, "Failed to share: ${ex.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
