package com.example.data

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirestoreSyncManager(
    private val context: Context,
    private val repository: RetailRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val prefs: SharedPreferences = context.getSharedPreferences("FirebaseSyncPrefs", Context.MODE_PRIVATE)

    private var firestore: FirebaseFirestore? = null
    private var productListener: ListenerRegistration? = null
    private var saleListener: ListenerRegistration? = null

    private val _syncStatus = MutableStateFlow(SyncStatus.DISCONNECTED)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    private val _syncLogs = MutableStateFlow<List<String>>(emptyList())
    val syncLogs: StateFlow<List<String>> = _syncLogs.asStateFlow()

    enum class SyncStatus {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        ERROR
    }

    init {
        // Attempt auto-connection if enabled
        if (isSyncEnabled()) {
            connect()
        }
    }

    private fun addLog(message: String) {
        val current = _syncLogs.value.toMutableList()
        current.add(0, "[${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}] $message")
        _syncLogs.value = current.take(50) // Keep last 50 logs
        Log.d("FirestoreSyncManager", message)
    }

    fun isSyncEnabled(): Boolean = prefs.getBoolean("sync_enabled", false)

    fun setSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sync_enabled", enabled).apply()
        if (enabled) {
            connect()
        } else {
            disconnect()
        }
    }

    fun getConnectionDetails(): FirebaseConnectionDetails {
        return FirebaseConnectionDetails(
            projectId = prefs.getString("project_id", "") ?: "",
            apiKey = prefs.getString("api_key", "") ?: "",
            appId = prefs.getString("app_id", "") ?: "",
            useDemoDb = prefs.getBoolean("use_demo_db", true)
        )
    }

    fun saveConnectionDetails(details: FirebaseConnectionDetails) {
        prefs.edit()
            .putString("project_id", details.projectId)
            .putString("api_key", details.apiKey)
            .putString("app_id", details.appId)
            .putBoolean("use_demo_db", details.useDemoDb)
            .apply()
        
        if (isSyncEnabled()) {
            disconnect()
            connect()
        }
    }

    @Synchronized
    fun connect() {
        if (!isSyncEnabled()) {
            _syncStatus.value = SyncStatus.DISCONNECTED
            addLog("Sync disabled. Aborting cloud connection.")
            return
        }
        val details = getConnectionDetails()
        _syncStatus.value = SyncStatus.CONNECTING
        addLog("Attempting connection to Firestore...")

        scope.launch {
            try {
                val app = if (details.useDemoDb) {
                    addLog("Using Sandbox/Demo mode credentials")
                    // Default public credentials for instant trial
                    val demoOptions = FirebaseOptions.Builder()
                        .setProjectId("invense-demo-sync")
                        .setApiKey("AIzaSyDemoKeyPleaseReplaceWithYoursActiveLedger")
                        .setApplicationId("1:123456789:android:f1e2d3c4b5a67890")
                        .build()
                    
                    val existingApps = FirebaseApp.getApps(context)
                    val demoApp = existingApps.find { it.name == "FirebaseSyncDemoApp" }
                    demoApp ?: FirebaseApp.initializeApp(context, demoOptions, "FirebaseSyncDemoApp")
                } else {
                    if (details.projectId.isBlank() || details.apiKey.isBlank() || details.appId.isBlank()) {
                        throw IllegalArgumentException("Production credentials cannot be blank")
                    }
                    val prodOptions = FirebaseOptions.Builder()
                        .setProjectId(details.projectId)
                        .setApiKey(details.apiKey)
                        .setApplicationId(details.appId)
                        .build()
                    
                    val existingApps = FirebaseApp.getApps(context)
                    val prodApp = existingApps.find { it.name == "FirebaseSyncProdApp" }
                    prodApp ?: FirebaseApp.initializeApp(context, prodOptions, "FirebaseSyncProdApp")
                }

                val db = FirebaseFirestore.getInstance(app)
                firestore = db
                _syncStatus.value = SyncStatus.CONNECTED
                addLog("Connected to Firestore collection!")
                
                // Start real-time snapshot listeners
                startListeners()
            } catch (e: Exception) {
                _syncStatus.value = SyncStatus.ERROR
                addLog("Connection failed: ${e.message}")
            }
        }
    }

    @Synchronized
    fun disconnect() {
        productListener?.remove()
        productListener = null
        saleListener?.remove()
        saleListener = null
        firestore = null
        _syncStatus.value = SyncStatus.DISCONNECTED
        addLog("Disconnected from real-time sync.")
    }

    private fun startListeners() {
        val db = firestore ?: return
        addLog("Initializing real-time listeners for 'products' and 'sales'")

        // 1. PRODUCTS Listener
        productListener = db.collection("products")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    addLog("Products sync error: ${e.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch {
                        _isSyncing.value = true
                        var updatedCount = 0
                        val localProducts = repository.getProductsDirect()
                        for (doc in snapshot.documents) {
                            try {
                                val prod = parseProductFromSnapshot(doc) ?: continue
                                val match = localProducts.find { it.id == prod.id }
                                if (match == null || match != prod) {
                                    repository.insertProduct(prod)
                                    updatedCount++
                                }
                            } catch (e: Exception) {
                                Log.e("FirestoreSyncManager", "Error parsing snapshot product: ${e.message}")
                            }
                        }
                        if (updatedCount > 0) {
                            addLog("Synced $updatedCount products from Firestore to Local Storage")
                            _lastSyncTime.value = System.currentTimeMillis()
                        }
                        _isSyncing.value = false
                    }
                }
            }

        // 2. SALES Listener
        saleListener = db.collection("sales")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    addLog("Sales list sync error: ${e.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    scope.launch {
                        _isSyncing.value = true
                        var updatedCount = 0
                        val localSales = repository.getSalesDirect()
                        for (doc in snapshot.documents) {
                            try {
                                val sale = parseSaleFromSnapshot(doc) ?: continue
                                val match = localSales.find { it.id == sale.id || (it.timestamp == sale.timestamp && it.productName == sale.productName) }
                                if (match == null || match != sale) {
                                    repository.insertSale(sale)
                                    updatedCount++
                                }
                            } catch (e: Exception) {
                                Log.e("FirestoreSyncManager", "Error parsing snapshot sale: ${e.message}")
                            }
                        }
                        if (updatedCount > 0) {
                            addLog("Synced $updatedCount sale transactions from Firestore")
                            _lastSyncTime.value = System.currentTimeMillis()
                        }
                        _isSyncing.value = false
                    }
                }
            }
    }

    // Pushes local list to cloud (Manual Sync/Push)
    fun triggerPushAll() {
        val db = firestore
        if (db == null) {
            addLog("Push failed: Sync is not connected.")
            return
        }

        scope.launch {
            _isSyncing.value = true
            try {
                addLog("Starting manual push to Firestore cloud...")
                
                // 1. Push Products
                val localProducts = repository.getProductsDirect()
                addLog("Uploading ${localProducts.size} products to cloud...")
                for (p in localProducts) {
                    db.collection("products")
                        .document("product_${p.id}")
                        .set(mapProductToDoc(p), SetOptions.merge())
                }

                // 2. Push Sales
                val localSales = repository.getSalesDirect()
                addLog("Uploading ${localSales.size} sales to cloud...")
                for (s in localSales) {
                    db.collection("sales")
                        .document("sale_${s.id}")
                        .set(mapSaleToDoc(s), SetOptions.merge())
                }

                addLog("Push Completed successfully!")
                _lastSyncTime.value = System.currentTimeMillis()
            } catch (e: Exception) {
                addLog("Push failed: ${e.message}")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    // Pushes dynamic individual updates in real time on any action
    fun pushProductUpdate(product: Product) {
        val db = firestore ?: return
        scope.launch {
            try {
                db.collection("products")
                    .document("product_${product.id}")
                    .set(mapProductToDoc(product), SetOptions.merge())
                addLog("Pushing Product Update to cloud: ${product.name}")
            } catch (e: Exception) {
                Log.e("FirestoreSyncManager", "Real-time push failed: ${e.message}")
            }
        }
    }

    fun pushProductDeletion(product: Product) {
        val db = firestore ?: return
        scope.launch {
            try {
                db.collection("products")
                    .document("product_${product.id}")
                    .delete()
                addLog("Cloud deleted product: ${product.name}")
            } catch (e: Exception) {
                Log.e("FirestoreSyncManager", "Real-time cloud delete failed: ${e.message}")
            }
        }
    }

    fun pushSaleUpdate(sale: SaleTransaction) {
        val db = firestore ?: return
        scope.launch {
            try {
                db.collection("sales")
                    .document("sale_${sale.id}")
                    .set(mapSaleToDoc(sale), SetOptions.merge())
                addLog("Pushing sales record to Cloud!")
            } catch (e: Exception) {
                Log.e("FirestoreSyncManager", "Real-time sales push failed: ${e.message}")
            }
        }
    }

    fun pushSaleDeletion(sale: SaleTransaction) {
        val db = firestore ?: return
        scope.launch {
            try {
                db.collection("sales")
                    .document("sale_${sale.id}")
                    .delete()
                addLog("Cloud deleted sale record")
            } catch (e: Exception) {
                Log.e("FirestoreSyncManager", "Real-time cloud sale delete failed: ${e.message}")
            }
        }
    }

    private fun mapProductToDoc(p: Product): Map<String, Any?> {
        return mapOf(
            "id" to p.id,
            "name" to p.name,
            "category" to p.category,
            "hsnCode" to p.hsnCode,
            "unitPrice" to p.unitPrice,
            "unitCost" to p.unitCost,
            "availableStock" to p.availableStock,
            "lowStockThreshold" to p.lowStockThreshold,
            "sku" to p.sku,
            "barcode" to p.barcode,
            "unitType" to p.unitType,
            "brand" to p.brand,
            "vendorId" to p.vendorId,
            "warehouse" to p.warehouse,
            "categoryId" to p.categoryId,
            "lastUpdated" to System.currentTimeMillis()
        )
    }

    private fun getDoubleSafe(doc: DocumentSnapshot, field: String): Double? {
        val value = doc.get(field) ?: return null
        if (value is Number) {
            return value.toDouble()
        }
        return null
    }

    private fun getLongSafe(doc: DocumentSnapshot, field: String): Long? {
        val value = doc.get(field) ?: return null
        if (value is Number) {
            return value.toLong()
        }
        return null
    }

    private fun parseProductFromSnapshot(doc: DocumentSnapshot): Product? {
        val id = getLongSafe(doc, "id")?.toInt() ?: return null
        val name = doc.getString("name") ?: ""
        val category = doc.getString("category") ?: ""
        return Product(
            id = id,
            name = name,
            category = category,
            hsnCode = doc.getString("hsnCode") ?: "",
            unitPrice = getDoubleSafe(doc, "unitPrice") ?: 0.0,
            unitCost = getDoubleSafe(doc, "unitCost") ?: 0.0,
            availableStock = getLongSafe(doc, "availableStock")?.toInt() ?: 0,
            lowStockThreshold = getLongSafe(doc, "lowStockThreshold")?.toInt() ?: 10,
            sku = doc.getString("sku") ?: "",
            barcode = doc.getString("barcode") ?: "",
            unitType = doc.getString("unitType") ?: "PCS",
            brand = doc.getString("brand") ?: "",
            vendorId = getLongSafe(doc, "vendorId")?.toInt(),
            warehouse = doc.getString("warehouse") ?: "Main Warehouse",
            categoryId = getLongSafe(doc, "categoryId")?.toInt()
        )
    }

    private fun mapSaleToDoc(s: SaleTransaction): Map<String, Any?> {
        return mapOf(
            "id" to s.id,
            "productName" to s.productName,
            "customerName" to s.customerName,
            "quantity" to s.quantity,
            "totalAmount" to s.totalAmount,
            "timestamp" to s.timestamp,
            "timeLabel" to s.timeLabel,
            "status" to s.status,
            "invoiceNo" to s.invoiceNo,
            "batchId" to s.batchId,
            "paymentStatus" to s.paymentStatus,
            "dateString" to s.dateString,
            "unitPrice" to s.unitPrice,
            "gstPercentage" to s.gstPercentage,
            "paidAmount" to s.paidAmount,
            "dueAmount" to s.dueAmount,
            "dueDate" to s.dueDate,
            "lastUpdated" to System.currentTimeMillis()
        )
    }

    private fun parseSaleFromSnapshot(doc: DocumentSnapshot): SaleTransaction? {
        val id = getLongSafe(doc, "id")?.toInt() ?: return null
        val productName = doc.getString("productName") ?: ""
        val customerName = doc.getString("customerName") ?: ""
        return SaleTransaction(
            id = id,
            productName = productName,
            customerName = customerName,
            quantity = getLongSafe(doc, "quantity")?.toInt() ?: 0,
            totalAmount = getDoubleSafe(doc, "totalAmount") ?: 0.0,
            timestamp = getLongSafe(doc, "timestamp") ?: System.currentTimeMillis(),
            timeLabel = doc.getString("timeLabel") ?: "",
            status = doc.getString("status") ?: "PAID",
            invoiceNo = doc.getString("invoiceNo"),
            batchId = doc.getString("batchId"),
            paymentStatus = doc.getString("paymentStatus"),
            dateString = doc.getString("dateString"),
            unitPrice = getDoubleSafe(doc, "unitPrice"),
            gstPercentage = getDoubleSafe(doc, "gstPercentage"),
            paidAmount = getDoubleSafe(doc, "paidAmount"),
            dueAmount = getDoubleSafe(doc, "dueAmount"),
            dueDate = doc.getString("dueDate")
        )
    }
}

data class FirebaseConnectionDetails(
    val projectId: String,
    val apiKey: String,
    val appId: String,
    val useDemoDb: Boolean
)
