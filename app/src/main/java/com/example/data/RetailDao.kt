package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RetailDao {
    // --- Products ---
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    // --- Customers ---
    @Query("SELECT * FROM customers ORDER BY id DESC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<Customer>)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    // --- Sales Transactions (Legacy) ---
    @Query("SELECT * FROM sales ORDER BY timestamp DESC, id DESC")
    fun getAllSales(): Flow<List<SaleTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleTransaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(sales: List<SaleTransaction>)

    @Update
    suspend fun updateSale(sale: SaleTransaction)

    @Delete
    suspend fun deleteSale(sale: SaleTransaction)

    // --- Vendors ---
    @Query("SELECT * FROM vendors ORDER BY id DESC")
    fun getAllVendors(): Flow<List<Vendor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVendor(vendor: Vendor)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVendors(vendors: List<Vendor>)

    @Update
    suspend fun updateVendor(vendor: Vendor)

    @Delete
    suspend fun deleteVendor(vendor: Vendor)

    // --- Purchase Invoices ---
    @Query("SELECT * FROM purchases ORDER BY timestamp DESC, id DESC")
    fun getAllPurchases(): Flow<List<PurchaseInvoice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseInvoice)

    @Update
    suspend fun updatePurchase(purchase: PurchaseInvoice)

    @Delete
    suspend fun deletePurchase(purchase: PurchaseInvoice)

    // --- Purchase Orders ---
    @Query("SELECT * FROM purchase_orders ORDER BY timestamp DESC, id DESC")
    fun getAllPurchaseOrders(): Flow<List<PurchaseOrder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseOrder(purchaseOrder: PurchaseOrder)

    @Update
    suspend fun updatePurchaseOrder(purchaseOrder: PurchaseOrder)

    @Delete
    suspend fun deletePurchaseOrder(purchaseOrder: PurchaseOrder)

    // --- Sale Invoices ---
    @Query("SELECT * FROM sale_invoices ORDER BY timestamp DESC, id DESC")
    fun getAllSaleInvoices(): Flow<List<SaleInvoice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleInvoice(invoice: SaleInvoice)

    @Update
    suspend fun updateSaleInvoice(invoice: SaleInvoice)

    @Delete
    suspend fun deleteSaleInvoice(invoice: SaleInvoice)

    @Transaction
    suspend fun executeCheckoutTransaction(
        invoice: SaleInvoice,
        items: List<SaleInvoiceItem>,
        salesToInsert: List<SaleTransaction>
    ) {
        // 1. Create Invoice: Insert the sale invoice record into the 'sale_invoices' table
        insertSaleInvoice(invoice)

        // 2. Create Sale Logs: Insert Sale Transactions for dashboard and stats visualization
        for (saleTx in salesToInsert) {
            insertSale(saleTx)
        }

        // 3. Loop through each item in the sale to deduct stocks and check reorder levels
        val productsList = getProductsDirect()
        val vendorsList = getVendorsDirect()
        val existingPurchases = getPurchasesDirect()

        for (item in items) {
            val product = productsList.find { it.name.equals(item.productName, ignoreCase = true) }
            if (product != null) {
                // Deduct stock securing safety bounds
                val updatedStock = (product.availableStock - item.quantity).coerceAtLeast(0)
                val updatedProduct = product.copy(availableStock = updatedStock)
                updateProduct(updatedProduct)

                // Log into inventory movement logs table for history/audit trailing
                insertInventoryLog(
                    InventoryMovementLog(
                        productName = item.productName,
                        sku = if (product.sku.isBlank()) "PROD-${product.id}" else product.sku,
                        hsnCode = item.hsnCode,
                        changeQty = -item.quantity,
                        actionType = "SALE",
                        referenceNo = invoice.invoiceNo
                    )
                )

                // Check Low Stock threshold trigger
                if (updatedStock <= product.lowStockThreshold) {
                    val skuToCheck = if (product.sku.isBlank()) "PROD-${product.id}" else product.sku
                    
                    // Check if a pending draft purchase order already exists
                    val hasPendingPO = existingPurchases.any { po ->
                        val statusIsPending = po.paymentStatus.equals("DRAFT", ignoreCase = true) || 
                                             po.paymentStatus.equals("PENDING", ignoreCase = true)
                        val matchesSku = po.purchaseNo.contains(skuToCheck, ignoreCase = true) ||
                                         po.notes.contains(skuToCheck, ignoreCase = true) ||
                                         po.itemsJson.contains(skuToCheck, ignoreCase = true) ||
                                         po.itemsJson.contains(product.name, ignoreCase = true)
                        statusIsPending && matchesSku
                    }

                    if (!hasPendingPO) {
                        // Fetch proper supplier matching preferred default vendor ID or default fallback
                        val preferredSupplier = if (product.vendorId != null) {
                            vendorsList.find { it.id == product.vendorId }
                        } else null
                        val supplier = preferredSupplier ?: vendorsList.firstOrNull()
                        val reorderQty = maxOf(20, product.lowStockThreshold * 2)
                        val totalCost = product.unitCost * reorderQty
                        val orderNo = "DRAFT-PO-${skuToCheck}-${System.currentTimeMillis() % 1000}"

                        // Create the draft invoice po auto-linkage record
                        val draftPo = PurchaseInvoice(
                            purchaseNo = orderNo,
                            purchaseDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
                            vendorName = supplier?.name ?: "Alpha Electro Corp",
                            companyName = supplier?.companyName ?: "Alpha Electro Corp Pvt Ltd",
                            phone = supplier?.phone ?: "+91 98765 43210",
                            email = supplier?.email ?: "contact@alphaelectro.in",
                            address = supplier?.address ?: "Okhla, New Delhi",
                            gstin = supplier?.gstin ?: "07AAAAA1111A1Z1",
                            pan = supplier?.pan ?: "AAAAA1111A",
                            state = supplier?.state ?: "Delhi",
                            totalAmount = totalCost,
                            discountSum = 0.0,
                            cgstSum = 0.0,
                            sgstSum = 0.0,
                            igstSum = 0.0,
                            paymentStatus = "DRAFT",
                            paymentMethod = "BANK_TRANSFER",
                            dueAmount = totalCost,
                            transportCharges = 0.0,
                            otherCharges = 0.0,
                            notes = "Automatically generated via Transactional Inventory Engine. Item SKU: $skuToCheck.",
                            itemsJson = """[{"productName":"${product.name}","category":"${product.category}","brand":"${product.brand}","batchNumber":"NEW-BATCH","hsnCode":"${product.hsnCode}","quantity":$reorderQty,"unit":"${product.unitType}","purchasePrice":${product.unitCost},"sellingPrice":${product.unitPrice},"mrp":${product.unitPrice},"discount":0.0,"taxPercentage":18.0,"cgstAmount":0.0,"sgstAmount":0.0,"igstAmount":0.0,"totalAmount":$totalCost}]"""
                        )
                        insertPurchase(draftPo)
                    }
                }
            }
        }
    }

    // --- Inventory Logs ---
    @Query("SELECT * FROM inventory_logs ORDER BY timestamp DESC, id DESC")
    fun getAllInventoryLogs(): Flow<List<InventoryMovementLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryLog(log: InventoryMovementLog)

    // --- Table Clearing Queries for Factory Reset ---
    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM sales")
    suspend fun clearAllSales()

    @Query("DELETE FROM vendors")
    suspend fun clearAllVendors()

    @Query("DELETE FROM purchases")
    suspend fun clearAllPurchases()

    @Query("DELETE FROM purchase_orders")
    suspend fun clearAllPurchaseOrders()

    @Query("DELETE FROM sale_invoices")
    suspend fun clearAllSaleInvoices()

    @Query("DELETE FROM inventory_logs")
    suspend fun clearAllInventoryLogs()

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC, id DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    // --- Payments Received ---
    @Query("SELECT * FROM payments_received ORDER BY timestamp DESC, id DESC")
    fun getAllPaymentsReceived(): Flow<List<PaymentReceived>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentReceived(payment: PaymentReceived)

    @Delete
    suspend fun deletePaymentReceived(payment: PaymentReceived)

    @Query("DELETE FROM payments_received")
    suspend fun clearAllPaymentsReceived()

    // --- Categories ---
    @Query("SELECT * FROM categories ORDER BY isFavorite DESC, name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>): List<Long>

    @Update
    suspend fun updateCategory(category: Category)

    @Delete
    suspend fun deleteCategory(category: Category)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Int)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Int): Category?

    @Query("DELETE FROM categories")
    suspend fun clearAllCategories()

    // --- Direct Suspend Queries for Sync & Prep ----
    @Query("SELECT * FROM products")
    suspend fun getProductsDirect(): List<Product>

    @Query("SELECT * FROM customers")
    suspend fun getCustomersDirect(): List<Customer>

    @Query("SELECT * FROM sales")
    suspend fun getSalesDirect(): List<SaleTransaction>

    @Query("SELECT * FROM vendors")
    suspend fun getVendorsDirect(): List<Vendor>

    @Query("SELECT * FROM purchases")
    suspend fun getPurchasesDirect(): List<PurchaseInvoice>

    @Query("SELECT * FROM purchase_orders")
    suspend fun getPurchaseOrdersDirect(): List<PurchaseOrder>

    @Query("SELECT * FROM sale_invoices")
    suspend fun getSaleInvoicesDirect(): List<SaleInvoice>

    @Query("SELECT * FROM inventory_logs")
    suspend fun getInventoryLogsDirect(): List<InventoryMovementLog>

    @Query("SELECT * FROM categories")
    suspend fun getCategoriesDirect(): List<Category>

    // --- Customer Messages ---
    @Query("SELECT * FROM customer_messages ORDER BY scheduledTime DESC, id DESC")
    fun getAllCustomerMessages(): Flow<List<CustomerMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomerMessage(message: CustomerMessage)

    @Update
    suspend fun updateCustomerMessage(message: CustomerMessage)

    @Delete
    suspend fun deleteCustomerMessage(message: CustomerMessage)

    @Query("DELETE FROM customer_messages")
    suspend fun clearAllCustomerMessages()

    @Query("SELECT * FROM customer_messages")
    suspend fun getCustomerMessagesDirect(): List<CustomerMessage>
}
