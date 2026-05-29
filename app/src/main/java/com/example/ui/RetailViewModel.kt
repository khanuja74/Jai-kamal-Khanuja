package com.example.ui

import android.app.Application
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

    // Bottom Navigation tab: "dashboard", "products", "sales", "reports" (Customers), "ai"
    private val _currentTab = MutableStateFlow("products")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    fun selectTab(tab: String) {
        _currentTab.value = tab
    }

    // Currency toggle: true for USD ($), false for INR (₹)
    private val _isUsd = MutableStateFlow(false)
    val isUsd: StateFlow<Boolean> = _isUsd.asStateFlow()

    fun toggleCurrency() {
        _isUsd.value = !_isUsd.value
    }

    // Force Dark Mode or follow system: true = dark, false = light
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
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

    // --- Authentication (Login) States ---
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    fun login(username: String, passcode: String): Boolean {
        val trimmedUser = username.trim()
        if (trimmedUser.equals("admin", ignoreCase = true) && passcode == "admin") {
            _isLoggedIn.value = true
            return true
        }
        val prefs = getApplication<Application>().getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        val storedPass = prefs.getString(trimmedUser.lowercase(), null)
        if (storedPass != null && storedPass == passcode) {
            _isLoggedIn.value = true
            return true
        }
        return false
    }

    fun registerUser(username: String, passcode: String): Boolean {
        val trimmedUser = username.trim()
        if (trimmedUser.isEmpty() || passcode.isEmpty()) return false
        if (trimmedUser.equals("admin", ignoreCase = true)) {
            return false
        }
        val prefs = getApplication<Application>().getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
        if (prefs.contains(trimmedUser.lowercase())) {
            return false
        }
        prefs.edit().putString(trimmedUser.lowercase(), passcode).apply()
        return true
    }

    fun logout() {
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
                    if (list.none { it.first.equals("admin", ignoreCase = true) }) {
                        list.add(Pair("admin", "admin"))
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
                        isUsd = _isUsd.value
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
                val p = repository.allProducts.firstOrNull() ?: emptyList()
                val c = repository.allCustomers.firstOrNull() ?: emptyList()
                val s = repository.allSales.firstOrNull() ?: emptyList()
                val v = repository.allVendors.firstOrNull() ?: emptyList()
                val pur = repository.allPurchases.firstOrNull() ?: emptyList()
                val inv = repository.allSaleInvoices.firstOrNull() ?: emptyList()
                val logs = repository.allInventoryLogs.firstOrNull() ?: emptyList()
                compileAndSaveExcel(p, c, s, v, pur, inv, logs)
            } catch (e: Throwable) {
                _excelSyncStatus.value = "Sync Failed: ${e.message}"
            }
        }
    }

    fun getExcelFileUri(): android.net.Uri? {
        val app = getApplication<Application>()
        val file = java.io.File(app.cacheDir, "retail_ledger_database.pdf")
        if (!file.exists()) return null
        return androidx.core.content.FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            file
        )
    }

    fun importExcelDatabase(xmlContent: String, replace: Boolean): String {
        return try {
            val app = getApplication<Application>()
            val data = ExcelDatabaseHelper.importExcelFromFile(xmlContent)
            
            viewModelScope.launch {
                if (replace) {
                    repository.clearAllData()
                    // Clear UserAuthPrefs
                    val authPrefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                    authPrefs.edit().clear().apply()
                }
                
                // Insert Users
                val authPrefs = app.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                data.users.forEach { (username, pass) ->
                    authPrefs.edit().putString(username.lowercase(), pass).apply()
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
        val shouldPrepopulate = configPrefs.getBoolean("should_prepopulate", true)
        if (shouldPrepopulate) {
            viewModelScope.launch {
                repository.prepopulateIfEmpty()
                configPrefs.edit().putBoolean("should_prepopulate", false).apply()
            }
        }

        // Automatic reactive synchronization of Excel Database whenever Room data changes!
        viewModelScope.launch {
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
                @Suppress("UNCHECKED_CAST")
                compileAndSaveExcel(
                    p = array[0] as List<Product>,
                    c = array[1] as List<Customer>,
                    s = array[2] as List<SaleTransaction>,
                    v = array[3] as List<Vendor>,
                    pur = array[4] as List<PurchaseInvoice>,
                    inv = array[5] as List<SaleInvoice>,
                    logs = array[6] as List<InventoryMovementLog>
                )
            }.collect()
        }
    }

    // --- Products state ---
    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
                "Low Stock" -> product.availableStock <= product.lowStockThreshold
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
    fun recordSale(product: Product, customer: Customer?, quantity: Int, customTimeLabel: String? = null) {
        viewModelScope.launch {
            val totalAmount = product.unitPrice * quantity
            
            // Format matching transaction details
            val timeFormatter = SimpleDateFormat("HH:mm a", Locale.getDefault())
            val timeLabel = customTimeLabel ?: timeFormatter.format(Date())

            val sale = SaleTransaction(
                productName = product.name,
                customerName = customer?.name ?: "Walk-in Customer",
                quantity = quantity,
                totalAmount = totalAmount,
                timeLabel = timeLabel,
                status = "PAID"
            )

            // Insert transaction
            repository.insertSale(sale)

            // Deduct product stock locally!
            val updatedStock = (product.availableStock - quantity).coerceAtLeast(0)
            repository.updateProduct(product.copy(availableStock = updatedStock))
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

    // --- ERP States ---
    val vendors: StateFlow<List<Vendor>> = repository.allVendors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseInvoice>> = repository.allPurchases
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

    // --- Sale Invoice Operations (including auto stock depletion) ---
    fun recordSaleInvoice(invoice: SaleInvoice, items: List<SaleInvoiceItem>) {
        viewModelScope.launch {
            repository.insertSaleInvoice(invoice)
            
            val allProds = products.value
            val timeFormatter = SimpleDateFormat("HH:mm a", Locale.getDefault())
            val timeLabel = timeFormatter.format(Date(invoice.timestamp))
            items.forEach { item ->
                val pMatch = allProds.find { it.name.equals(item.productName, ignoreCase = true) }
                if (pMatch != null) {
                    val updatedStock = (pMatch.availableStock - item.quantity).coerceAtLeast(0)
                    repository.updateProduct(pMatch.copy(availableStock = updatedStock))
                    
                    repository.insertInventoryLog(
                        InventoryMovementLog(
                            productName = item.productName,
                            sku = "${pMatch.category}-${pMatch.id}",
                            hsnCode = item.hsnCode,
                            changeQty = -item.quantity,
                            actionType = "SALE",
                            referenceNo = invoice.invoiceNo
                        )
                    )
                }

                // Create and insert an associated SaleTransaction so that invoice sales appear in dashboard and transaction data
                val saleTx = SaleTransaction(
                    productName = item.productName,
                    customerName = invoice.customerName.ifEmpty { "Walk-in Customer" },
                    quantity = item.quantity,
                    totalAmount = item.totalAmount,
                    timeLabel = timeLabel,
                    status = if (invoice.paymentStatus.equals("DUE", ignoreCase = true)) "DUE" else "PAID",
                    timestamp = invoice.timestamp
                )
                repository.insertSale(saleTx)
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

    // Helper to format currency correctly ($ or ₹)
    fun formatCurrency(amount: Double): String {
        return if (_isUsd.value) {
            // Convert database INR directly to USD for display by scaling down by 100
            val scaledUsd = amount / 100.0
            val formatter = NumberFormat.getCurrencyInstance(Locale.US)
            formatter.format(scaledUsd)
        } else {
            val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            // Override standard currency symbol to standard ₹
            formatter.format(amount).replace("INR", "₹").replace("Rs.", "₹")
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
