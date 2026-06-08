package com.example.ui.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.RetailViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// Form State Row representation
data class PurchaseFormItem(
    val id: String = UUID.randomUUID().toString(),
    var selectedProduct: Product? = null,
    var productName: String = "",
    var selectedCategory: Category? = null,
    var categoryName: String = "",
    var quantity: String = "1",
    var unit: String = "PCS",
    var purchasePrice: String = "0.0",
    var sellingPrice: String = "0.0",
    var hsnCode: String = "",
    var gstRate: Double = 18.0,
    var batchNumber: String = "",
    var expiryDate: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val vendors by viewModel.vendors.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val purchaseOrders by viewModel.purchaseOrders.collectAsState()
    val currentCurrencyUsd by viewModel.isUsd.collectAsState()

    var activeSubTab by remember { mutableStateOf("history") } // "new_entry" or "history" or "orders" or "suppliers"

    // Search and Filter variables
    var searchQuery by remember { mutableStateOf("") }
    var selectedSupplierFilter by remember { mutableStateOf<String>("All") }
    var sortByDateLatest by remember { mutableStateOf(true) }

    // Dialog state controllers
    var activeInvoiceDetails by remember { mutableStateOf<PurchaseInvoice?>(null) }
    var activeOrderDetails by remember { mutableStateOf<PurchaseOrder?>(null) }
    var orderToRegister by remember { mutableStateOf<PurchaseOrder?>(null) }
    var finalInvoiceNo by remember { mutableStateOf("") }
    var finalPaymentStatus by remember { mutableStateOf("PAID") }
    var finalPaymentMethod by remember { mutableStateOf("BANK_TRANSFER") }
    var showSupplierDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    // Form Entry level state variables
    var documentType by remember { mutableStateOf("INVOICE") } // "INVOICE" or "ORDER"
    var billNumber by remember { mutableStateOf("") }
    var selectVendorId by remember { mutableStateOf<Int?>(null) }
    var purchaseDateString by remember { mutableStateOf("") }
    var transportChargesStr by remember { mutableStateOf("0.0") }
    var otherChargesStr by remember { mutableStateOf("0.0") }
    var specialNotes by remember { mutableStateOf("") }
    var paymentStatusStr by remember { mutableStateOf("PAID") }
    var paymentMethodStr by remember { mutableStateOf("BANK_TRANSFER") }

    // Dynamic row state for purchases items
    val purchaseRows = remember { mutableStateListOf<PurchaseFormItem>().apply { add(PurchaseFormItem()) } }

    // Initialize/Auto-generate invoice number
    LaunchedEffect(activeSubTab) {
        if (activeSubTab == "new_entry" && billNumber.isBlank()) {
            val randomNum = (10000..99999).random()
            billNumber = "PUR-${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}-$randomNum"
            purchaseDateString = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }

    Scaffold(
        topBar = {
            Column {
                // Secondary Tab bar for Purchases Sub-modules
                TabRow(
                    selectedTabIndex = when (activeSubTab) {
                        "new_entry" -> 0
                        "history" -> 1
                        "orders" -> 2
                        "suppliers" -> 3
                        else -> 1
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = activeSubTab == "new_entry",
                        onClick = { activeSubTab = "new_entry" },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AddCircle, contentDescription = "New Purchase", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Entry", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        modifier = Modifier.testTag("tab_purchase_entry")
                    )
                    Tab(
                        selected = activeSubTab == "history",
                        onClick = { activeSubTab = "history" },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "History", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bills History", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        modifier = Modifier.testTag("tab_purchase_history")
                    )
                    Tab(
                        selected = activeSubTab == "orders",
                        onClick = { activeSubTab = "orders" },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Purchase Orders", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Orders", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        modifier = Modifier.testTag("tab_purchase_orders")
                    )
                    Tab(
                        selected = activeSubTab == "suppliers",
                        onClick = { activeSubTab = "suppliers" },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Home, contentDescription = "Suppliers", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Suppliers", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        modifier = Modifier.testTag("tab_suppliers")
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeSubTab) {
                "new_entry" -> {
                    // Purchase Form layout (scrollable form)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        // Document type chooser
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = { 
                                    documentType = "INVOICE"
                                    if (billNumber.startsWith("PO-")) {
                                        val randomNum = (10000..99999).random()
                                        billNumber = "PUR-${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}-$randomNum"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (documentType == "INVOICE") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (documentType == "INVOICE") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text("🧾 Purchase Bill", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = { 
                                    documentType = "ORDER"
                                    if (!billNumber.startsWith("PO-")) {
                                        val randomNum = (10000..99999).random()
                                        billNumber = "PO-${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}-$randomNum"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (documentType == "ORDER") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (documentType == "ORDER") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text("📝 Purchase Order", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Text(
                            text = if (documentType == "ORDER") "Create Purchase Order" else "Record Purchase Invoice",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Invoice general details card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(if (documentType == "ORDER") "Order Details" else "Invoice Details", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = billNumber,
                                        onValueChange = { billNumber = it },
                                        label = { Text(if (documentType == "ORDER") "Order No" else "Invoice No") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("purchase_bill_no"),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = purchaseDateString,
                                        onValueChange = { purchaseDateString = it },
                                        label = { Text("Purchase Date (YYYY-MM-DD)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Supplier selection with Dropdown or "➕ Add Supplier" trigger
                                var vendorExpanded by remember { mutableStateOf(false) }
                                val selectedVendor = vendors.find { it.id == selectVendorId }

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = selectedVendor?.let { "${it.companyName} (${it.name})" } ?: "Select Supplier / Vendor",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Supplier Name") },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { showSupplierDialog = true }) {
                                                    Icon(Icons.Default.AddCircle, contentDescription = "Add Supplier", tint = MaterialTheme.colorScheme.primary)
                                                }
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { vendorExpanded = true }
                                            .testTag("supplier_selector_input"),
                                        enabled = true
                                    )

                                    DropdownMenu(
                                        expanded = vendorExpanded,
                                        onDismissRequest = { vendorExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.9f)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("➕ Register New Supplier / Company", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                                            onClick = {
                                                vendorExpanded = false
                                                showSupplierDialog = true
                                            }
                                        )
                                        HorizontalDivider()
                                        if (vendors.isEmpty()) {
                                            DropdownMenuItem(text = { Text("No suppliers registered yet.") }, onClick = {})
                                        } else {
                                            vendors.forEach { v ->
                                                DropdownMenuItem(
                                                    text = { Text("${v.companyName} - ${v.name} (${v.phone})") },
                                                    onClick = {
                                                        selectVendorId = v.id
                                                        vendorExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Purchase Items section
                        Text("Purchase Items", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp))
                        
                        // Dynamic item rows
                        purchaseRows.forEachIndexed { index, rowItem ->
                            key(rowItem.id) {
                                ItemRowCard(
                                    index = index,
                                    rowItem = rowItem,
                                    products = products,
                                    categories = categories,
                                    customCurrencyUsd = currentCurrencyUsd,
                                    viewModel = viewModel,
                                    selectedVendorId = selectVendorId,
                                    onVendorSelected = { vId ->
                                        selectVendorId = vId
                                    },
                                    onRemoveRow = {
                                        focusManager.clearFocus()
                                        coroutineScope.launch {
                                            delay(100)
                                            val idx = purchaseRows.indexOfFirst { it.id == rowItem.id }
                                            if (idx != -1) {
                                                if (purchaseRows.size > 1) {
                                                    purchaseRows.removeAt(idx)
                                                } else {
                                                    Toast.makeText(context, "At least one purchase item is required.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                    onRequestCreateCategory = { showCategoryDialog = true },
                                    onUpdateCalculations = {
                                        // Trigger Composable reactive state recomposition
                                        val idx = purchaseRows.indexOfFirst { it.id == rowItem.id }
                                        if (idx != -1) {
                                            purchaseRows[idx] = rowItem.copy()
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Add new row button
                        OutlinedButton(
                            onClick = { purchaseRows.add(PurchaseFormItem()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("btn_add_purchase_row"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Row")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Purchase Item Row")
                        }

                        // Summary calculation cards
                        val totalCalculatedSubtotal = purchaseRows.sumOf { (it.quantity.toIntOrNull() ?: 0) * (it.purchasePrice.toDoubleOrNull() ?: 0.0) }
                        val totalCalculatedGst = purchaseRows.sumOf {
                            val qty = it.quantity.toIntOrNull() ?: 0
                            val prUnit = it.purchasePrice.toDoubleOrNull() ?: 0.0
                            qty * prUnit * (it.gstRate / 100.0)
                        }
                        val prechargesTotal = totalCalculatedSubtotal + totalCalculatedGst
                        val transportCharges = transportChargesStr.toDoubleOrNull() ?: 0.0
                        val otherCharges = otherChargesStr.toDoubleOrNull() ?: 0.0
                        val grandPayableTotal = prechargesTotal + transportCharges + otherCharges

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Cost Calculations Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(10.dp))

                                CalculationRow(label = "Items Subtotal", value = viewModel.formatCurrency(totalCalculatedSubtotal))
                                CalculationRow(label = "Total GST Tax Amount", value = viewModel.formatCurrency(totalCalculatedGst))
                                CalculationRow(label = "Purchase Total", value = viewModel.formatCurrency(prechargesTotal), isBold = true)
                                
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = transportChargesStr,
                                        onValueChange = { transportChargesStr = it },
                                        label = { Text("Transport/Freight") },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = otherChargesStr,
                                        onValueChange = { otherChargesStr = it },
                                        label = { Text("Other Charges") },
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                CalculationRow(
                                    label = "Final Payable Amount (Grand Total)",
                                    value = viewModel.formatCurrency(grandPayableTotal),
                                    isBold = true,
                                    textSizeSp = 16,
                                    valueColor = MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Payment metadata inputs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Payment Status", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf("PAID", "DUE").forEach { status ->
                                                FilterChip(
                                                    selected = paymentStatusStr == status,
                                                    onClick = { paymentStatusStr = status },
                                                    label = { Text(status, fontSize = 10.sp) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text("Payment Method", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf("CASH", "UPI", "BANK_TRANSFER").forEach { method ->
                                                FilterChip(
                                                    selected = paymentMethodStr == method,
                                                    onClick = { paymentMethodStr = method },
                                                    label = { Text(method.replace("_", " "), fontSize = 9.sp) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = specialNotes,
                                    onValueChange = { specialNotes = it },
                                    label = { Text("Purchase Remarks / Notes") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // SAVE BUTTON
                        Button(
                            onClick = {
                                if (selectVendorId == null) {
                                    Toast.makeText(context, "Please select or create a supplier/vendor.", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                                if (billNumber.isBlank()) {
                                    Toast.makeText(context, "Please supply a valid Purchase/Bill Number.", Toast.LENGTH_LONG).show()
                                    return@Button
                                }

                                val selectedSup = vendors.find { it.id == selectVendorId } ?: return@Button
                                
                                // Parse items array
                                val itemsList = mutableListOf<PurchaseInvoiceItem>()
                                var isFormValid = true

                                for (item in purchaseRows) {
                                    val rowPName = item.productName.trim()
                                    val rowCat = item.categoryName.trim().ifEmpty { "General" }
                                    val qty = item.quantity.toIntOrNull() ?: 1
                                    val unitCost = item.purchasePrice.toDoubleOrNull() ?: 0.0
                                    val unitPrice = item.sellingPrice.toDoubleOrNull() ?: 0.0

                                    if (rowPName.isEmpty()) {
                                        isFormValid = false
                                        break
                                    }

                                    val itemSub = qty * unitCost
                                    val cgst = itemSub * (item.gstRate / 200.0)
                                    val sgst = itemSub * (item.gstRate / 200.0)

                                    itemsList.add(
                                        PurchaseInvoiceItem(
                                            productName = rowPName,
                                            category = rowCat,
                                            brand = item.selectedProduct?.brand ?: "Generic",
                                            batchNumber = item.batchNumber.ifEmpty { "BATCH-${(100..999).random()}" },
                                            hsnCode = item.hsnCode.ifEmpty { "8544" },
                                            quantity = qty,
                                            unit = item.unit,
                                            purchasePrice = unitCost,
                                            sellingPrice = unitPrice,
                                            mrp = unitPrice * 1.15,
                                            discount = 0.0,
                                            taxPercentage = item.gstRate,
                                            cgstAmount = cgst,
                                            sgstAmount = sgst,
                                            igstAmount = 0.0,
                                            totalAmount = itemSub + (cgst * 2)
                                        )
                                    )
                                }

                                if (!isFormValid || itemsList.isEmpty()) {
                                    Toast.makeText(context, "Please enter correct names and prices for all rows.", Toast.LENGTH_LONG).show()
                                    return@Button
                                }

                                // Create JSON items array
                                val jsonArray = JSONArray()
                                itemsList.forEach { i ->
                                    val obj = JSONObject()
                                    obj.put("productName", i.productName)
                                    obj.put("category", i.category)
                                    obj.put("brand", i.brand)
                                    obj.put("batchNumber", i.batchNumber)
                                    obj.put("hsnCode", i.hsnCode)
                                    obj.put("quantity", i.quantity)
                                    obj.put("unit", i.unit)
                                    obj.put("purchasePrice", i.purchasePrice)
                                    obj.put("sellingPrice", i.sellingPrice)
                                    obj.put("taxPercentage", i.taxPercentage)
                                    obj.put("cgstAmount", i.cgstAmount)
                                    obj.put("sgstAmount", i.sgstAmount)
                                    obj.put("totalAmount", i.totalAmount)
                                    jsonArray.put(obj)
                                }

                                val cbCgstSum = itemsList.sumOf { it.cgstAmount }
                                val cbSgstSum = itemsList.sumOf { it.sgstAmount }

                                if (documentType == "ORDER") {
                                    val po = PurchaseOrder(
                                        orderNo = billNumber,
                                        orderDate = purchaseDateString,
                                        vendorName = selectedSup.name,
                                        companyName = selectedSup.companyName,
                                        phone = selectedSup.phone,
                                        email = selectedSup.email,
                                        address = selectedSup.address,
                                        gstin = selectedSup.gstin,
                                        pan = selectedSup.pan,
                                        state = selectedSup.state,
                                        totalAmount = grandPayableTotal,
                                        discountSum = 0.0,
                                        cgstSum = cbCgstSum,
                                        sgstSum = cbSgstSum,
                                        igstSum = 0.0,
                                        orderStatus = "PENDING",
                                        dueAmount = grandPayableTotal,
                                        transportCharges = transportCharges,
                                        otherCharges = otherCharges,
                                        notes = specialNotes,
                                        itemsJson = jsonArray.toString()
                                    )
                                    viewModel.recordPurchaseOrder(po)
                                    Toast.makeText(context, "Purchase Order Created Successfully!", Toast.LENGTH_LONG).show()
                                    activeOrderDetails = po

                                    // Clear Entry Form states cleanly
                                    billNumber = ""
                                    selectVendorId = null
                                    transportChargesStr = "0.0"
                                    otherChargesStr = "0.0"
                                    specialNotes = ""
                                    purchaseRows.clear()
                                    purchaseRows.add(PurchaseFormItem())
                                    activeSubTab = "orders" // Redirect to orders history index
                                } else {
                                    val invoice = PurchaseInvoice(
                                        purchaseNo = billNumber,
                                        purchaseDate = purchaseDateString,
                                        vendorName = selectedSup.name,
                                        companyName = selectedSup.companyName,
                                        phone = selectedSup.phone,
                                        email = selectedSup.email,
                                        address = selectedSup.address,
                                        gstin = selectedSup.gstin,
                                        pan = selectedSup.pan,
                                        state = selectedSup.state,
                                        totalAmount = grandPayableTotal,
                                        discountSum = 0.0,
                                        cgstSum = cbCgstSum,
                                        sgstSum = cbSgstSum,
                                        igstSum = 0.0,
                                        paymentStatus = paymentStatusStr,
                                        paymentMethod = paymentMethodStr,
                                        dueAmount = if (paymentStatusStr == "DUE") grandPayableTotal else 0.0,
                                        transportCharges = transportCharges,
                                        otherCharges = otherCharges,
                                        notes = specialNotes,
                                        itemsJson = jsonArray.toString()
                                    )

                                    // Record Purchase Invoice & Synchronise Stocks beautifully!
                                    viewModel.recordPurchaseInvoice(invoice, itemsList)
                                    Toast.makeText(context, "Purchase Recorded Successfully, Inventory Replenished!", Toast.LENGTH_LONG).show()

                                    // Open Details modal instantly for Invoice Generation review
                                    activeInvoiceDetails = invoice

                                    // Clear Entry Form states cleanly
                                    billNumber = ""
                                    selectVendorId = null
                                    transportChargesStr = "0.0"
                                    otherChargesStr = "0.0"
                                    specialNotes = ""
                                    purchaseRows.clear()
                                    purchaseRows.add(PurchaseFormItem())
                                    activeSubTab = "history" // Redirect to history index
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_save_purchase"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (documentType == "ORDER") "📝 CREATE PURCHASE ORDER" else "💾 SECURELY RECORD & REPLENISH STOCK", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }

                "history" -> {
                    // History Screen with analytics and purchase record cards
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Analytics cards at top
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KPIAnalyticsCard(
                                title = "Total Outlays",
                                value = viewModel.formatCurrency(purchases.sumOf { it.totalAmount }),
                                emoji = "👛",
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1.1f)
                            )

                            KPIAnalyticsCard(
                                title = "Total Bills",
                                value = "${purchases.size} Invoices",
                                emoji = "🧾",
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val duePurchasesCount = purchases.count { it.paymentStatus == "DUE" }
                            val totalDueSum = purchases.filter { it.paymentStatus == "DUE" }.sumOf { it.totalAmount }
                            KPIAnalyticsCard(
                                title = "Procurement Due",
                                value = viewModel.formatCurrency(totalDueSum),
                                emoji = "⚠️",
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                modifier = Modifier.weight(1f)
                            )

                            KPIAnalyticsCard(
                                title = "Unions / Vendors",
                                value = "${vendors.size} Suppliers",
                                emoji = "🤝",
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Search and Filters Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search by Bill No or Supplier Name...", fontSize = 12.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_purchases_input"),
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") }
                            )

                            // Export CSV/Excel Trigger Button
                            IconButton(
                                onClick = {
                                    val csvContent = buildString {
                                        append("Bill No,Date,Supplier,Amount,Status,Method,Transport,Other,Remarks\n")
                                        purchases.forEach { p ->
                                            append("\"${p.purchaseNo}\",\"${p.purchaseDate}\",\"${p.companyName}\",${p.totalAmount},\"${p.paymentStatus}\",\"${p.paymentMethod}\",${p.transportCharges},${p.otherCharges},\"${p.notes.replace("\"", "\"\"")}\"\n")
                                        }
                                    }
                                    try {
                                        val documentsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                                        val file = File(documentsDir, "Purchases_Export_${System.currentTimeMillis()}.csv")
                                        com.example.util.StringEncodingHelper.writeTextUtf8(file, csvContent, includeBom = true)
                                        Toast.makeText(context, "Excel/CSV exported: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                    .size(48.dp)
                                    .testTag("btn_export_purchases")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export icon", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // Supplier-wise tracking filter chips row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedSupplierFilter == "All",
                                onClick = { selectedSupplierFilter = "All" },
                                label = { Text("All Suppliers") }
                            )
                            vendors.forEach { v ->
                                FilterChip(
                                    selected = selectedSupplierFilter == v.companyName,
                                    onClick = { selectedSupplierFilter = v.companyName },
                                    label = { Text(v.companyName) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Filter list
                        val filteredPurchases = remember(purchases, searchQuery, selectedSupplierFilter) {
                            purchases.filter { p ->
                                val matchSearch = p.purchaseNo.contains(searchQuery, ignoreCase = true) ||
                                        p.companyName.contains(searchQuery, ignoreCase = true) ||
                                        p.vendorName.contains(searchQuery, ignoreCase = true)
                                val matchSupplier = selectedSupplierFilter == "All" || p.companyName == selectedSupplierFilter
                                matchSearch && matchSupplier
                            }
                        }

                        if (filteredPurchases.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Info, contentDescription = "No Purchases", modifier = Modifier.size(44.dp), tint = Color.LightGray)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("No purchase bills match your criteria.", color = Color.Gray, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(onClick = { activeSubTab = "new_entry" }) {
                                        Text("🛒 Record First Purchase")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredPurchases) { bill ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activeInvoiceDetails = bill },
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(bill.purchaseNo, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    val statusBg = when (bill.paymentStatus.uppercase(Locale.ROOT)) {
                                                        "PAID" -> Color(0xFFE8F5E9)
                                                        "DRAFT", "PENDING" -> Color(0xFFFFF3E0)
                                                        else -> Color(0xFFFFEBEE)
                                                    }
                                                    val statusFg = when (bill.paymentStatus.uppercase(Locale.ROOT)) {
                                                        "PAID" -> Color(0xFF2E7D32)
                                                        "DRAFT", "PENDING" -> Color(0xFFE65100)
                                                        else -> Color(0xFFC62828)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .background(statusBg, RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = bill.paymentStatus,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusFg
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(bill.companyName, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                                Text("Date: ${bill.purchaseDate} | Method: ${bill.paymentMethod}", fontSize = 11.sp, color = Color.Gray)
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(viewModel.formatCurrency(bill.totalAmount), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View Invoice Indicator", tint = Color.LightGray)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "orders" -> {
                    // Purchase Orders listing tab with analytics and conversion wizard triggers
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Analytics cards at top
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KPIAnalyticsCard(
                                title = "Total PO Value",
                                value = viewModel.formatCurrency(purchaseOrders.sumOf { it.totalAmount }),
                                emoji = "📝",
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1.1f)
                            )

                            KPIAnalyticsCard(
                                title = "Pending Orders",
                                value = "${purchaseOrders.count { it.orderStatus == "PENDING" }} Pending",
                                emoji = "⏳",
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        // Search and Filters Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search by Order No or Supplier Name...", fontSize = 12.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_orders_input"),
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon") }
                            )

                            // Export CSV/Excel Trigger Button
                            IconButton(
                                onClick = {
                                    val csvContent = buildString {
                                        append("Order No,Date,Supplier,Amount,Status,Transport,Other,Remarks\n")
                                        purchaseOrders.forEach { po ->
                                            append("\"${po.orderNo}\",\"${po.orderDate}\",\"${po.companyName}\",${po.totalAmount},\"${po.orderStatus}\",${po.transportCharges},${po.otherCharges},\"${po.notes.replace("\"", "\"\"")}\"\n")
                                        }
                                    }
                                    try {
                                        val documentsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                                        val file = File(documentsDir, "PurchaseOrders_Export_${System.currentTimeMillis()}.csv")
                                        com.example.util.StringEncodingHelper.writeTextUtf8(file, csvContent, includeBom = true)
                                        Toast.makeText(context, "Excel/CSV exported: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                    .size(48.dp)
                                    .testTag("btn_export_orders")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export icon", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // Supplier-wise tracking filter chips row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedSupplierFilter == "All",
                                onClick = { selectedSupplierFilter = "All" },
                                label = { Text("All Suppliers") }
                            )
                            vendors.forEach { v ->
                                FilterChip(
                                    selected = selectedSupplierFilter == v.companyName,
                                    onClick = { selectedSupplierFilter = v.companyName },
                                    label = { Text(v.companyName) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Filter list
                        val filteredOrders = remember(purchaseOrders, searchQuery, selectedSupplierFilter) {
                            purchaseOrders.filter { po ->
                                val matchSearch = po.orderNo.contains(searchQuery, ignoreCase = true) ||
                                        po.companyName.contains(searchQuery, ignoreCase = true) ||
                                        po.vendorName.contains(searchQuery, ignoreCase = true)
                                val matchSupplier = selectedSupplierFilter == "All" || po.companyName == selectedSupplierFilter
                                matchSearch && matchSupplier
                            }
                        }

                        if (filteredOrders.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "No Orders", modifier = Modifier.size(44.dp), tint = Color.LightGray)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("No purchase orders match your criteria.", color = Color.Gray, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(onClick = { 
                                        documentType = "ORDER"
                                        val randomNum = (10000..99999).random()
                                        billNumber = "PO-${SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())}-$randomNum"
                                        activeSubTab = "new_entry"
                                    }) {
                                        Text("📝 Create First Purchase Order")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredOrders) { po ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activeOrderDetails = po },
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(po.orderNo, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    val statusBg = if (po.orderStatus == "PENDING") Color(0xFFFFF3E0) else Color(0xFFE8F5E9)
                                                    val statusFg = if (po.orderStatus == "PENDING") Color(0xFFE65100) else Color(0xFF2E7D32)
                                                    Box(
                                                        modifier = Modifier
                                                            .background(statusBg, RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = po.orderStatus,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusFg
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(po.companyName, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                                Text("Date: ${po.orderDate}", fontSize = 11.sp, color = Color.Gray)
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(viewModel.formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                if (po.orderStatus == "PENDING") {
                                                    Button(
                                                        onClick = {
                                                            finalInvoiceNo = "INV-${po.orderNo.replace("PO-", "")}"
                                                            orderToRegister = po
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text("Recieve Bill", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                } else {
                                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View Order Indicator", tint = Color.LightGray)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "suppliers" -> {
                    // Suppliers List and quick insert
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Button(
                            onClick = { showSupplierDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .testTag("btn_create_supplier_tab"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Register Supplier")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Supplier Profile")
                        }

                        if (vendors.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No registered suppliers. Register a company above.", color = Color.Gray, fontSize = 14.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(vendors) { supp ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(supp.companyName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                                
                                                IconButton(
                                                    onClick = { viewModel.deleteVendor(supp) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Supplier", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Contact Person: ${supp.name}", fontSize = 12.sp)
                                            Text("Phone: ${supp.phone} | Email: ${supp.email}", fontSize = 12.sp)
                                            if (supp.gstin.isNotEmpty()) {
                                                Text("GST Number (GSTIN): ${supp.gstin}", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.Gray)
                                            }
                                            Text("Address: ${supp.address}, ${supp.state}", fontSize = 11.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    // -------------------------------------------------------------
    // GENERATED PURCHASE INVOICE DETAIL VIEW SHEET / DIALOG
    // -------------------------------------------------------------
    activeInvoiceDetails?.let { invoice ->
        val itemsListToDisplay = remember(invoice.itemsJson) {
            val list = mutableListOf<PurchaseInvoiceItem>()
            try {
                val jsonArr = JSONArray(invoice.itemsJson)
                for (i in 0 until jsonArr.length()) {
                    val item = jsonArr.getJSONObject(i)
                    list.add(
                        PurchaseInvoiceItem(
                            productName = item.optString("productName", ""),
                            category = item.optString("category", ""),
                            brand = item.optString("brand", ""),
                            batchNumber = item.optString("batchNumber", ""),
                            hsnCode = item.optString("hsnCode", ""),
                            quantity = item.optInt("quantity", 0),
                            unit = item.optString("unit", "PCS"),
                            purchasePrice = item.optDouble("purchasePrice", 0.0),
                            sellingPrice = item.optDouble("sellingPrice", 0.0),
                            mrp = item.optDouble("mrp", 0.0),
                            discount = item.optDouble("discount", 0.0),
                            taxPercentage = item.optDouble("taxPercentage", 18.0),
                            cgstAmount = item.optDouble("cgstAmount", 0.0),
                            sgstAmount = item.optDouble("sgstAmount", 0.0),
                            igstAmount = item.optDouble("igstAmount", 0.0),
                            totalAmount = item.optDouble("totalAmount", 0.0)
                        )
                    )
                }
            } catch (e: Exception) {
                // Empty
            }
            list
        }

        Dialog(
            onDismissRequest = { activeInvoiceDetails = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Generated Purchase Invoice", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { activeInvoiceDetails = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Sheet")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Invoiced Layout Representation (Printable visual structure)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray)
                            .testTag("visual_invoice_card"),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Header Company profile
                            Text(viewModel.companyName.value.uppercase(Locale.ROOT), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                            Text(viewModel.companyAddress.value, fontSize = 11.sp, color = Color.DarkGray)
                            Text("GSTIN: ${viewModel.companyGstin.value} | Contact: ${viewModel.companyPhone.value}", fontSize = 11.sp, color = Color.DarkGray)

                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.LightGray)
                                    .height(1.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            // Bill to metadata details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1.1f)) {
                                    Text("SUPPLIER / VENDOR DETAILS:", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Text(invoice.companyName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                                    Text(invoice.vendorName, fontSize = 12.sp, color = Color.DarkGray)
                                    Text("Phone: ${invoice.phone}", fontSize = 12.sp, color = Color.DarkGray)
                                    Text("GSTIN: ${invoice.gstin}", fontSize = 12.sp, color = Color.DarkGray, fontFamily = FontFamily.Monospace)
                                    Text("Address: ${invoice.address}", fontSize = 11.sp, color = Color.DarkGray)
                                }

                                Column(modifier = Modifier.weight(0.9f), horizontalAlignment = Alignment.End) {
                                    Text("INVOICE METADATA:", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Text("Invoice No: ${invoice.purchaseNo}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Bill Date: ${invoice.purchaseDate}", fontSize = 12.sp, color = Color.Black)
                                    Text("Status: ${invoice.paymentStatus}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (invoice.paymentStatus == "PAID") Color(0xFF2E7D32) else Color(0xFFC62828))
                                    Text("Method: ${invoice.paymentMethod}", fontSize = 12.sp, color = Color.DarkGray)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Grid items purchased header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFEEEEEE))
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            ) {
                                Text("Product Item", modifier = Modifier.weight(1.3f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black)
                                Text("HSN", modifier = Modifier.weight(0.7f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black)
                                Text("Qty", modifier = Modifier.weight(0.5f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text("Price", modifier = Modifier.weight(0.8f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text("GST %", modifier = Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, textAlign = TextAlign.End)
                                Text("Total", modifier = Modifier.weight(1.1f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, textAlign = TextAlign.End)
                            }

                            // Loop products list
                            itemsListToDisplay.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp, horizontal = 4.dp)
                                ) {
                                    Text(item.productName, modifier = Modifier.weight(1.3f), fontSize = 11.sp, color = Color.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.hsnCode, modifier = Modifier.weight(0.7f), fontSize = 11.sp, color = Color.Black, fontFamily = FontFamily.Monospace)
                                    Text(item.quantity.toString(), modifier = Modifier.weight(0.5f), fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.End)
                                    Text(viewModel.formatCurrency(item.purchasePrice), modifier = Modifier.weight(0.8f), fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.End)
                                    Text("${item.taxPercentage.toInt()}%", modifier = Modifier.weight(0.6f), fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.End)
                                    Text(viewModel.formatCurrency(item.totalAmount), modifier = Modifier.weight(1.1f), fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.End)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.LightGray)
                                    .height(1.dp)
                                    .padding(vertical = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Totals summary panel
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End
                            ) {
                                val originalItemsTotalCostStr = viewModel.formatCurrency(invoice.totalAmount - invoice.transportCharges - invoice.otherCharges - invoice.cgstSum - invoice.sgstSum)
                                Text("Subtotal Cost: $originalItemsTotalCostStr", fontSize = 11.sp, color = Color.DarkGray)
                                Text("CGST: ${viewModel.formatCurrency(invoice.cgstSum)}", fontSize = 11.sp, color = Color.DarkGray)
                                Text("SGST: ${viewModel.formatCurrency(invoice.sgstSum)}", fontSize = 11.sp, color = Color.DarkGray)
                                if (invoice.transportCharges > 0) {
                                    Text("Freight/Logistics: ${viewModel.formatCurrency(invoice.transportCharges)}", fontSize = 11.sp, color = Color.DarkGray)
                                }
                                if (invoice.otherCharges > 0) {
                                    Text("Other Charges: ${viewModel.formatCurrency(invoice.otherCharges)}", fontSize = 11.sp, color = Color.DarkGray)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row {
                                    Text("Final Amount Payable: ", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(invoice.totalAmount), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                                }
                            }

                            if (invoice.notes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text("REMARKS/NOTES: ${invoice.notes}", fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Color.DarkGray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Print & PDF Download option buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                Toast.makeText(context, "🖨️ Job dispatched to System PrintManager!", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_print_invoice"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Print")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print Invoice")
                        }

                        Button(
                            onClick = {
                                // PDF generation logic using standard Android PdfDocument!
                                try {
                                    val pdfDoc = PdfDocument()
                                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size pixels
                                    val page = pdfDoc.startPage(pageInfo)
                                    val canvas: Canvas = page.canvas
                                    val paint = Paint()

                                    paint.textSize = 16f
                                    paint.isFakeBoldText = true
                                    canvas.drawText(viewModel.companyName.value.uppercase(Locale.ROOT), 40f, 60f, paint)

                                    paint.isFakeBoldText = false
                                    paint.textSize = 10f
                                    canvas.drawText(viewModel.companyAddress.value, 40f, 80f, paint)

                                    paint.textSize = 12f
                                    paint.isFakeBoldText = true
                                    canvas.drawText("PURCHASE INVOICE", 40f, 130f, paint)
                                    canvas.drawText("Bill Number: ${invoice.purchaseNo}", 40f, 150f, paint)
                                    canvas.drawText("Bill Date: ${invoice.purchaseDate}", 40f, 170f, paint)
                                    canvas.drawText("Vendor Profile: ${invoice.companyName}", 40f, 190f, paint)
                                    canvas.drawText("Total Payable: ${viewModel.formatCurrency(invoice.totalAmount)}", 40f, 210f, paint)

                                    pdfDoc.finishPage(page)

                                    val documentsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                                    val file = File(documentsDir, "Purchase_Bill_${invoice.purchaseNo}.pdf")
                                    FileOutputStream(file).use { os -> pdfDoc.writeTo(os) }
                                    pdfDoc.close()

                                    Toast.makeText(context, "📄 PDF downloaded & saved into Documents: ${file.name}", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Failed to generate PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("btn_pdf_download"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.MailOutline, contentDescription = "PDF")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Download")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Delete purchase row button
                    OutlinedButton(
                        onClick = {
                            viewModel.deletePurchaseInvoice(invoice)
                            activeInvoiceDetails = null
                            Toast.makeText(context, "Purchase invoice record deleted successfully.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_delete_purchase_history"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete record")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Invoice Record")
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------
    // GENERATED PURCHASE ORDER DETAIL VIEW SHEET / DIALOG
    // -------------------------------------------------------------
    activeOrderDetails?.let { po ->
        val itemsListToDisplay = remember(po.itemsJson) {
            val list = mutableListOf<PurchaseInvoiceItem>()
            try {
                val jsonArr = JSONArray(po.itemsJson)
                for (i in 0 until jsonArr.length()) {
                    val item = jsonArr.getJSONObject(i)
                    list.add(
                        PurchaseInvoiceItem(
                            productName = item.optString("productName", ""),
                            category = item.optString("category", ""),
                            brand = item.optString("brand", ""),
                            batchNumber = item.optString("batchNumber", ""),
                            hsnCode = item.optString("hsnCode", ""),
                            quantity = item.optInt("quantity", 0),
                            unit = item.optString("unit", "PCS"),
                            purchasePrice = item.optDouble("purchasePrice", 0.0),
                            sellingPrice = item.optDouble("sellingPrice", 0.0),
                            mrp = item.optDouble("mrp", 0.0),
                            discount = item.optDouble("discount", 0.0),
                            taxPercentage = item.optDouble("taxPercentage", 18.0),
                            cgstAmount = item.optDouble("cgstAmount", 0.0),
                            sgstAmount = item.optDouble("sgstAmount", 0.0),
                            igstAmount = item.optDouble("igstAmount", 0.0),
                            totalAmount = item.optDouble("totalAmount", 0.0)
                        )
                    )
                }
            } catch (e: Exception) {
                // Empty
            }
            list
        }

        Dialog(
            onDismissRequest = { activeOrderDetails = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Draft Purchase Order", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { activeOrderDetails = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Sheet")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // Invoiced Layout Representation (Printable visual structure)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.LightGray),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Header Company profile
                            Text(viewModel.companyName.value.uppercase(Locale.ROOT), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                            Text(viewModel.companyAddress.value, fontSize = 11.sp, color = Color.DarkGray)
                            Text("GSTIN: ${viewModel.companyGstin.value} | Contact: ${viewModel.companyPhone.value}", fontSize = 11.sp, color = Color.DarkGray)

                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.LightGray)
                                    .height(1.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            // Bill to metadata details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1.1f)) {
                                    Text("SUPPLIER / VENDOR DETAILS:", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Text(po.companyName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                                    Text(po.vendorName, fontSize = 12.sp, color = Color.DarkGray)
                                    Text("Phone: ${po.phone}", fontSize = 12.sp, color = Color.DarkGray)
                                    Text("GSTIN: ${po.gstin}", fontSize = 12.sp, color = Color.DarkGray, fontFamily = FontFamily.Monospace)
                                    Text("Address: ${po.address}", fontSize = 11.sp, color = Color.DarkGray)
                                }

                                Column(modifier = Modifier.weight(0.9f), horizontalAlignment = Alignment.End) {
                                    Text("ORDER METADATA:", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                    Text("Order No: ${po.orderNo}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                    Text("Order Date: ${po.orderDate}", fontSize = 12.sp, color = Color.Black)
                                    
                                    val statusBg = if (po.orderStatus == "PENDING") Color(0xFFFFF3E0) else Color(0xFFE8F5E9)
                                    val statusFg = if (po.orderStatus == "PENDING") Color(0xFFE65100) else Color(0xFF2E7D32)
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .background(statusBg, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = po.orderStatus, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = statusFg)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Materials list table
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFEEEEEE))
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Item SKU / Description", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, modifier = Modifier.weight(1.8f))
                                Text("Qty", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                                Text("Cost", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                Text("GST %", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, modifier = Modifier.weight(0.6f), textAlign = TextAlign.Center)
                                Text("Total", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
                            }

                            itemsListToDisplay.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.8f)) {
                                        Text(item.productName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                                        Text("Batch: ${item.batchNumber} HSN: ${item.hsnCode}", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Text("${item.quantity} ${item.unit}", fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                                    Text(viewModel.formatCurrency(item.purchasePrice), fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                    Text("${item.taxPercentage.toInt()}%", fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(0.6f), textAlign = TextAlign.Center)
                                    Text(viewModel.formatCurrency(item.totalAmount), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF1F1F1)))
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Totals breakdown
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sub-Total Cost Amount:", fontSize = 12.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(itemsListToDisplay.sumOf { it.quantity * it.purchasePrice }), fontSize = 12.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("CGST Tax Share:", fontSize = 12.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(po.cgstSum), fontSize = 12.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("SGST Tax Share:", fontSize = 12.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(po.sgstSum), fontSize = 12.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Freight & Transport:", fontSize = 12.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(po.transportCharges), fontSize = 12.sp, color = Color.Black)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Other Charges:", fontSize = 12.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(po.otherCharges), fontSize = 12.sp, color = Color.Black)
                                }
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Color.Gray))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Grand Total Amount Payable:", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Black)
                                    Text(viewModel.formatCurrency(po.totalAmount), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Black)
                                }
                            }

                            if (po.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("REMARKS / INSTRUCTIONS:", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text(po.notes, fontSize = 11.sp, color = Color.DarkGray, fontStyle = FontStyle.Italic)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Active Convert button (if Pending)
                    if (po.orderStatus == "PENDING") {
                        Button(
                            onClick = {
                                finalInvoiceNo = "INV-${po.orderNo.replace("PO-", "")}"
                                orderToRegister = po
                                activeOrderDetails = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Receive")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("📥 REGISTER RECEIVED PURCHASE INVOICE", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Delete order row button
                    OutlinedButton(
                        onClick = {
                            viewModel.deletePurchaseOrder(po)
                            activeOrderDetails = null
                            Toast.makeText(context, "Purchase order record deleted successfully.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete record")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Order Record")
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------
    // REGISTER PO TO INVOICE WIZARD DIALOG
    // -------------------------------------------------------------
    orderToRegister?.let { po ->
        Dialog(onDismissRequest = { orderToRegister = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Register Purchase Invoice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Register PO #${po.orderNo} to receive items in stock and document purchase outlay.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = finalInvoiceNo,
                        onValueChange = { finalInvoiceNo = it },
                        label = { Text("Invoice Number") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        singleLine = true
                    )

                    Text("Payment Status:", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { finalPaymentStatus = "PAID" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (finalPaymentStatus == "PAID") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (finalPaymentStatus == "PAID") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PAID", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { finalPaymentStatus = "DUE" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (finalPaymentStatus == "DUE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (finalPaymentStatus == "DUE") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("DUE / CREDIT", fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Payment Method:", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val methods = listOf("CASH", "BANK_TRANSFER", "UPI", "CARD")
                        methods.forEach { m ->
                            Button(
                                onClick = { finalPaymentMethod = m },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (finalPaymentMethod == m) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (finalPaymentMethod == m) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)
                            ) {
                                Text(m, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { orderToRegister = null }
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (finalInvoiceNo.isBlank()) {
                                    Toast.makeText(context, "Invoice No is required.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.convertPurchaseOrderToInvoice(
                                    po = po,
                                    invoiceNo = finalInvoiceNo,
                                    paymentStatus = finalPaymentStatus,
                                    paymentMethod = finalPaymentMethod
                                )
                                Toast.makeText(context, "Registered PO ${po.orderNo} as Bills Invoice! Stock received and updated.", Toast.LENGTH_LONG).show()
                                orderToRegister = null
                                activeSubTab = "history" // Redirect to history where the bill is registered!
                            }
                        ) {
                            Text("Confirm & Receive")
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------
    // DIALOG: RECORD NEW SUPPLIER
    // -------------------------------------------------------------
    if (showSupplierDialog) {
        var sName by remember { mutableStateOf("") }
        var sCompany by remember { mutableStateOf("") }
        var sContactPerson by remember { mutableStateOf("") }
        var sPhone by remember { mutableStateOf("") }
        var sEmail by remember { mutableStateOf("") }
        var sAddress by remember { mutableStateOf("") }
        var sGstin by remember { mutableStateOf("") }
        var sPan by remember { mutableStateOf("") }
        var sState by remember { mutableStateOf("Delhi") }
        var sNotes by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showSupplierDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .testTag("dialog_supplier_form"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Register New Supplier Company", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = sCompany,
                        onValueChange = { sCompany = it },
                        label = { Text("Company Name *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supp_company_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sName,
                        onValueChange = { sName = it },
                        label = { Text("Supplier Owner / Contact Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sPhone,
                        onValueChange = { sPhone = it },
                        label = { Text("Contact Number *") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sEmail,
                        onValueChange = { sEmail = it },
                        label = { Text("Company Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sGstin,
                        onValueChange = { sGstin = it },
                        label = { Text("GSTIN Registration Number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sAddress,
                        onValueChange = { sAddress = it },
                        label = { Text("HQ Street Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sState,
                        onValueChange = { sState = it },
                        label = { Text("State") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (sCompany.isBlank() || sName.isBlank() || sPhone.isBlank()) {
                                    Toast.makeText(context, "Company name, owner name, and contact number are required.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addVendor(
                                    name = sName,
                                    companyName = sCompany,
                                    contactPerson = sName,
                                    phone = sPhone,
                                    email = sEmail,
                                    address = sAddress,
                                    gstin = sGstin,
                                    pan = sPan,
                                    state = sState,
                                    notes = sNotes
                                )
                                showSupplierDialog = false
                                Toast.makeText(context, "Supplier Registered Successfully!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_save_supplier_dialog")
                        ) {
                            Text("Save Supplier")
                        }

                        TextButton(
                            onClick = { showSupplierDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------
    // DIALOG: CREATE NEW CATEGORY
    // -------------------------------------------------------------
    if (showCategoryDialog) {
        var cName by remember { mutableStateOf("") }
        var cGst by remember { mutableStateOf("18.0") }
        var cHsn by remember { mutableStateOf("") }
        var cIndustry by remember { mutableStateOf("Electronics") }

        Dialog(onDismissRequest = { showCategoryDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .testTag("dialog_category_form"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Register Custom Category Template", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = cName,
                        onValueChange = { cName = it },
                        label = { Text("Category Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cGst,
                        onValueChange = { cGst = it },
                        label = { Text("GST/VAT Rate % *") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cHsn,
                        onValueChange = { cHsn = it },
                        label = { Text("Standard HSN Code") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = cIndustry,
                        onValueChange = { cIndustry = it },
                        label = { Text("Industry Sectors Mapping") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row {
                        Button(
                            onClick = {
                                if (cName.isBlank()) {
                                    Toast.makeText(context, "Category Name is required.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addCategory(
                                    name = cName,
                                    gstVatPercentage = cGst.toDoubleOrNull() ?: 18.0,
                                    hsnSacCode = cHsn,
                                    industryType = cIndustry
                                )
                                showCategoryDialog = false
                                Toast.makeText(context, "Category Created Successfully!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_save_category_dialog")
                        ) {
                            Text("Create")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = { showCategoryDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemRowCard(
    index: Int,
    rowItem: PurchaseFormItem,
    products: List<Product>,
    categories: List<Category>,
    customCurrencyUsd: Boolean,
    viewModel: RetailViewModel,
    selectedVendorId: Int?,
    onVendorSelected: (Int) -> Unit,
    onRemoveRow: () -> Unit,
    onRequestCreateCategory: () -> Unit,
    onUpdateCalculations: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("item_purchase_row_$index"),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Item Row #${index + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onRemoveRow, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove Row", tint = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Filter products by selected vendor (Preferred Supplier ID)
            val filteredProducts = remember(products, selectedVendorId) {
                if (selectedVendorId != null) {
                    products.filter { it.vendorId == selectedVendorId }
                } else {
                    products
                }
            }

            // Dual Autocomplete selector for existing products or Typing custom new items
            var showProductDropdown by remember { mutableStateOf(false) }
            val matchedProds = remember(rowItem.productName, filteredProducts) {
                if (rowItem.productName.isBlank()) filteredProducts 
                else filteredProducts.filter { it.name.contains(rowItem.productName, ignoreCase = true) }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = rowItem.productName,
                    onValueChange = {
                        rowItem.productName = it
                        showProductDropdown = true
                        onUpdateCalculations()
                    },
                    label = { Text("Product Name *") },
                    placeholder = { Text("e.g. Copper Wire Coil") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("row_product_name_$index"),
                    singleLine = true
                )

                if (showProductDropdown && matchedProds.isNotEmpty()) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { showProductDropdown = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        matchedProds.take(5).forEach { matchedProd ->
                            DropdownMenuItem(
                                text = { Text("${matchedProd.name} (${matchedProd.sku}) - Stock: ${matchedProd.availableStock}") },
                                onClick = {
                                    rowItem.selectedProduct = matchedProd
                                    rowItem.productName = matchedProd.name
                                    rowItem.hsnCode = matchedProd.hsnCode
                                    rowItem.purchasePrice = matchedProd.unitCost.toString()
                                    rowItem.sellingPrice = matchedProd.unitPrice.toString()
                                    rowItem.unit = matchedProd.unitType
                                    rowItem.categoryName = matchedProd.category
                                    
                                    // Search category match auto template
                                    val catMatch = categories.find { it.name.equals(matchedProd.category, ignoreCase = true) }
                                    if (catMatch != null) {
                                        rowItem.selectedCategory = catMatch
                                        rowItem.gstRate = catMatch.gstVatPercentage
                                    }
                                    
                                    // Cross-Reference Auto-Population:
                                    // If no Vendor is selected yet, selecting an item first must automatically auto-populate
                                    // the Vendor dropdown with its preferred supplier (vendorId).
                                    if (selectedVendorId == null && matchedProd.vendorId != null) {
                                        onVendorSelected(matchedProd.vendorId)
                                    }
                                    
                                    showProductDropdown = false
                                    onUpdateCalculations()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Searchable Category Dropdown Picker
            SearchableCategoryDropdown(
                viewModel = viewModel,
                selectedCategoryId = rowItem.selectedCategory?.id,
                onCategorySelected = { cat ->
                    rowItem.selectedCategory = cat
                    rowItem.categoryName = cat.name
                    rowItem.gstRate = cat.gstVatPercentage
                    if (rowItem.hsnCode.isEmpty()) {
                        rowItem.hsnCode = cat.hsnSacCode
                    }
                    onUpdateCalculations()
                },
                onClearSelection = {
                    rowItem.selectedCategory = null
                    rowItem.categoryName = ""
                    onUpdateCalculations()
                },
                modifier = Modifier.fillMaxWidth(),
                label = "Product Category"
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Pricing details block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rowItem.purchasePrice,
                    onValueChange = {
                        rowItem.purchasePrice = it
                        onUpdateCalculations()
                    },
                    label = { Text("Purchase cost") },
                    modifier = Modifier.weight(1.2f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                OutlinedTextField(
                    value = rowItem.sellingPrice,
                    onValueChange = {
                        rowItem.sellingPrice = it
                        onUpdateCalculations()
                    },
                    label = { Text("Selling price") },
                    modifier = Modifier.weight(1.2f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quantity & Unit & GST rates row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = rowItem.quantity,
                    onValueChange = {
                        rowItem.quantity = it
                        onUpdateCalculations()
                    },
                    label = { Text("Qty") },
                    modifier = Modifier.weight(0.9f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                OutlinedTextField(
                    value = rowItem.unit,
                    onValueChange = {
                        rowItem.unit = it
                        onUpdateCalculations()
                    },
                    label = { Text("Unit") },
                    modifier = Modifier.weight(0.9f),
                    singleLine = true
                )

                // GST Rate Selection
                var gDropdownExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1.2f)) {
                    OutlinedTextField(
                        value = "${rowItem.gstRate.toInt()}% GST",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tax GST %") },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = "Gst expand") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { gDropdownExpanded = true }
                    )

                    DropdownMenu(
                        expanded = gDropdownExpanded,
                        onDismissRequest = { gDropdownExpanded = false }
                    ) {
                        listOf(0.0, 5.0, 12.0, 18.0, 28.0).forEach { rate ->
                            DropdownMenuItem(
                                text = { Text("${rate.toInt()}% Rate") },
                                onClick = {
                                    rowItem.gstRate = rate
                                    gDropdownExpanded = false
                                    onUpdateCalculations()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Advanced metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rowItem.hsnCode,
                    onValueChange = {
                        rowItem.hsnCode = it
                        onUpdateCalculations()
                    },
                    label = { Text("HSN Code") },
                    modifier = Modifier.weight(1.1f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = rowItem.batchNumber,
                    onValueChange = {
                        rowItem.batchNumber = it
                        onUpdateCalculations()
                    },
                    label = { Text("Batch (optional)") },
                    modifier = Modifier.weight(1.1f),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun KPIAnalyticsCard(
    title: String,
    value: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(78.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(emoji, fontSize = 22.sp)
        }
    }
}

@Composable
fun CalculationRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    textSizeSp: Int = 13,
    valueColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = textSizeSp.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontSize = textSizeSp.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = valueColor
        )
    }
}
