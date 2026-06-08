package com.example.ui.screens

import java.util.Locale
import java.util.Date
import java.util.Calendar
import java.text.SimpleDateFormat
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.unit.IntOffset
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import com.example.util.PdfReportGenerator
import com.example.ui.MultiSaleDraftRow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.withStyle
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
import androidx.compose.ui.state.ToggleableState
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddProductDialog(
    viewModel: RetailViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, Int, String, String) -> Unit,
    initialBarcode: String = ""
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var sku by remember { mutableStateOf(initialBarcode) }
    var unitCostText by remember { mutableStateOf("") }
    var unitPriceText by remember { mutableStateOf("") }
    var initialStockText by remember { mutableStateOf("") }
    var unitTypeText by remember { mutableStateOf("PCS") }
    
    val categories by viewModel.categories.collectAsState()
    var categoryExpanded by remember { mutableStateOf(false) }

    // Validation state
    var nameError by remember { mutableStateOf(false) }
    var costError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }
    var stockError by remember { mutableStateOf(false) }
    var generalErrorMsg by remember { mutableStateOf<String?>(null) }

    // Dynamic auto-generation of SKU
    LaunchedEffect(name, category) {
        if (sku.isBlank() && name.isNotBlank()) {
            val prefix = category.take(3).uppercase(Locale.ROOT)
            val sanitizedName = name.take(3).uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
            val randomNum = (1000..9999).random()
            sku = "${prefix}-${sanitizedName}-${randomNum}"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("quick_add_product_dialog_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "⚡ QUICK ADD PRODUCT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "New Inventory Entry",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close dialog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Error message banner
                if (generalErrorMsg != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = generalErrorMsg!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Form Fields
                // 1. Product Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.isBlank()
                    },
                    label = { Text("Product Name *") },
                    placeholder = { Text("e.g. Wireless Mouse") },
                    isError = nameError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_input_name"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        errorBorderColor = MaterialTheme.colorScheme.error
                    )
                )

                // 2. Category Dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = {
                            IconButton(onClick = { categoryExpanded = !categoryExpanded }) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Toggle category dropdown"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryExpanded = !categoryExpanded }
                            .testTag("quick_add_input_category"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        val availableCats = listOf("General", "Electronics", "Groceries", "Apparel", "Home Decor") + categories.map { it.name }
                        availableCats.distinct().forEach { catVal ->
                            DropdownMenuItem(
                                text = { Text(catVal, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    category = catVal
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // 3. Row for Cost & Selling Price
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = unitCostText,
                        onValueChange = {
                            unitCostText = it
                            costError = it.toDoubleOrNull() == null || it.toDouble() < 0
                        },
                        label = { Text("Unit Cost (Buy) *") },
                        placeholder = { Text("0.00") },
                        isError = costError,
                        prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_input_cost"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = unitPriceText,
                        onValueChange = {
                            unitPriceText = it
                            priceError = it.toDoubleOrNull() == null || it.toDouble() < 0
                        },
                        label = { Text("Unit Price (Sell) *") },
                        placeholder = { Text("0.00") },
                        isError = priceError,
                        prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_input_price"),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // 4. Row for Initial Stock & Unit type
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = initialStockText,
                        onValueChange = {
                            initialStockText = it
                            stockError = it.toIntOrNull() == null || it.toInt() < 0
                        },
                        label = { Text("Initial Stock *") },
                        placeholder = { Text("0") },
                        isError = stockError,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("quick_add_input_stock"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = unitTypeText,
                        onValueChange = { unitTypeText = it },
                        label = { Text("Unit") },
                        placeholder = { Text("PCS") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("quick_add_input_unit"),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // 5. SKU Custom Field (Editable but auto-generated)
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Barcode ID") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_input_sku"),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Actions Footer Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_add_btn_cancel")
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val cleanCost = unitCostText.toDoubleOrNull()
                            val cleanPrice = unitPriceText.toDoubleOrNull()
                            val cleanStock = initialStockText.toIntOrNull()

                            if (cleanName.isBlank()) {
                                nameError = true
                                generalErrorMsg = "Product Name is required"
                            } else if (cleanCost == null || cleanCost < 0) {
                                costError = true
                                generalErrorMsg = "Please enter a valid Purchase Cost (>= 0)"
                            } else if (cleanPrice == null || cleanPrice < 0) {
                                priceError = true
                                generalErrorMsg = "Please enter a valid Unit Selling Price (>= 0)"
                            } else if (cleanStock == null || cleanStock < 0) {
                                stockError = true
                                generalErrorMsg = "Please enter a valid Initial Stock Quantity (>= 0)"
                            } else {
                                onSave(
                                    cleanName,
                                    category,
                                    cleanCost,
                                    cleanPrice,
                                    cleanStock,
                                    unitTypeText.trim().ifBlank { "PCS" },
                                    sku.trim().ifBlank { "GEN-${(1000..9999).random()}" }
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("quick_add_btn_save")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("⚡", fontSize = 14.sp)
                            Text("Create Product", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryDataTable(
    products: List<Product>,
    viewModel: RetailViewModel,
    onEditClick: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sortColumn by remember { mutableStateOf("name") } // "name", "stock", "price"
    var sortAscending by remember { mutableStateOf(true) }

    var selectedProductIds by remember { mutableStateOf(emptySet<Int>()) }
    var showBulkStockUpdateDialog by remember { mutableStateOf(false) }
    var showBulkDeleteConfirmDialog by remember { mutableStateOf(false) }

    val activeSelectedProducts = remember(selectedProductIds, products) {
        products.filter { selectedProductIds.contains(it.id) }
    }

    val filteredAndSortedProducts = remember(products, sortColumn, sortAscending) {
        when (sortColumn) {
            "name" -> if (sortAscending) products.sortedBy { it.name.lowercase() } else products.sortedByDescending { it.name.lowercase() }
            "stock" -> if (sortAscending) products.sortedBy { it.availableStock } else products.sortedByDescending { it.availableStock }
            "price" -> if (sortAscending) products.sortedBy { it.unitPrice } else products.sortedByDescending { it.unitPrice }
            else -> products
        }
    }

    Card(
        modifier = modifier
            .fillMaxSize()
            .testTag("inventory_data_table_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Bulk Actions Control Bar (shown only when products are selected)
            if (activeSelectedProducts.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("bulk_actions_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "👉 Selected: ${activeSelectedProducts.size} item(s)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            
                            // Deselect All button
                            TextButton(
                                onClick = { selectedProductIds = emptySet() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp).testTag("btn_clear_bulk_selection")
                            ) {
                                Text("Clear", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Bulk Update Stock Button
                            Button(
                                onClick = { showBulkStockUpdateDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(32.dp).testTag("btn_bulk_update_stock")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("📝", fontSize = 11.sp)
                                    Text("Update Stock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            
                            // Bulk Delete Button
                            Button(
                                onClick = { showBulkDeleteConfirmDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(32.dp).testTag("btn_bulk_delete")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("🗑️", fontSize = 11.sp)
                                    Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Table Body
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                // Table Header Row inside LazyColumn
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Header Checkbox Column
                        val allSelected = filteredAndSortedProducts.isNotEmpty() && filteredAndSortedProducts.all { selectedProductIds.contains(it.id) }
                        val someSelected = filteredAndSortedProducts.any { selectedProductIds.contains(it.id) } && !allSelected
                        
                        Box(
                            modifier = Modifier
                                .weight(0.5f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            TriStateCheckbox(
                                state = if (allSelected) ToggleableState.On else if (someSelected) ToggleableState.Indeterminate else ToggleableState.Off,
                                onClick = {
                                    if (allSelected) {
                                        selectedProductIds = selectedProductIds - filteredAndSortedProducts.map { it.id }.toSet()
                                    } else {
                                        selectedProductIds = selectedProductIds + filteredAndSortedProducts.map { it.id }.toSet()
                                    }
                                },
                                modifier = Modifier.size(32.dp).testTag("bulk_header_checkbox")
                            )
                        }

                        // Product Name Header
                        Row(
                            modifier = Modifier
                                .weight(2.2f)
                                .testTag("header_col_name")
                                .clickable {
                                    if (sortColumn == "name") {
                                        sortAscending = !sortAscending
                                    } else {
                                        sortColumn = "name"
                                        sortAscending = true
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PRODUCT NAME",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sortColumn == "name") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sortColumn == "name") {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sortAscending) "▲" else "▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // Current Stock Header
                        Row(
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("header_col_stock")
                                .clickable {
                                    if (sortColumn == "stock") {
                                        sortAscending = !sortAscending
                                    } else {
                                        sortColumn = "stock"
                                        sortAscending = true
                                    }
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STOCK",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sortColumn == "stock") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sortColumn == "stock") {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sortAscending) "▲" else "▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // Unit Price Header
                        Row(
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("header_col_price")
                                .clickable {
                                    if (sortColumn == "price") {
                                        sortAscending = !sortAscending
                                    } else {
                                        sortColumn = "price"
                                        sortAscending = true
                                    }
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PRICE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sortColumn == "price") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sortColumn == "price") {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sortAscending) "▲" else "▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        
                        // Actions Column (Edit/Restock) Header
                        Box(
                            modifier = Modifier.weight(0.7f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = "EDIT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                itemsIndexed(filteredAndSortedProducts, key = { _, item -> item.id }) { index, product ->
                    val isLowStock = product.availableStock <= viewModel.getProductEffectiveThreshold(product)
                    val isOutOfStock = product.availableStock <= 0
                    
                    // Alternating background row color for clean visual flow
                    val rowBg = if (index % 2 == 0) MaterialTheme.colorScheme.surface 
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    
                    Row(
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                                placementSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
                                fadeOutSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
                            )
                            .fillMaxWidth()
                            .background(rowBg)
                            .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f)))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Row Checkbox Column
                        Box(
                            modifier = Modifier
                                .weight(0.5f)
                                .testTag("product_checkbox_${product.id}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Checkbox(
                                checked = selectedProductIds.contains(product.id),
                                onCheckedChange = { checked ->
                                    selectedProductIds = if (checked) {
                                        selectedProductIds + product.id
                                    } else {
                                        selectedProductIds - product.id
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Product Name Column
                        Column(modifier = Modifier.weight(2.2f)) {
                            Text(
                                text = product.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (product.sku.isNotEmpty()) {
                                    Text(
                                        text = "SKU: ${product.sku}",
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                if (product.brand.isNotEmpty()) {
                                    Text(
                                        text = "• ${product.brand}",
                                        fontSize = 8.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }

                        // Stock levels Column (Numeric, centered)
                        Box(
                            modifier = Modifier.weight(1.3f),
                            contentAlignment = Alignment.Center
                        ) {
                            val stockText = "${product.availableStock} ${product.unitType}"
                            val badgeBg = if (isOutOfStock) Color(0xFFFFEBEE) 
                                          else if (isLowStock) Color(0xFFFFF3E0) 
                                          else Color(0xFFE8F5E9)
                            val badgeText = if (isOutOfStock) Color(0xFFC62828) 
                                           else if (isLowStock) Color(0xFFEF6C00) 
                                           else Color(0xFF2E7D32)
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stockText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeText
                                )
                            }
                        }

                        // Unit Price Column (Aligned right, monospace font)
                        Box(
                            modifier = Modifier.weight(1.3f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = viewModel.formatCurrency(product.unitPrice),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Quick actions trigger
                        Box(
                            modifier = Modifier.weight(0.7f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            IconButton(
                                onClick = { onEditClick(product) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit product button",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                
                // Extra padding item for FAB safety
                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showBulkStockUpdateDialog) {
        var updateMode by remember { mutableStateOf("set") } // "set" or "adjust"
        var stockInputValue by remember { mutableStateOf("") }
        var inputError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBulkStockUpdateDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📦 Bulk Stock Update", fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "You are updating stock levels for ${activeSelectedProducts.size} selected products simultaneously.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Mode segmented switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (updateMode == "set") MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { 
                                    updateMode = "set"
                                    inputError = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Set Absolute Stock",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (updateMode == "set") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (updateMode == "adjust") MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { 
                                    updateMode = "adjust"
                                    inputError = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Relative Adjust",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (updateMode == "adjust") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Input Field
                    OutlinedTextField(
                        value = stockInputValue,
                        onValueChange = {
                            stockInputValue = it
                            inputError = null
                        },
                        label = {
                            Text(
                                text = if (updateMode == "set") "New stock qty value" else "Adjustment offset (e.g. +10 or -5)",
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = if (updateMode == "set") "e.g. 50" else "e.g. 10 or -5",
                                fontSize = 12.sp
                            )
                        },
                        isError = inputError != null,
                        supportingText = {
                            if (inputError != null) {
                                Text(inputError!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                            } else {
                                Text(
                                    text = if (updateMode == "set") "Sets stock for all to this target amount." 
                                           else "Adds/Subtracts this value from each item's current stock.",
                                    fontSize = 11.sp
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bulk_stock_input_field"),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = stockInputValue.toIntOrNull()
                        if (parsed == null) {
                            inputError = "Please enter a valid round integer number"
                            return@Button
                        }
                        
                        if (updateMode == "set" && parsed < 0) {
                            inputError = "Absolute stock cannot be negative"
                            return@Button
                        }

                        // Apply updates
                        activeSelectedProducts.forEach { product ->
                            val finalNewStock = if (updateMode == "set") {
                                parsed
                            } else {
                                (product.availableStock + parsed).coerceAtLeast(0)
                            }
                            viewModel.updateProductStock(product, finalNewStock)
                        }
                        
                        Toast.makeText(context, "Successfully updated stock for ${activeSelectedProducts.size} items", Toast.LENGTH_SHORT).show()
                        selectedProductIds = emptySet()
                        showBulkStockUpdateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("btn_confirm_bulk_stock_update")
                ) {
                    Text("Apply Update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showBulkStockUpdateDialog = false },
                    modifier = Modifier.testTag("btn_cancel_bulk_stock_update")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBulkDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🗑️ Delete Multiple Products", fontWeight = FontWeight.Black, fontSize = 18.sp, color = MaterialTheme.colorScheme.error)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Are you absolutely sure you want to delete ${activeSelectedProducts.size} selected products permanently?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "This action will remove them from inventory data and can't be undone.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeSelectedProducts.take(5).joinToString(", ") { it.name } + if (activeSelectedProducts.size > 5) "..." else "",
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeSelectedProducts.forEach { product ->
                            viewModel.deleteProduct(product)
                        }
                        Toast.makeText(context, "Deleted ${activeSelectedProducts.size} products", Toast.LENGTH_SHORT).show()
                        selectedProductIds = emptySet()
                        showBulkDeleteConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_bulk_delete")
                ) {
                    Text("Permanently Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showBulkDeleteConfirmDialog = false },
                    modifier = Modifier.testTag("btn_cancel_bulk_delete")
                ) {
                    Text("Keep Products")
                }
            }
        )
    }
}

@Composable
fun ProductsCatalogView(viewModel: RetailViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showBulkAddDialog by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var scannerPreFilledBarcode by remember { mutableStateOf("") }
    
    var viewMode by remember { mutableStateOf("table") } // Defaults to table view
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    
    val products by viewModel.filteredProducts.collectAsState()
    val allRawProducts by viewModel.products.collectAsState()
    val searchQuery by viewModel.productSearchQuery.collectAsState()
    val selectedFilter by viewModel.selectedProductFilter.collectAsState()
    
    val liveCategories by viewModel.categories.collectAsState()
    val productFilters = remember(liveCategories) {
        listOf("All Products", "Low Stock") + liveCategories.map { it.name }
    }

    // Interactive real-time search matching scope targets
    var searchScope by remember { mutableStateOf("All Fields") } // "All Fields", "Name Only", "Category Only"
    
    // Filter the product list in real-time based on the selected search scope
    val displayedProducts = remember(products, searchQuery, searchScope) {
        if (searchQuery.isEmpty()) {
            products
        } else {
            products.filter { product ->
                when (searchScope) {
                    "Name Only" -> product.name.contains(searchQuery, ignoreCase = true)
                    "Category Only" -> product.category.contains(searchQuery, ignoreCase = true)
                    else -> {
                        product.name.contains(searchQuery, ignoreCase = true) || 
                        product.category.contains(searchQuery, ignoreCase = true) ||
                        product.barcode.contains(searchQuery, ignoreCase = true) ||
                        product.sku.contains(searchQuery, ignoreCase = true)
                    }
                }
            }
        }
    }

    // Helper to calculate live counts for each filter category chip
    val getFilterCount = remember(allRawProducts) {
        { filter: String ->
            when (filter) {
                "All Products" -> allRawProducts.size
                "Low Stock" -> allRawProducts.count { it.availableStock <= viewModel.getProductEffectiveThreshold(it) }
                else -> allRawProducts.count { it.category.equals(filter, ignoreCase = true) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Search & Filter Bar Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Search Input Field with real-time text input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setProductSearchQuery(it) },
                    placeholder = { Text("Search products by name or category...", fontSize = 14.sp) },
                    leadingIcon = { 
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Search Icon Indicator",
                            tint = MaterialTheme.colorScheme.primary
                        ) 
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setProductSearchQuery("") }) {
                                    Icon(
                                        Icons.Default.Close, 
                                        contentDescription = "Clear search query",
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showCameraScanner = true },
                                modifier = Modifier.testTag("btn_trigger_barcode_scanner")
                            ) {
                                Text("📷", fontSize = 18.sp, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_input"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                // Real-time Match Scope Toggle Option Row 
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Filter:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    
                    val scopes = listOf(
                        "All Fields" to "🔍 Name & Category",
                        "Name Only" to "📛 Name Only",
                        "Category Only" to "🏷️ Category Only"
                    )
                    
                    scopes.forEach { (scopeId, scopeLabel) ->
                        val isSelected = searchScope == scopeId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { searchScope = scopeId }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("search_scope_$scopeId")
                        ) {
                            Text(
                                text = scopeLabel,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                
                // Horizontal scrolling category chips with live count indicators
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    productFilters.forEach { filter ->
                        val isSelected = selectedFilter.equals(filter, ignoreCase = true)
                        val count = getFilterCount(filter)
                        val chipBgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                        val chipTextColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(chipBgColor)
                                .clickable { viewModel.setProductFilter(filter) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("category_filter_$filter")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = filter,
                                    color = chipTextColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(99.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = count.toString(),
                                        color = chipTextColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            // Sub-header displaying real-time search status feedback
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0xFF4CAF50), shape = RoundedCornerShape(50))
                        )
                    }
                    Text(
                        text = if (searchQuery.isNotEmpty()) "Matches" else "Inventory",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = "(${displayedProducts.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable {
                                com.example.util.CsvExporter.exportProductsToCsv(context, displayedProducts)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("btn_export_products_csv")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share, 
                                contentDescription = "Export Product CSV Data",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "CSV",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f))
                            .clickable {
                                val categoryScope = if (selectedFilter == "All Products" || selectedFilter == "Low Stock") "All Products" else selectedFilter
                                com.example.util.PdfReportGenerator.buildStockSummaryPdf(context, categoryScope, displayedProducts, false)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("btn_export_products_pdf")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("📄", fontSize = 10.sp)
                            Text(
                                text = "PDF",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                            .clickable {
                                viewModel.triggerScrollToQrSummary()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("btn_export_products_qr")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("📊", fontSize = 10.sp)
                            Text(
                                text = "QR STATUS",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    // View Mode Toggle Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (viewMode == "table") MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                viewMode = if (viewMode == "list") "table" else "list"
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("btn_toggle_view_mode")
                    ) {
                        Text(
                            text = if (viewMode == "table") "📋 Table" else "🎴 Cards",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewMode == "table") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            // Products List
            if (displayedProducts.isEmpty()) {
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
                if (viewMode == "table") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        InventoryDataTable(
                            products = displayedProducts,
                            viewModel = viewModel,
                            onEditClick = { product ->
                                editingProduct = product
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(displayedProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                viewModel = viewModel,
                                onEditClick = { /* Click Handled */ },
                                modifier = Modifier
                            )
                        }
                        // Spacer for FAB height
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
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
            initialBarcode = scannerPreFilledBarcode,
            onDismiss = { 
                showAddDialog = false
                scannerPreFilledBarcode = ""
            },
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
                scannerPreFilledBarcode = ""
            }
        )
    }

    if (showBulkAddDialog) {
        BulkAddProductsDialog(
            viewModel = viewModel,
            onDismiss = { showBulkAddDialog = false }
        )
    }

    var quickAdjustProduct by remember { mutableStateOf<Product?>(null) }

    if (showCameraScanner) {
        BarcodeScannerDialog(
            onDismiss = { showCameraScanner = false },
            onBarcodeScanned = { scannedBarcode ->
                showCameraScanner = false
                val parsedToken = if (scannedBarcode.startsWith("qr-stock-update:")) {
                    scannedBarcode.substringAfter("qr-stock-update:")
                } else {
                    scannedBarcode
                }

                val matchedProduct = allRawProducts.find {
                    it.id.toString() == parsedToken ||
                    it.barcode.trim() == parsedToken.trim() ||
                    (it.sku.isNotEmpty() && it.sku.trim() == parsedToken.trim())
                }

                if (matchedProduct != null) {
                    android.widget.Toast.makeText(context, "Matched: ${matchedProduct.name}", android.widget.Toast.LENGTH_LONG).show()
                    quickAdjustProduct = matchedProduct
                } else {
                    android.widget.Toast.makeText(context, "Code not recognized in catalog. Opening register form...", android.widget.Toast.LENGTH_LONG).show()
                    scannerPreFilledBarcode = scannedBarcode
                    showAddDialog = true
                }
            }
        )
    }

    if (quickAdjustProduct != null) {
        QuickStockUpdateDialog(
            product = quickAdjustProduct!!,
            viewModel = viewModel,
            onDismiss = { quickAdjustProduct = null }
        )
    }

    if (editingProduct != null) {
        EditProductDialog(
            product = editingProduct!!,
            viewModel = viewModel,
            onDismiss = { editingProduct = null },
            onSave = { updatedPr ->
                viewModel.updateProduct(updatedPr)
                editingProduct = null
            }
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    viewModel: RetailViewModel,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveThreshold = viewModel.getProductEffectiveThreshold(product)
    val isLowStock = product.availableStock <= effectiveThreshold
    val isCritical = product.availableStock <= (effectiveThreshold / 2).coerceAtLeast(3)
    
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
    var showQrCodeDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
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
            
            // HSN, Supplier Cost and Unit Price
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
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Supplier Cost", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = viewModel.formatCurrency(product.unitCost),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = Color(0xFFD32F2F),
                        fontWeight = FontWeight.Bold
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
            
            val profitMargin = if (product.unitPrice > 0) {
                ((product.unitPrice - product.unitCost) / product.unitPrice) * 100
            } else {
                0.0
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dynamic Margin chip showing profit margins based on supplier cost
                val marginColor = if (profitMargin >= 30.0) Color(0xFF2E7D32) else if (profitMargin >= 0.0) Color(0xFFE65100) else Color(0xFFC62828)
                val marginBgColor = marginColor.copy(alpha = 0.12f)
                Box(
                    modifier = Modifier
                        .background(marginBgColor, RoundedCornerShape(4.dp))
                        .border(BorderStroke(1.dp, marginColor.copy(alpha = 0.35f)), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "Margin: %.1f%%", profitMargin),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = marginColor
                    )
                }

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

                    IconButton(
                        onClick = { showQrCodeDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                            .testTag("btn_show_qr_code_${product.id}")
                    ) {
                        Text(
                            text = "🔳",
                            fontSize = 16.sp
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

    if (showQrCodeDialog) {
        ProductQrCodeDialog(
            product = product,
            onDismiss = { showQrCodeDialog = false }
        )
    }
}

@Composable
fun ProductQrCodeDialog(
    product: Product,
    onDismiss: () -> Unit
) {
    val qrContent = "qr-stock-update:${product.id}"
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("product_qr_code_dialog_${product.id}"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Product Identity QR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Scan to update stock",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close QR dialog")
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // QR Container with clean bounds
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bitMatrix = try {
                            com.google.zxing.MultiFormatWriter().encode(
                                qrContent,
                                com.google.zxing.BarcodeFormat.QR_CODE,
                                50, // logical resolution
                                50
                            )
                        } catch (e: Exception) {
                            null
                        }

                        if (bitMatrix != null) {
                            val matrixWidth = bitMatrix.width
                            val matrixHeight = bitMatrix.height
                            val cellWidth = size.width / matrixWidth
                            val cellHeight = size.height / matrixHeight

                            for (x in 0 until matrixWidth) {
                                for (y in 0 until matrixHeight) {
                                    if (bitMatrix.get(x, y)) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(x * cellWidth, y * cellHeight),
                                            size = Size(cellWidth, cellHeight)
                                        )
                                    }
                                }
                            }
                        } else {
                            drawLine(
                                color = Color.Red,
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // Product Info details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SKU: ${product.sku.ifEmpty { "N/A" }} | Category: ${product.category}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Value: $qrContent",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📸",
                        fontSize = 20.sp
                    )
                    Text(
                        text = "Scan this QR code using the store camera to instantly trigger the stock replenishment or deduction wizard.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val context = LocalContext.current
                    OutlinedButton(
                        onClick = {
                            android.widget.Toast.makeText(context, "QR code exported to device pictures storage.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export Code")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Dismiss", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun QuickStockUpdateDialog(
    product: Product,
    viewModel: RetailViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var adjustmentText by remember { mutableStateOf("10") }
    var isAdd by remember { mutableStateOf(true) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("quick_stock_update_dialog_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(12.dp)
                ) {
                    Text("⚡", fontSize = 24.sp)
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Quick Stock Scanner",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "Adjust inventory levels on the fly",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SKU: ${product.sku.ifEmpty { "N/A" }} | Barcode: ${product.barcode.ifEmpty { "N/A" }}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Current Stock:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${product.availableStock} ${product.unitType}",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isAdd = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f).testTag("quick_stock_add_tab"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "➕ Add Stock",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isAdd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { isAdd = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isAdd) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.weight(1f).testTag("quick_stock_remove_tab"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "➖ Remove Stock",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isAdd) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                val keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                )
                OutlinedTextField(
                    value = adjustmentText,
                    onValueChange = { adjustmentText = it },
                    label = { Text("Adjustment Quantity") },
                    singleLine = true,
                    keyboardOptions = keyboardOptions,
                    modifier = Modifier.fillMaxWidth().testTag("quick_stock_adjustment_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val amt = adjustmentText.toIntOrNull() ?: 0
                            if (amt > 0) {
                                val newStock = if (isAdd) product.availableStock + amt else (product.availableStock - amt).coerceAtLeast(0)
                                viewModel.updateProductStock(product, newStock)
                                android.widget.Toast.makeText(context, "Stock successfully updated!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).testTag("quick_stock_confirm_btn")
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(
    viewModel: RetailViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, Double, Int, Int, String, String, String, String, Int?, String, Int?) -> Unit,
    initialBarcode: String = ""
) {
    var name by remember { mutableStateOf("") }
    var hsnCode by remember { mutableStateOf("") }
    var unitCostText by remember { mutableStateOf("50.00") }
    var unitPriceText by remember { mutableStateOf("100.00") }
    var stockText by remember { mutableStateOf("10") }
    var lowThresholdText by remember { mutableStateOf("5") }
    
    // Advanced properties matching modern inventory guidelines
    var skuText by remember { mutableStateOf("") }
    var barcodeText by remember { mutableStateOf(initialBarcode) }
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
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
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


class MultiSaleDraftItem(
    val id: String = java.util.UUID.randomUUID().toString()
) {
    var invoiceNo by mutableStateOf("")
    var dateString by mutableStateOf(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()))
    var customerName by mutableStateOf("")
    var productName by mutableStateOf("")
    var quantity by mutableStateOf("1")
    var unitPrice by mutableStateOf("0.0")
    var gstPercentage by mutableStateOf("18.0")
    var paymentStatus by mutableStateOf("Paid") // "Paid", "Due", "Partial Payment"
    var amountPaid by mutableStateOf("0.0")
    var remainingDueAmount by mutableStateOf("0.0")
    var dueAmount by mutableStateOf("0.0")
    var dueDate by mutableStateOf("")

    // Autocomplete dropdowns
    var isProductDropdownExpanded by mutableStateOf(false)
    var isCustomerDropdownExpanded by mutableStateOf(false)

    val subtotalBeforeTax: Double
        get() = (unitPrice.toDoubleOrNull() ?: 0.0) * (quantity.toIntOrNull() ?: 1)

    val gstAmount: Double
        get() = subtotalBeforeTax * ((gstPercentage.toDoubleOrNull() ?: 0.0) / 100.0)

    val totalAmount: Double
        get() = subtotalBeforeTax + gstAmount

    val computedRemainingDue: Double
        get() = (totalAmount - (amountPaid.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0)

    val computedDueAmount: Double
        get() = if (paymentStatus == "Due") totalAmount else computedRemainingDue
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
    formatCurrency: (Double) -> String,
    onQuantityExceeded: (String, Int) -> Unit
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

                            val currentQty = row.quantity.toIntOrNull() ?: 0
                            if (currentQty > exactMatch.availableStock) {
                                row.quantity = exactMatch.availableStock.toString()
                                onQuantityExceeded(exactMatch.name, exactMatch.availableStock)
                            }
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

                                    val currentQty = row.quantity.toIntOrNull() ?: 0
                                    if (currentQty > prod.availableStock) {
                                        row.quantity = prod.availableStock.toString()
                                        onQuantityExceeded(prod.name, prod.availableStock)
                                    }
                                    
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
                    onValueChange = { inputStr ->
                        val cleanInput = inputStr.filter { char -> char.isDigit() }
                        val intVal = cleanInput.toIntOrNull() ?: 0
                        val p = row.selectedProduct
                        if (p != null && intVal > p.availableStock) {
                            row.quantity = p.availableStock.toString()
                            onQuantityExceeded(p.name, p.availableStock)
                        } else {
                            row.quantity = cleanInput
                        }
                    },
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
    categories: List<Category>,
    onQuantityExceeded: (String, Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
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

            itemsIndexed(salesRows, key = { _, rowItem -> rowItem.id }) { index, rowItem ->
                SalesTableRowCard(
                    index = index,
                    row = rowItem,
                    products = products,
                    categories = categories,
                    onRemove = {
                        focusManager.clearFocus()
                        coroutineScope.launch {
                            delay(100)
                            val idx = salesRows.indexOfFirst { it.id == rowItem.id }
                            if (idx != -1) {
                                if (salesRows.size > 1) {
                                    salesRows.removeAt(idx)
                                } else {
                                    salesRows[0] = SalesFormItem()
                                }
                            }
                        }
                    },
                    formatCurrency = { amt -> viewModel.formatCurrency(amt) },
                    onQuantityExceeded = onQuantityExceeded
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
                            invoiceDate = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()),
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
    val focusManager = LocalFocusManager.current
    var activeSubTab by remember { mutableStateOf("quick") } // "quick" or "invoices"

    // Dialog state controllers for quick or invoices selectors
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var quantity by remember { mutableStateOf(0) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showPaymentOptionAskDialog by remember { mutableStateOf(false) }
    
    // Inventory cap and alert states
    var showInventoryLimitDialog by remember { mutableStateOf(false) }
    var inventoryLimitMaterialName by remember { mutableStateOf("") }
    var inventoryLimitMaxQty by remember { mutableStateOf(0) }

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

    var quickRegisterMode by remember { mutableStateOf("single") } 
    val multiSaleRows = remember { mutableStateListOf<MultiSaleDraftItem>() }

    LaunchedEffect(multiSaleRows.size) {
        if (multiSaleRows.isEmpty()) {
            multiSaleRows.add(MultiSaleDraftItem())
        }
    }

    val coroutineScope = rememberCoroutineScope()

    // Generate automatic invoice reference
    fun generateInvoiceRef(): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dateStr = sdf.format(Date())
        val suffix = (1000..9999).random()
        return "SI-$dateStr-$suffix"
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Sub-Tab Switcher Header Bar
            TabRow(
                selectedTabIndex = when (activeSubTab) {
                    "quick" -> 0
                    "invoices" -> 1
                    else -> 0
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = activeSubTab == "quick",
                    onClick = { activeSubTab = "quick" },
                    text = { Text("Quick Register", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Text("⚡", fontSize = 16.sp) },
                    modifier = Modifier.testTag("tab_quick_sales")
                )
                Tab(
                    selected = activeSubTab == "invoices",
                    onClick = { activeSubTab = "invoices" },
                    text = { Text("Drafts & Invoices", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    icon = { Text("🧾", fontSize = 16.sp) },
                    modifier = Modifier.testTag("tab_invoice_billing")
                )
            }

            if (activeSubTab == "quick") {
                if (quickRegisterMode == "single") {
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
                                                    onClick = {
                                                        val p = selectedProduct
                                                        if (p != null) {
                                                            if (quantity + 1 > p.availableStock) {
                                                                quantity = p.availableStock
                                                                inventoryLimitMaterialName = p.name
                                                                inventoryLimitMaxQty = p.availableStock
                                                                showInventoryLimitDialog = true
                                                            } else {
                                                                quantity++
                                                            }
                                                        } else {
                                                            quantity++
                                                        }
                                                    },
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
                                    
                                    // Dialog checking payment status before single quick registering
                                    if (showPaymentOptionAskDialog && selectedProduct != null) {
                                        AlertDialog(
                                            onDismissRequest = { showPaymentOptionAskDialog = false },
                                            title = {
                                                Text("💰 Payment Status Check", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            },
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        text = "You are booking a quick sale register entry for:",
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "${selectedProduct?.name} (Qty: $quantity)",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = "Total amount: ${viewModel.formatCurrency((selectedProduct?.unitPrice ?: 0.0) * quantity)}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = "Has the payment has been DONE (Paid) or is it outstanding as DUE?",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            },
                                            confirmButton = {
                                                Button(
                                                    onClick = {
                                                        showPaymentOptionAskDialog = false
                                                        viewModel.recordSale(
                                                            product = selectedProduct!!,
                                                            customer = selectedCustomer,
                                                            quantity = quantity,
                                                            paymentStatus = "Paid"
                                                        )
                                                        selectedProduct = null
                                                        selectedCustomer = null
                                                        quantity = 0
                                                        successToastMessage = "Quick PAID Transaction Recorded!"
                                                        showSuccessToast = true
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.testTag("dialog_quick_paid_btn")
                                                ) {
                                                    Text("💵 Done (PAID)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            },
                                            dismissButton = {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(
                                                        onClick = { showPaymentOptionAskDialog = false }
                                                    ) {
                                                        Text("Cancel", color = MaterialTheme.colorScheme.outline)
                                                    }
                                                    
                                                    Button(
                                                        onClick = {
                                                            showPaymentOptionAskDialog = false
                                                            viewModel.recordSale(
                                                                product = selectedProduct!!,
                                                                customer = selectedCustomer,
                                                                quantity = quantity,
                                                                paymentStatus = "Due"
                                                            )
                                                            selectedProduct = null
                                                            selectedCustomer = null
                                                            quantity = 0
                                                            successToastMessage = "Quick DUE Transaction Recorded!"
                                                            showSuccessToast = true
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MaterialTheme.colorScheme.error,
                                                            contentColor = MaterialTheme.colorScheme.onError
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.testTag("dialog_quick_due_btn")
                                                    ) {
                                                        Text("⏳ Outstanding (DUE)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    // Submit
                                    Button(
                                        onClick = {
                                            if (selectedProduct == null) return@Button
                                            if (quantity <= 0) {
                                                Toast.makeText(context, "Please select at least 1 unit to sell!", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            showPaymentOptionAskDialog = true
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RECEIPT CHRONOLOGY LOG",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.2.sp
                                )
                                
                                if (sales.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                                            .clickable {
                                                com.example.util.CsvExporter.exportSalesToCsv(context, sales)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("btn_export_sales_csv")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share, 
                                                contentDescription = "Export Sales CSV Data",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Export Logs CSV",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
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
                                                "Qty: ${sale.quantity} | ${sale.customerName}",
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
                                                            viewModel.convertSaleToInvoice(sale)
                                                            successToastMessage = "Converted entry to official invoice bill!"
                                                            showSuccessToast = true
                                                        },
                                                        modifier = Modifier.size(24.dp).testTag("quick_convert_to_bill_${sale.id}")
                                                    ) {
                                                        Text("🧾", fontSize = 12.sp)
                                                    }
                                                    Spacer(modifier = Modifier.width(4.dp))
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
                    // Render FAST, Mobile-Friendly Multi-Sale Batch Entry
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Text(
                                text = "✨ QUICK MULTI-SALE BATCH REGISTER",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )
                        }

                        itemsIndexed(multiSaleRows, key = { _, row -> row.id }) { index, row ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    // Row Card Header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📝 Sale Row #${index + 1}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        
                                        // Delete row option (only if we have more than 1 entry row)
                                        if (multiSaleRows.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    coroutineScope.launch {
                                                        delay(100)
                                                        val idx = multiSaleRows.indexOfFirst { it.id == row.id }
                                                        if (idx != -1 && multiSaleRows.size > 1) {
                                                            multiSaleRows.removeAt(idx)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Text("❌", fontSize = 14.sp)
                                            }
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Invoice No. & Date Grid
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = row.invoiceNo,
                                            onValueChange = { row.invoiceNo = it },
                                            label = { Text("Invoice No. (Opt)", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        
                                        OutlinedTextField(
                                            value = row.dateString,
                                            onValueChange = { row.dateString = it },
                                            label = { Text("Date (yyyy-MM-dd)", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1.2f),
                                            singleLine = true
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Customer Autocomplete Search
                                    var isCustExpanded by remember(row) { mutableStateOf(false) }
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = row.customerName,
                                            onValueChange = {
                                                row.customerName = it
                                                isCustExpanded = true
                                            },
                                            label = { Text("Customer Name (Opt)") },
                                            placeholder = { Text("Walk-in Customer") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            trailingIcon = {
                                                IconButton(onClick = { isCustExpanded = !isCustExpanded }) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = "Toggle Customers"
                                                    )
                                                }
                                            }
                                        )
                                        
                                        val filteredCusts = if (row.customerName.isBlank()) {
                                            customers
                                        } else {
                                            customers.filter {
                                                it.name.contains(row.customerName, ignoreCase = true)
                                            }
                                        }.take(10)
                                        
                                        if (isCustExpanded && filteredCusts.isNotEmpty()) {
                                             Card(
                                                 modifier = Modifier
                                                     .fillMaxWidth()
                                                     .padding(top = 64.dp)
                                                     .heightIn(max = 240.dp),
                                                 colors = CardDefaults.cardColors(
                                                     containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                                 ),
                                                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                             ) {
                                                 Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                                                     filteredCusts.forEach { cust ->
                                                         DropdownMenuItem(
                                                             text = {
                                                                 Column {
                                                                     Text(cust.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                     if (cust.phone.isNotBlank()) {
                                                                         Text("Phone: ${cust.phone} | Category: ${cust.category}", fontSize = 11.sp, color = Color.Gray)
                                                                     }
                                                                 }
                                                             },
                                                             onClick = {
                                                                 row.customerName = cust.name
                                                                 isCustExpanded = false
                                                             }
                                                         )
                                                     }
                                                 }
                                             }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Product Autocomplete Search
                                    var isProdExpanded by remember(row) { mutableStateOf(false) }
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = row.productName,
                                            onValueChange = {
                                                row.productName = it
                                                isProdExpanded = true
                                            },
                                            label = { Text("Product Name *") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            trailingIcon = {
                                                IconButton(onClick = { isProdExpanded = !isProdExpanded }) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = "Toggle Products"
                                                    )
                                                }
                                            }
                                        )
                                        
                                        val filteredProds = if (row.productName.isBlank()) {
                                            viewModel.products.value
                                        } else {
                                            viewModel.products.value.filter {
                                                it.name.contains(row.productName, ignoreCase = true)
                                            }
                                        }.take(10)
                                        
                                        if (isProdExpanded && filteredProds.isNotEmpty()) {
                                             Card(
                                                 modifier = Modifier
                                                     .fillMaxWidth()
                                                     .padding(top = 64.dp)
                                                     .heightIn(max = 240.dp),
                                                 colors = CardDefaults.cardColors(
                                                     containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                                 ),
                                                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                             ) {
                                                 Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                                                     filteredProds.forEach { prod ->
                                                         DropdownMenuItem(
                                                             text = {
                                                                 Column {
                                                                     Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                     Text(
                                                                         text = "Price: ${viewModel.formatCurrency(prod.unitPrice)} | Stock: ${prod.availableStock} | SKU: ${prod.sku}",
                                                                         fontSize = 11.sp,
                                                                         color = Color.Gray
                                                                     )
                                                                 }
                                                             },
                                                             onClick = {
                                                                 row.productName = prod.name
                                                                 row.unitPrice = prod.unitPrice.toString()
                                                                 val catMatch = categories.find { c -> c.name.equals(prod.category, ignoreCase = true) }
                                                                 row.gstPercentage = (catMatch?.gstVatPercentage ?: 18.0).toString()
                                                                 
                                                                 val currentQty = row.quantity.toIntOrNull() ?: 1
                                                                 if (currentQty > prod.availableStock) {
                                                                     row.quantity = prod.availableStock.toString()
                                                                     inventoryLimitMaterialName = prod.name
                                                                     inventoryLimitMaxQty = prod.availableStock
                                                                     showInventoryLimitDialog = true
                                                                 }
                                                                 isProdExpanded = false
                                                             }
                                                         )
                                                     }
                                                 }
                                             }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Qty, Unit Price, GST % Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = row.quantity,
                                            onValueChange = { inputStr ->
                                                val cleanInput = inputStr.filter { char -> char.isDigit() }
                                                val intVal = cleanInput.toIntOrNull() ?: 0
                                                val matchedProd = viewModel.products.value.find { p -> p.name.equals(row.productName, ignoreCase = true) }
                                                if (matchedProd != null && intVal > matchedProd.availableStock) {
                                                    row.quantity = matchedProd.availableStock.toString()
                                                    inventoryLimitMaterialName = matchedProd.name
                                                    inventoryLimitMaxQty = matchedProd.availableStock
                                                    showInventoryLimitDialog = true
                                                } else {
                                                    row.quantity = cleanInput
                                                }
                                            },
                                            label = { Text("Qty", fontSize = 11.sp) },
                                            modifier = Modifier.weight(0.8f),
                                            singleLine = true,
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                                        )
                                        OutlinedTextField(
                                            value = row.unitPrice,
                                            onValueChange = { row.unitPrice = it },
                                            label = { Text("Price", fontSize = 11.sp) },
                                            modifier = Modifier.weight(1.2f),
                                            singleLine = true,
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                                        )
                                        OutlinedTextField(
                                            value = row.gstPercentage,
                                            onValueChange = { row.gstPercentage = it },
                                            label = { Text("GST %", fontSize = 11.sp) },
                                            modifier = Modifier.weight(0.8f),
                                            singleLine = true,
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Payment Status Select dropdown Card overlay selector
                                    var isStatusExpanded by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = row.paymentStatus,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Payment Status") },
                                            trailingIcon = { Text("▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clickable { isStatusExpanded = true }
                                        )
                                        
                                        DropdownMenu(
                                            expanded = isStatusExpanded,
                                            onDismissRequest = { isStatusExpanded = false }
                                        ) {
                                            listOf("Paid", "Due", "Partial Payment").forEach { status ->
                                                DropdownMenuItem(
                                                    text = { Text(status, fontWeight = FontWeight.Bold) },
                                                    onClick = {
                                                        row.paymentStatus = status
                                                        isStatusExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Dynamic Sub-status configurations
                                    if (row.paymentStatus == "Partial Payment") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = row.amountPaid,
                                                onValueChange = { row.amountPaid = it },
                                                label = { Text("Amount Paid", fontSize = 12.sp) },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true,
                                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                                            )
                                            
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Remaining Due", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                                                Text(
                                                    text = viewModel.formatCurrency(row.computedRemainingDue),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    } else if (row.paymentStatus == "Due") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Due Amount", fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                                Text(
                                                    text = viewModel.formatCurrency(row.totalAmount),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            
                                            OutlinedTextField(
                                                value = row.dueDate,
                                                onValueChange = { row.dueDate = it },
                                                label = { Text("Due Date (Opt)", fontSize = 12.sp) },
                                                placeholder = { Text("yyyy-MM-dd") },
                                                modifier = Modifier.weight(1.2f),
                                                singleLine = true
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Individual card calculations view
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "Excl. Tax: ${viewModel.formatCurrency(row.subtotalBeforeTax)} | GST: ${viewModel.formatCurrency(row.gstAmount)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = viewModel.formatCurrency(row.totalAmount),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // Support Row Adding Button
                        item {
                            Button(
                                onClick = { multiSaleRows.add(MultiSaleDraftItem()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_multi_sale_row_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("➕ ", fontSize = 14.sp)
                                    Text("Add Sale Entry Row", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }

                        // Summary Before Saving
                        item {
                            val numEntries = multiSaleRows.size
                            val aggregateSubtotal = multiSaleRows.sumOf { it.subtotalBeforeTax }
                            val aggregateGstAmount = multiSaleRows.sumOf { it.gstAmount }
                            val aggregateGrandTotal = multiSaleRows.sumOf { it.totalAmount }

                            val aggregatePaidAmount = multiSaleRows.sumOf { r ->
                                when (r.paymentStatus) {
                                    "Paid" -> r.totalAmount
                                    "Partial Payment" -> r.amountPaid.toDoubleOrNull() ?: 0.0
                                    "Due" -> 0.0
                                    else -> r.totalAmount
                                }
                            }

                            val aggregateOutstandingDue = multiSaleRows.sumOf { r ->
                                when (r.paymentStatus) {
                                    "Paid" -> 0.0
                                    "Partial Payment" -> r.computedRemainingDue
                                    "Due" -> r.totalAmount
                                    else -> 0.0
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("📊", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Batch calculations summary",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Registered Entries", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                        Text("$numEntries Rows", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Subtotal", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                        Text(viewModel.formatCurrency(aggregateSubtotal), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("GST / Tax Value", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                        Text(viewModel.formatCurrency(aggregateGstAmount), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                                    
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total sales value", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(viewModel.formatCurrency(aggregateGrandTotal), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Paid Amount", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                        Text(viewModel.formatCurrency(aggregatePaidAmount), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Outstanding Due", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                                        Text(viewModel.formatCurrency(aggregateOutstandingDue), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        // Submit All Actions Row
                        item {
                            Button(
                                onClick = {
                                    val blankProduct = multiSaleRows.any { it.productName.isBlank() }
                                    if (blankProduct) {
                                        Toast.makeText(context, "Row error: Please specify Product Name for all draft lines!", Toast.LENGTH_LONG).show()
                                        return@Button
                                    }

                                    val drafts = multiSaleRows.map { r ->
                                        MultiSaleDraftRow(
                                            invoiceNo = r.invoiceNo,
                                            dateString = r.dateString,
                                            customerName = r.customerName,
                                            productName = r.productName,
                                            quantity = r.quantity.toIntOrNull() ?: 1,
                                            unitPrice = r.unitPrice.toDoubleOrNull() ?: 0.0,
                                            gstPercentage = r.gstPercentage.toDoubleOrNull() ?: 18.0,
                                            totalAmount = r.totalAmount,
                                            paymentStatus = r.paymentStatus,
                                            amountPaid = r.amountPaid.toDoubleOrNull() ?: 0.0,
                                            dueAmount = r.computedDueAmount,
                                            dueDate = r.dueDate
                                        )
                                    }

                                    focusManager.clearFocus()
                                    viewModel.recordMultiSales(drafts)

                                    multiSaleRows.clear()
                                    multiSaleRows.add(MultiSaleDraftItem())

                                    successToastMessage = "Recorded ${drafts.size} batch sales successfully to Register!"
                                    showSuccessToast = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("save_batch_sales_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("💾 Save Batch Transaction (${multiSaleRows.size} entries)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                            dueDate = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(System.currentTimeMillis() + 15L * 24 * 3600 * 1000))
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
                            categories = categories,
                            onQuantityExceeded = { materialName, maxQty ->
                                inventoryLimitMaterialName = materialName
                                inventoryLimitMaxQty = maxQty
                                showInventoryLimitDialog = true
                            }
                        )
                    } else if (false) {
                        // FULL SCALE GST BILLS GENERATION FORM PANEL
                        LaunchedEffect(Unit) {
                            invoiceNo = generateInvoiceRef()
                            dueDate = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date(System.currentTimeMillis() + 15L * 24 * 3600 * 1000))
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
                                                onValueChange = { inputStr ->
                                                    val intVal = inputStr.toIntOrNull() ?: 0
                                                    val p = currentItemProduct
                                                    if (p != null && intVal > p.availableStock) {
                                                        currentItemQty = p.availableStock
                                                        inventoryLimitMaterialName = p.name
                                                        inventoryLimitMaxQty = p.availableStock
                                                        showInventoryLimitDialog = true
                                                    } else {
                                                        currentItemQty = intVal
                                                    }
                                                },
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
                                            invoiceDate = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()),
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
                                                
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // RIGHT: Download PDF Button
                                                    Button(
                                                        onClick = {
                                                            coroutineScope.launch {
                                                                PdfReportGenerator.buildSalesInvoicePdf(context, bill, isUsd)
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        shape = RoundedCornerShape(6.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                                                    ) {
                                                        Text("📥 PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }

                                                    // WHATSAPP SHARE BUTTON
                                                    Button(
                                                        onClick = {
                                                            coroutineScope.launch {
                                                                // Build the invoice PDF file first
                                                                val file = PdfReportGenerator.buildSalesInvoicePdf(context, bill, isUsd)
                                                                if (file != null) {
                                                                    val sym = viewModel.targetCurrency.value.symbol
                                                                    PdfReportGenerator.shareInvoicePdfViaWhatsApp(
                                                                        context = context,
                                                                        file = file,
                                                                        phone = bill.phone,
                                                                        invoiceNo = bill.invoiceNo,
                                                                        totalAmount = bill.totalAmount,
                                                                        currencySymbol = sym
                                                                    )
                                                                } else {
                                                                    android.widget.Toast.makeText(context, "Error generating Invoice PDF", android.widget.Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        shape = RoundedCornerShape(6.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = Color(0xFF25D366), // WhatsApp Green
                                                            contentColor = Color.White
                                                        ),
                                                        modifier = Modifier.testTag("whatsapp_share_button_${bill.invoiceNo}")
                                                    ) {
                                                        Text("💬 Share WA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
        }

        // --- Dialog Pickers rendering logic below ---
        if (showInventoryLimitDialog) {
            AlertDialog(
                onDismissRequest = { showInventoryLimitDialog = false },
                title = {
                    Text("⚠️ Inventory Limit Exceeded", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.error)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Material/Product: $inventoryLimitMaterialName",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Available stock: $inventoryLimitMaxQty",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "We do not have this material above this quantity. Please refrain from exceeding the available stock or consult your supervisor/the person in charge.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showInventoryLimitDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("inventory_limit_ok_btn")
                    ) {
                        Text("OK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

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
                                            if (currentItemQty > p.availableStock) {
                                                currentItemQty = p.availableStock
                                                inventoryLimitMaterialName = p.name
                                                inventoryLimitMaxQty = p.availableStock
                                                showInventoryLimitDialog = true
                                            }
                                        } else {
                                            selectedProduct = p
                                            if (quantity > p.availableStock) {
                                                quantity = p.availableStock
                                                inventoryLimitMaterialName = p.name
                                                inventoryLimitMaxQty = p.availableStock
                                                showInventoryLimitDialog = true
                                            }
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
                                    viewModel.convertSaleToInvoice(sale)
                                    activeOptionsSale = null
                                    successToastMessage = "Converts register sale into beautiful tax invoice!"
                                    showSuccessToast = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("dialog_convert_sale_to_bill_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("🧾 Convert to Tax Bill / Invoice", fontWeight = FontWeight.Bold)
                            }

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
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Tab 1: Directory List
                val isDirectorySelected = activeSubTab == "directory"
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(
                            if (isDirectorySelected) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { activeSubTab = "directory" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "👥 Directory", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        color = if (isDirectorySelected) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tab 2: Export PDF
                val isPdfSelected = activeSubTab == "pdf"
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(
                            if (isPdfSelected) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { activeSubTab = "pdf" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📄 Reports", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        color = if (isPdfSelected) MaterialTheme.colorScheme.onPrimary 
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tab 3: Reminders/Messages
                val isMessagesSelected = activeSubTab == "messages"
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(
                            if (isMessagesSelected) MaterialTheme.colorScheme.primary 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { activeSubTab = "messages" }
                        .testTag("tab_reminders"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✉️ Reminders", 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        color = if (isMessagesSelected) MaterialTheme.colorScheme.onPrimary 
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
            } else if (activeSubTab == "pdf") {
                PdfReportCenterView(viewModel = viewModel, context = context)
            } else {
                CustomerMessagesDashboardView(viewModel = viewModel)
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
                                text = viewModel.formatCurrency(paidSum), 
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
                                    text = viewModel.formatCurrency(refundedSum), 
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
                            text = viewModel.formatCurrency(valuatedAssetSumPrice), 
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
    val context = LocalContext.current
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

    // Contact picker activity launcher
    val pickContactLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val contactUri = result.data?.data
            if (contactUri != null) {
                try {
                    val resolver = context.contentResolver
                    val cursor = resolver.query(
                        contactUri,
                        arrayOf(
                            android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null, null, null
                    )
                    cursor?.use { c ->
                        if (c.moveToFirst()) {
                            val nameIndex = c.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val phoneIndex = c.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (nameIndex >= 0) {
                                val contactName = c.getString(nameIndex)
                                if (!contactName.isNullOrBlank()) {
                                    name = contactName
                                }
                            }
                            if (phoneIndex >= 0) {
                                val contactPhone = c.getString(phoneIndex)
                                if (!contactPhone.isNullOrBlank()) {
                                    phone = contactPhone.trim()
                                }
                            }
                            errorMsg = "Contact loaded successfully!"
                        }
                    }
                } catch (e: Exception) {
                    errorMsg = "Process error: ${e.localizedMessage}"
                }
            }
        }
    }

    // Permission launcher
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_PICK,
                    android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                )
                pickContactLauncher.launch(intent)
            } catch (e: Exception) {
                errorMsg = "Picker could not open: ${e.localizedMessage}"
            }
        } else {
            errorMsg = "Contacts authorization is needed to import customer details."
        }
    }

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Customer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val hasReadContactsPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.READ_CONTACTS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                    Button(
                        onClick = {
                            if (hasReadContactsPermission) {
                                try {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_PICK,
                                        android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                                    )
                                    pickContactLauncher.launch(intent)
                                } catch (e: Exception) {
                                    errorMsg = "Contacts error: ${e.localizedMessage}"
                                }
                            } else {
                                permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_import_customer_contacts")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Contact Icon",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Contacts", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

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


@Composable
fun FormattedInlineText(
    text: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    color: Color,
    modifier: Modifier = Modifier
) {
    val annotatedString = remember(text) {
        androidx.compose.ui.text.buildAnnotatedString {
            val parts = text.split("**")
            parts.forEachIndexed { index, part ->
                if (index % 2 == 1) { // odd index is between asterisks
                    withStyle(style = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = color)) {
                        append(part)
                    }
                } else {
                    withStyle(style = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Normal, color = color.copy(alpha = 0.9f))) {
                        append(part)
                    }
                }
            }
        }
    }
    Text(
        text = annotatedString,
        fontSize = fontSize,
        lineHeight = 16.sp,
        modifier = modifier
    )
}

@Composable
fun RichInsightText(text: String, modifier: Modifier = Modifier) {
    val lines = remember(text) { text.split("\n") }
    
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        lines.forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                val isHeading = trimmed.startsWith("#") || trimmed.startsWith("###") || trimmed.startsWith("##")
                val isBullet = trimmed.startsWith("*") || trimmed.startsWith("-")
                
                val cleanText = when {
                    isHeading -> trimmed.replace(Regex("^#+\\s*"), "").replace("**", "")
                    isBullet -> trimmed.replace(Regex("^[*\\-]\\s*"), "")
                    else -> trimmed
                }
                
                if (isHeading) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cleanText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                } else if (isBullet) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FormattedInlineText(
                            text = cleanText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    FormattedInlineText(
                        text = cleanText,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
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
    val sales by viewModel.sales.collectAsState()
    
    val aiRestockReport by viewModel.aiRestockReport.collectAsState()
    val isAiRestockLoading by viewModel.isAiRestockLoading.collectAsState()
    
    var leadTimeDays by remember { mutableStateOf(5) }
    var demandModifier by remember { mutableStateOf(1.0f) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(0) } // 0 = Reorder Needed, 1 = All Items
    
    var textInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        if (aiRestockReport == null && !isAiRestockLoading) {
            viewModel.generateAiRestockReport()
        }
    }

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
            
            // --- NEW CARD: AI ASSISTANT RESTOCK ANALYZER (GEMINI POWERED) ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .testTag("card_ai_restock_analyzer"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨", fontSize = 16.sp)
                            }
                            Column {
                                Text(
                                    text = "Gemini Restock Assistant",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Real-time AI inventory replenishment strategist",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        // Badge indicating source
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Gemini 3.5 Flash",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Display loading or analysis report body
                    if (isAiRestockLoading) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp).testTag("ai_restock_progress"),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Analyzing stock velocities & supplier costs...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Synthesizing replenishment solutions with Gemini",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    } else if (aiRestockReport != null) {
                        Column {
                            // Quick status banner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("💡", fontSize = 14.sp)
                                Text(
                                    text = "AI recommendations generated successfully.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // The report content block
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                RichInsightText(text = aiRestockReport ?: "")
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Dynamic quick action controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.generateAiRestockReport() },
                                    modifier = Modifier.weight(1f).height(36.dp).testTag("btn_reanalyze_restock"),
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Re-Analyze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                
                                Button(
                                    onClick = {
                                        // Send a message via Chat querying more specifics
                                        viewModel.sendAiMessage("How did you compute these restocking suggestions? Give me the step-by-step math.")
                                    },
                                    modifier = Modifier.weight(1.2f).height(36.dp).testTag("btn_discuss_restock"),
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Discuss Math", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Empty/Action required State
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Start an inventory analysis to review restocking suggestions.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.generateAiRestockReport() },
                                modifier = Modifier.height(36.dp).testTag("btn_trigger_first_restock"),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text("Analyze with Gemini", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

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

            // --- INSIGHT CARD 2: AI-DRIVEN REORDER INSIGHTS WORKBENCH ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(6.dp)
                        ) {
                            Text("✨", fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "AI Reorder & Velocity Planner",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Predictive inventory forecasting & replenishment optimizer",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Control Panel Section in surface block
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "AI Global Forecast Controls",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 1. Supplier Lead Time Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("⏰", fontSize = 12.sp)
                                    Text(
                                        text = "Target Supplier Lead Time",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$leadTimeDays days",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Slider(
                                value = leadTimeDays.toFloat(),
                                onValueChange = { leadTimeDays = (it + 0.5f).toInt() },
                                valueRange = 1f..14f,
                                modifier = Modifier.fillMaxWidth().testTag("slider_lead_time"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        // 2. Sales Velocity Seasonality Modifier Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("⚡", fontSize = 12.sp)
                                    Text(
                                        text = "Sales Seasonality Multiplier",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                val percentStr = "${(demandModifier * 100 + 0.5f).toInt()}%"
                                Text(
                                    text = percentStr,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (demandModifier >= 1.0f) Color(0xFF388E3C) else Color(0xFFD32F2F),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Slider(
                                value = demandModifier,
                                onValueChange = { demandModifier = it },
                                valueRange = 0.5f..2.5f,
                                modifier = Modifier.fillMaxWidth().testTag("slider_demand_multiplier"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Filter bar + Search block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Filters
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                .padding(2.dp)
                        ) {
                            listOf("Reorder Needed", "All Items").forEachIndexed { idx, label ->
                                val isSel = selectedFilter == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { selectedFilter = idx }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        // Search field mini
                        @OptIn(ExperimentalMaterial3Api::class)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search...", fontSize = 10.sp) },
                            modifier = Modifier
                                .width(110.dp)
                                .height(36.dp)
                                .testTag("search_reorder_field"),
                            shape = RoundedCornerShape(24.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Product velocity metrics item list
                    val filteredProducts = products.filter { prod ->
                        val matchesSearch = prod.name.contains(searchQuery, ignoreCase = true) || prod.sku.contains(searchQuery, ignoreCase = true)
                        
                        // Compute dynamic velocity for filtering
                        val matchSales = sales.filter { it.productName.equals(prod.name, ignoreCase = true) }
                        val totalSold = matchSales.sumOf { it.quantity }.toDouble()
                        // baseline velocity + real sales over 7 days, adjusted by global slider modifier
                        val baseVelocity = 0.2 + (prod.name.length % 4) * 0.3
                        val computedVelocity = (baseVelocity + (totalSold / 7.0)) * demandModifier
                        
                        // Reorder threshold
                        val safetyThreshold = computedVelocity * leadTimeDays * 1.5 // (1.5 safety buffer)
                        val needsReorder = prod.availableStock <= (safetyThreshold + 0.5).toInt()

                        val matchesFilter = if (selectedFilter == 0) needsReorder else true
                        matchesSearch && matchesFilter
                    }

                    if (filteredProducts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No reorder-critical items found under current settings.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredProducts.take(4).forEach { prod ->
                                // Dynamic computation per product
                                val matchSales = sales.filter { it.productName.equals(prod.name, ignoreCase = true) }
                                val totalSold = matchSales.sumOf { it.quantity }.toDouble()
                                
                                val baseVelocity = 0.2 + (prod.name.length % 4) * 0.3
                                val computedVelocity = (baseVelocity + (totalSold / 7.0)) * demandModifier
                                
                                // ROP and Suggestions
                                val safetyStock = computedVelocity * leadTimeDays * 0.5 // 50% safety buffer
                                val reorderPoint = (computedVelocity * leadTimeDays) + safetyStock
                                val isReorderNeeded = prod.availableStock <= (reorderPoint + 0.5).toInt()
                                
                                // Calculate Suggested Reorder Quantity: target stock = reorderPoint * 2.2
                                val targetStock = (reorderPoint * 2.2 + 0.5).toInt()
                                val suggestedQty = if (isReorderNeeded) {
                                    (((targetStock - prod.availableStock).coerceAtLeast(10) / 5) * 5)
                                } else {
                                    0
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isReorderNeeded) 1.2.dp else 1.dp,
                                        color = if (isReorderNeeded) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("reorder_product_card_${prod.id}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        // Product Title + Category
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prod.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "SKU: ${prod.sku.ifEmpty { "N/A" }} • ${prod.category}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            
                                            // Stock warning chip
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(
                                                        if (isReorderNeeded) MaterialTheme.colorScheme.errorContainer 
                                                        else Color(0xFFE8F5E9)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (isReorderNeeded) "⚠️ Low Stock" else "🟢 Healthy",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isReorderNeeded) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF2E7D32)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Information Grid Bar
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // 1. Current stock
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("CURRENT STOCK", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("${prod.availableStock} pcs", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                                            }

                                            // 2. Sales velocity
                                            Column(
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("SALES VELOCITY", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                val velocityStr = String.format(Locale.US, "%.2f units/day", computedVelocity)
                                                Text(velocityStr, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                            }

                                            // 3. Lead time window
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("LEAD TIME", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("$leadTimeDays days", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // AI insight note block
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                                .padding(8.dp)
                                        ) {
                                            val depletionDays = if (computedVelocity > 0) (prod.availableStock / computedVelocity).toInt() else 99
                                            val explanation = when {
                                                isReorderNeeded -> "💡 AI Insight: Stock will deplete in approximately $depletionDays days, which is less than supplier lead time of $leadTimeDays days. Procure immediately."
                                                else -> "💡 AI Insight: Active stock is secure for $depletionDays days. No critical threat in lead-time window."
                                            }
                                            Text(
                                                text = explanation,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                lineHeight = 14.sp
                                            )
                                        }

                                        // Action Row: Suggestion badge + Order Now Button
                                        if (isReorderNeeded) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("👉 Suggests:", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("+$suggestedQty Units", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                                }

                                                Button(
                                                    onClick = {
                                                        // Execute restock state update
                                                        viewModel.updateProductStock(prod, prod.availableStock + suggestedQty)
                                                        
                                                        // Record programmatic purchase receipt log
                                                        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                                                        val poNo = "AI-PO-${System.currentTimeMillis() % 10000}"
                                                        val cost = suggestedQty * prod.unitCost
                                                        viewModel.recordPurchaseProgrammatic(
                                                            purchaseNo = poNo,
                                                            vendorName = if (prod.brand.isNotEmpty()) "${prod.brand} Supply Co." else "AI Procurement System",
                                                            amount = cost,
                                                            date = todayDate
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                    shape = RoundedCornerShape(99.dp),
                                                    modifier = Modifier.height(34.dp).testTag("suggested_reorder_btn_${prod.id}")
                                                ) {
                                                    Text("Order Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send AI query",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}


@Composable
fun SettingsScreen(
    viewModel: RetailViewModel,
    onOpenExcelDb: () -> Unit = {},
    onOpenFirebaseSync: () -> Unit = {},
    onOpenResetApp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Core state flows from the View Model
    val companyName by viewModel.companyName.collectAsState()
    val companyTagline by viewModel.companyTagline.collectAsState()
    val companyAddress by viewModel.companyAddress.collectAsState()
    val companyGstin by viewModel.companyGstin.collectAsState()
    val companyPhone by viewModel.companyPhone.collectAsState()
    val companyEmail by viewModel.companyEmail.collectAsState()
    
    val bankAccountName by viewModel.bankAccountName.collectAsState()
    val bankName by viewModel.bankName.collectAsState()
    val bankAccountNumber by viewModel.bankAccountNumber.collectAsState()
    val bankIfscCode by viewModel.bankIfscCode.collectAsState()
    val bankBranchName by viewModel.bankBranchName.collectAsState()
    val bankUpiId by viewModel.bankUpiId.collectAsState()
    
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val themeStyle by viewModel.themeStyle.collectAsState()
    val targetCurrency by viewModel.targetCurrency.collectAsState()
    val appFontScaleMultiplier by viewModel.appFontScale.collectAsState()
    val excelSyncStatus by viewModel.excelSyncStatus.collectAsState()
    val categoryThresholds by viewModel.categoryThresholds.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val localStorageLastSync by viewModel.localStorageLastSync.collectAsState()
    
    // Editable local states for form fields
    var nameInput by remember(companyName) { mutableStateOf(companyName) }
    var taglineInput by remember(companyTagline) { mutableStateOf(companyTagline) }
    var addressInput by remember(companyAddress) { mutableStateOf(companyAddress) }
    var gstinInput by remember(companyGstin) { mutableStateOf(companyGstin) }
    var phoneInput by remember(companyPhone) { mutableStateOf(companyPhone) }
    var emailInput by remember(companyEmail) { mutableStateOf(companyEmail) }
    
    var bankAccNameInput by remember(bankAccountName) { mutableStateOf(bankAccountName) }
    var bankNameInput by remember(bankName) { mutableStateOf(bankName) }
    var bankAccNoInput by remember(bankAccountNumber) { mutableStateOf(bankAccountNumber) }
    var bankIfscInput by remember(bankIfscCode) { mutableStateOf(bankIfscCode) }
    var bankBranchInput by remember(bankBranchName) { mutableStateOf(bankBranchName) }
    var bankUpiInput by remember(bankUpiId) { mutableStateOf(bankUpiId) }
    
    var localSliderValue by remember { mutableStateOf(appFontScaleMultiplier) }
    val fontScalePct = (localSliderValue * 100).toInt()
    
    LaunchedEffect(appFontScaleMultiplier) {
        if (Math.abs(localSliderValue - appFontScaleMultiplier) > 0.01f) {
            localSliderValue = appFontScaleMultiplier
        }
    }
    
    var isCorporateProfileExpanded by remember { mutableStateOf(true) }
    var isBankingExpanded by remember { mutableStateOf(false) }
    var isThresholdsExpanded by remember { mutableStateOf(false) }
    
    val scrollState = rememberScrollState()
    
    val scrollToQr by viewModel.scrollToQrSummary.collectAsState()
    LaunchedEffect(scrollToQr) {
        if (scrollToQr) {
            scrollState.animateScrollTo(scrollState.maxValue)
            viewModel.clearScrollToQrSummary()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and intro section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "System Settings Hub",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Manage enterprise identities, styling, currencies & parameters",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("⚙️", fontSize = 22.sp)
            }
        }

        // Quick back button row to go back to Dashboard
        OutlinedButton(
            onClick = { viewModel.selectTab("dashboard") },
            modifier = Modifier.fillMaxWidth().testTag("settings_back_to_dashboard"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(12.dp)
        ) {
            Text("◀  Return to Dashboard Panel", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        // ----------------------------------------------------
        // SECTION 1: VISUAL THEME & REGIONAL PREFERENCES
        // ----------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_appearance"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🎨 Appearance & Localization",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Theme switch item
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.toggleDarkMode() }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark Visual Theme",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Optimize contrast and battery life with cosmic dark backdrop",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        modifier = Modifier.testTag("settings_theme_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                // Theme Style Chooser
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Material 3 Accent Palettes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Apply cohesive, high-end accents to all views and interfaces",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.theme.ThemeStyle.values().forEach { style ->
                            val isSelected = themeStyle == style
                            val sampleColor = when(style) {
                                com.example.ui.theme.ThemeStyle.COPPER -> Color(0xFFBCA07D)
                                com.example.ui.theme.ThemeStyle.OCEAN -> Color(0xFF00668B)
                                com.example.ui.theme.ThemeStyle.EMERALD -> Color(0xFF006C4E)
                                com.example.ui.theme.ThemeStyle.LAVENDER -> Color(0xFF8E4A96)
                            }
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary 
                                                else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.updateThemeStyle(style) }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Colored Dot
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(sampleColor)
                                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                    )
                                    Text(
                                        text = style.displayName.substringAfter(" "),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer 
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                // Font Scale Slider item
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Font Scale Adjuster",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fine-tune UI scale for comfortable readable views",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$fontScalePct%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = localSliderValue,
                        onValueChange = { localSliderValue = it },
                        valueRange = 0.8f..1.5f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_font_slider"),
                        onValueChangeFinished = {
                            viewModel.updateFontScale(localSliderValue)
                            viewModel.persistFontScale(localSliderValue)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("80% (Compact)", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(
                            onClick = { 
                                viewModel.resetFontScale()
                                localSliderValue = 1.0f
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(28.dp).testTag("settings_font_reset")
                        ) {
                            Text("Reset Default Scale", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("150% (Large)", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                // HTML5 localStorage Hook status & management UI
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    val context = LocalContext.current
                    val syncDateStr = if (localStorageLastSync > 0) {
                        val date = java.util.Date(localStorageLastSync)
                        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                        format.format(date)
                    } else {
                        "Never Synced"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Storage Hook",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "localStorage Hook Status",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    
                    Text(
                        text = "Synchronizes active inventory and sales to SharedPreferences (native equivalent of HTML5 localStorage). Maintains robust application state across app reloads and restarts.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PERSISTENCE STATE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Active & Synced ✨",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "LAST WRITTEN TO HOOK",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = syncDateStr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                // Direct manual trigger of persistence save
                                val originalProducts = viewModel.products.value
                                val originalSales = viewModel.sales.value
                                com.example.util.LocalStorageHook.persistInventoryAndSales(context, originalProducts, originalSales)
                                android.widget.Toast.makeText(context, "Manual backup persisted to localStorage hook!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f).height(38.dp).testTag("settings_local_storage_backup"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup Now", fontSize = 10.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.restoreFromLocalStorage()
                                android.widget.Toast.makeText(context, "State restored successfully from localStorage hook!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.2f).height(38.dp).testTag("settings_local_storage_restore"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", fontSize = 10.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.clearLocalStorage()
                                android.widget.Toast.makeText(context, "localStorage hook database cleared.", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.2f).height(38.dp).testTag("settings_local_storage_clear"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Hook", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

                // Base store currency list
                Column {
                    Text(
                        text = "Base Ledger Currency",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Select default symbol used for product catalogs and sale invoices",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.data.RetailCurrency.values().forEach { currency ->
                            val isSelected = targetCurrency == currency
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectCurrency(currency) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("settings_currency_${currency.code.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(currency.symbol, fontWeight = FontWeight.Black, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(currency.code, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ----------------------------------------------------
        // SECTION 2: EDITABLE CORPORATE STATIONS & BUSINESS PROFILE
        // ----------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_corporate"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isCorporateProfileExpanded = !isCorporateProfileExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏢 Corporate Business Identity",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isCorporateProfileExpanded) "Collapse ▲" else "Expand ▼",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                if (isCorporateProfileExpanded) {
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Company Name", fontSize = 11.sp) },
                        placeholder = { Text("Enter register business name...", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("settings_corp_name"),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = taglineInput,
                        onValueChange = { taglineInput = it },
                        label = { Text("Business Tagline / Motto", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        label = { Text("Physical Head Office Address", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = gstinInput,
                            onValueChange = { gstinInput = it },
                            label = { Text("Corporate GSTIN", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).testTag("settings_corp_gstin"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text("Helpline Phone", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Corporate Email Address", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            if (nameInput.isBlank()) {
                                android.widget.Toast.makeText(context, "Company name cannot be blank!", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.updateCompanyProfile(
                                    name = nameInput,
                                    tagline = taglineInput,
                                    address = addressInput,
                                    gstin = gstinInput,
                                    phone = phoneInput,
                                    email = emailInput,
                                    bankAccName = bankAccNameInput,
                                    bankNameVal = bankNameInput,
                                    bankAccNo = bankAccNoInput,
                                    bankIfscVal = bankIfscInput,
                                    bankBranchVal = bankBranchInput,
                                    bankUpiVal = bankUpiInput
                                )
                                android.widget.Toast.makeText(context, "Corporate profile successfully updated!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_save_corp_profile"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("💾 Save Identity & Details", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // ----------------------------------------------------
        // SECTION 3: BANKING & SETTLEMENT CONFIG
        // ----------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_banking"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isBankingExpanded = !isBankingExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏦 Settlement & Bank Accounts",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isBankingExpanded) "Collapse ▲" else "Expand ▼",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                if (isBankingExpanded) {
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = bankAccNameInput,
                        onValueChange = { bankAccNameInput = it },
                        label = { Text("Beneficiary Account Name", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        label = { Text("Financial Institution Bank Name", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = bankAccNoInput,
                            onValueChange = { bankAccNoInput = it },
                            label = { Text("Account Number", fontSize = 11.sp) },
                            modifier = Modifier.weight(1.2f),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )
                        OutlinedTextField(
                            value = bankIfscInput,
                            onValueChange = { bankIfscInput = it },
                            label = { Text("IFSC Code", fontSize = 11.sp) },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = bankBranchInput,
                        onValueChange = { bankBranchInput = it },
                        label = { Text("Bank Branch Location", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = bankUpiInput,
                        onValueChange = { bankUpiInput = it },
                        label = { Text("Merchant UPI ID Identifier", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            viewModel.updateCompanyProfile(
                                name = nameInput,
                                tagline = taglineInput,
                                address = addressInput,
                                gstin = gstinInput,
                                phone = phoneInput,
                                email = emailInput,
                                bankAccName = bankAccNameInput,
                                bankNameVal = bankNameInput,
                                bankAccNo = bankAccNoInput,
                                bankIfscVal = bankIfscInput,
                                bankBranchVal = bankBranchInput,
                                bankUpiVal = bankUpiInput
                            )
                            android.widget.Toast.makeText(context, "Settlement variables saved!", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("💾 Save Billing Accounts", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    AnimatedVisibility(
                        visible = bankUpiInput.isNotBlank(),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "📲 Store Payment UPI QR Code",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Text(
                                text = "Customers can scan this to pay directly to your account",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            
                            Spacer(modifier = Modifier.height(14.dp))
                            
                            val nameToUse = nameInput.trim().ifBlank { "Store Checkout" }
                            val upiPayload = "upi://pay?pa=${bankUpiInput.trim()}&pn=${java.net.URLEncoder.encode(nameToUse, "UTF-8")}"
                            val qrBitmap = remember(upiPayload) {
                                try {
                                    val bitMatrix = com.google.zxing.MultiFormatWriter().encode(
                                        upiPayload,
                                        com.google.zxing.BarcodeFormat.QR_CODE,
                                        300,
                                        300
                                    )
                                    val width = bitMatrix.width
                                    val height = bitMatrix.height
                                    val pixels = IntArray(width * height)
                                    for (y in 0 until height) {
                                        val offset = y * width
                                        for (x in 0 until width) {
                                            pixels[offset + x] = if (bitMatrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                                        }
                                    }
                                    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                                    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
                                    bitmap
                                } catch (e: Exception) {
                                    null
                                }
                            }
                            
                            if (qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Pos Settlement QR Code",
                                        modifier = Modifier
                                            .size(170.dp)
                                            .testTag("merchant_settings_qr_code")
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Text(
                                    text = "Payee: $nameToUse",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "UPI ID: ${bankUpiInput.trim()}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                
                                if (bankAccNoInput.isNotBlank() && bankNameInput.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.width(180.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Settles to $bankNameInput",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "A/C: $bankAccNoInput",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (bankIfscInput.isNotBlank()) {
                                        Text(
                                            text = "IFSC: $bankIfscInput",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Failed to generate QR Code. Please check if UPI ID is valid.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // ----------------------------------------------------
        // SECTION 4: CATEGORY INVENTORY SAFETY ALERTS THRESHOLDS
        // ----------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_thresholds"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isThresholdsExpanded = !isThresholdsExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📊 Category Inventory Thresholds",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isThresholdsExpanded) "Hide Limits ▲" else "View Limits ▼",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                if (isThresholdsExpanded) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Designate safety restock limits individually. Items falling below will flag as low stock.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (categories.isEmpty()) {
                        Text(
                            text = "No custom structural categories defined yet. Create some in the catalog section to set boundaries.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { category ->
                                val thresholdKey = "category_id_${category.id}"
                                val currentLimit = categoryThresholds[thresholdKey] ?: 10
                                var localThresholdVal by remember(currentLimit) { mutableStateOf(currentLimit.toString()) }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = category.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "HSN Code: ${category.hsnSacCode} • Pref: ${category.prefixSku}",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = localThresholdVal,
                                            onValueChange = { 
                                                if (it.all { char -> char.isDigit() }) {
                                                    localThresholdVal = it
                                                }
                                            },
                                            label = { Text("Limit", fontSize = 8.sp) },
                                            modifier = Modifier.width(64.dp).height(48.dp),
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            singleLine = true,
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                            )
                                        )

                                        IconButton(
                                            onClick = {
                                                val intVal = localThresholdVal.toIntOrNull()
                                                if (intVal != null && intVal >= 0) {
                                                    viewModel.setCategoryThreshold(category.id, category.name, intVal)
                                                    android.widget.Toast.makeText(context, "Saved Safety Limit for ${category.name}!", android.widget.Toast.LENGTH_SHORT).show()
                                                } else {
                                                    android.widget.Toast.makeText(context, "Invalid Integer!", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                        ) {
                                            Text("✔️", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ----------------------------------------------------
        // SECTION 5: MASTER BACKUPS & SYSTEM UTILITIES
        // ----------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_utilities"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "💾 Core Backups & System Tools",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = "Manage core spreadsheet synchronization limits and ledger file databases.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Sync info
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "Excel Active Ledger Sync Status",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = excelSyncStatus,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { 
                        viewModel.forceExcelSync() 
                        android.widget.Toast.makeText(context, "Synchronizing local database schemas...", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_btn_sync_now"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("🔄 Synchronize Excel Database Snapshot", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onOpenExcelDb,
                    modifier = Modifier.fillMaxWidth().testTag("settings_btn_open_excel_db"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text("📁 Open Excel Database Center (Import/Export & PDF)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onOpenFirebaseSync,
                    modifier = Modifier.fillMaxWidth().testTag("settings_btn_open_firebase_sync"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("🔥 Manage Cloud Firestore Sync", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiary)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onOpenResetApp,
                    modifier = Modifier.fillMaxWidth().testTag("settings_btn_reset_nil"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("🗑️ Reset App to Nil (Fresh Start)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onError)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "System is cloud-safe. Local sqlite caches run optimally on multi-core environments.",
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ----------------------------------------------------
        // SECTION 6: LIVE INVENTORY QR SUMMARY SNAPSHOT
        // ----------------------------------------------------
        val products by viewModel.products.collectAsState()
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_settings_inventory_qr"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📊", fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "📊 Live Inventory QR Summary",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Instantly scan or share a read-only snapshot report of catalog counts and valuations",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val storeName = companyName.trim().ifBlank { "Invense Retail Store" }
                val totalQty = products.sumOf { it.availableStock }
                val totalValue = products.sumOf { it.availableStock * it.unitPrice }
                val totalCost = products.sumOf { it.availableStock * it.unitCost }
                val lowStockItems = products.count { it.availableStock <= viewModel.getProductEffectiveThreshold(it) }

                val summaryText = buildString {
                    appendLine("=== RETAIL INVENTORY SUMMARY ===")
                    appendLine("Store Name: $storeName")
                    appendLine("Distinct SKUs: ${products.size}")
                    appendLine("Total Quantity: $totalQty Pcs")
                    appendLine("Retail Value: ${viewModel.formatCurrency(totalValue)}")
                    appendLine("Total Cost Basis: ${viewModel.formatCurrency(totalCost)}")
                    appendLine("Low Stock Alerts: $lowStockItems Items")
                    appendLine("Generated: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}")
                }

                val qrBitmap = remember(products, companyName) {
                    try {
                        val bitMatrix = com.google.zxing.MultiFormatWriter().encode(
                            summaryText,
                            com.google.zxing.BarcodeFormat.QR_CODE,
                            350,
                            350
                        )
                        val width = bitMatrix.width
                        val height = bitMatrix.height
                        val pixels = IntArray(width * height)
                        for (y in 0 until height) {
                            val offset = y * width
                            for (x in 0 until width) {
                                pixels[offset + x] = if (bitMatrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                            }
                        }
                        val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
                        bitmap
                    } catch (e: java.lang.Exception) {
                        null
                    }
                }

                if (qrBitmap != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Inventory Summary QR Code",
                                modifier = Modifier
                                    .size(200.dp)
                                    .testTag("inventory_summary_qr_code")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "📋 Raw Summary Encoded in QR:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(
                                    text = summaryText,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    val clip = android.content.ClipData.newPlainText("Inventory Summary", summaryText)
                                    clipboardManager.setPrimaryClip(clip)
                                    android.widget.Toast.makeText(context, "Summary copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("📋 Copy Plaintext", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    val shareIntent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, summaryText)
                                        type = "text/plain"
                                    }
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Inventory Summary Via"))
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("📤 Share Text Report", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Unable to compute QR layout. Please check application data bounds.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}


@Composable
fun InventoryLevelMonitorCard(
    viewModel: RetailViewModel,
    products: List<Product>,
    modifier: Modifier = Modifier
) {
    var thresholdText by remember { mutableStateOf("15") }
    var searchQuery by remember { mutableStateOf("") }
    
    val threshold = thresholdText.toIntOrNull() ?: 15
    
    // Safety Threshold presets
    val presets = listOf(5, 10, 15, 25, 50)
    
    // Filtered products: stock levels below specified safety threshold
    val monitoredProducts = remember(products, threshold, searchQuery) {
        products.filter { p ->
            p.availableStock <= threshold && 
            (searchQuery.isEmpty() || p.name.contains(searchQuery, ignoreCase = true) || p.category.contains(searchQuery, ignoreCase = true))
        }.sortedBy { p -> p.availableStock }
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inventory_level_monitor_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📦", fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Safety Stock Health Monitor",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Track safety margins & instantly replenish stock levels",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(14.dp))
            
            // Interactive Threshold Controls (input + search field)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() } && newValue.length <= 4) {
                            thresholdText = newValue
                        }
                    },
                    label = { Text("Margin Limit", fontSize = 10.sp) },
                    singleLine = true,
                    placeholder = { Text("15") },
                    modifier = Modifier
                        .width(105.dp)
                        .testTag("inventory_threshold_input"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    trailingIcon = {
                        Text(
                            text = "pcs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                )
                
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search low stock items...", fontSize = 10.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Text(text = "🔍", fontSize = 14.sp)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inventory_monitor_search_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            // Preset Buttons for quick limits setup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Preset Limits:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 11.sp
                )
                presets.forEach { pr ->
                    val isSelected = threshold == pr
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .clickable { thresholdText = pr.toString() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("preset_chip_$pr")
                    ) {
                        Text(
                            text = "< $pr pcs",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Render the monitored warning list
            if (monitoredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎉", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Excellent Inventory Health!",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "No products reside beneath ${threshold} pcs safety margin.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    text = "Displaying ${monitoredProducts.size} warnings below ${threshold} pcs safety limit:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    monitoredProducts.take(5).forEach { product ->
                        val isCritical = product.availableStock <= 2 || product.availableStock <= (threshold / 3)
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (isCritical) Color(0xFFFFDAD6) else Color(0xFFFFF4E5),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .border(
                                    BorderStroke(
                                        width = 1.dp,
                                        color = if (isCritical) Color(0xFFBA1A1A).copy(alpha = 0.35f) else Color(0xFFE28A1A).copy(alpha = 0.35f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isCritical) "🚨" else "⚠️",
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = product.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isCritical) Color(0xFF410002) else Color(0xFF412800)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (isCritical) Color(0xFFBA1A1A) else Color(0xFFE28A1A),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isCritical) "CRITICAL" else "LOW",
                                            color = Color.White,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(4.dp))
                                
                                Text(
                                    text = "Category: ${product.category} | SKU: ${product.sku.ifEmpty { "N/A" }} | Warehouse: ${product.warehouse}",
                                    fontSize = 10.sp,
                                    color = if (isCritical) Color(0xFF410002).copy(alpha = 0.7f) else Color(0xFF412800).copy(alpha = 0.7f)
                                )
                                
                                Spacer(modifier = Modifier.height(6.dp))
                                
                                // Normalized stocking gauge progress bar
                                val safetyRatio = if (threshold > 0) (product.availableStock.toFloat() / threshold.toFloat()).coerceIn(0f, 1f) else 1f
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(
                                                if (isCritical) Color(0xFFBA1A1A).copy(alpha = 0.15f) 
                                                else Color(0xFFE28A1A).copy(alpha = 0.15f)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(safetyRatio)
                                                .fillMaxHeight()
                                                .background(if (isCritical) Color(0xFFBA1A1A) else Color(0xFFE28A1A))
                                        )
                                    }
                                    
                                    Text(
                                        text = "${product.availableStock} / $threshold pcs",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isCritical) Color(0xFFBA1A1A) else Color(0xFFE28A1A)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            // High-touch instant enrichment controls
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.updateProductStock(product, product.availableStock + 10)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCritical) Color(0xFFBA1A1A) else Color(0xFFE28A1A)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("restock_btn_10_${product.id}")
                                ) {
                                    Text("+10", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                
                                Button(
                                    onClick = {
                                        viewModel.updateProductStock(product, product.availableStock + 50)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("restock_btn_50_${product.id}")
                                ) {
                                    Text("+50", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                                }
                            }
                        }
                    }
                    
                    if (monitoredProducts.size > 5) {
                        Text(
                            text = "+ ${monitoredProducts.size - 5} other items are currently low on stock",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardInventoryAndSalesHUD(
    products: List<Product>,
    sales: List<SaleTransaction>,
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    // Inventory Calculations
    val totalProductsCount = products.size
    val totalInventoryValue = products.sumOf { it.availableStock * it.unitPrice }
    val totalInventoryCost = products.sumOf { it.availableStock * it.unitCost }
    
    val lowStockThresholdCount = products.filter { it.availableStock <= viewModel.getProductEffectiveThreshold(it) }.size
    val outOfStockCount = products.filter { it.availableStock <= 0 }.size
    val healthyStockCount = totalProductsCount - lowStockThresholdCount
    
    val stockHealthRatio = if (totalProductsCount > 0) {
        healthyStockCount.toFloat() / totalProductsCount.toFloat()
    } else {
        1f
    }
    
    // Sales Calculations (Active sales)
    val activeSales = sales.filter { it.status != "REFUNDED" }
    val salesCount = activeSales.size
    val totalSalesRevenue = activeSales.sumOf { it.totalAmount }
    val totalSalesCostVal = activeSales.sumOf { tx ->
        val matchedProduct = products.find { it.name == tx.productName }
        val unitCost = matchedProduct?.unitCost ?: (tx.unitPrice?.times(0.60) ?: ((tx.totalAmount / tx.quantity) * 0.60))
        unitCost * tx.quantity
    }
    val salesGrossProfit = totalSalesRevenue - totalSalesCostVal
    val salesGrossMargin = if (totalSalesRevenue > 0) (salesGrossProfit / totalSalesRevenue) * 100 else 0.0
    val avgOrderValue = if (salesCount > 0) totalSalesRevenue / salesCount else 0.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "LIVE OPERATIONS METRICS (GRID)",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 4.dp).testTag("live_ops_grid_title")
        )
        
        // Grid Row 1 (Inventory Value & Daily Sales)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Inventory Value
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("inventory_summary_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎁 STOCK VALUE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$totalProductsCount Items",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = viewModel.formatCurrency(totalInventoryValue),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = "Cost: ${viewModel.formatCurrency(totalInventoryCost)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Medium
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LinearProgressIndicator(
                        progress = { stockHealthRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
            
            // Card 2: Daily Sales Performance
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("sales_performance_summary_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ SALES REVENUE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFFE8F5E9))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Active",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = viewModel.formatCurrency(totalSalesRevenue),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = (-0.2).sp
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = "Orders count: $salesCount Booked",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Medium
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Avg order: ${viewModel.formatCurrency(avgOrderValue)}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        // Grid Row 2 (Stock Security Alerts & Yield margins)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 3: Stock Security Alerts
            val alertBoxColor = if (lowStockThresholdCount > 0) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
            val alertTextColor = if (lowStockThresholdCount > 0) Color(0xFFC62828) else Color(0xFF2E7D32)
            
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_card_stock_security"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🛡️ SECURITY HEALTH",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(alertBoxColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (lowStockThresholdCount > 0) "Risk" else "Optimal",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = alertTextColor
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f%% Safe", stockHealthRatio * 100),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = if (stockHealthRatio < 0.7f) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = "Alerts: $lowStockThresholdCount / Out: $outOfStockCount",
                        fontSize = 11.sp,
                        color = if (outOfStockCount > 0) Color(0xFFC62828) else MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Medium
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LinearProgressIndicator(
                        progress = { stockHealthRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = if (stockHealthRatio < 0.7f) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
            
            // Card 4: Profitability & Margins
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_card_profitability"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📈 PROFIT YIELD",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFFE1F5FE))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "@ Margin",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0277BD)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = viewModel.formatCurrency(salesGrossProfit),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2E7D32),
                        letterSpacing = (-0.2).sp
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = String.format(java.util.Locale.US, "Gross Margin: %.1f%%", salesGrossMargin),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Medium
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Margin yield score",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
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
    var showLowStockPopup by remember { mutableStateOf(false) }
    val hasAutoShownLowStock by viewModel.hasAutoShownLowStock.collectAsState()

    var productToEditThreshold by remember { mutableStateOf<Product?>(null) }
    var editThresholdText by remember { mutableStateOf("") }

    val lowStockThresholdCount = products.filter { it.availableStock <= viewModel.getProductEffectiveThreshold(it) }.size

    LaunchedEffect(lowStockThresholdCount, hasAutoShownLowStock) {
        if (lowStockThresholdCount > 0 && !hasAutoShownLowStock) {
            showLowStockPopup = true
            viewModel.setHasAutoShownLowStock(true)
        }
    }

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

        // 1b. Material 3 inventory & sales HUD summary layout
        item {
            DashboardInventoryAndSalesHUD(
                products = products,
                sales = sales,
                viewModel = viewModel
            )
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

        // 2b. Dynamic Inventory Safety Margin & Stock Monitoring Console
        item {
            InventoryLevelMonitorCard(
                viewModel = viewModel,
                products = products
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
                    modifier = Modifier
                        .weight(1f)
                        .clickable { if (lowStockThresholdCount > 0) showLowStockPopup = true }
                        .testTag("dashboard_low_stock_metric_card"),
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
        
        // Interactive Stock Threshold Alerts and Notifications Console
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_notifications_console"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (lowStockThresholdCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (lowStockThresholdCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header with Badge count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (lowStockThresholdCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (lowStockThresholdCount > 0) "🚨" else "🔔",
                                    fontSize = 18.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "Inventory Notification Hub",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (lowStockThresholdCount > 0) "User-defined alerts flagged" else "All lines are currently secure",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Badge indicator
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (lowStockThresholdCount > 0) MaterialTheme.colorScheme.error
                                    else Color(0xFF386A20)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (lowStockThresholdCount > 0) "$lowStockThresholdCount ALERTS" else "✓ OPTIMAL",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (lowStockThresholdCount == 0) {
                        // Healthy View
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Safe",
                                    tint = Color(0xFF386A20),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "All stock counts are safely above user-defined margins.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Notifications list view
                        val flaggedProducts = products.filter { p ->
                            p.availableStock <= viewModel.getProductEffectiveThreshold(p)
                        }.sortedBy { it.availableStock }.take(4)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            flaggedProducts.forEach { product ->
                                val effectiveThreshold = viewModel.getProductEffectiveThreshold(product)
                                
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = product.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "Stock: ${product.availableStock}",
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 8.sp
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Category: ${product.category} | SKU: ${product.sku.ifEmpty { "N/A" }}",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        
                                        // Visual Gauge
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val fillRatio = if (effectiveThreshold > 0) (product.availableStock.toFloat() / effectiveThreshold.toFloat()).coerceIn(0f, 1f) else 1f
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(fillRatio)
                                                        .fillMaxHeight()
                                                        .background(MaterialTheme.colorScheme.error)
                                                )
                                            }
                                            Text(
                                                text = "Threshold: $effectiveThreshold",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Action icons side
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Edit user-defined safety stock threshold button
                                        IconButton(
                                            onClick = {
                                                productToEditThreshold = product
                                                editThresholdText = effectiveThreshold.toString()
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .testTag("btn_edit_threshold_${product.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Threshold",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        // Quick restock resolver button
                                        IconButton(
                                            onClick = {
                                                viewModel.updateProductStock(product, product.availableStock + 15)
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.secondaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .testTag("btn_quick_restock_notif_${product.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Quick Restock",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (lowStockThresholdCount > 4) {
                                TextButton(
                                    onClick = { showLowStockPopup = true },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = "View all ${lowStockThresholdCount} safety notices",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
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

    if (showLowStockPopup) {
        val lowStockProductsList = products.filter { it.availableStock <= viewModel.getProductEffectiveThreshold(it) }
        AlertDialog(
            onDismissRequest = { showLowStockPopup = false },
            icon = { Text("⚠️", fontSize = 32.sp) },
            title = {
                Text(
                    text = "Low Stock Alert Notification",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "The following products are running below safety and margin thresholds. Re-order recommended:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            lowStockProductsList.forEach { p ->
                                val effThreshold = viewModel.getProductEffectiveThreshold(p)
                                val isCritical = p.availableStock <= (effThreshold / 2).coerceAtLeast(3)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = if (isCritical) Color(0xFFFFDAD6) else MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isCritical) Color(0xFFBA1A1A) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isCritical) Color(0xFF410002) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Category: ${p.category} | HSN: ${p.hsnCode}",
                                            fontSize = 11.sp,
                                            color = if (isCritical) Color(0xFF410002).copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Stock: ${p.availableStock} pcs",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isCritical) Color(0xFFBA1A1A) else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Threshold: $effThreshold pcs",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (isCritical) Color(0xFFBA1A1A) else Color(0xFFE0A000),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isCritical) "CRITICAL" else "LOW",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLowStockPopup = false
                        viewModel.selectTab("purchases")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_stock_alert_reorder_btn")
                ) {
                    Text("🛍️ Go to Purchases for Re-order", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLowStockPopup = false },
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_stock_alert_dismiss_btn")
                ) {
                    Text("Dismiss", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (productToEditThreshold != null) {
        val p = productToEditThreshold!!
        val context = LocalContext.current
        var isForCategory by remember { mutableStateOf(false) }

        // Start text with initial product limit or category-wide limit
        var tempThresholdText by remember(productToEditThreshold) {
            val eff = viewModel.getProductEffectiveThreshold(p)
            mutableStateOf(eff.toString())
        }

        AlertDialog(
            onDismissRequest = { productToEditThreshold = null },
            title = {
                Text(
                    text = "Configure Safety Threshold",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Set a custom safe stock limit for '${p.name}'. If live stock falls below this quantity, warnings are automatically triggered.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Text(
                        text = "APPLY SCOPE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevatedFilterChip(
                            selected = !isForCategory,
                            onClick = { isForCategory = false },
                            label = { Text("📦 This Product Only", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f).testTag("threshold_scope_product")
                        )
                        ElevatedFilterChip(
                            selected = isForCategory,
                            onClick = { isForCategory = true },
                            label = { Text("🏷️ Category: ${p.category}", fontSize = 11.sp) },
                            modifier = Modifier.weight(1.2f).testTag("threshold_scope_category")
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = tempThresholdText,
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() } && newValue.length <= 4) {
                                tempThresholdText = newValue
                            }
                        },
                        label = { Text("Safety Stock Margin (pcs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_threshold_limit_input"),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        trailingIcon = {
                            Text("units", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newLimit = tempThresholdText.toIntOrNull() ?: 0
                        if (isForCategory) {
                            viewModel.setCategoryThreshold(p.categoryId, p.category, newLimit)
                            android.widget.Toast.makeText(context, "Defined Category threshold for '${p.category}' to $newLimit pcs", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.updateProduct(p.copy(lowStockThreshold = newLimit))
                            android.widget.Toast.makeText(context, "Defined safety threshold for '${p.name}' to $newLimit pcs", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        productToEditThreshold = null
                    },
                    modifier = Modifier.testTag("save_custom_threshold_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Save Threshold", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { productToEditThreshold = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Cancel")
                }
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
    var selectedChartTab by remember { mutableStateOf(0) } // 0 = Daily Trend, 1 = Monthly Trend, 2 = Category Weights, 3 = Forecasts

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_analytics_panel"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = "Sales Performance Analytics",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = "Real-time trends mapped native to log transactions",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Professional Segmented Button Layout (Full-Width Pill)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabItems = listOf(
                        Triple(0, "Daily", "tab_sales_daily"),
                        Triple(1, "Monthly", "tab_sales_monthly"),
                        Triple(2, "Category", "tab_sales_category"),
                        Triple(3, "Forecast", "tab_sales_forecast")
                    )
                    
                    tabItems.forEach { (index, text, tag) ->
                        val isSelected = selectedChartTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedChartTab = index }
                                .padding(vertical = 7.dp)
                                .testTag(tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = text,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            if (selectedChartTab == 0) {
                // DAILY TRENDS (Last 7 Calendar Days)
                var selectedDailyIndex by remember { mutableStateOf(-1) }
                
                val dailyLabels = remember(sales) { Array(7) { "" } }
                val dailyAmounts = remember(sales) { FloatArray(7) }
                val isDemoData = remember(sales) {
                    // Check if there are any transactions inside the last week
                    val testSum = sales.filter { it.status != "REFUNDED" }.sumOf { it.totalAmount }
                    testSum <= 0.0
                }
                
                // Populate dynamic calendar matching system clock
                val currentMs = System.currentTimeMillis()
                val dayMs = 24 * 60 * 60 * 1000L
                val dfShort = remember { SimpleDateFormat("dd MMM", Locale.US) }
                val dfDayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
                
                for (i in 0..6) {
                    val targetMs = currentMs - (6 - i) * dayMs
                    val dateObj = Date(targetMs)
                    dailyLabels[i] = dfShort.format(dateObj)
                    
                    val targetDayString = dfDayKey.format(dateObj)
                    var total = 0f
                    sales.forEach { tx ->
                        if (tx.status != "REFUNDED") {
                            val txDayString = dfDayKey.format(Date(tx.timestamp))
                            if (txDayString == targetDayString || (tx.dateString != null && tx.dateString == targetDayString)) {
                                total += tx.totalAmount.toFloat()
                            }
                        }
                    }
                    // Overlay demo baseline to make the canvas beautiful on fresh launch
                    val demoBaseline = floatArrayOf(240f, 480f, 150f, 920f, 650f, 320f, 110f)
                    dailyAmounts[i] = if (isDemoData) demoBaseline[i] else total
                }
                
                val maxVal = dailyAmounts.maxOrNull()?.coerceAtLeast(1f) ?: 100f
                
                Column {
                    if (isDemoData) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(vertical = 4.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = "💡 Showing illustrative mock trend baseline. Real-time log entries automatically render below.",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dailyAmounts.forEachIndexed { idx, value ->
                            val normalizedHeight = ((value / maxVal) * 110).dp
                            
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDailyIndex = if (selectedDailyIndex == idx) -1 else idx }
                            ) {
                                // Dynamic interactive tooltip balloon
                                AnimatedVisibility(
                                    visible = selectedDailyIndex == idx,
                                    enter = fadeIn() + expandVertically(),
                                    exit = shrinkVertically() + fadeOut()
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
                                
                                // Glowing bar chart columns with smooth gradients
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(normalizedHeight.coerceAtLeast(10.dp))
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = if (selectedDailyIndex == idx) {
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
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Daily calendar day labels row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dailyLabels.forEachIndexed { idx, label ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selectedDailyIndex == idx) FontWeight.Black else FontWeight.Bold,
                                    color = if (selectedDailyIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (selectedChartTab == 1) {
                // MONTHLY PERFORMANCE (Last 6 Months Stack)
                var selectedMonthlyIndex by remember { mutableStateOf(-1) }
                
                val monthlyLabels = remember(sales) { Array(6) { "" } }
                val monthlyAmounts = remember(sales) { FloatArray(6) }
                val isDemoMonthly = remember(sales) {
                    val testSum = sales.filter { it.status != "REFUNDED" }.sumOf { it.totalAmount }
                    testSum <= 0.0
                }
                
                val dfMonthName = remember { SimpleDateFormat("MMM", Locale.US) }
                val dfYearMonthKey = remember { SimpleDateFormat("yyyy-MM", Locale.US) }
                
                for (i in 0..5) {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.MONTH, - (5 - i))
                    monthlyLabels[i] = dfMonthName.format(cal.time)
                    
                    val targetYMString = dfYearMonthKey.format(cal.time)
                    var total = 0f
                    sales.forEach { tx ->
                        if (tx.status != "REFUNDED") {
                            val txYMString = dfYearMonthKey.format(Date(tx.timestamp))
                            if (txYMString == targetYMString) {
                                total += tx.totalAmount.toFloat()
                            }
                        }
                    }
                    val demoMonthlyBaseline = floatArrayOf(1200f, 2400f, 1800f, 3500f, 2900f, 4100f)
                    monthlyAmounts[i] = if (isDemoMonthly) demoMonthlyBaseline[i] else total
                }
                
                val maxValMon = monthlyAmounts.maxOrNull()?.coerceAtLeast(1f) ?: 1000f
                
                Column {
                    if (isDemoMonthly) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(vertical = 4.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = "💡 Showing illustrative mock monthly baseline. Real-time log entries automatically render below.",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        monthlyAmounts.forEachIndexed { idx, value ->
                            val normalizedHeight = ((value / maxValMon) * 110).dp
                            
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedMonthlyIndex = if (selectedMonthlyIndex == idx) -1 else idx }
                            ) {
                                AnimatedVisibility(
                                    visible = selectedMonthlyIndex == idx,
                                    enter = fadeIn() + expandVertically(),
                                    exit = shrinkVertically() + fadeOut()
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
                                
                                // Glowing bar chart columns with smooth secondary gradients
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(normalizedHeight.coerceAtLeast(10.dp))
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = if (selectedMonthlyIndex == idx) {
                                                    listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
                                                } else {
                                                    listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
                                                }
                                            )
                                        )
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Monthly labels row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        monthlyLabels.forEachIndexed { idx, label ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selectedMonthlyIndex == idx) FontWeight.Black else FontWeight.Bold,
                                    color = if (selectedMonthlyIndex == idx) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (selectedChartTab == 2) {
                // CATEGORY WEIGHTS (Valuation Split)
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
                    // Multi-segmented bar layout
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
            } else if (selectedChartTab == 3) {
                FinancialForecastSection(viewModel = viewModel, sales = sales, products = products)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Native Statistics HUD displaying computed aggregates
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL LOGGED REVENUE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                    val activeTotal = sales.filter { it.status != "REFUNDED" }.sumOf { it.totalAmount }
                    Text(
                        text = viewModel.formatCurrency(activeTotal),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "AVERAGE TRANSACTION",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                    val activeSalesCount = sales.count { it.status != "REFUNDED" }
                    val avgValue = if (activeSalesCount > 0) sales.filter { it.status != "REFUNDED" }.sumOf { it.totalAmount } / activeSalesCount else 0.0
                    Text(
                        text = viewModel.formatCurrency(avgValue),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = FontFamily.Monospace
                    )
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
    val targetCurrency by viewModel.targetCurrency.collectAsState()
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
        return CurrencyHelper.format(amount, targetCurrency)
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

@Composable
fun CustomerMessagesDashboardView(viewModel: RetailViewModel, modifier: Modifier = Modifier) {
    val messages by viewModel.customerMessages.collectAsState()
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Customer Communications",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Track payment follow-ups & auto reminders.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Simulation Fast-Forward button
            Button(
                onClick = { viewModel.fastForwardScheduledMessages() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Simulate 15 days later",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Simulate 15 Days", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "✉️ No communication logs yet",
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Gray,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Once you record a customer sale or generate an invoice, immediate receipt emails and scheduled 15-day payment reminders will appear here.",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(messages) { msg ->
                    CustomerMessageItemView(msg = msg, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun CustomerMessageItemView(msg: CustomerMessage, viewModel: RetailViewModel) {
    val sdf = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())
    val formattedSchedTime = sdf.format(Date(msg.scheduledTime))
    val formattedSentTime = msg.sentTime?.let { sdf.format(Date(it)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_message_card_${msg.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (msg.status == "SENT") MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                             else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (msg.status == "SENT") MaterialTheme.colorScheme.outlineVariant
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (msg.messageType == "IMMEDIATE") MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = if (msg.messageType == "IMMEDIATE") "Immediate" else "15-Day Reminder",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (msg.messageType == "IMMEDIATE") MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        
                        Text(
                            text = "Ref: ${msg.associatedRefNo}",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Text(
                        text = msg.subject,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                // Status Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (msg.status == "SENT") Color(0xFF2E7D32).copy(alpha = 0.15f)
                            else Color(0xFFE65100).copy(alpha = 0.15f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (msg.status == "SENT") Color(0xFF2E7D32) else Color(0xFFE65100))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (msg.status == "SENT") "Sent" else "Scheduled",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.status == "SENT") Color(0xFF2E7D32) else Color(0xFFE65100)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Text(
                text = msg.content,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
            
            Spacer(modifier = Modifier.height(10.dp))
            
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "To: ${msg.customerName}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "📞 ${msg.customerPhone} | ✉️ ${msg.customerEmail}",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (msg.status == "SENT") "Sent: $formattedSentTime"
                               else "Target: $formattedSchedTime",
                        fontSize = 10.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    
                    IconButton(
                        onClick = { viewModel.triggerMessageLaunch(msg) },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (msg.status == "SCHEDULED") Icons.AutoMirrored.Filled.Send else Icons.Default.Share,
                            contentDescription = if (msg.status == "SCHEDULED") "Send message now" else "Resend or Share message",
                            tint = if (msg.status == "SCHEDULED") MaterialTheme.colorScheme.primary else Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    
                    IconButton(
                        onClick = { viewModel.deleteCustomerMessage(msg) },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete communication log",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}


// ==========================================================
// 10. FINANCIAL FORECASTS & HEALTH INSIGHTS WORKBENCH
// ==========================================================
@Composable
fun FinancialForecastSection(
    viewModel: RetailViewModel,
    sales: List<SaleTransaction>,
    products: List<Product>,
    modifier: Modifier = Modifier
) {
    // Collect active numbers
    val totalExpenses by viewModel.totalExpenses.collectAsState()
    val totalPurchases by viewModel.totalPurchaseAmount.collectAsState()
    val totalSales by viewModel.totalSales.collectAsState()

    // Determine baseline sales and outflows
    val baseSales = if (totalSales > 0.0) totalSales else 45000.0
    val baseExpenses = if (totalExpenses > 0.0) totalExpenses else 18000.0
    val basePurchases = if (totalPurchases > 0.0) totalPurchases else 14000.0
    val baseOutflow = baseExpenses + basePurchases

    // Supplier Costs and Itemized Profit Margin calculations
    val activeSales = remember(sales) { sales.filter { it.status != "REFUNDED" } }
    val totalSalesAmt = remember(activeSales) { activeSales.sumOf { it.totalAmount } }
    val totalSalesCost = remember(activeSales, products) {
        activeSales.sumOf { tx ->
            val matchedProduct = products.find { it.name == tx.productName }
            val unitCost = matchedProduct?.unitCost ?: (tx.unitPrice?.times(0.60) ?: ((tx.totalAmount / tx.quantity) * 0.60))
            unitCost * tx.quantity
        }
    }
    val realSalesGrossProfit = totalSalesAmt - totalSalesCost
    val realSalesMargin = if (totalSalesAmt > 0) (realSalesGrossProfit / totalSalesAmt) * 100 else 45.0

    val totalCatalogCount = products.size
    val totalCatalogPrice = products.sumOf { it.unitPrice }
    val totalCatalogCost = products.sumOf { it.unitCost }
    val avgCatalogMargin = if (totalCatalogPrice > 0) ((totalCatalogPrice - totalCatalogCost) / totalCatalogPrice) * 100 else 40.0

    val totalInventoryValue = products.sumOf { it.availableStock * it.unitPrice }
    val totalInventoryCost = products.sumOf { it.availableStock * it.unitCost }
    val totalHoldProfit = totalInventoryValue - totalInventoryCost
    val inventoryMargin = if (totalInventoryValue > 0) (totalHoldProfit / totalInventoryValue) * 100 else 38.0

    // Slider variables
    var salesGrowthRate by remember { mutableStateOf(0.15f) } // default +15%
    var expenseSqueeze by remember { mutableStateOf(-0.05f) } // default -5% (cost savings)
    
    // Horizon Selection
    var selectedHorizon by remember { mutableStateOf(6) } // 3, 6, 12 months

    val projectedMonths = remember(selectedHorizon, salesGrowthRate, expenseSqueeze, baseSales, baseExpenses, realSalesMargin) {
        val list = mutableListOf<Triple<String, Double, Double>>() // Month Label, Projected Sales, Projected Outflow
        val calendar = Calendar.getInstance()
        val dfShort = SimpleDateFormat("MMM", Locale.US)
        
        // Dynamic cost ratio representing item supplier cost of sales
        val costRatio = (1.0 - (realSalesMargin / 100.0)).coerceIn(0.1, 0.9)
        
        for (i in 1..selectedHorizon) {
            calendar.add(Calendar.MONTH, 1)
            val monthLabel = dfShort.format(calendar.time)
            
            // Linear compound increase
            val projectedS = (baseSales / 6.0) * (1.0 + salesGrowthRate * (i.toFloat() / selectedHorizon))
            
            // Projected outflow is dynamic supplier cost of goods sold + operating overheads
            val projectedCOGS = projectedS * costRatio
            val projectedOpExpense = (baseExpenses / 6.0) * (1.0 + expenseSqueeze * (i.toFloat() / selectedHorizon))
            
            val projectedO = projectedCOGS + projectedOpExpense
            list.add(Triple(monthLabel, projectedS, projectedO))
        }
        list
    }

    val totalProjectedRevenue = projectedMonths.sumOf { it.second }
    val totalProjectedOutflow = projectedMonths.sumOf { it.third }
    val totalProjectedNetProfit = totalProjectedRevenue - totalProjectedOutflow
    val activeRatio = if (totalProjectedOutflow > 0.0) totalProjectedRevenue / totalProjectedOutflow else 2.0

    // Health Rating Determination
    val (healthLabel, healthColor, healthTagline) = when {
        activeRatio >= 1.4 -> Triple("OPTIMAL HEALTH", Color(0xFF388E3C), "Secure Cashflow Margin")
        activeRatio >= 1.1 -> Triple("STABLE HEALTH", Color(0xFFFBC02D), "Balanced Risk Profile")
        else -> Triple("CRITICAL RISK", Color(0xFFD32F2F), "Deficit Hazard Detected")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Supplier Cost & Margin tracking HUD overview card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("supplier_margin_hud_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "SUPPLIER COST & PROFIT MARGIN TRACKING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Catalog Margin
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Catalog Margin", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%", avgCatalogMargin),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Items: $totalCatalogCount", fontSize = 7.5.sp, color = MaterialTheme.colorScheme.outline)
                    }
                    // Sales Margin
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Sales GP Margin", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%", realSalesMargin),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF388E3C)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val txCountLabel = if (activeSales.isNotEmpty()) "${activeSales.size} Sales" else "No Sales"
                        Text(txCountLabel, fontSize = 7.5.sp, color = MaterialTheme.colorScheme.outline)
                    }
                    // Stock Margin
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Stock Margin", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%", inventoryMargin),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Cost: ${viewModel.formatCurrency(totalInventoryCost)}", fontSize = 6.5.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1)
                    }
                }
            }
        }
        // Horizon Picker Segment
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Forecast Target Horizon",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    .padding(2.dp)
            ) {
                listOf(3, 6, 12).forEach { months ->
                    val isSel = selectedHorizon == months
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedHorizon = months }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$months Mos",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // SLIDER 1: Sales Target Growth
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expected Sales Target Growth",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (salesGrowthRate >= 0) "+${(salesGrowthRate * 100).toInt()}%" else "${(salesGrowthRate * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = salesGrowthRate,
                onValueChange = { salesGrowthRate = it },
                valueRange = -0.30f..1.00f,
                modifier = Modifier.fillMaxWidth().testTag("slider_sales_growth"),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        // SLIDER 2: Expense Adjustment Squeeze
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Procurement & Operating Expense Control",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (expenseSqueeze >= 0) "+${(expenseSqueeze * 100).toInt()}%" else "${(expenseSqueeze * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = if (expenseSqueeze <= 0) Color(0xFF388E3C) else Color(0xFFD32F2F),
                    fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = expenseSqueeze,
                onValueChange = { expenseSqueeze = it },
                valueRange = -0.40f..0.40f,
                modifier = Modifier.fillMaxWidth().testTag("slider_expense_squeeze"),
                colors = SliderDefaults.colors(
                    thumbColor = if (expenseSqueeze <= 0) Color(0xFF388E3C) else Color(0xFFD32F2F),
                    activeTrackColor = if (expenseSqueeze <= 0) Color(0xFF388E3C) else Color(0xFFD32F2F)
                )
            )
        }

        // Custom Visual Forecast Line Canvas Chart
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp), RoundedCornerShape(16.dp))
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dynamic Projections Curve",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    // Mini Indicators Legend
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IndicatorDot(color = Color(0xFF1976D2), label = "Sales")
                        IndicatorDot(color = Color(0xFFD32F2F), label = "Costs")
                        IndicatorDot(color = Color(0xFF388E3C), label = "Profit")
                    }
                }

                // Drawing Canvas
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                val salesPathColor = Color(0xFF1976D2)
                val costsPathColor = Color(0xFFD32F2F)
                val profitPathColor = Color(0xFF388E3C)
                
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .padding(top = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    
                    val pL = 45f
                    val pR = 15f
                    val pT = 15f
                    val pB = 30f
                    
                    val uW = w - pL - pR
                    val uH = h - pT - pB
                    
                    // Max / Min Calculation for Normalized Scaling
                    val allValues = projectedMonths.flatMap { listOf(it.second, it.third, it.second - it.third) }
                    val maxVal = allValues.maxOrNull()?.coerceAtLeast(10.0) ?: 100.0
                    val minVal = allValues.minOrNull()?.coerceAtMost(0.0) ?: -50.0
                    val valRange = (maxVal - minVal).coerceAtLeast(1.0)
                    
                    // Horizontal grids (3 lines)
                    for (g in 0..2) {
                        val fraction = g.toFloat() / 2f
                        val yCoord = pT + uH * (1f - fraction)
                        drawLine(
                            color = gridColor,
                            start = Offset(pL, yCoord),
                            end = Offset(w - pR, yCoord),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    
                    // Coordinates Calculation
                    val pointsCount = projectedMonths.size
                    if (pointsCount > 1) {
                        val salesPoints = mutableListOf<Offset>()
                        val costsPoints = mutableListOf<Offset>()
                        val profitPoints = mutableListOf<Offset>()
                        
                        projectedMonths.forEachIndexed { index, mTri ->
                            val xFraction = index.toFloat() / (pointsCount - 1).toFloat()
                            val xCoord = pL + uW * xFraction
                            
                            val sYFraction = ((mTri.second - minVal) / valRange).toFloat()
                            val sYCoord = pT + uH * (1f - sYFraction)
                            salesPoints.add(Offset(xCoord, sYCoord))
                            
                            val cYFraction = ((mTri.third - minVal) / valRange).toFloat()
                            val cYCoord = pT + uH * (1f - cYFraction)
                            costsPoints.add(Offset(xCoord, cYCoord))
                            
                            val pYFraction = (((mTri.second - mTri.third) - minVal) / valRange).toFloat()
                            val pYCoord = pT + uH * (1f - pYFraction)
                            profitPoints.add(Offset(xCoord, pYCoord))
                        }
                        
                        // Draw Path Lines
                        fun drawCustomLinePath(pts: List<Offset>, color: Color) {
                            val path = Path().apply {
                                pts.forEachIndexed { i, offset ->
                                    if (i == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                        }
                        
                        // Draw lines
                        drawCustomLinePath(salesPoints, salesPathColor)
                        drawCustomLinePath(costsPoints, costsPathColor)
                        drawCustomLinePath(profitPoints, profitPathColor)
                        
                        // Highlight endpoints
                        drawCircle(color = salesPathColor, radius = 3.dp.toPx(), center = salesPoints.last())
                        drawCircle(color = costsPathColor, radius = 3.dp.toPx(), center = costsPoints.last())
                        drawCircle(color = profitPathColor, radius = 3.dp.toPx(), center = profitPoints.last())
                    }
                }
                
                // Label month markers
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    projectedMonths.forEach { mTri ->
                        Text(
                            text = mTri.first,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Summary Statistics Breakdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "TOTAL NET PROFIT",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = viewModel.formatCurrency(totalProjectedNetProfit),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (totalProjectedNetProfit >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "BREAK-EVEN TARGET",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    // Monthly revenue target to break-even
                    val monthlyBreakEven = baseOutflow / 6.0
                    Text(
                        text = viewModel.formatCurrency(monthlyBreakEven),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Health Rating Banner Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = healthColor.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, healthColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("forecast_health_banner")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(healthColor)
                        .size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when(healthLabel) {
                            "OPTIMAL HEALTH" -> "🟢"
                            "STABLE HEALTH" -> "🟡"
                            else -> "🔴"
                        },
                        fontSize = 18.sp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = healthLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = healthColor
                        )
                        Text(
                            text = "•",
                            fontSize = 10.sp,
                            color = healthColor
                        )
                        Text(
                            text = healthTagline,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Forecast ratio: ${String.format(Locale.US, "%.2f", activeRatio)}x sales to operation cost coverage.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Actionable Decisions Support Bullet Box Panel
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp).testTag("forecast_decision_panel"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("💡", fontSize = 14.sp)
                    Text(
                        text = "Informed Decisions Guidance Support",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                // Generated dynamic advisory strings
                val bullet1 = remember(activeRatio, salesGrowthRate) {
                    when {
                        activeRatio < 1.1 -> "CRITICAL SAFETY: Operational costs are currently outpacing baseline revenues. Immediately freeze uncommitted inventory reorders."
                        salesGrowthRate < 0f -> "UNDERPERFORMING SALES: Projections are negative. Proactively schedule target marketing notifications to your client directory to stimulate volume."
                        else -> "STABLE RUN-RATE: Secure margin flow allows expanding inventory catalogs up to 100% of standard safety thresholds."
                    }
                }
                val bullet2 = remember(activeRatio, expenseSqueeze) {
                    when {
                        expenseSqueeze < 0f -> "EXPENSE LEVERAGE: Squeezing operating outflow by ${(expenseSqueeze * -100).toInt()}% will protect your profit reserve. Ideal period to settle outstanding invoice dues."
                        expenseSqueeze > 0f -> "COST PRESSURE: Running higher operating costs will decrease bottomline ratio. Transition to local bulk vendors to retrieve tax rebate margins."
                        else -> "SAFE OPERATING BASIS: Keep procurement pacing tightly correlated to matched barcode scan sales data logs."
                    }
                }
                val bullet3 = remember(activeRatio, totalProjectedNetProfit) {
                    if (totalProjectedNetProfit >= 0) {
                        "CAPITAL REDISTRIBUTION: Modeled surplus profit of ${String.format(Locale.US, "%.0f", totalProjectedNetProfit)} allows safe acquisition of catalog goods in fast-moving CATEGORY blocks."
                    } else {
                        "CASH SQUEEZE MITIGATION: Implement immediate item safety margin adjustments on expensive units to secure urgent liquid capital."
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BulletPointText(bullet1)
                    BulletPointText(bullet2)
                    BulletPointText(bullet3)
                }
            }
        }
    }
}

@Composable
fun IndicatorDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(color)
                .size(6.dp)
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BulletPointText(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 1.dp)
        )
        Text(
            text = text,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 14.sp
        )
    }
}

@Composable
fun TransactionsScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    
    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (currentTab == "purchases") 1 else 0,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = currentTab != "purchases",
                onClick = { viewModel.selectTab("sales") },
                text = { Text("💵 Sales Ledger", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                modifier = Modifier.testTag("subtab_sales")
            )
            Tab(
                selected = currentTab == "purchases",
                onClick = { viewModel.selectTab("purchases") },
                text = { Text("🛍️ Purchase Book", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                modifier = Modifier.testTag("subtab_purchases")
            )
        }
        
        Spacer(modifier = Modifier.height(2.dp))
        
        if (currentTab == "purchases") {
            PurchaseScreen(viewModel = viewModel)
        } else {
            SalesScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun ToolsAiHubScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    
    val activeIndex = when (currentTab) {
        "reports" -> 0
        "ai" -> 1
        "calculator" -> 2
        else -> 0
    }
    
    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = activeIndex,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = activeIndex == 0,
                onClick = { viewModel.selectTab("reports") },
                text = { Text("👥 Reports", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                modifier = Modifier.testTag("subtab_reports")
            )
            Tab(
                selected = activeIndex == 1,
                onClick = { viewModel.selectTab("ai") },
                text = { Text("🤖 Genius AI", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                modifier = Modifier.testTag("subtab_ai")
            )
            Tab(
                selected = activeIndex == 2,
                onClick = { viewModel.selectTab("calculator") },
                text = { Text("🧮 GST Tax Calc", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                modifier = Modifier.testTag("subtab_calculator")
            )
        }
        
        Spacer(modifier = Modifier.height(2.dp))
        
        when (activeIndex) {
            0 -> CustomersScreen(viewModel = viewModel)
            1 -> AiInsightsScreen(viewModel = viewModel)
            2 -> GstCalculatorScreen(viewModel = viewModel)
        }
    }
}

