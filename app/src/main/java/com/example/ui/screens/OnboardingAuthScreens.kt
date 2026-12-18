package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isAlreadySignedIn: Boolean,
    isGuestMode: Boolean,
    onNavigateHome: () -> Unit,
    onNavigateWelcome: () -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    var hasNavigated by remember { mutableStateOf(false) }

    fun navigateHomeOnce() {
        if (!hasNavigated) {
            hasNavigated = true
            onNavigateHome()
        }
    }

    fun navigateWelcomeOnce() {
        if (!hasNavigated) {
            hasNavigated = true
            onNavigateWelcome()
        }
    }

    LaunchedEffect(isAlreadySignedIn, isGuestMode) {
        if (hasNavigated) return@LaunchedEffect
        delay(650)
        if (isAlreadySignedIn || isGuestMode) {
            navigateHomeOnce()
        } else if (credentialManager == null) {
            navigateWelcomeOnce()
        } else {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = ::navigateHomeOnce,
                onUnauthenticated = ::navigateWelcomeOnce
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("splash_screen")
            .background(
                Brush.verticalGradient(listOf(DeepNavy, RoyalNavy, OceanBlue))
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            DanaMascot(mood = DanaMood.HAPPY, size = 132.dp)
            Text(
                text = "دانایار",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "«باهوش‌تر یاد بگیر، جلوتر برو»",
                style = MaterialTheme.typography.titleMedium,
                color = IceBlue
            )
            Spacer(modifier = Modifier.height(12.dp))
            CircularProgressIndicator(
                color = AccentCyan,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onGoLogin: () -> Unit,
    onGoRegister: () -> Unit,
    onGoGuest: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_danayar),
                    contentDescription = "تصویر معرفی پلتفرم آموزشی دانایار",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, DeepNavy.copy(alpha = 0.85f))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DanaMascot(mood = DanaMood.HAPPY, size = 64.dp, floating = false)
                        Column {
                            Text(
                                text = "به دانایار خوش آمدید",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "آموزش هوشمند پایه‌های هفتم تا دوازدهم بر پایه کتب درسی",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                        }
                    }
                }
            }

            DanayarLayeredCard {
                Text(
                    text = "چرا دانایار؟",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                listOf(
                    "آموزش دقیق و مستند بر اساس کتب درسی رسمی آموزش‌وپرورش",
                    "معلم هوشمند «دانا» با پاسخ‌گویی گام‌به‌گام متنی و تصویری",
                    "مسیر یادگیری تعاملی، آزمون‌های تحلیلی و گزارش والدین"
                ).forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text = feature, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            GlossyPrimaryButton(
                text = "شروع و ثبت‌نام با حساب گوگل",
                onClick = onGoRegister,
                testTag = "welcome_register_button"
            )

            OutlinedButton(
                onClick = onGoLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("welcome_login_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "ورود به حساب کاربری موجود",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onGoGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("welcome_guest_button")
            ) {
                Icon(Icons.Rounded.PersonOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "ادامه به عنوان مهمان (ذخیره محلی)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun GoogleAuthScreen(
    isRegistration: Boolean,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    onSwitchToGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = if (isRegistration) "ایجاد حساب در دانایار" else "ورود به دانایار",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DanaMascot(mood = DanaMood.HAPPY, size = 108.dp)
            Text(
                text = if (isRegistration) "حساب ابری خود را بسازید" else "خوش برگشتید!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "برای همگام‌سازی پیشرفت تحصیلی، نتایج آزمون‌ها، اتصال به پنل والدین و کلاس معلم، با حساب گوگل وارد شوید.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            DanayarLayeredCard {
                Button(
                    onClick = {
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
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "ورود با حساب گوگل",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            TextButton(
                onClick = onSwitchToGuest,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "فعلاً به صورت مهمان ادامه می‌دهم",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun GuestAccessScreen(
    initialName: String,
    onBack: () -> Unit,
    onContinueAsGuest: (String) -> Unit,
    onUpgradeGoogle: () -> Unit
) {
    var studentName by remember { mutableStateOf(if (initialName == "دانش‌آموز دانایار") "" else initialName) }

    Scaffold(
        topBar = { DanayarTopBar(title = "ورود مهمان", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DanaMascot(mood = DanaMood.THINKING, size = 76.dp, floating = false)
                Column {
                    Text(
                        text = "شروع سریع بدون نیاز به ثبت‌نام",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اطلاعات شما در این دستگاه ذخیره می‌شود و هر زمان بخواهید می‌توانید به حساب گوگل متصل شوید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = studentName,
                onValueChange = { studentName = it },
                label = { Text("نام یا نام مستعار دانش‌آموز") },
                placeholder = { Text("مثلاً: سارا محمدی") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_name_input")
            )

            GlossyPrimaryButton(
                text = "ادامه و انتخاب پایه تحصیلی",
                onClick = { onContinueAsGuest(studentName.ifBlank { "دانش‌آموز مهمان" }) },
                testTag = "guest_continue_button"
            )

            OutlinedButton(
                onClick = onUpgradeGoogle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("اتصال مستقیم به حساب گوگل برای ذخیره ابری")
            }
        }
    }
}
