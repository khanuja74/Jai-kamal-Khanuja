package com.example.util

import android.content.Context
import com.example.data.*
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExcelDatabaseHelper {

    private fun String.escapeXml(): String {
        return this.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun String.unescapeXml(): String {
        return this.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
    }

    /**
     * Structure of Excel file (SpreadsheetML 2003 XML format).
     * This is natively understood by Excel, LibreOffice, WPS, and Google Sheets, and supports multiple worksheets.
     */
    fun generateExcelXml(
        users: List<Pair<String, String>>,
        products: List<Product>,
        customers: List<Customer>,
        sales: List<SaleTransaction>,
        vendors: List<Vendor>,
        purchases: List<PurchaseInvoice>,
        invoices: List<SaleInvoice>,
        inventoryLogs: List<InventoryMovementLog>
    ): String {
        val sb = StringBuilder()
        
        // XML Header
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<?mso-application progid=\"Excel.Sheet\"?>\n")
        sb.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
        sb.append(" xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
        sb.append(" xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
        sb.append(" xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
        sb.append(" xmlns:html=\"http://www.w3.org/TR/REC-html40\">\n")
        
        // Styling definitions
        sb.append(" <Styles>\n")
        sb.append("  <Style ss:ID=\"Default\" ss:Name=\"Normal\">\n")
        sb.append("   <Alignment ss:Vertical=\"Bottom\"/>\n")
        sb.append("   <Borders/>\n")
        sb.append("   <Font ss:FontName=\"Calibri\" x:Family=\"Swiss\" ss:Size=\"11\" ss:Color=\"#000000\"/>\n")
        sb.append("   <Interior/>\n")
        sb.append("   <NumberFormat/>\n")
        sb.append("   <Protection/>\n")
        sb.append("  </Style>\n")
        sb.append("  <Style ss:ID=\"HeaderStyle\">\n")
        sb.append("   <Font ss:FontName=\"Calibri\" x:Family=\"Swiss\" ss:Bold=\"1\" ss:Color=\"#FFFFFF\" ss:Size=\"12\"/>\n")
        sb.append("   <Interior ss:Color=\"#0F62FE\" ss:Pattern=\"Solid\"/>\n")
        sb.append("   <Alignment ss:Horizontal=\"Center\" ss:Vertical=\"Center\"/>\n")
        sb.append("  </Style>\n")
        sb.append("  <Style ss:ID=\"BoldText\">\n")
        sb.append("   <Font ss:FontName=\"Calibri\" x:Family=\"Swiss\" ss:Bold=\"1\" ss:Color=\"#000000\"/>\n")
        sb.append("  </Style>\n")
        sb.append(" </Styles>\n")

        // 1. Sheet: Users
        sb.append(" <Worksheet ss:Name=\"Users\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Username</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Passcode</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (u in users) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${u.first.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${u.second.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 2. Sheet: Products
        sb.append(" <Worksheet ss:Name=\"Products\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Product Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Category</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">HSN Code</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Selling Price</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Procurement Cost</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Stock Quantity</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Min Alert Threshold</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (p in products) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${p.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${p.name.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${p.category.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${p.hsnCode.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${p.unitPrice}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${p.unitCost}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${p.availableStock}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${p.lowStockThreshold}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 3. Sheet: Customers
        sb.append(" <Worksheet ss:Name=\"Customers\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Customer Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Category</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Phone</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Email</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Notes</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (c in customers) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${c.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${c.name.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${c.category.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${c.phone.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${c.email.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${c.notes.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 4. Sheet: Sales (Raw transactions log)
        sb.append(" <Worksheet ss:Name=\"SalesLogs\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Product Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Customer Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Quantity</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Total Price</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Timestamp</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Time Label</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Status</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (s in sales) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${s.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${s.productName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${s.customerName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${s.quantity}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${s.totalAmount}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${s.timestamp}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${s.timeLabel.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${s.status.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 5. Sheet: Vendors
        sb.append(" <Worksheet ss:Name=\"Vendors\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Vendor Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Company Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Contact Person</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Phone</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Email</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Address</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">GSTIN</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">PAN</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">State</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Notes</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (v in vendors) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${v.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.name.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.companyName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.contactPerson.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.phone.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.email.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.address.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.gstin.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.pan.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.state.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${v.notes.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 6. Sheet: Purchases
        sb.append(" <Worksheet ss:Name=\"Purchases\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Purchase No</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Purchase Date</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Vendor Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Company Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Total Amount</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Discount Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">CGST Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">SGST Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Payment Status</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Payment Method</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Timestamp</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Items JSON</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (buy in purchases) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.purchaseNo.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.purchaseDate.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.vendorName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.companyName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.totalAmount}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.discountSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.cgstSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.sgstSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.paymentStatus.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.paymentMethod.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${buy.timestamp}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${buy.itemsJson.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 7. Sheet: Invoices
        sb.append(" <Worksheet ss:Name=\"SaleInvoices\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Invoice No</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Invoice Type</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Invoice Date</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Customer Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Total Amount</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Discount Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">CGST Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">SGST Sum</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Payment Status</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Payment Method</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Timestamp</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Items JSON</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (inv in invoices) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.invoiceNo.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.invoiceType.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.invoiceDate.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.customerName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.totalAmount}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.discountSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.cgstSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.sgstSum}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.paymentStatus.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.paymentMethod.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${inv.timestamp}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${inv.itemsJson.escapeXml()}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        // 8. Sheet: Inventory Logs
        sb.append(" <Worksheet ss:Name=\"InventoryLogs\">\n")
        sb.append("  <Table>\n")
        sb.append("   <Row ss:Height=\"24\" ss:StyleID=\"HeaderStyle\">\n")
        sb.append("    <Cell><Data ss:Type=\"String\">ID</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Product Name</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">SKU</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">HSN Code</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Change Qty</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Action Type</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Reference No</Data></Cell>\n")
        sb.append("    <Cell><Data ss:Type=\"String\">Timestamp</Data></Cell>\n")
        sb.append("   </Row>\n")
        for (log in inventoryLogs) {
            sb.append("   <Row>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${log.id}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${log.productName.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${log.sku.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${log.hsnCode.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${log.changeQty}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${log.actionType.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"String\">${log.referenceNo.escapeXml()}</Data></Cell>\n")
            sb.append("    <Cell><Data ss:Type=\"Number\">${log.timestamp}</Data></Cell>\n")
            sb.append("   </Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")

        sb.append("</Workbook>")
        return sb.toString()
    }

    /**
     * Parse excel file format. Reads tables from the customized SpreadsheetML structure.
     */
    fun importExcelFromFile(xmlString: String): ExcelImportData {
        val users = mutableListOf<Pair<String, String>>()
        val products = mutableListOf<Product>()
        val customers = mutableListOf<Customer>()
        val sales = mutableListOf<SaleTransaction>()
        val vendors = mutableListOf<Vendor>()
        val purchases = mutableListOf<PurchaseInvoice>()
        val invoices = mutableListOf<SaleInvoice>()
        val logs = mutableListOf<InventoryMovementLog>()

        // Find matches of the sheets
        val worksheetRegex = """<Worksheet\s+ss:Name="([^"]+)">([\s\S]*?)</Worksheet>""".toRegex()
        val rowRegex = """<Row[^>]*>([\s\S]*?)</Row>""".toRegex()
        val cellRegex = """<Cell[^>]*>[\s\S]*?<Data[^>]*>([\s\S]*?)</Data>[\s\S]*?</Cell>""".toRegex()

        val sheetsMatches = worksheetRegex.findAll(xmlString)
        for (sheetMatch in sheetsMatches) {
            val sheetName = sheetMatch.groupValues[1]
            val sheetContent = sheetMatch.groupValues[2]

            val rows = rowRegex.findAll(sheetContent).map { it.groupValues[1] }.toList()
            if (rows.size <= 1) continue // Schema/Headers only

            // Skip index 0 (header row)
            val dataRows = rows.drop(1)

            for (rowContent in dataRows) {
                val cells = cellRegex.findAll(rowContent).map { it.groupValues[1].trim().unescapeXml() }.toList()
                if (cells.isEmpty()) continue

                try {
                    when (sheetName) {
                        "Users" -> {
                            if (cells.size >= 2) {
                                users.add(Pair(cells[0], cells[1]))
                            }
                        }
                        "Products" -> {
                            if (cells.size >= 8) {
                                products.add(
                                    Product(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        name = cells[1],
                                        category = cells[2],
                                        hsnCode = cells[3],
                                        unitPrice = cells[4].toDoubleOrNull() ?: 0.0,
                                        unitCost = cells[5].toDoubleOrNull() ?: 0.0,
                                        availableStock = cells[6].toDoubleOrNull()?.toInt() ?: 0,
                                        lowStockThreshold = cells[7].toDoubleOrNull()?.toInt() ?: 0
                                    )
                                )
                            }
                        }
                        "Customers" -> {
                            if (cells.size >= 6) {
                                customers.add(
                                    Customer(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        name = cells[1],
                                        category = cells[2],
                                        phone = cells[3],
                                        email = cells[4],
                                        notes = cells[5]
                                    )
                                )
                            }
                        }
                        "SalesLogs" -> {
                            if (cells.size >= 8) {
                                sales.add(
                                    SaleTransaction(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        productName = cells[1],
                                        customerName = cells[2],
                                        quantity = cells[3].toDoubleOrNull()?.toInt() ?: 0,
                                        totalAmount = cells[4].toDoubleOrNull() ?: 0.0,
                                        timestamp = cells[5].toLongOrNull() ?: System.currentTimeMillis(),
                                        timeLabel = cells[6],
                                        status = cells[7]
                                    )
                                )
                            }
                        }
                        "Vendors" -> {
                            if (cells.size >= 11) {
                                vendors.add(
                                    Vendor(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        name = cells[1],
                                        companyName = cells[2],
                                        contactPerson = cells[3],
                                        phone = cells[4],
                                        email = cells[5],
                                        address = cells[6],
                                        gstin = cells[7],
                                        pan = cells[8],
                                        state = cells[9],
                                        notes = cells[10]
                                    )
                                )
                            }
                        }
                        "Purchases" -> {
                            if (cells.size >= 13) {
                                purchases.add(
                                    PurchaseInvoice(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        purchaseNo = cells[1],
                                        purchaseDate = cells[2],
                                        vendorName = cells[3],
                                        companyName = cells[4],
                                        phone = "",
                                        email = "",
                                        address = "",
                                        gstin = "",
                                        pan = "",
                                        state = "",
                                        totalAmount = cells[5].toDoubleOrNull() ?: 0.0,
                                        discountSum = cells[6].toDoubleOrNull() ?: 0.0,
                                        cgstSum = cells[7].toDoubleOrNull() ?: 0.0,
                                        sgstSum = cells[8].toDoubleOrNull() ?: 0.0,
                                        igstSum = 0.0,
                                        paymentStatus = cells[9],
                                        paymentMethod = cells[10],
                                        dueAmount = 0.0,
                                        transportCharges = 0.0,
                                        otherCharges = 0.0,
                                        notes = "",
                                        itemsJson = cells[12],
                                        timestamp = cells[11].toLongOrNull() ?: System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                        "SaleInvoices" -> {
                            if (cells.size >= 13) {
                                invoices.add(
                                    SaleInvoice(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        invoiceNo = cells[1],
                                        invoiceType = cells[2],
                                        invoiceDate = cells[3],
                                        customerName = cells[4],
                                        phone = "",
                                        email = "",
                                        billingAddress = "",
                                        shippingAddress = "",
                                        gstin = "",
                                        totalAmount = cells[5].toDoubleOrNull() ?: 0.0,
                                        discountSum = cells[6].toDoubleOrNull() ?: 0.0,
                                        cgstSum = cells[7].toDoubleOrNull() ?: 0.0,
                                        sgstSum = cells[8].toDoubleOrNull() ?: 0.0,
                                        igstSum = 0.0,
                                        paymentStatus = cells[9],
                                        paymentMethod = cells[10],
                                        dueDate = "",
                                        notes = "",
                                        itemsJson = cells[12],
                                        timestamp = cells[11].toLongOrNull() ?: System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                        "InventoryLogs" -> {
                            if (cells.size >= 8) {
                                logs.add(
                                    InventoryMovementLog(
                                        id = cells[0].toDoubleOrNull()?.toInt() ?: 0,
                                        productName = cells[1],
                                        sku = cells[2],
                                        hsnCode = cells[3],
                                        changeQty = cells[4].toDoubleOrNull()?.toInt() ?: 0,
                                        actionType = cells[5],
                                        referenceNo = cells[6],
                                        timestamp = cells[7].toLongOrNull() ?: System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        return ExcelImportData(users, products, customers, sales, vendors, purchases, invoices, logs)
    }

    /**
     * Save the Excel String to a file in Cache (which is accessible via FileProvider).
     */
    fun writeExcelToCache(context: Context, content: String): File {
        val file = File(context.cacheDir, "retail_ledger_database.xls")
        FileWriter(file).use { writer ->
            writer.write(content)
        }
        return file
    }
}

data class ExcelImportData(
    val users: List<Pair<String, String>>,
    val products: List<Product>,
    val customers: List<Customer>,
    val sales: List<SaleTransaction>,
    val vendors: List<Vendor>,
    val purchases: List<PurchaseInvoice>,
    val invoices: List<SaleInvoice>,
    val inventoryLogs: List<InventoryMovementLog>
)
