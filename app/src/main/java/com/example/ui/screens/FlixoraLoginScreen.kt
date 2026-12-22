package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlixoraAuthRepository
import com.example.data.FlixoraAuthState
import com.example.ui.components.FlixoraWordmark
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraSuccess
import kotlinx.coroutines.launch

private enum class AuthMode {
    LOGIN, SIGNUP, VERIFY_SIGNUP_OTP, FORGOT_PASSWORD, RESET_PASSWORD_OTP
}

@Composable
fun FlixoraLoginScreen(
    onAuthenticated: (FlixoraAuthState) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = FlixoraGold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
        focusedTextColor = FlixoraMainText,
        unfocusedTextColor = FlixoraMainText,
        focusedLabelColor = FlixoraGoldLightOrDefault,
        unfocusedLabelColor = FlixoraMutedText,
        cursorColor = FlixoraGoldBright,
        focusedContainerColor = Color(0x99121212),
        unfocusedContainerColor = Color(0x88101010)
    )

    Box(modifier = Modifier.fillMaxSize().background(FlixoraBackground)) {
        Image(
            painter = painterResource(R.drawable.login_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB3080808),
                            Color(0xCC080808),
                            Color(0xF5080808)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.flixora_logo),
                contentDescription = "Flixora logo",
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(BorderStroke(1.dp, FlixoraGold.copy(alpha = 0.6f)), RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(14.dp))
            FlixoraWordmark(fontSize = 36.sp)
            Text(
                text = "Stream Movies, Series, Anime & Dramas",
                color = FlixoraMutedText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xC8141414))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when (mode) {
                        AuthMode.LOGIN -> "Welcome Back"
                        AuthMode.SIGNUP -> "Create Account"
                        AuthMode.VERIFY_SIGNUP_OTP -> "Verify Email Code"
                        AuthMode.FORGOT_PASSWORD -> "Reset Password"
                        AuthMode.RESET_PASSWORD_OTP -> "Enter Recovery Code"
                    },
                    color = FlixoraMainText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                if (mode == AuthMode.SIGNUP) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Display Name") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = FlixoraGold) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_username_input")
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = FlixoraGold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                )

                if (mode == AuthMode.VERIFY_SIGNUP_OTP || mode == AuthMode.RESET_PASSWORD_OTP) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it },
                        label = { Text("Verification Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_otp_input")
                    )
                }

                if (mode == AuthMode.LOGIN || mode == AuthMode.SIGNUP || mode == AuthMode.RESET_PASSWORD_OTP) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(if (mode == AuthMode.RESET_PASSWORD_OTP) "New Password" else "Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = FlixoraGold) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password",
                                    tint = FlixoraMutedText
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                    )
                }

                AnimatedVisibility(visible = errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = FlixoraError,
                        fontSize = 12.sp
                    )
                }
                AnimatedVisibility(visible = infoMsg != null) {
                    Text(
                        text = infoMsg.orEmpty(),
                        color = FlixoraSuccess,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        errorMsg = null
                        infoMsg = null
                        loading = true
                        scope.launch {
                            when (mode) {
                                AuthMode.LOGIN -> {
                                    FlixoraAuthRepository.login(context, email, password)
                                        .onSuccess { onAuthenticated(it) }
                                        .onFailure { errorMsg = it.message ?: "Login failed" }
                                }
                                AuthMode.SIGNUP -> {
                                    FlixoraAuthRepository.signUp(email, password, username)
                                        .onSuccess {
                                            infoMsg = "Verification code sent to your email."
                                            mode = AuthMode.VERIFY_SIGNUP_OTP
                                        }
                                        .onFailure { errorMsg = it.message ?: "Sign up failed" }
                                }
                                AuthMode.VERIFY_SIGNUP_OTP -> {
                                    FlixoraAuthRepository.verifySignupOtp(context, email, otpCode)
                                        .onSuccess { onAuthenticated(it) }
                                        .onFailure { errorMsg = it.message ?: "Invalid verification code" }
                                }
                                AuthMode.FORGOT_PASSWORD -> {
                                    FlixoraAuthRepository.sendPasswordResetOtp(email)
                                        .onSuccess {
                                            infoMsg = "Recovery code sent to your email."
                                            mode = AuthMode.RESET_PASSWORD_OTP
                                        }
                                        .onFailure { errorMsg = it.message ?: "Could not send code" }
                                }
                                AuthMode.RESET_PASSWORD_OTP -> {
                                    FlixoraAuthRepository.verifyPasswordResetAndUpdate(email, otpCode, password)
                                        .onSuccess {
                                            infoMsg = "Password updated. Sign in with your new password."
                                            mode = AuthMode.LOGIN
                                        }
                                        .onFailure { errorMsg = it.message ?: "Reset failed" }
                                }
                            }
                            loading = false
                        }
                    },
                    enabled = !loading && email.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlixoraGold,
                        contentColor = FlixoraBackground
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auth_submit_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = FlixoraBackground,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> "Sign In"
                                AuthMode.SIGNUP -> "Create Account"
                                AuthMode.VERIFY_SIGNUP_OTP -> "Verify & Continue"
                                AuthMode.FORGOT_PASSWORD -> "Send Recovery Code"
                                AuthMode.RESET_PASSWORD_OTP -> "Update Password"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (mode == AuthMode.SIGNUP) "Have an account? Sign In" else "New here? Sign Up",
                        color = FlixoraGoldCream,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                errorMsg = null
                                infoMsg = null
                                mode = if (mode == AuthMode.SIGNUP) AuthMode.LOGIN else AuthMode.SIGNUP
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                    if (mode == AuthMode.LOGIN) {
                        TextButton(onClick = {
                            errorMsg = null
                            infoMsg = null
                            mode = AuthMode.FORGOT_PASSWORD
                        }) {
                            Text("Forgot Password?", color = FlixoraMutedText, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = onContinueAsGuest,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, FlixoraGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("continue_guest_button")
            ) {
                Text(
                    text = "Continue as Guest",
                    color = FlixoraGoldBright,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

private val FlixoraGoldLightOrDefault = Color(0xFFF2CF75)
