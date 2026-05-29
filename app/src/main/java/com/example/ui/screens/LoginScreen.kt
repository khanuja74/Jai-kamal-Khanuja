package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.ui.RetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: RetailViewModel,
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    
    val companyName by viewModel.companyName.collectAsState()
    val companyTagline by viewModel.companyTagline.collectAsState()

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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Enterprise branding icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("💼", fontSize = 40.sp)
            }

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
                            placeholder = { Text("e.g. admin") },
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

                        Spacer(modifier = Modifier.height(20.dp))

                        // Sign In Button
                        Button(
                            onClick = {
                                val success = viewModel.login(username, password)
                                if (!success) {
                                    isError = true
                                    errorMessage = "❌ Invalid username or passcode. Try again."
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
                                    else -> {
                                        val success = viewModel.registerUser(trimmedUser, password)
                                        if (success) {
                                            isSignUpMode = false
                                            successMessage = "🎉 Account successfully registered! You can now log in."
                                            confirmPassword = ""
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
                    Text("💡", fontSize = 18.sp, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        text = "For demo validation, use local preset login credentials:\nUsername: admin  |  Passcode: admin",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

object BoxStrokeHelper {
    @Composable
    fun borderStroke(color: Color): androidx.compose.foundation.BorderStroke {
        return androidx.compose.foundation.BorderStroke(1.dp, color)
    }
}
