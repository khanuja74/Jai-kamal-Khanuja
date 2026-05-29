package com.example.ui.screens

import java.util.Locale
import java.util.Date
import java.util.Calendar
import java.text.SimpleDateFormat
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import com.example.util.PdfReportGenerator
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.RetailViewModel
import kotlinx.coroutines.launch

// ==========================================================
// 1. PRODUCTS SCREEN
// ==========================================================
@Composable
fun ProductsScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Products Catalog, 1 = Category Manager
    
    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("📦 Goods Catalog", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("🌿 Category Hub", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        if (selectedSubTab == 0) {
            ProductsCatalogView(viewModel = viewModel)
        } else {
            CategoryManagerView(viewModel = viewModel)
        }
    }
}

@Composable
fun ProductsCatalogView(viewModel: RetailViewModel) {
    val focusManager = LocalFocusManager.current
    var showAddDialog by remember { mutableStateOf(false) }
    
    val products by viewModel.filteredProducts.collectAsState()
    val searchQuery by viewModel.productSearchQuery.collectAsState()
    val selectedFilter by viewModel.selectedProductFilter.collectAsState()
    
    val liveCategories by viewModel.categories.collectAsState()
    val productFilters = remember(liveCategories) {
        listOf("All Products", "Low Stock") + liveCategories.map { it.name }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Search & Filter Bar Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Search Input Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setProductSearchQuery(it) },
                    placeholder = { Text("Search products by name, SKU, or HSN...", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setProductSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                // Horizontal scrolling filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    productFilters.forEach { filter ->
                        val isSelected = selectedFilter.equals(filter, ignoreCase = true)
                        val chipBgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                        val chipTextColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(chipBgColor)
                                .clickable { viewModel.setProductFilter(filter) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter,
                                color = chipTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            
            // Products List
            if (products.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "📦",
                            fontSize = 48.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = "No Products Found",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try refining your search or add a new item into the inventory catalogue.",
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            viewModel = viewModel,
                            onEditClick = { /* Click Handled */ }
                        )
                    }
                    // Spacer for FAB height
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
        
        // Floating Action Button
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .testTag("add_product_fab"),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add new product icon", modifier = Modifier.size(32.dp))
        }
    }

    if (showAddDialog) {
        AddProductDialog(
            viewModel = viewModel,
            onDismiss = { showAddDialog = false },
            onSave = { name, category, hsn, cost, price, stock, lowThreshold, sku, barcode, unit, brand, corpId, warehouse, catId ->
                viewModel.addProduct(
                    name = name,
                    category = category,
                    hsnCode = hsn,
                    unitCost = cost,
                    unitPrice = price,
                    availableStock = stock,
                    lowThreshold = lowThreshold,
                    sku = sku,
                    barcode = barcode,
                    unitType = unit,
                    brand = brand,
                    vendorId = corpId,
                    warehouse = warehouse,
                    categoryId = catId
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    viewModel: RetailViewModel,
    onEditClick: () -> Unit
) {
    val isLowStock = product.availableStock <= product.lowStockThreshold
    val isCritical = product.availableStock <= (product.lowStockThreshold / 2).coerceAtLeast(3)
    
    // Status color and label properties
    val (statusLabel, statusBg, statusText) = when {
        isCritical -> Triple("Critical Stock", Color(0xFFFFDAD6), Color(0xFF93000A))
        isLowStock -> Triple("Low Stock", Color(0xFFCEE5FF), Color(0xFF001D33))
        else -> Triple("In Stock", Color(0xFF9DEEED), Color(0xFF002020))
    }
    
    val leftAccentColor = when {
        isCritical -> Color(0xFFBA1A1A)
        isLowStock -> Color(0xFF006A6A)
        else -> Color.Transparent
    }
    
    var showAdjustStockDialog by remember { mutableStateOf(false) }
    var showEditProductDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (leftAccentColor != Color.Transparent) {
                    drawRect(
                        color = leftAccentColor,
                        size = Size(4.dp.toPx(), size.height)
                    )
                }
            }
            .clickable { showAdjustStockDialog = true },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Category, Status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = product.category.uppercase(Locale.ROOT),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusLabel.uppercase(Locale.ROOT),
                        color = statusText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            // Name
            Text(
                text = product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(10.dp))
            
            // HSN and Unit Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "HSN/SAC", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = product.hsnCode.ifBlank { "N/A" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Unit Price", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = viewModel.formatCurrency(product.unitPrice),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            if (product.brand.isNotEmpty() || product.sku.isNotEmpty() || product.warehouse.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (product.sku.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("SKU: ${product.sku}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (product.brand.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(product.brand, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    if (product.warehouse.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFFEEE8), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("🏠 ${product.warehouse}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC24010))
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Available Stock & Action Edit button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Available Stock (${product.unitType})",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    val stockColor = when {
                        isCritical -> Color(0xFFBA1A1A)
                        isLowStock -> Color(0xFF006A6A)
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    
                    Text(
                        text = "${product.availableStock} Core",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = stockColor
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var showDeleteConfirm by remember { mutableStateOf(false) }

                    if (showDeleteConfirm) {
                        AlertDialog(
                            onDismissRequest = { showDeleteConfirm = false },
                            title = { Text("Delete Product?") },
                            text = { Text("Are you sure you want to remove ${product.name} from the inventory? This action is permanent.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.deleteProduct(product)
                                        showDeleteConfirm = false
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Delete", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteConfirm = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete product",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = { showEditProductDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit product details icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Button(
                        onClick = { showAdjustStockDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Add Stock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAdjustStockDialog) {
        Dialog(onDismissRequest = { showAdjustStockDialog = false }) {
            var adjustmentText by remember { mutableStateOf("10") }
            var isAdd by remember { mutableStateOf(true) }
            
            Card(
                modifier = Modifier.padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Adjust Inventory Levels", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(product.name, fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { isAdd = true },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("➕ Structure In", color = if (isAdd) Color.White else Color.Black)
                        }
                        Button(
                            onClick = { isAdd = false },
                            colors = ButtonDefaults.buttonColors(containerColor = if (!isAdd) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHigh),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("➖ Dispatch Out", color = if (!isAdd) Color.White else Color.Black)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = adjustmentText,
                        onValueChange = { adjustmentText = it },
                        label = { Text("Adjustment Quantity") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAdjustStockDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val amt = adjustmentText.toIntOrNull() ?: 0
                                if (amt > 0) {
                                    val newStock = if (isAdd) product.availableStock + amt else (product.availableStock - amt).coerceAtLeast(0)
                                    viewModel.updateProductStock(product, newStock)
                                }
                                showAdjustStockDialog = false
                            },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Confirm")
                        }
                    }
                }
            }
        }
    }

    if (showEditProductDialog) {
        EditProductDialog(
            product = product,
            viewModel = viewModel,
            onDismiss = { showEditProductDialog = false },
            onSave = { updatedPr ->
                viewModel.updateProduct(updatedPr)
                showEditProductDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(
    viewModel: RetailViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, Double, Int, Int, String, String, String, String, Int?, String, Int?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var hsnCode by remember { mutableStateOf("") }
    var unitCostText by remember { mutableStateOf("50.00") }
    var unitPriceText by remember { mutableStateOf("100.00") }
    var stockText by remember { mutableStateOf("10") }
    var lowThresholdText by remember { mutableStateOf("5") }
    
    // Advanced properties matching modern inventory guidelines
    var skuText by remember { mutableStateOf("") }
    var barcodeText by remember { mutableStateOf("") }
    var unitTypeText by remember { mutableStateOf("Units") }
    var brandText by remember { mutableStateOf("") }
    var warehouseText by remember { mutableStateOf("Primary Rack") }
    
    // Selected category state variables
    val categories by viewModel.categories.collectAsState()
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var customCategoryName by remember { mutableStateOf("") }
    
    // Selected vendor state variables
    val vendors by viewModel.vendors.collectAsState()
    var selectedVendorId by remember { mutableStateOf<Int?>(null) }
    var showVendorDropdown by remember { mutableStateOf(false) }

    var categoryExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showAiSuggestionDialog by remember { mutableStateOf(false) }

    // Auto-generate SKU when name changes
    LaunchedEffect(name, selectedCategoryId, brandText) {
        if (skuText.isBlank() && name.isNotBlank()) {
            val prefix = categories.find { it.id == selectedCategoryId }?.prefixSku?.ifBlank { "GEN" } ?: "GEN"
            val sanitizedName = name.take(3).uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
            val randomNum = (1000..9999).random()
            skuText = "${prefix}-${sanitizedName}-${randomNum}"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📦 New Catalog Item",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    IconButton(
                        onClick = { showAiSuggestionDialog = true },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    ) {
                        Text("✨", fontSize = 16.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product / Material Name") },
                    placeholder = { Text("e.g. Copper Wire Coil 1.5mm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Searchable Category Dropdown Picker
                Column(modifier = Modifier.fillMaxWidth()) {
                    SearchableCategoryDropdown(
                        viewModel = viewModel,
                        selectedCategoryId = selectedCategoryId,
                        onCategorySelected = { cat ->
                            selectedCategoryId = cat.id
                            customCategoryName = ""
                            if (hsnCode.isBlank() && cat.hsnSacCode.isNotEmpty()) {
                                hsnCode = cat.hsnSacCode
                            }
                        },
                        onClearSelection = {
                            selectedCategoryId = null
                            customCategoryName = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Product Category"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = hsnCode,
                    onValueChange = { hsnCode = it },
                    label = { Text("HSN / SAC Code") },
                    placeholder = { Text("e.g. 8544 or 4920") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Brand, SKU, and Barcode layout block
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brandText,
                        onValueChange = { brandText = it },
                        label = { Text("Brand") },
                        placeholder = { Text("e.g. Finolex") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitTypeText,
                        onValueChange = { unitTypeText = it },
                        label = { Text("Unit (Kg/M/Metres)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = skuText,
                        onValueChange = { skuText = it },
                        label = { Text("SKU Number") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = barcodeText,
                        onValueChange = { barcodeText = it },
                        label = { Text("UPC Barcode") },
                        placeholder = { Text("Optional") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitCostText,
                        onValueChange = { unitCostText = it },
                        label = { Text("Unit Cost") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitPriceText,
                        onValueChange = { unitPriceText = it },
                        label = { Text("Selling Price") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Initial Stock") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowThresholdText,
                        onValueChange = { lowThresholdText = it },
                        label = { Text("Low Alert Level") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Supplier & Warehouse Picker
                OutlinedTextField(
                    value = warehouseText,
                    onValueChange = { warehouseText = it },
                    label = { Text("Warehouse Rack / Bin location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Select Primary Vendor / Supplier", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val currentVendorText = vendors.find { it.id == selectedVendorId }?.name ?: "Tap to associate Vendor..."
                        OutlinedButton(
                            onClick = { showVendorDropdown = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(currentVendorText, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown icon")
                            }
                        }
                        
                        DropdownMenu(
                            expanded = showVendorDropdown,
                            onDismissRequest = { showVendorDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            vendors.forEach { vnd ->
                                DropdownMenuItem(
                                    text = { Text("${vnd.name} (${vnd.phone})") },
                                    onClick = {
                                        selectedVendorId = vnd.id
                                        showVendorDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val catVal = if (selectedCategoryId != null) {
                                categories.find { it.id == selectedCategoryId }?.name ?: "GENERAL"
                            } else {
                                customCategoryName.ifBlank { "GENERAL" }
                            }

                            if (name.isBlank()) {
                                errorMsg = "Product name is required."
                                return@Button
                            }
                            val cost = unitCostText.toDoubleOrNull() ?: 0.0
                            val price = unitPriceText.toDoubleOrNull() ?: 0.0
                            val stock = stockText.toIntOrNull() ?: 0
                            val lowThreshold = lowThresholdText.toIntOrNull() ?: 2
                            
                            onSave(
                                name,
                                catVal,
                                hsnCode,
                                cost,
                                price,
                                stock,
                                lowThreshold,
                                skuText.ifBlank { "SKU-" + (1000..9999).random() },
                                barcodeText,
                                unitTypeText,
                                brandText,
                                selectedVendorId,
                                warehouseText,
                                selectedCategoryId
                            )
                        },
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Record Entry")
                    }
                }
            }
        }
    }

    if (showAiSuggestionDialog) {
        AiClassifierSuggestionsDialog(
            viewModel = viewModel,
            productName = name,
            onDismiss = { showAiSuggestionDialog = false },
            onCategorySelected = { matchedCatName, matchedHsn, matchedGst ->
                val matched = categories.find { it.name.equals(matchedCatName, ignoreCase = true) }
                if (matched != null) {
                    selectedCategoryId = matched.id
                    customCategoryName = ""
                    if (hsnCode.isBlank()) {
                        hsnCode = matched.hsnSacCode
                    }
                } else {
                    viewModel.addCategory(
                        name = matchedCatName,
                        hsnSacCode = matchedHsn,
                        gstVatPercentage = matchedGst,
                        industryType = "AI Mapped"
                    )
                    customCategoryName = matchedCatName
                    selectedCategoryId = null
                    if (hsnCode.isBlank()) {
                        hsnCode = matchedHsn
                    }
                }
                showAiSuggestionDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProductDialog(
    product: Product,
    viewModel: RetailViewModel,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(product.name) }
    var hsnCode by remember { mutableStateOf(product.hsnCode) }
    var unitCostText by remember { mutableStateOf(product.unitCost.toString()) }
    var unitPriceText by remember { mutableStateOf(product.unitPrice.toString()) }
    var stockText by remember { mutableStateOf(product.availableStock.toString()) }
    var lowThresholdText by remember { mutableStateOf(product.lowStockThreshold.toString()) }
    
    var skuText by remember { mutableStateOf(product.sku) }
    var barcodeText by remember { mutableStateOf(product.barcode) }
    var unitTypeText by remember { mutableStateOf(product.unitType) }
    var brandText by remember { mutableStateOf(product.brand) }
    var warehouseText by remember { mutableStateOf(product.warehouse) }
    
    val categories by viewModel.categories.collectAsState()
    var selectedCategoryId by remember { mutableStateOf<Int?>(product.categoryId) }
    var customCategoryName by remember { mutableStateOf("") }
    
    val vendors by viewModel.vendors.collectAsState()
    var selectedVendorId by remember { mutableStateOf<Int?>(product.vendorId) }
    var showVendorDropdown by remember { mutableStateOf(false) }

    var categoryExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "⚙️ Modify Catalog Entry",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product / Material Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Searchable Category Dropdown Picker
                Column(modifier = Modifier.fillMaxWidth()) {
                    SearchableCategoryDropdown(
                        viewModel = viewModel,
                        selectedCategoryId = selectedCategoryId,
                        onCategorySelected = { cat ->
                            selectedCategoryId = cat.id
                            customCategoryName = ""
                            if (hsnCode.isBlank() && cat.hsnSacCode.isNotEmpty()) {
                                hsnCode = cat.hsnSacCode
                            }
                        },
                        onClearSelection = {
                            selectedCategoryId = null
                            customCategoryName = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Product Category"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = hsnCode,
                    onValueChange = { hsnCode = it },
                    label = { Text("HSN Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brandText,
                        onValueChange = { brandText = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitTypeText,
                        onValueChange = { unitTypeText = it },
                        label = { Text("Unit Type") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = skuText,
                        onValueChange = { skuText = it },
                        label = { Text("SKU Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = barcodeText,
                        onValueChange = { barcodeText = it },
                        label = { Text("Barcode") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitCostText,
                        onValueChange = { unitCostText = it },
                        label = { Text("Unit Cost") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitPriceText,
                        onValueChange = { unitPriceText = it },
                        label = { Text("Selling Price") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Units in Stock") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowThresholdText,
                        onValueChange = { lowThresholdText = it },
                        label = { Text("Low alert") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = warehouseText,
                    onValueChange = { warehouseText = it },
                    label = { Text("Warehouse Location / Rack ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Select vendor", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val currentVendorText = vendors.find { it.id == selectedVendorId }?.name ?: "None"
                        OutlinedButton(
                            onClick = { showVendorDropdown = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(currentVendorText, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown icon")
                            }
                        }
                        
                        DropdownMenu(
                            expanded = showVendorDropdown,
                            onDismissRequest = { showVendorDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            vendors.forEach { vnd ->
                                DropdownMenuItem(
                                    text = { Text("${vnd.name}") },
                                    onClick = {
                                        selectedVendorId = vnd.id
                                        showVendorDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val catVal = if (selectedCategoryId != null) {
                                categories.find { it.id == selectedCategoryId }?.name ?: product.category
                            } else {
                                product.category
                            }

                            if (name.isBlank()) {
                                errorMsg = "Product name is required."
                                return@Button
                            }
                            val cost = unitCostText.toDoubleOrNull() ?: product.unitCost
                            val price = unitPriceText.toDoubleOrNull() ?: product.unitPrice
                            val stock = stockText.toIntOrNull() ?: product.availableStock
                            val lowThreshold = lowThresholdText.toIntOrNull() ?: product.lowStockThreshold
                            
                            onSave(
                                product.copy(
                                    name = name,
                                    category = catVal,
                                    hsnCode = hsnCode,
                                    unitCost = cost,
                                    unitPrice = price,
                                    availableStock = stock,
                                    lowStockThreshold = lowThreshold,
                                    sku = skuText,
                                    barcode = barcodeText,
                                    unitType = unitTypeText,
                                    brand = brandText,
                                    vendorId = selectedVendorId,
                                    warehouse = warehouseText,
                                    categoryId = selectedCategoryId
                                )
                            )
                        },
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }
}

data class CategorySuggestionParsed(
    val name: String,
    val hsn: String,
    val gst: Double,
    val reason: String
)

fun parseCategorySuggestion(text: String): CategorySuggestionParsed? {
    if (text.isBlank() || text == "AI is thinking...") return null
    try {
        var categoryName = ""
        var hsn = ""
        var gst = 18.0
        var reason = ""
        
        val parts = text.split(",")
        parts.forEach { part ->
            val trimmed = part.trim()
            when {
                trimmed.startsWith("Category:", ignoreCase = true) -> {
                    categoryName = trimmed.substringAfter("Category:").trim()
                }
                trimmed.startsWith("HSN:", ignoreCase = true) -> {
                    hsn = trimmed.substringAfter("HSN:").trim()
                }
                trimmed.startsWith("GST:", ignoreCase = true) -> {
                    val gstStr = trimmed.substringAfter("GST:").trim().removeSuffix("%")
                    gst = gstStr.toDoubleOrNull() ?: 18.0
                }
                trimmed.startsWith("Reason:", ignoreCase = true) -> {
                    reason = trimmed.substringAfter("Reason:").trim()
                }
            }
        }
        if (categoryName.isNotEmpty()) {
            return CategorySuggestionParsed(categoryName, hsn, gst, reason)
        }
    } catch (e: Exception) {
        // Fallback or ignore
    }
    return null
}

// ==========================================================
//🌿 DYNAMIC HYBRID CATEGORY HUB COMPOSABLE
// ==========================================================
@Composable
fun CategoryManagerView(viewModel: RetailViewModel) {
    val categories by viewModel.categories.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterIndustry by remember { mutableStateOf("All") }
    var selectedCategoryForEdit by remember { mutableStateOf<Category?>(null) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    
    val industries = remember(categories) {
        listOf("All") + categories.map { it.industryType }.distinct().sorted()
    }

    val filteredList = remember(categories, searchQuery, selectedFilterIndustry) {
        categories.filter { cat ->
            val matchSearch = cat.name.contains(searchQuery, ignoreCase = true) ||
                    cat.tagsJson.contains(searchQuery, ignoreCase = true) ||
                    cat.industryType.contains(searchQuery, ignoreCase = true) ||
                    cat.hsnSacCode.contains(searchQuery, ignoreCase = true)
            val matchIndustry = selectedFilterIndustry == "All" || cat.industryType.equals(selectedFilterIndustry, ignoreCase = true)
            matchSearch && matchIndustry
        }
    }

    var aiScoutInput by remember { mutableStateOf("") }
    val aiSuggestionText by viewModel.aiCategorySuggestion.collectAsState()
    val isSearchingSuggestions = aiSuggestionText == "AI is thinking..."

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // AI suggestions banner or trigger
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("✨ Gemini Hybrid AI Category Generator", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Enter a business niche, industry, or product line, and let Gemini automatically parse and suggest categories with correct HSN and tax mappings.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = aiScoutInput,
                        onValueChange = { aiScoutInput = it },
                        placeholder = { Text("e.g. Solar inverters, LED spotlights...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    
                    Button(
                        onClick = {
                            if (aiScoutInput.isNotBlank()) {
                                viewModel.getCategorySuggestionFromAi(aiScoutInput)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isSearchingSuggestions && aiScoutInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        if (isSearchingSuggestions) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("⚡ AI Scout", fontSize = 11.sp)
                        }
                    }
                }
                
                if (aiSuggestionText != null && aiSuggestionText != "AI is thinking...") {
                    Spacer(modifier = Modifier.height(10.dp))
                    val parsed = parseCategorySuggestion(aiSuggestionText ?: "")
                    if (parsed != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("💡 AI Recommendation:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Suggested Name: ${parsed.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Recommended HSN Code: ${parsed.hsn}", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                Text("Mapped GST rate: ${parsed.gst}%", fontSize = 11.sp)
                                Text("Classification logic: ${parsed.reason}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.addCategory(
                                                name = parsed.name,
                                                hsnSacCode = parsed.hsn,
                                                gstVatPercentage = parsed.gst,
                                                industryType = "AI Mapped"
                                            )
                                            viewModel.clearCategorySuggestion()
                                            aiScoutInput = ""
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Accept & Save", fontSize = 10.sp)
                                    }
                                    TextButton(
                                        onClick = { viewModel.clearCategorySuggestion() },
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Ignore", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "AI Response: $aiSuggestionText",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showCreateCategoryDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("➕ Custom Category", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showMergeDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("🔗 Merge Categories", fontSize = 11.sp)
                    }
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search categories by tag, alias, keyword or industry...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal scrolling industry filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            industries.forEach { ind ->
                val isSel = selectedFilterIndustry == ind
                FilterChip(
                    selected = isSel,
                    onClick = { selectedFilterIndustry = ind },
                    label = { Text(ind, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Categories Listing Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Registered Categories (${filteredList.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(
                "Favorites Star",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Category items
        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Zero matching structural categories. Try resetting search constraints.", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredList, key = { it.id }) { cat ->
                    val hasParent = cat.parentId != null
                    val parentName = if (hasParent) {
                        categories.find { it.id == cat.parentId }?.name?.let { "Part of: $it" } ?: ""
                    } else {
                        "Top-level Category"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
                        border = BorderStroke(1.dp, if (cat.isFavorite) MaterialTheme.colorScheme.primary else Color.Transparent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    if (cat.isFavorite) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("⭐", fontSize = 11.sp)
                                    }
                                }
                                
                                Text(
                                    text = "${cat.industryType.uppercase(Locale.ROOT)} | HSN Code: ${cat.hsnSacCode}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                if (parentName.isNotEmpty()) {
                                    Text(
                                        text = parentName,
                                        fontSize = 10.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (cat.tagsJson.isNotBlank() && cat.tagsJson != "[]") {
                                    Text(
                                        text = "Metadata: " + cat.tagsJson,
                                        fontSize = 10.sp,
                                        color = Color.Gray,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { viewModel.updateCategory(cat.copy(isFavorite = !cat.isFavorite)) }) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Favorite star and tag toggle",
                                        tint = if (cat.isFavorite) Color(0xFFFFB300) else Color.LightGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                
                                IconButton(onClick = { selectedCategoryForEdit = cat }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit category parameters",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete this structural category",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCategoryDialog) {
        AddEditCategoryDialog(
            viewModel = viewModel,
            onDismiss = { showCreateCategoryDialog = false }
        )
    }

    if (selectedCategoryForEdit != null) {
        AddEditCategoryDialog(
            viewModel = viewModel,
            category = selectedCategoryForEdit,
            onDismiss = { selectedCategoryForEdit = null }
        )
    }

    if (showMergeDialog) {
        MergeCategoriesDialog(
            viewModel = viewModel,
            onDismiss = { showMergeDialog = false }
        )
    }
}

//Dialog for managing direct custom categories
@Composable
fun AddEditCategoryDialog(
    viewModel: RetailViewModel,
    category: Category? = null,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(category?.name ?: "") }
    var selectedParentId by remember { mutableStateOf<Int?>(category?.parentId) }
    var selectedIndustry by remember { mutableStateOf(category?.industryType ?: "Electronics") }
    var hsnCode by remember { mutableStateOf(category?.hsnSacCode ?: "") }
    var skuPrefix by remember { mutableStateOf(category?.prefixSku ?: "") }
    var tags by remember { mutableStateOf(category?.tagsJson ?: "") }

    val categories by viewModel.categories.collectAsState()
    var categoriesExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val coreIndustries = listOf(
        "Electronics", "Electrical", "Wires & Cables", "Switches & Sockets",
        "LED Lights", "Panels & MCBs", "Industrial Electricals", "Home Appliances",
        "Mobiles & Accessories", "Computers & Networking", "Fashion", "Grocery",
        "Furniture", "Hardware", "Plumbing", "Building Materials", "Automobile Parts",
        "Stationery", "Packaging", "Cosmetics", "Restaurant Supplies"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = if (category == null) "🌿 Create Custom Category" else "⚙️ Modify Dynamic Category",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Fiber Optic Cables") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Parent category dropdown
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Parent Category (Hierarchical tree mapping)", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val selText = categories.find { it.id == selectedParentId }?.name ?: "None [Main Node]"
                        OutlinedButton(
                            onClick = { categoriesExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(selText, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown indicator")
                            }
                        }
                        DropdownMenu(
                            expanded = categoriesExpanded,
                            onDismissRequest = { categoriesExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("None [Primary Node]") },
                                onClick = {
                                    selectedParentId = null
                                    categoriesExpanded = false
                                }
                            )
                            categories.forEach { c ->
                                if (c.id != category?.id) {
                                    DropdownMenuItem(
                                        text = { Text(c.name) },
                                        onClick = {
                                            selectedParentId = c.id
                                            categoriesExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Industry selection Flow list
                Text("Select Master Industry Classification", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    coreIndustries.forEach { ind ->
                        val isMatched = selectedIndustry.equals(ind, ignoreCase = true)
                        FilterChip(
                            selected = isMatched,
                            onClick = { selectedIndustry = ind },
                            label = { Text(ind, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = hsnCode,
                    onValueChange = { hsnCode = it },
                    label = { Text("Recommended HSN Code (GST Reference)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = skuPrefix,
                    onValueChange = { skuPrefix = it },
                    label = { Text("Custom SKU Prefix (3-4 digits)") },
                    placeholder = { Text("e.g. FOC for Fiber Cables") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags, Keywords & Aliases (comma-separated)") },
                    placeholder = { Text("cables, structural, power-core, fiber") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                errorMsg = "Name cannot be left blank."
                                return@Button
                            }
                            if (category == null) {
                                viewModel.addCategory(
                                    name = name,
                                    parentId = selectedParentId,
                                    industryType = selectedIndustry,
                                    hsnSacCode = hsnCode,
                                    prefixSku = skuPrefix,
                                    tagsJson = tags
                                )
                            } else {
                                viewModel.updateCategory(
                                    category.copy(
                                        name = name,
                                        parentId = selectedParentId,
                                        industryType = selectedIndustry,
                                        hsnSacCode = hsnCode,
                                        prefixSku = skuPrefix,
                                        tagsJson = tags
                                    )
                                )
                            }
                            onDismiss()
                        },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Save Category")
                    }
                }
            }
        }
    }
}

// Dialog for merging Category references safely
@Composable
fun MergeCategoriesDialog(
    viewModel: RetailViewModel,
    onDismiss: () -> Unit
) {
    val categories by viewModel.categories.collectAsState()
    var srcCategoryId by remember { mutableStateOf<Int?>(null) }
    var destCategoryId by remember { mutableStateOf<Int?>(null) }
    
    var srcExpanded by remember { mutableStateOf(false) }
    var destExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("🔗 Merge Aliased Categories", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Safely re-associate all products from the Source category to the Target category, then delete the obsolete Source row.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Source Category
                Text("Source (Obsolete Node row)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    val selSrcText = categories.find { it.id == srcCategoryId }?.name ?: "Tap to select obsolete Category..."
                    OutlinedButton(onClick = { srcExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selSrcText, color = MaterialTheme.colorScheme.onSurface)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        }
                    }
                    DropdownMenu(expanded = srcExpanded, onDismissRequest = { srcExpanded = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                srcCategoryId = c.id
                                srcExpanded = false
                            })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Destination Category
                Text("Target Target (Target classification mapping)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    val selDestText = categories.find { it.id == destCategoryId }?.name ?: "Tap to select target Category..."
                    OutlinedButton(onClick = { destExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(selDestText, color = MaterialTheme.colorScheme.onSurface)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        }
                    }
                    DropdownMenu(expanded = destExpanded, onDismissRequest = { destExpanded = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                destCategoryId = c.id
                                destExpanded = false
                            })
                        }
                    }
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (srcCategoryId == null || destCategoryId == null) {
                                errorMsg = "Please designate both categories."
                                return@Button
                            }
                            if (srcCategoryId == destCategoryId) {
                                errorMsg = "Cannot merge a category into itself."
                                return@Button
                            }
                            viewModel.mergeCategories(srcCategoryId!!, destCategoryId!!)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Merge & Consolidate")
                    }
                }
            }
        }
    }
}

// Dialog displaying real-time AI suggestions matches
@Composable
fun AiClassifierSuggestionsDialog(
    viewModel: RetailViewModel,
    productName: String,
    onDismiss: () -> Unit,
    onCategorySelected: (String, String, Double) -> Unit
) {
    val aiSuggestionState by viewModel.aiCategorySuggestion.collectAsState()
    val isSearchingSuggestions = aiSuggestionState == "AI is thinking..."

    LaunchedEffect(productName) {
        if (productName.isNotBlank()) {
            viewModel.getCategorySuggestionFromAi(productName)
        }
    }

    Dialog(onDismissRequest = {
        viewModel.clearCategorySuggestion()
        onDismiss()
    }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "✨ Gemini Hybrid Classification",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Analyzing '$productName' to recommend optimal category classification, HSN codes, and taxation templates.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                if (isSearchingSuggestions || aiSuggestionState == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Querying Gemini Intelligence...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    val parsed = parseCategorySuggestion(aiSuggestionState ?: "")
                    if (parsed != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCategorySelected(parsed.name, parsed.hsn, parsed.gst)
                                    viewModel.clearCategorySuggestion()
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        parsed.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text("${parsed.gst}% GST", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Text(
                                    "Recommended HSN Code: ${parsed.hsn}",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                Spacer(modifier = Modifier.height(6.dp))
                                
                                Text(
                                    parsed.reason,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Apply and Register",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = "Apply icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Offline fallback is active or parsing error. Raw: $aiSuggestionState",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        viewModel.clearCategorySuggestion()
                        onDismiss()
                    }) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}


class SalesFormItem(
    val id: String = java.util.UUID.randomUUID().toString()
) {
    var selectedProduct by mutableStateOf<Product?>(null)
    var productName by mutableStateOf("")
    var hsnCode by mutableStateOf("")
    var quantity by mutableStateOf("1")
    var unitPrice by mutableStateOf("0.0")
    var gstRate by mutableStateOf("18.0")
    var discountAmount by mutableStateOf("0.0")
    var availableStock by mutableStateOf(0)
    var isDropdownExpanded by mutableStateOf(false)

    val rowSubtotalBeforeDiscount: Double
        get() = (unitPrice.toDoubleOrNull() ?: 0.0) * (quantity.toIntOrNull() ?: 0)

    val rowDiscountAmount: Double
        get() = discountAmount.toDoubleOrNull() ?: 0.0

    val rowNetPrice: Double
        get() = (rowSubtotalBeforeDiscount - rowDiscountAmount).coerceAtLeast(0.0)

    val rowTaxAmount: Double
        get() = rowNetPrice * ((gstRate.toDoubleOrNull() ?: 18.0) / 100.0)

    val rowFinalAmount: Double
        get() = rowNetPrice + rowTaxAmount
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesTableRowCard(
    index: Int,
    row: SalesFormItem,
    products: List<Product>,
    categories: List<Category>,
    onRemove: () -> Unit,
    formatCurrency: (Double) -> String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("sales_form_row_$index"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Product Line Item",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove Item Row",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            var showProdMenu by remember { mutableStateOf(false) }
            val filteredProds = remember(row.productName, products) {
                if (row.productName.isBlank()) {
                    products
                } else {
                    products.filter { it.name.contains(row.productName, ignoreCase = true) }
                }
            }
            
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = row.productName,
                    onValueChange = {
                        row.productName = it
                        showProdMenu = true
                        
                        val exactMatch = products.find { p -> p.name.equals(it, ignoreCase = true) }
                        if (exactMatch != null) {
                            row.selectedProduct = exactMatch
                            row.hsnCode = exactMatch.hsnCode
                            row.unitPrice = exactMatch.unitPrice.toString()
                            row.availableStock = exactMatch.availableStock
                            
                            val catMatch = categories.find { c -> c.name.equals(exactMatch.category, ignoreCase = true) }
                            row.gstRate = (catMatch?.gstVatPercentage ?: 18.0).toString()
                        } else {
                            row.selectedProduct = null
                        }
                    },
                    label = { Text("Product Name *") },
                    placeholder = { Text("Type to search items...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showProdMenu = !showProdMenu }, modifier = Modifier.size(24.dp)) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Toggle Products"
                            )
                        }
                    }
                )
                
                DropdownMenu(
                    expanded = showProdMenu,
                    onDismissRequest = { showProdMenu = false },
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .heightIn(max = 240.dp)
                ) {
                    if (filteredProds.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No matching products found", fontSize = 12.sp, color = Color.Gray) },
                            onClick = {}
                        )
                    } else {
                        filteredProds.take(6).forEach { prod ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = "Price: ${formatCurrency(prod.unitPrice)} | Stock: ${prod.availableStock} | SKU: ${prod.sku}",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                    }
                                },
                                onClick = {
                                    row.selectedProduct = prod
                                    row.productName = prod.name
                                    row.hsnCode = prod.hsnCode
                                    row.unitPrice = prod.unitPrice.toString()
                                    row.availableStock = prod.availableStock
                                    
                                    val catMatch = categories.find { c -> c.name.equals(prod.category, ignoreCase = true) }
                                    row.gstRate = (catMatch?.gstVatPercentage ?: 18.0).toString()
                                    
                                    showProdMenu = false
                                }
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = row.hsnCode,
                    onValueChange = { row.hsnCode = it },
                    label = { Text("HSN") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                
                OutlinedTextField(
                    value = row.quantity,
                    onValueChange = { row.quantity = it },
                    label = { Text("Qty") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                
                OutlinedTextField(
                    value = row.unitPrice,
                    onValueChange = { row.unitPrice = it },
                    label = { Text("Price") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = row.gstRate,
                    onValueChange = { row.gstRate = it },
                    label = { Text("GST %") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                
                OutlinedTextField(
                    value = row.discountAmount,
                    onValueChange = { row.discountAmount = it },
                    label = { Text("Flat Disc") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val enteredQty = row.quantity.toIntOrNull() ?: 1
                val isStockAlert = row.availableStock <= 0 || enteredQty > row.availableStock
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isStockAlert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Stock: ${row.availableStock}",
                            color = if (isStockAlert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isStockAlert && row.selectedProduct != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "⚠️ Low Stock",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tax Amt", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatCurrency(row.rowTaxAmount),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Item Total", fontSize = 8.sp, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = formatCurrency(row.rowFinalAmount),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MultiSalesEntryBuilder(
    viewModel: RetailViewModel,
    invoiceNo: String,
    invoiceType: String,
    onInvoiceTypeChange: (String) -> Unit,
    billingPhone: String,
    onBillingPhoneChange: (String) -> Unit,
    billingEmail: String,
    onBillingEmailChange: (String) -> Unit,
    billingAddress: String,
    onBillingAddressChange: (String) -> Unit,
    billingGstin: String,
    onBillingGstinChange: (String) -> Unit,
    shippingAddress: String,
    onShippingAddressChange: (String) -> Unit,
    dueDate: String,
    onDueDateChange: (String) -> Unit,
    invoiceNotes: String,
    onInvoiceNotesChange: (String) -> Unit,
    selectedBillCustomer: Customer?,
    onCustomerSelected: (Customer?) -> Unit,
    salesRows: SnapshotStateList<SalesFormItem>,
    isInterstate: Boolean,
    onInterstateChange: (Boolean) -> Unit,
    customerNameSearch: String,
    onCustomerNameSearchChange: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    products: List<Product>,
    customers: List<Customer>,
    categories: List<Category>
) {
    var paymentMethod by remember { mutableStateOf("CASH") }
    var paymentStatus by remember { mutableStateOf("PAID") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "⚡ Real-time Multi-Sales Entry",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Doc Ref: $invoiceNo",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClose) {
                        Text("❌", fontSize = 16.sp)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 8.dp))
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("👥", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Customer & Billing Ledger", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        var showCustomerMenu by remember { mutableStateOf(false) }
                        val filteredCustomers = remember(customerNameSearch, customers) {
                            customers.filter { it.name.contains(customerNameSearch, ignoreCase = true) }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = customerNameSearch,
                                onValueChange = {
                                    onCustomerNameSearchChange(it)
                                    showCustomerMenu = true

                                    val match = customers.find { c -> c.name.equals(it, ignoreCase = true) }
                                    if (match != null) {
                                        onCustomerSelected(match)
                                        onBillingPhoneChange(match.phone)
                                        onBillingEmailChange(match.email)
                                        onBillingAddressChange(match.address.ifBlank { match.notes })
                                        onBillingGstinChange(match.gstin)
                                    } else {
                                        onCustomerSelected(null)
                                    }
                                },
                                label = { Text("Customer Name *") },
                                placeholder = { Text("Search or type custom client...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { showCustomerMenu = !showCustomerMenu }) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Toggle Customers"
                                        )
                                    }
                                }
                            )

                            DropdownMenu(
                                expanded = showCustomerMenu,
                                onDismissRequest = { showCustomerMenu = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .heightIn(max = 240.dp)
                            ) {
                                if (filteredCustomers.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("+ Use typed custom customer: $customerNameSearch", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                        onClick = { showCustomerMenu = false }
                                    )
                                } else {
                                    filteredCustomers.take(5).forEach { c ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(c.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text("Phone: ${c.phone} | Category: ${c.category}", fontSize = 11.sp, color = Color.Gray)
                                                }
                                            },
                                            onClick = {
                                                onCustomerSelected(c)
                                                onCustomerNameSearchChange(c.name)
                                                onBillingPhoneChange(c.phone)
                                                onBillingEmailChange(c.email)
                                                onBillingAddressChange(c.address.ifBlank { c.notes })
                                                onBillingGstinChange(c.gstin)
                                                showCustomerMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = billingPhone,
                                onValueChange = onBillingPhoneChange,
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = billingGstin,
                                onValueChange = onBillingGstinChange,
                                label = { Text("GSTIN / VAT ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = billingAddress,
                            onValueChange = onBillingAddressChange,
                            label = { Text("Billing Address") },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📄", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Document Details", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var showTypeMenu by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = invoiceType,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Invoice Type") },
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = {
                                        IconButton(onClick = { showTypeMenu = true }) {
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Select type")
                                        }
                                    }
                                )
                                DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
                                    listOf("Tax Invoice", "GST Invoice", "Estimate", "Credit Note", "Debit Note").forEach { type ->
                                        DropdownMenuItem(
                                            text = { Text(type) },
                                            onClick = {
                                                onInvoiceTypeChange(type)
                                                showTypeMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = dueDate,
                                onValueChange = onDueDateChange,
                                label = { Text("Due Date") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Interstate Transaction", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Charges flat IGST outer state instead of split CGST/SGST", fontSize = 10.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = isInterstate,
                                onCheckedChange = onInterstateChange
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Product Line Items (${salesRows.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Real-time Calc",
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            itemsIndexed(salesRows) { index, rowItem ->
                SalesTableRowCard(
                    index = index,
                    row = rowItem,
                    products = products,
                    categories = categories,
                    onRemove = {
                        if (salesRows.size > 1) {
                            salesRows.removeAt(index)
                        } else {
                            salesRows[0] = SalesFormItem()
                        }
                    },
                    formatCurrency = { amt -> viewModel.formatCurrency(amt) }
                )
            }

            item {
                OutlinedButton(
                    onClick = {
                        salesRows.add(SalesFormItem())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("add_sales_row_btn"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Item Row")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("➕ Add Product Item Row", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("📝 Notes & Terms conditions", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = invoiceNotes,
                            onValueChange = onInvoiceNotesChange,
                            placeholder = { Text("Warranty details, Bank details, payments timeline...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            maxLines = 3
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            shape = RoundedCornerShape(0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                val rowSubtotalsSum = salesRows.sumOf { it.rowSubtotalBeforeDiscount }
                val rowDiscountsSum = salesRows.sumOf { it.rowDiscountAmount }
                val totalGstAmt = salesRows.sumOf { it.rowTaxAmount }
                val finalGrandAmt = salesRows.sumOf { it.rowFinalAmount }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Items Subtotal:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(viewModel.formatCurrency(rowSubtotalsSum), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Total Discounts:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("- " + viewModel.formatCurrency(rowDiscountsSum), fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Total Tax (GST):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(viewModel.formatCurrency(totalGstAmt), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Spacer(modifier = Modifier.width(36.dp))

                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.1f)) {
                        Text("GRAND TOTAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = viewModel.formatCurrency(finalGrandAmt),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.testTag("sales_invoice_sticky_grand_total")
                        )

                        if (isInterstate) {
                            Text("IGST Outer State: ${viewModel.formatCurrency(totalGstAmt)}", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = Color.Gray)
                        } else {
                            Text("CGST Split (50%): ${viewModel.formatCurrency(totalGstAmt/2)}", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = Color.Gray)
                            Text("SGST Split (50%): ${viewModel.formatCurrency(totalGstAmt/2)}", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = Color.Gray)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var showPayMethodMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = paymentMethod,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Route") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { showPayMethodMenu = true }) {
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenu(expanded = showPayMethodMenu, onDismissRequest = { showPayMethodMenu = false }) {
                            listOf("CASH", "UPI", "CARD", "BANK_TRANSFER").forEach { m ->
                                DropdownMenuItem(text = { Text(m) }, onClick = { paymentMethod = m; showPayMethodMenu = false })
                            }
                        }
                    }

                    var showPayStatusMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = paymentStatus,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Ledger Status") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { showPayStatusMenu = true }) {
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenu(expanded = showPayStatusMenu, onDismissRequest = { showPayStatusMenu = false }) {
                            listOf("PAID", "DUE", "PARTIAL").forEach { s ->
                                DropdownMenuItem(text = { Text(s) }, onClick = { paymentStatus = s; showPayStatusMenu = false })
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val isSaveEnabled = salesRows.isNotEmpty() && salesRows.any { it.productName.isNotBlank() }

                Button(
                    onClick = {
                        val validRows = salesRows.filter { it.productName.isNotBlank() }
                        val invoiceItems = validRows.mapIndexed { idx, row ->
                            val tax = row.rowTaxAmount
                            val cgstVal = if (isInterstate) 0.0 else tax / 2.0
                            val sgstVal = if (isInterstate) 0.0 else tax / 2.0
                            val igstVal = if (isInterstate) tax else 0.0
                            val p = row.selectedProduct

                            SaleInvoiceItem(
                                srNo = idx + 1,
                                productName = row.productName,
                                productCode = p?.let { "P-${it.category}-${it.id}" } ?: "CUSTOM",
                                hsnCode = row.hsnCode,
                                quantity = row.quantity.toIntOrNull() ?: 1,
                                unit = p?.unitType ?: "PCS",
                                rate = row.unitPrice.toDoubleOrNull() ?: 0.0,
                                discount = row.rowDiscountAmount,
                                taxPercentage = row.gstRate.toDoubleOrNull() ?: 18.0,
                                cgstAmount = cgstVal,
                                sgstAmount = sgstVal,
                                igstAmount = igstVal,
                                totalAmount = row.rowFinalAmount
                            )
                        }

                        val itemsArr = org.json.JSONArray()
                        invoiceItems.forEach { item ->
                            val obj = org.json.JSONObject()
                            obj.put("srNo", item.srNo)
                            obj.put("productName", item.productName)
                            obj.put("productCode", item.productCode)
                            obj.put("hsnCode", item.hsnCode)
                            obj.put("quantity", item.quantity)
                            obj.put("unit", item.unit)
                            obj.put("rate", item.rate)
                            obj.put("discount", item.discount)
                            obj.put("taxPercentage", item.taxPercentage)
                            obj.put("cgstAmount", item.cgstAmount)
                            obj.put("sgstAmount", item.sgstAmount)
                            obj.put("igstAmount", item.igstAmount)
                            obj.put("totalAmount", item.totalAmount)
                            itemsArr.put(obj)
                        }

                        val totalAmt = invoiceItems.sumOf { it.totalAmount }

                        val invoice = SaleInvoice(
                            invoiceNo = invoiceNo,
                            invoiceType = invoiceType,
                            invoiceDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date()),
                            customerName = customerNameSearch.ifEmpty { "Walk-in Counter Ledger" },
                            phone = billingPhone,
                            email = billingEmail,
                            billingAddress = billingAddress,
                            shippingAddress = shippingAddress.ifEmpty { billingAddress },
                            gstin = billingGstin,
                            totalAmount = totalAmt,
                            discountSum = invoiceItems.sumOf { item -> item.discount },
                            cgstSum = if (isInterstate) 0.0 else invoiceItems.sumOf { item -> item.cgstAmount },
                            sgstSum = if (isInterstate) 0.0 else invoiceItems.sumOf { item -> item.sgstAmount },
                            igstSum = if (isInterstate) invoiceItems.sumOf { item -> item.igstAmount } else 0.0,
                            paymentMethod = paymentMethod,
                            paymentStatus = paymentStatus,
                            itemsJson = itemsArr.toString(),
                            dueDate = dueDate,
                            notes = invoiceNotes
                        )

                        viewModel.recordSaleInvoice(invoice, invoiceItems)
                        onSave()
                    },
                    enabled = isSaveEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_sales_bill_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("💾 Generate & Save Sales Bill", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val saleInvoices by viewModel.saleInvoices.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val isUsd by viewModel.isUsd.collectAsState()
    
    val context = LocalContext.current
    var activeSubTab by remember { mutableStateOf("quick") } // "quick" or "invoices"

    // Dialog state controllers for quick or invoices selectors
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var quantity by remember { mutableStateOf(0) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }

    // Bill Invoice Creator Form state
    var showInvoiceForm by remember { mutableStateOf(false) }
    var invoiceNo by remember { mutableStateOf("") }
    var invoiceType by remember { mutableStateOf("Tax Invoice") }
    var selectedBillCustomer by remember { mutableStateOf<Customer?>(null) }
    var billingAddress by remember { mutableStateOf("") }
    var shippingAddress by remember { mutableStateOf("") }
    var billingGstin by remember { mutableStateOf("") }
    var billingPhone by remember { mutableStateOf("") }
    var billingEmail by remember { mutableStateOf("") }
    
    // Live items list in active bill builder
    val billItems = remember { mutableStateListOf<SaleInvoiceItem>() }
    val salesRows = remember { mutableStateListOf<SalesFormItem>() }
    var isInterstate by remember { mutableStateOf(false) }
    var customerNameSearch by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("CASH") }
    var paymentStatus by remember { mutableStateOf("PAID") }
    var dueDate by remember { mutableStateOf("") }
    var invoiceNotes by remember { mutableStateOf("Thank you for doing business with us!") }
    
    // Live single item adding state
    var currentItemProduct by remember { mutableStateOf<Product?>(null) }
    var currentItemQty by remember { mutableStateOf(0) }
    var currentItemRate by remember { mutableStateOf(0.0) }
    var currentItemDiscountPercentage by remember { mutableStateOf(0.0) }
    var currentItemTaxPercentage by remember { mutableStateOf(18.0) } // Standard GST defaults to 18%
    
    var showSuccessToast by remember { mutableStateOf(false) }
    var successToastMessage by remember { mutableStateOf("Transaction Recorded Successfully!") }
    var activeOptionsSale by remember { mutableStateOf<SaleTransaction?>(null) }

    val coroutineScope = rememberCoroutineScope()

    // Generate automatic invoice reference
    fun generateInvoiceRef(): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val dateStr = sdf.format(Date())
        val suffix = (1000..9999).random()
        return "SI-$dateStr-$suffix"
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Sub-Tab Switcher Header Bar
            TabRow(
                selectedTabIndex = if (activeSubTab == "quick") 0 else 1,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = activeSubTab == "quick",
                    onClick = { activeSubTab = "quick" },
                    text = { Text("Quick Register", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                    icon = { Text("🛒", fontSize = 18.sp) },
                    modifier = Modifier.testTag("tab_quick_sales")
                )
                Tab(
                    selected = activeSubTab == "invoices",
                    onClick = { activeSubTab = "invoices" },
                    text = { Text("Tax Invoices & Billing", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                    icon = { Text("🧾", fontSize = 18.sp) },
                    modifier = Modifier.testTag("tab_invoice_billing")
                )
            }

            if (activeSubTab == "quick") {
                // Render Original Quick Sales tab layout
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // New quick Sale Form Cell
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🛒 New Transaction",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Counter Register",
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Select Product picker
                                Text(text = "Product Details", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { showProductPicker = true }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedProduct?.let { "${it.name} - ${viewModel.formatCurrency(it.unitPrice)}" } ?: "Tap to choose Product Item",
                                            color = if (selectedProduct != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                            fontSize = 14.sp
                                        )
                                        Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                // Select Customer picker
                                Text(text = "Customer Ledger Mapping", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable { showCustomerPicker = true }
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedCustomer?.name ?: "Walk-in Counter Customer",
                                            color = if (selectedCustomer != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 14.sp
                                        )
                                        Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                // Quantity triggers
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.0f)) {
                                        Text(text = "Quantity", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            IconButton(
                                                onClick = { if (quantity > 0) quantity-- },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            ) {
                                                Text("-", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                            }
                                            
                                            Text(
                                                text = quantity.toString(),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f)
                                            )
                                            
                                            IconButton(
                                                onClick = { quantity++ },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                            ) {
                                                Text("+", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    
                                    Column(
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(12.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text("TOTAL DUE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                                        val unitPrice = selectedProduct?.unitPrice ?: 0.0
                                        Text(
                                            text = viewModel.formatCurrency(unitPrice * quantity),
                                            fontSize = 20.sp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(18.dp))
                                
                                // Submit
                                Button(
                                    onClick = {
                                        if (selectedProduct == null) return@Button
                                        viewModel.recordSale(selectedProduct!!, selectedCustomer, quantity)
                                        selectedProduct = null
                                        selectedCustomer = null
                                        quantity = 0
                                        successToastMessage = "Quick Transaction Recorded!"
                                        showSuccessToast = true
                                    },
                                    enabled = selectedProduct != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("record_sale_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("💵 Book Register Entry", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                    
                    // Shift Summary Metrics List
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "📈 ", fontSize = 18.sp)
                                    Text(
                                        text = "Shift summary stats",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Current Sales Sum", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val totalAmt = sales.sumOf { it.totalAmount }
                                        Text(viewModel.formatCurrency(totalAmt), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Logged Tickets", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${sales.size} Tickets", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    // Historic log entries
                    item {
                        Text(
                            text = "RECEIPT CHRONOLOGY LOG",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (sales.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No logged customer sales found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(sales.sortedByDescending { it.timestamp }) { sale ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeOptionsSale = sale },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sale.productName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            style = if (sale.status == "NULLED") MaterialTheme.typography.bodyMedium.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough) else androidx.compose.ui.text.TextStyle.Default
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            "Qty: ${sale.quantity} | ${sale.customerName ?: "Counter Walk-in"}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = viewModel.formatCurrency(sale.totalAmount),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = when (sale.status) {
                                                "REFUNDED" -> MaterialTheme.colorScheme.error
                                                "NULLED" -> MaterialTheme.colorScheme.outline
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                            style = if (sale.status == "NULLED") androidx.compose.ui.text.TextStyle.Default.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough) else androidx.compose.ui.text.TextStyle.Default
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        if (sale.status == "PAID") {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { 
                                                        viewModel.refundSale(sale)
                                                        successToastMessage = "Sale Refunded!"
                                                        showSuccessToast = true
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Text("↩️", fontSize = 12.sp)
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                                IconButton(
                                                    onClick = { activeOptionsSale = sale },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Text("⚙️", fontSize = 12.sp)
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = sale.status,
                                                color = if (sale.status == "REFUNDED") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // RENDER INVOICES & TAX BILLING
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    if (showInvoiceForm) {
                        LaunchedEffect(Unit) {
                            invoiceNo = generateInvoiceRef()
                            dueDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date(System.currentTimeMillis() + 15 * 24 * 3600 * 1000))
                            if (salesRows.isEmpty()) {
                                salesRows.add(SalesFormItem())
                            }
                        }
                        MultiSalesEntryBuilder(
                            viewModel = viewModel,
                            invoiceNo = invoiceNo,
                            invoiceType = invoiceType,
                            onInvoiceTypeChange = { invoiceType = it },
                            billingPhone = billingPhone,
                            onBillingPhoneChange = { billingPhone = it },
                            billingEmail = billingEmail,
                            onBillingEmailChange = { billingEmail = it },
                            billingAddress = billingAddress,
                            onBillingAddressChange = { billingAddress = it },
                            billingGstin = billingGstin,
                            onBillingGstinChange = { billingGstin = it },
                            shippingAddress = shippingAddress,
                            onShippingAddressChange = { shippingAddress = it },
                            dueDate = dueDate,
                            onDueDateChange = { dueDate = it },
                            invoiceNotes = invoiceNotes,
                            onInvoiceNotesChange = { invoiceNotes = it },
                            selectedBillCustomer = selectedBillCustomer,
                            onCustomerSelected = { selectedBillCustomer = it },
                            salesRows = salesRows,
                            isInterstate = isInterstate,
                            onInterstateChange = { isInterstate = it },
                            customerNameSearch = customerNameSearch,
                            onCustomerNameSearchChange = { customerNameSearch = it },
                            onSave = {
                                salesRows.clear()
                                showInvoiceForm = false
                                successToastMessage = "Professional Multi-item Tax Invoice Generated and Saved!"
                                showSuccessToast = true
                            },
                            onClose = {
                                salesRows.clear()
                                showInvoiceForm = false
                            },
                            products = products,
                            customers = customers,
                            categories = categories
                        )
                    } else if (false) {
                        // FULL SCALE GST BILLS GENERATION FORM PANEL
                        LaunchedEffect(Unit) {
                            invoiceNo = generateInvoiceRef()
                            dueDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date(System.currentTimeMillis() + 15 * 24 * 3600 * 1000))
                        }
                        
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "⚡ Real-time Tax Bill Builder",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(onClick = { showInvoiceForm = false }) {
                                        Text("❌", fontSize = 16.sp)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 8.dp))
                            }
                            
                            // Document metadata
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = invoiceNo,
                                                onValueChange = { invoiceNo = it },
                                                label = { Text("Invoice Reference") },
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier.weight(1.3f).testTag("bill_ref_field")
                                            )
                                            OutlinedTextField(
                                                value = invoiceType,
                                                onValueChange = { invoiceType = it },
                                                label = { Text("Doc Type") },
                                                modifier = Modifier.weight(0.9f).testTag("bill_type_field")
                                            )
                                        }
                                        
                                        // Customer picker for billing mapping
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .clickable { showCustomerPicker = true }
                                                .padding(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = selectedBillCustomer?.let { "Bill To: ${it.name}" } ?: "Select Client Ledger Association",
                                                    color = if (selectedBillCustomer != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text("▼", fontSize = 10.sp)
                                            }
                                        }
                                        
                                        // Customer dynamic values
                                        OutlinedTextField(
                                            value = billingAddress,
                                            onValueChange = { billingAddress = it },
                                            label = { Text("Billing Address") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = billingGstin,
                                                onValueChange = { billingGstin = it },
                                                label = { Text("Tax GSTIN ID") },
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = dueDate,
                                                onValueChange = { dueDate = it },
                                                label = { Text("Due Date") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                            
                            // SECTION: Add Individual Products as line items
                            item {
                                Card(
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("🛍️ Add Billable Items Table", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                        
                                        // Product select row
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .clickable { showProductPicker = true }
                                                .padding(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = currentItemProduct?.let { "${it.name} (${it.category})" } ?: "Choose inventory item",
                                                    fontSize = 13.sp
                                                )
                                                Text("▼", fontSize = 10.sp)
                                            }
                                        }
                                        
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedTextField(
                                                value = currentItemQty.toString(),
                                                onValueChange = { currentItemQty = it.toIntOrNull() ?: 0 },
                                                label = { Text("Qty") },
                                                modifier = Modifier.weight(0.6f)
                                            )
                                            OutlinedTextField(
                                                value = currentItemRate.toString(),
                                                onValueChange = { currentItemRate = it.toDoubleOrNull() ?: 0.0 },
                                                label = { Text("Rate") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = currentItemTaxPercentage.toString(),
                                                onValueChange = { currentItemTaxPercentage = it.toDoubleOrNull() ?: 18.0 },
                                                label = { Text("GST %") },
                                                modifier = Modifier.weight(0.7f)
                                            )
                                        }
                                        
                                        // Inner Button to append to list
                                        Button(
                                            onClick = {
                                                val p = currentItemProduct ?: return@Button
                                                val discAmt = (currentItemRate * currentItemQty) * (currentItemDiscountPercentage / 100.0)
                                                val net = (currentItemRate * currentItemQty) - discAmt
                                                val tax = net * (currentItemTaxPercentage / 100.0)
                                                
                                                val item = SaleInvoiceItem(
                                                    srNo = billItems.size + 1,
                                                    productName = p.name,
                                                    productCode = "P-${p.category}-${p.id}",
                                                    hsnCode = p.hsnCode,
                                                    quantity = currentItemQty,
                                                    unit = "PCS",
                                                    rate = currentItemRate,
                                                    discount = discAmt,
                                                    taxPercentage = currentItemTaxPercentage,
                                                    cgstAmount = tax / 2.0,
                                                    sgstAmount = tax / 2.0,
                                                    igstAmount = 0.0,
                                                    totalAmount = net + tax
                                                )
                                                billItems.add(item)
                                                
                                                // Reset individual builders
                                                currentItemProduct = null
                                                currentItemQty = 0
                                                currentItemRate = 0.0
                                            },
                                            enabled = currentItemProduct != null,
                                            modifier = Modifier.align(Alignment.End).testTag("bill_add_line_item_btn")
                                        ) {
                                            Text("+ Insert Line Item", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            
                            // TABLE of items added so far
                            if (billItems.isNotEmpty()) {
                                item {
                                    Text("Billable Lines Table (${billItems.size} lines)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                
                                items(billItems) { element ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${element.srNo}. ${element.productName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(
                                                    "Rate: ${viewModel.formatCurrency(element.rate)} x ${element.quantity} Qty (Tax: ${element.taxPercentage}%)",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = viewModel.formatCurrency(element.totalAmount),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier.padding(end = 8.dp)
                                                )
                                                IconButton(
                                                    onClick = { billItems.remove(element) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Text("❌", fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            
                            // GRAND ACCUMULATOR TOTAL BOARD SUMMARY
                            item {
                                val netSubTotal = billItems.sumOf { it.rate * it.quantity }
                                val discountSum = billItems.sumOf { it.discount }
                                val cgstSum = billItems.sumOf { it.cgstAmount }
                                val sgstSum = billItems.sumOf { it.sgstAmount }
                                val payableGrand = billItems.sumOf { it.totalAmount }
                                
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Invoice Mathematical Breakdown Dashboard", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                                        
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Goods & Services Net Subtotal:", fontSize = 12.sp)
                                            Text(viewModel.formatCurrency(netSubTotal), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Calculated Central CGST Tax (Half):", fontSize = 12.sp)
                                            Text(viewModel.formatCurrency(cgstSum), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Calculated State SGST Tax (Half):", fontSize = 12.sp)
                                            Text(viewModel.formatCurrency(sgstSum), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("Total Aggregate Outstanding Bills:", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            Text(viewModel.formatCurrency(payableGrand), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                }
                            }
                            
                            // Payment Statuses & Options
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Payment & Ledger Settlement Configuration", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Method", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    listOf("CASH", "UPI", "BANK").forEach { m ->
                                                        ElevatedSuggestionChip(
                                                            onClick = { paymentMethod = m },
                                                            label = { Text(m, fontSize = 10.sp) },
                                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                                containerColor = if (paymentMethod == m) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Status", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    listOf("PAID", "DUE").forEach { s ->
                                                        ElevatedSuggestionChip(
                                                            onClick = { paymentStatus = s },
                                                            label = { Text(s, fontSize = 10.sp) },
                                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                                containerColor = if (paymentStatus == s) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            
                            // SUBMIT GENERATED BILL BUTTON
                            item {
                                Button(
                                    onClick = {
                                        if (billItems.isEmpty()) return@Button
                                        
                                        // Serialize items list using fully qualified JSONObject/JSONArray names to match deep parser schemas
                                        val itemsArr = org.json.JSONArray()
                                        billItems.forEach { item ->
                                            val obj = org.json.JSONObject()
                                            obj.put("srNo", item.srNo)
                                            obj.put("productName", item.productName)
                                            obj.put("productCode", item.productCode)
                                            obj.put("hsnCode", item.hsnCode)
                                            obj.put("quantity", item.quantity)
                                            obj.put("unit", item.unit)
                                            obj.put("rate", item.rate)
                                            obj.put("discount", item.discount)
                                            obj.put("taxPercentage", item.taxPercentage)
                                            obj.put("cgstAmount", item.cgstAmount)
                                            obj.put("sgstAmount", item.sgstAmount)
                                            obj.put("igstAmount", item.igstAmount)
                                            obj.put("totalAmount", item.totalAmount)
                                            itemsArr.put(obj)
                                        }
                                        
                                        val totalAmt = billItems.sumOf { it.totalAmount }
                                        
                                        val invoice = SaleInvoice(
                                            invoiceNo = invoiceNo,
                                            invoiceType = invoiceType,
                                            invoiceDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date()),
                                            customerName = selectedBillCustomer?.name ?: "Walk-In Corporate Ledger",
                                            phone = billingPhone,
                                            email = billingEmail,
                                            billingAddress = billingAddress,
                                            shippingAddress = shippingAddress.ifEmpty { billingAddress },
                                            gstin = billingGstin,
                                            totalAmount = totalAmt,
                                            discountSum = billItems.sumOf { it.discount },
                                            cgstSum = billItems.sumOf { it.cgstAmount },
                                            sgstSum = billItems.sumOf { it.sgstAmount },
                                            igstSum = 0.0,
                                            paymentMethod = paymentMethod,
                                            paymentStatus = paymentStatus,
                                            itemsJson = itemsArr.toString(),
                                            dueDate = dueDate,
                                            notes = invoiceNotes
                                        )
                                        
                                        viewModel.recordSaleInvoice(invoice, billItems.toList())
                                        
                                        // Reset fields
                                        billItems.clear()
                                        showInvoiceForm = false
                                        successToastMessage = "Professional Tax Invoice Generated and Saved!"
                                        showSuccessToast = true
                                    },
                                    enabled = billItems.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("submit_sales_bill_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("💾 Generate & Save Sales Bill", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // NORMAL BILLS CHRONOLOGY LIST with Create button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Enterprise Invoice Register", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("${saleInvoices.size} saved invoices in ledger", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { showInvoiceForm = true },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("open_sales_bill_builder_btn")
                            ) {
                                Text("+ New Invoice Tax Bill", fontSize = 12.sp)
                            }
                        }
                        
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (saleInvoices.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("🗄️", fontSize = 36.sp)
                                    Text("Invoice ledger is empty. Generate a tax bill above to start.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(saleInvoices.sortedByDescending { it.invoiceNo }) { bill ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(bill.invoiceNo, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                                                    Text(bill.invoiceType.uppercase(Locale.getDefault()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                                }
                                                
                                                // Dynamic colors for status chip
                                                val statusColor = if (bill.paymentStatus.uppercase() == "PAID") Color(0xFF2E7D32) else Color(0xFFC62828)
                                                val statusBg = if (bill.paymentStatus.uppercase() == "PAID") Color(0xE8E8F5E9) else Color(0xFFFDE0E0)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(statusBg)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = bill.paymentStatus,
                                                        color = statusColor,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.height(10.dp))
                                            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Client: ${bill.customerName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    if (bill.gstin.isNotEmpty()) {
                                                        Text("GSTIN: ${bill.gstin}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                                                    }
                                                    Text("Dated: ${bill.dueDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("TOTAL INVOICIALS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = viewModel.formatCurrency(bill.totalAmount),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 16.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // LEFT: Delete Invoice
                                                IconButton(
                                                    onClick = { viewModel.deleteSaleInvoice(bill) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Text("🗑️", fontSize = 12.sp)
                                                }
                                                
                                                // RIGHT: Download PDF Button
                                                Button(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            PdfReportGenerator.buildSalesInvoicePdf(context, bill, isUsd)
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                    shape = RoundedCornerShape(6.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                                                ) {
                                                    Text("📥 Download PDF Bill", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Dialog Pickers rendering logic below ---
        if (showProductPicker) {
            PickerDialog(
                title = "Select Product Inventory",
                onDismiss = { showProductPicker = false },
                content = {
                    LazyColumn {
                        items(products) { p ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (showInvoiceForm) {
                                            currentItemProduct = p
                                            currentItemRate = p.unitPrice
                                        } else {
                                            selectedProduct = p
                                        }
                                        showProductPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("${p.name} - ${viewModel.formatCurrency(p.unitPrice)} (Stock: ${p.availableStock})")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            )
        }
        
        if (showCustomerPicker) {
            PickerDialog(
                title = "Select Customer Account Ledger",
                onDismiss = { showCustomerPicker = false },
                content = {
                    LazyColumn {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (showInvoiceForm) {
                                            selectedBillCustomer = null
                                            billingAddress = "Counter Walk-in Ledger"
                                            billingGstin = ""
                                            billingPhone = ""
                                            billingEmail = ""
                                        } else {
                                            selectedCustomer = null
                                        }
                                        showCustomerPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("Walk-in Counter Ledger Profile")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        items(customers) { c ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (showInvoiceForm) {
                                            selectedBillCustomer = c
                                            billingAddress = c.notes.ifEmpty { "Counter Client Address" }
                                            billingGstin = ""
                                            billingPhone = c.phone
                                            billingEmail = c.email
                                        } else {
                                            selectedCustomer = c
                                        }
                                        showCustomerPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("${c.name} (${c.category})")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            )
        }
        
        // Success Toast matching system themes
        AnimatedVisibility(
            visible = showSuccessToast,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            LaunchedEffect(showSuccessToast) {
                kotlinx.coroutines.delay(2500)
                showSuccessToast = false
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.inverseSurface),
                shape = RoundedCornerShape(99.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("✅", fontSize = 16.sp)
                    Text(
                        text = successToastMessage,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (activeOptionsSale != null) {
            val sale = activeOptionsSale!!
            AlertDialog(
                onDismissRequest = { activeOptionsSale = null },
                icon = { Text("⚠️", fontSize = 28.sp) },
                title = { Text("Manage Sale Entry", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sale Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Product: ${sale.productName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Customer: ${sale.customerName}", fontSize = 12.sp)
                                Text("Quantity: ${sale.quantity} units", fontSize = 12.sp)
                                Text("Total Price: ${viewModel.formatCurrency(sale.totalAmount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                val statusColor = when (sale.status) {
                                    "PAID" -> Color(0xFF386A20)
                                    "REFUNDED" -> Color(0xFFB3261E)
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                Text("Status: ${sale.status}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = statusColor)
                            }
                        }
                        Text(
                            text = "If this transaction was entered wrong, you can Null/Void or Delete it to restore the item's available stock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sale.status == "PAID") {
                            Button(
                                onClick = {
                                    viewModel.nullSale(sale)
                                    activeOptionsSale = null
                                    successToastMessage = "Sale transaction nulled successfully!"
                                    showSuccessToast = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("null_sale_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("⚠️ Null & Void Entry", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    viewModel.refundSale(sale)
                                    activeOptionsSale = null
                                    successToastMessage = "Sale transaction refunded!"
                                    showSuccessToast = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("↩️ Refund Sale", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.deleteSale(sale)
                                activeOptionsSale = null
                                successToastMessage = "Sale transaction permanently deleted!"
                                showSuccessToast = true
                            },
                            modifier = Modifier.fillMaxWidth().testTag("delete_sale_confirm_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("🗑️ Delete Permanently", fontWeight = FontWeight.Bold)
                        }

                        TextButton(
                            onClick = { activeOptionsSale = null },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )
        }
    }
}

// Rename matching original functions safely
@Composable
fun QuickSalesScreenDeprecated(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val isUsd by viewModel.isUsd.collectAsState()
    
    // Dialog Selection State
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var quantity by remember { mutableStateOf(1) }
    
    // UI Dropdowns visible toggles
    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    
    // Form Success Status Toast Trigger
    var showSuccessToast by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            
            // New Transaction Form Cell
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🛒 New Transaction",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Register 01",
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Select Product picker
                        Text(text = "Product", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { showProductPicker = true }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedProduct?.let { "${it.name} - ${viewModel.formatCurrency(it.unitPrice)}" } ?: "Select Item",
                                    color = if (selectedProduct != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                                Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Select Customer picker
                        Text(text = "Customer", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { showCustomerPicker = true }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedCustomer?.name ?: "Walk-in Customer",
                                    color = if (selectedCustomer != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Quantity counters row & real-time total
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Minus / Plus selector
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Quantity", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = { if (quantity > 0) quantity-- },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                    ) {
                                        Text("-", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    
                                    Text(
                                        text = quantity.toString(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    IconButton(
                                        onClick = { quantity++ },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                    ) {
                                        Text("+", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            
                            // Real-time Total
                            Column(
                                modifier = Modifier
                                    .weight(1.2f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("TOTAL AMOUNT", fontSize = 9.sp, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                                val unitPrice = selectedProduct?.unitPrice ?: 0.0
                                Text(
                                    text = viewModel.formatCurrency(unitPrice * quantity),
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(18.dp))
                        
                        // Submit record sale
                        Button(
                            onClick = {
                                if (selectedProduct == null) return@Button
                                viewModel.recordSale(selectedProduct!!, selectedCustomer, quantity)
                                
                                // Reset fields
                                selectedProduct = null
                                selectedCustomer = null
                                quantity = 0
                                
                                // Show Toast interaction
                                showSuccessToast = true
                            },
                            enabled = selectedProduct != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("record_sale_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("💵 Record Sale", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
            
            // Shift Summary Metrics / Target Progress Aside
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "📈 ", fontSize = 18.sp)
                            Text(
                                text = "Shift Summary",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Daily Sales
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text("Daily Sales", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val calculatedVolume = sales.filter { it.status == "PAID" }.sumOf { it.totalAmount }
                                Text(
                                    text = viewModel.formatCurrency(calculatedVolume),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            // Transactions
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text("Transactions", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${sales.size}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Target Progress
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Progress", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("68%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        // Custom Linear Progress bar indicator
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
            
            // AI Upselling Recommendation Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "✨ AI Recommendation",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Customers buying MacBook Pro M3 often purchase USB-C hubs. Suggest the \"ConnectPro 7-in-1\" for a 15% upsell potential.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                            lineHeight = 18.sp
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Button(
                            onClick = {
                                // Apply the auto upsell suggestion
                                // Find MacBook Pro or similar product
                                val m3Product = products.find { it.name.contains("Cable") || it.name.contains("Mouse") } ?: Product(
                                    name = "ConnectPro 7-in-1 Hub",
                                    category = "COMPUTING",
                                    hsnCode = "8471 9000",
                                    unitPrice = 45.00,
                                    unitCost = 20.0,
                                    availableStock = 50,
                                    lowStockThreshold = 5
                                )
                                viewModel.recordSale(m3Product, null, 1, "Just Now")
                                showSuccessToast = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Apply Suggestion", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
            
            // Recent Sales Ledger Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Sales Log",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Real-time sync",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            // Sales transactions list rows
            if (sales.isEmpty()) {
                item {
                    Text(
                        text = "No recorded transactions in this shift yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items(sales) { sale ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable {
                                if (sale.status == "PAID") {
                                    viewModel.refundSale(sale)
                                }
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            // Product icon type representation
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                val itemEmoji = when {
                                    sale.productName.contains("Cable", ignoreCase = true) -> "⚡"
                                    sale.productName.contains("Mouse", ignoreCase = true) -> "🖱️"
                                    sale.productName.contains("Bulb", ignoreCase = true) -> "💡"
                                    sale.productName.contains("Chair", ignoreCase = true) -> "🪑"
                                    sale.productName.contains("Drill", ignoreCase = true) -> "🛠️"
                                    else -> "📦"
                                }
                                Text(itemEmoji, fontSize = 20.sp)
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column {
                                Text(
                                    text = sale.productName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sale.customerName} • ${sale.timeLabel}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = viewModel.formatCurrency(sale.totalAmount),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            
                            val isRefunded = sale.status == "REFUNDED"
                            val tagBg = if (isRefunded) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
                            val tagText = if (isRefunded) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(tagBg)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = sale.status,
                                    color = tagText,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            
            // Illustration of store
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF111416), Color(0xFF1B2023))
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "Current Store: Downtown HQ",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "📍 4th Avenue, Suite 201",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
        
        // Custom interactive Picker dialogs
        if (showProductPicker) {
            PickerDialog(
                title = "Select Product",
                onDismiss = { showProductPicker = false },
                content = {
                    LazyColumn {
                        items(products) { p ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedProduct = p
                                        showProductPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("${p.name} - ${viewModel.formatCurrency(p.unitPrice)} (Stock: ${p.availableStock})")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            )
        }
        
        if (showCustomerPicker) {
            PickerDialog(
                title = "Select Customer",
                onDismiss = { showCustomerPicker = false },
                content = {
                    LazyColumn {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = null
                                        showCustomerPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("Walk-in Customer")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        items(customers) { c ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = c
                                        showCustomerPicker = false
                                    }
                                    .padding(16.dp)
                            ) {
                                Text("${c.name} (${c.category})")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            )
        }
        
        // Record sale success Toast matching top-app bar
        AnimatedVisibility(
            visible = showSuccessToast,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            LaunchedEffect(showSuccessToast) {
                kotlinx.coroutines.delay(2000)
                showSuccessToast = false
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.inverseSurface),
                shape = RoundedCornerShape(99.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("✅", fontSize = 16.sp)
                    Text(
                        text = "Transaction Recorded Successfully!",
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PickerDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(16.dp)
                ) {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismiss() }
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Close", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}


// ==========================================================
// 3. CUSTOMER MANAGEMENT SCREEN
// ==========================================================
@Composable
fun CustomersScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf("directory") }
    
    val customers by viewModel.filteredCustomers.collectAsState()
    val searchQuery by viewModel.customerSearchQuery.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        // High-Contrast Premium Tab Segment Header
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tab 1: Directory List
                val isDirectorySelected = activeSubTab == "directory"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isDirectorySelected) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { activeSubTab = "directory" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "👥 Customers List", 
                        fontSize = 13.sp, 
                        fontWeight = FontWeight.Bold,
                        color = if (isDirectorySelected) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tab 2: Export PDF
                val isPdfSelected = activeSubTab == "pdf"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isPdfSelected) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { activeSubTab = "pdf" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📄 PDF Report Center", 
                        fontSize = 13.sp, 
                        fontWeight = FontWeight.Bold,
                        color = if (isPdfSelected) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (activeSubTab == "directory") {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header Description & Search box
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Customers Directory",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                 text = "Manage your client relationships, account segments, and notes history.",
                                 fontSize = 13.sp,
                                 color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            
                            Spacer(modifier = Modifier.height(14.dp))
                            
                            // Search Input box
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setCustomerSearchQuery(it) },
                                placeholder = { Text("Search by name, email or phone...", fontSize = 14.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search customers") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent
                                 ),
                                singleLine = true
                            )
                        }
                        
                        // Customers Cards
                        if (customers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Text("👥", fontSize = 48.sp, modifier = Modifier.padding(bottom = 12.dp))
                                    Text("No Customers Found", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(customers, key = { it.id }) { customer ->
                                    CustomerCard(
                                        customer = customer,
                                        onDeleteClick = { viewModel.deleteCustomer(customer) }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(72.dp)) }
                            }
                        }
                    }
                    
                    // Floating Action Button to add customers
                    FloatingActionButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 20.dp, end = 16.dp)
                            .testTag("add_customer_fab"),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add customer icon", modifier = Modifier.size(32.dp))
                    }
                }
            } else {
                PdfReportCenterView(viewModel = viewModel, context = context)
            }
        }
    }

    if (showAddDialog) {
        AddCustomerDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, category, phone, email, notes, gstin, address, state ->
                viewModel.addCustomer(name, category, phone, email, notes, gstin, address, state)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun PdfReportCenterView(
    viewModel: RetailViewModel,
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    val allCustomers by viewModel.customers.collectAsState()
    val allProducts by viewModel.products.collectAsState()
    val allTransactions by viewModel.sales.collectAsState()
    val isUsd by viewModel.isUsd.collectAsState()

    var reportType by remember { mutableStateOf("ledger") } // "ledger" or "stock"

    // Ledger entity selection
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerQuery by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }

    // Stock Summary entity selection
    val categories = listOf("All Products", "ELECTRICAL", "COMPUTING", "LIGHTING", "OFFICE", "TOOLS")
    var selectedCategory by remember { mutableStateOf("All Products") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Selection of Document Format / Report Type
        Text(
            text = "Select Report Document Type",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            val typeOptions = listOf(
                Pair("ledger", "📄 Account Ledger"),
                Pair("stock", "📦 Stock Summary")
            )
            typeOptions.forEach { (typeId, label) ->
                val isSelected = reportType == typeId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer 
                            else Color.Transparent
                        )
                        .clickable { reportType = typeId }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (reportType == "ledger") {
            // LEDGER ENTITY SELECTION
            Text(
                text = "Target Account Ledger",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Clickable card selector
            Card(
                onClick = { showCustomerPicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("👤", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = selectedCustomer?.name ?: "Select customer to begin...",
                                fontSize = 15.sp,
                                fontWeight = if (selectedCustomer != null) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedCustomer != null) MaterialTheme.colorScheme.onSurface 
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                            if (selectedCustomer != null) {
                                Text(
                                    text = "Segment: ${selectedCustomer?.category}  |  Phone: ${selectedCustomer?.phone}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Dropdown indicators",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Show aggregated customer ledger brief if selected
            if (selectedCustomer != null) {
                val customerTxns = allTransactions.filter { 
                    it.customerName.equals(selectedCustomer?.name, ignoreCase = true) 
                }
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📁", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Account Details & Transactions",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Ledger Logs:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${customerTxns.size} sales / invoices", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val paidSum = customerTxns.filter { it.status == "PAID" }.sumOf { it.totalAmount }
                        val refundedSum = customerTxns.filter { it.status == "REFUNDED" }.sumOf { it.totalAmount }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Net Billed Sales:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (isUsd) "$${paidSum / 100.0}" else "₹$paidSum", 
                                fontSize = 13.sp, 
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (refundedSum > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Refund Settlements:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (isUsd) "$${refundedSum / 100.0}" else "₹$refundedSum", 
                                    fontSize = 13.sp, 
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Download PDF Trigger Button
                        Button(
                            onClick = {
                                selectedCustomer?.let { cust ->
                                    PdfReportGenerator.buildCustomerLedgerPdf(
                                        context = context,
                                        customer = cust,
                                        transactions = allTransactions,
                                        isUsd = isUsd
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("download_ledger_pdf"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📥 Download Account Ledger PDF", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📐", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Customer Selected",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Select a specific buyer profile from your directory records to export their detailed standard bookkeeping transaction ledger.",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

        } else {
            // STOCK SUMMARY REPORT SELECTION
            Text(
                text = "Target Stock Section Scope",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Dynamic Custom styled scrolling filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer 
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Category detail stats block
            val selectedCategoryProducts = if (selectedCategory == "All Products") {
                allProducts
            } else {
                allProducts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                ),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📐", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Category Inventory Breakdown",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active SKU Count:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${selectedCategoryProducts.size} product listings", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val stockQuantitySum = selectedCategoryProducts.sumOf { it.availableStock }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Inventory Units:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$stockQuantitySum pieces", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val valuatedAssetSumCost = selectedCategoryProducts.sumOf { it.availableStock * it.unitCost }
                    val valuatedAssetSumPrice = selectedCategoryProducts.sumOf { it.availableStock * it.unitPrice }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Retail Asset Valuation:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (isUsd) "$${valuatedAssetSumPrice / 100.0}" else "₹$valuatedAssetSumPrice", 
                            fontSize = 13.sp, 
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val designMarginRate = if (valuatedAssetSumPrice > 0) {
                        ((valuatedAssetSumPrice - valuatedAssetSumCost) / valuatedAssetSumPrice * 100).toInt()
                    } else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Asset Margin Potential:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$designMarginRate% Potential Profit", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Download Stock Summary PDF Trigger Button
                    Button(
                        onClick = {
                            PdfReportGenerator.buildStockSummaryPdf(
                                context = context,
                                category = selectedCategory,
                                products = allProducts,
                                isUsd = isUsd
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("download_stock_pdf"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("📥 Download Stock Summary PDF", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // System compliant banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text("📋", fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "A4 Layout Compliance Verified",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Generated A4 documents integrate precise grid lines, corporate stamp outlines, and dynamic scaling supporting multi-page logs. Real-time value calculations map precisely to your active visual currency standard (USD/INR).",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(84.dp))
    }

    // Modal popup picker dialog
    if (showCustomerPicker) {
        Dialog(onDismissRequest = { showCustomerPicker = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Choose Ledger Customer",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { showCustomerPicker = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close picker dialog")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Customer search query input
                    OutlinedTextField(
                        value = customerQuery,
                        onValueChange = { customerQuery = it },
                        placeholder = { Text("Filter by name...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val filteredList = allCustomers.filter { 
                        it.name.contains(customerQuery, ignoreCase = true) 
                    }

                    if (filteredList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No customers match search scope.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredList) { cust ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedCustomer = cust
                                            showCustomerPicker = false
                                        }
                                        .background(
                                            if (selectedCustomer?.id == cust.id) MaterialTheme.colorScheme.secondaryContainer 
                                            else Color.Transparent
                                        )
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("👤", fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = cust.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Segment: ${cust.category}  |  Phone: ${cust.phone}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerCard(
    customer: Customer,
    onDeleteClick: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Generate initials bubble of customer name
    val initials = customer.name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2).uppercase(Locale.ROOT)
    
    val badgeBg = when (customer.category) {
        "Premium" -> Color(0xFF9DEEED)
        "Wholesale" -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color(0xFFFFDAD6)
    }
    
    val badgeText = when (customer.category) {
        "Premium" -> Color(0xFF002020)
        "Wholesale" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color(0xFF93000A)
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Customer?") },
            text = { Text("Are you sure you want to remove ${customer.name} from your customer directory? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // Initials circle
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Column {
                        Text(
                            text = customer.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(badgeBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = customer.category,
                                color = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete customer",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit details",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(14.dp))
            
            // Phone row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text("📞", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = customer.phone,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Email row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text("✉️", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = customer.email,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }

            if (customer.gstin.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text("🆔", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GSTIN: ${customer.gstin}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (customer.address.isNotBlank() || customer.state.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text("📍", fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    val fullLocation = listOfNotNull(
                        customer.address.takeIf { it.isNotBlank() },
                        customer.state.takeIf { it.isNotBlank() }
                    ).joinToString(", ")
                    Text(
                        text = fullLocation,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            }
            
            if (customer.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "\"${customer.notes}\"",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("Premium") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    
    val catList = listOf("Premium", "Wholesale", "Regular")
    val gstRegex = Regex("^[0-9]{2}[a-zA-Z]{5}[0-9]{4}[a-zA-Z]{1}[1-9a-zA-Z]{1}[a-zA-Z0-9]{1}[0-9a-zA-Z]{1}$")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Add New Customer",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g. John Doe") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Customer Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    catList.forEach { tier ->
                        FilterChip(
                            selected = (selectedCat == tier),
                            onClick = { selectedCat = tier },
                            label = { Text(tier) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number *") },
                    placeholder = { Text("+91 98765 43210") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    placeholder = { Text("email@company.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it.uppercase() },
                    label = { Text("GSTIN (Optional)") },
                    placeholder = { Text("e.g. 22AAAAA1111A1Z1") },
                    singleLine = true,
                    isError = gstin.isNotBlank() && !gstin.matches(gstRegex),
                    supportingText = {
                        if (gstin.isNotBlank() && !gstin.matches(gstRegex)) {
                            Text("Must be 15-digit alphanumeric GST format", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("15-digit Tax Identification Number")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Billing Address") },
                    placeholder = { Text("Shop/Home address, Street, City") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    label = { Text("State (GST Billing)") },
                    placeholder = { Text("e.g. Maharashtra, Karnataka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Preferences & Notes") },
                    placeholder = { Text("Loyalty preferences or special requests...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isBlank() || phone.isBlank()) {
                                errorMsg = "Name and Phone values are required."
                            } else if (gstin.isNotBlank() && !gstin.matches(gstRegex)) {
                                errorMsg = "Invalid GSTIN format. Must be 15 alphanumeric characters (e.g. 22AAAAA1111A1Z1)."
                            } else {
                                onSave(name, selectedCat, phone, email, notes, gstin, address, state)
                            }
                        },
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Save Customer")
                    }
                }
            }
        }
    }
}


// ==========================================================
// 4. AI BUSINESS INSIGHTS PANEL (WEEKLY BEST SELLERS CANVAS CHART, REORDERS, LIVE CHAT)
// ==========================================================
@Composable
fun AiInsightsScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val chatHistory by viewModel.chatHistory.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    val products by viewModel.products.collectAsState()
    
    var textInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Column(modifier = modifier.fillMaxSize()) {
        
        // Non-scrollable welcome section matching header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("🤖", fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "AI Business Insights",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ask me anything about your current inventory limits or transaction logs.",
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        // Chat History & Integrated Cards Scroll block
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            
            // --- INSIGHT CARD 1: BEST SELLERS INTERACTIVE COLUMN CHART ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Weekly Best Sellers",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Last 7 Days",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Direct Column Heights representation simulating real product sales stats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val barData = listOf(
                            Pair("Espresso", 0.9f),
                            Pair("Latte", 0.75f),
                            Pair("Pastry", 0.6f),
                            Pair("Mocha", 0.45f),
                            Pair("Tea", 0.3f)
                        )
                        
                        barData.forEach { (label, pct) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .fillMaxHeight(pct)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your Espresso Blend sales increased by 12% compared to last week.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // --- INSIGHT CARD 2: ACTIONABLE REORDER SUGGESTIONS (STOCK BUMPS ON TAP) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⚠️", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reorder Suggestions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val lowStockProducts = products.filter { it.availableStock <= it.lowStockThreshold }
                        if (lowStockProducts.isEmpty()) {
                            Text(
                                "All product lines are safely stocked. No critical shortages detected!",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            lowStockProducts.take(2).forEach { prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${prod.availableStock} units left", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    Button(
                                        onClick = {
                                            // Actionable quick-reorder increasing stock by 20 units instantly!
                                            viewModel.updateProductStock(prod, prod.availableStock + 20)
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Reorder +20", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // --- INSIGHT CARD 3: SALES TREND TEXT SUMMARY ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sales Summary",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Daily average revenue is up 5.4%. The peak hour occurred at 10:15 AM on Tuesday. Key takeaway: Morning rush efficiency has improved, but stock levels for perishables should be increased by 15% on weekends to meet rising demand.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))
            
            // Real Chat interactions
            chatHistory.forEach { msg ->
                val isAssistant = msg.sender == "assistant"
                val cardBg = if (isAssistant) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer
                val cardTextCol = if (isAssistant) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
                val alignment = if (isAssistant) Alignment.Start else Alignment.End
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = alignment
                ) {
                    // Sender Label info
                    Text(
                        text = if (isAssistant) "🤖 Assistant" else "👤 Manager",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBg)
                            .padding(12.dp)
                            .widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = cardTextCol,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
            
            if (isAiLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            
            // Scroll buffer anchor
            LaunchedEffect(chatHistory.size) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
        }
        
        // Chat Quick Suggestion Chips
        val suggestionPrompts = listOf("Best-sellers this week", "Sales summary", "Reorder suggestions")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestionPrompts.forEach { chip ->
                Button(
                    onClick = {
                        viewModel.sendAiMessage(chip)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(chip, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        
        // Chat text entry block
        Surface(
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Ask AI about sales...", fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                
                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendAiMessage(textInput)
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(99.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send AI query",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}


// ==========================================================
// 5. DASHBOARD SCREEN (HIGH LEVEL STATS SNAPSHOT & GENERAL METRICS)
// ==========================================================
@Composable
fun DashboardScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val saleInvoices by viewModel.saleInvoices.collectAsState()

    // Fully combined state metrics
    val totalSales by viewModel.totalSales.collectAsState()
    val totalInvoiceAmount by viewModel.totalInvoiceAmount.collectAsState()
    val totalPurchaseAmount by viewModel.totalPurchaseAmount.collectAsState()
    val totalExpenses by viewModel.totalExpenses.collectAsState()
    val paymentsReceived by viewModel.paymentsReceived.collectAsState()
    val pendingPayments by viewModel.pendingPayments.collectAsState()
    val finalTotalBalance by viewModel.finalTotalBalance.collectAsState()

    // Dialog state variables
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    val lowStockThresholdCount = products.filter { it.availableStock <= it.lowStockThreshold }.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // 1. Balance/Hero Card - Final Total Balance
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("final_balance_hero_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Final Total Balance",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = viewModel.formatCurrency(finalTotalBalance),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("final_total_balance_text")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.35f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "⚖️",
                                fontSize = 20.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFF386A20))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "LIVE DATA",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "Synced secure corporate database ledger",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Expanded Two-Column Financial Metric Dashboard Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Financial Dashboard Ledger",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(title = "Total Sales", value = viewModel.formatCurrency(totalSales), emoji = "💰", color = Color(0xFF1976D2), modifier = Modifier.weight(1f).testTag("card_total_sales"))
                    DashboardMetricCard(title = "Total Invoiced", value = viewModel.formatCurrency(totalInvoiceAmount), emoji = "📄", color = Color(0xFF7B1FA2), modifier = Modifier.weight(1f).testTag("card_total_invoiced"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(title = "Total Purchased", value = viewModel.formatCurrency(totalPurchaseAmount), emoji = "🛒", color = Color(0xFFE64A19), modifier = Modifier.weight(1f).testTag("card_total_purchased"))
                    DashboardMetricCard(title = "Total Expenses", value = viewModel.formatCurrency(totalExpenses), emoji = "📉", color = Color(0xFFD32F2F), modifier = Modifier.weight(1f).testTag("card_total_expenses"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardMetricCard(title = "Payments Recv", value = viewModel.formatCurrency(paymentsReceived), emoji = "📥", color = Color(0xFF388E3C), modifier = Modifier.weight(1f).testTag("card_payments_received"))
                    DashboardMetricCard(title = "Pending Pyts", value = viewModel.formatCurrency(pendingPayments), emoji = "⏳", color = Color(0xFFFBC02D), modifier = Modifier.weight(1f).testTag("card_pending_payments"))
                }
            }
        }

        // Accounting Rapid Actions Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Automated Accounting Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showExpenseDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                            modifier = Modifier.weight(1f).testTag("btn_action_expense"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text("💸 +Expense", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Button(
                            onClick = { showPurchaseDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF4511E)),
                            modifier = Modifier.weight(1f).testTag("btn_action_purchase"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text("🛍️ +Purchase", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Button(
                            onClick = { showPaymentDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047)),
                            modifier = Modifier.weight(1f).testTag("btn_action_payment"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text("💳 +Payment", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
        
        // 2. Navigation Quick Shortcuts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionItem(
                    emojiSymbol = "💸",
                    label = "Sales",
                    onClick = { viewModel.selectTab("sales") }
                )
                QuickActionItem(
                    emojiSymbol = "📦",
                    label = "Store",
                    onClick = { viewModel.selectTab("products") }
                )
                QuickActionItem(
                    emojiSymbol = "📊",
                    label = "Stats",
                    onClick = { viewModel.selectTab("reports") }
                )
                QuickActionItem(
                    emojiSymbol = "⚙️",
                    label = "More",
                    onClick = { viewModel.toggleCurrency() }
                )
            }
        }

        // Business Performance Charts & Diagrams
        item {
            BusinessDiagramSummary(
                sales = sales,
                products = products,
                viewModel = viewModel
            )
        }

        // 3. Recent Activity List
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Activity",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { viewModel.selectTab("sales") }) {
                        Text(
                            text = "See all",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Show real transactions if we have them, else fall back to beautiful mockup placeholders
                val activeSales = sales.take(3)
                if (activeSales.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecentActivityCard(
                            title = "Initech Corp",
                            subtitle = "Hardware purchase ledger",
                            priceText = viewModel.formatCurrency(1299.0),
                            isRefund = false,
                            categorySymbol = "💼"
                        )
                        RecentActivityCard(
                            title = "The Bistro dining",
                            subtitle = "Client lunch catering",
                            priceText = viewModel.formatCurrency(84.50),
                            isRefund = true,
                            categorySymbol = "🍔"
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeSales.forEach { tx ->
                            val isRefund = tx.status.equals("REFUNDED", ignoreCase = true) || tx.status.equals("NULLED", ignoreCase = true)
                            RecentActivityCard(
                                title = tx.customerName.ifEmpty { "Default Ledger Sale" },
                                subtitle = "${tx.productName} (Qty: ${tx.quantity}) ${if (tx.status == "NULLED") "[NULLED]" else ""}",
                                priceText = viewModel.formatCurrency(tx.totalAmount),
                                isRefund = isRefund,
                                categorySymbol = if (tx.status == "NULLED") "⚠️" else if (isRefund) "🍎" else "📦"
                            )
                        }
                    }
                }
            }
        }
        
        // 4. Warehouse Coverage & Bento cells
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Client ledger
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Active Accounts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${customers.size}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                // Low stock warnings
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Low Stock Warning", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$lowStockThresholdCount lines",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (lowStockThresholdCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        
        // Shortage alerts warning strip
        if (lowStockThresholdCount > 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFDAD6)),
                    border = BorderStroke(1.dp, Color(0xFFBA1A1A))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("⚠️", fontSize = 24.sp)
                        Column {
                            Text(
                                "Critical Shortage Alert",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF410002)
                            )
                            Text(
                                "Currently, $lowStockThresholdCount lines rest under safety margins. Re-order is recommended.",
                                fontSize = 12.sp,
                                color = Color(0xFF410002).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
        
        // Bottom margin spacer
        item { Spacer(modifier = Modifier.height(82.dp)) }
    }

    // Interactive Accounting Dialogs
    if (showExpenseDialog) {
        var desc by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Rent") }
        var dt by remember { mutableStateOf(SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date())) }
        val categories = listOf("Rent", "Utility", "Salary", "Transport", "Marketing", "Other")

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Record Expense", fontWeight = FontWeight.Bold, modifier = Modifier.testTag("expense_dialog_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Expense Description") },
                        modifier = Modifier.fillMaxWidth().testTag("expense_desc_input")
                    )
                    OutlinedTextField(
                        value = amt,
                        onValueChange = { amt = it },
                        label = { Text("Amount") },
                        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                    )
                    Text("Select Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.take(3).forEach { ct ->
                            ElevatedFilterChip(
                                selected = cat == ct,
                                onClick = { cat = ct },
                                label = { Text(ct, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.drop(3).forEach { ct ->
                            ElevatedFilterChip(
                                selected = cat == ct,
                                onClick = { cat = ct },
                                label = { Text(ct, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dt,
                        onValueChange = { dt = it },
                        label = { Text("Date (dd-MMM-yyyy)") },
                        modifier = Modifier.fillMaxWidth().testTag("expense_date_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedAmt = amt.toDoubleOrNull() ?: 0.0
                        if (desc.isNotEmpty() && parsedAmt > 0.0) {
                            viewModel.addExpense(desc, parsedAmt, cat, dt)
                            showExpenseDialog = false
                        }
                    },
                    modifier = Modifier.testTag("expense_dialog_confirm_btn")
                ) {
                    Text("Add Expense")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPurchaseDialog) {
        var billNo by remember { mutableStateOf("") }
        var vend by remember { mutableStateOf("") }
        var amt by remember { mutableStateOf("") }
        var dt by remember { mutableStateOf(SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date())) }

        AlertDialog(
            onDismissRequest = { showPurchaseDialog = false },
            title = { Text("Record Purchase", fontWeight = FontWeight.Bold, modifier = Modifier.testTag("purchase_dialog_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = billNo,
                        onValueChange = { billNo = it },
                        label = { Text("Bill/Purchase No (e.g., PUR-1002)") },
                        modifier = Modifier.fillMaxWidth().testTag("purchase_bill_input")
                    )
                    OutlinedTextField(
                        value = vend,
                        onValueChange = { vend = it },
                        label = { Text("Vendor Name") },
                        modifier = Modifier.fillMaxWidth().testTag("purchase_vendor_input")
                    )
                    OutlinedTextField(
                        value = amt,
                        onValueChange = { amt = it },
                        label = { Text("Purchase Grand Total") },
                        modifier = Modifier.fillMaxWidth().testTag("purchase_amount_input")
                    )
                    OutlinedTextField(
                        value = dt,
                        onValueChange = { dt = it },
                        label = { Text("Date (dd-MMM-yyyy)") },
                        modifier = Modifier.fillMaxWidth().testTag("purchase_date_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedAmt = amt.toDoubleOrNull() ?: 0.0
                        if (billNo.isNotEmpty() && vend.isNotEmpty() && parsedAmt > 0.0) {
                            viewModel.recordPurchaseProgrammatic(billNo, vend, parsedAmt, dt)
                            showPurchaseDialog = false
                        }
                    },
                    modifier = Modifier.testTag("purchase_dialog_confirm_btn")
                ) {
                    Text("Add Purchase")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPurchaseDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPaymentDialog) {
        var activeTabIndex by remember { mutableStateOf(0) }
        var selectedInvoiceNo by remember { mutableStateOf("") }
        var customerName by remember { mutableStateOf("") }
        var amtText by remember { mutableStateOf("") }
        var paymentMethod by remember { mutableStateOf("UPI") }
        var dt by remember { mutableStateOf(SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date())) }

        val pendingInvoicesList = saleInvoices.filter { it.paymentStatus.uppercase(Locale.getDefault()) == "DUE" }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Record Payment Received", fontWeight = FontWeight.Bold, modifier = Modifier.testTag("payment_dialog_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { activeTabIndex = 0 },
                            colors = ButtonDefaults.buttonColors(containerColor = if (activeTabIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                        ) {
                            Text("Resolve Invoice", color = if (activeTabIndex == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { activeTabIndex = 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = if (activeTabIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                        ) {
                            Text("Direct Payment", color = if (activeTabIndex == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (activeTabIndex == 0) {
                        // Resolve Invoices tab
                        if (pendingInvoicesList.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No pending 'DUE' invoices in register.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }
                        } else {
                            Text("Select Pending Invoice to mark PAID:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            
                            LazyColumn(modifier = Modifier.height(180.dp).fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))) {
                                items(pendingInvoicesList) { inv ->
                                    val isSelected = selectedInvoiceNo == inv.invoiceNo
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                            .clickable { selectedInvoiceNo = inv.invoiceNo }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(inv.invoiceNo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(inv.customerName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(viewModel.formatCurrency(inv.totalAmount), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    } else {
                        // Direct Payment received tab
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Customer Name") },
                            modifier = Modifier.fillMaxWidth().testTag("payment_cust_input")
                        )
                        OutlinedTextField(
                            value = amtText,
                            onValueChange = { amtText = it },
                            label = { Text("Amount Received") },
                            modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                        )
                        Text("Payment Method:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("UPI", "CASH", "CARD", "BANK").forEach { m ->
                                ElevatedFilterChip(
                                    selected = paymentMethod == m,
                                    onClick = { paymentMethod = m },
                                    label = { Text(m, fontSize = 11.sp) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = dt,
                            onValueChange = { dt = it },
                            label = { Text("Date (dd-MMM-yyyy)") },
                            modifier = Modifier.fillMaxWidth().testTag("payment_date_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (activeTabIndex == 0) {
                            if (selectedInvoiceNo.isNotEmpty()) {
                                viewModel.updateSaleInvoicePaymentStatus(selectedInvoiceNo, "PAID")
                                showPaymentDialog = false
                            }
                        } else {
                            val parsedAmt = amtText.toDoubleOrNull() ?: 0.0
                            if (customerName.isNotEmpty() && parsedAmt > 0.0) {
                                viewModel.addPaymentReceived("Direct Payment", customerName, parsedAmt, paymentMethod, dt)
                                showPaymentDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("payment_dialog_confirm_btn")
                ) {
                    Text(if (activeTabIndex == 0) "Resolve Invoice" else "Add Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(emoji, fontSize = 16.sp)
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = color
            )
        }
    }
}

@Composable
fun QuickActionItem(
    emojiSymbol: String,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.width(68.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emojiSymbol,
                fontSize = 24.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun RecentActivityCard(
    title: String,
    subtitle: String,
    priceText: String,
    isRefund: Boolean,
    categorySymbol: String,
    modifier: Modifier = Modifier
) {
    val iconBg = if (isRefund) Color(0xFFFFDAD6) else Color(0xFFD3E3FD)
    val textAndPriceColor = if (isRefund) Color(0xFFB3261E) else Color(0xFF386A20)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = categorySymbol, fontSize = 20.sp)
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Text(
                text = (if (isRefund) "-" else "+") + priceText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = textAndPriceColor
            )
        }
    }
}

@Composable
fun BusinessDiagramSummary(
    sales: List<SaleTransaction>,
    products: List<Product>,
    viewModel: RetailViewModel
) {
    var selectedChartTab by remember { mutableStateOf(0) } // 0 = Sales Trend, 1 = Category Weights

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header & Tab selections
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Business Analytics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                // Mini Tab buttons
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selectedChartTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedChartTab = 0 }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Sales",
                            color = if (selectedChartTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selectedChartTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedChartTab = 1 }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Category",
                            color = if (selectedChartTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            if (selectedChartTab == 0) {
                // RENDER SALES GRAPH
                var selectedBarIndex by remember { mutableStateOf(-1) }
                
                val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                
                // Generate relative daily heights based on actual sales data with a basic baseline
                val baseAmounts = floatArrayOf(240f, 480f, 150f, 920f, 650f, 320f, 110f)
                
                sales.forEach { tx ->
                    if (tx.status == "PAID") {
                        val index = when {
                            tx.timeLabel.contains("Mon", true) -> 0
                            tx.timeLabel.contains("Tue", true) -> 1
                            tx.timeLabel.contains("Wed", true) -> 2
                            tx.timeLabel.contains("Thu", true) -> 3
                            tx.timeLabel.contains("Fri", true) -> 4
                            tx.timeLabel.contains("Sat", true) -> 5
                            tx.timeLabel.contains("Sun", true) -> 6
                            else -> tx.id % 7
                        }
                        baseAmounts[index] += tx.totalAmount.toFloat() / 10f
                    }
                }
                
                val maxVal = baseAmounts.maxOrNull()?.coerceAtLeast(1f) ?: 100f
                
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        baseAmounts.forEachIndexed { idx, value ->
                            val normalizedHeight = ((value / maxVal) * 100).dp
                            
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedBarIndex = if (selectedBarIndex == idx) -1 else idx }
                            ) {
                                // Dynamic Tooltip Balloon on Tap
                                AnimatedVisibility(
                                    visible = selectedBarIndex == idx,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.inverseSurface)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = viewModel.formatCurrency(value.toDouble()),
                                            color = MaterialTheme.colorScheme.inverseOnSurface,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                
                                // Gradient Bar Column
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(normalizedHeight.coerceAtLeast(12.dp))
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = if (selectedBarIndex == idx) {
                                                    listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
                                                } else {
                                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                                }
                                            )
                                        )
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // X-Axis Labels Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        daysOfWeek.forEachIndexed { idx, day ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedBarIndex == idx) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedBarIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // CATEGORY INVENTORY VALUATION SLIDES
                val categoryMap = mutableMapOf<String, Double>()
                products.forEach { p ->
                    val cat = p.category.uppercase(Locale.ROOT)
                    val value = p.availableStock * p.unitPrice
                    categoryMap[cat] = (categoryMap[cat] ?: 0.0) + value
                }
                
                if (categoryMap.isEmpty()) {
                    categoryMap["ELECTRICAL"] = 12000.0
                    categoryMap["COMPUTING"] = 28000.0
                    categoryMap["LIGHTING"] = 7000.0
                    categoryMap["OFFICE"] = 4500.0
                }
                
                val totalValue = categoryMap.values.sum().coerceAtLeast(1.0)
                
                val colors = listOf(
                    Color(0xFF6750A4), 
                    Color(0xFF038575), 
                    Color(0xFFE06C00), 
                    Color(0xFF0061A4), 
                    Color(0xFFBA1A1A), 
                    Color(0xFF4F612B)
                )
                
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Multi-segmented layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                    ) {
                        var index = 0
                        categoryMap.forEach { (cat, valUSD) ->
                            val weight = (valUSD / totalValue).toFloat()
                            if (weight > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .fillMaxHeight()
                                        .background(colors[index % colors.size])
                                )
                                index++
                            }
                        }
                    }
                    
                    val categoryList = categoryMap.toList().sortedByDescending { it.second }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categoryList.take((categoryList.size + 1) / 2).forEachIndexed { localIdx, (cat, valUSD) ->
                                val overallIdx = localIdx
                                val percentage = (valUSD / totalValue * 100).toInt()
                                LegendItem(
                                    category = cat,
                                    valueText = viewModel.formatCurrency(valUSD),
                                    percentText = "$percentage%",
                                    color = colors[overallIdx % colors.size]
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val halfSize = (categoryList.size + 1) / 2
                            categoryList.drop(halfSize).forEachIndexed { localIdx, (cat, valUSD) ->
                                val overallIdx = halfSize + localIdx
                                val percentage = (valUSD / totalValue * 100).toInt()
                                LegendItem(
                                    category = cat,
                                    valueText = viewModel.formatCurrency(valUSD),
                                    percentText = "$percentage%",
                                    color = colors[overallIdx % colors.size]
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(
    category: String,
    valueText: String,
    percentText: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (category == "COMPUTING") "Electronics" else category,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Text(
            text = percentText,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun GstCalculatorScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val isUsd by viewModel.isUsd.collectAsState()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    
    // Calculator States
    var currentInput by remember { mutableStateOf("0") }
    var expressionInput by remember { mutableStateOf("") }
    var runningValue by remember { mutableStateOf(0.0) }
    var currentOperator by remember { mutableStateOf("") }
    var isNewOperand by remember { mutableStateOf(true) }
    
    // GST Calculation States
    var hasCalculatedGst by remember { mutableStateOf(false) }
    var gstRate by remember { mutableStateOf(18.0) }
    var gstMode by remember { mutableStateOf("ADD") } // "ADD" or "REMOVE"
    var baseAmount by remember { mutableStateOf(0.0) }
    var gstAmount by remember { mutableStateOf(0.0) }
    var cgstAmount by remember { mutableStateOf(0.0) }
    var sgstAmount by remember { mutableStateOf(0.0) }
    var totalAmount by remember { mutableStateOf(0.0) }
    
    // Copy toast indicator
    var showCopyFeedback by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    
    // Format helper for currency
    fun formatCalcCurrency(amount: Double): String {
        return if (isUsd) {
            val formatter = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.US)
            formatter.format(amount)
        } else {
            val formatter = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "IN"))
            formatter.format(amount).replace("INR", "₹").replace("Rs.", "₹")
        }
    }
    
    fun formatDoubleForDisplay(value: Double): String {
        if (value.isInfinite() || value.isNaN()) return "Error"
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            val rounded = Math.round(value * 10000.0) / 10000.0
            rounded.toString()
        }
    }
    
    // Calculate GST based on mode and rate
    fun calculateGstForValue(value: Double, rate: Double, mode: String) {
        gstRate = rate
        gstMode = mode
        if (mode == "ADD") {
            baseAmount = value
            gstAmount = value * (rate / 100.0)
            totalAmount = value + gstAmount
        } else {
            totalAmount = value
            baseAmount = value / (1.0 + (rate / 100.0))
            gstAmount = totalAmount - baseAmount
        }
        cgstAmount = gstAmount / 2.0
        sgstAmount = gstAmount / 2.0
        hasCalculatedGst = true
    }
    
    // Safe evaluation of any operation before taking the next operator
    fun safeEvaluatePendingOperator(newInputValue: Double) {
        if (currentOperator.isNotEmpty()) {
            runningValue = when (currentOperator) {
                "+" -> runningValue + newInputValue
                "-" -> runningValue - newInputValue
                "×" -> runningValue * newInputValue
                "÷" -> if (newInputValue != 0.0) runningValue / newInputValue else 0.0
                "%" -> runningValue * (newInputValue / 100.0)
                else -> newInputValue
            }
            currentInput = formatDoubleForDisplay(runningValue)
        } else {
            runningValue = newInputValue
        }
    }
    
    // Calculator click handlers
    fun handleDigitPress(digit: String) {
        if (isNewOperand || currentInput == "0") {
            currentInput = digit
            isNewOperand = false
        } else {
            currentInput += digit
        }
    }
    
    fun handleDecimalPress() {
        if (isNewOperand) {
            currentInput = "0."
            isNewOperand = false
        } else if (!currentInput.contains(".")) {
            currentInput += "."
        }
    }
    
    fun handleDoubleZeroPress() {
        if (isNewOperand || currentInput == "0") {
            currentInput = "0"
            isNewOperand = false
        } else {
            currentInput += "00"
        }
    }
    
    fun handleOperatorPress(op: String) {
        val num = currentInput.toDoubleOrNull() ?: 0.0
        safeEvaluatePendingOperator(num)
        currentOperator = op
        expressionInput = "${formatDoubleForDisplay(runningValue)} $op"
        isNewOperand = true
    }
    
    fun handleEqualsPress() {
        val num = currentInput.toDoubleOrNull() ?: 0.0
        safeEvaluatePendingOperator(num)
        expressionInput = ""
        currentOperator = ""
        isNewOperand = true
    }
    
    fun handlePercentPress() {
        val num = currentInput.toDoubleOrNull() ?: 0.0
        val finalPercentValue = if (currentOperator == "+" || currentOperator == "-") {
            runningValue * (num / 100.0)
        } else {
            num / 100.0
        }
        currentInput = formatDoubleForDisplay(finalPercentValue)
    }
    
    fun handleBackspacePress() {
        if (currentInput.length > 1) {
            currentInput = currentInput.dropLast(1)
        } else {
            currentInput = "0"
        }
    }
    
    fun handleAcPress() {
        currentInput = "0"
        expressionInput = ""
        runningValue = 0.0
        currentOperator = ""
        isNewOperand = true
        hasCalculatedGst = false
    }

    Scaffold(
        topBar = {
            // Elegant simple M3 Title Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GST Calculator Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Dual-mode rapid pricing & finance engine",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Display Section
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        // Current expression line
                        Text(
                            text = if (expressionInput.isEmpty()) " " else expressionInput,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        // Large input line
                        Text(
                            text = currentInput,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            
            // Action Utility Line: Copy and Share
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val num = currentInput.toDoubleOrNull() ?: 0.0
                            calculateGstForValue(num, gstRate, gstMode)
                            
                            val report = """
                                === GST Calculation ===
                                Mode: ${if (gstMode == "ADD") "Add GST (Exclusive)" else "Remove GST (Inclusive)"}
                                Rate: $gstRate%
                                Base Value: ${formatCalcCurrency(baseAmount)}
                                CGST (Central): ${formatCalcCurrency(cgstAmount)}
                                SGST (State): ${formatCalcCurrency(sgstAmount)}
                                Total Tax: ${formatCalcCurrency(gstAmount)}
                                Final Gross: ${formatCalcCurrency(totalAmount)}
                            """.trimIndent()
                            
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(report))
                            showCopyFeedback = true
                            coroutineScope.launch {
                                kotlinx.coroutines.delay(1800)
                                showCopyFeedback = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(text = "📋 Copy Report", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    Button(
                        onClick = {
                            handleAcPress()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(text = "🧹 Clear (AC)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            // Notification toast for copys
            item {
                AnimatedVisibility(
                    visible = showCopyFeedback,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.inverseSurface)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "GST report copied securely to clipboard!",
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            // Invoice GST Breakdown Card
            item {
                AnimatedVisibility(
                    visible = hasCalculatedGst,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().animateContentSize(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Header matching mockup invoices
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (gstMode == "ADD") "Exclusive Ledger (Add GST)" else "Inclusive Ledger (Reduce GST)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp,
                                    color = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            if (gstMode == "ADD") MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${gstRate}% GST Slab",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (gstMode == "ADD") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Rows of details
                            GstRowItem(
                                label = "Net / Base Amount:",
                                value = formatCalcCurrency(baseAmount),
                                isBold = gstMode == "REMOVE",
                                isMain = false,
                                containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            GstRowItem(
                                label = "Central GST (CGST) @ ${gstRate / 2}%:",
                                value = formatCalcCurrency(cgstAmount),
                                isBold = false,
                                isMain = false,
                                containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            GstRowItem(
                                label = "State GST (SGST) @ ${gstRate / 2}%:",
                                value = formatCalcCurrency(sgstAmount),
                                isBold = false,
                                isMain = false,
                                containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            GstRowItem(
                                label = "Total Tax Value:",
                                value = formatCalcCurrency(gstAmount),
                                isBold = true,
                                isMain = false,
                                containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.2f)
                            )
                            
                            GstRowItem(
                                label = "Gross / Total Price:",
                                value = formatCalcCurrency(totalAmount),
                                isBold = true,
                                isMain = true,
                                containerColor = if (gstMode == "ADD") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
            
            // Positive GST Slabs Row (+ Rate%)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Add GST (Base Price Exclusive)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val posRates = listOf(3.0, 5.0, 12.0, 18.0, 28.0, 40.0)
                        posRates.forEach { rate ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (hasCalculatedGst && gstRate == rate && gstMode == "ADD") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        val num = currentInput.toDoubleOrNull() ?: 0.0
                                        calculateGstForValue(num, rate, "ADD")
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${formatDoubleForDisplay(rate)}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasCalculatedGst && gstRate == rate && gstMode == "ADD") MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            
            // Negative GST Slabs Row (- Rate%)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Remove GST (Inclusive Premium)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val negRates = listOf(3.0, 5.0, 12.0, 18.0, 28.0, 40.0)
                        negRates.forEach { rate ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (hasCalculatedGst && gstRate == rate && gstMode == "REMOVE") MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        val num = currentInput.toDoubleOrNull() ?: 0.0
                                        calculateGstForValue(num, rate, "REMOVE")
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "-${formatDoubleForDisplay(rate)}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasCalculatedGst && gstRate == rate && gstMode == "REMOVE") MaterialTheme.colorScheme.onTertiary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            
            // Gridded Numeric Calculator Panel
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val gridLayout = listOf(
                        listOf("7", "8", "9", "÷", "="),
                        listOf("4", "5", "6", "×", "⌫"),
                        listOf("1", "2", "3", "-", "AC"),
                        listOf("0", "00", ".", "+", "%")
                    )
                    
                    gridLayout.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowKeys.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            when (key) {
                                                "=" -> MaterialTheme.colorScheme.primary
                                                "AC" -> MaterialTheme.colorScheme.errorContainer
                                                "+", "-", "×", "÷", "%" -> MaterialTheme.colorScheme.secondaryContainer
                                                "⌫" -> MaterialTheme.colorScheme.surfaceVariant
                                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                            }
                                        )
                                        .clickable {
                                            when (key) {
                                                "0", "1", "2", "3", "4", "5", "6", "7", "8", "9" -> handleDigitPress(key)
                                                "." -> handleDecimalPress()
                                                "00" -> handleDoubleZeroPress()
                                                "⌫" -> handleBackspacePress()
                                                "AC" -> handleAcPress()
                                                "+", "-", "×", "÷" -> {
                                                    val cleanOp = if (key == "×") "×" else if (key == "÷") "÷" else key
                                                    handleOperatorPress(cleanOp)
                                                }
                                                "%" -> handlePercentPress()
                                                "=" -> handleEqualsPress()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (key == "⌫") {
                                        Text(
                                            text = "⌫",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (key) {
                                                "=" -> MaterialTheme.colorScheme.onPrimary
                                                "AC" -> MaterialTheme.colorScheme.onErrorContainer
                                                "+", "-", "×", "÷", "%" -> MaterialTheme.colorScheme.onSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Spacer for perfect ergonomic clearance
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
fun GstRowItem(
    label: String,
    value: String,
    isBold: Boolean,
    isMain: Boolean,
    containerColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (isMain) 15.sp else 13.sp,
            fontWeight = if (isMain) FontWeight.Black else if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = containerColor.copy(alpha = if (isMain) 1.0f else 0.8f)
        )
        Text(
            text = value,
            fontSize = if (isMain) 18.sp else 14.sp,
            fontWeight = if (isMain) FontWeight.Black else if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.Monospace,
            color = containerColor
        )
    }
}
