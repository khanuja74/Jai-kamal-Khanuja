package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.Product
import com.example.ui.RetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImportTemplateItem(
    val name: String,
    val sku: String,
    val price: Double,
    val cost: Double,
    val lowStockThreshold: Int,
    val initialStock: Int,
    val barcode: String = "",
    val brand: String = "",
    val unitType: String = "PCS"
)

data class ImportTemplate(
    val title: String,
    val icon: String,
    val category: String,
    val description: String,
    val items: List<ImportTemplateItem>
)

data class ScaffoldContact(
    val name: String,
    val phone: String,
    val suggestedSku: String,
    val suggestedCategory: String,
    val suggestedPrice: Double,
    val suggestedCost: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAddProductsDialog(
    viewModel: RetailViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) } // 0 = Industry Presets, 1 = Parse Device Contacts

    // --- Template Data ----
    val templates = remember {
        listOf(
            ImportTemplate(
                title = "Grocery Essentials",
                icon = "📦",
                category = "Grocery Store",
                description = "Classic daily commodities perfect for quick-mart onboarding.",
                items = listOf(
                    ImportTemplateItem("Fresh Whole Milk 1L", "GRC-MILK", 2.50, 1.80, 10, 50, "890123412", "DairyGold"),
                    ImportTemplateItem("Spiced Wheat Bread", "GRC-BREAD", 3.00, 2.20, 8, 40, "890123413", "Harvest"),
                    ImportTemplateItem("Raw Cane Sugar 1kg", "GRC-SUGAR", 1.80, 1.20, 15, 65, "890123414", "SweetLife"),
                    ImportTemplateItem("Basmati Rice 5kg", "GRC-RICE", 12.00, 8.50, 5, 25, "890123415", "RoyalGrain"),
                    ImportTemplateItem("Organic Virgin Coconut Oil 500ml", "GRC-COCOIL", 8.50, 6.00, 6, 30, "890123416", "NaturePure")
                )
            ),
            ImportTemplate(
                title = "Electronics & Tech",
                icon = "⚡",
                category = "Electronics",
                description = "High-demand digital components and home gadgets.",
                items = listOf(
                    ImportTemplateItem("Braided USB-C Cable 2m", "ELE-USBC", 9.99, 4.50, 15, 120, "21045612", "TechGear"),
                    ImportTemplateItem("10000mAh Power Bank", "ELE-PWRB", 24.99, 14.00, 10, 45, "21045613", "AnkerPlus"),
                    ImportTemplateItem("Silent Wireless Mouse 2.4G", "ELE-WMOUSE", 15.99, 8.00, 12, 60, "21045614", "LogiDesk"),
                    ImportTemplateItem("9W LED Smart Bulb", "ELE-SBULB", 11.49, 5.50, 15, 80, "21045615", "AuraGlow"),
                    ImportTemplateItem("Fitness Activity Tracker Band", "ELE-FTRACK", 39.99, 22.00, 8, 35, "21045616", "PulsePulse")
                )
            ),
            ImportTemplate(
                title = "Apparel & Everyday Fashion",
                icon = "👕",
                category = "Apparel",
                description = "Basic sizes, colors, and stylish items for clothing setups.",
                items = listOf(
                    ImportTemplateItem("Unisex Cotton Crewneck T-Shirt", "APP-TSHIRT", 18.00, 7.50, 20, 150, "44018231", "BasicThreads"),
                    ImportTemplateItem("Classic Slim-Fit Denim Jeans", "APP-JEANS", 45.00, 21.00, 10, 85, "44018232", "DenimCo"),
                    ImportTemplateItem("Athletic Breathable Sneakers", "APP-SNEAKERS", 65.00, 32.00, 8, 40, "44018233", "RunCloud"),
                    ImportTemplateItem("Premium Leather Dress Belt", "APP-BELT", 22.50, 11.00, 12, 55, "44018234", "VoltHide"),
                    ImportTemplateItem("Cushioned Cotton Crew Socks (3-pack)", "APP-SOCKS", 12.00, 5.00, 15, 100, "44018235", "SnugSox")
                )
            ),
            ImportTemplate(
                title = "Stationery & Office",
                icon = "📓",
                category = "Stationery",
                description = "Writables and daily supplies for workstation stocking.",
                items = listOf(
                    ImportTemplateItem("Hardcover Ruled Notebook A5", "STA-NOTEBOOK", 5.50, 2.20, 15, 90, "66023412", "OfficeMate"),
                    ImportTemplateItem("Fine-Tip Gel Ink Pens (12-pack)", "STA-PENS", 8.99, 4.00, 20, 110, "66023413", "ZenWrite"),
                    ImportTemplateItem("Magnetic Whiteboard Markers", "STA-MARKER", 6.49, 2.80, 12, 75, "66023414", "ClarityInk"),
                    ImportTemplateItem("Multi-pack Pastel Sticky Notes", "STA-STICKY", 4.99, 1.90, 15, 130, "66023415", "StickOn"),
                    ImportTemplateItem("Desktop Heavy-Duty Stapler", "STA-STAPLER", 12.99, 6.50, 5, 30, "66023416", "BindTech")
                )
            )
        )
    }

    var selectedTemplate by remember { mutableStateOf(templates[0]) }

    // --- Contact Parsing State ---
    var contactPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var fetchedContactsList by remember { mutableStateOf<List<ScaffoldContact>>(emptyList()) }
    var contactsLoading by remember { mutableStateOf(false) }
    val selectedContacts = remember { mutableStateListOf<ScaffoldContact>() }

    // Launcher for dynamic on-demand permission granting
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            contactPermissionGranted = isGranted
            if (isGranted) {
                Toast.makeText(context, "Contacts access approved!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Contacts permission denied. Showing fallback supply profiles.", Toast.LENGTH_LONG).show()
            }
        }
    )

    // Load available query elements
    LaunchedEffect(contactPermissionGranted) {
        contactsLoading = true
        withContext(Dispatchers.IO) {
            val fetched = mutableListOf<ScaffoldContact>()
            
            // 1. If permission is granted, query the actual device ContentResolver!
            if (contactPermissionGranted) {
                try {
                    val resolver = context.contentResolver
                    val cursor = resolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null, null, null
                    )
                    cursor?.use { c ->
                        val nameCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val phoneCol = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        while (c.moveToNext()) {
                            if (nameCol >= 0 && phoneCol >= 0) {
                                val name = c.getString(nameCol) ?: ""
                                val phone = c.getString(phoneCol) ?: ""
                                if (name.isNotBlank()) {
                                    // Generate structured product recommendation based on contact name
                                    val safeNumDigits = phone.filter { it.isDigit() }.take(5).ifEmpty { "505" }
                                    val suggestedPrice = 10.0 + (safeNumDigits.toIntOrNull() ?: 12) % 90
                                    val suggestedCost = (suggestedPrice * 0.7).coerceAtLeast(1.0)
                                    val suggestedSku = "SKU-CON-${safeNumDigits}"
                                    val finalSku = if (suggestedSku.length > 20) suggestedSku.substring(0, 20) else suggestedSku
                                    
                                    fetched.add(
                                        ScaffoldContact(
                                            name = "$name (Supply Line)",
                                            phone = phone,
                                            suggestedSku = finalSku,
                                            suggestedCategory = "Contact Merchant Supplies",
                                            suggestedPrice = suggestedPrice,
                                            suggestedCost = suggestedCost
                                        )
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 2. Fallbacks / Preloaded merchants if none found (e.g. fresh headless sandbox simulation)
            if (fetched.isEmpty()) {
                val mockedSuppliers = listOf(
                    ScaffoldContact("A1 Wholesale Solutions", "+1 (555) 0192-332", "SKU-CON-9233", "Merchant Imports", 28.50, 18.00),
                    ScaffoldContact("Benchmark Global Apparel Ltd", "+1 (555) 0214-774", "SKU-CON-2147", "Apparel Supplier", 42.00, 25.00),
                    ScaffoldContact("Pinnacle Office & Paper Goods", "+1 (555) 0398-112", "SKU-CON-3981", "Stationery Supplier", 14.50, 8.50),
                    ScaffoldContact("Sovereign Textile Distributors", "+1 (555) 0461-889", "SKU-CON-4618", "Merchant Imports", 55.00, 36.00),
                    ScaffoldContact("Horizon Electronics Wholesale", "+1 (555) 0677-991", "SKU-CON-6779", "Electronics Import", 89.00, 60.00)
                )
                fetched.addAll(mockedSuppliers)
            }
            
            // Limit to 15 entries for clean display
            fetchedContactsList = fetched.distinctBy { it.name }.take(15)
            // Pre-select all elements initially
            selectedContacts.clear()
            selectedContacts.addAll(fetchedContactsList)
        }
        contactsLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bulk_add_dialog"),
        icon = { Text("📥", fontSize = 36.sp) },
        title = {
            Text(
                text = "Bulk Inventory Onboarding",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Quickly populate products using structured templates or device contact pipelines.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Navigation Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("bulk_tab_presets")
                    ) {
                        Text("Presets Templates", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
                    }
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("bulk_tab_contacts")
                    ) {
                        Text("Device Contacts Parsing", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
                    }
                }

                // TAB 1: INDUSTRY PRESETS
                if (selectedTab == 0) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Choose Industry Preset:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        // Scrolling Preset Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templates.forEach { temp ->
                                val isSelected = selectedTemplate == temp
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedTemplate = temp }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("preset_select_${temp.title.replace(" ", "_")}")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(temp.icon, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = temp.title,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Selected Preset Overview Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${selectedTemplate.icon} ${selectedTemplate.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = selectedTemplate.description,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                Divider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))
                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Preview Items which will be added below (${selectedTemplate.items.size}):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.outline
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // List of preview items inside Dialog (fits max height)
                                Box(modifier = Modifier.heightIn(max = 140.dp)) {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        items(selectedTemplate.items) { item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceContainer,
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("SKU: ${item.sku} • Stock: ${item.initialStock}", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                                Text(
                                                    text = "$${String.format("%.2f", item.price)}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: DEVICE CONTACTS PARSING
                if (selectedTab == 1) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Request Permission CTA if not granted
                        if (!contactPermissionGranted) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Permission warning",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Database Contact Access Needed",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            "Grant core Contacts permission to parse address listings on-device.",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("btn_authorize_contacts_perms")
                                    ) {
                                        Text("Authorize", fontSize = 10.sp)
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Contact-Like Pipelines (${selectedContacts.size} Selected):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.outline
                            )
                            if (fetchedContactsList.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        if (selectedContacts.size == fetchedContactsList.size) {
                                            selectedContacts.clear()
                                        } else {
                                            selectedContacts.clear()
                                            selectedContacts.addAll(fetchedContactsList)
                                        }
                                    },
                                    modifier = Modifier.testTag("contacts_multi_select_all_btn")
                                ) {
                                    Text(
                                        text = if (selectedContacts.size == fetchedContactsList.size) "Deselect All" else "Select All",
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Contacts Selector List
                        Box(modifier = Modifier.height(200.dp)) {
                            if (contactsLoading) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            } else if (fetchedContactsList.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Scanning for suppliers / device contacts...", fontSize = 12.sp, color = Color.Gray)
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(fetchedContactsList) { contact ->
                                        val isChecked = selectedContacts.contains(contact)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isChecked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                                )
                                                .clickable {
                                                    if (isChecked) selectedContacts.remove(contact)
                                                    else selectedContacts.add(contact)
                                                }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = {
                                                    if (isChecked) selectedContacts.remove(contact)
                                                    else selectedContacts.add(contact)
                                                },
                                                modifier = Modifier.testTag("contact_check_${contact.name.replace(" ", "_")}")
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = contact.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "Phone/Barcode: ${contact.phone}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.outline
                                                )
                                                Text(
                                                    text = "Suggest Sku: ${contact.suggestedSku} • Class: ${contact.suggestedCategory}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "$${String.format("%.2f", contact.suggestedPrice)}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "Cost: $${String.format("%.2f", contact.suggestedCost)}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.outline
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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTab == 0) {
                        // Bulk Save Template items
                        coroutineScope.launch {
                            selectedTemplate.items.forEach { item ->
                                viewModel.addProduct(
                                    name = item.name,
                                    category = selectedTemplate.category,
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
                            Toast.makeText(
                                context,
                                "Successfully onboarded ${selectedTemplate.items.size} products from ${selectedTemplate.title}!",
                                Toast.LENGTH_LONG
                            ).show()
                            onDismiss()
                        }
                    } else {
                        // Bulk Save parsed contacts as products
                        if (selectedContacts.isEmpty()) {
                            Toast.makeText(context, "Please select at least one contact to parse & add!", Toast.LENGTH_SHORT).show()
                        } else {
                            coroutineScope.launch {
                                selectedContacts.forEach { contact ->
                                    viewModel.addProduct(
                                        name = contact.name,
                                        category = contact.suggestedCategory,
                                        hsnCode = "990112",
                                        unitCost = contact.suggestedCost,
                                        unitPrice = contact.suggestedPrice,
                                        availableStock = 50, // default stock onboarding
                                        lowThreshold = 10,  // default low stock safety
                                        sku = contact.suggestedSku,
                                        barcode = contact.phone.filter { it.isDigit() },
                                        unitType = "PCS",
                                        brand = "ConImports"
                                    )
                                }
                                Toast.makeText(
                                    context,
                                    "Successfully onboarded ${selectedContacts.size} inventory line-items via parsed contacts data!",
                                    Toast.LENGTH_LONG
                                ).show()
                                onDismiss()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulk_onboard_confirm_btn"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (selectedTab == 0) "Import ${selectedTemplate.title} (${selectedTemplate.items.size} Items)"
                           else "Onboard Selected Contacts (${selectedContacts.size} Items)",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulk_onboard_cancel_btn")
            ) {
                Text("Dismiss Catalog Add")
            }
        }
    )
}
