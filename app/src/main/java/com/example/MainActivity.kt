package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.BorderStroke
import com.example.data.AppDatabase
import com.example.data.RetailRepository
import com.example.ui.RetailViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextAlign
import com.example.data.CustomerMessage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Room DB & Repository
        val database = AppDatabase.getDatabase(this)
        val repository = RetailRepository(database.retailDao())
        
        // Instantiate ViewModel
        val viewModel = ViewModelProvider(
            this, 
            RetailViewModel.Factory(application, repository)
        )[RetailViewModel::class.java]

        enableEdgeToEdge()
        
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val isLoggedIn by viewModel.isLoggedIn.collectAsState()
            val appFontScale by viewModel.appFontScale.collectAsState()
            val themeStyle by viewModel.themeStyle.collectAsState()
            
            MyApplicationTheme(themeStyle = themeStyle, darkTheme = isDarkMode, fontScale = appFontScale) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (isLoggedIn) {
                        MainAppLayout(viewModel)
                    } else {
                        LoginScreen(viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppLayout(viewModel: RetailViewModel) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsState()
    val isUsd by viewModel.isUsd.collectAsState()
    val targetCurrency by viewModel.targetCurrency.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val fontScale by viewModel.appFontScale.collectAsState()
    
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    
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
    
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirmationDialog by remember { mutableStateOf(false) }
    var showExcelDatabaseDialog by remember { mutableStateOf(false) }
    var showCategoryThresholdsDialog by remember { mutableStateOf(false) }
    var showFirebaseConfigDialog by remember { mutableStateOf(false) }
    var replaceDatabaseOnImport by remember { mutableStateOf(false) }
    var showImportResultDialog by remember { mutableStateOf(false) }
    var importResultMessage by remember { mutableStateOf("") }
    val pendingMessageToLaunch by viewModel.pendingMessageToLaunch.collectAsState()
    val lowStockAlert by viewModel.lowStockAlert.collectAsState()

    LaunchedEffect(lowStockAlert) {
        if (lowStockAlert != null) {
            Toast.makeText(context, lowStockAlert ?: "", Toast.LENGTH_LONG).show()
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val loggedInUser by viewModel.loggedInUser.collectAsState()
    var showWelcomeDialog by remember { mutableStateOf(false) }
    var welcomeMessage by remember { mutableStateOf("") }

    LaunchedEffect(loggedInUser) {
        if (loggedInUser.isNotEmpty()) {
            val lowercaseUser = loggedInUser.trim().lowercase()
            val loginHistoryPrefs = context.getSharedPreferences("UserLoginHistoryPrefs", android.content.Context.MODE_PRIVATE)
            val hasLoggedInBefore = loginHistoryPrefs.getBoolean("has_logged_in_$lowercaseUser", false)
            
            if (!hasLoggedInBefore) {
                welcomeMessage = "Welcome to the system!"
                loginHistoryPrefs.edit().putBoolean("has_logged_in_$lowercaseUser", true).apply()
            } else {
                welcomeMessage = "Welcome back!"
            }
            showWelcomeDialog = true
        }
    }

    val pickExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val contentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(it)
                val xmlContent = inputStream?.let { com.example.util.StringEncodingHelper.readStreamUtf8(it) }
                if (!xmlContent.isNullOrEmpty()) {
                    val result = viewModel.importExcelDatabase(xmlContent, replaceDatabaseOnImport)
                    importResultMessage = result
                    showImportResultDialog = true
                } else {
                    Toast.makeText(context, "Selected file is empty or invalid XML Spreadsheet", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            if (!isWideScreen) {
                ModalDrawerSheet(
                    modifier = Modifier.width(300.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    MainDrawerContent(
                        viewModel = viewModel,
                        companyName = companyName,
                        companyGstin = companyGstin,
                        currentTab = currentTab,
                        onItemSelected = { tab ->
                            scope.launch { drawerState.close() }
                            if (tab == "logout") {
                                viewModel.logout()
                            } else {
                                viewModel.selectTab(tab)
                            }
                        }
                    )
                }
            }
        },
        gesturesEnabled = !isWideScreen
    ) {
        if (showEditProfileDialog) {
            EditCompanyDialog(
                initialName = companyName,
                initialTagline = companyTagline,
                initialAddress = companyAddress,
                initialGstin = companyGstin,
                initialPhone = companyPhone,
                initialEmail = companyEmail,
                initialBankAccName = bankAccountName,
                initialBankName = bankName,
                initialBankAccNo = bankAccountNumber,
                initialBankIfsc = bankIfscCode,
                initialBankBranch = bankBranchName,
                initialBankUpi = bankUpiId,
                onDismiss = { showEditProfileDialog = false },
                onSave = { name, tagline, address, gstin, phone, email, bAccName, bName, bAccNo, bIfsc, bBranch, bUpi ->
                    viewModel.updateCompanyProfile(
                        name = name,
                        tagline = tagline,
                        address = address,
                        gstin = gstin,
                        phone = phone,
                        email = email,
                        bankAccName = bAccName,
                        bankNameVal = bName,
                        bankAccNo = bAccNo,
                        bankIfscVal = bIfsc,
                        bankBranchVal = bBranch,
                        bankUpiVal = bUpi
                    )
                    showEditProfileDialog = false
                }
            )
        }



        if (showWelcomeDialog) {
            AlertDialog(
                onDismissRequest = { showWelcomeDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✅ Success", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                text = {
                    Text(welcomeMessage, fontSize = 16.sp)
                },
                confirmButton = {
                    Button(
                        onClick = { showWelcomeDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("welcome_dialog_ok_btn")
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        if (lowStockAlert != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearLowStockAlert() },
                icon = { Text("⚠️", fontSize = 36.sp) },
                title = {
                    Text(
                        text = "Low Stock Alert Notification",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = lowStockAlert ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { 
                            viewModel.selectTab("purchases")
                            viewModel.clearLowStockAlert()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("dismiss_low_stock_navigate")
                    ) {
                        Text("Go to Purchases 🛒")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.clearLowStockAlert() },
                        modifier = Modifier.testTag("dismiss_low_stock_alert")
                    ) {
                        Text("Dismiss")
                    }
                }
            )
        }

        if (showResetConfirmationDialog) {
            AlertDialog(
                onDismissRequest = { showResetConfirmationDialog = false },
                title = {
                    Text("Backup & Clear Entire Database?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                },
                text = {
                    Text("This will format the entire system database, resetting it to default clean parameters.\n\n🛡️ SECURITY GUARD: All your current user lists, invoices, customers, and product items will be systematically compiled and saved to a high-contrast backup PDF file before being permanently cleared.")
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.backupAndResetEverything(context = context) { backupFile ->
                                showResetConfirmationDialog = false
                                if (backupFile != null) {
                                    android.widget.Toast.makeText(context, "🎉 Backup PDF created: ${backupFile.name}\nSystem formatted fully!", android.widget.Toast.LENGTH_LONG).show()
                                    try {
                                        val authority = "${context.packageName}.fileprovider"
                                        val fileUri = androidx.core.content.FileProvider.getUriForFile(context, authority, backupFile)
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(android.content.Intent.EXTRA_STREAM, fileUri)
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val chooser = android.content.Intent.createChooser(shareIntent, "Save/Print Backup PDF before Reset")
                                        chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(chooser)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                } else {
                                    android.widget.Toast.makeText(context, "System formatted and reset successfully!", android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("confirm_reset_button")
                    ) {
                        Text("Save Backup & Format", color = MaterialTheme.colorScheme.onError)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showResetConfirmationDialog = false },
                        modifier = Modifier.testTag("cancel_reset_button")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showExcelDatabaseDialog) {
            val syncStatus by viewModel.excelSyncStatus.collectAsState()
            val sheetInfo by viewModel.excelSheetInfo.collectAsState()
            
            AlertDialog(
                onDismissRequest = { showExcelDatabaseDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📁", fontSize = 24.sp, modifier = Modifier.testTag("excel_center_title_icon"))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Excel Database Center", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Automatic Multi-Sheet Mirroring", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            // Status Banner
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("✨", fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Reactive Sync Engine Active",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = syncStatus,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "WORKBOOKS / WORKSHEETS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        // Worksheets row indicators
                        items(sheetInfo.entries.toList()) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when(entry.key) {
                                            "Users" -> "👥"
                                            "Products" -> "📦"
                                            "Customers" -> "👤"
                                            "Sales" -> "📈"
                                            "Vendors" -> "🏭"
                                            "Purchases" -> "📥"
                                            "Invoices" -> "🧾"
                                            else -> "🕒"
                                        },
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = entry.key,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(99.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${entry.value} rows",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        item {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                        }

                        item {
                            // Backup & Restore control segment
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "RESTORE / IMPORT DATA",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    letterSpacing = 1.sp
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { replaceDatabaseOnImport = !replaceDatabaseOnImport }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = replaceDatabaseOnImport,
                                        onCheckedChange = { replaceDatabaseOnImport = it },
                                        modifier = Modifier.testTag("excel_replace_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Wipe current database first (Wipe before importing)",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Button(
                                    onClick = {
                                        try {
                                            pickExcelLauncher.launch("*/*")
                                        } catch (e: Throwable) {
                                            Toast.makeText(context, "No file browser available: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("excel_import_picker_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    )
                                ) {
                                    Text("📥 Choose & Import Excel File", color = MaterialTheme.colorScheme.onSecondary)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val uri = viewModel.getExcelFileUri()
                            if (uri != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                val chooser = Intent.createChooser(intent, "Share PDF Database").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                try {
                                    context.startActivity(chooser)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Unable to share PDF: " + e.message, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "No PDF database generated yet", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("excel_share_button")
                    ) {
                        Text("🚀 Share as PDF Document")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showExcelDatabaseDialog = false },
                        modifier = Modifier.testTag("excel_dismiss_button")
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        if (showCategoryThresholdsDialog) {
            val categories by viewModel.categories.collectAsState()
            val thresholds by viewModel.categoryThresholds.collectAsState()
            
            // Map to store temporary state before committing with "Save & Apply"
            val tempThresholds = remember(thresholds, categories) {
                val map = mutableStateMapOf<String, String>()
                categories.forEach { cat ->
                    val idKey = "category_id_${cat.id}"
                    val nameKey = "category_name_${cat.name.trim().lowercase()}"
                    
                    val existingVal = thresholds[idKey] ?: thresholds[nameKey]
                    if (existingVal != null) {
                        map[idKey] = existingVal.toString()
                    }
                }
                map
            }

            AlertDialog(
                onDismissRequest = { showCategoryThresholdsDialog = false },
                modifier = Modifier.testTag("category_thresholds_dialog"),
                icon = { Text("🛠️", fontSize = 36.sp) },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Category Safety Thresholds",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Define low-stock trigger levels for entire product categories.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                    ) {
                        if (categories.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No categories found inside Active Ledger.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(categories) { cat ->
                                    val idKey = "category_id_${cat.id}"
                                    var textVal = tempThresholds[idKey] ?: ""
                                    
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = cat.name,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Code: ${cat.hsnSacCode.ifBlank { "N/A" }} • Unit: ${cat.unitType}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                
                                                if (textVal.isNotEmpty()) {
                                                    TextButton(
                                                        onClick = {
                                                            tempThresholds.remove(idKey)
                                                        },
                                                        modifier = Modifier.testTag("clear_threshold_${cat.id}")
                                                    ) {
                                                        Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                            
                                            Spacer(modifier = Modifier.height(8.dp))
                                            
                                            OutlinedTextField(
                                                value = textVal,
                                                onValueChange = { newVal ->
                                                    if (newVal.isEmpty() || newVal.all { it.isDigit() }) {
                                                        tempThresholds[idKey] = newVal
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("threshold_input_${cat.id}"),
                                                placeholder = { Text("Uses product default", fontSize = 13.sp) },
                                                label = { Text("Safety Threshold (units)", fontSize = 12.sp) },
                                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                                ),
                                                singleLine = true,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                categories.forEach { cat ->
                                    val idKey = "category_id_${cat.id}"
                                    val enteredText = tempThresholds[idKey]
                                    val thresholdInt = enteredText?.toIntOrNull()
                                    viewModel.setCategoryThreshold(cat.id, cat.name, thresholdInt)
                                }
                                showCategoryThresholdsDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_category_thresholds_btn")
                        ) {
                            Text("Save Overrides", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = {
                                viewModel.clearAllCategoryThresholds()
                                tempThresholds.clear()
                            },
                            modifier = Modifier.testTag("clear_all_thresholds_btn")
                        ) {
                            Text("Reset All Overrides", color = MaterialTheme.colorScheme.error)
                        }
                        
                        TextButton(
                            onClick = { showCategoryThresholdsDialog = false },
                            modifier = Modifier.testTag("cancel_category_thresholds_btn")
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }

        if (showFirebaseConfigDialog) {
            val syncManager = viewModel.firestoreSyncManager
            val connectionDetails = remember { syncManager.getConnectionDetails() }
            
            var enabledState by remember { mutableStateOf(syncManager.isSyncEnabled()) }
            var projectIdState by remember { mutableStateOf(connectionDetails.projectId) }
            var apiKeyState by remember { mutableStateOf(connectionDetails.apiKey) }
            var appIdState by remember { mutableStateOf(connectionDetails.appId) }
            var useDemoDbState by remember { mutableStateOf(connectionDetails.useDemoDb) }
            var showBetaWarningDialog by remember { mutableStateOf(false) }
            
            val syncStatus by syncManager.syncStatus.collectAsState()
            val isSyncing by syncManager.isSyncing.collectAsState()
            val lastSyncTime by syncManager.lastSyncTime.collectAsState()
            val logs by syncManager.syncLogs.collectAsState()

            AlertDialog(
                onDismissRequest = { showFirebaseConfigDialog = false },
                modifier = Modifier.testTag("firebase_sync_dialog"),
                icon = { Text("🔥", fontSize = 36.sp) },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Cloud Firestore Sync",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Real-time sync of Inventory and Sales across all user devices.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Switch for Sync Enabled
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cloud Backup & Sync (Beta)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Toggle live cloud sync backup", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = enabledState,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        showBetaWarningDialog = true
                                    } else {
                                        enabledState = false
                                        syncManager.setSyncEnabled(false)
                                    }
                                },
                                modifier = Modifier.testTag("firebase_sync_toggle")
                            )
                        }

                        if (showBetaWarningDialog) {
                            AlertDialog(
                                onDismissRequest = { showBetaWarningDialog = false },
                                modifier = Modifier.testTag("firebase_beta_warning_dialog"),
                                icon = { Text("⚠️", fontSize = 36.sp) },
                                title = { Text("Beta Feature Opt-In Required", fontWeight = FontWeight.Bold) },
                                text = {
                                    Text("⚠️ Beta Warning: Cloud Sync is currently in Beta. Do not use with live production data. Shared demo keys are active and data may be wiped during updates.")
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            enabledState = true
                                            syncManager.setSyncEnabled(true)
                                            showBetaWarningDialog = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.testTag("confirm_beta_warning_btn")
                                    ) {
                                        Text("I understand & Enable", color = MaterialTheme.colorScheme.onError)
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { showBetaWarningDialog = false },
                                        modifier = Modifier.testTag("cancel_beta_warning_btn")
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Sync indicators
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val statusText = when (syncStatus) {
                                    com.example.data.FirestoreSyncManager.SyncStatus.CONNECTED -> "CONNECTED 🟢"
                                    com.example.data.FirestoreSyncManager.SyncStatus.CONNECTING -> "CONNECTING 🟡"
                                    com.example.data.FirestoreSyncManager.SyncStatus.ERROR -> "CONNECTION ERROR 🔴"
                                    com.example.data.FirestoreSyncManager.SyncStatus.DISCONNECTED -> "OFFLINE ⚪"
                                }
                                Text("Status: $statusText", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                
                                lastSyncTime?.let { time ->
                                    val formatted = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(time))
                                    Text("Last cloud sync: $formatted", fontSize = 11.sp)
                                } ?: Text("No recent syncs done", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            
                            if (enabledState && syncStatus == com.example.data.FirestoreSyncManager.SyncStatus.CONNECTED) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { syncManager.triggerPushAll() },
                                    enabled = !isSyncing,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.testTag("firebase_push_all_btn")
                                ) {
                                    Text(if (isSyncing) "Syncing..." else "Sync Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("DATABASE CONNECTION", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(6.dp))

                        // Switch: Demo Database vs Production
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { useDemoDbState = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = useDemoDbState,
                                onClick = { useDemoDbState = true },
                                modifier = Modifier.testTag("firebase_radio_demo")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Demo Shared Cloud Sandbox", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Text("Connects instantly to a shared sandbox database to trial real-time syncing instantly.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { useDemoDbState = false }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !useDemoDbState,
                                onClick = { useDemoDbState = false },
                                modifier = Modifier.testTag("firebase_radio_prod")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Custom Private Cloud DB (Production)", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Text("Provide your own specific private Firestore project credentials.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (!useDemoDbState) {
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            OutlinedTextField(
                                value = projectIdState,
                                onValueChange = { projectIdState = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("firebase_project_id_input"),
                                label = { Text("Firestore Project ID", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = apiKeyState,
                                onValueChange = { apiKeyState = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("firebase_api_key_input"),
                                label = { Text("Firebase API Key", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = appIdState,
                                onValueChange = { appIdState = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("firebase_app_id_input"),
                                label = { Text("Application ID (App ID)", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Real-time Event Console
                        Text("REAL-TIME EVENTS & SYNC LOGS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black)
                                        .padding(8.dp)
                        ) {
                            if (logs.isEmpty()) {
                                Text(
                                    "System idle. Turn sync on & perform cloud sync activities to see live stream.",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(items = logs) { log ->
                                        Text(
                                            text = log,
                                            color = if (log.contains("failed") || log.contains("Error") || log.contains("failed")) Color.Red else Color.Green,
                                            fontSize = 10.sp,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                syncManager.saveConnectionDetails(
                                    com.example.data.FirebaseConnectionDetails(
                                        projectId = projectIdState,
                                        apiKey = apiKeyState,
                                        appId = appIdState,
                                        useDemoDb = useDemoDbState
                                    )
                                )
                                showFirebaseConfigDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_firebase_config_btn")
                        ) {
                            Text("Save Configurations", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showFirebaseConfigDialog = false },
                        modifier = Modifier.testTag("cancel_firebase_config_btn")
                    ) {
                        Text("Dismiss")
                    }
                }
            )
        }

        if (showImportResultDialog) {
            AlertDialog(
                onDismissRequest = { showImportResultDialog = false },
                title = { Text("Excel Import Result", fontWeight = FontWeight.Bold) },
                text = { Text(importResultMessage) },
                confirmButton = {
                    Button(
                        onClick = { showImportResultDialog = false },
                        modifier = Modifier.testTag("excel_import_result_ok")
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        pendingMessageToLaunch?.let { msg ->
            var editedPhone by remember(msg) { mutableStateOf(msg.customerPhone) }
            var editedEmail by remember(msg) { mutableStateOf(msg.customerEmail) }
            var editedSubject by remember(msg) { mutableStateOf(msg.subject) }
            var editedContent by remember(msg) { mutableStateOf(msg.content) }

            AlertDialog(
                onDismissRequest = { 
                    viewModel.clearPendingMessage() 
                },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✉️", fontSize = 24.sp)
                    }
                },
                title = {
                    Text(
                        text = "Send Customer Message",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "To: ${msg.customerName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = editedPhone,
                            onValueChange = { editedPhone = it },
                            label = { Text("Customer Phone", fontSize = 11.sp) },
                            placeholder = { Text("Enter phone number...", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_field_phone"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )

                        OutlinedTextField(
                            value = editedEmail,
                            onValueChange = { editedEmail = it },
                            label = { Text("Customer Email", fontSize = 11.sp) },
                            placeholder = { Text("Enter email address...", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_field_email"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )

                        OutlinedTextField(
                            value = editedSubject,
                            onValueChange = { editedSubject = it },
                            label = { Text("Subject", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_field_subject"),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )

                        OutlinedTextField(
                            value = editedContent,
                            onValueChange = { editedContent = it },
                            label = { Text("Message Body", fontSize = 11.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 100.dp)
                                .testTag("dialog_field_content"),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val currentPhone = editedPhone
                                    val currentEmail = editedEmail
                                    val currentSubject = editedSubject
                                    val currentContent = editedContent

                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = android.content.ClipData.newPlainText("SMS Content", currentContent)
                                        clipboard.setPrimaryClip(clip)
                                    } catch (e: Throwable) {}

                                    try {
                                        val sendIntent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("smsto:$currentPhone")
                                            putExtra("sms_body", currentContent)
                                            putExtra("android.intent.extra.TEXT", currentContent)
                                            putExtra(Intent.EXTRA_TEXT, currentContent)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(sendIntent)
                                        Toast.makeText(context, "SMS launched successfully!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Throwable) {
                                        try {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, currentContent)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            val chooser = Intent.createChooser(shareIntent, "Send message via").apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(chooser)
                                            Toast.makeText(context, "Share sheet opened!", Toast.LENGTH_SHORT).show()
                                        } catch (ex: Throwable) {
                                            Toast.makeText(context, "Copied content to clipboard!", Toast.LENGTH_LONG).show()
                                        }
                                    }

                                    val updatedMsg = msg.copy(
                                        customerPhone = currentPhone,
                                        customerEmail = currentEmail,
                                        subject = currentSubject,
                                        content = currentContent
                                    )
                                    viewModel.updateAndMarkMessageAsSent(updatedMsg)
                                    viewModel.clearPendingMessage()
                                },
                                modifier = Modifier.weight(1f).testTag("dialog_send_sms_btn"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Send SMS", fontSize = 12.sp)
                            }
                            
                            Button(
                                onClick = {
                                    val currentPhone = editedPhone
                                    val currentEmail = editedEmail
                                    val currentSubject = editedSubject
                                    val currentContent = editedContent

                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = android.content.ClipData.newPlainText("Shared Content", "$currentSubject\n\n$currentContent")
                                        clipboard.setPrimaryClip(clip)
                                    } catch (e: Throwable) {}

                                    try {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, currentSubject)
                                            putExtra(Intent.EXTRA_TEXT, "$currentSubject\n\n$currentContent")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        val chooser = Intent.createChooser(shareIntent, "Share message via").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(chooser)
                                        Toast.makeText(context, "Share sheet opened!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Throwable) {
                                        Toast.makeText(context, "Copied content to clipboard!", Toast.LENGTH_LONG).show()
                                    }

                                    val updatedMsg = msg.copy(
                                        customerPhone = currentPhone,
                                        customerEmail = currentEmail,
                                        subject = currentSubject,
                                        content = currentContent
                                    )
                                    viewModel.updateAndMarkMessageAsSent(updatedMsg)
                                    viewModel.clearPendingMessage()
                                },
                                modifier = Modifier.weight(1f).testTag("dialog_share_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", fontSize = 12.sp)
                            }
                        }
                        
                        Button(
                            onClick = {
                                val currentPhone = editedPhone
                                val currentEmail = editedEmail
                                val currentSubject = editedSubject
                                val currentContent = editedContent

                                try {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    val clip = android.content.ClipData.newPlainText("Email Content", "$currentSubject\n\n$currentContent")
                                    clipboard.setPrimaryClip(clip)
                                } catch (e: Throwable) {}

                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:$currentEmail")
                                        putExtra(Intent.EXTRA_SUBJECT, currentSubject)
                                        putExtra(Intent.EXTRA_TEXT, currentContent)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                    Toast.makeText(context, "Email app launched!", Toast.LENGTH_SHORT).show()
                                } catch (e: Throwable) {
                                    try {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, currentSubject)
                                            putExtra(Intent.EXTRA_TEXT, currentContent)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        val chooser = Intent.createChooser(shareIntent, "Send Email via").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(chooser)
                                        Toast.makeText(context, "Share sheet opened!", Toast.LENGTH_SHORT).show()
                                    } catch (ex: Throwable) {
                                        Toast.makeText(context, "Copied content to clipboard!", Toast.LENGTH_LONG).show()
                                    }
                                }

                                val updatedMsg = msg.copy(
                                    customerPhone = currentPhone,
                                    customerEmail = currentEmail,
                                    subject = currentSubject,
                                    content = currentContent
                                )
                                viewModel.updateAndMarkMessageAsSent(updatedMsg)
                                viewModel.clearPendingMessage()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_send_email_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Email Customer", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val currentPhone = editedPhone
                                val currentEmail = editedEmail
                                val currentSubject = editedSubject
                                val currentContent = editedContent

                                val updatedMsg = msg.copy(
                                    customerPhone = currentPhone,
                                    customerEmail = currentEmail,
                                    subject = currentSubject,
                                    content = currentContent
                                )
                                viewModel.updateAndMarkMessageAsSent(updatedMsg)
                                viewModel.clearPendingMessage()
                                Toast.makeText(context, "Simulation Complete! Message marked as SENT.", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_simulate_send_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Simulate sending here", fontSize = 12.sp)
                        }
                        
                        TextButton(
                            onClick = { viewModel.clearPendingMessage() },
                            modifier = Modifier.fillMaxWidth().testTag("dialog_message_dismiss_btn")
                        ) {
                            Text("Dismiss / Stored in Reminders", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                dismissButton = null
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                PermanentDrawerSheet(
                    modifier = Modifier.width(300.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    MainDrawerContent(
                        viewModel = viewModel,
                        companyName = companyName,
                        companyGstin = companyGstin,
                        currentTab = currentTab,
                        onItemSelected = { tab ->
                            if (tab == "logout") {
                                viewModel.logout()
                            } else {
                                viewModel.selectTab(tab)
                            }
                        }
                    )
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column(modifier = Modifier.padding(start = 4.dp)) {
                                Text(
                                    text = "ACTIVE LEDGER",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = companyName,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(onClick = {
                                    scope.launch {
                                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Menu icon Drawer trigger",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        actions = {
                             // Quick Theme Switcher (Light/Dark Mode toggle)
                            IconButton(
                                onClick = { viewModel.toggleDarkMode() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .testTag("btn_topbar_toggle_theme")
                             ) {
                                Text(
                                    text = if (isDarkMode) "☀️" else "🌙",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            // Quick Toggle Currency directly from Top Bar!
                            IconButton(
                                onClick = { viewModel.toggleCurrency() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                             ) {
                                Text(
                                    text = targetCurrency.symbol,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            // Quick Settings Navigation trigger button
                            IconButton(
                                onClick = { viewModel.selectTab("settings") },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .testTag("btn_topbar_go_to_settings")
                             ) {
                                Text(
                                    text = "⚙️",
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ImageCirclePlaceholder(size = 36)
                            Spacer(modifier = Modifier.width(12.dp))
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        CustomBottomNavBar(
                            selectedTab = currentTab,
                            onTabSelected = { viewModel.selectTab(it) }
                        )
                    }
                },
                contentWindowInsets = WindowInsets.safeDrawing,
                modifier = Modifier.weight(1f)
            ) { paddingValues ->
                // Simple animated transition when shifting between tabs
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    when (currentTab) {
                        "dashboard" -> DashboardScreen(viewModel = viewModel)
                        "products" -> ProductsScreen(viewModel = viewModel)
                        "purchases", "sales" -> TransactionsScreen(viewModel = viewModel)
                        "calculator", "reports", "ai" -> ToolsAiHubScreen(viewModel = viewModel)
                        "settings" -> SettingsScreen(
                            viewModel = viewModel,
                            onOpenExcelDb = { showExcelDatabaseDialog = true },
                            onOpenFirebaseSync = { showFirebaseConfigDialog = true },
                            onOpenResetApp = { showResetConfirmationDialog = true }
                        )
                        else -> DashboardScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun MainDrawerContent(
    viewModel: RetailViewModel,
    companyName: String,
    companyGstin: String,
    currentTab: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Drawer Header Profile Section
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 20.dp, top = 16.dp)
        ) {
            ImageCirclePlaceholder(size = 46)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = companyName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "GSTIN: $companyGstin",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(16.dp))

        // Section 1: CORE LEDGER NAVIGATION
        Text(
            text = "CORE LEDGER NAVIGATION",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )

        val coreTabs = listOf(
            Triple("dashboard", "Dashboard Hub", "📊"),
            Triple("products", "Product Inventory", "📦"),
            Triple("sales", "Transactions Ledger", "🧾"),
            Triple("reports", "Tools & AI Suite", "💡")
        )

        coreTabs.forEach { (tabId, label, emoji) ->
            val isSelected = when (tabId) {
                "dashboard" -> currentTab == "dashboard"
                "products" -> currentTab == "products"
                "sales" -> currentTab == "sales" || currentTab == "purchases"
                "reports" -> currentTab == "reports" || currentTab == "ai" || currentTab == "calculator"
                else -> false
            }

            NavigationDrawerItem(
                label = {
                    Text(
                        text = label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                },
                selected = isSelected,
                onClick = { onItemSelected(tabId) },
                icon = { Text(emoji, fontSize = 16.sp) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedContainerColor = Color.Transparent,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .testTag("drawer_item_$tabId")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(16.dp))

        // Section 2: UTILITIES & SECURITY
        Text(
            text = "UTILITIES & SYSTEM SETTINGS",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )

        // Settings option using NavigationDrawerItem
        val isSettingsSelected = currentTab == "settings"
        NavigationDrawerItem(
            label = {
                Text(
                    text = "System Settings Hub",
                    fontWeight = if (isSettingsSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                )
            },
            selected = isSettingsSelected,
            onClick = { onItemSelected("settings") },
            icon = { Text("⚙️", fontSize = 16.sp) },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedContainerColor = Color.Transparent,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag("drawer_settings_row")
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Session & Security
        NavigationDrawerItem(
            label = {
                Text(
                    text = "Logout System Shield",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            },
            selected = false,
            onClick = { onItemSelected("logout") },
            icon = { Text("🚪", fontSize = 16.sp) },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = Color.Transparent,
                unselectedContainerColor = Color.Transparent,
                selectedTextColor = MaterialTheme.colorScheme.error,
                unselectedTextColor = MaterialTheme.colorScheme.error,
                selectedIconColor = MaterialTheme.colorScheme.error,
                unselectedIconColor = MaterialTheme.colorScheme.error
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag("drawer_logout_row")
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Disclaimer context note matching mockups
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "Standard Retail core edition. Active data sync is secured and encrypted via modern Room architecture databases.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun CustomBottomNavBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Persistent custom navbar matching mockup pills and safe insets
    Surface(
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("dashboard", "Dashboard", "📊"),
                Triple("products", "Inventory", "📦"),
                Triple("sales", "Transactions", "🧾"),
                Triple("reports", "Tools & AI", "💡")
            )

            tabs.forEach { (tabId, label, emoji) ->
                val isSelected = when (tabId) {
                    "dashboard" -> selectedTab == "dashboard"
                    "products" -> selectedTab == "products"
                    "sales" -> selectedTab == "sales" || selectedTab == "purchases"
                    "reports" -> selectedTab == "reports" || selectedTab == "ai" || selectedTab == "calculator"
                    else -> false
                }
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(tabId) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    // active pill background indicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer 
                                else Color.Transparent
                            )
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 18.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val textCol = if (isSelected) MaterialTheme.colorScheme.primary 
                                  else MaterialTheme.colorScheme.onSurfaceVariant
                    
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textCol
                    )
                }
            }
        }
    }
}

@Composable
fun ImageCirclePlaceholder(size: Int) {
    // Elegant frame matching our brand Invense logo
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        InvenseLogo(size = size.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCompanyDialog(
    initialName: String,
    initialTagline: String,
    initialAddress: String,
    initialGstin: String,
    initialPhone: String,
    initialEmail: String,
    initialBankAccName: String,
    initialBankName: String,
    initialBankAccNo: String,
    initialBankIfsc: String,
    initialBankBranch: String,
    initialBankUpi: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var tagline by remember { mutableStateOf(initialTagline) }
    var address by remember { mutableStateOf(initialAddress) }
    var gstin by remember { mutableStateOf(initialGstin) }
    var phone by remember { mutableStateOf(initialPhone) }
    var email by remember { mutableStateOf(initialEmail) }
    var bankAccName by remember { mutableStateOf(initialBankAccName) }
    var bankName by remember { mutableStateOf(initialBankName) }
    var bankAccNo by remember { mutableStateOf(initialBankAccNo) }
    var bankIfsc by remember { mutableStateOf(initialBankIfsc) }
    var bankBranch by remember { mutableStateOf(initialBankBranch) }
    var bankUpi by remember { mutableStateOf(initialBankUpi) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Business & Bank Profile",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                Text("BUSINESS METADATA", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Company Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_field")
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Business Tagline / Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_tagline_field")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Corporate Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_phone_field")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Corporate Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_email_field")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Billing Address") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("profile_address_field")
                )
                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it },
                    label = { Text("Company GSTIN / Tax ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_gstin_field")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 5.dp))
                Text("OFFICIAL BANK DETAILS", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = bankAccName,
                    onValueChange = { bankAccName = it },
                    label = { Text("Account Holder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_holder_field")
                )
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_name_field")
                )
                OutlinedTextField(
                    value = bankAccNo,
                    onValueChange = { bankAccNo = it },
                    label = { Text("Account Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_acc_field")
                )
                OutlinedTextField(
                    value = bankIfsc,
                    onValueChange = { bankIfsc = it },
                    label = { Text("IFSC Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_ifsc_field")
                )
                OutlinedTextField(
                    value = bankBranch,
                    onValueChange = { bankBranch = it },
                    label = { Text("Branch Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_branch_field")
                )
                OutlinedTextField(
                    value = bankUpi,
                    onValueChange = { bankUpi = it },
                    label = { Text("Seller Payment UPI ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_bank_upi_field")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, tagline, address, gstin, phone, email, bankAccName, bankName, bankAccNo, bankIfsc, bankBranch, bankUpi)
                    }
                },
                modifier = Modifier.testTag("profile_save_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("profile_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
