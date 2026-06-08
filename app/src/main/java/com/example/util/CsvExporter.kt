package com.example.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Product
import com.example.data.SaleTransaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private fun escapeCsvValue(value: String?): String {
        if (value == null) return ""
        val cleanValue = value.replace("\"", "\"\"")
        return if (cleanValue.contains(",") || cleanValue.contains("\n") || cleanValue.contains("\r") || cleanValue.contains("\"")) {
            "\"$cleanValue\""
        } else {
            cleanValue
        }
    }

    fun exportProductsToCsv(context: Context, products: List<Product>): File? {
        val headers = listOf(
            "Product ID", "Name", "Category", "Hsn Code", "Unit Price", 
            "Unit Cost", "Available Stock", "Low Stock Threshold", "SKU", 
            "Barcode", "Unit Type", "Brand", "Warehouse"
        )
        
        val csvContent = buildString {
            // Write headers
            append(headers.joinToString(","))
            append("\n")
            
            // Write data rows
            products.forEach { p ->
                val row = listOf(
                    p.id.toString(),
                    p.name,
                    p.category,
                    p.hsnCode,
                    p.unitPrice.toString(),
                    p.unitCost.toString(),
                    p.availableStock.toString(),
                    p.lowStockThreshold.toString(),
                    p.sku,
                    p.barcode,
                    p.unitType,
                    p.brand,
                    p.warehouse
                ).map { escapeCsvValue(it) }
                append(row.joinToString(","))
                append("\n")
            }
        }
        
        return saveAndShareCsv(context, "Inventory_Report", csvContent)
    }

    fun exportSalesToCsv(context: Context, sales: List<SaleTransaction>): File? {
        val headers = listOf(
            "Transaction ID", "Product Name", "Customer Name", "Quantity", 
            "Total Amount", "Timestamp", "Formatted Time", "Status", 
            "Invoice No", "Payment Status", "Date String", "Unit Price", 
            "GST Percentage", "Paid Amount", "Due Amount", "Due Date"
        )
        
        val csvContent = buildString {
            // Write headers
            append(headers.joinToString(","))
            append("\n")
            
            // Write data rows
            sales.forEach { s ->
                val row = listOf(
                    s.id.toString(),
                    s.productName,
                    s.customerName,
                    s.quantity.toString(),
                    s.totalAmount.toString(),
                    s.timestamp.toString(),
                    s.timeLabel,
                    s.status,
                    s.invoiceNo ?: "",
                    s.paymentStatus ?: "",
                    s.dateString ?: "",
                    (s.unitPrice ?: 0.0).toString(),
                    (s.gstPercentage ?: 0.0).toString(),
                    (s.paidAmount ?: 0.0).toString(),
                    (s.dueAmount ?: 0.0).toString(),
                    s.dueDate ?: ""
                ).map { escapeCsvValue(it) }
                append(row.joinToString(","))
                append("\n")
            }
        }
        
        return saveAndShareCsv(context, "Sales_Logs_Report", csvContent)
    }

    private fun saveAndShareCsv(context: Context, baseName: String, csvContent: String): File? {
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val filename = "${baseName}_$timestamp.csv"
            
            // Save to external files cache directory or cache dir so FileProvider can serve it
            val exportDir = File(context.cacheDir, "csv_exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            
            val file = File(exportDir, filename)
            com.example.util.StringEncodingHelper.writeTextUtf8(file, csvContent, includeBom = true)
            
            triggerShareIntent(context, file)
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            return null
        }
    }

    private fun triggerShareIntent(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        try {
            val fileUri = FileProvider.getUriForFile(
                context,
                authority,
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Exported Report: ${file.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            
            val chooserIntent = Intent.createChooser(shareIntent, "Save or Export CSV File")
            if (context !is android.app.Activity) {
                chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
            Toast.makeText(context, "CSV exported successfully: ${file.name}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Share failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
