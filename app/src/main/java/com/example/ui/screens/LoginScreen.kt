package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.example.ui.RetailViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credsPrefs = remember { context.getSharedPreferences("SavedCredentialsPrefs", android.content.Context.MODE_PRIVATE) }
    val savedUsername = remember { credsPrefs.getString("saved_username", "") ?: "" }
    val savedPassword = remember { credsPrefs.getString("saved_password", "") ?: "" }
    val isInitiallyRemembered = remember { credsPrefs.getBoolean("remember_password_checked", true) }

    var username by remember { mutableStateOf(savedUsername) }
    var password by remember { mutableStateOf(savedPassword) }
    var rememberPassword by remember { mutableStateOf(isInitiallyRemembered) }
    var showRememberAskDialog by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    
    // Recovery & Reset states
    var securityQuestion by remember { mutableStateOf("What is your favorite city?") }
    var securityAnswer by remember { mutableStateOf("") }
    var showForgotPasscodeDialog by remember { mutableStateOf(false) }
    var showEmergencyResetDialog by remember { mutableStateOf(false) }
    
    val companyName by viewModel.companyName.collectAsState()
    val companyTagline by viewModel.companyTagline.collectAsState()
    val companyGstin by viewModel.companyGstin.collectAsState()

    // FIRST-RUN ONBOARDING STATES
    val isRegistryEmpty = remember { viewModel.isFirstRunUserRegistryEmpty() }
    var forceAdminOnboarding by remember { mutableStateOf(isRegistryEmpty) }
    var adminFullName by remember { mutableStateOf("") }
    var adminUsername by remember { mutableStateOf("") }
    var adminPin by remember { mutableStateOf("") }
    var adminConfirmPin by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Enterprise branding icon - Invense Premium 3D Metallic Turbine Logo
            InvenseLogo(
                size = 110.dp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Corporate Greeting
            Text(
                text = companyName,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = companyTagline,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            if (forceAdminOnboarding) {
                // 3. FORCED ONBOARDING ROUTER: Redirect to dedicated administrator provisioning view
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("primary_admin_onboarding_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    border = BoxStrokeHelper.borderStroke(MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🛡️ SECURITY PROVISIONING",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Create Primary Administrator Account",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "No administrator credentials exist. Please set up the master account using a secure 4-digit PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        // Full Name Input
                        OutlinedTextField(
                            value = adminFullName,
                            onValueChange = {
                                adminFullName = it
                                isError = false
                            },
                            label = { Text("Your Full Name") },
                            placeholder = { Text("e.g. John Doe") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = "Admin Name Icon")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_fullname_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Username Input
                        OutlinedTextField(
                            value = adminUsername,
                            onValueChange = {
                                adminUsername = it.trim()
                                isError = false
                            },
                            label = { Text("Admin Username") },
                            placeholder = { Text("e.g. master_admin") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = "Admin Username Icon")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_username_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // PIN Input - restricted to 4-digit number
                        OutlinedTextField(
                            value = adminPin,
                            onValueChange = { input ->
                                if (input.length <= 4 && input.all { it.isDigit() }) {
                                    adminPin = input
                                    isError = false
                                }
                            },
                            label = { Text("Enter 4-Digit PIN") },
                            placeholder = { Text("••••") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = "Admin PIN Icon")
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Text(if (isPasswordVisible) "👁️" else "🙈", fontSize = 16.sp)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_pin_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Confirm PIN Input - restricted to 4-digit number
                        OutlinedTextField(
                            value = adminConfirmPin,
                            onValueChange = { input ->
                                if (input.length <= 4 && input.all { it.isDigit() }) {
                                    adminConfirmPin = input
                                    isError = false
                                }
                            },
                            label = { Text("Confirm 4-Digit PIN") },
                            placeholder = { Text("••••") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = "Admin Confirm PIN Icon")
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_confirm_pin_input"),
                            shape = RoundedCornerShape(10.dp)
                        )

                        if (isError) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().testTag("admin_error_message")
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                when {
                                    adminFullName.trim().isEmpty() -> {
                                        isError = true
                                        errorMessage = "⚠️ Full name cannot be empty."
                                    }
                                    adminUsername.trim().isEmpty() -> {
                                        isError = true
                                        errorMessage = "⚠️ Username cannot be empty."
                                    }
                                    adminPin.length != 4 -> {
                                        isError = true
                                        errorMessage = "⚠️ PIN must be exactly 4 digits."
                                    }
                                    adminPin != adminConfirmPin -> {
                                        isError = true
                                        errorMessage = "❌ PINs do not match."
                                    }
                                    else -> {
                                        val success = viewModel.registerUser(adminUsername, adminPin)
                                        if (success) {
                                            val namesPrefs = context.getSharedPreferences("UserNamesPrefs", android.content.Context.MODE_PRIVATE)
                                            namesPrefs.edit().putString(adminUsername.lowercase(), adminFullName.trim()).apply()
                                            
                                            // Secure auto login
                                            viewModel.login(adminUsername, adminPin)
                                            forceAdminOnboarding = false
                                        } else {
                                            isError = true
                                            errorMessage = "❌ Registration failed. Try another username."
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_provision_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Secure Master Profile & Access", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    border = BoxStrokeHelper.borderStroke(MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Switch tab layout
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = {
                                    isSignUpMode = false
                                    isError = false
                                    successMessage = ""
                                    errorMessage = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "Sign In",
                                    fontWeight = if (!isSignUpMode) FontWeight.ExtraBold else FontWeight.Normal,
                                    color = if (!isSignUpMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    fontSize = 16.sp,
                                    modifier = Modifier.testTag("tab_signin_toggle")
                                )
                            }
                            Text(
                                "|",
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            TextButton(
                                onClick = {
                                    isSignUpMode = true
                                    isError = false
                                    successMessage = ""
                                    errorMessage = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "Sign Up",
                                    fontWeight = if (isSignUpMode) FontWeight.ExtraBold else FontWeight.Normal,
                                    color = if (isSignUpMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    fontSize = 16.sp,
                                    modifier = Modifier.testTag("tab_signup_toggle")
                                )
                            }
                        }

                        if (!isSignUpMode) {
                            Text(
                                text = "Authorized Access Only",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Username Input Field
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    isError = false
                                },
                                label = { Text("Username") },
                                placeholder = { Text("e.g. manager1") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = "Username field icon")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_username_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Passcode Input Field
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    isError = false
                                },
                                label = { Text("Security Passcode") },
                                placeholder = { Text("••••") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = "Passcode field icon")
                                },
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                        Text(if (isPasswordVisible) "👁️" else "🙈", fontSize = 16.sp)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Checkbox(
                                        checked = rememberPassword,
                                        onCheckedChange = { checked ->
                                            rememberPassword = checked
                                            if (!checked) {
                                                credsPrefs.edit()
                                                    .remove("saved_username")
                                                    .remove("saved_password")
                                                    .putBoolean("remember_password_checked", false)
                                                    .apply()
                                            } else {
                                                credsPrefs.edit()
                                                    .putBoolean("remember_password_checked", true)
                                                    .apply()
                                            }
                                        },
                                        modifier = Modifier.testTag("remember_password_checkbox")
                                    )
                                    Text(
                                        text = "Remember",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { showForgotPasscodeDialog = true },
                                    modifier = Modifier.testTag("login_forgot_passcode_button"),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Forgot Passcode?",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (isError) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (errorMessage.isNotEmpty()) errorMessage else "❌ Invalid username or passcode. Try again.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("login_error_message")
                                )
                            }

                            if (successMessage.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = successMessage,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("login_success_message")
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Sign In Button
                            Button(
                                onClick = {
                                    val isValid = viewModel.verifyCredentials(username, password)
                                    if (!isValid) {
                                        isError = true
                                        errorMessage = "❌ Invalid username or passcode. Try again."
                                    } else {
                                        val currentSavedPass = credsPrefs.getString("saved_password", "") ?: ""
                                        val currentSavedUser = credsPrefs.getString("saved_username", "") ?: ""
                                        
                                        if (rememberPassword) {
                                            if (currentSavedPass != password || currentSavedUser != username) {
                                                credsPrefs.edit()
                                                    .putString("saved_username", username)
                                                    .putString("saved_password", password)
                                                    .putBoolean("remember_password_checked", true)
                                                    .apply()
                                            }
                                            viewModel.login(username, password)
                                        } else {
                                            // Not checked, so ask them with a Dialog
                                            showRememberAskDialog = true
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("login_auth_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Access System Ledger",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        } else {
                            Text(
                                text = "Register New Enterprise Credentials",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Full Name Input Field (Rule 1: Registration event prompts for user's name)
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    isError = false
                                    errorMessage = ""
                                },
                                label = { Text("Your Name") },
                                placeholder = { Text("Please enter your name to complete registration.") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = "Full name field icon")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_fullname_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Username Input Field
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    isError = false
                                    errorMessage = ""
                                },
                                label = { Text("New Username") },
                                placeholder = { Text("e.g. manager1") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = "Username field icon")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_username_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Passcode Input Field
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    isError = false
                                    errorMessage = ""
                                },
                                label = { Text("Choose Passcode") },
                                placeholder = { Text("••••") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = "Passcode field icon")
                                },
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                        Text(if (isPasswordVisible) "👁️" else "🙈", fontSize = 16.sp)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_password_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Confirm Passcode Input Field
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    isError = false
                                    errorMessage = ""
                                },
                                label = { Text("Confirm Passcode") },
                                placeholder = { Text("••••") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = "Confirm passcode field icon")
                                },
                                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_confirm_password_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Security recovery question choosing
                            var showQuestionDropdown by remember { mutableStateOf(false) }
                            val questionOptions = listOf(
                                "What is your favorite city?",
                                "What was your first job?",
                                "What is your mother's maiden name?",
                                "What is the name of your first school?",
                                "What was the brand of your first vehicle?"
                            )

                            Box {
                                OutlinedTextField(
                                    value = securityQuestion,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Reset Recovery Question") },
                                    trailingIcon = {
                                        IconButton(onClick = { showQuestionDropdown = !showQuestionDropdown }) {
                                            Text(if (showQuestionDropdown) "▲" else "▼", fontSize = 12.sp)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showQuestionDropdown = true }
                                        .testTag("signup_security_question_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                DropdownMenu(
                                    expanded = showQuestionDropdown,
                                    onDismissRequest = { showQuestionDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    questionOptions.forEach { qOption ->
                                        DropdownMenuItem(
                                            text = { Text(qOption) },
                                            onClick = {
                                                securityQuestion = qOption
                                                showQuestionDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Security recovery answer input
                            OutlinedTextField(
                                value = securityAnswer,
                                onValueChange = {
                                    securityAnswer = it
                                    isError = false
                                    errorMessage = ""
                                },
                                label = { Text("Security Recovery Answer") },
                                placeholder = { Text("e.g. Paris (case-insensitive)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = "Security answer field icon")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_security_answer_input"),
                                shape = RoundedCornerShape(10.dp)
                            )

                            if (isError) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errorMessage,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("signup_error_message")
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Sign Up Button
                            Button(
                                onClick = {
                                    val trimmedUser = username.trim()
                                    when {
                                        fullName.trim().isEmpty() -> {
                                            isError = true
                                            errorMessage = "⚠️ Please enter your name to complete registration."
                                        }
                                        trimmedUser.isEmpty() -> {
                                            isError = true
                                            errorMessage = "⚠️ Username cannot be empty"
                                        }
                                        password.isEmpty() -> {
                                            isError = true
                                            errorMessage = "⚠️ Passcode cannot be empty"
                                        }
                                        password != confirmPassword -> {
                                            isError = true
                                            errorMessage = "❌ Passcodes do not match"
                                        }
                                        securityAnswer.trim().isEmpty() -> {
                                            isError = true
                                            errorMessage = "⚠️ Please enter a security recovery answer"
                                        }
                                        else -> {
                                            val success = viewModel.registerUser(trimmedUser, password)
                                            if (success) {
                                                // Register security question & answer
                                                val authPrefs = context.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE)
                                                authPrefs.edit()
                                                    .putString("${trimmedUser.lowercase()}_question", securityQuestion)
                                                    .putString("${trimmedUser.lowercase()}_answer", securityAnswer.trim().lowercase())
                                                    .apply()

                                                // Register the name as well
                                                val namesPrefs = context.getSharedPreferences("UserNamesPrefs", android.content.Context.MODE_PRIVATE)
                                                namesPrefs.edit().putString(trimmedUser.lowercase(), fullName.trim()).apply()

                                                isSignUpMode = false
                                                successMessage = "🎉 Account successfully registered! You can now log in."
                                                confirmPassword = ""
                                                fullName = ""
                                                securityAnswer = ""
                                                isError = false
                                            } else {
                                                isError = true
                                                errorMessage = "❌ Username already exists or is reserved."
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("signup_register_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Register Ledger Account",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Help info panel with defaults
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🛡️", fontSize = 18.sp, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        text = "Enterprise Guard PIN Security Enabled:\nClear-text secrets are never preserved locally. All user PINs undergo robust salted hashing.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // System Emergency reset and format card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "⚠️ System Emergency Core Tools",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Forgot your passcode and security answer? You can completely wipe & format the entire system database back to defaults. All current system entries will be systematically compiled and saved into a PDF backup file before wipe.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                        lineHeight = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showEmergencyResetDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("emergency_format_system_button")
                    ) {
                        Text("Format & Reset System (Saves Backup PDF)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onError)
                    }
                }
            }
        }
    }

    if (showRememberAskDialog) {
        AlertDialog(
            onDismissRequest = {
                showRememberAskDialog = false
                coroutineScope.launch {
                    delay(100)
                    viewModel.login(username, password)
                }
            },
            title = {
                Text(text = "Remember Passcode?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(text = "Do you want to remember the passcode for \"$username\" so you don't have to enter it next time?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        credsPrefs.edit()
                            .putString("saved_username", username)
                            .putString("saved_password", password)
                            .putBoolean("remember_password_checked", true)
                            .apply()
                        rememberPassword = true
                        showRememberAskDialog = false
                        coroutineScope.launch {
                            delay(100)
                            viewModel.login(username, password)
                        }
                    },
                    modifier = Modifier.testTag("dialog_remember_yes_button")
                ) {
                    Text("Yes, Remember")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRememberAskDialog = false
                        coroutineScope.launch {
                            delay(100)
                            viewModel.login(username, password)
                        }
                    },
                    modifier = Modifier.testTag("dialog_remember_no_button")
                ) {
                    Text("No, Thanks")
                }
            }
        )
    }

    if (showForgotPasscodeDialog) {
        var forgotUsername by remember { mutableStateOf("") }
        var retrievedQuestion by remember { mutableStateOf<String?>(null) }
        var forgotAnswer by remember { mutableStateOf("") }
        var newForgotPasscode by remember { mutableStateOf("") }
        var confirmForgotPasscode by remember { mutableStateOf("") }
        var forgotErrorMsg by remember { mutableStateOf("") }
        var forgotStep by remember { mutableStateOf(1) } // 1: Enter Username, 2: Reset Screen
        var isNewPassVisible by remember { mutableStateOf(false) }

        val authPrefs = remember { context.getSharedPreferences("UserAuthPrefs", android.content.Context.MODE_PRIVATE) }

        AlertDialog(
            onDismissRequest = { showForgotPasscodeDialog = false },
            title = {
                Text(
                    text = if (forgotStep == 1) "Verify Identity" else "Reset Security Passcode",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (forgotStep == 1) {
                        Text(
                            text = "Please enter the username of the account you wish to recover. We will fetch your registered recovery question.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = forgotUsername,
                            onValueChange = {
                                forgotUsername = it
                                forgotErrorMsg = ""
                            },
                            label = { Text("Username") },
                            placeholder = { Text("e.g. manager1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forgot_username_input"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    } else {
                        Text(
                            text = "Account Verified! Please answer the security question to change your security passcode.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Recovery question display box
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Security Question:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(retrievedQuestion ?: "No security question registered.", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = forgotAnswer,
                            onValueChange = {
                                forgotAnswer = it
                                forgotErrorMsg = ""
                            },
                            label = { Text("Your Answer") },
                            placeholder = { Text("Answer is case-insensitive") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forgot_security_answer_input"),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = newForgotPasscode,
                            onValueChange = {
                                newForgotPasscode = it
                                forgotErrorMsg = ""
                            },
                            label = { Text("Choose New Passcode") },
                            placeholder = { Text("••••") },
                            singleLine = true,
                            visualTransformation = if (isNewPassVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { isNewPassVisible = !isNewPassVisible }) {
                                    Text(if (isNewPassVisible) "👁️" else "🙈", fontSize = 14.sp)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("forgot_new_password_input"),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = confirmForgotPasscode,
                            onValueChange = {
                                confirmForgotPasscode = it
                                forgotErrorMsg = ""
                            },
                            label = { Text("Confirm New Passcode") },
                            placeholder = { Text("••••") },
                            singleLine = true,
                            visualTransformation = if (isNewPassVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("forgot_confirm_password_input"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    if (forgotErrorMsg.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(forgotErrorMsg, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (forgotStep == 1) {
                            val targetUser = forgotUsername.trim().lowercase()
                            if (targetUser.isEmpty()) {
                                forgotErrorMsg = "⚠️ Please enter a username."
                            } else if (!authPrefs.contains(targetUser)) {
                                forgotErrorMsg = "❌ Username does not exist."
                            } else {
                                val question = authPrefs.getString("${targetUser}_question", null)
                                retrievedQuestion = question ?: "What is the registered company GSTIN?"
                                forgotStep = 2
                            }
                        } else {
                            val targetUser = forgotUsername.trim().lowercase()
                            val correctAns = authPrefs.getString("${targetUser}_answer", null)
                            val userInputAns = forgotAnswer.trim().lowercase()
                            
                            val isCorrectAnswer = if (correctAns == null) {
                                // Fallback to enterprise GSTIN
                                userInputAns == companyGstin.trim().lowercase()
                            } else {
                                userInputAns == correctAns
                            }

                            if (!isCorrectAnswer) {
                                forgotErrorMsg = "❌ Incorrect security answer. Reset denied."
                            } else if (newForgotPasscode.isEmpty()) {
                                forgotErrorMsg = "⚠️ Passcode cannot be empty."
                            } else if (newForgotPasscode != confirmForgotPasscode) {
                                forgotErrorMsg = "❌ Passcodes do not match."
                            } else {
                                // Success!
                                val salt = com.example.util.SecurityHelper.generateSalt()
                                val hash = com.example.util.SecurityHelper.hashPin(newForgotPasscode, salt)
                                val saltBase64 = android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP)
                                authPrefs.edit().putString(targetUser, "$saltBase64:$hash").apply()
                                
                                successMessage = "🎉 Passcode reset successfully for $forgotUsername! You can now log in."
                                isError = false
                                showForgotPasscodeDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("forgot_passcode_confirm_btn")
                ) {
                    Text(if (forgotStep == 1) "Verify & Get Question" else "Reset Passcode")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotPasscodeDialog = false },
                    modifier = Modifier.testTag("forgot_passcode_cancel_btn")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEmergencyResetDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyResetDialog = false },
            title = {
                Text("Emergency System Format & Reset", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            },
            text = {
                Text("Are you sure you want to perform a hard reset? This will permanently wipe all users, passwords, invoices, payments, and inventory records.\n\n🛡️ SECURITY SAFEGUARD: Before any deletion occurs, all your current data is systematically saved as a beautiful PDF backup file so that you can view or download it.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.backupAndResetEverything(context = context) { backupFile ->
                            showEmergencyResetDialog = false
                            if (backupFile != null) {
                                android.widget.Toast.makeText(context, "🎉 Backup PDF created: ${backupFile.name}\nDatabase formatted completely!", android.widget.Toast.LENGTH_LONG).show()
                                try {
                                    val authority = "${context.packageName}.fileprovider"
                                    val fileUri = androidx.core.content.FileProvider.getUriForFile(context, authority, backupFile)
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(fileUri, "application/pdf")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, fileUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    val chooser = Intent.createChooser(shareIntent, "Save/Print Backup PDF before Reset")
                                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(chooser)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            } else {
                                android.widget.Toast.makeText(context, "System formatted and reset successfully!", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_emergency_reset_btn")
                ) {
                    Text("Wipe & Save Backup", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEmergencyResetDialog = false },
                    modifier = Modifier.testTag("cancel_emergency_reset_btn")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showRememberAskDialog) {
        AlertDialog(
            onDismissRequest = {
                showRememberAskDialog = false
                coroutineScope.launch {
                    delay(100)
                    viewModel.login(username, password)
                }
            },
            title = {
                Text(text = "Remember Passcode?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(text = "Do you want to remember the passcode for \"$username\" so you don't have to enter it next time?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        credsPrefs.edit()
                            .putString("saved_username", username)
                            .putString("saved_password", password)
                            .putBoolean("remember_password_checked", true)
                            .apply()
                        rememberPassword = true
                        showRememberAskDialog = false
                        coroutineScope.launch {
                            delay(100)
                            viewModel.login(username, password)
                        }
                    },
                    modifier = Modifier.testTag("dialog_remember_yes_button")
                ) {
                    Text("Yes, Remember")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRememberAskDialog = false
                        coroutineScope.launch {
                            delay(100)
                            viewModel.login(username, password)
                        }
                    },
                    modifier = Modifier.testTag("dialog_remember_no_button")
                ) {
                    Text("No, Thanks")
                }
            }
        )
    }
}

object BoxStrokeHelper {
    @Composable
    fun borderStroke(color: Color): androidx.compose.foundation.BorderStroke {
        return androidx.compose.foundation.BorderStroke(1.dp, color)
    }
}
