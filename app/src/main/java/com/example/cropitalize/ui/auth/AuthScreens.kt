package com.example.cropitalize.ui.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.cropitalize.data.model.FarmerCategory
import com.example.cropitalize.data.model.UserRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@SuppressLint("DiscouragedApi")
fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
}

suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: return null
    auth.currentUser?.let { return it }
    val activity = context.findActivity() ?: return null
    val webClientId = resolveDefaultWebClientId(context) ?: return null
    return try {
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = CredentialManager.create(context).getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await().user
        } else null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

fun onGoogleSignInClicked(
    context: Context,
    scope: CoroutineScope,
    onLoading: (Boolean) -> Unit,
    onSuccess: (FirebaseUser) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to open sign-in dialog without an Activity context.")
        return
    }
    val webClientId = resolveDefaultWebClientId(context)
    if (webClientId == null) {
        onError("Firebase google-services.json is not configured yet. Add app/google-services.json or use Demo Mode.")
        return
    }
    scope.launch {
        onLoading(true)
        try {
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val cred = CredentialManager.create(context).getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val user = FirebaseAuth.getInstance()
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                    .user
                if (user != null) onSuccess(user) else onError("Authentication finished without an account.")
            } else {
                onError("Unsupported credential returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("CropitalizeAuth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
        } catch (_: NoCredentialException) {
            onError("No Google account available on this device. Add an account or try Demo Mode.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("CropitalizeAuth", "Google Sign-In failed", e)
            onError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        } finally {
            onLoading(false)
        }
    }
}

fun signOutUser(context: Context, scope: CoroutineScope, onDone: () -> Unit = {}) {
    scope.launch {
        withContext(NonCancellable) {
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
        onDone()
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(850)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_cropitalize_icon),
                contentDescription = "CROPITALIZE logo",
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Text(
                "CROPITALIZE",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                "Transparent Agricultural Capital, Farmer Support & Research",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pages = remember {
        listOf(
            Triple(
                "Invest in Verified Farms",
                "Browse real cultivation projects, inspect farming stages and funding targets, and review verified 70% Investor / 25% Corp / 5% Farmer net profit distributions.",
                Icons.Rounded.TrendingUp
            ),
            Triple(
                "Empower Farmers & Students",
                "Farmers request agricultural inputs and track salary or profit-share payouts. Students access research logs and laboratory approvals.",
                Icons.Rounded.Agriculture
            ),
            Triple(
                "Live Modular Farm Monitoring",
                "Inspect soil telemetry, crop updates, and live HLS/WebRTC camera feeds directly from authorized agricultural sites.",
                Icons.Rounded.Videocam
            )
        )
    }
    var pageIndex by remember { mutableIntStateOf(0) }
    val (title, desc, icon) = pages[pageIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CROPITALIZE", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onComplete, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Skip")
            }
        }

        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_cropitalize_onboarding),
                contentDescription = "CROPITALIZE sustainable farming partnership",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(
                desc,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (idx == pageIndex) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == pageIndex) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }
        }

        Button(
            onClick = {
                if (pageIndex < pages.lastIndex) pageIndex++ else onComplete()
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(54.dp)
                .testTag("onboarding_next_btn")
        ) {
            Text(if (pageIndex < pages.lastIndex) "Continue" else "Get Started")
        }
    }
}

@Composable
fun AuthScreen(
    onSignedIn: (FirebaseUser) -> Unit,
    onEnterDemoMode: (UserRole) -> Unit,
    onOpenForgotPassword: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDemoRolePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(context)?.let { onSignedIn(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_cropitalize_icon),
                    contentDescription = "CROPITALIZE icon",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Text("CROPITALIZE", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }

            Image(
                painter = painterResource(R.drawable.img_cropitalize_hero),
                contentDescription = "Terraced organic farm fields",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp))
            )

            Text(
                "Agricultural Capital & Field Transparency",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                "Sign in with Google to connect your Investor, Farmer, Agricultural Student, or Administrator account to Cloud Firestore.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    errorMsg = null
                    onGoogleSignInClicked(
                        context = context,
                        scope = scope,
                        onLoading = { loading = it },
                        onSuccess = onSignedIn,
                        onError = { errorMsg = it }
                    )
                },
                enabled = !loading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_btn")
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Signing in...")
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Continue with Google")
                }
            }

            OutlinedButton(
                onClick = { showDemoRolePicker = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("demo_mode_btn")
            ) {
                Icon(Icons.Rounded.Science, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Explore Demo Mode (Sample Data)")
            }

            TextButton(
                onClick = onOpenForgotPassword,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Account Recovery & Sign-In Help")
            }
        }
    }

    if (showDemoRolePicker) {
        AlertDialog(
            onDismissRequest = { showDemoRolePicker = false },
            title = { Text("Select Demo Mode Role") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Demo Mode uses isolated sample data so you can explore every role without writing to production Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UserRole.entries.forEach { role ->
                        OutlinedButton(
                            onClick = {
                                showDemoRolePicker = false
                                onEnterDemoMode(role)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(role.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDemoRolePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordHelpScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account Recovery") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Passwordless Google Sign-In", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "CROPITALIZE uses Google Sign-In via Jetpack Credential Manager so your authentication is protected by Google account security and two-step verification rather than an app-stored password.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "If you cannot access your Google account, recover it at accounts.google.com/signin/recovery and then tap Continue with Google.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleRegistrationScreen(
    initialName: String,
    email: String,
    busy: Boolean,
    errorBanner: String?,
    onRegister: (
        displayName: String,
        phone: String,
        role: UserRole,
        farmerCategory: FarmerCategory,
        landLocation: String,
        acreageHectares: Double,
        soilType: String,
        university: String,
        program: String,
        yearOfStudy: Int,
        researchInterest: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.INVESTOR) }
    var farmerCategory by remember { mutableStateOf(FarmerCategory.LAND_PARTNER) }
    var landLocation by remember { mutableStateOf("") }
    var acreageText by remember { mutableStateOf("5.0") }
    var soilType by remember { mutableStateOf("Loam") }
    var university by remember { mutableStateOf("") }
    var program by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("2") }
    var researchInterest by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Complete Registration") },
                actions = {
                    TextButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Sign Out")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Choose Your CROPITALIZE Role", style = MaterialTheme.typography.headlineSmall)
            Text("Signed in as $email", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (!errorBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        errorBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Select Role", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UserRole.entries.forEach { role ->
                    val selected = selectedRole == role
                    Card(
                        onClick = { selectedRole = role },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = selected, onClick = { selectedRole = role })
                            Column {
                                Text(role.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when (role) {
                                        UserRole.INVESTOR -> "Invest in verified farms, track P&L, buy discounted organic produce."
                                        UserRole.FARMER -> "Register land or join as salaried grower, request inputs & track pay."
                                        UserRole.STUDENT -> "Manage crop research projects and request lab/field access."
                                        UserRole.ADMIN -> "Requires authorized administrator account verification."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (selectedRole == UserRole.FARMER) {
                Text("Farmer Agreement Category", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FarmerCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = farmerCategory == cat,
                            onClick = { farmerCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = landLocation,
                    onValueChange = { landLocation = it },
                    label = { Text("Farm / Land Location") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = acreageText,
                        onValueChange = { acreageText = it },
                        label = { Text("Area (Hectares)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = soilType,
                        onValueChange = { soilType = it },
                        label = { Text("Soil Type") },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (selectedRole == UserRole.STUDENT) {
                OutlinedTextField(
                    value = university,
                    onValueChange = { university = it },
                    label = { Text("University / Institution") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = program,
                        onValueChange = { program = it },
                        label = { Text("Academic Program") },
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it },
                        label = { Text("Year") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = researchInterest,
                    onValueChange = { researchInterest = it },
                    label = { Text("Primary Research Focus") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    onRegister(
                        displayName,
                        phone,
                        selectedRole,
                        farmerCategory,
                        landLocation,
                        acreageText.toDoubleOrNull() ?: 0.0,
                        soilType,
                        university,
                        program,
                        yearText.toIntOrNull() ?: 1,
                        researchInterest
                    )
                },
                enabled = !busy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_registration_btn")
            ) {
                Text(if (busy) "Saving Profile..." else "Create ${selectedRole.label} Workspace")
            }
        }
    }
}
