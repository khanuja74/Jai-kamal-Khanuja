package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import com.example.util.ExcelDatabaseHelper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class RetailViewModel(
    application: Application,
    private val repository: RetailRepository
) : AndroidViewModel(application) {

    val firestoreSyncManager = FirestoreSyncManager(application, repository)

    // Bottom Navigation tab: "dashboard", "products", "sales", "reports" (Customers), "ai"
    private val _currentTab = MutableStateFlow("dashboard")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    private val _scrollToQrSummary = MutableStateFlow(false)
    val scrollToQrSummary: StateFlow<Boolean> = _scrollToQrSummary.asStateFlow()

    fun triggerScrollToQrSummary() {
        _scrollToQrSummary.value = true
        selectTab("settings")
    }

    fun clearScrollToQrSummary() {
        _scrollToQrSummary.value = false
    }

    private val _hasAutoShownLowStock = MutableStateFlow(false)
    val hasAutoShownLowStock: StateFlow<Boolean> = _hasAutoShownLowStock.asStateFlow()

    fun setHasAutoShownLowStock(shown: Boolean) {
        _hasAutoShownLowStock.value = shown
    }

    // Currency state supporting dynamic matrix
    private val _targetCurrency = MutableStateFlow(RetailCurrency.INR)
    val targetCurrency: StateFlow<RetailCurrency> = _targetCurrency.asStateFlow()

    // Mapped backward-compatibility flow
    val isUsd: StateFlow<Boolean> = _targetCurrency.map { it != RetailCurrency.INR }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun selectCurrency(currency: RetailCurrency) {
        _targetCurrency.value = currency
        com.example.util.PdfReportGenerator.activeCurrencyCode = currency.code
    }

    fun toggleCurrency() {
        val currencies = RetailCurrency.values()
        val nextIndex = (currencies.indexOf(_targetCurrency.value) + 1) % currencies.size
        val nextCurrency = currencies[nextIndex]
        _targetCurrency.value = nextCurrency
        com.example.util.PdfReportGenerator.activeCurrencyCode = nextCurrency.code
    }

    // Force Dark Mode or follow system: true = dark, false = light
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        val configPrefs = getApplication<Application>().getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
        configPrefs.edit().putBoolean("is_dark_mode", next).apply()
    }

    // Active Material 3 Color Style
    private val _themeStyle = MutableStateFlow(com.example.ui.theme.ThemeStyle.COPPER)
    val themeStyle: StateFlow<com.example.ui.theme.ThemeStyle> = _themeStyle.asStateFlow()

    fun updateThemeStyle(style: com.example.ui.theme.ThemeStyle) {
        _themeStyle.value = style
        val configPrefs = getApplication<Application>().getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
        configPrefs.edit().putString("app_theme_style", style.name).apply()
    }

    // Global Font Size Multiplier: range 0.8f (80%) to 1.5f (150%), default 1.0f (100%)
    private val _appFontScale = MutableStateFlow(1.0f)
    val appFontScale: StateFlow<Float> = _appFontScale.asStateFlow()

    fun updateFontScale(scale: Float) {
        _appFontScale.value = scale
    }

    fun persistFontScale(scale: Float) {
        _appFontScale.value = scale
        val configPrefs = getApplication<Application>().getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
        configPrefs.edit().putFloat("app_font_scale", scale).apply()
    }

    fun resetFontScale() {
        _appFontScale.value = 1.0f
        persistFontScale(1.0f)
    }

    // --- HTML5 localStorage Compatibility Hook for Persisting Inventory & Sales ---
    private val _localStorageLastSync = MutableStateFlow(0L)
    val localStorageLastSync: StateFlow<Long> = _localStorageLastSync.asStateFlow()

    fun restoreFromLocalStorage() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val data = com.example.util.LocalStorageHook.restoreInventoryAndSales(app)
            if (data != null) {
                val (products, sales) = data
                withContext(Dispatchers.IO) {
                    products.forEach { repository.insertProduct(it) }
                    sales.forEach { repository.insertSale(it) }
                }
                _localStorageLastSync.value = com.example.util.LocalStorageHook.getLastSyncTime(app)
            }
        }
    }

    fun clearLocalStorage() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val sharedPrefs = app.getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
            sharedPrefs.edit()
                .remove("local_storage_products")
                .remove("local_storage_sales")
                .remove("local_storage_last_sync")
                .apply()
            _localStorageLastSync.value = 0L
        }
    }

    // --- Authentication (Login) States ---
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()
    private val _loggedInUser = MutableStateFlow("")
    val loggedInUser: StateFlow<String> = _loggedInUser.asStateFlow()

    fun isFirstRunUserRegistryEmpty(): Boolean {
        val prefs = getApplication<Application>().getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        return prefs.all.isEmpty()
    }

    fun login(username: String, passcode: String): Boolean {
        val trimmedUser = username.trim()
        if (verifyCredentials(trimmedUser, passcode)) {
            _loggedInUser.value = trimmedUser
            _isLoggedIn.value = true
            return true
        }
        return false
    }

    fun verifyCredentials(username: String, passcode: String): Boolean {
        val trimmedUser = username.trim()
        if (trimmedUser.isEmpty() || passcode.isEmpty()) return false
        val prefs = getApplication<Application>().getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        val storedPass = prefs.getString(trimmedUser.lowercase(), null) ?: return false
        val parts = storedPass.split(":")
        if (parts.size != 2) return false
        val saltBase64 = parts[0]
        val storedHash = parts[1]
        return com.example.util.SecurityHelper.verifyPin(passcode, storedHash, saltBase64)
    }

    fun registerUser(username: String, passcode: String): Boolean {
        val trimmedUser = username.trim()
        if (trimmedUser.isEmpty() || passcode.isEmpty()) return false
        val prefs = getApplication<Application>().getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        if (prefs.contains(trimmedUser.lowercase())) {
            return false
        }
        val salt = com.example.util.SecurityHelper.generateSalt()
        val hash = com.example.util.SecurityHelper.hashPin(passcode, salt)
        val saltBase64 = android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP)
        prefs.edit().putString(trimmedUser.lowercase(), "$saltBase64:$hash").apply()
        return true
    }

    fun logout() {
        _loggedInUser.value = ""
        _isLoggedIn.value = false
    }

    fun resetAppToNil() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            repository.clearAllData()
        }
        val authPrefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        authPrefs.edit().clear().apply()

        val businessPrefs = app.getSharedPreferences("BusinessProfilePrefs", android.content.Context.MODE_PRIVATE)
        businessPrefs.edit().clear().apply()
        _companyName.value = "WEALTHBOARD RETAIL"
        _companyTagline.value = "Enterprise Ledger Book & Inventory Core System"
        _companyAddress.value = "Sector 4, Innovation Tech Hub, New Delhi, India"
        _companyGstin.value = "07AAAAA1111A1Z1"
        _companyPhone.value = "+91 98765 43210"
        _companyEmail.value = "billing@wealthboard.in"
        _bankAccountName.value = "WEALTHBOARD RETAIL PRIVATE LIMITED"
        _bankName.value = "State Bank of India (SBI)"
        _bankAccountNumber.value = "340010204050"
        _bankIfscCode.value = "SBIN0001234"
        _bankBranchName.value = "Main Corporate Branch, Delhi"
        _bankUpiId.value = "wealthboard@sbi"

        val configPrefs = app.getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
        configPrefs.edit()
            .putBoolean("should_prepopulate", false)
            .putFloat("app_font_scale", 1.0f)
            .apply()
        _appFontScale.value = 1.0f

        _isLoggedIn.value = false
    }

    fun backupAndResetEverything(context: android.content.Context, onComplete: (java.io.File?) -> Unit) {
        viewModelScope.launch {
            try {
                _excelSyncStatus.value = "Creating Emergency Backup PDF..."
                val p = repository.allProducts.first()
                val c = repository.allCustomers.first()
                val s = repository.allSales.first()
                val v = repository.allVendors.first()
                val pur = repository.allPurchases.first()
                val inv = repository.allSaleInvoices.first()
                val logs = repository.allInventoryLogs.first()

                // Compile user authentication records in SharedPreferences
                val userList = mutableListOf<Pair<String, String>>()
                val prefs = context.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                val allEntries = prefs.all
                for ((key, valOf) in allEntries) {
                    if (valOf is String) {
                        userList.add(Pair(key, valOf))
                    }
                }

                // Call buildFullDatabasePdf
                val isUsd = (_targetCurrency.value != RetailCurrency.INR)
                val pdfFile = com.example.util.PdfReportGenerator.buildFullDatabasePdf(
                    context = context,
                    users = userList,
                    products = p,
                    customers = c,
                    sales = s,
                    vendors = v,
                    purchases = pur,
                    invoices = inv,
                    inventoryLogs = logs,
                    isUsd = isUsd
                )

                // Now wipe and reset application
                resetAppToNil()

                // Execute callback with file
                onComplete(pdfFile)
            } catch (e: Exception) {
                e.printStackTrace()
                // Wipe anyway to guarantee system format
                resetAppToNil()
                onComplete(null)
            }
        }
    }

    // --- Excel Database Sync States & Methods ---
    private val _excelSyncStatus = MutableStateFlow("Initializing Excel Database...")
    val excelSyncStatus: StateFlow<String> = _excelSyncStatus.asStateFlow()

    private val _excelSheetInfo = MutableStateFlow<Map<String, Int>>(emptyMap())
    val excelSheetInfo: StateFlow<Map<String, Int>> = _excelSheetInfo.asStateFlow()

    private var excelSyncJob: Job? = null

    private fun compileAndSaveExcel(
        p: List<Product>,
        c: List<Customer>,
        s: List<SaleTransaction>,
        v: List<Vendor>,
        pur: List<PurchaseInvoice>,
        inv: List<SaleInvoice>,
        logs: List<InventoryMovementLog>
    ) {
        excelSyncJob?.cancel()
        excelSyncJob = viewModelScope.launch {
            // Wait for 500ms of quiet time to debounce rapid successive DB changes
            delay(500)
            try {
                _excelSyncStatus.value = "Generating Excel Database..."
                val (usersList, xmlStr, file) = withContext(Dispatchers.IO) {
                    val list = mutableListOf<Pair<String, String>>()
                    val app = getApplication<Application>()
                    val prefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                    val allEntries = prefs.all
                    for ((key, valOf) in allEntries) {
                        if (valOf is String) {
                            list.add(Pair(key, valOf))
                        }
                    }

                    val xml = ExcelDatabaseHelper.generateExcelXml(
                        users = list,
                        products = p,
                        customers = c,
                        sales = s,
                        vendors = v,
                        purchases = pur,
                        invoices = inv,
                        inventoryLogs = logs
                    )
                    val f = ExcelDatabaseHelper.writeExcelToCache(app, xml)
                    
                    // Generate beautiful multi-page PDF database conversion of all worksheets
                    com.example.util.PdfReportGenerator.buildFullDatabasePdf(
                        context = app,
                        users = list,
                        products = p,
                        customers = c,
                        sales = s,
                        vendors = v,
                        purchases = pur,
                        invoices = inv,
                        inventoryLogs = logs,
                        isUsd = (_targetCurrency.value != RetailCurrency.INR)
                    )
                    
                    Triple(list, xml, f)
                }

                val timeStr = SimpleDateFormat("dd-MMM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                _excelSyncStatus.value = "Excel & PDF Database Synced (Last: $timeStr)"
                
                _excelSheetInfo.value = mapOf(
                    "Users" to usersList.size,
                    "Products" to p.size,
                    "Customers" to c.size,
                    "Sales" to s.size,
                    "Vendors" to v.size,
                    "Purchases" to pur.size,
                    "Invoices" to inv.size,
                    "Inventory Logs" to logs.size
                )
            } catch (e: Throwable) {
                _excelSyncStatus.value = "Sync Failed: ${e.message}"
            }
        }
    }

    fun forceExcelSync() {
        viewModelScope.launch {
            try {
                _excelSyncStatus.value = "Synchronizing Database (Excel/PDF)..."
                var p: List<Product> = emptyList()
                var c: List<Customer> = emptyList()
                var s: List<SaleTransaction> = emptyList()
                var v: List<Vendor> = emptyList()
                var pur: List<PurchaseInvoice> = emptyList()
                var inv: List<SaleInvoice> = emptyList()
                var logs: List<InventoryMovementLog> = emptyList()

                withContext(Dispatchers.IO) {
                    p = repository.getProductsDirect()
                    c = repository.getCustomersDirect()
                    s = repository.getSalesDirect()
                    v = repository.getVendorsDirect()
                    pur = repository.getPurchasesDirect()
                    inv = repository.getSaleInvoicesDirect()
                    logs = repository.getInventoryLogsDirect()
                }
                compileAndSaveExcel(p, c, s, v, pur, inv, logs)
            } catch (e: Throwable) {
                _excelSyncStatus.value = "Sync Failed: ${e.message}"
            }
        }
    }

    fun getExcelFileUri(): android.net.Uri? {
        return try {
            val app = getApplication<Application>()
            val file = java.io.File(app.cacheDir, "retail_ledger_database.pdf")
            if (!file.exists()) null
            else androidx.core.content.FileProvider.getUriForFile(
                app,
                "${app.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importExcelDatabase(xmlContent: String, replace: Boolean): String {
        return try {
            val app = getApplication<Application>()
            val data = ExcelDatabaseHelper.importExcelFromFile(xmlContent)
            
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    if (replace) {
                        repository.clearAllData()
                        // Clear UserAuthPrefs safely
                        val authPrefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                        authPrefs.edit().clear().commit()
                    }
                    
                    // Insert Users safely
                    val authPrefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                    data.users.forEach { (username, pass) ->
                        authPrefs.edit().putString(username.lowercase(), pass).commit()
                    }
                    
                    // Insert Products
                    data.products.forEach { repository.insertProduct(it) }
                    // Insert Customers
                    data.customers.forEach { repository.insertCustomer(it) }
                    // Insert Sales
                    data.sales.forEach { repository.insertSale(it) }
                    // Insert Vendors
                    data.vendors.forEach { repository.insertVendor(it) }
                    // Insert Purchases
                    data.purchases.forEach { repository.insertPurchase(it) }
                    // Insert Invoices
                    data.invoices.forEach { repository.insertSaleInvoice(it) }
                    // Insert Logs
                    data.inventoryLogs.forEach { repository.insertInventoryLog(it) }
                }
                
                // Trigger compilation of Excel again with newly imported data
                forceExcelSync()
            }
            "Import Succeeded: Imported ${data.users.size} Users, ${data.products.size} Products, ${data.customers.size} Customers, ${data.sales.size} Sales, ${data.vendors.size} Vendors, ${data.purchases.size} Purchases, ${data.invoices.size} Invoices."
        } catch (e: Exception) {
            "Import Failed: ${e.message}"
        }
    }

    // --- Company Profile States ---
    private val _companyName = MutableStateFlow("WEALTHBOARD RETAIL")
    val companyName: StateFlow<String> = _companyName.asStateFlow()

    private val _companyTagline = MutableStateFlow("Enterprise Ledger Book & Inventory Core System")
    val companyTagline: StateFlow<String> = _companyTagline.asStateFlow()

    private val _companyAddress = MutableStateFlow("Sector 4, Innovation Tech Hub, New Delhi, India")
    val companyAddress: StateFlow<String> = _companyAddress.asStateFlow()

    private val _companyGstin = MutableStateFlow("07AAAAA1111A1Z1")
    val companyGstin: StateFlow<String> = _companyGstin.asStateFlow()

    private val _companyPhone = MutableStateFlow("+91 98765 43210")
    val companyPhone: StateFlow<String> = _companyPhone.asStateFlow()

    private val _companyEmail = MutableStateFlow("billing@wealthboard.in")
    val companyEmail: StateFlow<String> = _companyEmail.asStateFlow()

    private val _bankAccountName = MutableStateFlow("WEALTHBOARD RETAIL PRIVATE LIMITED")
    val bankAccountName: StateFlow<String> = _bankAccountName.asStateFlow()

    private val _bankName = MutableStateFlow("State Bank of India (SBI)")
    val bankName: StateFlow<String> = _bankName.asStateFlow()

    private val _bankAccountNumber = MutableStateFlow("340010204050")
    val bankAccountNumber: StateFlow<String> = _bankAccountNumber.asStateFlow()

    private val _bankIfscCode = MutableStateFlow("SBIN0001234")
    val bankIfscCode: StateFlow<String> = _bankIfscCode.asStateFlow()

    private val _bankBranchName = MutableStateFlow("Main Corporate Branch, Delhi")
    val bankBranchName: StateFlow<String> = _bankBranchName.asStateFlow()

    private val _bankUpiId = MutableStateFlow("wealthboard@sbi")
    val bankUpiId: StateFlow<String> = _bankUpiId.asStateFlow()

    // --- Automated Real-time Low Stock Alerts Event ---
    private val _lowStockAlert = MutableStateFlow<String?>(null)
    val lowStockAlert: StateFlow<String?> = _lowStockAlert.asStateFlow()

    fun triggerLowStockAlert(productName: String, currentStock: Int, threshold: Int) {
        val alertMsg = "⚠️ Low Stock Alert: '${productName}' is running low! Available stock is now $currentStock units (safety threshold: $threshold)."
        _lowStockAlert.value = alertMsg
        
        // Trigger high priority system status notification
        showSystemNotification("Low Stock Warning", alertMsg)
    }

    fun clearLowStockAlert() {
        _lowStockAlert.value = null
    }

    // --- Persistent Custom Category Safety Thresholds ---
    private val _categoryThresholds = MutableStateFlow<Map<String, Int>>(emptyMap())
    val categoryThresholds: StateFlow<Map<String, Int>> = _categoryThresholds.asStateFlow()

    fun loadCategoryThresholds() {
        val app = getApplication<Application>()
        val prefs = app.getSharedPreferences("CategorySafetyThresholdPrefs", android.content.Context.MODE_PRIVATE)
        val allPrefs = prefs.all
        val thresholdMap = mutableMapOf<String, Int>()
        for ((key, value) in allPrefs) {
            if (value is Int) {
                thresholdMap[key] = value
            }
        }
        _categoryThresholds.value = thresholdMap
    }

    fun setCategoryThreshold(categoryId: Int?, categoryName: String, threshold: Int?) {
        val app = getApplication<Application>()
        val prefs = app.getSharedPreferences("CategorySafetyThresholdPrefs", android.content.Context.MODE_PRIVATE)
        val edit = prefs.edit()
        
        val updatedMap = _categoryThresholds.value.toMutableMap()
        
        val idKey = categoryId?.let { "category_id_$it" }
        val nameKey = "category_name_${categoryName.trim().lowercase()}"

        if (threshold == null) {
            if (idKey != null) {
                edit.remove(idKey)
                updatedMap.remove(idKey)
            }
            edit.remove(nameKey)
            updatedMap.remove(nameKey)
        } else {
            if (idKey != null) {
                edit.putInt(idKey, threshold)
                updatedMap[idKey] = threshold
            }
            edit.putInt(nameKey, threshold)
            updatedMap[nameKey] = threshold
        }
        edit.apply()
        _categoryThresholds.value = updatedMap
    }

    fun clearAllCategoryThresholds() {
        val app = getApplication<Application>()
        val prefs = app.getSharedPreferences("CategorySafetyThresholdPrefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _categoryThresholds.value = emptyMap()
    }

    fun getProductEffectiveThreshold(product: Product): Int {
        val thresholds = _categoryThresholds.value
        
        // 1. Try matching by categoryId
        val idKey = product.categoryId?.let { "category_id_$it" }
        if (idKey != null && thresholds.containsKey(idKey)) {
            val th = thresholds[idKey]
            if (th != null && th >= 0) return th
        }

        // 2. Try matching by category name
        val nameKey = "category_name_${product.category.trim().lowercase()}"
        if (thresholds.containsKey(nameKey)) {
            val th = thresholds[nameKey]
            if (th != null && th >= 0) return th
        }

        // 3. Fallback to product's own individual threshold
        return product.lowStockThreshold
    }

    private fun showSystemNotification(title: String, message: String) {
        val context = getApplication<Application>()
        val channelId = "low_stock_notifications"
        val notificationId = 1001 + (System.currentTimeMillis() % 1000).toInt()

        val notificationManager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Low Stock Notifications",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when inventory drops below safety margins during sales transactions"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            notificationManager.notify(notificationId, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateCompanyProfile(
        name: String, tagline: String, address: String, gstin: String,
        phone: String = "+91 98765 43210", email: String = "billing@wealthboard.in",
        bankAccName: String = "WEALTHBOARD RETAIL PRIVATE LIMITED", bankNameVal: String = "State Bank of India (SBI)",
        bankAccNo: String = "340010204050", bankIfscVal: String = "SBIN0001234",
        bankBranchVal: String = "Main Corporate Branch, Delhi", bankUpiVal: String = "wealthboard@sbi"
    ) {
        val prefs = getApplication<Application>().getSharedPreferences("BusinessProfilePrefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("company_name", name)
            putString("company_tagline", tagline)
            putString("company_address", address)
            putString("company_gstin", gstin)
            putString("company_phone", phone)
            putString("company_email", email)
            putString("bank_account_name", bankAccName)
            putString("bank_name", bankNameVal)
            putString("bank_account_number", bankAccNo)
            putString("bank_ifsc_code", bankIfscVal)
            putString("bank_branch_name", bankBranchVal)
            putString("bank_upi_id", bankUpiVal)
            apply()
        }
        _companyName.value = name
        _companyTagline.value = tagline
        _companyAddress.value = address
        _companyGstin.value = gstin
        _companyPhone.value = phone
        _companyEmail.value = email
        _bankAccountName.value = bankAccName
        _bankName.value = bankNameVal
        _bankAccountNumber.value = bankAccNo
        _bankIfscCode.value = bankIfscVal
        _bankBranchName.value = bankBranchVal
        _bankUpiId.value = bankUpiVal
    }

    // Prepopulate DB and fetch Initial Data
    init {
        repository.syncCallback = object : SyncCallback {
            override fun onProductUpdated(product: Product) {
                if (firestoreSyncManager.isSyncEnabled()) {
                    firestoreSyncManager.pushProductUpdate(product)
                }
            }
            override fun onProductDeleted(product: Product) {
                if (firestoreSyncManager.isSyncEnabled()) {
                    firestoreSyncManager.pushProductDeletion(product)
                }
            }
            override fun onSaleUpdated(sale: SaleTransaction) {
                if (firestoreSyncManager.isSyncEnabled()) {
                    firestoreSyncManager.pushSaleUpdate(sale)
                }
            }
            override fun onSaleDeleted(sale: SaleTransaction) {
                if (firestoreSyncManager.isSyncEnabled()) {
                    firestoreSyncManager.pushSaleDeletion(sale)
                }
            }
        }
        loadCategoryThresholds()
        com.example.util.PdfReportGenerator.activeCurrencyCode = _targetCurrency.value.code
        val prefs = application.getSharedPreferences("BusinessProfilePrefs", android.content.Context.MODE_PRIVATE)
        _companyName.value = prefs.getString("company_name", "WEALTHBOARD RETAIL") ?: "WEALTHBOARD RETAIL"
        _companyTagline.value = prefs.getString("company_tagline", "Enterprise Ledger Book & Inventory Core System") ?: "Enterprise Ledger Book & Inventory Core System"
        _companyAddress.value = prefs.getString("company_address", "Sector 4, Innovation Tech Hub, New Delhi, India") ?: "Sector 4, Innovation Tech Hub, New Delhi, India"
        _companyGstin.value = prefs.getString("company_gstin", "07AAAAA1111A1Z1") ?: "07AAAAA1111A1Z1"
        _companyPhone.value = prefs.getString("company_phone", "+91 98765 43210") ?: "+91 98765 43210"
        _companyEmail.value = prefs.getString("company_email", "billing@wealthboard.in") ?: "billing@wealthboard.in"
        _bankAccountName.value = prefs.getString("bank_account_name", "WEALTHBOARD RETAIL PRIVATE LIMITED") ?: "WEALTHBOARD RETAIL PRIVATE LIMITED"
        _bankName.value = prefs.getString("bank_name", "State Bank of India (SBI)") ?: "State Bank of India (SBI)"
        _bankAccountNumber.value = prefs.getString("bank_account_number", "340010204050") ?: "340010204050"
        _bankIfscCode.value = prefs.getString("bank_ifsc_code", "SBIN0001234") ?: "SBIN0001234"
        _bankBranchName.value = prefs.getString("bank_branch_name", "Main Corporate Branch, Delhi") ?: "Main Corporate Branch, Delhi"
        _bankUpiId.value = prefs.getString("bank_upi_id", "wealthboard@sbi") ?: "wealthboard@sbi"

        val configPrefs = application.getSharedPreferences("AppConfigPrefs", android.content.Context.MODE_PRIVATE)
        _appFontScale.value = configPrefs.getFloat("app_font_scale", 1.0f)
        _isDarkMode.value = configPrefs.getBoolean("is_dark_mode", false)
        val savedStyleStr = configPrefs.getString("app_theme_style", com.example.ui.theme.ThemeStyle.COPPER.name) ?: com.example.ui.theme.ThemeStyle.COPPER.name
        _themeStyle.value = try { com.example.ui.theme.ThemeStyle.valueOf(savedStyleStr) } catch(e: Exception) { com.example.ui.theme.ThemeStyle.COPPER }
        _localStorageLastSync.value = configPrefs.getLong("local_storage_last_sync", 0L)
        val shouldPrepopulate = configPrefs.getBoolean("should_prepopulate", true)
        if (shouldPrepopulate) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    repository.prepopulateIfEmpty()
                }
                configPrefs.edit().putBoolean("should_prepopulate", false).apply()
                forceExcelSync()
            }
        } else {
            forceExcelSync()
        }

        // Lightweight reactive updating of sheet row counts whenever Room database updates
        viewModelScope.launch {
            try {
                combine(
                    listOf(
                        repository.allProducts,
                        repository.allCustomers,
                        repository.allSales,
                        repository.allVendors,
                        repository.allPurchases,
                        repository.allSaleInvoices,
                        repository.allInventoryLogs
                    )
                ) { array ->
                    val pList = array[0] as List<Product>
                    val cList = array[1] as List<Customer>
                    val sList = array[2] as List<SaleTransaction>
                    val vList = array[3] as List<Vendor>
                    val purList = array[4] as List<PurchaseInvoice>
                    val invList = array[5] as List<SaleInvoice>
                    val logsList = array[6] as List<InventoryMovementLog>
                    
                    val app = getApplication<Application>()
                    val prefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                    val usersCount = prefs.all.size.coerceAtLeast(1)
                    
                    mapOf(
                        "Users" to usersCount,
                        "Products" to pList.size,
                        "Customers" to cList.size,
                        "Sales" to sList.size,
                        "Vendors" to vList.size,
                        "Purchases" to purList.size,
                        "Invoices" to invList.size,
                        "Inventory Logs" to logsList.size
                    )
                }.collect { sheetMap ->
                    _excelSheetInfo.value = sheetMap
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        // Automated hook to persist inventory and sales data to SharedPreferences (native localStorage)
        viewModelScope.launch {
            try {
                combine(repository.allProducts, repository.allSales) { pList, sList ->
                    Pair(pList, sList)
                }.collect { (pList, sList) ->
                    com.example.util.LocalStorageHook.persistInventoryAndSales(application, pList, sList)
                    _localStorageLastSync.value = com.example.util.LocalStorageHook.getLastSyncTime(application)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- Products state ---
    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Customer Messages State & Operations ---
    val customerMessages: StateFlow<List<CustomerMessage>> = repository.allCustomerMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingMessageToLaunch = MutableStateFlow<CustomerMessage?>(null)
    val pendingMessageToLaunch: StateFlow<CustomerMessage?> = _pendingMessageToLaunch.asStateFlow()

    fun triggerMessageLaunch(message: CustomerMessage) {
        _pendingMessageToLaunch.value = message
        if (message.status == "SCHEDULED") {
            markMessageAsSent(message)
        }
    }

    fun clearPendingMessage() {
        _pendingMessageToLaunch.value = null
    }

    fun sendImmediateOrReminderMessage(message: CustomerMessage) {
        viewModelScope.launch {
            repository.insertCustomerMessage(message)
        }
    }

    fun markMessageAsSent(message: CustomerMessage) {
        viewModelScope.launch {
            repository.updateCustomerMessage(message.copy(status = "SENT", sentTime = System.currentTimeMillis()))
        }
    }

    fun updateAndMarkMessageAsSent(message: CustomerMessage) {
        viewModelScope.launch {
            repository.updateCustomerMessage(message.copy(status = "SENT", sentTime = System.currentTimeMillis()))
        }
    }

    fun deleteCustomerMessage(message: CustomerMessage) {
        viewModelScope.launch {
            repository.deleteCustomerMessage(message)
        }
    }

    fun fastForwardScheduledMessages() {
        viewModelScope.launch {
            val messagesList = customerMessages.value
            messagesList.forEach { msg ->
                if (msg.status == "SCHEDULED") {
                    repository.updateCustomerMessage(
                        msg.copy(
                            status = "SENT",
                            sentTime = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    // --- Categories State & Operations ---
    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCategory(
        name: String,
        parentId: Int? = null,
        hsnSacCode: String = "",
        gstVatPercentage: Double = 18.0,
        tagsJson: String = "[]",
        prefixSku: String = "",
        isFavorite: Boolean = false,
        industryType: String = "General",
        unitType: String = "PCS",
        brandMappingJson: String = "[]",
        vendorMappingJson: String = "[]",
        warehouseMappingJson: String = "[]"
    ) {
        viewModelScope.launch {
            repository.insertCategory(
                Category(
                    name = name,
                    parentId = parentId,
                    hsnSacCode = hsnSacCode,
                    gstVatPercentage = gstVatPercentage,
                    tagsJson = tagsJson,
                    prefixSku = prefixSku,
                    isFavorite = isFavorite,
                    isGlobalTemplate = false,
                    industryType = industryType,
                    unitType = unitType,
                    brandMappingJson = brandMappingJson,
                    vendorMappingJson = vendorMappingJson,
                    warehouseMappingJson = warehouseMappingJson
                )
            )
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun mergeCategories(sourceId: Int, targetId: Int) {
        viewModelScope.launch {
            val sourceCategory = repository.getCategoryById(sourceId)
            val targetCategory = repository.getCategoryById(targetId)
            if (sourceCategory != null && targetCategory != null) {
                val allPrs = products.value
                allPrs.forEach { product ->
                    if (product.categoryId == sourceId || product.category.equals(sourceCategory.name, ignoreCase = true)) {
                        repository.updateProduct(
                            product.copy(
                                categoryId = targetId,
                                category = targetCategory.name
                            )
                        )
                    }
                }
                repository.deleteCategoryById(sourceId)
            }
        }
    }

    private val _aiCategorySuggestion = MutableStateFlow<String?>(null)
    val aiCategorySuggestion: StateFlow<String?> = _aiCategorySuggestion.asStateFlow()

    fun clearCategorySuggestion() {
        _aiCategorySuggestion.value = null
    }

    fun getCategorySuggestionFromAi(productName: String, brand: String = "") {
        viewModelScope.launch {
            _aiCategorySuggestion.value = "AI is thinking..."
            val result = GeminiService.suggestCategory(productName, brand)
            _aiCategorySuggestion.value = result
        }
    }

    private val _productSearchQuery = MutableStateFlow("")
    val productSearchQuery: StateFlow<String> = _productSearchQuery.asStateFlow()

    // Filter pills: "All Products", "Low Stock", "Electrical", "Computing", "Lighting", "Office", "Tools"
    private val _selectedProductFilter = MutableStateFlow("All Products")
    val selectedProductFilter: StateFlow<String> = _selectedProductFilter.asStateFlow()

    fun setProductSearchQuery(query: String) {
        _productSearchQuery.value = query
    }

    fun setProductFilter(filter: String) {
        _selectedProductFilter.value = filter
    }

    val filteredProducts: StateFlow<List<Product>> = combine(
        products,
        productSearchQuery,
        selectedProductFilter
    ) { list, query, filter ->
        list.filter { product ->
            val matchesQuery = product.name.contains(query, ignoreCase = true) || 
                               product.hsnCode.contains(query, ignoreCase = true) ||
                               product.category.contains(query, ignoreCase = true)
            
            val matchesFilter = when (filter) {
                "All Products" -> true
                "Low Stock" -> product.availableStock <= getProductEffectiveThreshold(product)
                else -> product.category.equals(filter, ignoreCase = true)
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addProduct(
        name: String,
        category: String,
        hsnCode: String,
        unitCost: Double,
        unitPrice: Double,
        availableStock: Int,
        lowThreshold: Int,
        sku: String = "",
        barcode: String = "",
        unitType: String = "PCS",
        brand: String = "",
        vendorId: Int? = null,
        warehouse: String = "Main Warehouse",
        categoryId: Int? = null
    ) {
        viewModelScope.launch {
            repository.insertProduct(
                Product(
                    name = name,
                    category = category,
                    hsnCode = hsnCode,
                    unitPrice = unitPrice,
                    unitCost = unitCost,
                    availableStock = availableStock,
                    lowStockThreshold = lowThreshold,
                    sku = sku,
                    barcode = barcode,
                    unitType = unitType,
                    brand = brand,
                    vendorId = vendorId,
                    warehouse = warehouse,
                    categoryId = categoryId
                )
            )
        }
    }

    fun updateProductStock(product: Product, newStock: Int) {
        viewModelScope.launch {
            repository.updateProduct(product.copy(availableStock = newStock))
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // --- Customers state ---
    val customers: StateFlow<List<Customer>> = repository.allCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _customerSearchQuery = MutableStateFlow("")
    val customerSearchQuery: StateFlow<String> = _customerSearchQuery.asStateFlow()

    fun setCustomerSearchQuery(query: String) {
        _customerSearchQuery.value = query
    }

    val filteredCustomers: StateFlow<List<Customer>> = combine(
        customers,
        customerSearchQuery
    ) { list, query ->
        list.filter { customer ->
            customer.name.contains(query, ignoreCase = true) ||
            customer.email.contains(query, ignoreCase = true) ||
            customer.phone.contains(query, ignoreCase = true) ||
            customer.category.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCustomer(name: String, category: String, phone: String, email: String, notes: String, gstin: String = "", address: String = "", state: String = "") {
        viewModelScope.launch {
            repository.insertCustomer(
                Customer(
                    name = name,
                    category = category,
                    phone = phone,
                    email = email,
                    notes = notes,
                    gstin = gstin,
                    address = address,
                    state = state
                )
            )
        }
    }

    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
        }
    }

    // --- Sales transactions state ---
    val sales: StateFlow<List<SaleTransaction>> = repository.allSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recording Sale Flow
    fun recordSale(
        product: Product,
        customer: Customer?,
        quantity: Int,
        customTimeLabel: String? = null,
        paymentStatus: String = "Paid",
        status: String = "PAID",
        paidAmount: Double? = null,
        dueAmount: Double? = null,
        dueDate: String? = null
    ) {
        viewModelScope.launch {
            val totalAmount = product.unitPrice * quantity
            
            // Format matching transaction details
            val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val timeLabel = customTimeLabel ?: timeFormatter.format(Date())

            val sale = SaleTransaction(
                id = 0,
                productName = product.name,
                customerName = customer?.name ?: "Walk-in Customer",
                quantity = quantity,
                totalAmount = totalAmount,
                timeLabel = timeLabel,
                status = if (paymentStatus == "Due") "DUE" else status,
                paymentStatus = paymentStatus,
                paidAmount = paidAmount ?: (if (paymentStatus == "Paid") totalAmount else 0.0),
                dueAmount = dueAmount ?: (if (paymentStatus == "Due") totalAmount else 0.0),
                dueDate = dueDate,
                unitPrice = product.unitPrice,
                gstPercentage = 18.0
            )

            // Insert transaction
            repository.insertSale(sale)

            // Deduct product stock locally!
            val updatedStock = (product.availableStock - quantity).coerceAtLeast(0)
            val updatedProduct = product.copy(availableStock = updatedStock)
            repository.updateProduct(updatedProduct)
            checkAndTriggerAutoProcurement(updatedProduct, updatedStock)

            // Auto-send messages
            if (customer != null) {
                val refNo = "TXN-${System.currentTimeMillis() % 100000}"
                val contentText = if (paymentStatus == "Due") {
                    "Dear ${customer.name}, thank you on behalf of ${_companyName.value} for purchasing ${quantity}x ${product.name} totaling ${formatCurrency(totalAmount)}. Please note that this amount remains OUTSTANDING & DUE. Please process payment at your earliest convenience."
                } else {
                    "Dear ${customer.name}, thank you on behalf of ${_companyName.value} for purchasing ${quantity}x ${product.name} totaling ${formatCurrency(totalAmount)}. Your payment was received successfully! We appreciate your business and partnership with ${_companyName.value}."
                }
                val immediateMsg = CustomerMessage(
                    customerName = customer.name,
                    customerPhone = customer.phone,
                    customerEmail = customer.email,
                    messageType = "IMMEDIATE",
                    subject = if (paymentStatus == "Due") "Invoice Outstanding Reminder" else "Receipt & Purchase confirmation",
                    content = contentText,
                    status = "SENT",
                    scheduledTime = System.currentTimeMillis(),
                    sentTime = System.currentTimeMillis(),
                    associatedRefNo = refNo
                )
                repository.insertCustomerMessage(immediateMsg)
                triggerMessageLaunch(immediateMsg)

                // 15-day follow-up
                val reminderMsg = CustomerMessage(
                    customerName = customer.name,
                    customerPhone = customer.phone,
                    customerEmail = customer.email,
                    messageType = "15_DAY_REMINDER",
                    subject = "15-day Purchase Follow-up & Feedback",
                    content = "Dear ${customer.name}, this is a quick follow-up from ${_companyName.value} regarding your purchase of ${product.name}. We hope you are enjoying your item. If you need anything else, please let us know. Thank you from the entire team at ${_companyName.value}!",
                    status = "SCHEDULED",
                    scheduledTime = System.currentTimeMillis() + 15L * 24 * 3600 * 1000,
                    sentTime = null,
                    associatedRefNo = refNo
                )
                repository.insertCustomerMessage(reminderMsg)
            }
        }
    }

    fun recordMultiSales(drafts: List<MultiSaleDraftRow>) {
        viewModelScope.launch {
            val batchId = "BATCH-${System.currentTimeMillis()}"
            val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val timeLabel = timeFormatter.format(Date())
            
            // Fetch all customers & products to perform stock adjustments and lookup matching details if available
            val allCustList = repository.getCustomersDirect()
            
            drafts.forEach { row ->
                val calculatedTotal = (row.unitPrice * row.quantity) * (1 + row.gstPercentage / 100.0)
                val finalTotal = if (row.totalAmount > 0.0) row.totalAmount else calculatedTotal
                
                // Determine paid vs due based on paymentStatus
                val paidAmt = when (row.paymentStatus) {
                    "Paid" -> finalTotal
                    "Partial Payment" -> row.amountPaid
                    "Due" -> 0.0
                    else -> finalTotal
                }
                
                val outstandingDue = when (row.paymentStatus) {
                    "Paid" -> 0.0
                    "Partial Payment" -> row.dueAmount
                    "Due" -> finalTotal
                    else -> 0.0
                }

                val sale = SaleTransaction(
                    productName = row.productName,
                    customerName = if (row.customerName.isNotBlank()) row.customerName else "Walk-in Customer",
                    quantity = row.quantity,
                    totalAmount = finalTotal,
                    timeLabel = timeLabel,
                    status = if (row.paymentStatus == "Paid") "PAID" else "DUE",
                    invoiceNo = row.invoiceNo.trim().ifEmpty { null },
                    batchId = batchId,
                    paymentStatus = row.paymentStatus,
                    dateString = row.dateString.trim().ifEmpty { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                    unitPrice = row.unitPrice,
                    gstPercentage = row.gstPercentage,
                    paidAmount = paidAmt,
                    dueAmount = outstandingDue,
                    dueDate = row.dueDate.trim().ifEmpty { null }
                )
                
                repository.insertSale(sale)
                
                // Deduct stock if product matches
                val matchedProd = repository.getProductsDirect().find { it.name.trim().lowercase() == row.productName.trim().lowercase() }
                if (matchedProd != null) {
                    val updatedStock = (matchedProd.availableStock - row.quantity).coerceAtLeast(0)
                    val updatedProduct = matchedProd.copy(availableStock = updatedStock)
                    repository.updateProduct(updatedProduct)
                    checkAndTriggerAutoProcurement(updatedProduct, updatedStock)
                }

                // If customer is matched by name, schedule / insert follow-up message if desired
                val matchedCustomer = allCustList.find { it.name.trim().lowercase() == row.customerName.trim().lowercase() }
                if (matchedCustomer != null) {
                    val refNo = "TXN-M-${System.currentTimeMillis() % 100000}"
                    val immediateMsg = CustomerMessage(
                        customerName = matchedCustomer.name,
                        customerPhone = matchedCustomer.phone,
                        customerEmail = matchedCustomer.email,
                        messageType = "IMMEDIATE",
                        subject = "Receipt & Purchase confirmation",
                        content = "Dear ${matchedCustomer.name}, thank you on behalf of ${_companyName.value} for purchasing ${row.quantity}x ${row.productName} totaling ${formatCurrency(finalTotal)}. Your payment status is ${row.paymentStatus} with ${_companyName.value}. We appreciate your business and partnership!",
                        status = "SENT",
                        scheduledTime = System.currentTimeMillis(),
                        sentTime = System.currentTimeMillis(),
                        associatedRefNo = refNo
                    )
                    repository.insertCustomerMessage(immediateMsg)
                    
                    // 15-day follow-up
                    val reminderMsgText = if (row.paymentStatus == "Due" || row.paymentStatus == "Partial Payment") {
                        "Dear ${matchedCustomer.name}, this is a friendly 15-day follow-up from ${_companyName.value} regarding your purchase of ${row.productName}. This is a gentle reminder of the outstanding balance. Please settle this at your earliest convenience. Thank you!"
                    } else {
                        "Dear ${matchedCustomer.name}, this is a quick follow-up from ${_companyName.value} regarding your purchase of ${row.productName}. We hope you are enjoying your item. Thank you from the entire team at ${_companyName.value}!"
                    }
                    val reminderMsg = CustomerMessage(
                        customerName = matchedCustomer.name,
                        customerPhone = matchedCustomer.phone,
                        customerEmail = matchedCustomer.email,
                        messageType = "15_DAY_REMINDER",
                        subject = "15-day Purchase Follow-up & Feedback",
                        content = reminderMsgText,
                        status = "SCHEDULED",
                        scheduledTime = System.currentTimeMillis() + 15L * 24 * 3600 * 1000,
                        sentTime = null,
                        associatedRefNo = refNo
                    )
                    repository.insertCustomerMessage(reminderMsg)
                }
            }
        }
    }

    fun refundSale(sale: SaleTransaction) {
        viewModelScope.launch {
            repository.updateSale(sale.copy(status = "REFUNDED"))
            
            // Refund adds stock back! Let's find matches and update stock!
            val productList = products.value
            val match = productList.find { it.name == sale.productName }
            if (match != null) {
                repository.updateProduct(match.copy(availableStock = match.availableStock + sale.quantity))
            }
        }
    }

    fun deleteSale(sale: SaleTransaction) {
        viewModelScope.launch {
            repository.deleteSale(sale)
            
            // Restore product stock if the transaction was active ("PAID")
            if (sale.status == "PAID") {
                val productList = products.value
                val match = productList.find { it.name == sale.productName }
                if (match != null) {
                    repository.updateProduct(match.copy(availableStock = match.availableStock + sale.quantity))
                }
            }
        }
    }

    fun nullSale(sale: SaleTransaction) {
        viewModelScope.launch {
            repository.updateSale(sale.copy(status = "NULLED"))
            
            // Restore product stock if the transaction was active ("PAID")
            if (sale.status == "PAID") {
                val productList = products.value
                val match = productList.find { it.name == sale.productName }
                if (match != null) {
                    repository.updateProduct(match.copy(availableStock = match.availableStock + sale.quantity))
                }
            }
        }
    }

    fun convertSaleToInvoice(sale: SaleTransaction) {
        viewModelScope.launch {
            try {
                // Find matched product and customer globally
                val pMatch = products.value.find { it.name.equals(sale.productName, ignoreCase = true) }
                val cMatch = customers.value.find { it.name.equals(sale.customerName, ignoreCase = true) }

                val quantity = sale.quantity
                val totalAmount = sale.totalAmount
                val hsnCode = pMatch?.hsnCode ?: ""
                val productCode = pMatch?.let { "${it.category}-${it.id}" } ?: "PROD-${sale.productName.hashCode()}"
                val taxPercentage = pMatch?.let { 18.0 } ?: 18.0 // default to standard 18% tax category
                
                val cgstPercent = taxPercentage / 2.0
                val sgstPercent = taxPercentage / 2.0
                
                // Tax-inclusive back-calculation
                val cgstAmount = (totalAmount * (cgstPercent / 100)) / (1 + (taxPercentage / 100))
                val sgstAmount = (totalAmount * (sgstPercent / 100)) / (1 + (taxPercentage / 100))
                val baseAmount = totalAmount - cgstAmount - sgstAmount
                val itemRate = if (quantity > 0) baseAmount / quantity else baseAmount

                val invoiceItem = SaleInvoiceItem(
                    srNo = 1,
                    productName = sale.productName,
                    productCode = productCode,
                    hsnCode = hsnCode,
                    quantity = quantity,
                    unit = "pcs",
                    rate = itemRate,
                    discount = 0.0,
                    taxPercentage = taxPercentage,
                    cgstAmount = cgstAmount,
                    sgstAmount = sgstAmount,
                    igstAmount = 0.0,
                    totalAmount = totalAmount
                )
                
                // Serialize to items JSON
                val itemsArr = org.json.JSONArray()
                val obj = org.json.JSONObject()
                obj.put("srNo", invoiceItem.srNo)
                obj.put("productName", invoiceItem.productName)
                obj.put("productCode", invoiceItem.productCode)
                obj.put("hsnCode", invoiceItem.hsnCode)
                obj.put("quantity", invoiceItem.quantity)
                obj.put("unit", invoiceItem.unit)
                obj.put("rate", invoiceItem.rate)
                obj.put("discount", invoiceItem.discount)
                obj.put("taxPercentage", invoiceItem.taxPercentage)
                obj.put("cgstAmount", invoiceItem.cgstAmount)
                obj.put("sgstAmount", invoiceItem.sgstAmount)
                obj.put("igstAmount", invoiceItem.igstAmount)
                obj.put("totalAmount", invoiceItem.totalAmount)
                itemsArr.put(obj)
                
                // Generate invoice reference code
                val sdfStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(sale.timestamp))
                val suffix = (1000..9999).random()
                val invoiceNo = "SI-$sdfStr-$suffix"
                
                val formattedDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date(sale.timestamp))
                val dueDateStr = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date(sale.timestamp + 15L * 24 * 3600 * 1000))
                
                val invoice = SaleInvoice(
                    invoiceNo = invoiceNo,
                    invoiceType = "Tax Invoice",
                    invoiceDate = formattedDate,
                    customerName = sale.customerName,
                    phone = cMatch?.phone ?: "",
                    email = cMatch?.email ?: "",
                    billingAddress = cMatch?.address ?: "Counter Sale",
                    shippingAddress = cMatch?.address ?: "Counter Sale",
                    gstin = cMatch?.gstin ?: "",
                    totalAmount = totalAmount,
                    discountSum = 0.0,
                    cgstSum = cgstAmount,
                    sgstSum = sgstAmount,
                    igstSum = 0.0,
                    paymentMethod = "CASH",
                    paymentStatus = "PAID",
                    itemsJson = itemsArr.toString(),
                    dueDate = dueDateStr,
                    notes = "Converted from Quick Register sale entry"
                )
                
                // 1. Delete original SaleTransaction
                repository.deleteSale(sale)
                
                // 2. Insert the professional Tax Invoice
                repository.insertSaleInvoice(invoice)
                
                // 3. Log into movement tracking
                if (pMatch != null) {
                    repository.insertInventoryLog(
                        InventoryMovementLog(
                            productName = invoiceItem.productName,
                            sku = "${pMatch.category}-${pMatch.id}",
                            hsnCode = invoiceItem.hsnCode,
                            changeQty = -invoiceItem.quantity,
                            actionType = "SALE",
                            referenceNo = invoiceNo
                        )
                    )
                }
                
                // 4. Create and insert associated SaleTransaction so it visualizes properly linked to the invoice
                val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
                val timeLabel = timeFormatter.format(Date(invoice.timestamp))
                val saleTx = SaleTransaction(
                    productName = invoiceItem.productName,
                    customerName = invoice.customerName.ifEmpty { "Walk-in Customer" },
                    quantity = invoiceItem.quantity,
                    totalAmount = invoiceItem.totalAmount,
                    timeLabel = timeLabel,
                    status = "PAID",
                    timestamp = invoice.timestamp
                )
                repository.insertSale(saleTx)
                
                // 5. Force compilation of Excel again with newly synchronized billing data
                forceExcelSync()
            } catch (e: Exception) {
                android.util.Log.e("RetailViewModel", "Error converting sale to invoice", e)
            }
        }
    }

    // --- ERP States ---
    val vendors: StateFlow<List<Vendor>> = repository.allVendors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseInvoice>> = repository.allPurchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchaseOrders: StateFlow<List<PurchaseOrder>> = repository.allPurchaseOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleInvoices: StateFlow<List<SaleInvoice>> = repository.allSaleInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryLogs: StateFlow<List<InventoryMovementLog>> = repository.allInventoryLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsReceivedList: StateFlow<List<PaymentReceived>> = repository.allPaymentsReceived
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Computed Reactive Live Metrics ---
    val totalSales: StateFlow<Double> = sales
        .map { list -> list.filter { it.status.uppercase(Locale.getDefault()) == "PAID" }.sumOf { it.totalAmount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalInvoiceAmount: StateFlow<Double> = saleInvoices
        .map { list -> list.sumOf { it.totalAmount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPurchaseAmount: StateFlow<Double> = purchases
        .map { list -> list.sumOf { it.totalAmount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpenses: StateFlow<Double> = expenses
        .map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val paymentsReceived: StateFlow<Double> = combine(paymentsReceivedList, saleInvoices) { payList, invList ->
        val explicitPayments = payList.sumOf { it.amount }
        val paidInvoices = invList.filter { it.paymentStatus.uppercase(Locale.getDefault()) == "PAID" }.sumOf { it.totalAmount }
        explicitPayments + paidInvoices
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val pendingPayments: StateFlow<Double> = saleInvoices
        .map { list -> list.filter { it.paymentStatus.uppercase(Locale.getDefault()) == "DUE" }.sumOf { it.totalAmount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val finalTotalBalance: StateFlow<Double> = combine(
        totalSales,
        totalInvoiceAmount,
        paymentsReceived,
        totalPurchaseAmount,
        totalExpenses
    ) { salesSum, invSum, payRec, purSum, expSum ->
        (salesSum + invSum + payRec) - (purSum + expSum)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Vendor Management Operations ---
    fun addVendor(name: String, companyName: String, contactPerson: String, phone: String, email: String, address: String, gstin: String, pan: String, state: String, notes: String = "") {
        viewModelScope.launch {
            repository.insertVendor(
                Vendor(
                    name = name,
                    companyName = companyName,
                    contactPerson = contactPerson,
                    phone = phone,
                    email = email,
                    address = address,
                    gstin = gstin,
                    pan = pan,
                    state = state,
                    notes = notes
                )
            )
        }
    }

    fun updateVendor(vendor: Vendor) {
        viewModelScope.launch {
            repository.updateVendor(vendor)
        }
    }

    fun deleteVendor(vendor: Vendor) {
        viewModelScope.launch {
            repository.deleteVendor(vendor)
        }
    }

    // --- Purchase Operations (including auto stock replenishment) ---
    fun recordPurchaseInvoice(purchase: PurchaseInvoice, items: List<PurchaseInvoiceItem>) {
        viewModelScope.launch {
            repository.insertPurchase(purchase)
            
            val allProds = products.value
            items.forEach { item ->
                val pMatch = allProds.find { it.name.equals(item.productName, ignoreCase = true) }
                if (pMatch != null) {
                    val updatedStock = pMatch.availableStock + item.quantity
                    repository.updateProduct(
                        pMatch.copy(
                            availableStock = updatedStock,
                            unitCost = item.purchasePrice,
                            unitPrice = item.sellingPrice
                        )
                    )
                    
                    repository.insertInventoryLog(
                        InventoryMovementLog(
                            productName = item.productName,
                            sku = "${pMatch.category}-${pMatch.id}",
                            hsnCode = item.hsnCode,
                            changeQty = item.quantity,
                            actionType = "PURCHASE",
                            referenceNo = purchase.purchaseNo
                        )
                    )
                } else {
                    // Create product dynamically if newly stocked
                    val newPr = Product(
                        name = item.productName,
                        category = item.category.uppercase(Locale.ROOT).ifEmpty { "GENERAL" },
                        hsnCode = item.hsnCode.ifEmpty { "0000 0000" },
                        unitCost = item.purchasePrice,
                        unitPrice = item.sellingPrice,
                        availableStock = item.quantity,
                        lowStockThreshold = 10
                    )
                    repository.insertProduct(newPr)
                    
                    repository.insertInventoryLog(
                        InventoryMovementLog(
                            productName = item.productName,
                            sku = "${newPr.category}-NEW",
                            hsnCode = item.hsnCode,
                            changeQty = item.quantity,
                            actionType = "PURCHASE",
                            referenceNo = purchase.purchaseNo
                        )
                    )
                }
            }
        }
    }

    fun deletePurchaseInvoice(purchase: PurchaseInvoice) {
        viewModelScope.launch {
            repository.deletePurchase(purchase)
        }
    }

    // --- Purchase Order Operations ---
    fun recordPurchaseOrder(po: PurchaseOrder) {
        viewModelScope.launch {
            repository.insertPurchaseOrder(po)
        }
    }

    fun updatePurchaseOrderStatus(po: PurchaseOrder, newStatus: String) {
        viewModelScope.launch {
            repository.updatePurchaseOrder(po.copy(orderStatus = newStatus))
        }
    }

    fun deletePurchaseOrder(po: PurchaseOrder) {
        viewModelScope.launch {
            repository.deletePurchaseOrder(po)
        }
    }

    fun convertPurchaseOrderToInvoice(po: PurchaseOrder, invoiceNo: String, paymentStatus: String, paymentMethod: String) {
        viewModelScope.launch {
            // 1. Mark PO as FULFILLED
            repository.updatePurchaseOrder(po.copy(orderStatus = "FULFILLED"))

            // 2. Parse items of PO using the shared parser
            val items = com.example.util.PdfReportGenerator.parsePurchaseInvoiceItems(po.itemsJson)

            // 3. Create Purchase Invoice with the entered details
            val invoice = PurchaseInvoice(
                purchaseNo = invoiceNo,
                purchaseDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                vendorName = po.vendorName,
                companyName = po.companyName,
                phone = po.phone,
                email = po.email,
                address = po.address,
                gstin = po.gstin,
                pan = po.pan,
                state = po.state,
                totalAmount = po.totalAmount,
                discountSum = po.discountSum,
                cgstSum = po.cgstSum,
                sgstSum = po.sgstSum,
                igstSum = po.igstSum,
                paymentStatus = paymentStatus,
                paymentMethod = paymentMethod,
                dueAmount = if (paymentStatus == "PAID") 0.0 else po.totalAmount,
                transportCharges = po.transportCharges,
                otherCharges = po.otherCharges,
                notes = "Registered from Purchase Order: ${po.orderNo}",
                itemsJson = po.itemsJson
            )
            
            // 4. Record the Purchase Invoice (which replenishes inventory)
            recordPurchaseInvoice(invoice, items)
        }
    }

    // --- Sale Invoice Operations (including auto stock depletion) ---
    fun recordSaleInvoice(invoice: SaleInvoice, items: List<SaleInvoiceItem>) {
        viewModelScope.launch {
            try {
                val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
                val timeLabel = timeFormatter.format(Date(invoice.timestamp))
                
                val salesToInsert = items.map { item ->
                    SaleTransaction(
                        productName = item.productName,
                        customerName = invoice.customerName.ifEmpty { "Walk-in Customer" },
                        quantity = item.quantity,
                        totalAmount = item.totalAmount,
                        timeLabel = timeLabel,
                        status = if (invoice.paymentStatus.equals("DUE", ignoreCase = true)) "DUE" else "PAID",
                        timestamp = invoice.timestamp,
                        invoiceNo = invoice.invoiceNo
                    )
                }

                // Securely execute the entire checkout process in a single local database transaction
                repository.executeCheckoutTransaction(invoice, items, salesToInsert)
                
                // Triggers and Alerts for UI
                val allProds = repository.getProductsDirect()
                items.forEach { item ->
                    val pMatch = allProds.find { it.name.equals(item.productName, ignoreCase = true) }
                    if (pMatch != null) {
                        val effectiveThreshold = getProductEffectiveThreshold(pMatch)
                        if (pMatch.availableStock <= effectiveThreshold) {
                            triggerLowStockAlert(pMatch.name, pMatch.availableStock, effectiveThreshold)
                        }
                    }
                }
                
                // Auto-send invoice payment confirmation / reminders
                val isDue = invoice.paymentStatus.equals("DUE", ignoreCase = true) || invoice.paymentStatus.equals("PARTIAL", ignoreCase = true)
                val nameToUse = invoice.customerName.ifEmpty { "Walk-in Customer" }
                val formattedAmt = formatCurrency(invoice.totalAmount)
                
                val immediateMsgText = if (isDue) {
                    "Dear $nameToUse, thank you on behalf of ${_companyName.value} for your order! Your Invoice ${invoice.invoiceNo} totaling $formattedAmt is registered. This is a reminder from ${_companyName.value} that payment is currently OUTSTANDING and due by ${invoice.dueDate}. Please process payment at your earliest convenience."
                } else {
                    "Dear $nameToUse, thank you on behalf of ${_companyName.value} for your order! Your Invoice ${invoice.invoiceNo} totaling $formattedAmt is paid in full. Your transaction has been registered successfully with ${_companyName.value}."
                }

                val immediateMsg = CustomerMessage(
                    customerName = nameToUse,
                    customerPhone = invoice.phone,
                    customerEmail = invoice.email,
                    messageType = "IMMEDIATE",
                    subject = if (isDue) "⚠️ Due Payment Reminder: Invoice ${invoice.invoiceNo}" else "Receipt for Invoice ${invoice.invoiceNo}",
                    content = immediateMsgText,
                    status = "SENT",
                    scheduledTime = System.currentTimeMillis(),
                    sentTime = System.currentTimeMillis(),
                    associatedRefNo = invoice.invoiceNo
                )
                repository.insertCustomerMessage(immediateMsg)
                triggerMessageLaunch(immediateMsg)

                // 15-day follow-up. Since the user said "and after fifteen days another reminder of payment", we schedule it 15 days later!
                val reminderMsgText = if (isDue) {
                    "Dear $nameToUse, this is a friendly 15-day follow-up from ${_companyName.value}. This is a payment reminder for outstanding Invoice ${invoice.invoiceNo} totaling $formattedAmt. Please settle these dues as soon as possible. If you have already paid, please ignore this. Thank you from ${_companyName.value}!"
                } else {
                    "Dear $nameToUse, thank you for your business with ${_companyName.value}. This is a friendly 15-day follow-up confirming your Invoice ${invoice.invoiceNo} remains paid in full. We hope your items are serving you well! Thank you from the entire team at ${_companyName.value}."
                }

                val reminder15Day = CustomerMessage(
                    customerName = nameToUse,
                    customerPhone = invoice.phone,
                    customerEmail = invoice.email,
                    messageType = "15_DAY_REMINDER",
                    subject = if (isDue) "⏳ 15-Day Payment Reminder: Invoice ${invoice.invoiceNo}" else "15-Day Follow-up: Invoice ${invoice.invoiceNo}",
                    content = reminderMsgText,
                    status = "SCHEDULED",
                    scheduledTime = System.currentTimeMillis() + 15L * 24 * 3600 * 1000,
                    sentTime = null,
                    associatedRefNo = invoice.invoiceNo
                )
                repository.insertCustomerMessage(reminder15Day)
            } catch (e: Exception) {
                Log.e("RetailViewModel", "Database checkout transaction failed - rolled back successfully!", e)
            }
        }
    }

    fun deleteSaleInvoice(invoice: SaleInvoice) {
        viewModelScope.launch {
            repository.deleteSaleInvoice(invoice)
        }
    }

    fun addExpense(description: String, amount: Double, category: String, date: String) {
        viewModelScope.launch {
            repository.insertExpense(
                Expense(
                    description = description,
                    amount = amount,
                    category = category,
                    date = date
                )
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun addPaymentReceived(invoiceNo: String, customerName: String, amount: Double, paymentMethod: String, date: String) {
        viewModelScope.launch {
            repository.insertPaymentReceived(
                PaymentReceived(
                    invoiceNo = invoiceNo,
                    customerName = customerName,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    date = date
                )
            )
        }
    }

    fun deletePaymentReceived(payment: PaymentReceived) {
        viewModelScope.launch {
            repository.deletePaymentReceived(payment)
        }
    }

    fun recordPurchaseProgrammatic(purchaseNo: String, vendorName: String, amount: Double, date: String) {
        viewModelScope.launch {
            val purchase = PurchaseInvoice(
                purchaseNo = purchaseNo,
                purchaseDate = date,
                vendorName = vendorName,
                companyName = "",
                phone = "",
                email = "",
                address = "",
                gstin = "",
                pan = "",
                state = "",
                totalAmount = amount,
                discountSum = 0.0,
                cgstSum = 0.0,
                sgstSum = 0.0,
                igstSum = 0.0,
                paymentStatus = "PAID",
                paymentMethod = "CASH",
                dueAmount = 0.0,
                transportCharges = 0.0,
                otherCharges = 0.0,
                notes = "Dashboard Purchase Entry",
                itemsJson = "[]"
            )
            repository.insertPurchase(purchase)
        }
    }

    fun updateSaleInvoicePaymentStatus(invoiceNo: String, newStatus: String) {
        viewModelScope.launch {
            val match = saleInvoices.value.find { it.invoiceNo == invoiceNo }
            if (match != null) {
                repository.insertSaleInvoice(match.copy(paymentStatus = newStatus))
            }
        }
    }

    // --- AI Chat and Insights state ---
    data class ChatMessage(val sender: String, val text: String, val timestamp: Long = System.currentTimeMillis())

    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage(
            sender = "assistant",
            text = "Welcome to your AI Business Insights panel! I have real-time access to your store inventory, client segments, and transaction ledger. Ask me to compare products, identify shortage risks, or analyze sales trends!"
        )
    ))
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _aiRestockReport = MutableStateFlow<String?>(null)
    val aiRestockReport: StateFlow<String?> = _aiRestockReport.asStateFlow()

    private val _isAiRestockLoading = MutableStateFlow(false)
    val isAiRestockLoading: StateFlow<Boolean> = _isAiRestockLoading.asStateFlow()

    fun generateAiRestockReport() {
        _isAiRestockLoading.value = true
        _aiRestockReport.value = null
        viewModelScope.launch {
            try {
                val storeContextJson = gatherStoreContextJson()
                val promptText = "Perform a thorough replenishment and forecasting analysis on the current inventory and transaction context. Segment recommendations clearly: list low stock safety-critical items needing immediate restock, calculate optimal suggested reorders for each, provide brief data-driven rationale (referencing sales velocity or low stock thresholds if applicable), estimate total cost based on unit costs, and conclude with a professional summary. Return a cohesive analysis report."
                val response = GeminiService.getBusinessInsights(promptText, storeContextJson)
                _aiRestockReport.value = response
            } catch (e: Exception) {
                _aiRestockReport.value = "Unable to generate restocking recommendations: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isAiRestockLoading.value = false
            }
        }
    }

    fun sendAiMessage(promptText: String) {
        if (promptText.isBlank()) return

        // 1. Append user message
        val userMsg = ChatMessage(sender = "user", text = promptText)
        _chatHistory.value = _chatHistory.value + userMsg

        // 2. Launch coroutine to request Gemini insights
        _isAiLoading.value = true
        viewModelScope.launch {
            try {
                // Gather contextual store data as JSON to inject into prompt
                val storeContextJson = gatherStoreContextJson()
                val aiResponse = GeminiService.getBusinessInsights(promptText, storeContextJson)
                
                _chatHistory.value = _chatHistory.value + ChatMessage(sender = "assistant", text = aiResponse)
            } catch (e: Exception) {
                _chatHistory.value = _chatHistory.value + ChatMessage(sender = "assistant", text = "Sorry, I had an error analyzing the current retail context: ${e.localizedMessage ?: "Connection interrupted"}")
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    // Synthesize database snapshots into JSON context
    private fun gatherStoreContextJson(): String {
        return try {
            val root = JSONObject()
            
            // Products
            val productsArr = JSONArray()
            products.value.forEach { p ->
                val pObj = JSONObject()
                pObj.put("id", p.id)
                pObj.put("name", p.name)
                pObj.put("category", p.category)
                pObj.put("price", p.unitPrice)
                pObj.put("stock", p.availableStock)
                pObj.put("low_threshold", p.lowStockThreshold)
                productsArr.put(pObj)
            }
            root.put("products", productsArr)

            // Customers
            val customersArr = JSONArray()
            customers.value.forEach { c ->
                val cObj = JSONObject()
                cObj.put("name", c.name)
                cObj.put("tier", c.category)
                cObj.put("notes", c.notes)
                customersArr.put(cObj)
            }
            root.put("customers", customersArr)

            // Sales Log
            val salesArr = JSONArray()
            sales.value.forEach { s ->
                val sObj = JSONObject()
                sObj.put("product", s.productName)
                sObj.put("client", s.customerName)
                sObj.put("qty", s.quantity)
                sObj.put("total", s.totalAmount)
                sObj.put("time", s.timeLabel)
                sObj.put("status", s.status)
                salesArr.put(sObj)
            }
            root.put("recent_transactions", salesArr)

            root.toString(2)
        } catch (e: Exception) {
            "{}"
        }
    }

    // Helper to format currency correctly based on active target currency
    fun formatCurrency(amount: Double): String {
        return CurrencyHelper.format(amount, _targetCurrency.value)
    }

    suspend fun checkAndTriggerAutoProcurement(product: Product, updatedStock: Int) {
        val effectiveThreshold = getProductEffectiveThreshold(product)
        if (updatedStock <= effectiveThreshold) {
            triggerLowStockAlert(product.name, updatedStock, effectiveThreshold)
            val allPurchases = repository.getPurchasesDirect()
            val skuToCheck = product.sku.ifBlank { "PROD-${product.id}" }
            
            val hasPendingPO = allPurchases.any { po ->
                val statusIsPending = po.paymentStatus.equals("DRAFT", ignoreCase = true) || 
                                     po.paymentStatus.equals("PENDING", ignoreCase = true)
                val matchesSku = po.purchaseNo.contains(skuToCheck, ignoreCase = true) ||
                                 po.notes.contains(skuToCheck, ignoreCase = true) ||
                                 po.itemsJson.contains(skuToCheck, ignoreCase = true) ||
                                 po.itemsJson.contains(product.name, ignoreCase = true)
                statusIsPending && matchesSku
            }
            
            if (!hasPendingPO) {
                val vendorsList = repository.getVendorsDirect()
                val preferredSupplier = if (product.vendorId != null) {
                    vendorsList.find { it.id == product.vendorId }
                } else null
                
                val supplier = preferredSupplier ?: vendorsList.firstOrNull()
                val reorderQty = maxOf(20, effectiveThreshold * 2)
                val totalCost = product.unitCost * reorderQty
                
                val orderNo = "DRAFT-PO-${skuToCheck}-${System.currentTimeMillis() % 1000}"
                
                val draftPo = PurchaseInvoice(
                    purchaseNo = orderNo,
                    purchaseDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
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
                    notes = "Automatically generated via Inventory Engine due to low stock. Item SKU: $skuToCheck.",
                    itemsJson = """[{"productName":"${product.name}","category":"${product.category}","brand":"${product.brand}","batchNumber":"NEW-BATCH","hsnCode":"${product.hsnCode}","quantity":$reorderQty,"unit":"${product.unitType}","purchasePrice":${product.unitCost},"sellingPrice":${product.unitPrice},"mrp":${product.unitPrice},"discount":0.0,"taxPercentage":18.0,"cgstAmount":0.0,"sgstAmount":0.0,"igstAmount":0.0,"totalAmount":$totalCost}]"""
                )
                repository.insertPurchase(draftPo)
                Log.d("ProcurementEngine", "Pushed draft PO: $orderNo for Product: ${product.name} due to stock: $updatedStock")
            }
        }
    }

    companion object {
        fun Factory(application: Application, repository: RetailRepository): ViewModelProvider.Factory = 
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RetailViewModel(application, repository) as T
                }
            }
    }
}

data class MultiSaleDraftRow(
    val invoiceNo: String = "",
    val dateString: String = "",
    val customerName: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val gstPercentage: Double = 18.0,
    val totalAmount: Double = 0.0,
    val paymentStatus: String = "Paid", // "Paid", "Due", "Partial Payment"
    val amountPaid: Double = 0.0,
    val dueAmount: Double = 0.0,
    val dueDate: String = ""
)
