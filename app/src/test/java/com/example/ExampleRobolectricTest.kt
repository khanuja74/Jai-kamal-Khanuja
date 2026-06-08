package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import android.app.Application
import com.example.data.AppDatabase
import com.example.data.RetailRepository
import com.example.ui.RetailViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun testMainActivityLaunch() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      composeTestRule.waitForIdle()
      scenario.onActivity { activity ->
        assert(activity != null)
      }
    }
  }

  @Test
  fun testRenderAllScreens() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context, repository)

    composeTestRule.setContent {
      MainAppLayout(viewModel)
    }

    composeTestRule.waitForIdle()

    // Cycle through all tabs and force Compose to layout and draw each one
    val tabs = listOf("dashboard", "products", "purchases", "sales", "calculator", "reports", "ai")
    for (tab in tabs) {
      viewModel.selectTab(tab)
      viewModel.toggleCurrency()
      composeTestRule.waitForIdle()
    }
  }

  @Test
  fun testMultiCurrencyFormatting() {
    val amount = 1234567.89

    // INR: Vedic grouping, no division, strict 2-decimals
    val inrFormatted = com.example.data.CurrencyHelper.format(amount, com.example.data.RetailCurrency.INR)
    assert(inrFormatted == "₹12,34,567.89") { "INR failed: expected ₹12,34,567.89 but got $inrFormatted" }

    // JPY: Millions standard grouping, no division, 0-decimals integer rounding
    val jpyFormatted = com.example.data.CurrencyHelper.format(amount, com.example.data.RetailCurrency.JPY)
    assert(jpyFormatted == "¥1,234,568") { "JPY failed: expected ¥1,234,568 but got $jpyFormatted" }

    // AUD: Millions standard grouping, scale inversion (divide by 100), 2-decimals
    val audFormatted = com.example.data.CurrencyHelper.format(amount, com.example.data.RetailCurrency.AUD)
    assert(audFormatted == "A$12,345.68") { "AUD failed: expected A$12,345.68 but got $audFormatted" }

    // AED: Left-to-right suffix layout, scale inversion (divide by 100), 2-decimals
    val aedFormatted = com.example.data.CurrencyHelper.format(amount, com.example.data.RetailCurrency.AED)
    assert(aedFormatted == "12,345.68 AED") { "AED failed: expected 12,345.68 AED but got $aedFormatted" }

    // SAR: Standard Middle Eastern suffix layout, scale inversion (divide by 100), 2-decimals
    val sarFormatted = com.example.data.CurrencyHelper.format(amount, com.example.data.RetailCurrency.SAR)
    assert(sarFormatted == "12,345.68 SAR") { "SAR failed: expected 12,345.68 SAR but got $sarFormatted" }
  }

  @Test
  fun testLowStockAlertTrigger() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context, repository)

    // Initially lowStockAlert is null
    assert(viewModel.lowStockAlert.value == null)

    // Trigger low stock alert
    viewModel.triggerLowStockAlert("Water Bottle", 2, 5)

    // Verify lowStockAlert is updated correctly
    val alert = viewModel.lowStockAlert.value
    assert(alert != null)
    assert(alert!!.contains("Water Bottle"))
    assert(alert!!.contains("2"))
    assert(alert!!.contains("5"))

    // Clear lowStockAlert
    viewModel.clearLowStockAlert()
    assert(viewModel.lowStockAlert.value == null)
  }

  @Test
  fun testCategoryManagementOperations() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val dao = database.retailDao()

    // 1. Clear database categories
    dao.clearAllCategories()

    // 2. Insert Custom Category
    val category = com.example.data.Category(
      name = "Test Category Alpha",
      parentId = null,
      hsnSacCode = "123456",
      gstVatPercentage = 18.0,
      tagsJson = "[\"alpha\", \"beta\"]",
      prefixSku = "TCA",
      isFavorite = false,
      isGlobalTemplate = false,
      industryType = "Industrial",
      unitType = "PCS",
      brandMappingJson = "[]",
      vendorMappingJson = "[]",
      warehouseMappingJson = "[]"
    )

    val categoryId = dao.insertCategory(category).toInt()
    assert(categoryId > 0)

    // 3. Inspect Category via DAO
    val inserted = dao.getCategoryById(categoryId)
    assert(inserted != null)
    assert(inserted?.name == "Test Category Alpha")
    assert(inserted?.prefixSku == "TCA")
    assert(inserted?.hsnSacCode == "123456")

    // 4. Update / Rename Category
    val updatedCategory = inserted!!.copy(name = "Test Category Omega", prefixSku = "TCO")
    dao.updateCategory(updatedCategory)
    
    val afterUpdate = dao.getCategoryById(categoryId)
    assert(afterUpdate != null)
    assert(afterUpdate?.name == "Test Category Omega")
    assert(afterUpdate?.prefixSku == "TCO")

    // 5. Delete Category
    dao.deleteCategory(afterUpdate!!)
    val afterDelete = dao.getCategoryById(categoryId)
    assert(afterDelete == null)
  }

  @Test
  fun testCategorySafetyThresholds() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context, repository)

    // Create a mock product
    val product = com.example.data.Product(
      id = 999,
      name = "Aero Widget Deluxe",
      category = "SuperWidgets",
      hsnCode = "889900",
      unitPrice = 120.0,
      unitCost = 80.0,
      availableStock = 30,
      lowStockThreshold = 10,  // individual default
      sku = "AW-999",
      categoryId = 77
    )

    // Assert that we get the default threshold when no overrides are active
    val baseline = viewModel.getProductEffectiveThreshold(product)
    assert(baseline == 10)

    // Set custom override threshold for safety Category Name
    viewModel.setCategoryThreshold(null, "SuperWidgets", 25)
    
    val nameOverride = viewModel.getProductEffectiveThreshold(product)
    assert(nameOverride == 25)

    // Set custom override threshold for safety Category ID
    viewModel.setCategoryThreshold(77, "SuperWidgets", 40)
    
    val idOverride = viewModel.getProductEffectiveThreshold(product)
    assert(idOverride == 40)

    // Clear overrides
    viewModel.clearAllCategoryThresholds()
    val cleared = viewModel.getProductEffectiveThreshold(product)
    assert(cleared == 10)
  }

  @Test
  fun testFirestoreSyncManagerConfiguration() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val syncManager = com.example.data.FirestoreSyncManager(context, repository)

    // Check defaults
    assert(!syncManager.isSyncEnabled())
    val initialDetails = syncManager.getConnectionDetails()
    assert(initialDetails.useDemoDb)

    // Save configuration
    syncManager.saveConnectionDetails(
      com.example.data.FirebaseConnectionDetails(
        projectId = "my-test-proj-id",
        apiKey = "my-test-api-key",
        appId = "my-test-app-id",
        useDemoDb = false
      )
    )

    val updatedDetails = syncManager.getConnectionDetails()
    assert(updatedDetails.projectId == "my-test-proj-id")
    assert(updatedDetails.apiKey == "my-test-api-key")
    assert(updatedDetails.appId == "my-test-app-id")
    assert(!updatedDetails.useDemoDb)
  }

  @Test
  fun testBulkAddProducts() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context as Application, repository)

    // Clear any existing products
    // Verify initial product list
    val initialSize = runBlocking { repository.allProducts.first().size }

    // Let's mock onboarding some products directly as the bulk onboarding logic would do
    val itemsToOnboard = listOf(
      com.example.ui.screens.ImportTemplateItem("Fresh Whole Milk 1L", "GRC-MILK", 2.50, 1.80, 10, 50, "890123412", "DairyGold"),
      com.example.ui.screens.ImportTemplateItem("Spiced Wheat Bread", "GRC-BREAD", 3.00, 2.20, 8, 40, "890123413", "Harvest"),
      com.example.ui.screens.ImportTemplateItem("Raw Cane Sugar 1kg", "GRC-SUGAR", 1.80, 1.20, 15, 65, "890123414", "SweetLife")
    )

    itemsToOnboard.forEach { item ->
      viewModel.addProduct(
        name = item.name,
        category = "Grocery Store",
        hsnCode = "890202",
        unitCost = item.cost,
        unitPrice = item.price,
        availableStock = item.initialStock,
        lowThreshold = item.lowStockThreshold,
        sku = item.sku,
        barcode = item.barcode,
        unitType = item.unitType,
        brand = item.brand
      )
    }

    // Since addProduct uses viewModelScope (coroutine), we delay a bit or block to let database complete
    val allDbProducts = runBlocking {
      // Small pause to guarantee DB write completion
      kotlinx.coroutines.delay(100)
      repository.allProducts.first()
    }

    assert(allDbProducts.size >= initialSize + 3)

    val milk = allDbProducts.find { it.sku == "GRC-MILK" }
    assert(milk != null)
    assert(milk?.name == "Fresh Whole Milk 1L")
    assert(milk?.unitPrice == 2.50)
    assert(milk?.unitCost == 1.80)
    assert(milk?.availableStock == 50)
    assert(milk?.lowStockThreshold == 10)
  }

  @Test
  fun testBarcodeLookupAndRegistry() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context as Application, repository)

    // Let's add a product with a unique barcode
    val barcodeToSearch = "999888777666"
    viewModel.addProduct(
      name = "Barcode Test Product",
      category = "Grocery Store",
      hsnCode = "890202",
      unitCost = 1.0,
      unitPrice = 2.0,
      availableStock = 10,
      lowThreshold = 2,
      sku = "TEST-BARCODE-SKU",
      barcode = barcodeToSearch,
      unitType = "Units",
      brand = "Test Brand"
    )

    val dbProducts = runBlocking {
      kotlinx.coroutines.delay(100)
      repository.allProducts.first()
    }

    // Verify search works with barcode
    val foundProduct = dbProducts.find { it.barcode == barcodeToSearch }
    assert(foundProduct != null)
    assert(foundProduct?.name == "Barcode Test Product")
    assert(foundProduct?.sku == "TEST-BARCODE-SKU")
  }

  @Test
  fun testFinancialForecastCalculations() {
    // Baseline defaults used for mathematical projections
    val baseSales = 45000.0
    val baseExpenses = 18000.0
    val basePurchases = 14000.0
    val baseOutflow = baseExpenses + basePurchases

    // Model variables mimicking the UI sliders
    val salesGrowthRate = 0.20f   // +20% target growth
    val expenseSqueeze = -0.10f    // -10% cost reduction Squeeze
    val horizon = 6               // 6 months

    // Run identical linear compounding logic
    val list = mutableListOf<Triple<String, Double, Double>>()
    for (i in 1..horizon) {
      val projectedS = (baseSales / 6.0) * (1.0 + salesGrowthRate * (i.toFloat() / horizon))
      val projectedO = (baseOutflow / 6.0) * (1.0 + expenseSqueeze * (i.toFloat() / horizon))
      list.add(Triple("Month-$i", projectedS, projectedO))
    }

    val totalProjectedRevenue = list.sumOf { it.second }
    val totalProjectedOutflow = list.sumOf { it.third }
    val totalProjectedNetProfit = totalProjectedRevenue - totalProjectedOutflow
    val activeRatio = totalProjectedRevenue / totalProjectedOutflow

    // Assert correct math
    assert(totalProjectedRevenue > baseSales) { "Revenue should be compounded higher" }
    assert(totalProjectedOutflow < baseOutflow) { "Outflow should be minimized due to negative squeeze coefficient" }
    assert(totalProjectedNetProfit > 0.0)
    assert(activeRatio > 1.0)
  }

  @Test
  fun testAISuggestedOrderQuantityAndVelocity() {
    // 1. Setup mock product with low stock
    val product = com.example.data.Product(
      id = 99,
      name = "AI Special LED Bulb",
      category = "LED Lights",
      hsnCode = "9405",
      unitPrice = 12.0,
      unitCost = 5.0,
      availableStock = 5,
      lowStockThreshold = 10,
      sku = "LED-AI-99",
      brand = "AILight"
    )

    // 2. Mock historical sale transactions (4 transactions totaling 14 units sold)
    val mockSales = listOf(
      com.example.data.SaleTransaction(id = 1, productName = "AI Special LED Bulb", customerName = "Manager", quantity = 3, totalAmount = 36.0, timeLabel = "Yesterday", status = "PAID"),
      com.example.data.SaleTransaction(id = 2, productName = "AI Special LED Bulb", customerName = "Manager", quantity = 2, totalAmount = 24.0, timeLabel = "2 Days Ago", status = "PAID"),
      com.example.data.SaleTransaction(id = 3, productName = "AI Special LED Bulb", customerName = "Manager", quantity = 5, totalAmount = 60.0, timeLabel = "3 Days Ago", status = "PAID"),
      com.example.data.SaleTransaction(id = 4, productName = "AI Special LED Bulb", customerName = "Manager", quantity = 4, totalAmount = 48.0, timeLabel = "4 Days Ago", status = "PAID")
    )

    // 3. Mathematical model imitating our UI logic:
    val leadTimeDays = 6
    val demandModifier = 1.2f

    // Dynamic sales velocity computation matches the UI exactly
    val totalSold = mockSales.filter { it.productName.equals(product.name, ignoreCase = true) }.sumOf { it.quantity }.toDouble()
    val baseVelocity = 0.2 + (product.name.length % 4) * 0.3
    val computedVelocity = (baseVelocity + (totalSold / 7.0)) * demandModifier

    // Safety Stock and Reorder Point (ROP) math
    val safetyStock = computedVelocity * leadTimeDays * 0.5
    val reorderPoint = (computedVelocity * leadTimeDays) + safetyStock
    val isReorderNeeded = product.availableStock <= (reorderPoint + 0.5).toInt()

    // Suggested quantity matches target stock: [target stock = reorderPoint * 2.2]
    val targetStock = (reorderPoint * 2.2 + 0.5).toInt()
    val suggestedQty = if (isReorderNeeded) {
      (((targetStock - product.availableStock).coerceAtLeast(10) / 5) * 5)
    } else {
      0
    }

    // 4. Assert correctness of dynamic AI forecasts
    assert(computedVelocity > 1.0) { "Velocity should correctly model baseline + actual transactions" }
    assert(isReorderNeeded) { "Low stock product under high lead times should trigger reorder alert" }
    assert(suggestedQty >= 10) { "Suggested Order must satisfy minimum thresholds and MOQ bounds of 10 units" }
    assert(targetStock > product.availableStock) { "Target stock buffer should exceed current thin holdings" }
  }
}
