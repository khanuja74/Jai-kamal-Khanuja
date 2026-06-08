package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val hsnCode: String,
    val unitPrice: Double,
    val unitCost: Double, // Cost to store/procure
    val availableStock: Int,
    val lowStockThreshold: Int,
    val sku: String = "",
    val barcode: String = "",
    val unitType: String = "PCS",
    val brand: String = "",
    val vendorId: Int? = null,
    val warehouse: String = "Main Warehouse",
    val categoryId: Int? = null
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // e.g. "Premium", "Wholesale", "Regular"
    val phone: String,
    val email: String,
    val notes: String,
    val gstin: String = "",
    val address: String = "",
    val state: String = ""
)

@Entity(tableName = "sales")
data class SaleTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productName: String,
    val customerName: String,
    val quantity: Int,
    val totalAmount: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val timeLabel: String, // e.g. "14:22 PM", "Yesterday"
    val status: String, // "PAID", "REFUNDED"
    val invoiceNo: String? = null,
    val batchId: String? = null,
    val paymentStatus: String? = null, // "Paid", "Due", "Partial Payment"
    val dateString: String? = null, // e.g. "2026-05-31" Custom sale date
    val unitPrice: Double? = null,
    val gstPercentage: Double? = null,
    val paidAmount: Double? = null,
    val dueAmount: Double? = null,
    val dueDate: String? = null
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val parentId: Int? = null, // Supports parent/subcategories hierarchy!
    val hsnSacCode: String = "",
    val gstVatPercentage: Double = 18.0, // Default VAT/GST percentage mapped
    val tagsJson: String = "[]", // Serialized list of custom tags/aliases/keywords
    val prefixSku: String = "", // Prefix for SKU generation
    val isFavorite: Boolean = false,
    val isGlobalTemplate: Boolean = false, // Flag to differentiate massive global template categories
    val industryType: String = "General", // Industry classification
    val unitType: String = "PCS", // Unit type mapping (e.g., PCS, BOX, MTR)
    val brandMappingJson: String = "[]", // Associated brand lists
    val vendorMappingJson: String = "[]", // Serialized associated Vendor ID lists
    val warehouseMappingJson: String = "[]" // Serialized associated warehouses
)

@Entity(tableName = "customer_messages")
data class CustomerMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String,
    val messageType: String, // "IMMEDIATE" or "15_DAY_REMINDER"
    val subject: String,
    val content: String,
    val status: String, // "SENT" or "SCHEDULED"
    val scheduledTime: Long, // timestamp of delivery
    val sentTime: Long? = null, // timestamp when actually recorded/dispatched
    val associatedRefNo: String // reference to sale/invoice code
)
