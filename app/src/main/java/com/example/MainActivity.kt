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
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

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
            
            MyApplicationTheme(darkTheme = isDarkMode, fontScale = appFontScale) {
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
    val currentTab by viewModel.currentTab.collectAsState()
    val isUsd by viewModel.isUsd.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val fontScale by viewModel.appFontScale.collectAsState()
    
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
    var replaceDatabaseOnImport by remember { mutableStateOf(false) }
    var showImportResultDialog by remember { mutableStateOf(false) }
    var importResultMessage by remember { mutableStateOf("") }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val pickExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val contentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(it)
                val xmlContent = inputStream?.bufferedReader()?.use { reader -> reader.readText() }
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
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // Drawer Header Profile Section
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 24.dp, top = 20.dp)
                    ) {
                        ImageCirclePlaceholder(size = 50)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = companyName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "GSTIN: $companyGstin",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "UTILITIES & SYSTEM SETTINGS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Edit Business Profile row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                scope.launch { drawerState.close() }
                                showEditProfileDialog = true 
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🏢", fontSize = 18.sp, modifier = Modifier.testTag("drawer_edit_profile_icon"))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Edit Corporate Profile", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.testTag("drawer_edit_profile_label"))
                    }

                    // Dark Mode Toggle row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.toggleDarkMode() }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🌙", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Dark Visual Theme", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.toggleDarkMode() }
                        )
                    }

                    // Currency Switch row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.toggleCurrency() }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("💵", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Currency Value Type", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isUsd) "USD ($)" else "INR (₹)",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val appFontScaleMultiplier by viewModel.appFontScale.collectAsState()
                    var localSliderValue by remember { mutableStateOf(appFontScaleMultiplier) }
                    val fontScalePct = (localSliderValue * 100).toInt()

                    // Sync local state only when ViewModel's scale changes externally (e.g. on click of 'Reset Default')
                    LaunchedEffect(appFontScaleMultiplier) {
                        if (Math.abs(localSliderValue - appFontScaleMultiplier) > 0.01f) {
                            localSliderValue = appFontScaleMultiplier
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔤", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Font Scale Adjuster",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$fontScalePct%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Slider(
                                value = localSliderValue,
                                onValueChange = { localSliderValue = it },
                                valueRange = 0.8f..1.5f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .testTag("font_scale_slider"),
                                onValueChangeFinished = {
                                    viewModel.updateFontScale(localSliderValue)
                                    viewModel.persistFontScale(localSliderValue)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                            
                            Spacer(modifier = Modifier.height(2.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "80%",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { viewModel.resetFontScale() },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .height(24.dp)
                                        .testTag("font_scale_reset_btn"),
                                ) {
                                    Text(
                                        text = "Reset Default",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "150%",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Excel Database Center row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                scope.launch { drawerState.close() }
                                showExcelDatabaseDialog = true 
                            }
                            .padding(12.dp)
                            .testTag("drawer_excel_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📁", fontSize = 18.sp, modifier = Modifier.testTag("drawer_excel_icon"))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Excel Database Center", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("drawer_excel_label"))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Reset App to Nil (Fresh Start) row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                scope.launch { drawerState.close() }
                                showResetConfirmationDialog = true 
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🗑️", fontSize = 18.sp, modifier = Modifier.testTag("drawer_reset_icon"))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Reset App to Nil", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("drawer_reset_label"))
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    
                    // Disclaimer context note matching mockups
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Standard Retail core edition. Active data sync is secured and encrypted via modern Room architecture databases.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))

                    // Corporate System Logout Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { 
                                scope.launch { drawerState.close() }
                                viewModel.logout() 
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🚪", fontSize = 18.sp, modifier = Modifier.testTag("drawer_logout_icon"))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Logout System Shield", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("drawer_logout_label"))
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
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

        if (showResetConfirmationDialog) {
            AlertDialog(
                onDismissRequest = { showResetConfirmationDialog = false },
                title = {
                    Text("Reset App to Nil?", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text("This will permanently delete all custom products, clients, logs, vendors, accounts, invoices, and settings. The app will restart completely blank, allowing you to start fresh with a clean start.")
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.resetAppToNil()
                            showResetConfirmationDialog = false
                        },
                        modifier = Modifier.testTag("confirm_reset_button")
                    ) {
                        Text("Yes, Reset Everything", color = MaterialTheme.colorScheme.onError)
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
                                        pickExcelLauncher.launch("*/*")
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
                                val chooser = Intent.createChooser(intent, "Share PDF Database")
                                context.startActivity(chooser)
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
                    },
                    actions = {
                        // Quick Toggle Currency directly from Top Bar!
                        IconButton(
                            onClick = { viewModel.toggleCurrency() },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Text(
                                text = if (isUsd) "$" else "₹",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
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
                CustomBottomNavBar(
                    selectedTab = currentTab,
                    onTabSelected = { viewModel.selectTab(it) }
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.fillMaxSize()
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
                    "purchases" -> PurchaseScreen(viewModel = viewModel)
                    "sales" -> SalesScreen(viewModel = viewModel)
                    "calculator" -> GstCalculatorScreen(viewModel = viewModel)
                    "reports" -> CustomersScreen(viewModel = viewModel)
                    "ai" -> AiInsightsScreen(viewModel = viewModel)
                }
            }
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
                Pair("dashboard", "Dashboard"),
                Pair("products", "Products"),
                Pair("purchases", "Purchases"),
                Pair("sales", "Sales"),
                Pair("calculator", "GST Calc"),
                Pair("reports", "Reports"),
                Pair("ai", "AI")
            )

            tabs.forEach { (tabId, label) ->
                val isSelected = selectedTab == tabId
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(tabId) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    // active pill background indicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer 
                                else Color.Transparent
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emoji = when (tabId) {
                            "dashboard" -> "📊"
                            "products" -> "📦"
                            "purchases" -> "🛍️"
                            "sales" -> "💵"
                            "calculator" -> "🧮"
                            "reports" -> "👥"
                            "ai" -> "🤖"
                            else -> "🔘"
                        }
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
    // Custom Avatar Circle Placeholder with corporate style portrait
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text("💼", fontSize = (size * 0.5).sp)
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
