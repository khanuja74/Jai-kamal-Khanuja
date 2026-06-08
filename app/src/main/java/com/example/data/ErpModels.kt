package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vendors")
data class Vendor(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val companyName: String,
    val contactPerson: String,
    val phone: String,
    val email: String,
    val address: String,
    val gstin: String,
    val pan: String,
    val state: String,
    val notes: String = ""
)

@Entity(tableName = "purchase_orders")
data class PurchaseOrder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderNo: String,
    val orderDate: String,
    val vendorName: String,
    val companyName: String,
    val phone: String,
    val email: String,
    val address: String,
    val gstin: String,
    val pan: String,
    val state: String,
    val totalAmount: Double,
    val discountSum: Double,
    val cgstSum: Double,
    val sgstSum: Double,
    val igstSum: Double,
    val orderStatus: String, // "DRAFT", "PENDING", "FULFILLED", "CANCELLED"
    val dueAmount: Double,
    val transportCharges: Double,
    val otherCharges: Double,
    val notes: String,
    val itemsJson: String, // Serialized list of PurchaseInvoiceItem
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchases")
data class PurchaseInvoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val purchaseNo: String,
    val purchaseDate: String,
    val vendorName: String,
    val companyName: String,
    val phone: String,
    val email: String,
    val address: String,
    val gstin: String,
    val pan: String,
    val state: String,
    val totalAmount: Double,
    val discountSum: Double,
    val cgstSum: Double,
    val sgstSum: Double,
    val igstSum: Double,
    val paymentStatus: String, // "PAID", "DUE", "PARTIAL"
    val paymentMethod: String, // "CASH", "UPI", "BANK_TRANSFER", "CARD"
    val dueAmount: Double,
    val transportCharges: Double,
    val otherCharges: Double,
    val notes: String,
    val itemsJson: String, // Serialized list of PurchaseInvoiceItem
    val timestamp: Long = System.currentTimeMillis()
)

data class PurchaseInvoiceItem(
    val id: Int = 0,
    val productName: String,
    val category: String,
    val brand: String,
    val batchNumber: String,
    val hsnCode: String,
    val quantity: Int,
    val unit: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val mrp: Double,
    val discount: Double,
    val taxPercentage: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double
)

@Entity(tableName = "sale_invoices")
data class SaleInvoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNo: String,
    val invoiceType: String, // "Tax Invoice", "GST Invoice", "Estimate", "Credit Note", "Debit Note"
    val invoiceDate: String,
    val customerName: String,
    val phone: String,
    val email: String,
    val billingAddress: String,
    val shippingAddress: String,
    val gstin: String,
    val totalAmount: Double,
    val discountSum: Double,
    val cgstSum: Double,
    val sgstSum: Double,
    val igstSum: Double,
    val paymentStatus: String, // "PAID", "DUE", "PARTIAL"
    val paymentMethod: String, // "CASH", "UPI", "BANK_TRANSFER", "CARD"
    val dueDate: String,
    val notes: String,
    val itemsJson: String, // Serialized list of SaleInvoiceItem
    val timestamp: Long = System.currentTimeMillis()
)

data class SaleInvoiceItem(
    val srNo: Int,
    val productName: String,
    val productCode: String,
    val hsnCode: String,
    val quantity: Int,
    val unit: String,
    val rate: Double,
    val discount: Double,
    val taxPercentage: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double
)

@Entity(tableName = "inventory_logs")
data class InventoryMovementLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productName: String,
    val sku: String,
    val hsnCode: String,
    val changeQty: Int, // Positive for replenishment, negative for reduction
    val actionType: String, // "SALE", "PURCHASE", "RETURN", "INITIAL"
    val referenceNo: String, // invoice or bill number
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val description: String,
    val amount: Double,
    val category: String, // e.g., "Rent", "Utility", "Salary", "Transport", "Marketing", "Other"
    val date: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments_received")
data class PaymentReceived(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNo: String, // "Direct Payment" or invoice index reference
    val customerName: String,
    val amount: Double,
    val paymentMethod: String,
    val date: String,
    val timestamp: Long = System.currentTimeMillis()
)
