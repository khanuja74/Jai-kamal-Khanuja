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

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    // --- Customers ---
    @Query("SELECT * FROM customers ORDER BY id DESC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    // --- Sales Transactions (Legacy) ---
    @Query("SELECT * FROM sales ORDER BY timestamp DESC, id DESC")
    fun getAllSales(): Flow<List<SaleTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleTransaction)

    @Update
    suspend fun updateSale(sale: SaleTransaction)

    @Delete
    suspend fun deleteSale(sale: SaleTransaction)

    // --- Vendors ---
    @Query("SELECT * FROM vendors ORDER BY id DESC")
    fun getAllVendors(): Flow<List<Vendor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVendor(vendor: Vendor)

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

    // --- Sale Invoices ---
    @Query("SELECT * FROM sale_invoices ORDER BY timestamp DESC, id DESC")
    fun getAllSaleInvoices(): Flow<List<SaleInvoice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleInvoice(invoice: SaleInvoice)

    @Update
    suspend fun updateSaleInvoice(invoice: SaleInvoice)

    @Delete
    suspend fun deleteSaleInvoice(invoice: SaleInvoice)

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
}
