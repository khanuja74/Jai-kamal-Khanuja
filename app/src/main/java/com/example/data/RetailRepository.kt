package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar

interface SyncCallback {
    fun onProductUpdated(product: Product)
    fun onProductDeleted(product: Product)
    fun onSaleUpdated(sale: SaleTransaction)
    fun onSaleDeleted(sale: SaleTransaction)
}

class RetailRepository(private val retailDao: RetailDao) {

    var syncCallback: SyncCallback? = null

    val allProducts: Flow<List<Product>> = retailDao.getAllProducts()
    val allCustomers: Flow<List<Customer>> = retailDao.getAllCustomers()
    val allSales: Flow<List<SaleTransaction>> = retailDao.getAllSales()
    val allVendors: Flow<List<Vendor>> = retailDao.getAllVendors()
    val allPurchases: Flow<List<PurchaseInvoice>> = retailDao.getAllPurchases()
    val allPurchaseOrders: Flow<List<PurchaseOrder>> = retailDao.getAllPurchaseOrders()
    val allSaleInvoices: Flow<List<SaleInvoice>> = retailDao.getAllSaleInvoices()
    val allInventoryLogs: Flow<List<InventoryMovementLog>> = retailDao.getAllInventoryLogs()
    val allExpenses: Flow<List<Expense>> = retailDao.getAllExpenses()
    val allPaymentsReceived: Flow<List<PaymentReceived>> = retailDao.getAllPaymentsReceived()
    val allCategories: Flow<List<Category>> = retailDao.getAllCategories()
    val allCustomerMessages: Flow<List<CustomerMessage>> = retailDao.getAllCustomerMessages()

    suspend fun getProductsDirect(): List<Product> = retailDao.getProductsDirect()
    suspend fun getCustomersDirect(): List<Customer> = retailDao.getCustomersDirect()
    suspend fun getSalesDirect(): List<SaleTransaction> = retailDao.getSalesDirect()
    suspend fun getVendorsDirect(): List<Vendor> = retailDao.getVendorsDirect()
    suspend fun getPurchasesDirect(): List<PurchaseInvoice> = retailDao.getPurchasesDirect()
    suspend fun getPurchaseOrdersDirect(): List<PurchaseOrder> = retailDao.getPurchaseOrdersDirect()
    suspend fun getSaleInvoicesDirect(): List<SaleInvoice> = retailDao.getSaleInvoicesDirect()
    suspend fun getInventoryLogsDirect(): List<InventoryMovementLog> = retailDao.getInventoryLogsDirect()
    suspend fun getCategoriesDirect(): List<Category> = retailDao.getCategoriesDirect()

    suspend fun insertCategory(category: Category): Long {
        return retailDao.insertCategory(category)
    }

    suspend fun updateCategory(category: Category) {
        retailDao.updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) {
        retailDao.deleteCategory(category)
    }

    suspend fun deleteCategoryById(id: Int) {
        retailDao.deleteCategoryById(id)
    }

    suspend fun getCategoryById(id: Int): Category? {
        return retailDao.getCategoryById(id)
    }

    suspend fun clearAllCategories() {
        retailDao.clearAllCategories()
    }

    suspend fun insertProduct(product: Product) {
        retailDao.insertProduct(product)
        syncCallback?.onProductUpdated(product)
    }

    suspend fun updateProduct(product: Product) {
        retailDao.updateProduct(product)
        syncCallback?.onProductUpdated(product)
    }

    suspend fun deleteProduct(product: Product) {
        retailDao.deleteProduct(product)
        syncCallback?.onProductDeleted(product)
    }

    suspend fun insertCustomer(customer: Customer) {
        retailDao.insertCustomer(customer)
    }

    suspend fun updateCustomer(customer: Customer) {
        retailDao.updateCustomer(customer)
    }

    suspend fun deleteCustomer(customer: Customer) {
        retailDao.deleteCustomer(customer)
    }

    suspend fun insertSale(sale: SaleTransaction) {
        retailDao.insertSale(sale)
        syncCallback?.onSaleUpdated(sale)
    }

    suspend fun updateSale(sale: SaleTransaction) {
        retailDao.updateSale(sale)
        syncCallback?.onSaleUpdated(sale)
    }

    suspend fun deleteSale(sale: SaleTransaction) {
        retailDao.deleteSale(sale)
        syncCallback?.onSaleDeleted(sale)
    }

    // --- Vendors CRUD ---
    suspend fun insertVendor(vendor: Vendor) {
        retailDao.insertVendor(vendor)
    }

    suspend fun updateVendor(vendor: Vendor) {
        retailDao.updateVendor(vendor)
    }

    suspend fun deleteVendor(vendor: Vendor) {
        retailDao.deleteVendor(vendor)
    }

    // --- Purchases CRUD ---
    suspend fun insertPurchase(purchase: PurchaseInvoice) {
        retailDao.insertPurchase(purchase)
    }

    suspend fun updatePurchase(purchase: PurchaseInvoice) {
        retailDao.updatePurchase(purchase)
    }

    suspend fun deletePurchase(purchase: PurchaseInvoice) {
        retailDao.deletePurchase(purchase)
    }

    // --- Purchase Orders CRUD ---
    suspend fun insertPurchaseOrder(purchaseOrder: PurchaseOrder) {
        retailDao.insertPurchaseOrder(purchaseOrder)
    }

    suspend fun updatePurchaseOrder(purchaseOrder: PurchaseOrder) {
        retailDao.updatePurchaseOrder(purchaseOrder)
    }

    suspend fun deletePurchaseOrder(purchaseOrder: PurchaseOrder) {
        retailDao.deletePurchaseOrder(purchaseOrder)
    }

    // --- Sale Invoices CRUD ---
    suspend fun insertSaleInvoice(invoice: SaleInvoice) {
        retailDao.insertSaleInvoice(invoice)
    }

    suspend fun executeCheckoutTransaction(
        invoice: SaleInvoice,
        items: List<SaleInvoiceItem>,
        salesToInsert: List<SaleTransaction>
    ) {
        retailDao.executeCheckoutTransaction(invoice, items, salesToInsert)
    }

    suspend fun updateSaleInvoice(invoice: SaleInvoice) {
        retailDao.updateSaleInvoice(invoice)
    }

    suspend fun deleteSaleInvoice(invoice: SaleInvoice) {
        retailDao.deleteSaleInvoice(invoice)
    }

    // --- Inventory Logs CRUD ---
    suspend fun insertInventoryLog(log: InventoryMovementLog) {
        retailDao.insertInventoryLog(log)
    }

    // --- Expenses ---
    suspend fun insertExpense(expense: Expense) {
        retailDao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        retailDao.deleteExpense(expense)
    }

    // --- Payments Received ---
    suspend fun insertPaymentReceived(payment: PaymentReceived) {
        retailDao.insertPaymentReceived(payment)
    }

    suspend fun deletePaymentReceived(payment: PaymentReceived) {
        retailDao.deletePaymentReceived(payment)
    }

    suspend fun clearAllData() {
        retailDao.clearProducts()
        retailDao.clearCustomers()
        retailDao.clearAllSales()
        retailDao.clearAllVendors()
        retailDao.clearAllPurchases()
        retailDao.clearAllPurchaseOrders()
        retailDao.clearAllSaleInvoices()
        retailDao.clearAllInventoryLogs()
        retailDao.clearAllExpenses()
        retailDao.clearAllPaymentsReceived()
        retailDao.clearAllCategories()
        retailDao.clearAllCustomerMessages()
    }

    suspend fun prepopulateIfEmpty() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        // Prepopulate massive global category templates first to ensure products can reference them!
        val currentCategories = retailDao.getCategoriesDirect()
        val catIdMap = mutableMapOf<String, Int>()
        
        if (currentCategories.isEmpty()) {
            val templates = listOf(
                Pair("Electronics", "85"), Pair("Electrical", "8504"), Pair("Wires & Cables", "8544"),
                Pair("Switches & Sockets", "8536"), Pair("LED Lights", "9405"), Pair("Panels & MCBs", "8537"),
                Pair("Industrial Electricals", "8501"), Pair("Home Appliances", "8516"), Pair("Mobiles & Accessories", "8517"),
                Pair("Computers & Networking", "8471"), Pair("Fashion", "61"), Pair("Grocery", "21"),
                Pair("Furniture", "9403"), Pair("Hardware", "8302"), Pair("Plumbing", "8481"),
                Pair("Building Materials", "2523"), Pair("Automobile Parts", "8708"), Pair("Machinery", "84"),
                Pair("Medical Products", "3004"), Pair("Cosmetics", "3304"), Pair("Jewelry", "7113"),
                Pair("Agriculture", "31"), Pair("Restaurant Supplies", "7323"), Pair("Packaging", "4819"),
                Pair("Stationery", "4820"), Pair("Sports Goods", "9506"), Pair("Toys", "9503"),
                Pair("Software", "8523"), Pair("Digital Products", "85239"), Pair("Services", "99"),
                Pair("Solar Products", "8541"), Pair("CCTV & Security", "8525"), Pair("Smart Home Devices", "85371"),
                Pair("Industrial Tools", "8207"), Pair("Warehouse Supplies", "3923"), Pair("Logistics Products", "8609"),
                Pair("Chemicals", "28"), Pair("Textiles", "50"), Pair("Fabrics", "52"),
                Pair("Raw Materials", "72"), Pair("Wholesale Goods", "00"), Pair("Retail Goods", "001"),
                Pair("Import/Export Goods", "002"), Pair("Safety Equipment", "9020"), Pair("Fire Safety Products", "8424"),
                Pair("Water Purification Products", "8421"), Pair("POS & Barcode Products", "8470")
            )
            val categoriesToInsert = templates.mapIndexed { index, (name, hsn) ->
                Category(
                    name = name,
                    parentId = null,
                    hsnSacCode = hsn,
                    gstVatPercentage = if (name == "Services") 18.0 else if (name == "Grocery") 5.0 else 18.0,
                    tagsJson = "[\"${name.lowercase()}\", \"category_${index}\"]",
                    prefixSku = name.take(3).uppercase(),
                    isFavorite = index < 5,
                    isGlobalTemplate = true,
                    industryType = name,
                    unitType = if (name == "Wires & Cables") "MTR" else "PCS",
                    brandMappingJson = "[\"Generic\"]",
                    vendorMappingJson = "[]",
                    warehouseMappingJson = "[\"Main Warehouse\"]"
                )
            }
            val insertedIds = retailDao.insertCategories(categoriesToInsert)
            templates.forEachIndexed { index, (name, _) ->
                catIdMap[name.uppercase()] = insertedIds[index].toInt()
            }
        } else {
            currentCategories.forEach {
                catIdMap[it.name.uppercase()] = it.id
            }
        }

        val currentProducts = retailDao.getProductsDirect()
        val currentCustomers = retailDao.getCustomersDirect()
        val currentSales = retailDao.getSalesDirect()

        if (currentProducts.isEmpty()) {
            val initialProducts = listOf(
                Product(
                    name = "Industrial Power Cable",
                    category = "Wires & Cables",
                    hsnCode = "8544 4920",
                    unitPrice = 14250.00,
                    unitCost = 9000.00,
                    availableStock = 12,
                    lowStockThreshold = 15,
                    sku = "WIR-CABLE-1",
                    barcode = "890123456001",
                    unitType = "MTR",
                    brand = "Finolex",
                    warehouse = "Main Warehouse",
                    categoryId = catIdMap["WIRES & CABLES"]
                ),
                Product(
                    name = "Precision Optical Mouse",
                    category = "Computers & Networking",
                    hsnCode = "8471 6060",
                    unitPrice = 1499.00,
                    unitCost = 750.00,
                    availableStock = 482,
                    lowStockThreshold = 10,
                    sku = "COM-MOUSE-2",
                    barcode = "890123456002",
                    unitType = "PCS",
                    brand = "Logitech",
                    warehouse = "Main Warehouse",
                    categoryId = catIdMap["COMPUTERS & NETWORKING"]
                ),
                Product(
                    name = "Smart LED Bulb E27",
                    category = "LED Lights",
                    hsnCode = "9405 4000",
                    unitPrice = 450.00,
                    unitCost = 250.00,
                    availableStock = 1240,
                    lowStockThreshold = 50,
                    sku = "LED-BULB-3",
                    barcode = "890123456003",
                    unitType = "PCS",
                    brand = "Philips",
                    warehouse = "Main Warehouse",
                    categoryId = catIdMap["LED LIGHTS"]
                ),
                Product(
                    name = "Ergonomic Desk Chair",
                    category = "Furniture",
                    hsnCode = "9403 3000",
                    unitPrice = 12500.00,
                    unitCost = 7500.00,
                    availableStock = 5,
                    lowStockThreshold = 10,
                    sku = "FUR-CHAIR-4",
                    barcode = "890123456004",
                    unitType = "PCS",
                    brand = "Featherlite",
                    warehouse = "Main Warehouse",
                    categoryId = catIdMap["FURNITURE"]
                ),
                Product(
                    name = "Compact Drill Set",
                    category = "Industrial Tools",
                    hsnCode = "8467 2100",
                    unitPrice = 4500.00,
                    unitCost = 2500.00,
                    availableStock = 24,
                    lowStockThreshold = 5,
                    sku = "IND-DRILL-5",
                    barcode = "890123456005",
                    unitType = "PCS",
                    brand = "Bosch",
                    warehouse = "Secondary Warehouse",
                    categoryId = catIdMap["INDUSTRIAL TOOLS"]
                )
            )
            retailDao.insertProducts(initialProducts)
        }

        if (currentCustomers.isEmpty()) {
            val initialCustomers = listOf(
                Customer(
                    name = "Jane Doe",
                    category = "Premium",
                    phone = "+1 (555) 123-4567",
                    email = "jane.doe@email.com",
                    notes = "Prefers eco-friendly packaging and morning deliveries."
                ),
                Customer(
                    name = "Arthur Shelby",
                    category = "Wholesale",
                    phone = "+1 (555) 987-6543",
                    email = "arthur.s@peaky.biz",
                    notes = "Bulk order discount applied (10%). Contact for re-orders every 1st."
                ),
                Customer(
                    name = "Mia Wong",
                    category = "Low Stock Alert",
                    phone = "+1 (555) 444-2222",
                    email = "mia.w@techpulse.io",
                    notes = "Requested catalog for the new autumn electronics lineup."
                )
            )
            retailDao.insertCustomers(initialCustomers)
        }

        if (currentSales.isEmpty()) {
            // Setup calendar relative timestamps
            val baseTime = System.currentTimeMillis()
            val initialSales = listOf(
                SaleTransaction(
                    productName = "MacBook Pro M3",
                    customerName = "Modern Retail Corp",
                    quantity = 1,
                    totalAmount = 120000.00,
                    timestamp = baseTime - 1000 * 60 * 15, // 15 mins ago
                    timeLabel = "02:22 PM",
                    status = "PAID"
                ),
                SaleTransaction(
                    productName = "Logitech Mouse",
                    customerName = "Walk-in Customer",
                    quantity = 1,
                    totalAmount = 4500.00,
                    timestamp = baseTime - 1000 * 60 * 60, // 1 hour ago
                    timeLabel = "01:45 PM",
                    status = "PAID"
                ),
                SaleTransaction(
                    productName = "iPhone 15 Pro",
                    customerName = "John Doe",
                    quantity = 1,
                    totalAmount = 135000.00,
                    timestamp = baseTime - 1000 * 60 * 180, // 3 hours ago
                    timeLabel = "11:10 AM",
                    status = "PAID"
                ),
                SaleTransaction(
                    productName = "AirPods Pro",
                    customerName = "Walk-in Customer",
                    quantity = 1,
                    totalAmount = 19900.00,
                    timestamp = baseTime - 1000 * 60 * 300, // 5 hours ago
                    timeLabel = "09:30 AM",
                    status = "PAID"
                ),
                SaleTransaction(
                    productName = "MacBook Pro M3",
                    customerName = "Sarah Smith",
                    quantity = 1,
                    totalAmount = 120000.00,
                    timestamp = baseTime - 1000 * 60 * 60 * 24, // Yesterday
                    timeLabel = "Yesterday",
                    status = "REFUNDED"
                )
            )
            retailDao.insertSales(initialSales)
        }

        // Prepopulate Vendors
        val currentVendors = retailDao.getVendorsDirect()
        if (currentVendors.isEmpty()) {
            val initialVendors = listOf(
                Vendor(
                    name = "Alpha Electro Corp",
                    companyName = "Alpha Electro Corp Pvt Ltd",
                    contactPerson = "Rajesh Kumar",
                    phone = "+91 98765 43210",
                    email = "contact@alphaelectro.in",
                    address = "Plot No. 42, Okhla Industrial Area, Phase-III, New Delhi",
                    gstin = "07AAAAA1111A1Z1",
                    pan = "AAAAA1111A",
                    state = "Delhi",
                    notes = "Preferred supplier for heavy cables and switchgear."
                ),
                Vendor(
                    name = "Lumina Bulk Wholesalers",
                    companyName = "Lumina Lighting Group",
                    contactPerson = "Anjali Sharma",
                    phone = "+91 87654 32109",
                    email = "sales@luminalighting.co.in",
                    address = "12/A, Industrial Suburb, Yeshwanthpur, Bengaluru, Karnataka",
                    gstin = "29BBBBB2222B2Z2",
                    pan = "BBBBB2222B",
                    state = "Karnataka",
                    notes = "Distributor for smart LEDs and high-efficiency panels."
                ),
                Vendor(
                    name = "Apex Tech Distributors",
                    companyName = "Apex Tech Solutions Ltd",
                    contactPerson = "David Miller",
                    phone = "+91 76543 21098",
                    email = "wholesale@apextech.com",
                    address = "B-88, Sector 63, Noida, Uttar Pradesh",
                    gstin = "09CCCCC3333C3Z3",
                    pan = "CCCCC3333C",
                    state = "Uttar Pradesh",
                    notes = "Regular supplier for advanced computing peripherals and tools."
                )
            )
            retailDao.insertVendors(initialVendors)
        }
    }

    suspend fun getCustomerMessagesDirect(): List<CustomerMessage> = retailDao.getCustomerMessagesDirect()

    suspend fun insertCustomerMessage(message: CustomerMessage) {
        retailDao.insertCustomerMessage(message)
    }

    suspend fun updateCustomerMessage(message: CustomerMessage) {
        retailDao.updateCustomerMessage(message)
    }

    suspend fun deleteCustomerMessage(message: CustomerMessage) {
        retailDao.deleteCustomerMessage(message)
    }

    suspend fun clearAllCustomerMessages() {
        retailDao.clearAllCustomerMessages()
    }
}
