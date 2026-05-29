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
    val status: String // "PAID", "REFUNDED"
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
