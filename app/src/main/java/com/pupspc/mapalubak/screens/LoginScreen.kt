package com.pupspc.mapalubak.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import com.pupspc.mapalubak.data.FirestoreManager
import com.pupspc.mapalubak.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var rememberMe by remember { mutableStateOf(false) }
    
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }
    
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("mapalubak_prefs", Context.MODE_PRIVATE)
    
    val coroutineScope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        val rememberMeEnabled = prefs.getBoolean("remember_me", false)
        val loginTime = prefs.getLong("login_time", 0L)
        
        if (FirebaseAuth.getInstance().currentUser != null) {
            if (rememberMeEnabled) {
                // Check if session is within 3 days (3 * 24 * 60 * 60 * 1000 ms)
                if (System.currentTimeMillis() - loginTime < 259200000L) {
                    onLoginClick()
                } else {
                    // Session expired
                    FirebaseAuth.getInstance().signOut()
                }
            } else {
                // Did not check 'remember me', so do not persist session across app restarts
                FirebaseAuth.getInstance().signOut()
            }
        }
    }
    
    val isFormValid = username.isNotBlank() && password.isNotBlank()

    // Dynamic theme colors for seamless Dark/Light mode support
    val backgroundColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val insetColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 40.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper Content: Header & Fields
        Column {
            Text(
                text = "WELCOME BACK",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = mutedColor
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Welcome back,\nrider.",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                lineHeight = 36.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Sign in to resume your road-quality sessions and synced rides.",
                fontSize = 14.sp,
                color = mutedColor,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Username / Email Field
            Text(
                text = "USERNAME OR EMAIL",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = mutedColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = insetColor,
                    unfocusedContainerColor = insetColor,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Password Field
            Text(
                text = "PASSWORD",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = mutedColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = insetColor,
                    unfocusedContainerColor = insetColor,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = mutedColor
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Remember Me & Forgot Password Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { rememberMe = !rememberMe }
                        .padding(end = 8.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        modifier = Modifier.size(20.dp),
                        colors = CheckboxDefaults.colors(
                            checkedColor = primaryColor,
                            uncheckedColor = mutedColor,
                            checkmarkColor = onPrimaryColor
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remember me",
                        fontSize = 13.sp,
                        color = mutedColor
                    )
                }

                Text(
                    text = "Forgot password?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = mutedColor,
                    modifier = Modifier
                        .clickable { showForgotPasswordDialog = true }
                        .padding(vertical = 8.dp)
                )
            }
        }

        // Bottom Content: Log In Button & Registration Link
        Column(
            modifier = Modifier.padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Button(
                onClick = {
                    if (isFormValid) {
                        isLoading = true
                        errorMessage = null
                        
                        coroutineScope.launch {
                            var emailToUse = username.trim()
                            
                            // If it doesn't contain an @, assume it's a username and fetch the mapped email
                            if (!emailToUse.contains("@")) {
                                val fetchedEmail = FirestoreManager.getEmailForUsername(emailToUse)
                                if (fetchedEmail != null && fetchedEmail.isNotBlank()) {
                                    emailToUse = fetchedEmail
                                } else {
                                    isLoading = false
                                    errorMessage = "Username '$emailToUse' not found in database."
                                    return@launch
                                }
                            }
                            
                            FirebaseAuth.getInstance()
                                .signInWithEmailAndPassword(emailToUse, password)
                                .addOnCompleteListener { task ->
                                    isLoading = false
                                    if (task.isSuccessful) {
                                        prefs.edit()
                                            .putBoolean("remember_me", rememberMe)
                                            .putLong("login_time", System.currentTimeMillis())
                                            .apply()
                                        onLoginClick()
                                    } else {
                                        errorMessage = task.exception?.localizedMessage ?: "Login failed"
                                    }
                                }
                        }
                    }
                },
                enabled = isFormValid && !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFormValid) primaryColor else insetColor,
                    contentColor = onPrimaryColor,
                    disabledContainerColor = insetColor,
                    disabledContentColor = mutedColor
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = onPrimaryColor,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Log In",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New to the road network? ",
                    fontSize = 12.5.sp,
                    color = mutedColor
                )
                Text(
                    text = "Create account",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.clickable { onCreateAccountClick() }
                )
            }
        }
    }
    
    // --- Forgot Password Dialog ---
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = {
                Text(
                    text = "Reset Password",
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            },
            text = {
                Column {
                    Text("Enter your email address to receive a password reset link.", color = mutedColor, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = insetColor,
                            unfocusedContainerColor = insetColor,
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (resetEmailInput.isNotBlank()) {
                            FirebaseAuth.getInstance().sendPasswordResetEmail(resetEmailInput.trim())
                            showForgotPasswordDialog = false
                            errorMessage = "Password reset email sent (if account exists)"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor)
                ) {
                    Text("Send Email", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel", color = mutedColor)
                }
            },
            containerColor = backgroundColor
        )
    }
}