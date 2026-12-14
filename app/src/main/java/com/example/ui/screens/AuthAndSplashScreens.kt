package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.AuthPrefsStore
import com.example.data.repository.PendingRegistrationData
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.onGoogleSignInClicked
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryGreen
import kotlinx.coroutines.delay

@Composable
fun SplashOverlayScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1000L)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(DarkGreen, PrimaryGreen, SecondaryGreen))
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_hisab_logo),
                contentDescription = "ব্যবসা হিসাব লোগো",
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "ব্যবসা হিসাব",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "আপনার ব্যবসার বিশ্বস্ত সঙ্গী",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onLocalRegistered: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(AuthPrefsStore.isRememberMeEnabled(context)) }
    var rememberMe by remember { mutableStateOf(AuthPrefsStore.isRememberMeEnabled(context)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (AuthPrefsStore.isRememberMeEnabled(context)) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingAuto = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isCheckingAuto = false
                },
                scope = scope
            )
        } else {
            isCheckingAuto = false
        }
    }

    fun launchGoogleSignIn() {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Crossfade(targetState = isRegisterMode, label = "auth_mode_switch") { register ->
        if (!register) {
            LoginWelcomeScreen(
                rememberMe = rememberMe,
                isLoading = isLoading,
                isCheckingAuto = isCheckingAuto,
                errorMessage = errorMessage,
                onRememberMeChanged = {
                    rememberMe = it
                    AuthPrefsStore.setRememberMe(context, it)
                },
                onGoogleSignIn = { launchGoogleSignIn() },
                onLocalRegistered = onLocalRegistered,
                onSwitchToRegister = {
                    errorMessage = null
                    isRegisterMode = true
                }
            )
        } else {
            RegistrationSetupScreen(
                errorMessage = errorMessage,
                onBackToLogin = {
                    errorMessage = null
                    isRegisterMode = false
                },
                onSubmitRegistration = { data ->
                    errorMessage = null
                    AuthPrefsStore.activateLocalRegistration(context, data)
                    onLocalRegistered()
                },
                onValidationError = { msg -> errorMessage = msg }
            )
        }
    }
}

@Composable
private fun LoginWelcomeScreen(
    rememberMe: Boolean,
    isLoading: Boolean,
    isCheckingAuto: Boolean,
    errorMessage: String?,
    onRememberMeChanged: (Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onLocalRegistered: () -> Unit,
    onSwitchToRegister: () -> Unit
) {
    var showHelpDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Emerald Curved Header with faint bar chart watermark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(DarkGreen, PrimaryGreen))
                    )
                    .statusBarsPadding()
                    .padding(top = 24.dp, bottom = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val barColor = Color.White.copy(alpha = 0.08f)
                    val bars = listOf(0.28f, 0.42f, 0.36f, 0.58f, 0.72f)
                    val barW = 24.dp.toPx()
                    val gap = 14.dp.toPx()
                    val startX = w - (bars.size * (barW + gap)) - 20.dp.toPx()
                    bars.forEachIndexed { idx, frac ->
                        val bh = h * frac * 0.75f
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(startX + idx * (barW + gap), h - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(6.dp.toPx())
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hisab_logo),
                        contentDescription = "ব্যবসা হিসাব লোগো",
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "ব্যবসা হিসাব",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "আপনার ব্যবসার বিশ্বস্ত সঙ্গী",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Rounded White Sheet Card curving cleanly out of the emerald header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryGreen),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = Color.White,
                    shadowElevation = 0.dp
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "স্বাগতম!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A2820)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "আপনার অ্যাকাউন্টে লগইন করুন এবং আপনার ব্যবসার হিসাব পরিচালনা করুন",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5D6D65),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LightGreen.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, PrimaryGreen.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = PrimaryGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "সুরক্ষিত Google ক্লাউড অ্যাকাউন্টের মাধ্যমে আপনার বিক্রয়, ক্রয়, স্টক ও লেজার সর্বদা সিঙ্ক থাকে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onRememberMeChanged(!rememberMe) }
                        ) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = onRememberMeChanged,
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryGreen)
                            )
                            Text(
                                text = "আমাকে মনে রাখুন",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF2E3D35)
                            )
                        }
                        TextButton(onClick = { showHelpDialog = true }) {
                            Text(
                                text = "সাইন-ইন সহায়তা?",
                                color = PrimaryGreen,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    var loginName by remember { mutableStateOf("") }
                    var loginPhone by remember { mutableStateOf("") }

                    OutlinedTextField(
                        value = loginName,
                        onValueChange = { loginName = it },
                        placeholder = { Text("আপনার নাম (যেমন: মোঃ রহমান)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryGreen) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            unfocusedBorderColor = Color(0xFFD9E2DD),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFFAFDFB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_name_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = loginPhone,
                        onValueChange = { loginPhone = it },
                        placeholder = { Text("মোবাইল নম্বর") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = PrimaryGreen) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            unfocusedBorderColor = Color(0xFFD9E2DD),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFFAFDFB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_phone_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val localContext = LocalContext.current
                    Button(
                        onClick = {
                            if (loginName.isNotBlank()) {
                                AuthPrefsStore.activateLocalRegistration(
                                    localContext,
                                    PendingRegistrationData(
                                        ownerName = loginName.trim(),
                                        phone = loginPhone.trim(),
                                        businessName = "${loginName.trim()} এর ব্যবসা"
                                    )
                                )
                                onLocalRegistered()
                            }
                        },
                        enabled = loginName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "লগইন করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE0E6E3))
                        Text(
                            text = "অথবা বিকল্প পদ্ধতি",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B7B73),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE0E6E3))
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onGoogleSignIn,
                        enabled = !isLoading && !isCheckingAuto,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFD5DFDA)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading || isCheckingAuto) {
                            CircularProgressIndicator(
                                color = PrimaryGreen,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "সাইন-ইন হচ্ছে...",
                                fontWeight = FontWeight.Bold,
                                color = DarkGreen
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                GoogleGIcon(modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Google দিয়ে সাইন ইন (বিকল্প)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A2820)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE0E6E3))
                        Text(
                            text = "অথবা",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B7B73),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE0E6E3))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Registration Callout Card matching screenshot
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LightGreen,
                        border = BorderStroke(1.dp, PrimaryGreen.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSwitchToRegister() }
                            .testTag("go_to_register_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                tint = PrimaryGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "এখনো অ্যাকাউন্ট নেই?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF42544B)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "রেজিস্ট্রেশন করুন",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Bottom emerald wave + vector accounting ledger & calculator illustration
            BottomAccountingWaveArtwork(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .navigationBarsPadding()
            )
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("সাইন-ইন সহায়তা", fontWeight = FontWeight.Bold, color = PrimaryGreen) },
            text = {
                Text(
                    "এই অ্যাপটি নিরাপদ Google Sign-In ব্যবহার করে আপনার ব্যবসার সকল হিসাব আপনার ব্যক্তিগত ক্লাউড অ্যাকাউন্টে সংরক্ষণ করে। আগে যে Google অ্যাকাউন্ট দিয়ে লগইন করেছিলেন সেটি নির্বাচন করলেই আপনার আগের সকল তথ্য ফিরে আসবে।"
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("ঠিক আছে") }
            }
        )
    }
}

@Composable
private fun RegistrationSetupScreen(
    errorMessage: String?,
    onBackToLogin: () -> Unit,
    onSubmitRegistration: (PendingRegistrationData) -> Unit,
    onValidationError: (String) -> Unit
) {
    var ownerName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(true) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    fun submitWithValidation() {
        when {
            ownerName.isBlank() -> onValidationError("অনুগ্রহ করে আপনার নাম লিখুন।")
            !acceptedTerms -> onValidationError("শর্তাবলী ও গোপনীয়তা নীতিমালা মেনে নিন।")
            else -> {
                onSubmitRegistration(
                    PendingRegistrationData(
                        ownerName = ownerName.trim(),
                        businessName = businessName.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        logoUri = photoUri
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Subtle top-left soft green corner wave matching screenshot
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.42f, 0f)
                quadraticTo(size.width * 0.28f, size.height * 0.65f, 0f, size.height * 0.85f)
                close()
            }
            drawPath(path = path, color = LightGreen)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            // Scrollable Registration Form
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar with Back arrow & Login link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToLogin) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = Color(0xFF1A2820)
                        )
                    }
                    TextButton(onClick = onBackToLogin) {
                        Text(
                            text = "লগইন করুন",
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.ic_hisab_logo),
                    contentDescription = "ব্যবসা হিসাব লোগো",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ব্যবসা হিসাব",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DarkGreen
                )
                Text(
                    text = "আপনার ব্যবসার বিশ্বস্ত সঙ্গী",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5D6D65)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "নতুন অ্যাকাউন্ট তৈরি করুন",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A2820),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "সহজে এবং দ্রুত আপনার ব্যবসার হিসাব শুরু করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5D6D65),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Circular Profile Photo Picker with green + badge
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .size(80.dp)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFFE7ECE9))
                            .border(2.dp, Color(0xFFC8D5CE), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(photoUri),
                                contentDescription = "প্রোফাইল ছবি",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "ছবি তুলুন",
                                tint = Color(0xFF5D6D65),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(PrimaryGreen)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkGreen),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "প্রোফাইল ছবি নির্বাচন করুন",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val fieldShape = RoundedCornerShape(12.dp)
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = Color(0xFFD9E2DD),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color(0xFFFAFDFB)
                )

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    placeholder = { Text("নাম (যেমন: মোঃ রহমান) *") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryGreen) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_name_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    placeholder = { Text("ব্যবসার নাম (ঐচ্ছিক)") },
                    leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, tint = PrimaryGreen) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = { Text("মোবাইল নম্বর") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = PrimaryGreen) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    placeholder = { Text("ঠিকানা (ঐচ্ছিক)") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = PrimaryGreen) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acceptedTerms,
                        onCheckedChange = { acceptedTerms = it },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryGreen)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("আমি ")
                            withStyle(SpanStyle(color = PrimaryGreen, fontWeight = FontWeight.Bold)) {
                                append("শর্তাবলী")
                            }
                            append(" ও ")
                            withStyle(SpanStyle(color = PrimaryGreen, fontWeight = FontWeight.Bold)) {
                                append("গোপনীয়তা নীতিমালা")
                            }
                            append(" পড়েছি এবং মেনে নিচ্ছি")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF33423A),
                        modifier = Modifier.clickable { showTermsDialog = true }
                    )
                }

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Pinned Bottom Action Bar so "রেজিস্ট্রেশন করুন" is ALWAYS visible
            Surface(
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = { submitWithValidation() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("register_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "রেজিস্ট্রেশন করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ইতিমধ্যে অ্যাকাউন্ট আছে? ",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5D6D65)
                        )
                        Text(
                            text = "লগইন করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onBackToLogin() }
                        )
                    }
                }
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("শর্তাবলী ও গোপনীয়তা নীতিমালা", fontWeight = FontWeight.Bold, color = PrimaryGreen) },
            text = {
                Text(
                    "আপনার ব্যবসার সমস্ত হিসাব, পণ্য, ক্রেতা, সরবরাহকারী এবং ইনভয়েস তথ্য আপনার ব্যক্তিগত প্রোফাইলে নিরাপদভাবে সংরক্ষিত থাকে। অন্য কোনো ব্যবহারকারী আপনার ডাটা দেখতে পায় না।"
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("সম্মত আছি") }
            }
        )
    }
}

@Composable
private fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.2f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        // Top red arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Left yellow arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Bottom green arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Right blue arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Horizontal blue bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.92f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun BottomAccountingWaveArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Back wave
        val waveBack = Path().apply {
            moveTo(0f, h * 0.42f)
            cubicTo(w * 0.25f, h * 0.10f, w * 0.58f, h * 0.72f, w, h * 0.26f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = waveBack,
            brush = Brush.horizontalGradient(listOf(SecondaryGreen.copy(alpha = 0.82f), PrimaryGreen))
        )

        // Front dark emerald wave
        val waveFront = Path().apply {
            moveTo(0f, h * 0.56f)
            cubicTo(w * 0.35f, h * 0.35f, w * 0.7f, h * 0.76f, w, h * 0.42f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = waveFront,
            brush = Brush.horizontalGradient(listOf(PrimaryGreen, DarkGreen))
        )

        // Mini accounting ledger book on bottom right
        val bookLeft = w - 122.dp.toPx()
        val bookTop = h * 0.22f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(bookLeft, bookTop),
            size = Size(54.dp.toPx(), 64.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawRoundRect(
            color = DarkGreen,
            topLeft = Offset(bookLeft, bookTop),
            size = Size(54.dp.toPx(), 64.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )
        for (row in 0..4) {
            val ly = bookTop + 14.dp.toPx() + row * 9.dp.toPx()
            drawLine(
                color = Color(0xFFB7D3C4),
                start = Offset(bookLeft + 8.dp.toPx(), ly),
                end = Offset(bookLeft + 44.dp.toPx(), ly),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Mini calculator next to ledger
        val calcLeft = w - 72.dp.toPx()
        val calcTop = h * 0.40f
        drawRoundRect(
            color = Color(0xFF1F382B),
            topLeft = Offset(calcLeft, calcTop),
            size = Size(34.dp.toPx(), 44.dp.toPx()),
            cornerRadius = CornerRadius(5.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF9DE6BF),
            topLeft = Offset(calcLeft + 4.dp.toPx(), calcTop + 5.dp.toPx()),
            size = Size(26.dp.toPx(), 10.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        for (r in 0..2) {
            for (c in 0..2) {
                drawCircle(
                    color = if (r == 2 && c == 2) Color(0xFFFFC107) else Color(0xFFCFD8D3),
                    radius = 2.6.dp.toPx(),
                    center = Offset(calcLeft + 8.dp.toPx() + c * 9.dp.toPx(), calcTop + 21.dp.toPx() + r * 7.dp.toPx())
                )
            }
        }

        // Gold coins stack on far right
        val coinX = w - 26.dp.toPx()
        for (i in 0..2) {
            val cy = h - 18.dp.toPx() - i * 6.dp.toPx()
            drawOval(
                color = if (i % 2 == 0) Color(0xFFFFC107) else Color(0xFFFFD54F),
                topLeft = Offset(coinX - 11.dp.toPx(), cy),
                size = Size(22.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}

@Composable
fun PinLockScreen(
    expectedPin: String,
    businessName: String,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(LightGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = "PIN Lock", tint = PrimaryGreen, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(businessName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "অ্যাপ আনলক করতে পিন দিন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.take(8)
                        error = false
                    },
                    label = { Text("পিন কোড") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_lock_input")
                )
                if (error) {
                    Text(
                        "ভুল পিন কোড! আবার চেষ্টা করুন।",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (pinInput == expectedPin) onUnlocked() else error = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pin_unlock_button")
                ) {
                    Text("আনলক করুন")
                }
            }
        }
    }
}
