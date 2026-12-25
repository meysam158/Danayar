package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.AdPlacement
import com.example.core.MonetizationCatalogDefaults
import com.example.core.OfficialSourcesPolicy
import com.example.core.PaymentProvider
import com.example.core.PaymentVerificationState
import com.example.core.PersianUtils
import com.example.core.TextbookSource
import com.example.core.UnconfiguredIranianAdAdapter
import com.example.core.VipPlanId
import com.example.data.local.ThemeMode
import com.example.data.remote.signOutFromDanayar
import com.example.domain.model.AcademicTrack
import com.example.domain.model.LeagueTier
import com.example.navigation.DanayarRoutes
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.DanayarMainUiState
import com.example.ui.viewmodel.PaymentGatewayState

@Composable
fun VipPlansScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onStartPayment: (itemId: String, itemTitle: String, itemType: String, provider: PaymentProvider) -> Unit,
    onOpenFamilyPlan: () -> Unit,
    onOpenPackages: () -> Unit
) {
    val plans = remember { MonetizationCatalogDefaults.getRemoteConfigPlans() }
    var selectedProvider by remember { mutableStateOf(PaymentProvider.CAFE_BAZAAR) }

    Scaffold(
        topBar = { DanayarTopBar(title = "اشتراک ویژه دانایار VIP", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = GoldAccent.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(36.dp))
                        Column {
                            Text("یادگیری بدون مرز و بدون تبلیغ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text(
                                text = "تمام کتب درسی رایگان هستند؛ VIP برای سهمیه بالای معلم هوشمند، تحلیل آزمون پیشرفته و حذف کامل تبلیغات است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Text("انتخاب درگاه پرداخت (متصل به تأییدیه سرور)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    PaymentProvider.entries.forEach { provider ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedProvider = provider },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedProvider == provider, onClick = { selectedProvider = provider })
                            Text(provider.titleFa, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            items(plans) { plan ->
                DanayarLayeredCard(
                    borderColor = if (plan.isPopular) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(plan.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(plan.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (plan.isPopular) {
                            Surface(shape = RoundedCornerShape(50), color = GoldAccent) {
                                Text(
                                    text = "محبوب‌ترین",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    plan.features.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(15.dp))
                            Text(f, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = plan.priceToman?.let { "${PersianUtils.toPersianLong(it)} تومان" }
                            ?: "تعرفه این طرح به‌صورت پویا از پنل مدیریت سرور تنظیم می‌شود",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlossyPrimaryButton(
                        text = "ادامه با ${selectedProvider.titleFa}",
                        onClick = {
                            onStartPayment(plan.planId.firestoreValue, plan.titleFa, "VIP_PLAN", selectedProvider)
                        },
                        testTag = "vip_buy_${plan.planId.firestoreValue}"
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenFamilyPlan, modifier = Modifier.weight(1f)) {
                        Text("طرح خانواده")
                    }
                    OutlinedButton(onClick = onOpenPackages, modifier = Modifier.weight(1f)) {
                        Text("بسته‌های درسی")
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyPlanScreen(
    onBack: () -> Unit,
    onStartPayment: (itemId: String, itemTitle: String, itemType: String, provider: PaymentProvider) -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "اشتراک خانواده دانایار", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(44.dp))
                    Column {
                        Text("پوشش هم‌زمان تا ۴ فرزند (پایه ۷ تا ۱۲)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("همراه با پنل نظارت والدین و گزارش هفتگی اختصاصی", style = MaterialTheme.typography.bodySmall, color = IceBlue)
                    }
                }
            }

            DanayarLayeredCard {
                Text("مزایای طرح خانواده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                listOf(
                    "سهمیه ۱۲۰ پرسش روزانه معلم هوشمند برای هر پروفایل",
                    "دسترسی کامل به پنل والدین و قفل کنترل خرید",
                    "صرفه‌جویی اقتصادی نسبت به خرید اشتراک‌های تکی",
                    "محیط کاملاً ایمن و بدون تبلیغات برای همه فرزندان"
                ).forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            GlossyPrimaryButton(
                text = "ثبت درخواست اشتراک خانواده",
                onClick = {
                    onStartPayment(
                        VipPlanId.FAMILY_VIP.firestoreValue,
                        VipPlanId.FAMILY_VIP.titleFa,
                        "FAMILY_PLAN",
                        PaymentProvider.ZARINPAL
                    )
                },
                testTag = "family_plan_buy_btn"
            )
        }
    }
}

@Composable
fun PackageStoreScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onStartPayment: (itemId: String, itemTitle: String, itemType: String, provider: PaymentProvider) -> Unit
) {
    val packages = remember { MonetizationCatalogDefaults.getPackages() }
    val adAdapter = remember { UnconfiguredIranianAdAdapter() }
    val canShowNative = adAdapter.canShowAd(
        placement = AdPlacement.DISCOVERY_NATIVE,
        isVipUser = state.isVip,
        isLessonOrExamActive = false,
        dailyRewardsUsed = state.profile.dailyRewardedAdsUsed.toInt(),
        config = state.adConfig
    )

    Scaffold(
        topBar = { DanayarTopBar(title = "فروشگاه بسته‌های آموزشی", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(packages) { pkg ->
                DanayarLayeredCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Surface(shape = RoundedCornerShape(50), color = IceBlue) {
                            Text(
                                text = pkg.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "پایه ${PersianUtils.toPersianInt(pkg.targetGrade)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(pkg.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(pkg.descriptionFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${PersianUtils.toPersianInt(pkg.includedChaptersCount)} فصل • ${PersianUtils.toPersianInt(pkg.includedExamsCount)} آزمون • اعتبار ${PersianUtils.toPersianInt(pkg.validityDays)} روز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlossyPrimaryButton(
                        text = "تهیه بسته آموزشی",
                        onClick = {
                            onStartPayment(pkg.packageId, pkg.titleFa, "PACKAGE", PaymentProvider.CAFE_BAZAAR)
                        },
                        testTag = "buy_pkg_${pkg.packageId}"
                    )
                }
            }

            if (canShowNative) {
                item {
                    DanayarLayeredCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        borderColor = MaterialTheme.colorScheme.outline
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("معرفی منابع کمک‌آموزشی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(4.dp), color = WarmOrange.copy(alpha = 0.2f)) {
                                Text(
                                    text = "آگهی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmOrange,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${adAdapter.networkName} — جایگاه تبلیغ بومی غیرمزاحم (برای کاربران VIP به‌طور خودکار پنهان می‌شود).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentResultScreen(
    paymentState: PaymentGatewayState,
    onBack: () -> Unit,
    onRestorePurchases: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "وضعیت تراکنش و پرداخت", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = when (paymentState.verificationState) {
                    PaymentVerificationState.BLOCKED_BY_PARENT -> Icons.Rounded.WarningAmber
                    else -> Icons.Rounded.Payment
                },
                contentDescription = null,
                tint = if (paymentState.verificationState == PaymentVerificationState.BLOCKED_BY_PARENT) WarmOrange else OceanBlue,
                modifier = Modifier.size(60.dp)
            )
            Text(
                text = paymentState.verificationState.titleFa,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            DanayarLayeredCard {
                Text(
                    text = paymentState.itemTitle.ifBlank { "درخواست اشتراک / بسته دانایار" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "درگاه انتخابی: ${paymentState.provider.titleFa}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = paymentState.detailMessage.ifBlank {
                        "هنوز پرداختی آغاز نشده است. برای جلوگیری از فعال‌سازی جعلی، اشتراک تنها پس از تأییدیه معتبر سرور پرداخت فعال می‌شود."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("payment_restore_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("بررسی و بازیابی خریدهای پیشین")
            }

            GlossyPrimaryButton(
                text = "بازگشت",
                onClick = onBack,
                testTag = "payment_done_back_btn"
            )
        }
    }
}

@Composable
fun ProfileScreen(
    state: DanayarMainUiState,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profile = state.profile

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DanaMascot(mood = DanaMood.HAPPY, size = 72.dp, floating = false)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(
                            text = "پایه ${PersianUtils.toPersianInt(profile.grade)} • ${AcademicTrack.fromId(profile.academicTrack).titleFa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceBlue
                        )
                        Text(
                            text = "${LeagueTier.fromRaw(profile.leagueTier).titleFa} • ${if (state.isAuthenticated) "همگام‌سازی ابری گوگل فعال" else "حساب مهمان محلی"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyBlue
                        )
                    }
                }
            }
        }

        if (!state.isAuthenticated) {
            item {
                GlossyPrimaryButton(
                    text = "اتصال به حساب گوگل و ذخیره ابری",
                    onClick = { onNavigate(DanayarRoutes.LOGIN) },
                    testTag = "profile_google_upgrade_btn"
                )
            }
        }

        item {
            DanayarLayeredCard {
                val itemsList = listOf(
                    Triple("تنظیمات و تم (روشن / تیره)", Icons.Rounded.Settings, DanayarRoutes.SETTINGS),
                    Triple("اعلان‌ها و پیام‌های آموزشی", Icons.Rounded.Notifications, DanayarRoutes.NOTIFICATIONS),
                    Triple("مدیریت درس‌های آفلاین", Icons.Rounded.CloudDone, DanayarRoutes.OFFLINE_STATE),
                    Triple("پنل والدین و قفل کنترل", Icons.Rounded.FamilyRestroom, DanayarRoutes.PARENT_DASHBOARD),
                    Triple("اشتراک VIP و بسته‌ها", Icons.Rounded.WorkspacePremium, DanayarRoutes.VIP_PLANS),
                    Triple("ممیزی منابع رسمی و وضعیت خطا", Icons.Rounded.Info, DanayarRoutes.EMPTY_ERROR_STATE)
                )
                itemsList.forEach { (title, icon, route) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(route) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = OceanBlue)
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.isAuthenticated) {
            item {
                OutlinedButton(
                    onClick = {
                        signOutFromDanayar(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { onNavigate(DanayarRoutes.WELCOME) }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_sign_out_btn"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("خروج از حساب کاربری", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onChangeGradeTrack: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "تنظیمات برنامه", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DanayarLayeredCard {
                Text("حالت نمایش و رنگ‌بندی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                listOf(
                    ThemeMode.SYSTEM to "هماهنگ با سیستم",
                    ThemeMode.LIGHT to "حالت روشن (سفید و آبی اقیانوسی)",
                    ThemeMode.DARK to "حالت تیره (سرمه‌ای عمیق دانایار)"
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetThemeMode(mode) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = state.settings.themeMode == mode, onClick = { onSetThemeMode(mode) })
                        Text(label)
                    }
                }
            }

            DanayarLayeredCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("جلوه‌های صوتی تمرین و آزمون", fontWeight = FontWeight.Bold)
                    Switch(checked = state.settings.soundEffectsEnabled, onCheckedChange = onSetSoundEnabled)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("یادآور مطالعه روزانه", fontWeight = FontWeight.Bold)
                    Switch(checked = state.settings.studyRemindersEnabled, onCheckedChange = onSetRemindersEnabled)
                }
            }

            OutlinedButton(
                onClick = onChangeGradeTrack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("تغییر پایه تحصیلی (${PersianUtils.toPersianInt(state.profile.grade)}) و رشته")
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit
) {
    Scaffold(
        topBar = {
            DanayarTopBar(
                title = "اعلان‌ها",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onMarkAllRead) {
                        Text("خوانده شد")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.notifications) { item ->
                DanayarLayeredCard(
                    containerColor = if (item.unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    borderColor = if (item.unread) OceanBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(item.timeLabelFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(item.bodyFa, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun OfflineStateScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onDeleteDownloaded: (String) -> Unit
) {
    val downloaded = state.downloadedLessons.values.toList()
    Scaffold(
        topBar = { DanayarTopBar(title = "حالت آفلاین و درس‌های ذخیره‌شده", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DanayarLayeredCard(
                    containerColor = if (state.isOnline) SuccessGreen.copy(alpha = 0.12f) else WarmOrange.copy(alpha = 0.14f),
                    borderColor = if (state.isOnline) SuccessGreen else WarmOrange
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (state.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (state.isOnline) SuccessGreen else WarmOrange
                        )
                        Text(
                            text = if (state.isOnline) "اتصال اینترنت برقرار است. درس‌های زیر در حافظه آفلاین هم قابل مطالعه‌اند."
                            else "اتصال اینترنت قطع است. می‌توانید درس‌های ذخیره‌شده زیر را بدون اینترنت مطالعه کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (downloaded.isEmpty()) {
                item {
                    DanayarLayeredCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DanaMascot(mood = DanaMood.THINKING, size = 84.dp, floating = false)
                            Text("هنوز درسی برای مطالعه آفلاین ذخیره نکرده‌اید.", fontWeight = FontWeight.Bold)
                            Text(
                                text = "در صفحه هر درس یا فهرست فصل‌ها، دکمه «ذخیره آفلاین» را بزنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(downloaded) { item ->
                    DanayarLayeredCard(onClick = { onOpenLesson(item.lessonId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = item.cachedContentSummary.take(140) + "...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteDownloaded(item.lessonId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف از حافظه آفلاین", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyAndErrorStateScreen(
    sources: List<TextbookSource>,
    syncError: String?,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "شفافیت منابع رسمی و وضعیت خطا", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DanayarLayeredCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DanaMascot(mood = DanaMood.THINKING, size = 64.dp, floating = false)
                        Column {
                            Text("وضعیت اتصال و بازیابی خطا", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = syncError ?: "هیچ خطای فعالی در همگام‌سازی وجود ندارد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (syncError != null) MaterialTheme.colorScheme.error else SuccessGreen
                            )
                        }
                    }
                    if (syncError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onClearError) {
                            Text("تلاش مجدد و پاک‌کردن خطا")
                        }
                    }
                }
            }

            item {
                Text("فهرست پایش پوشش کتب درسی رسمی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "منابع مرجع: ${OfficialSourcesPolicy.CHAP_BASE_URL} و ${OfficialSourcesPolicy.OERP_BASE_URL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(sources) { src ->
                DanayarLayeredCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(src.title, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(16.dp))
                            Text(PersianUtils.toPersianPercent(src.pageCoveragePercent), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "کد ${PersianUtils.toPersianDigits(src.bookCode)} • ${src.editionYear} • وضعیت مجوز: ${src.rightsStatus.persianLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!src.missingSectionsNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = src.missingSectionsNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmOrange
                        )
                    }
                }
            }
        }
    }
}
